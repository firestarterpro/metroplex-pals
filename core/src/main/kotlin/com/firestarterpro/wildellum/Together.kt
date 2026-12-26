package com.firestarterpro.wildellum

import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

/*
 * One animal on the watch, the phone and the website. No Android here, so a test can play all three.
 *
 * - Everyone keeps the newest choice they know of and when it was made. The newest always wins, so it does not matter in which order they meet.
 * - The phone stands in the middle: it talks to the watch over Android's watch link and to the website over the internet. The watch never uses the internet.
 * - Under a random code the website keeps the animal and when it was chosen, the power-up set off last and when, and what the save slots hold. It keeps nothing about who chose it.
 */

/** An animal and when it was chosen, in milliseconds. `who` is the name the website uses, such as `bobcat`. */
data class Choice(val who: String, val at: Long) {
    /** Later wins. Two choices made in the same instant are settled by name, so every device settles them alike. */
    fun beats(o: Choice?) = o == null || at > o.at || at == o.at && who > o.who
    val species get() = Species.entries.find { it.name.lowercase() == who }
    /** What to ask of whoever holds the pal. A new pal starts as `look`, and one that is waiting comes back as it was. */
    /** `like` is this device's own one of that kind, so a pal that is new to the other device starts there at the same age. */
    fun ask(like: Pet?) = ask(if (like?.species == species && like != null) Look.like(like) else ELSEWHERE)
    fun ask(look: Look = ELSEWHERE) = "${who.uppercase()}:$look:$at"
    companion object {
        /** The website draws every pal grown up and at home in both places. A new one that was chosen there starts like that, so it is the same animal and not an egg. */
        val ELSEWHERE = Look.DUAL
        fun of(k: Species, at: Long) = Choice(k.name.lowercase(), at)
    }
}

/** The code that ties a phone and a website together. Whoever knows it can change the animal, set off a power-up and see what the slots hold, and nothing else. */
object Code {
    /** No letters or digits that look alike. Twelve of them are far too many to guess. */
    const val LETTERS = "23456789ABCDEFGHJKMNPQRSTVWXYZ"; const val SIZE = 12
    fun make(r: Random) = String(CharArray(SIZE) { LETTERS[r.nextInt(LETTERS.length)] })
    fun show(s: String) = s.chunked(4).joinToString("-")
    /** Reads a code as someone typed it, or a link with one in it. Null when it is not a whole code. */
    fun read(s: String?): String? = s?.take(300)?.substringAfterLast('=')?.substringAfterLast('/')?.uppercase()?.filter { it != '-' && !it.isWhitespace() }?.takeIf { it.length == SIZE && it.all { c -> c in LETTERS } }
}

/** What this phone knows, and what it has to tell whom. */
class Herd(var choice: Choice? = null) {
    /** Chosen here. A clock that was put back must not make a new choice look old. */
    fun choose(k: Species, now: Long): Choice = Choice.of(k, maxOf(now, (choice?.at ?: 0) + 1)).also { choice = it }
    /** Takes in what someone else chose. True when it was newer. */
    fun hear(c: Choice?): Boolean { if (c == null || c.species == null || c == choice || !c.beats(choice)) return false; choice = c; return true }
    /** A watch that never had a pal gets the one from this phone. True when that settled it. Otherwise the watch's pal is the one to share. */
    fun lend(r: Report?, own: Pet?, at: Long): Boolean { if (choice != null || own == null || r == null || !r.fresh) return false; choice = Choice.of(own.species, maxOf(at, 1)); return true }
    /** What the holder of the pal still has to be asked, or null when it is in step. `out` is who is out there, chosen at `at`. A player who has just put a pal away for good is choosing a new one, so nothing is brought back. */
    fun owed(out: Species?, at: Long): Choice? = choice?.takeIf { it.species != null && it.species != out && it.at > at }
}

/** What the slot of one pal holds on the website, where a life is a forest: the day it is on, its journal pages, and how many forests are kept. */
data class Forest(val day: Int, val pages: Int, val count: Int)

/**
 * The rest of what the website and the apps tell each other: the power-up set off last, and what the save slots hold. Each is one short text with its time in it, and the newest wins.
 * `show` is `PINBALL:1766700000000`, `app` is `1766700000000;fox:adult:2` (how grown, earlier lives) and `web` is `1766700000000;fox:6:170:2` (day, pages, forests). The website's together.js has the same rules.
 * Slots are only shown. Nobody's saves are changed by them.
 */
