package com.firestarterpro.wildellum

import com.sun.net.httpserver.HttpServer
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.InetSocketAddress
import kotlin.random.Random

/** One animal on the watch, the phone and the website, over links that lose, repeat, delay and shuffle. */
class TogetherTest {
    private class Bad<T>(val r: Random, val lose: Int = 35) { private val air = ArrayList<Pair<Int, T>>()
        fun send(t: Int, s: T) { if (r.nextInt(100) >= lose) air += t + r.nextInt(12) to s; if (r.nextInt(100) < 30) air += t + r.nextInt(30) to s }
        fun take(t: Int): List<T> { val got = air.filter { it.first <= t }.shuffled(r); air -= got.toSet(); return got.map { it.second } } }
    private val eng = Engine { 12 }

    /** The watch: it owns the pal. */
    private inner class Watch(k: Species?) { var barn = Barn(k?.let { eng.ready(it, Look.KID, 0) }); private val care = Care(eng); private var seq = 0L
        fun pick(k: Species, ms: Long) { val at = maxOf(ms, barn.pickAt + 1); care.apply(barn, Ask("here", Do.SWAP, "$k:KID:$at", ms / 60_000), ms / 60_000) }
        fun hear(s: String, ms: Long) { care.work(barn, Outbox.read(s), ms / 60_000) }
        fun report(ms: Long) = Report.of(barn, ++seq, ms / 60_000).write()
        /** Closed and opened again. */
        fun reopen() { val b = barn; barn = Barn(Save.read(Save.write(b.pet!!)), b.parked.mapValuesTo(LinkedHashMap()) { Save.read(Save.write(it.value))!! }, b.legacy).also { it.readDone(b.doneText()); it.pickAt = b.pickAt } } }
    /** The phone in the middle. The same steps as the phone app's Together. */
    private class Phone { val herd = Herd(); var box = Outbox("p"); var report: Report? = null
        fun pick(k: Species, ms: Long) { box.add(Do.SWAP, herd.choose(k, ms).ask(Look.KID), ms / 60_000) }
        fun hear(s: String, ms: Long) { val r = Report.read(s)!!; box.hear(r) ?: return; report = r; herd.hear(r.choice); owe(ms) }
        fun told(c: Choice?, ms: Long) { if (herd.hear(c)) owe(ms) }
        private fun owe(ms: Long) { val r = report ?: return; val c = herd.owed(r.pet?.species, r.pickAt) ?: return; if (box.waiting.none { it.act == Do.SWAP && it.arg.endsWith(":${c.at}") }) box.add(Do.SWAP, c.ask(), ms / 60_000) }
        fun reopen() { box = Outbox("p", box.write()) } }

