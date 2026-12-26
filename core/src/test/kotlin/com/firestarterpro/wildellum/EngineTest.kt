package com.firestarterpro.wildellum

import org.junit.Assert.*
import org.junit.Test

class EngineTest {
    private val e = Engine { ((it / 60) % 24).toInt() }
    private val noon = 1_000 * 1440L + 12 * 60
    private fun hatched(now: Long = noon, k: Species = Species.ROADRUNNER) = e.newEgg(k, now).also { p -> repeat(Engine.HATCH - 1) { assertFalse(e.warm(p, now)) }; assertTrue(e.warm(p, now)) }

    @Test fun `an egg waits until it is warmed`() { val p = e.newEgg(Species.BAT, noon); e.tick(p, noon + 5000); assertEquals(Stage.EGG, p.stage); assertEquals(70f, p.grub) }
    @Test fun `stats fall while awake and rest returns at night`() {
        val p = hatched(); e.tick(p, noon + 180); assertTrue(p.grub < 45); val tired = p.rest
        p.last = noon + 720; e.tick(p, noon + 720 + 240); assertTrue(p.rest > tired)
    }
    @Test fun `a long absence never kills the pet`() { val p = hatched(); e.tick(p, noon + 400 * 1440L); assertTrue(p.grub >= Engine.FLOOR); assertEquals(noon + 400 * 1440L, p.last); assertTrue(p.mess <= 3); assertTrue(e.cure(p)) }
    @Test fun `many short visits equal one long one`() { val a = hatched(); val b = a.copy(); e.tick(a, noon + 600); for (i in 5..600 step 5) e.tick(b, noon + i); assertEquals(a, b) }
    @Test fun `a clock moved back does not break the pet`() { val p = hatched(); e.tick(p, noon - 900); e.tick(p, noon - 800); assertTrue(p.grub > 40) }
    @Test fun `clocking in moves the commute without any steps`() { val p = hatched(); e.clockIn(p, noon); val n = e.tick(p, noon + 30); assertTrue(News.CLOCKED_OUT in n); assertTrue(p.commute >= 50) }
    @Test fun `arriving switches home and empties the commute`() { val p = hatched(); p.commute = 100f; e.arrive(p); assertEquals(Zone.METRO, p.zone); assertEquals(0f, p.commute) }
    @Test fun `where it lives decides what it becomes`() { assertEquals(Path.RANCH_HAND, e.pathFor(80, 20)); assertEquals(Path.STREETWISE, e.pathFor(20, 80)); assertEquals(Path.HYBRID, e.pathFor(50, 50)) }
    @Test fun `a newborn has not leaned either way yet`() = assertEquals(Path.NONE, e.pathFor(0, 0))
    @Test fun `it grows up after three days and can retire after ten`() {
        val p = hatched(); var t = noon; repeat(3 * 24) { t += 60; e.tick(p, t); e.feed(p, Food.BRISKET); e.clean(p) }
        assertEquals(Stage.ADULT, p.stage); assertEquals(Path.RANCH_HAND, p.path); assertFalse(e.canRetire(p, t)); assertTrue(e.canRetire(p, noon + Engine.RETIRE_AT)); assertEquals(1, p.copy(legacy = e.retire(p)).legacyCount)
    }
    @Test fun `manners count only when they were needed`() { val p = hatched(); val h = p.hype; assertFalse(e.callDown(p)); assertTrue(p.hype < h); p.rowdy = true; assertTrue(e.callDown(p)); assertFalse(p.rowdy) }
    @Test fun `a full pet turns food down`() { val p = hatched(); p.grub = 99f; assertFalse(e.feed(p, Food.BRISKET)); assertTrue(e.feed(p, Food.COFFEE)) }
    @Test fun `it says when it will next need something without changing`() { val p = hatched(); val before = p.copy(); val n = e.nextNeed(p, noon); assertNotNull(n); assertTrue(n!!.first in 30..600); assertEquals(before, p) }
    @Test fun `saving and loading gives the same pet back`() { val p = hatched(); e.tick(p, noon + 700); p.legacy = "01,12"; assertEquals(p, Save.read(Save.write(p))); assertNull(Save.read("")); assertNull(Save.read("junk")) }
    @Test fun `every word exists in every language`() { for (l in Lang.entries) { val w = Words(l); for (z in Zone.entries) { listOf(w.feed(z), w.play(z), w.clean(z), w.sleep(z), w.discipline(z), w.health(z), w.focus(z)).forEach { assertTrue(it.isNotBlank()) }; Need.entries.drop(1).forEach { assertTrue(w.need(it, z).isNotBlank()) } }; Games.entries.forEach { assertTrue(w.gameHint(it).isNotBlank()) }; Food.entries.forEach { assertTrue(w.food(it).isNotBlank()); assertNotNull(Icons.food[it]) }; Event.entries.drop(1).forEach { assertTrue(w.event(it).isNotBlank()) } } }

