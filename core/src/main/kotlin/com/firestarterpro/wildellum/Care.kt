package com.firestarterpro.wildellum

/** Everything one device can ask another to do for a pal. Messages and saves use these names, so rename nothing. */
enum class Do { FEED, CLEAN, SLEEP, WAKE, FOCUS, MANNERS, CURE, PET, WARM, SWAP, HAT, LOOK, RIDE, PLAY, FRESH, BACK, BONUS }

/** One request. FOCUS (ON, OFF) and RIDE (the zone's name) say what is wanted, so one that arrives late never does the opposite. HAT, LOOK, FOCUS and RIDE also name the pal they are for (`METRO:BOBCAT`), because another one may be out by then: clothes reach a pal that waits, and the other two are turned down. SWAP says when it was chosen, because the newest choice wins (see [Choice]). PLAY is the score of a game the pal played on the phone. FRESH (`KID:LACY`) starts that pal over and BACK (`:LACY`) brings out the life it had before. BONUS names the power-up to set off (see [Bonus]). The rest are for whoever is out. The `id` is made once, so hearing the same request twice still counts once. `at` is epoch minutes. */
data class Ask(val id: String, val act: Do, val arg: String = "", val at: Long)

/** What came of it. Anything but DONE changed nothing. */
enum class Answer { DONE, FULL, WONT, TIDY, GOOD, WELL, EGG, NOBODY, STALE, UNKNOWN, OLDER }

/** One save slot, as another device may show it: how its pal looks, and how many earlier lives it keeps. */
data class Slot(val kind: Species, val stage: Stage, val path: Path, val past: Int)

/** Every pal on one device: the one that is out and the ones waiting. Kept and saved as a whole, together with the requests already dealt with. */
class Barn(var pet: Pet? = null, val parked: MutableMap<Species, Pet> = LinkedHashMap(), var legacy: String = "", val done: MutableMap<String, Pair<Long, Answer>> = LinkedHashMap()) {
    /** When the pal that is out was chosen, in milliseconds. Zero for one from before this was kept. */
    var pickAt = 0L
    /** The bonus that was last set off here by hand and when, as `NAME:milliseconds`, so the other device can join in. Never saved. */
    var show = ""
    /** Every pal is a save slot. These are the lives its slot had before it was started over, the newest last. Nothing ever removes one except bringing it back out. */
    val past = HashMap<Species, MutableList<Pet>>()
    fun lives(k: Species) = past[k]?.size ?: 0
    /** What each slot in use holds, in the order of the animals. */
    fun slots() = Species.entries.mapNotNull { k -> find(k)?.let { Slot(k, it.seenStage, it.seenPath, lives(k)) } }
    fun find(k: Species) = if (pet?.species == k) pet else parked[k]
    /** What happened to the pal that is out while a request was being dealt with, such as growing up. It is saved with the pal until a screen has shown it, because it only happens once. */
    val news = ArrayList<News>()
    fun tell(n: List<News>) { for (x in n) { news -= x; news += x } }
    fun takeNews(): List<News> = news.toList().also { news.clear() }
    /** The answers as text, to save in the same write as the pals. If they were saved apart, a restart in between could count a request twice. */
    fun doneText() = done.entries.joinToString(",") { "${it.key}|${it.value.first}|${it.value.second}" }
    fun readDone(s: String?) { done.clear(); for (e in s.orEmpty().split(",")) { val p = e.split("|"); if (p.size == 3) done[p[0]] = (p[1].toLongOrNull() ?: continue) to (Answer.entries.find { it.name == p[2] } ?: continue) } }
}

/** Carries out requests. The same rules run on the watch and the phone, and each device only ever changes its own barn. */
class Care(private val eng: Engine) {
    companion object {
        /** A request this old is dropped: a pal should not be fed at midnight because of a tap at noon. */
        const val STALE = 120L
        /** Answers are kept well past that, so a request that is still travelling can never count again. */
        const val KEEP = 360L
    }

    /** Deals with each request once and remembers the answer. True when anything changed and the barn should be saved. */
    fun work(b: Barn, asks: List<Ask>, now: Long): Boolean {
        var any = b.done.entries.removeAll { now - it.value.first > KEEP && asks.none { a -> a.id == it.key } }
        for (a in asks.sortedBy { it.at }) if (a.id !in b.done) { b.done[a.id] = now to if (a.act != Do.SWAP && now - a.at > STALE) Answer.STALE else apply(b, a, now); any = true }
        return any
    }

