package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Rolls into a ball when tapped. Digs at the ranch, noses through takeout in town. */
object Armadillo : Animal(Species.ARMADILLO, Say("Armadillo", "Armadillo", "Armadillo"), Say("Digs up snacks", "Finds snacks", "Encuentra botanas"),
    Say("Ranch Digger", "Ranch Digger", "Excavador del Rancho"), Say("Street Scavenger", "Street Scavenger", "Buscador Urbano"), Say("Metroplex Armadillo", "Metroplex Armadillo", "Armadillo Metroplex")) {
    override val game = Games.CATCH
    override val buzz = Buzz.ROLL
    override val voice = listOf(Note(900, 500, 50, 40, Wave.NOISE), Note(900, 500, 50, 60, Wave.NOISE), Note(1100, 1700, 90))
    override val egg = 0xE8C9A0
    override val mark = 0xB4805A
    override val wheels = floatArrayOf(-9f, 9f)
    override val wheel = 6.5f
    override val leg = 0xE8AC92

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val shell = rgb(0xB98A64); val dark = rgb(0x8E6245); val light = rgb(0xD9B48C); val skin = rgb(0xF0B9A0); val ear = rgb(0xE08E86); val claw = rgb(0xF6EAD7)
        if (q.trick > 0f || q.whirl && (q.rush > 1.15f || q.rush < -.5f)) { // It curls up for a trick and for a boost.
            val r = if (q.whirl) q.spin else q.t * 9f; e(0f, -14f, 15f, 14f, shell); mark(-4f, -19f, 7f, 5f, light)
            for (i in 0..3) { val a = r + i * PI.toFloat() / 4; l(cos(a) * 13, -14 + sin(a) * 12, -cos(a) * 13, -14 - sin(a) * 12, dark, 1f) }
            e(0f, -14f, 4f, 4f, light); e(cos(r) * 9, -14 + sin(r) * 8, 2.4f, 3.6f, ear); dust(q, -12f, 0f, rgb(0xCDB48A), 16f, 4); return
        }
        val dig = q.act > 0f; val step = if (q.steps) sin(q.t * 22f) * 4 else 0f; val br = if (lively) sin(q.t * 2.2f) * .5f else sin(q.t * 1.2f) * .9f
        val wag = if (lively) sin(q.t * 3f) * 2 else 0f; val low = if (!lively) 4f else 0f; val paw = if (dig) sin(q.t * 20f) * 4 else 0f
        l(-15f, -7f, -24f, -3f + wag, dark, 4.4f, 2.8f); l(-24f, -3f + wag, -31f, -5f + wag * 1.6f, dark, 2.6f, 1f); for (i in 0..3) mark(-18f - i * 3.4f, -5f + wag * i * .4f, .7f, 2.4f, light)
        if (low == 0f) {
            for ((x, d) in listOf(-4f to -step, 12f to step + paw)) { l(x, -6f, x + d, 0f, mix(skin, INK, .2f), 4f); e(x + d + 1.6f, 0f, 1.4f, .9f, mix(claw, INK, .2f)) }
            for ((x, d) in listOf(-9f to step, 8f to -step - paw)) { l(x, -6f, x + d, 0f, skin, 4f); e(x + d + 1.6f, 0f, 1.6f, 1f, claw) }
        }
        e(-1f, -8f + low, 16f, 6f, skin); e(-2f, -13f + low - br, 18f, 12.5f + br, shell); mark(-6f, -19f + low, 10f, 5f, light, .75f)
        for (i in -2..3) { val bx = -8f + i * 4.4f; for (k in 0..18) { val yy = -25f + k + low; val nx = (bx + 2) / 18f; val dy = (yy + 13 - low) / 12.5f; if (dy * dy < 1f - nx * nx) dot(bx + dy * dy * 2.4f, yy, dark) } }
        for (i in 0..5) mark(-14f + i * 5f, -9f + low, 1f, .8f, light, .7f)
        l(-17f, -6f + low, 14f, -6f + low, dark, 1.4f)
        val hx = 17f; val hy = -14f + low + (if (q.chew) sin(q.t * 18f) * .8f else 0f) + if (dig) 4f + abs(sin(q.t * 10f)) * 1.4f else 0f; val flick = if (lively && q.t % 4.3f < .3f) 2f else 0f
        l(hx - 4, hy - 6, hx - 8 - flick, hy - 15, ear, 4.8f, 2.6f); l(hx + 1, hy - 7, hx + 1 + flick, hy - 16, ear, 4.8f, 2.6f); l(hx - 5, hy - 8, hx - 7 - flick, hy - 13, mix(ear, INK, .22f), 1.6f, 1f); l(hx + 1, hy - 9, hx + 1 + flick, hy - 14, mix(ear, INK, .22f), 1.6f, 1f)
        e(hx, hy, 8.4f, 7.6f, skin); l(hx + 5, hy + 2, hx + 14, hy + 4.4f, skin, 6f, 3.4f); e(hx + 15, hy + 4, 1.8f, 1.7f, rgb(0x5A3340))
        e(hx - 1, hy - 6, 5f, 2.4f, shell); mark(hx - 1, hy - 7, 3f, 1f, light)
        eyes(q, hx + 1.6f, hy - .4f, 3.4f, 2.3f); mouth(q, hx + 7, hy + 6.4f); e(hx - 4.4f, hy + 3, 1.8f, 1.2f, rgb(0xFF8F8F))
        if (dig) { if (q.metro) { poly(rgb(0xF6EAD7), 27f, -8f, 38f, -8f, 36f, 0f, 29f, 0f); l(29f, -5f, 36f, -5f, rgb(0xE0483E), 1.6f) } else dust(q, 12f, 0f, rgb(0x7B5433), 30f, 7) }
        wear(q, hx - 1, hy - 7, 6.5f, side = true)
    }
}
