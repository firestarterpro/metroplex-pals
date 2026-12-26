package com.firestarterpro.wildellum

/*
 * What the watch and phone say to each other. No Android here, so a pretend link that loses, repeats, delays and shuffles messages can test it.
 *
 * - The watch owns its pals. It publishes a Report; the phone only ever shows a copy.
 * - The phone keeps every request in its Outbox and publishes the whole list until the watch's Report answers it. Nothing has to be sent again by hand and nothing counts twice.
 * - During a shared game both sides send where things stand (Feel, Sense), never what changed, so a lost message costs nothing.
 */

/** Lines of `key<tab>value` under one version line. Unknown keys are skipped, so a newer app can say more. */
object Wire {
    const val VERSION = 1
    fun write(vararg f: Pair<String, Any?>) = "pals $VERSION\n" + f.filter { it.second != null }.joinToString("\n") { "${it.first}\t${it.second.toString().replace('\n', ' ')}" }
    /** Null for anything that is not ours or needs a newer app. */
    fun read(s: String?): Map<String, String>? { val l = s?.split("\n") ?: return null; if (l[0] != "pals $VERSION") return null; return l.drop(1).mapNotNull { val i = it.indexOf('\t'); if (i < 0) null else it.substring(0, i) to it.substring(i + 1) }.toMap() }
    /** True when the other side speaks a later version than this app does. */
    fun newer(s: String?) = (s?.substringBefore('\n')?.removePrefix("pals ")?.toIntOrNull() ?: 0) > VERSION
}

/** Which way each kind of message goes. */
object Paths { const val REPORT = "/pals/report"; const val ASKS = "/pals/asks"; const val FEEL = "/pals/feel"; const val SENSE = "/pals/sense"; const val PING = "/pals/ping"; const val PONG = "/pals/pong" }

/** The watch's word on its pals. `seq` only goes up, so an old copy that turns up late is ignored. It comes from the clock, not from counting, so a watch app that was removed and put back is still heard. */
class Report(val seq: Long, val at: Long, val pet: Pet?, val parked: List<Species>, val done: Map<String, Answer>, val pickAt: Long = 0, val slots: List<Slot> = emptyList(), private val shown: String = "") {
    /** The bonus the watch last set off by hand, and when, in milliseconds. */
    val show: Pair<Bonus, Long>? get() = Bonus.named(shown.substringBefore(':'))?.let { it to (shown.substringAfter(':').toLongOrNull() ?: return null) }
    fun write() = Wire.write("seq" to seq, "at" to at, "pet" to pet?.let { Save.write(it) }, "parked" to parked.joinToString(","), "done" to done.entries.joinToString(",") { "${it.key}:${it.value}" }, "pick" to pickAt, "slots" to slots.joinToString(",") { "${it.kind}:${it.stage}:${it.path}:${it.past}" }, "show" to shown.ifEmpty { null })
    /** False for a watch app from before 0.8.0, which does not say when its pal was picked. Its picks would be undone, so it is left out until it is updated. */
    val knows get() = pickAt >= 0
    /** True for a watch where nobody has picked a pal yet. */
    val fresh get() = pet == null && pickAt == 0L
    /** The watch's choice of animal, or null when no pal is out there. */
    val choice get() = pet?.takeIf { knows }?.let { Choice.of(it.species, pickAt) }
    companion object {
        /** What the phone may know. Workout totals are left out: the phone has no use for them, so they stay on the watch. */
        fun of(b: Barn, seq: Long, now: Long) = Report(seq, now, b.pet?.copy(workouts = 0, workoutMin = 0), b.parked.keys.toList(), b.done.entries.toList().takeLast(300).associate { it.key to it.value.second }, b.pickAt, b.slots(), b.show)
        fun read(s: String?): Report? { val m = Wire.read(s) ?: return null
            return Report(m["seq"]?.toLongOrNull() ?: return null, m["at"]?.toLongOrNull() ?: 0, Save.read(m["pet"]), names(m["parked"]).mapNotNull { n -> Species.entries.find { it.name == n } },
                names(m["done"]).mapNotNull { e -> Answer.entries.find { it.name == e.substringAfter(':') }?.let { e.substringBefore(':') to it } }.toMap(), m["pick"]?.toLongOrNull() ?: -1, names(m["slots"]).mapNotNull(::slot), m["show"].orEmpty()) }
        private fun slot(s: String): Slot? { val p = s.split(":"); return Slot(Species.entries.find { it.name == p[0] } ?: return null, Stage.entries.find { it.name == p.getOrNull(1) } ?: return null, Path.entries.find { it.name == p.getOrNull(2) } ?: Path.NONE, p.getOrNull(3)?.toIntOrNull()?.coerceAtLeast(0) ?: 0) }
        internal fun names(s: String?) = s.orEmpty().split(",").filter { it.isNotEmpty() }
    }
}