    @Test fun `whoever picks last, all three end up with that animal, whatever the links do`() {
        for (seed in 1..80) {
            val r = Random(seed); val watch = Watch(Species.LONGHORN); val phone = Phone(); var service: Choice? = null; var web: Choice? = null; var last = Species.LONGHORN
            val down = Bad<String>(r); val up = Bad<String>(r); val ask = Bad<Choice?>(r); val reply = Bad<Choice?>(r)
            for (t in 0 until 1100) { val ms = 1_800_000_000_000 + t * 1000L
                if (t < 500 && r.nextInt(25) == 0) { last = Species.entries.random(r); when (r.nextInt(3)) { 0 -> watch.pick(last, ms); 1 -> phone.pick(last, ms); else -> { web = Choice.of(last, maxOf(ms, (web?.at ?: 0) + 1)) } } }
                if (t % 7 == 0) down.send(t, phone.box.write(sync = true)); for (m in down.take(t)) watch.hear(m, ms)
                if (t % 9 == 0) up.send(t, watch.report(ms)); for (m in up.take(t)) phone.hear(m, ms)
                if (t % 11 == 0) ask.send(t, phone.herd.choice); for (c in ask.take(t)) { if (c != null && c.beats(service)) service = c; reply.send(t, service) }; for (c in reply.take(t)) phone.told(c, ms)
                if (t % 13 == 0) { web?.let { if (it.beats(service)) service = it }; web = service }
                if (r.nextInt(80) == 0) watch.reopen(); if (r.nextInt(80) == 0) phone.reopen()
            }
            assertEquals("seed $seed watch", last, watch.barn.pet!!.species); assertEquals("seed $seed phone", last, phone.herd.choice!!.species); assertEquals("seed $seed website", last, web!!.species); assertTrue("seed $seed", phone.box.waiting.isEmpty())
        }
    }
    @Test fun `a choice made hours ago still counts, but never beats a newer one`() {
        val w = Watch(Species.LACY); w.pick(Species.BAT, 5_000_000); val box = Outbox("p"); box.add(Do.SWAP, "BOBCAT:DUAL:4999999", 83); w.hear(box.write(), 40_000_000)
        assertEquals(Species.BAT, w.barn.pet!!.species); assertEquals(listOf(Answer.OLDER), box.hear(Report.read(w.report(40_000_000))!!)!!.map { it.second })
        box.add(Do.SWAP, "BOBCAT:DUAL:5000001", 83); w.hear(box.write(), 90_000_000); assertEquals(Species.BOBCAT, w.barn.pet!!.species); assertEquals(5_000_001, w.barn.pickAt); assertTrue(box.drop(100_000).isEmpty())
    }
    @Test fun `no pal is lost when another device picks, and one that waits comes back as it was`() {
        val w = Watch(Species.LONGHORN); w.barn.pet!!.manners = 7; val egg = Barn(eng.newEgg(Species.LONGHORN, 0)); val c = Care(eng)
        c.apply(w.barn, Ask("1", Do.SWAP, "BAT:DUAL:10", 0), 0); assertEquals(Stage.ADULT, w.barn.pet!!.stage); c.apply(w.barn, Ask("2", Do.SWAP, "LONGHORN:DUAL:20", 0), 0); assertEquals(7, w.barn.pet!!.manners); assertEquals(Stage.KID, w.barn.pet!!.stage)
        c.apply(egg, Ask("1", Do.SWAP, "BAT:DUAL:10", 0), 0); assertEquals(Stage.EGG, egg.parked[Species.LONGHORN]!!.stage)
    }
    @Test fun `a pal put away for good is not brought back by an older choice`() {
        val h = Herd(Choice.of(Species.BAT, 100)); assertNull(h.owed(null, 200)); assertEquals(Species.BAT, h.owed(null, 50)!!.species); assertNull(h.owed(Species.BAT, 50))
        assertFalse(h.hear(Choice("dragon", 900))); assertFalse(h.hear(Choice.of(Species.LACY, 99))); assertFalse(h.hear(null)); assertTrue(h.hear(Choice.of(Species.LACY, 101))); assertEquals(102, h.choose(Species.BAT, 5).at)
        assertTrue(Choice("bat", 5).beats(null)); assertTrue(Choice("lacy", 5).beats(Choice("bat", 5))); assertFalse(Choice("bat", 5).beats(Choice("bat", 5)))
    }
    @Test fun `playing on the phone cheers up the watch's pal, once`() {
        val w = Watch(Species.LACY); w.barn.pet!!.hype = 20f; val box = Outbox("p"); box.add(Do.PLAY, "80", 0); val m = box.write(); w.hear(m, 0); val after = w.barn.pet!!.hype; assertTrue(after > 20f); w.hear(m, 0); assertEquals(after, w.barn.pet!!.hype)
        assertEquals(Answer.UNKNOWN, Care(eng).apply(w.barn, Ask("9", Do.PLAY, "lots", 0), 0))
    }
    @Test fun `apps from before syncing are understood, and sync is off until someone turns it on`() {
        assertFalse(Outbox.sync(Outbox("p").write())); assertTrue(Outbox.sync(Outbox("p").write(sync = true))); assertFalse(Outbox.sync("pals 1\nnext\t1\nasks\t"))
        val old = Watch(Species.BAT).report(0).lines().filterNot { it.startsWith("pick") }.joinToString("\n"); val r = Report.read(old)!!; assertFalse(r.knows); assertNull(r.choice); assertEquals(Species.BAT, r.pet!!.species); assertEquals(Choice.of(Species.BAT, 0), Report.read(Watch(Species.BAT).report(0))!!.choice)
    }
    @Test fun `a code can be typed any way, and nothing else passes for one`() {
        val c = Code.make(Random(3)); assertEquals(12, c.length); for (s in listOf(c, Code.show(c), Code.show(c).lowercase(), " ${c.chunked(4).joinToString(" ")} ", "wildellum://sync/$c", "https://x.test/#sync=$c")) assertEquals(s, c, Code.read(s))
        for (s in listOf(null, "", c.drop(1), c + "A", c.replaceRange(0, 1, "0"), c.replaceRange(0, 1, "<"), "wildellum://sync/")) assertNull(s, Code.read(s))
    }
    @Test fun `the website is asked with the choice only, and nothing it says can do harm`() {
        val said = ArrayList<String>(); var answer = 200 to "{}"; val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/") { x -> said += x.requestMethod + " " + x.requestURI + " " + String(x.requestBody.readBytes()); val b = answer.second.toByteArray(); x.sendResponseHeaders(answer.first, b.size.toLong()); x.responseBody.use { it.write(b) } }; s.start()
        try { val site = Site("http://127.0.0.1:${s.address.port}"); assertNull(site.swap("ABCDEFGHJKMN", null)!!.choice); answer = 200 to """{"hero":"bat","at":17}"""; assertEquals(Choice("bat", 17), site.swap("ABCDEFGHJKMN", Choice.of(Species.LACY, 9))!!.choice)
            assertEquals(listOf("POST /sync/ABCDEFGHJKMN {}", """POST /sync/ABCDEFGHJKMN {"hero":"lacy","at":9}"""), said)
            for (junk in listOf("", "<html>", """{"hero":"bat"}""", """{"hero":"../x","at":1}""", """{"at":99999999999999999999,"hero":"bat"}""")) { answer = 200 to junk; assertNull(junk, site.swap("ABCDEFGHJKMN", null)!!.choice) }; for (c in listOf(302, 404, 500, 503)) { answer = c to "{}"; assertNull(site.swap("ABCDEFGHJKMN", null)) }
        } finally { s.stop(0) }
        assertNull(Site("http://127.0.0.1:1").swap("ABCDEFGHJKMN", null))
    }

