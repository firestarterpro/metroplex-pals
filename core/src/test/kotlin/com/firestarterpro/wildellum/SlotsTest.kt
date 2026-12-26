package com.firestarterpro.wildellum

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Every pal is a save slot, and starting over never erases what was in it. */
class SlotsTest {
    private val eng = Engine { 12 }; private val care = Care(eng)
    private fun barn(k: Species = Species.LACY) = Barn(eng.ready(k, Look.TEEN, 0)).also { it.pet!!.manners = 1 }
    private fun reopen(b: Barn) = Barn(Save.read(b.pet?.let { Save.write(it) }), b.parked.mapValuesTo(LinkedHashMap()) { Save.read(Save.write(it.value))!! }, b.legacy).also { n -> n.readDone(b.doneText()); n.pickAt = b.pickAt; for ((k, l) in b.past) n.past[k] = Save.readAll(Save.writeAll(l)) }

    @Test fun `starting over keeps the old life, and it comes back as it was`() {
        val b = barn(); b.pickAt = 7; assertEquals(Answer.DONE, care.apply(b, Ask("1", Do.FRESH, "OWN:LACY", 10), 10)); assertEquals(Stage.EGG, b.pet!!.stage); assertEquals(1, b.lives(Species.LACY)); assertEquals(7, b.pickAt)
        val c = reopen(b); care.apply(c, Ask("2", Do.BACK, ":LACY", 5000), 5000); val p = c.pet!!
        assertEquals(Stage.TEEN, p.stage); assertEquals(1, p.manners); assertEquals(0, c.lives(Species.LACY)); assertTrue("time stood still", eng.tick(p, 5010).isEmpty()); assertEquals(Stage.TEEN, p.stage)
    }
    @Test fun `every earlier life can be reached, and none is ever lost`() {
        val b = barn(); for (i in 2..4) { care.apply(b, Ask("$i", Do.FRESH, "KID:LACY", 0), 0); b.pet!!.manners = i }
        assertEquals(3, b.lives(Species.LACY)); val seen = ArrayList<Int>(); for (i in 1..4) { care.apply(b, Ask("b$i", Do.BACK, ":LACY", 0), 0); seen += b.pet!!.manners; assertEquals(3, b.lives(Species.LACY)) }; assertEquals(listOf(3, 2, 1, 4), seen)
    }
    @Test fun `a pal that waits can be started over without coming out, and one that is not here cannot`() {
        val b = barn(); care.apply(b, Ask("1", Do.SWAP, "BAT:KID:5", 0), 0); care.apply(b, Ask("2", Do.FRESH, "BABY:LACY", 0), 0); assertEquals(Species.BAT, b.pet!!.species); assertEquals(Stage.BABY, b.parked[Species.LACY]!!.stage); assertEquals(1, b.lives(Species.LACY)); assertEquals(0, b.lives(Species.BAT))
        assertEquals(Answer.NOBODY, care.apply(b, Ask("3", Do.FRESH, "OWN:FOX", 0), 0)); assertEquals(Answer.UNKNOWN, care.apply(b, Ask("4", Do.FRESH, "OWN:DRAGON", 0), 0)); assertEquals(Answer.UNKNOWN, care.apply(b, Ask("5", Do.FRESH, "OLD:LACY", 0), 0)); assertEquals(1, b.lives(Species.LACY))
    }
    @Test fun `all twelve slots hold a pal and its earlier life at once`() {
        val b = Barn(); for ((i, k) in Species.entries.withIndex()) { care.apply(b, Ask("s$i", Do.SWAP, "$k:ADULT:${i + 1}".replace("ADULT", "DUAL"), 0), 0); care.apply(b, Ask("f$i", Do.FRESH, "TEEN:$k", 0), 0) }
        val s = Report.read(Report.of(reopen(b), 1, 0).write())!!.slots; assertEquals(12, s.size); assertEquals(Species.entries.map { Slot(it, Stage.TEEN, Path.NONE, 1) }, s)
    }
    @Test fun `an unhatched egg is not kept, and bringing back with nothing kept changes nothing`() {
        val b = Barn(eng.newEgg(Species.BAT, 0)); care.apply(b, Ask("1", Do.FRESH, "KID:BAT", 0), 0); assertEquals(0, b.lives(Species.BAT)); val p = b.pet; care.apply(b, Ask("2", Do.BACK, ":BAT", 0), 0); assertSame(p, b.pet)
    }
    @Test fun `a request from the phone counts once, however often the watch hears it`() {
        for (seed in 1..40) { val r = Random(seed); var b = barn(); val box = Outbox("p"); box.add(Do.FRESH, "KID:LACY", 0); box.add(Do.BACK, ":LACY", 1); box.add(Do.FRESH, "BABY:LACY", 2); val m = box.write(); repeat(1 + r.nextInt(6)) { care.work(b, Outbox.read(m), 3); if (r.nextBoolean()) b = reopen(b) }
            assertEquals(Stage.BABY, b.pet!!.stage); assertEquals(2, b.lives(Species.LACY)); box.hear(Report.read(Report.of(b, 1, 3).write())!!); assertTrue(box.waiting.isEmpty()) }
    }
    @Test fun `a retired pal keeps its slot and earns one star only`() {
        val p = eng.ready(Species.FOX, Look.CITY, 0); val t = Engine.RETIRE_AT + 100; assertTrue(eng.canRetire(p, t)); p.retired = true; assertFalse(eng.canRetire(Save.read(Save.write(p))!!, t)); assertFalse(Save.read("species=FOX;stage=ADULT")!!.retired)
    }
    @Test fun `apps from before the slots are understood`() {
        val old = Report.of(barn(), 1, 0).write().lines().filterNot { it.startsWith("slots") }.joinToString("\n"); assertTrue(Report.read(old)!!.slots.isEmpty())
    }
    @Test fun `every card of the walkthrough is written in all three languages, and short on the watch`() {
        for (c in Tour.phone + Tour.wrist() + Tour.wrist(false)) for (s in listOf(c.title) + c.text) for (w in listOf(s.tx, s.en, s.es)) assertTrue(w.isNotBlank())
        for (c in Tour.wrist() + Tour.wrist(false)) { assertEquals(3, c.text.size); for (s in c.text) for (w in listOf(s.tx, s.en, s.es)) assertTrue(w, w.length <= 21) }
    }
}