    // ---- the animals ----
    @Test fun `every animal has a file, a voice, a game and names in every language`() {
        assertEquals(Species.entries.toList(), Animals.all.map { it.species }); assertEquals(Species.entries.size, Species.entries.map { it.trait }.distinct().size)
        for (k in Species.entries) for (l in Lang.entries) { val w = Words(l); assertTrue(w.species(k).isNotBlank()); assertTrue(w.knack(k).isNotBlank()); for (p in Path.entries) assertTrue(w.grown(Pet(k, path = p)).isNotBlank()); assertTrue(Synth.render(Animals.of(k).voice).any { it > 3000 }); assertEquals(Zone.RANCH, k.ranchLove.zone); assertEquals(Zone.METRO, k.metroLove.zone) }
    }
    private fun day(k: Species, from: Long = noon - 4 * 60, minutes: Int = 8 * 60, set: (Pet) -> Unit = {}): Pet { val p = hatched(from, k); p.seed = 4; set(p); e.tick(p, from + minutes); return p }
    @Test fun `the roadrunner commutes faster`() = assertTrue(day(Species.ROADRUNNER, minutes = 120).commute > day(Species.MUSTANG, minutes = 120).commute * 1.3f)
    @Test fun `the slider stays rested in daylight`() { val a = (1..20).sumOf { s -> day(Species.SLIDER) { it.seed = s }.rest.toDouble() }; val b = (1..20).sumOf { s -> day(Species.MUSTANG) { it.seed = s }.rest.toDouble() }; assertTrue(a > b + 100) }
    @Test fun `the armadillo digs up snacks`() = assertTrue(day(Species.ARMADILLO).grub > day(Species.MUSTANG).grub)
    @Test fun `mud and late trains miss the jackalope`() {
        fun seen(k: Species): Set<Event> { val all = HashSet<Event>(); for (s in 1..60) for (z in Zone.entries) { val p = hatched(noon - 240, k); p.seed = s; p.zone = z; for (m in 0..480 step 30) { e.tick(p, noon - 240 + m); all += p.event } }; return all }
        val other = seen(Species.MUSTANG); assertTrue(Event.MUD in other && Event.DELAY in other); assertEquals(other - Event.MUD - Event.DELAY, seen(Species.JACKALOPE))
    }
    @Test fun `the fox digs up a snack once it is hungry`() {
        fun left(k: Species, had: Float, minutes: Int): Float { val p = day(k, minutes = minutes) { it.grub = had }; return p.grub }
        assertTrue(left(Species.FOX, 50f, 240) > left(Species.MUSTANG, 50f, 240) + 15f)
        assertEquals("a full fox eats nothing extra", left(Species.MUSTANG, 100f, 120), left(Species.FOX, 100f, 120), .01f)
        assertTrue("it still wants to be fed", left(Species.FOX, 45f, 600) < 45f)
    }
    @Test fun `the bobcat hunts at night`() { val night = noon + 11 * 60; assertTrue(day(Species.BOBCAT, night, 300).grub > 70f); assertTrue(day(Species.MUSTANG, night, 300).grub < 70f) }
    @Test fun `the bunting keeps itself cheerful`() = assertTrue(day(Species.BUNTING).hype > day(Species.MUSTANG).hype)
    @Test fun `the bat perks up at dusk`() { val dusk = noon + 5 * 60; assertTrue(day(Species.BAT, dusk, 240).hype > day(Species.MUSTANG, dusk, 240).hype + 20) }
    @Test fun `heat and storms do not bother the right animals`() {
        fun total(k: Species, f: (Pet) -> Float) = (1..60).sumOf { s -> f(day(k, minutes = 180) { it.seed = s }).toDouble() }
        assertTrue(total(Species.LONGHORN) { it.grub } > total(Species.MUSTANG) { it.grub }); assertTrue(total(Species.LIZARD) { it.hype } > total(Species.MUSTANG) { it.hype })
    }
    @Test fun `the lacy is never rattled by pings`() { for (s in 1..80) assertFalse(day(Species.LACY, minutes = 600) { it.seed = s; it.zone = Zone.METRO }.overstim); assertTrue((1..80).any { s -> day(Species.MUSTANG, minutes = 600) { it.seed = s; it.zone = Zone.METRO }.overstim }) }
    @Test fun `play never tires the mustang`() { val a = hatched(k = Species.MUSTANG); val b = hatched(); e.play(a, 5); e.play(b, 5); assertEquals(90f, a.rest); assertTrue(b.rest < 90f) }
    @Test fun `favourite food cheers it up and the longhorn turns down brisket`() {
        val p = hatched(k = Species.LONGHORN); assertFalse(e.feed(p, Food.BRISKET)); assertEquals(70f, p.grub); p.hype = 20f; e.feed(p, Food.SWEET_TEA); assertEquals(42f, p.hype)
    }
    @Test fun `a pal that waits its turn does not age or go hungry`() {
        val p = hatched(); e.tick(p, noon + 600); e.clockIn(p, noon + 600); val was = p.copy(); val away = 9 * 1440L
        val q = e.fetch(Save.read(Save.write(p))!!, noon + 600 + away, "01"); assertEquals(was.grub, q.grub); assertEquals(was.bornAt + away, q.bornAt); assertEquals("01", q.legacy)
        val news = e.tick(q, noon + 610 + away); assertEquals(was.stage, q.stage); assertFalse(News.EVOLVED in news); assertTrue(e.clockedIn(q, noon + 610 + away))
    }
    @Test fun `a pet saved by version 0_1_0 still loads`() {
        val p = Save.read("species=BAT;stage=TEEN;path=NONE;zone=METRO;bornAt=29969707;last=29971000;warmth=12;grub=55.5;hype=61.0;rest=80.25;mess=1;messClock=40;sick=false;rough=0;rowdy=true;rowdyFor=10;overstim=false;misses=1;manners=2;ranchMin=300;metroMin=500;commute=33.0;asleep=false;clockInUntil=0;clockIns=3;event=NONE;eventUntil=0;seed=99;legacy=02")!!
        assertEquals(Species.BAT, p.species); assertEquals(Stage.TEEN, p.stage); assertEquals(55.5f, p.grub); assertEquals(3, p.clockIns); assertEquals("02", p.legacy); assertEquals(500, p.metroMin)
    }
}
