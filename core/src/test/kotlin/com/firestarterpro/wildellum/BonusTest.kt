package com.firestarterpro.wildellum

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** The PC plays every bonus: well, badly and not at all, and checks that none can do harm. */
class BonusTest {
    private val eng = Engine { 12 }
    private fun run(b: Bonus, k: Species, seed: Int, far: Boolean = false, dt: Float = .033f, input: (Stunt, Moves, Int) -> Unit): Stunt {
        val g = Stunt(b, Pet(k, Stage.TEEN, zone = if (seed % 2 == 0) Zone.RANCH else Zone.METRO), Random(seed), far); val m = Moves(); val o = Px(Scenes.N, Scenes.N); val c = Critters(); var i = 0; var was = 0
        while (!g.over) { input(g, m, i); g.frame(dt, m); if (i % 9 == 0) { o.a.fill(INK); g.draw(o, c, i * dt); assertTrue("$b left a hole", o.a.all { it ushr 24 == 255 }) }; assertTrue("$b lost points", g.score >= was); was = g.score; i++; assertTrue("$b never ends", i < 4000) }
        return g
    }
    @Test fun `every pal has a bonus of its own, in the order of the slots`() { assertEquals(Species.entries.toList(), Bonus.entries.take(12).map { it.own }); assertTrue(Bonus.entries.drop(12).all { it.own == null }); for (k in Species.entries) { assertEquals(k, Bonus.of(k).own); assertEquals(Bonus.entries.toSet(), Bonus.list(k).toSet()); assertEquals(Bonus.of(k), Bonus.list(k)[0]) } }
    @Test fun `every bonus runs to its end, whatever the hands do`() {
        for (b in Bonus.entries) for (far in listOf(false, true)) {
            val k = Species.entries[b.ordinal % 12]; val idle = run(b, k, 1, far) { _, _, _ -> }.score; val bot = run(b, k, 2, far) { g, m, _ -> g.bot(m) }.score; val r = Random(3)
            run(b, k, 3, far, .2f) { _, m, i -> m.tilt = r.nextFloat() * 40 - 20; m.crown = r.nextFloat() * 400 - 200; m.drag = r.nextFloat() * 113; if (i % 2 == 0) m.taps += r.nextFloat() * 113 to r.nextFloat() * 113 }
            println("BONUS $b far=$far idle=$idle bot=$bot"); if (!far) assertTrue("$b gives nothing to play with", bot >= 2)
        }
    }
    @Test fun `any pal can use any bonus`() { for (k in Species.entries) for (b in Bonus.entries) { val g = Stunt(b, Pet(k, Stage.ADULT), Random(4)); val m = Moves(); val o = Px(114, 114).also { it.a.fill(INK) }; repeat(40) { g.bot(m); g.frame(.1f, m) }; g.draw(o, Critters(), 1f) } }
    @Test fun `a bonus only ever helps`() {
        for (b in Bonus.entries) for (e in listOf(Event.NONE, Event.MUD, Event.DELAY)) {
            val p = Pet(Species.FOX, Stage.TEEN, grub = 50f, hype = 50f, rest = 50f, mess = 2, commute = 40f, event = e, eventUntil = 99, asleep = true, sick = true); val was = p.copy(); eng.boon(p, b); eng.treats(p, 7)
            assertTrue("$b", p.grub >= was.grub && p.hype >= was.hype && p.rest >= was.rest && p.mess <= was.mess && p.commute >= was.commute); if (b.tidy) assertEquals(0, p.mess); if (b.hurry > 0) assertNotEquals(Event.DELAY, p.event)
            assertEquals(was, p.copy(grub = was.grub, hype = was.hype, rest = was.rest, mess = was.mess, commute = was.commute, event = was.event, eventUntil = was.eventUntil))
        }
        val egg = Pet(Species.BAT); val was = egg.copy(); eng.boon(egg, Bonus.DOWNPOUR); eng.treats(egg, 9); assertEquals(was, egg)
    }
    @Test fun `the phone can set one off on the watch, once`() {
        val b = Barn(Pet(Species.BAT, Stage.TEEN, hype = 20f, last = 100, bornAt = 0)); val a = Ask("p.1", Do.BONUS, "SONAR", 100); val care = Care(eng)
        assertTrue(care.work(b, listOf(a), 100)); assertEquals(Answer.DONE, b.done["p.1"]?.second); val h = b.pet!!.hype; care.work(b, listOf(a), 100); assertEquals(h, b.pet!!.hype, 0f); assertEquals(Answer.UNKNOWN, care.apply(b, Ask("p.2", Do.BONUS, "NOPE", 100), 100))
        val box = Outbox("p"); box.add(Do.BONUS, "HATTOSS", 100); assertEquals(listOf(Do.BONUS to "HATTOSS"), Outbox.read(box.write()).map { it.act to it.arg }); assertEquals(Answer.EGG, care.apply(Barn(Pet(Species.BAT)), a, 100))
    }
    @Test fun `the watch can tell the phone what it set off`() { val r = Report.read(Report.of(Barn(Pet(Species.BAT, Stage.TEEN)).also { it.show = "SONAR:1234" }, 5, 1).write()); assertEquals(Bonus.SONAR to 1234L, r!!.show); assertNull(Report.read(Report.of(Barn(Pet(Species.BAT)), 5, 1).write())!!.show) }
    @Test fun `midnight only turns the sky`() { val g = Stunt(Bonus.MIDNIGHT, Pet(Species.FOX, Stage.TEEN), Random(1)); val m = Moves(); assertEquals(12f, g.hour(12f)); repeat(40) { g.frame(.05f, m); g.hour(12f) }; assertEquals(23f, g.hour(12f)); assertEquals(12f, g.hour(23f)); assertEquals(12f, Stunt(Bonus.PINBALL, Pet(), Random(1)).hour(12f)) }