class Share(var app: String = "", var web: String = "") {
    var show = ""; private set
    private var shownAt = Long.MIN_VALUE / 2; private var watched = 0L
    /** Set off here, or on the watch behind this phone. */
    fun set(b: Bonus, now: Long) { shownAt = now; show = "$b:${maxOf(now, at(show) + 1)}" }
    /** The watch repeats its last power-up in every report, so only a new one counts. True when it does. */
    fun watch(s: Pair<Bonus, Long>?, now: Long): Boolean { val (b, t) = s ?: return false; if (t <= watched) return false; watched = t; if (kotlin.math.abs(now - t) > 2 * FRESH) return false; set(b, now); return true }
    fun slots(l: List<Slot>, now: Long) { val s = l.joinToString(",") { "${it.kind}:${it.stage}:${it.past.coerceAtMost(999)}" }.lowercase(); if (app.isEmpty() || app.substringAfter(';') != s) app = "${maxOf(now, at(app) + 1)};$s" }
    /** What to tell the website. A power-up that could not be sent in time is over, so it stays here. */
    fun out(now: Long) = listOfNotNull(("show" to show).takeIf { show.isNotEmpty() && now - shownAt in 0 until FRESH }, ("app" to app).takeIf { app.isNotEmpty() })
    /** Takes in the answer to `sent`. Gives back a power-up to join in with, if there is one. The website sets a clock that runs ahead back, so what comes back of our own words replaces them. */
    fun hear(a: Site.Answered, sent: List<Pair<String, String>>): Bonus? {
        a.web?.let { web = it }; val mine = sent.toMap()
        a.app?.let { if (mine["app"] == app && it.substringAfter(';') == app.substringAfter(';')) app = it }
        val s = a.show ?: return null; if (mine["show"] == show && s.substringBefore(':') == show.substringBefore(':') && at(s) < at(show)) show = s
        if (at(s) <= at(show)) return null
        show = s; return Bonus.named(s.substringBefore(':'))?.takeIf { a.age in 0 until FRESH }
    }
    /** What the website's slots hold, by pal. */
    fun forests(): Map<Species, Forest> = web.substringAfter(';', "").split(",").mapNotNull { e -> val p = e.split(":"); val k = Species.entries.find { it.name.lowercase() == p[0] }; if (k == null || p.size != 4) null else k to Forest(p[1].toIntOrNull() ?: return@mapNotNull null, p[2].toIntOrNull() ?: return@mapNotNull null, p[3].toIntOrNull() ?: return@mapNotNull null) }.toMap()
    companion object {
        /** A power-up is joined in with for this long after it was set off, in milliseconds. */
        const val FRESH = 30_000L
        private fun at(s: String) = (if (s.firstOrNull()?.isDigit() == true) s.substringBefore(';') else s.substringAfter(':')).toLongOrNull() ?: -1
    }
}

/** The website's side of it, through one small address. */
class Site(private val root: String) {
    /** Tells the website what this device knows and gives back the newest choice anyone has made, or null when it cannot be reached. Waits, so never call it where the screen is drawn. */
    fun swap(code: String, mine: Choice?, more: List<Pair<String, String>> = emptyList()): Answered? = try {
        val c = URL("$root/sync/$code").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 5000; c.readTimeout = 5000; c.requestMethod = "POST"; c.doOutput = true; c.instanceFollowRedirects = false; c.setRequestProperty("Content-Type", "application/json")
            val said = (listOfNotNull(mine?.let { m -> "\"hero\":\"${m.who}\",\"at\":${m.at}" }) + more.map { (k, v) -> "\"$k\":\"$v\"" }).joinToString(",", "{", "}")
            c.outputStream.use { it.write(said.toByteArray()) }
            if (c.responseCode != 200) null else answer(c.inputStream.use { s -> String(s.readNBytes(4000)) })
        } finally { c.disconnect() }
    } catch (e: java.io.IOException) { null }
    /** The website answered. It may not know of any choice yet. `age` is how long ago the power-up reached the website, in milliseconds by its own clock, because the devices' clocks may differ. It is -1 when unknown. */
    class Answered(val choice: Choice?, val show: String? = null, val age: Long = -1, val web: String? = null, val app: String? = null)
    companion object {
        private val hero = Regex("\"hero\"\\s*:\\s*\"([a-z]{2,20})\""); private val at = Regex("\"at\"\\s*:\\s*(\\d{1,15})(?!\\d)")
        private val show = Regex("\"show\"\\s*:\\s*\"([A-Z]{3,12}:\\d{1,15})\""); private val age = Regex("\"age\"\\s*:\\s*(\\d{1,15})(?!\\d)")
        private val web = Regex("\"web\"\\s*:\\s*\"(\\d{1,15};[a-z0-9:,]{0,480})\""); private val app = Regex("\"app\"\\s*:\\s*\"(\\d{1,15};[a-z0-9:,]{0,480})\"")
        private fun Regex.of(s: String) = find(s)?.groupValues?.get(1)
        fun answer(s: String) = Answered(read(s), show.of(s), age.of(s)?.toLongOrNull() ?: -1, web.of(s), app.of(s))
        fun read(s: String): Choice? {
            val who = hero.find(s)?.groupValues?.get(1) ?: return null; val at = at.find(s)?.groupValues?.get(1)?.toLongOrNull() ?: return null
            return Choice(who, at)
        }
    }
}
