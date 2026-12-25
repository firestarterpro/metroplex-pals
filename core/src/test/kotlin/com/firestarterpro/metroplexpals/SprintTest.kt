package com.firestarterpro.metroplexpals

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** The PC runs the wide dash, and draws it to preview/. */
class SprintTest {
    private fun run(k: Species = Species.LACY, fps: Int = 30, input: (Sprint, Reins, Float) -> Unit): Sprint { val g = Sprint(k, Stage.ADULT, Path.NONE, 303, 135, Random(5)); val r = Reins(); var t = 0f; while (!g.over && t < 120) { input(g, r, t); g.frame(1f / fps, r); t += 1f / fps }; assertTrue("it ends", t < 75); return g }

    @Test fun `thumbs, feet and the crown all reach a blast-off, and doing nothing is still a trot`() {
        val bot = run { g, r, _ -> g.bot(r) }; val idle = run { _, _, _ -> }; val crown = run { _, r, _ -> r.crown = 5f }; var last = 0; val taps = run { _, r, t -> val b = (t * 5).toInt(); r.act = b != last; last = b }
        println("SPRINT bot=${bot.score}/${bot.dash.boosts}/${bot.eaten} idle=${idle.score}/${idle.dash.boosts} crown=${crown.score}/${crown.dash.boosts} taps=${taps.score}/${taps.dash.boosts}")
        assertTrue(bot.dash.boosts >= 2); assertTrue(crown.dash.boosts >= 2); assertTrue(taps.dash.boosts >= 2); assertEquals(0, idle.dash.boosts); assertTrue(idle.score > 10); assertTrue(bot.score > idle.score * 2); assertTrue(bot.eaten > 3)
    }
    @Test fun `it plays the same on slow and fast screens`() {
        val far = listOf(15, 30, 60, 120).map { fps -> val step = FloatArray(1); run(fps = fps) { _, r, _ -> step[0] += 5f / fps; if (step[0] >= 1f) { step[0] -= 1f; r.steps = 1f } }.far }; println("SPRINT fps $far"); assertTrue("$far", far.max() < far.min() * 1.12f)
        val high = listOf(15, 30, 60, 120).map { fps -> var top = 0f; run(fps = fps) { g, r, t -> r.hold = t in 1f..1.05f; top = maxOf(top, g.up) }; top }; println("SPRINT leap $high"); assertTrue("$high", high.min() > 24 && high.max() < 50 && high.max() - high.min() < 9)
    }
    @Test fun `steps are counted from the motion sensor, and a hand at rest counts none`() {
        for (hz in listOf(1.6f, 2f, 2.8f)) { val s = Stride(); var n = 0; for (i in 0 until 50 * 30) { val t = i / 50f; n += s.hear(.4f, 9.6f + sin(t * hz * 2 * PI.toFloat()) * 3f, 1.2f, .02f) }; println("STRIDE $hz/s: $n in 30 s"); assertEquals("$hz", hz * 30, n.toFloat(), hz * 30 * .12f) }
        val s = Stride(); val r = Random(2); var n = 0; for (i in 0 until 50 * 30) n += s.hear(r.nextFloat() * .4f, 9.6f + r.nextFloat() * .4f, 1f, .02f); assertEquals(0, n)
    }
    @Test fun pictures() {
        val c = Critters(); val o = Px(303, 135); val all = Px(303, 135 * 4)
        for ((i, k) in listOf(Species.LACY, Species.ARMADILLO, Species.LONGHORN, Species.ROADRUNNER).withIndex()) { val g = Sprint(k, Stage.ADULT, Path.NONE, 303, 135, Random(5)); val r = Reins(); var n = 0; while (n++ < 3000) { g.bot(r); g.frame(.033f, r); if (i == 0 && n == 150 || i == 1 && g.up > 24 && g.dash.fast || i == 2 && g.dash.act == Act.WIND && g.dash.at > .8f || i == 3 && g.dash.act == Act.GONE && g.dash.at > .7f) break }; g.draw(o, c, PcArt, listOf(10f, 18.5f, 21f, 20f)[i]); all.blit(o, 0, i * 135) }
        PcArt.save(all, "sprint"); val g = Sprint(Species.BAT, Stage.ADULT, Path.NONE, 303, 135, Random(1)); repeat(400) { val r = Reins(); r.steps = .2f; g.frame(.033f, r) }; val t = System.nanoTime(); repeat(100) { g.draw(o, c, PcArt, 21f) }; println("DRAW sprint ${(System.nanoTime() - t) / 100_000_000f} ms")
    }
}

/** The shared pictures, read straight from the repo. */
object PcArt : Art {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }; private val phone = Strip.read(File(root, "phone/src/main/assets/art/strips.txt").readText()); private val got = HashMap<String, Strip?>()
    private fun open(s: java.io.InputStream): Px { val b = s.use { javax.imageio.ImageIO.read(it) }; val o = Px(b.width, b.height); b.getRGB(0, 0, b.width, b.height, o.a, 0, b.width); for (i in o.a.indices) o.a[i] = if (o.a[i] ushr 24 > 100) rgb(o.a[i]) else 0; return o }
    override fun strip(id: String) = got.getOrPut(id) { val c = Wild.strips[id] ?: phone[id]; if (c == null) null else Strip(open(Wild.picture(id) ?: File(root, "phone/src/main/assets/art/$id.png").inputStream()), c) }
    fun save(o: Px, name: String) { val b = java.awt.image.BufferedImage(o.w * 2, o.h * 2, 1); for (y in 0 until o.h * 2) for (x in 0 until o.w * 2) b.setRGB(x, y, o.a[y / 2 * o.w + x / 2]); File(root, "preview").mkdirs(); javax.imageio.ImageIO.write(b, "png", File(root, "preview/$name.png")) }
}