    /** Three moments of every bonus, to look at. */
    @Test fun pictures() {
        val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }; val art = Hat.entries.filter { it.res.isNotEmpty() }.associateWith { hat(root, it.res) }
        for ((part, l) in Bonus.entries.chunked(10).withIndex()) {
            val sheet = Px(6 * 116, 5 * 116)
            for ((i, b) in l.withIndex()) { val k = b.own ?: Species.entries[(b.ordinal * 5) % 12]; val z = if (b.ordinal % 2 == 0) Zone.RANCH else Zone.METRO; val g = Stunt(b, Pet(k, Stage.ADULT, zone = z), Random(6), hats = { art[it] }); val m = Moves(); val c = Critters(); var shot = 0; val at = if (b == Bonus.CATAPULT) listOf(1.2f, 1.75f, 6.3f) else if (b == Bonus.HATTOSS) listOf(.8f, 4f, 6f) else listOf(if (b == Bonus.MIDNIGHT) .4f else 1.6f, 5.3f, 10.7f)
                while (shot < 3) { g.bot(m); g.frame(.033f, m); if (g.time >= at[shot]) { val o = Px(114, 114); val h = g.hour(13f); if (z == Zone.RANCH) Scenes.ranch(o, 1f, h, Weather.CLEAR) else Scenes.metro(o, 1f, h, Weather.CLEAR); g.draw(o, c, g.time); Scenes.ring(o, .8f, .5f, .6f, .4f, z, .1f); for (y in 0 until 114) for (x in 0 until 114) if ((x - 56.5f) * (x - 56.5f) + (y - 56.5f) * (y - 56.5f) > 57 * 57) o.a[y * 114 + x] = INK; sheet.blit(o, (i % 2 * 3 + shot) * 116, i / 2 * 116); shot++ } } }
            val out = java.nio.ByteBuffer.allocate(8 + sheet.a.size * 4); out.putInt(sheet.w * 65536 + sheet.h); out.putInt(2); for (v in sheet.a) out.putInt((v shl 8) or (v ushr 24)); File(root, "preview").mkdirs(); File(root, "preview/bonus-${part + 1}.rgba").writeBytes(out.array())
        }
    }
    private fun hat(root: File, name: String): Px { val b = Class.forName("javax.imageio.ImageIO").getMethod("read", File::class.java).invoke(null, File(root, "app/src/main/res/drawable-nodpi/$name.png")); val i = Int::class.java; val w = b.javaClass.getMethod("getWidth").invoke(b) as Int; val h = b.javaClass.getMethod("getHeight").invoke(b) as Int; return cut(b.javaClass.getMethod("getRGB", i, i, i, i, IntArray::class.java, i, i).invoke(b, 0, 0, w, h, null, 0, w) as IntArray, w, h) }
}