/** The phone's requests that the watch has not answered yet. `me` tells two phones apart. */
class Outbox(private val me: String, text: String? = null) {
    val waiting = ArrayList<Ask>(); private var next = 1L; private var seen = -1L
    init { Wire.read(text)?.let { m -> next = m["next"]?.toLongOrNull() ?: 1; waiting += list(m["asks"]) } }
    /** The time is part of the id, so a phone app restored from a backup never reuses one the watch has already answered. Past a hundred, the oldest pat goes first. */
    fun add(act: Do, arg: String, now: Long): Ask { if (waiting.size >= 100) waiting.remove(waiting.firstOrNull { it.act == Do.PET } ?: waiting[0]); return Ask("$me.$now-${next++}", act, arg, now).also { waiting += it } }
    /** What to publish, and what to keep on the phone. */
    fun write(friends: List<String> = emptyList(), sync: Boolean = false) = Wire.write("next" to next, "friends" to friends.joinToString(","), "sync" to if (sync) 1 else null, "asks" to waiting.joinToString(",") { "${it.id}|${it.act}|${it.arg}|${it.at}" })
    /** Takes the answers out of a report. Null when the report is old news. */
    fun hear(r: Report): List<Pair<Ask, Answer>>? {
        if (r.seq <= seen) return null
        seen = r.seq; val got = waiting.mapNotNull { a -> r.done[a.id]?.let { a to it } }; waiting -= got.map { it.first }.toSet(); return got
    }
    /** Lets go of requests that are too old to count, and says which. The watch would turn them down too. A choice of pal never gets too old. */
    fun drop(now: Long): List<Ask> { val old = waiting.filter { it.act != Do.SWAP && now - it.at > Care.STALE }; waiting -= old.toSet(); return old }
    companion object { fun list(s: String?) = Report.names(s).mapNotNull { e -> val p = e.split("|"); if (p.size != 4) null else Do.entries.find { it.name == p[1] }?.let { Ask(p[0], it, p[2], p[3].toLongOrNull() ?: 0) } }
        fun read(s: String?) = list(Wire.read(s)?.get("asks"))
        /** True once the player has said on the phone that all devices share one pal. */
        fun sync(s: String?) = Wire.read(s)?.get("sync") == "1"
        /** The wild animals that live on the phone's ranch, so they can visit the watch's too. */
        fun friends(s: String?) = Report.names(Wire.read(s)?.get("friends")).filter { Wild.of(it) != null } }
}

/** Which shared game is open on the phone. */
enum class Outing { NONE, EXPLORE, TRAIL, ARCADE, DASH }

/** From the wrist: totals since `since`, which changes when the watch had to start counting again. `heard` is the newest Sense it had by then. `calm` is 0 to 1 and comes from how still the watch is, never from a heart rate. */
data class Feel(val game: Long, val seq: Long, val crown: Float, val tilt: Float, val taps: Int, val calm: Float, val since: Long = 0, val heard: Long = 0) {
    fun write() = Wire.write("game" to game, "seq" to seq, "crown" to crown, "tilt" to tilt, "taps" to taps, "calm" to calm, "since" to since, "heard" to heard)
    companion object { fun read(s: String?): Feel? { val m = Wire.read(s) ?: return null; fun f(k: String) = m[k]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f
        return Feel(m["game"]?.toLongOrNull() ?: return null, m["seq"]?.toLongOrNull() ?: return null, f("crown"), f("tilt").coerceIn(-20f, 20f), m["taps"]?.toIntOrNull() ?: 0, f("calm").coerceIn(0f, 1f), m["since"]?.toLongOrNull() ?: 0, m["heard"]?.toLongOrNull() ?: 0) } }
}

