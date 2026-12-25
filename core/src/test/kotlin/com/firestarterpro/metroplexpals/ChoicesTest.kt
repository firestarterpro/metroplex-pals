package com.firestarterpro.metroplexpals

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

/** The things a player can choose, and working out together. */
class ChoicesTest {
    private val e = Engine { ((it / 60) % 24).toInt() }
    private val noon = 1_000 * 1440L + 12 * 60
    private val year = listOf(31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31).flatMapIndexed { m, d -> (1..d).map { (m + 1) * 100 + it } }

    @Test fun `a day is never in two seasons and only late summer has none`() {
        for (d in year) assertTrue("$d", Season.entries.count { s -> s.spans.any { d in it } } <= 1)
        assertEquals((726..731) + (801..831) + (901..910), year.filter { Season.on(it) == null })
        assertEquals(Season.WINTER, Season.on(1225)); assertEquals(Season.NEW_YEAR, Season.on(1226)); assertEquals(Season.NEW_YEAR, Season.on(103))
    }
    @Test fun `every season is announced once a year`() {
        val told = ArrayList<String>(); var log = ""; var day = 1225; var y = 2026
        for (i in 0 until 10) { val next = Season.nextStart(day); if (next <= day) y++; day = next; val k = Season.key(day, y)!!; Season.tell(log, k)?.let { told += k; log = it } }
        assertEquals("$told", Season.entries.size + 1, told.size); assertEquals(Season.entries.toSet(), told.map { Season.valueOf(it.substringBefore("-")) }.toSet())
        assertEquals("New Year's Eve and New Year's Day are one season", Season.key(1231, 2026), Season.key(101, 2027))
    }
    @Test fun `holiday art can be off, in season or one season for good`() {
        val july = 704; val city = Zone.METRO; fun s(x: Scenery, md: Int, h: Float, z: Zone = city) = x.season(md, h, z)
        assertNull(s(Scenery(Show.OFF), july, 20f)); assertNull(s(Scenery(), july, 12f)); assertEquals(Season.SUMMER, s(Scenery(), july, 20f)); assertEquals(Season.SUMMER, s(Scenery(Show.ALL_DAY), july, 12f))
        assertNull(s(Scenery(Show.ALL_DAY), 805, 12f)); assertNull(s(Scenery(Show.ALL_DAY), july, 12f, Zone.RANCH))
        for (md in listOf(july, 805, 1225)) for (z in Zone.entries) assertEquals(Season.WINTER, s(Scenery(Show.ALWAYS, Season.WINTER), md, 12f, z))
        for (x in Scenery.all) assertEquals(x, Scenery.read(x.code)); assertEquals(Scenery(), Scenery.read(null)); assertEquals(Scenery(), Scenery.read("ALWAYS:GONE"))
    }
    @Test fun `a pal can still start as an egg`() {
        val p = e.ready(Species.LACY, Look.OWN, noon); assertEquals(Stage.EGG, p.stage); assertEquals(e.newEgg(Species.LACY, noon), p)
    }
    @Test fun `a pal can start at any age and grows on from there`() {
        for (k in Species.entries) for (l in Look.entries - Look.OWN) {
            val p = e.ready(k, l, noon); assertEquals(l.stage, p.stage); assertEquals(l.path, p.path)
            val fresh = p.copy(); e.tick(p, noon + 10); assertEquals("does not jump an age", fresh.stage, p.stage); assertEquals(fresh.path, p.path); assertFalse(e.canRetire(p, noon + 10))
            if (l.stage == Stage.ADULT) assertEquals("its days match its style", l.path, e.pathFor(p.ranchMin, p.metroMin))
        }
        val baby = e.ready(Species.LACY, Look.BABY, noon); e.tick(baby, noon + 70); assertEquals(Stage.KID, baby.stage)
    }
    @Test fun `dressing up changes nothing but the picture`() {
        val a = e.ready(Species.BAT, Look.KID, noon); val b = a.copy(look = Look.CITY, hat = Hat.WITCH)
        assertEquals(Stage.ADULT, b.seenStage); assertEquals(Path.STREETWISE, b.seenPath); assertEquals(Stage.KID, a.seenStage)
        e.tick(a, noon + 2000); e.tick(b, noon + 2000); assertEquals(a, b.copy(look = a.look, hat = a.hat))
        assertEquals("an egg stays an egg", Stage.EGG, e.newEgg(Species.BAT, noon).copy(look = Look.CITY).seenStage)
    }
    @Test fun `choices are saved with the pal`() { val p = e.ready(Species.BAT, Look.DUAL, noon).copy(look = Look.BABY, hat = Hat.SANTA, workouts = 3, workoutMin = 71); assertEquals(p, Save.read(Save.write(p))) }
    @Test fun `picked weather holds until it is let go`() {
        val mine = Engine { 12 }; val p = mine.ready(Species.BAT, Look.KID, noon); for (w in Weather.entries) { mine.sky = w; for (i in 0L..50L) assertEquals(w, mine.weather(p, noon + i * 180)) }
        mine.sky = null; assertTrue((0L..50L).map { mine.weather(p, noon + it * 180) }.toSet().size > 1)
    }
    @Test fun `every pal can play every game`() {
        val c = Critters(); val o = Px(Scenes.N, Scenes.N)
        for (k in Species.entries) for (g in Games.entries) { val m = Moves(); val x = MiniGame.of(e.ready(k, Look.TEEN, noon), Random(4), g); while (!x.over && x.time < 200) { x.bot(m); x.frame(.05f, m); if ((x.time * 20).toInt() % 40 == 0) x.draw(o, c, x.time) }; assertTrue("$k $g", x.over && x.score > 0) }
    }