    /** Nobody is asked anything: the first report settles whose pal is shared. */
    @Test fun `watch and phone agree by themselves on first meeting`() {
        fun meet(watch: Watch, own: Pet?, choice: Choice? = null): Phone { val p = Phone(); p.herd.choice = choice; for (i in 1..3) { val r = Report.read(watch.report(i * 60_000L))!!; p.herd.hear(r.choice) || p.herd.lend(r, own, 0); p.box.hear(r)
            p.herd.owed(r.pet?.species, r.pickAt)?.let { c -> if (p.box.waiting.isEmpty()) p.box.add(Do.SWAP, c.ask(own), i.toLong()) }; watch.hear(p.box.write(sync = true), i * 60_000L) }; return p }
        val kid = eng.ready(Species.BAT, Look.KID, 0)
        // both have one: the watch's, whether or not it was picked by an app that kept the time
        val old = Watch(Species.LACY); assertEquals(Species.LACY, meet(old, kid).herd.choice!!.species); assertEquals(Species.LACY, old.barn.pet!!.species); assertTrue(old.barn.parked.isEmpty())
        // a new watch gets the phone's, as old as it is there
        val new = Watch(null); assertTrue(Report.read(new.report(0))!!.fresh); meet(new, kid); assertEquals(Species.BAT, new.barn.pet!!.species); assertEquals(Stage.KID, new.barn.pet!!.stage)
        val picked = Watch(null); meet(picked, eng.ready(Species.SLIDER, Look.TEEN, 0), Choice.of(Species.SLIDER, 77)); assertEquals(Species.SLIDER, picked.barn.pet!!.species); assertEquals(Stage.TEEN, picked.barn.pet!!.stage)
        // nobody has one: both wait for the player
        val none = Watch(null); assertNull(meet(none, null).herd.choice); assertNull(none.barn.pet)
        // put away for good on the watch: the player is choosing, so the phone's does not jump in
        val gone = Watch(Species.LACY); gone.pick(Species.LACY, 5_000); gone.barn.pet = null; val r = Report.read(gone.report(0))!!; assertFalse(r.fresh); assertFalse(Herd().lend(r, kid, 9_000))
        for (l in Look.entries) if (l != Look.OWN) assertEquals(l, Look.like(eng.ready(Species.BAT, l, 0)))
    }

    /** A watch and a phone against a running copy of the website's sync service, taking turns with a real browser. Runs only when WILD_SITE and WILD_CODE are set. The browser joins with the code, waits for the bat, picks the slider, and waits for the mustang and the bobcat. */
    @Test fun `with the real website`() {
        val root = System.getenv("WILD_SITE"); val code = System.getenv("WILD_CODE"); assumeTrue(root != null && code != null)
        val site = Site(root); val watch = Watch(Species.LONGHORN); val phone = Phone()
        fun round() { val ms = System.currentTimeMillis(); watch.hear(phone.box.write(sync = true), ms); phone.hear(watch.report(ms), ms); val a = site.swap(code, phone.herd.choice); assertNotNull("the service did not answer", a); phone.told(a!!.choice, ms); watch.hear(phone.box.write(sync = true), ms); phone.hear(watch.report(ms), ms) }
        fun until(k: Species) { val end = System.currentTimeMillis() + 90_000; while (watch.barn.pet!!.species != k) { assertTrue("still ${watch.barn.pet!!.species}, not $k", System.currentTimeMillis() < end); round(); Thread.sleep(700) }; assertEquals(k, phone.herd.choice!!.species); println("LIVE watch and phone have $k") }
        watch.pick(Species.BAT, System.currentTimeMillis()); round(); until(Species.BAT)
        until(Species.SLIDER)
        phone.pick(Species.MUSTANG, System.currentTimeMillis()); round(); until(Species.MUSTANG); Thread.sleep(25_000)
        watch.pick(Species.BOBCAT, System.currentTimeMillis()); round(); until(Species.BOBCAT)
    }
}
