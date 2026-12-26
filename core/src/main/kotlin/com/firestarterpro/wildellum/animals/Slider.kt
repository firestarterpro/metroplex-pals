package com.firestarterpro.wildellum

import kotlin.math.cos
import kotlin.math.sin

/** A red-eared slider: the little turtle on every log at White Rock Lake. Tucks in and spins when tapped; the sun keeps it rested. */
object Slider : Animal(Species.SLIDER, Say("Red-Eared Slider", "Red-Eared Slider", "Tortuga"), Say("Solar powered", "Solar powered", "Energía solar"),
    Say("Creek Slider", "Creek Slider", "Tortuga del Arroyo"), Say("Lake Slider", "Lake Slider", "Tortuga del Lago"), Say("Skyline Slider", "Skyline Slider", "Tortuga Skyline")) {
    override val game = Games.BALANCE
    override val buzz = Buzz.SOFT
    override val voice = listOf(Note(420, 900, 60, 50, Wave.SOFT), Note(520, 1050, 60, 90, Wave.SOFT), Note(380, 800, 80, 40, Wave.SOFT))
    override val egg = 0xEDF0E2
    override val mark = 0x7FA04E
    override val pattern = 1
    override val roam = 9f
    override val bite = 30 to 19
    override val wheels = floatArrayOf(-16f, 9f)
    override val wheel = 6f
    override val leg = 0x6E7F34

    override fun Brush.trick(q: Pose) { turn(sin(q.t * 18f) * .16f * q.trick, 0f, -4f); show(this@Slider, q, "trick") }
    override fun Brush.act(q: Pose) {
        show(this@Slider, q, "act")
        if (q.metro || q.path == Path.STREETWISE) Album.of(this@Slider).shot(q.stage, "act").eye?.let { val k = when (q.stage) { Stage.BABY -> .62f; Stage.KID -> .76f; Stage.TEEN -> .9f; else -> 1.05f }; val x = it.x / k; val y = it.y / k; air { l(x - 7, y - 1.6f, x + 5, y - 1.6f, INK, 1.4f); e(x + .4f, y, 3.4f, 2.8f, INK); dot(x - .8f, y - 1.4f, WHITE) } }
        air { for (i in 0..4) { val a = -2.75f + i * .42f; val r = 30 + sin(q.t * 5f) * 2; l(-6f + cos(a) * r, -10f + sin(a) * r, -6f + cos(a) * (r + 5), -10f + sin(a) * (r + 5), rgb(0xFFD54A), 1.6f, 1f) } }
    }
    override fun dyeOf(q: Pose) = if (q.path == Path.HYBRID) 1 else 0
    /** Neon: the lines on its shell glow. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if (h in 38f..56f && s > .6f && v > .6f) mix(INK, rgb(0x35E0D0), v) else c }
}
