package com.firestarterpro.wildellum

import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

/*
 * One animal on the watch, the phone and the website. No Android here, so a test can play all three.
 *
 * - Everyone keeps the newest choice they know of and when it was made. The newest always wins, so it does not matter in which order they meet.
 * - The phone stands in the middle: it talks to the watch over Android's watch link and to the website over the internet. The watch never uses the internet.
 * - The website keeps three things under a random code: the animal, when it was chosen, and nothing about who chose it.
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

/** The code that ties a phone and a website together. Whoever knows it can change the animal and nothing else. */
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

/** The website's side of it, through one small address. */
class Site(private val root: String) {
    /** Tells the website what this device knows and gives back the newest choice anyone has made, or null when it cannot be reached. Waits, so never call it where the screen is drawn. */
    fun swap(code: String, mine: Choice?): Answered? = try {
        val c = URL("$root/sync/$code").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 5000; c.readTimeout = 5000; c.requestMethod = "POST"; c.doOutput = true; c.instanceFollowRedirects = false; c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write((if (mine == null) "{}" else """{"hero":"${mine.who}","at":${mine.at}}""").toByteArray()) }
            if (c.responseCode != 200) null else Answered(read(c.inputStream.use { s -> String(s.readNBytes(2000)) }))
        } finally { c.disconnect() }
    } catch (e: java.io.IOException) { null }
    /** The website answered. It may not know of any choice yet. */
    class Answered(val choice: Choice?)
    companion object {
        private val hero = Regex("\"hero\"\\s*:\\s*\"([a-z]{2,20})\""); private val at = Regex("\"at\"\\s*:\\s*(\\d{1,15})(?!\\d)")
        fun read(s: String): Choice? {
            val who = hero.find(s)?.groupValues?.get(1) ?: return null; val at = at.find(s)?.groupValues?.get(1)?.toLongOrNull() ?: return null
            return Choice(who, at)
        }
    }
}
