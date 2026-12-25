package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Pounces when tapped. Finds its own supper at night, when its eyes light up in the city. */
object Bobcat : Animal(Species.BOBCAT, Say("Bobcat", "Bobcat", "Gato Montés"), Say("Hunts at night", "Hunts at night", "Caza de noche"),
    Say("Ranch Bob", "Ranch Bobcat", "Montés del Rancho"), Say("Alley Bob", "Alley Bobcat", "Montés Callejero"), Say("Neon Bobcat", "Neon Bobcat", "Montés Neón")) {
    override val game = Games.POUNCE
    override val buzz = Buzz.PURR
    override val voice = listOf(Note(520, 860, 140, 0, Wave.SQUARE, .02f), Note(860, 420, 330, 70, Wave.SQUARE, .04f), Note(200, 160, 220, 40, Wave.NOISE))
    override val egg = 0xE6BE8A
    override val mark = 0x5C3A26
    override val roam = 13f
    override val bite = 25 to 24
    override val wheels = floatArrayOf(-10f, 8f)
    override val wheel = 8f
    override val leg = 0xCB8F55

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val neon = q.path == Path.HYBRID; val coat = rgb(0xCB8F55); val dark = rgb(0x9A6336); val pale = rgb(0xF7E9D2); val spot = if (neon) rgb(0x35E0D0) else rgb(0x613B26); val low = if (!lively) 11f else 0f
        val prowl = q.act > 0f; val leap = if (q.trick > 0f) sin((1 - q.trick) * 3.14f) else 0f; val dip = if (prowl) 5f else 0f; val st = if (q.run || prowl) q.t * (if (prowl) 6f else 20f) else 0f
        if (leap > 0) turn(-.3f * leap, -10f, -4f); val j = -leap * 9; val wag = sin(q.t * (if (prowl) 9f else 3f)) * 2
        l(-16f, -21f + low + dip + j, -23f, -24f + low + dip + j + wag, coat, 5f, 4.4f); e(-24f, -24.6f + low + dip + j + wag, 2.6f, 2.6f, INK); mark(-20f, -20f + low + dip + j, 2.6f, 1.4f, pale)
        if (low == 0f) for ((i, x) in listOf(-8f, 10f, -13f, 5f).withIndex()) {
            val far = i < 2; val c = if (far) dark else coat; val sw = if (q.whirl) 0f else if (st != 0f) sin(st + (if (x > 0) 1.8f else 0f) + (if (far) .8f else 0f)) * 5 else if (leap > 0) (if (x > 0) 8f else -7f) * leap else 0f
            l(x, -14f + dip + j, x + sw * .5f, -7f + dip * .4f + j, c, 6.4f, 5f); l(x + sw * .5f, -7f + dip * .4f + j, x + sw, -1.4f + j * .8f, c, 4.8f, 4.2f); e(x + sw + 1.4f, -.8f + j * .8f, 3.6f, 2.1f, if (far) mix(pale, INK, .25f) else pale); if (!far) mark(x + sw * .5f, -8f + dip * .4f + j, 3f, .8f, spot, .9f)
        } else { e(9f, -3f, 8f, 3f, coat); e(15f, -2.4f, 3f, 2f, pale); e(-10f, -6f, 8f, 6f, dark) }
        e(-4f, -19f + low + dip + j, 15.6f, 8.4f, coat); mark(-3f, -12.6f + low + dip + j, 12f, 3f, pale); mark(-6f, -25f + low + dip + j, 9f, 2.4f, WHITE, .2f)
        for ((x, y) in listOf(-14f to -21f, -10f to -17f, -8f to -23f, -4f to -19f, -1f to -24f, 2f to -17f, -13f to -15f, 5f to -22f)) mark(x, y + low + dip + j, 1.6f, 1.2f, spot, .9f)
        val hx = 14f; val hy = -31f + low * 1.6f + dip * 1.7f + j * 1.1f + if (q.chew) sin(q.t * 15f) else sin(q.t * 1.7f) * .5f
        collar(q, 9.6f, -23f + low * 1.2f + dip + j, 6.6f, .3f)
        for (d in listOf(-1f, 1f)) { val fl = if (lively && (q.t + d) % 3.6f < .3f) 1.6f * d else 0f; poly(coat, hx + d * 2.4f, hy - 6, hx + d * 9 + fl, hy - 15, hx + d * 10, hy - 3); poly(rgb(0xE9A9A0), hx + d * 5f, hy - 7, hx + d * 8.4f + fl, hy - 12, hx + d * 8.6f, hy - 5); l(hx + d * 9 + fl, hy - 14, hx + d * 10.6f + fl, hy - 19.4f, INK, 1.6f, 1f)
            poly(pale, hx + d * 7, hy - 1, hx + d * 14, hy + 5, hx + d * 9.4f, hy + 5.4f, hx + d * 10, hy + 9.4f, hx + d * 3, hy + 6); l(hx + d * 9, hy + 1, hx + d * 11, hy + 4.4f, spot, 1.2f) }
        e(hx, hy, 10.6f, 9f, coat); mark(hx, hy + 5.4f, 6.4f, 4.2f, pale); for (d in listOf(-1f, 1f)) { mark(hx + d * 4.6f, hy + .6f, 3.8f, 4f, pale, .75f); l(hx + d * 2.2f, hy - 8, hx + d * 3f, hy - 5, spot, 1.4f) }; l(hx, hy - 8.4f, hx, hy - 5.4f, spot, 1.4f)
        val glow = q.dark > .5f && (q.metro || neon); eyes(q, hx, hy - .4f, 4.7f, 2.9f, if (glow) rgb(0xB8FF5C) else rgb(0xE8DC6A), slit = true)
        e(hx, hy + 3f, 1.7f, 1.2f, rgb(0xE07A80)); mouth(q, hx, hy + 5.4f); for (d in listOf(-1f, 1f)) for (i in 0..1) l(hx + d * 6, hy + 4.4f + i * 1.6f, hx + d * 9.4f, hy + 4f + i * 2.4f, WHITE, 1f)
        wear(q, hx, hy - 8, 7f)
    }
}
