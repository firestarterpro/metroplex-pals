package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The Texas horned lizard, or horny toad. Puffs up and, like the real one, squirts from its eyes when startled. Loves a hot day. */
object Lizard : Animal(Species.LIZARD, Say("Horned Lizard", "Spiky Lizard", "Lagarto Cornudo"), Say("Loves the heat", "Loves the heat", "Ama el calor"),
    Say("Prairie Toad", "Prairie Lizard", "Lagarto de Pradera"), Say("Park Toad", "Park Lizard", "Lagarto de Parque"), Say("Metroplex Toad", "Metroplex Horned Lizard", "Lagarto Metroplex")) {
    override val game = Games.FREEZE
    override val buzz = Buzz.SOFT
    override val voice = listOf(Note(3000, 2200, 260, 50, Wave.NOISE), Note(700, 500, 60))
    override val egg = 0xF3DDB4
    override val mark = 0xA8552F
    override val pattern = 2
    override val roam = 10f
    override val bite = 26 to 14
    override val wheels = floatArrayOf(-12f, 9f)
    override val wheel = 6f
    override val leg = 0xD6A668

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val sand = rgb(0xD6A668); val rust = rgb(0x9C4E2E); val pale = rgb(0xF6E6C6); val dark = rgb(0x7A5230); val horn = rgb(0xF0D9B0); val puff = if (q.trick > 0f) sin((1 - q.trick) * 3.14f) else 0f; val sun = q.act > 0f
        val low = if (!lively) 2f else if (sun) 1.4f else 0f; val up = if (q.run) 1f else 0f; val step = if (q.steps) sin(q.t * 24f) * 4 else 0f; val br = sin(q.t * 2f) * .4f + puff * 6
        l(-17f, -6f + low, -27f, -2.6f + sin(q.t * 2f), sand, 7f, 2.6f); l(-27f, -2.6f + sin(q.t * 2f), -33f, -1.4f + sin(q.t * 2f) * 1.6f, sand, 2.4f, 1f); for (i in 0..2) mark(-20f - i * 4f, -4.6f + low, 1f, 3f, rust)
        for ((x, d) in listOf(-9f to -step, 10f to step)) { l(x, -5f + low, x + d + 4, 0f, dark, 4f, 3f) }
        for (i in 0..6) { val x = -17f + i * 5f; val y = -8f + low - br - 7.4f * cos((x + 3) / 17f * 1.35f).coerceAtLeast(0f); poly(horn, x - 2, y + 2.4f, x - 1.4f, y - 3.6f - puff * 2, x + 2, y + 2.4f) }
        e(-3f, -8f + low - br * .4f, 17.5f, 8f + br, sand); mark(-3f, -3f + low, 15f, 3f, pale); mark(-3f, -15f + low - br, 13f, 1.6f, pale, .8f)
        for (i in 0..2) { mark(-12f + i * 9f, -10.6f + low, 3.4f, 2.8f, rust); mark(-12f + i * 9f, -8.6f + low, 2.4f, 1f, pale, .8f) }; for (i in 0..5) poly(horn, -17f + i * 5f, -4.6f + low, -18.6f + i * 5f, -1.6f + low, -14.6f + i * 5f, -4.4f + low)
        for ((x, d) in listOf(-14f to step, 6f to -step)) { l(x, -5f + low, x + d + 2, 0f + up * 0, sand, 4.6f, 3.4f); for (i in 0..2) l(x + d + 2, -.6f, x + d + 4 + i * 1.6f, 0f - i * .4f, sand, 1.2f) }
        val hx = 17f; val hy = -13f + low - puff * 3 - (if (sun) 2f else 0f) + if (q.chew) sin(q.t * 16f) * .8f else 0f
        for ((dx, dy, r) in listOf(Triple(-7f, -3f, 6f), Triple(-5f, -6f, 9f), Triple(-1f, -7f, 9.6f), Triple(-7.4f, 1f, 4.4f))) l(hx + dx, hy + dy, hx + dx - r * .7f, hy + dy - r * (if (dy > 0) .1f else .85f), horn, 3.6f, 1f)
        e(hx, hy, 9f, 7.6f, sand); e(hx + 5, hy + 2.6f, 5.4f, 4.4f, sand); mark(hx + 3, hy + 6, 7f, 2.2f, pale); mark(hx - 3, hy - 4, 4f, 2f, rust, .8f); for (i in 0..2) dot(hx + 8 - i * 2.4f, hy + .8f, dark)
        eyes(if (sun) Pose(q.t, Mood.HAPPY) else if (puff > 0) Pose(q.t, Mood.WILD) else q, hx + 2f, hy - 1.4f, 3.6f, 2.4f, rgb(0xFFF1C4)); mouth(q, hx + 6f, hy + 4f, puff > .2f)
        if (puff > .1f) air { for (i in 0..5) { val k = (q.t * 3f + i / 6f) % 1f; e(hx + 9 + k * 17, hy - 2 - sin(k * 2.6f) * 8 + i % 2 * 2, 1.4f, 1.2f, rgb(0xD43D3D)) } }
        if (sun) air { for (i in 0..2) { val y = -22f - (q.t * 7 + i * 4) % 10; l(-12f + i * 8 + sin(q.t * 5 + i), y, -11f + i * 8 - sin(q.t * 5 + i), y - 3, if (q.metro) rgb(0xFFB52E) else rgb(0xFFE08A), 1f) } }
        wear(q, hx + .6f, hy - 6.4f, 6f, side = true)
    }
}