/** To the wrist: what to feel. `beat` is beats a minute, `near` 0 to 1. `hits` counts one-off buzzes, and `buzz` is the latest. `friend` has just hopped over. */
data class Sense(val game: Long, val seq: Long, val scene: Outing, val beat: Float = 0f, val near: Float = 0f, val who: String = "", val hits: Int = 0, val buzz: Buzz = Buzz.TICK, val friend: String = "", val score: Int = 0) {
    fun write() = Wire.write("game" to game, "seq" to seq, "scene" to scene, "beat" to beat, "near" to near, "who" to who, "hits" to hits, "buzz" to buzz, "friend" to friend, "score" to score)
    companion object { fun read(s: String?): Sense? { val m = Wire.read(s) ?: return null; fun f(k: String) = m[k]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: 0f
        return Sense(m["game"]?.toLongOrNull() ?: return null, m["seq"]?.toLongOrNull() ?: return null, Outing.entries.find { it.name == m["scene"] } ?: Outing.NONE, f("beat").coerceIn(0f, 240f), f("near").coerceIn(0f, 1f), m["who"].orEmpty(),
            m["hits"]?.toIntOrNull() ?: 0, Buzz.entries.find { it.name == m["buzz"] } ?: Buzz.TICK, m["friend"].orEmpty(), m["score"]?.toIntOrNull() ?: 0) } }
}

/** Tells when the watch's answers are old news. With Bluetooth off, messages queue up and arrive many seconds late, while Android may still call the watch near. */
class Lag {
    private val at = LongArray(64); private var last = 0L
    fun sent(seq: Long, now: Long) { last = seq; at[(seq % 64).toInt()] = now }
    /** True when something sent well over a second ago had not been heard yet. `heard` is the newest message the watch says it had. */
    fun late(heard: Long, now: Long) = heard < last && (last - heard >= 64 || now - at[((heard.coerceAtLeast(0) + 1) % 64).toInt()] > 1500)
}

/** Turns the wrist's totals back into what happened since last time. Late and repeated messages change nothing; a lost one is made up by the next. After a longer silence it starts afresh, or every turn made meanwhile would land at once. What was held up often comes in a bunch, so it only listens for a moment before anything counts again. */
class Wrist {
    private var last: Feel? = null; private var crown = 0f; private var taps = 0; private var age = 99f; private var waited = 0f; private var rest = 0f
    var tilt = 0f; private set
    var calm = 1f; private set
    /** False when the watch has gone quiet, so the phone's own controls take over. */
    val live get() = age < 1.5f
    fun hear(f: Feel, game: Long) {
        if (f.game != game) return
        val was = last; if (was != null && f.seq <= was.seq) return
        val from = was?.takeIf { it.since == f.since }
        if (if (was == null) waited > 1.5f else !live) rest = .25f
        if (rest <= 0f) { crown += f.crown - (from?.crown ?: 0f); taps += (f.taps - (from?.taps ?: 0)).coerceAtLeast(0) }
        last = f; tilt = f.tilt; calm = f.calm; age = 0f
    }
    /** For the start of a game, so nothing left over from the last one counts. */
    fun clear() { last = null; crown = 0f; taps = 0; waited = 0f; rest = 0f }
    fun frame(dt: Float) { age += dt; waited += dt; rest -= dt }
    fun crown() = crown.also { crown = 0f }
    fun tapped() = (taps > 0).also { taps = 0 }
}

/** How still a hand is, from 0 to 1: quick to drop when it moves, slow to come back. Buzzing shakes the sensor, so those moments do not count. */
class Still {
    var calm = 1f; private set
    private var x = 0f; private var y = 0f; private var z = 0f; private var on = false
    fun hear(ax: Float, ay: Float, az: Float, dt: Float, buzzing: Boolean = false) {
        val move = if (on) kotlin.math.abs(ax - x) + kotlin.math.abs(ay - y) + kotlin.math.abs(az - z) else 0f
        x = ax; y = ay; z = az; on = true; if (buzzing) return
        val want = (1.15f - move * .55f).coerceIn(0f, 1f); calm += (want - calm) * (dt * if (want < calm) 7f else 1.3f).coerceAtMost(1f)
    }
}
