package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Maverick Mustang. Rears up when tapped, and never wears out from playing. */
object Mustang : Animal(Species.MUSTANG, Say("Maverick Mustang", "Mustang", "Mustang"), Say("Plays all day", "Never tires of play", "Juega sin cansarse"),
    Say("Ranch Mav", "Ranch Mustang", "Mustang del Rancho"), Say("Rodeo Mav", "Rodeo Mustang", "Mustang de Rodeo"), Say("Metroplex Mav", "Metroplex Mustang", "Mustang Metroplex")) {
    override val game = Games.RUN
    override val buzz = Buzz.GALLOP
    override val voice = listOf(Note(900, 1300, 120, 0, Wave.SQUARE, .1f), Note(1300, 480, 560, 60, Wave.SQUARE, .16f), Note(400, 300, 110, 40, Wave.NOISE))
    override val egg = 0xE7C48C
    override val mark = 0x4A3328
    override val pattern = 1
    override val roam = 10f
    override val bite = 24 to 42
    override val wheels = floatArrayOf(-11f, 8f)
    override val wheel = 9.5f
    override val leg = 0xCB9A58

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val coat = rgb(0xCB9A58); val dark = rgb(0x9A6B36); val mane = if (q.path == Path.HYBRID) rgb(0x2A3D66) else rgb(0x33232B); val cream = rgb(0xF6EAD7); val hoof = rgb(0x2B2230); val low = if (!lively) 13f else 0f
        val k = if (q.trick > 0f) sin((1 - q.trick) * 3.14f) else if (q.act > 0 && q.metro) sin(q.act * 3.14f) * .5f else 0f; val go = q.run || q.act > 0 && !q.metro; val st = if (go) q.t * 17f else 0f
        if (k > 0) turn(-.62f * k, -14f, -3f)
        val wind = sin(q.t * (if (go) 12f else 2.6f)) * 2
        for (i in 0..2) l(-18f, -26f + low + i, -27f - i * 1.4f - (if (go) 5f else 0f), -12f + low + i * 2 + wind - (if (go) 9f else 0f), if (i == 1) mix(mane, WHITE, .2f) else mane, 4.4f, 2f)
        if (low == 0f) for ((i, x) in listOf(-9f, 9f, -14f, 5f).withIndex()) {
            val far = i < 2; val front = x > 0; val c = if (far) dark else coat; val sw = if (go && !q.whirl) sin(st + (if (front) 1.6f else 0f) + (if (far) .7f else 0f)) * 7 else 0f; val fold = if (front) k * 10 else 0f
            l(x, -17f, x + sw * .5f + fold * .8f, -9f - fold * .5f, c, 5.6f, 4.2f); l(x + sw * .5f + fold * .8f, -9f - fold * .5f, x + sw + fold * .2f, -2f - fold * .1f, c, 3.8f, 3.2f); l(x + sw + fold * .2f, -4.4f - fold * .1f, x + sw + fold * .2f, -2.4f - fold * .1f, if (far) mane else cream, 3.4f); e(x + sw + .6f + fold * .2f, -.6f - fold * .1f, 2.9f, 1.7f, hoof)
        } else for (x in listOf(-10f, 6f)) { l(x, -4f, x + 9, -2f, dark, 4.4f, 3.6f); e(x + 10, -2f, 2f, 1.6f, hoof) }
        e(-5f, -23f + low, 15.5f, 9f, coat); mark(-3f, -16.4f + low, 11f, 3f, dark, .5f); mark(-11f, -27f + low, 7f, 4f, WHITE, .18f)
        val nod = (if (q.chew) sin(q.t * 14f) * 1.4f else sin(q.t * 1.7f) * .7f) + if (go) sin(st * .5f) * 1.6f else 0f; val hx = 17f; val hy = -44f + low * 1.5f + nod
        l(6f, -26f + low, hx - 3, hy + 3, coat, 13f, 9f); collar(q, 9.4f, -31f + low * 1.1f, 7f, .55f)
        for (d in listOf(-4f, 1f)) { val fl = if (lively && (q.t + d) % 4.1f < .3f) 1.6f else 0f; poly(coat, hx + d - 2.4f, hy - 5, hx + d - fl, hy - 13.6f, hx + d + 2.6f, hy - 4.6f); l(hx + d, hy - 6.6f, hx + d - fl * .7f, hy - 10.6f, rgb(0xE9A9A0), 1.4f, 1f) }
        e(hx, hy, 7.4f, 7f, coat); l(hx + 2, hy + 1, hx + 9.6f, hy + 5, coat, 10f, 8f); mark(hx + 11, hy + 6, 4.6f, 4.4f, mix(coat, INK, .5f)); e(hx + 12f, hy + 4.6f, 1.1f, 1f, INK)
        mark(hx + 5.4f, hy - 1.4f, 2.2f, 5f, cream); for (i in 0..5) { val u = i / 5f; val mx = hx - 5 - u * 9; val my = hy - 5 + u * (19 + low * -.4f); l(mx + 2, my, mx - 4 - (if (go) 4f else 0f), my + 5 + wind * .6f - (if (go) 3f else 0f), if (i % 2 == 0) mane else mix(mane, WHITE, .2f), 4.6f, 2f) }
        l(hx - 1, hy - 7, hx + 4 + wind * .3f, hy - 3, mane, 4f, 2f)
        eyes(q, hx + 2.4f, hy - .2f, 3.4f, 2.3f); mouth(q, hx + 9.4f, hy + 9.2f); if (go) dust(q, -14f, 0f, rgb(0xD9C49A), 22f, 5)
        wear(q, hx - .6f, hy - 7.4f, 6f, side = true)
    }
}
