package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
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
    override val bite = 24 to 17
    override val wheels = floatArrayOf(-14f, 7f)
    override val wheel = 6f
    override val leg = 0x6FA34D

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val shell = rgb(0x5F7038); val dark = rgb(0x39461F); val line = rgb(0xD9C24A); val skin = rgb(0x6FA34D); val stripe = rgb(0xEDE476); val red = rgb(0xE2452F); val under = rgb(0xF0D67A)
        val tuck = q.trick > 0f; val bask = q.act > 0f; val low = if (!lively || tuck) 4f else 0f; val step = if (q.steps) sin(q.t * 16f) * 3 else 0f; val br = sin(q.t * 1.8f) * .4f
        if (tuck) turn(sin(q.t * 18f) * .16f * q.trick, 0f, -4f)
        val hx = if (tuck) 13f else if (lively) 22f + (if (bask) 2f else 0f) else 18f; val hy = if (tuck) -6f else -15f + low * 1.6f - (if (bask) 5f else 0f) + if (q.chew) sin(q.t * 16f) else 0f
        if (!tuck) {
            l(-19f, -5f + low, -25f, -3f + low + sin(q.t * 4f), skin, 3f, 1f)
            for ((x, d) in listOf(-10f to step, 9f to -step)) { l(x, -6f + low, x + d - 1, -1f, mix(skin, INK, .22f), 6f, 5f) }
            if (bask) l(-13f, -6f, -24f, -9f + sin(q.t * 3f), skin, 5.4f, 4f) else l(-14f, -6f + low, -15f - step, -1f, skin, 6f, 5.4f); l(6f, -6f + low, 6f + step, -1f, skin, 6f, 5.4f); for (x in listOf(-15f - step, 6f + step)) for (i in 0..1) mark(x - 1 + i * 2.4f, -3f, .6f, 2.4f, stripe)
            l(11f, -9f + low, hx - 2, hy + 3, skin, 8f, 7.4f); l(12f, -7.4f + low, hx - 2, hy + 5, stripe, 1.2f)
        }
        e(-3f, -7f + low, 18f, 5f, under); for (i in 0..4) mark(-14f + i * 5.6f, -4.6f + low, 1.4f, 1.6f, dark, .7f)
        e(-3f, -11f + low - br, 18.5f, 11.5f + br, shell); mark(-7f, -17f + low, 10f, 5f, mix(shell, WHITE, .5f), .55f)
        for (i in -1..1) { val cx = -3f + i * 10.5f; for (k in 0..5) { val a = k * PI.toFloat() / 3 + .52f; val b = a + PI.toFloat() / 3; l(cx + cos(a) * 5.4f, -13f + low + abs(i) * 2.4f + sin(a) * 5f, cx + cos(b) * 5.4f, -13f + low + abs(i) * 2.4f + sin(b) * 5f, if (q.path == Path.HYBRID) rgb(0x35E0D0) else line, 1f) }; mark(cx, -13f + low + abs(i) * 2.4f, 2f, 1.8f, dark, .7f) }
        l(-20f, -5.6f + low, 14.6f, -5.6f + low, dark, 2.4f); for (i in 0..6) dot(-18f + i * 5f, -5.6f + low, line)
        e(hx, hy, 8f, 7f, skin); mark(hx - 4.4f, hy + .6f, 3.4f, 1.9f, red); for (d in listOf(-1.8f, 4.4f)) l(hx - 6f, hy + d * .8f + 1.6f, hx + 2f, hy + d + 1.6f, stripe, 1f); mark(hx + 3, hy - 5, 3f, 1.4f, stripe, .7f)
        if (tuck) { e(-1f, -9f + low, 16f, 7f, shell); mark(-1f, -9f + low, 10f, 3f, dark, .3f); e(hx + .6f, hy, 6f, 5f, skin); eyes(Pose(q.t, Mood.OK), hx + 1f, hy, 2.6f, 1.9f); return }
        if (bask && q.metro || bask && q.path == Path.STREETWISE) { l(hx - 5, hy - 1.6f, hx + 8, hy - 1.6f, INK, 1.4f); e(hx - .6f, hy - .8f, 2.8f, 2.2f, INK); e(hx + 5.6f, hy - .8f, 2.6f, 2.2f, INK); dot(hx - 1.6f, hy - 1.8f, WHITE); dot(hx + 4.6f, hy - 1.8f, WHITE) }
        else eyes(if (bask) Pose(q.t, Mood.HAPPY) else q, hx + 2f, hy - 1f, 3.2f, 2.2f, rgb(0xF3F0A0))
        mouth(q, hx + 4.4f, hy + 3.4f); if (bask) air { for (i in 0..4) { val a = -2.6f + i * .5f; val r = 26 + sin(q.t * 5f) * 2; l(-3f + cos(a) * r, -12f + sin(a) * r, -3f + cos(a) * (r + 5), -12f + sin(a) * (r + 5), rgb(0xFFD54A), 1.6f, 1f) } }
        wear(q, hx, hy - 6, 6f, side = true)
    }
}
