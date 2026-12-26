package com.firestarterpro.wildellum

import org.junit.Assert.*
import org.junit.Test

/** The pals' pictures, made by tools/pal_art.py. */
class PalsTest {
    private val names = listOf("stand", "blink", "glad", "sad", "walk1", "walk2", "fast", "act", "trick", "rest", "asleep")
    private val ages = listOf(Stage.BABY, Stage.KID, Stage.TEEN, Stage.ADULT)

    @Test fun everyPalHasEveryPictureAtEveryAge() {
        for (sp in Species.entries) { val look = Album.of(Animals.of(sp)); for (g in ages) for (n in names) {
            val s = look.shot(g, n); var on = 0
            for (y in 0 until s.h) for (x in 0 until s.w) if (s.at(x, y, 0) != 0) on++
            assertTrue("$sp $g $n is nearly empty: $on", on > 60)
            assertTrue("$sp $g $n does not fit its canvas", s.left >= -Brush.FX && s.left + s.w <= Brush.W - Brush.FX && -s.top <= Brush.FY)
        } }
    }

    @Test fun palsGrow() {
        for (sp in Species.entries) { val look = Album.of(Animals.of(sp)); val tall = ages.map { look.shot(it, "stand").h }; assertEquals("$sp", tall.sorted().distinct(), tall) }
    }

    /** Tall poses, leaps and hops must stay inside the canvas. */
    @Test fun noPalLosesItsHead() {
        val c = Critters()
        for (sp in Species.entries) for (g in ages) for (i in 0..40) { val t = i * .05f; val k = 1 - i / 41f
            for ((what, q) in listOf("trick" to Pose(t, stage = g, trick = k), "act" to Pose(t, stage = g, act = k), "run" to Pose(t, stage = g, run = true), "gallop" to Pose(t, stage = g, run = true, gallop = true), "glad" to Pose(t, Mood.HAPPY, g))) {
                val o = c.draw(sp, q); assertTrue("$sp $g $what is cut off at $k", (0 until o.w).all { o.a[it] == 0 }) } }
    }

    /** Neon coats change colors, never the shape. */
    @Test fun aNeonCoatKeepsTheShape() {
        for (sp in Species.entries) { val s = Album.of(Animals.of(sp)).shot(Stage.ADULT, "stand"); for (k in 0..3) for (y in 0 until s.h) for (x in 0 until s.w) assertEquals("$sp dye $k at $x,$y", s.at(x, y, 0) == 0, s.at(x, y, k) == 0) }
    }

    /** A watch has little time per frame, so drawing must stay cheap. */
    @Test fun drawingIsQuick() {
        val c = Critters(); val o = Px(Scenes.N, Scenes.N); val q = { t: Float -> Pose(t, Mood.OK, Stage.ADULT, Path.HYBRID, run = true) }
        repeat(300) { c.put(o, Species.LACY, q(it / 30f), 56f, 98) }
        val t = System.nanoTime(); repeat(1000) { c.put(o, Species.LACY, q(it / 30f), 56f, 98) }; val ms = (System.nanoTime() - t) / 1e9
        println("one pal: %.3f ms".format(ms)); assertTrue("one pal takes $ms ms", ms < 5)
    }
}