    @Test fun `the pal lands once for every heartbeat`() {
        for (bpm in listOf(60, 95, 128, 172)) for (fps in listOf(15, 30)) {
            val h = Heart(); repeat(fps * 5) { h.hear(bpm); h.frame(1f / fps) }; val from = h.step; val t0 = h.beats; repeat(fps * 60) { h.hear(bpm); h.frame(1f / fps) }
            assertEquals("$bpm at $fps", bpm.toFloat(), h.beats - t0, 1.5f)
            assertEquals("one hop a beat", bpm.toFloat(), (h.step - from) * 14 / PI.toFloat(), 1.5f)
        }
        assertTrue("feet are down on the beat", abs(kotlin.math.sin(3 * Heart.HOP * 14f)) < .001f)
    }
    @Test fun `a lost pulse eases to a steady pace and nonsense is ignored`() {
        val h = Heart(); assertFalse(h.live); h.hear(150); repeat(100) { h.frame(.05f) }; assertTrue(h.live); assertEquals(150f, h.bpm, 1f)
        for (v in listOf(0, -5, 900)) h.hear(v); repeat(400) { h.frame(.05f) }; assertFalse(h.live); assertEquals(Heart.EASY, h.bpm, 1f)
    }
    /** Runs a dash for some seconds with a pulse (0 for none) and steps a minute. Hands back every cue on the way. */
    private fun dash(d: Dash, seconds: Int, bpm: Int, pace: Float, h: Heart = Heart()): List<Cue> {
        val all = ArrayList<Cue>(); repeat(seconds * 30) { if (bpm > 0) h.hear(bpm); d.steps(pace / 60 / 30); h.frame(1 / 30f); d.frame(1 / 30f, h); all += d.cues; d.cues.clear(); assertTrue(d.spin >= 0 && d.fill in 0f..1f && d.blur in 0f..1.01f) }; return all
    }
    @Test fun `a pulse of 100 is enough to go cartoon fast`() {
        val calm = Dash(); assertEquals(emptyList<Cue>(), dash(calm, 30, 80, 0f)); assertFalse(calm.fast); assertEquals(Effort.WARM, calm.effort)
        val d = Dash(); assertEquals(listOf(Cue.FAST), dash(d, 15, 101, 0f)); assertTrue(d.fast); val easy = d.power
        dash(d, 15, 101, 150f); assertTrue("steps add speed", d.power > easy + .3f)
        val hard = Dash(); dash(hard, 15, 150, 0f); assertEquals(Effort.PEAK, hard.effort)
    }
    @Test fun `steps make up for a calm pulse or none`() { for (bpm in listOf(0, 75)) { val d = Dash(); dash(d, 20, bpm, 110f); assertTrue("pulse $bpm", d.fast) } }
    @Test fun `steps fill a boost that ends where it began, and the next one takes more`() {
        val d = Dash(); val first = d.full; val cues = dash(d, 60, 110, 120f)
        assertEquals(listOf(Cue.FAST, Cue.NEAR, Cue.WIND, Cue.ZOOM, Cue.LAP, Cue.BACK), cues.take(6)); assertTrue(d.boosts >= 1); assertTrue(d.full > first)
        val h = Heart(); while (d.act != Act.RUN) dash(d, 1, 60, 0f, h); dash(d, 15, 60, 0f, h); assertEquals("back in the middle", 0f, d.x, 1.5f)
        val rest = Dash(); dash(rest, 15, 60, 0f); assertEquals(0f, rest.x, .01f); assertEquals(0f, rest.charge, .01f)
    }
    @Test fun `tapping at a desk gets there too`() { val d = Dash(); val h = Heart(); val all = ArrayList<Cue>(); repeat(30) { d.steps(3f); all += dash(d, 1, 0, 0f, h) }; assertTrue(Cue.ZOOM in all) }
    @Test fun `a fast heart on a bike fills the boost without steps`() { assertTrue(Cue.ZOOM in dash(Dash(), 100, 130, 0f)) }
    @Test fun `a workout only ever helps`() {
        val p = e.ready(Species.LACY, Look.KID, noon).also { it.hype = 40f }; val before = p.copy(); e.workout(p, 0); assertEquals(before, p)
        e.workout(p, 25); assertTrue(p.hype > before.hype && p.commute > before.commute); assertEquals(before.grub, p.grub); assertEquals(before.rest, p.rest); assertEquals(1, p.workouts); assertEquals(25, p.workoutMin)
        val hour = before.copy(); val all = before.copy(); e.workout(hour, 60); e.workout(all, 400); assertEquals(hour.hype, all.hype); assertEquals(hour.commute, all.commute)
    }
    @Test fun `a brisk walk is noticed and a stroll is not`() {
        fun walk(perMin: Int, bunch: Int): Pair<String, Long> { var log = ""; var t = noon * 60_000; repeat(30 / bunch) { log = Spotter.add(log, t, t + bunch * 60_000L, perMin.toLong() * bunch); t += bunch * 60_000L }; return log to t }
        for (bunch in listOf(1, 5, 15)) { walk(115, bunch).let { (l, t) -> assertTrue("brisk, $bunch", Spotter.brisk(l, t)) }; walk(60, bunch).let { (l, t) -> assertFalse("stroll, $bunch", Spotter.brisk(l, t)) } }
        val (log, end) = walk(115, 1); assertTrue("the log stays short", log.split(";").size <= 11); assertFalse("old steps do not count", Spotter.brisk(log, end + 5 * 60_000)); assertFalse(Spotter.brisk("", end)); assertFalse(Spotter.brisk("junk;1:2", end))
    }
    @Test fun `new words exist in every language`() {
        for (l in Lang.entries) { val w = Words(l); val all = Scenery.all.map { w.scenery(it) } + Look.entries.flatMap { listOf(w.look(it, true), w.look(it, false)) } + Hat.entries.map { w.of(it.title) } + Season.entries.map { w.seasonHere(it) } + Games.entries.map { w.game(it) } +
            Light.entries.map { w.light(it) } + (Weather.entries + null).map { w.sky(it) } + Effort.entries.map { w.effort(it, true) } + Zone.entries.map { w.workout(it) } + listOf(w.effort(Effort.WARM, false), w.noPulse(), w.privacy(), w.workoutHint(), w.workedOut(0), w.workedOut(9), w.spotted("Lacy"), w.startAs(), w.style())
            for (x in all) assertTrue("$l $all", x.isNotBlank()) }
    }
}
