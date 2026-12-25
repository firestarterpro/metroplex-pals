package com.firestarterpro.metroplexpals

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI

/** Draws every pal as a strip of frames for the website, facing left like the rest of its art. tools/share_art.py turns the strips into its sprite files. */
class ShareArtTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }

    @Test fun strips() {
        val c = Critters(); val dir = File(root, "preview/web").apply { mkdirs() }; val step = (2 * PI / 14 / 6).toFloat()
        for (k in Species.entries) {
            fun q(t: Float, mood: Mood = Mood.OK, trick: Float = 0f, run: Boolean = false, act: Float = 0f) = Pose(t, mood, Stage.ADULT, Path.HYBRID, trick = trick, run = run, zone = Zone.METRO, act = act)
            val tags = linkedMapOf(
                "idle" to listOf(q(1f), q(1.35f), q(1.7f), q(3.75f)), "move" to List(6) { q(10f + it * step, run = true) }, "jump" to listOf(q(10f + step * 1.5f, run = true)),
                "act" to List(5) { q(1f + it * .2f, act = .15f + it * .17f) }, "happy" to listOf(q(1f, Mood.HAPPY, .8f), q(1.2f, Mood.HAPPY, .6f)), "sad" to listOf(q(1f, Mood.SAD)), "sleep" to listOf(q(1f, Mood.SLEEP), q(1.6f, Mood.SLEEP)))
            val n = tags.values.sumOf { it.size }; val o = Px(Brush.W * n, Brush.H); var x = 0
            for (p in tags.values.flatten()) { o.blit(c.draw(k, p), x, 0, flipX = true); x += Brush.W }
            assertTrue("$k drew nothing", o.a.any { it != 0 })
            val b = ByteArray(o.a.size * 4); var i = 0; for (v in o.a) { b[i++] = (v shr 16).toByte(); b[i++] = (v shr 8).toByte(); b[i++] = v.toByte(); b[i++] = (v ushr 24).toByte() }
            File(dir, "pal-${k.name.lowercase()}.rgba").writeBytes(b)
            var at = 0; File(dir, "pal-${k.name.lowercase()}.txt").writeText("${Brush.W} ${Brush.H} $n ${Brush.W - 1 - Brush.FX.toInt()} ${Brush.FY.toInt()}\n" + tags.entries.joinToString("\n") { (t, f) -> "$t " + f.indices.joinToString(" ") { "${at + it}" }.also { at += f.size } })
        }
    }
}