    fun apply(b: Barn, a: Ask, now: Long): Answer {
        if (a.act == Do.SWAP) return swap(b, a, now)
        if (a.act == Do.FRESH || a.act == Do.BACK) return relive(b, a, now)
        if (a.act == Do.HAT || a.act == Do.LOOK) return dress(b, a, now)
        val p = b.pet ?: return Answer.NOBODY; val what = a.arg.substringBefore(':')
        if ((a.act == Do.FOCUS || a.act == Do.RIDE) && a.arg.substringAfter(':', p.species.name) != p.species.name) return Answer.NOBODY
        b.tell(eng.tick(p, now))
        if (a.act == Do.WARM) return if (p.stage == Stage.EGG) { eng.warm(p, now); Answer.DONE } else Answer.GOOD
        if (p.stage == Stage.EGG) return Answer.EGG
        return when (a.act) {
            Do.FEED -> { val f = Food.entries.find { it.name == a.arg } ?: return Answer.UNKNOWN; if (f == p.species.wont) Answer.WONT else if (eng.feed(p, f)) { p.asleep = false; Answer.DONE } else Answer.FULL }
            Do.CLEAN -> if (eng.clean(p)) Answer.DONE else Answer.TIDY
            Do.SLEEP -> { p.asleep = true; Answer.DONE }
            Do.WAKE -> { p.asleep = false; Answer.DONE }
            Do.FOCUS -> { val on = eng.clockedIn(p, now); if (what != (if (on) "ON" else "OFF")) { if (on) p.clockInUntil = 0 else eng.clockIn(p, now) }; Answer.DONE }
            Do.MANNERS -> if (eng.callDown(p)) Answer.DONE else Answer.GOOD
            Do.CURE -> if (eng.cure(p)) Answer.DONE else Answer.WELL
            Do.PET -> { p.asleep = false; eng.dap(p); Answer.DONE }
            Do.RIDE -> { if (what == p.zone.name) return Answer.DONE; p.asleep = false; p.clockInUntil = 0; eng.arrive(p); Answer.DONE }
            Do.PLAY -> { eng.play(p, what.toIntOrNull()?.coerceIn(0, 100) ?: return Answer.UNKNOWN); Answer.DONE }
            Do.BONUS -> { eng.boon(p, Bonus.named(what) ?: return Answer.UNKNOWN); Answer.DONE }
            else -> Answer.UNKNOWN
        }
    }

    /** Goes to the pal it was picked for, even if that one is waiting by now. Time stands still for a pal that waits. */
    private fun dress(b: Barn, a: Ask, now: Long): Answer {
        val p = (if (':' in a.arg) Species.entries.find { it.name == a.arg.substringAfter(':') }?.let { b.find(it) } else b.pet) ?: return Answer.NOBODY; val name = a.arg.substringBefore(':')
        if (p === b.pet) b.tell(eng.tick(p, now))
        if (a.act == Do.HAT) p.hat = Hat.entries.find { it.name == name } ?: return Answer.UNKNOWN else p.look = Look.entries.find { it.name == name } ?: return Answer.UNKNOWN
        return Answer.DONE
    }

    /** Starts a pal over, or brings back the life before, whether it is out or waiting. The life that ends here stays in the slot. Bringing back goes round: the newest first, and the one that leaves joins the far end, so every life can be reached. An egg nobody has hatched has no life to keep. */
    private fun relive(b: Barn, a: Ask, now: Long): Answer {
        val k = Species.entries.find { it.name == a.arg.substringAfter(':') } ?: return Answer.UNKNOWN; val was = b.find(k) ?: return Answer.NOBODY; val out = was === b.pet; val lives = b.past[k] ?: ArrayList()
        val next = if (a.act == Do.FRESH) eng.ready(k, Look.entries.find { it.name == a.arg.substringBefore(':') } ?: return Answer.UNKNOWN, now, b.legacy) else eng.fetch(lives.removeLastOrNull() ?: return Answer.DONE, now, b.legacy)
        if (out) { eng.tick(was, now); b.news.clear() }
        if (was.stage != Stage.EGG) { if (a.act == Do.FRESH) lives.add(was) else lives.add(0, was) }
        b.past[k] = lives; if (out) b.pet = next else b.parked[k] = next
        return Answer.DONE
    }

    /** `BOBCAT`, `BOBCAT:TEEN` for how a new one starts, or `BOBCAT:TEEN:1766700000000` with the time it was chosen. The pal that was out waits, unchanged. A choice never gets too old to count, but a newer one beats it. */
    private fun swap(b: Barn, a: Ask, now: Long): Answer {
        val w = a.arg.split(':'); val k = Species.entries.find { it.name == w[0] } ?: return Answer.UNKNOWN; val look = Look.entries.find { it.name == w.getOrNull(1) } ?: Look.OWN; val at = w.getOrNull(2)?.toLongOrNull() ?: (a.at * 60_000 + 59_999)
        if (at < b.pickAt) return Answer.OLDER
        b.pickAt = at; if (b.pet?.species == k) return Answer.DONE
        b.pet?.let { eng.tick(it, now); b.parked[it.species] = it }; b.news.clear() // It was about the pal that left.
        b.pet = b.parked.remove(k)?.let { eng.fetch(it, now, b.legacy) } ?: eng.ready(k, look, now, b.legacy)
        return Answer.DONE
    }
}
