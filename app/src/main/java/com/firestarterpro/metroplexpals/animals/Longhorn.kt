package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Its horns grow until they touch both sides of the watch. Swings them when tapped. Turns brisket down: that's kinfolk. */
object Longhorn : Animal(Species.LONGHORN, Say("Longhorn", "Longhorn", "Longhorn"), Say("Storm? What storm?", "Weatherproof", "Aguanta el clima"),
    Say("Ranch Longboi", "Ranch Longboi", "Longhorn del Rancho"), Say("Parade Longhorn", "Parade Longhorn", "Longhorn de Desfile"), Say("Metroplex Longhorn", "Metroplex Longhorn", "Longhorn Metroplex")) {
    override val game = Games.CATCH
    override val buzz = Buzz.THUD
    override val voice = listOf(Note(210, 330, 160, 0, Wave.SQUARE, .02f), Note(330, 190, 620, 40, Wave.SQUARE, .03f))
    override val egg = 0xF4EBDD
    override val mark = 0xB5522B
    override val sideways = false
    override val roam = 3f
    override val bite = -3 to 14
    override val wheels = floatArrayOf(-8f, 9f)
    override val wheel = 7f
    override val leg = 0xB5522B

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val hide = rgb(0xB5522B); val dark = rgb(0x84381D); val cream = rgb(0xF6EAD7); val horn = rgb(0xF3E3BF); val tip = rgb(0x6B4B33); val pink = rgb(0xF2A9A0); val lash = rgb(0x3A1A12)
        val step = if (q.steps) sin(q.t * 20f) * 4 else if (q.act > 0 && q.metro) sin(q.t * 9f) * 4 else 0f; val low = if (!lively) 7f else 0f; val br = sin(q.t * 2f) * .5f; val sway = if (lively) sin(q.t * 3.2f) * 4 else 0f
        l(13f, -22f + low, 20f + sway * .4f, -12f + low, dark, 2.2f); e(20f + sway * .5f, -9f + low, 2.6f, 3.8f, tip)
        if (low == 0f) for ((x, d) in listOf(-10f to step, -4f to -step, 5f to step, 11f to -step)) { l(x, -9f, x + d * .6f, -2f, if (d == step) hide else dark, 5f); l(x + d * .6f, -4f, x + d * .6f, -2.4f, cream, 4.6f); l(x + d * .6f, -1f, x + d * .6f, 0f, tip, 5f) }
        e(1f, -16f + low, 16.5f, 11f + br, hide); mark(9f, -20f + low, 6.4f, 4.8f, cream); mark(-1f, -7f + low, 11f, 3.4f, cream); mark(13f, -11f + low, 3f, 2.6f, cream); mark(3f, -13f + low, 2f, 1.6f, cream); mark(-10f, -15f + low, 4f, 6f, dark, .5f)
        val graze = if (q.act > 0 && !q.metro) sin(q.act * 3.14f).coerceAtLeast(0f) * 9 else 0f; val nod = if (q.chew || graze > 5) sin(q.t * 16f) else sin(q.t * 1.6f) * .8f; val tilt = if (q.trick > 0) sin(q.t * 14f) * 6 * q.trick else if (q.act > 0 && q.metro) sin(q.t * 4.5f) * 3 else 0f
        val hx = -3f; val hy = -24f + low + nod + graze
        val reach = when (q.stage) { Stage.BABY -> 6f; Stage.KID -> 14f; Stage.TEEN -> 26f; else -> 38f }; val up = reach * .34f
        for (d in listOf(-1f, 1f)) {
            val ty = d * tilt
            l(hx + d * 6, hy - 6, hx + d * (6 + reach * .5f), hy - 7 + ty * .5f, horn, 5f, 3.8f); l(hx + d * (6 + reach * .5f), hy - 7 + ty * .5f, hx + d * (6 + reach * .86f), hy - 8 - up * .4f + ty, horn, 3.8f, 2.8f)
            l(hx + d * (6 + reach * .86f), hy - 8 - up * .4f + ty, hx + d * (6 + reach), hy - 9 - up + ty, tip, 2.6f, 1.2f); if (reach > 12) l(hx + d * 9, hy - 5f + ty * .2f, hx + d * (6 + reach * .6f), hy - 5.8f + ty * .6f, mix(horn, tip, .35f), 1f)
            val flick = if (lively && (q.t + d) % 3.3f < .3f) 2f else 0f
            l(hx + d * 7, hy - 2, hx + d * 14, hy + 1 - flick, dark, 4.4f, 2.6f); l(hx + d * 9, hy - 1.4f, hx + d * 12.6f, hy + .4f - flick, pink, 1.6f, 1f)
        }
        e(hx, hy, 9f, 9.5f, hide); mark(hx, hy - 2, 3.2f, 9f, cream); e(hx, hy + 8, 7.6f, 5.6f, pink); mark(hx, hy + 5f, 6f, 1.8f, WHITE, .3f)
        e(hx - 3, hy + 7, 1.2f, 1.4f, lash); e(hx + 3, hy + 7, 1.2f, 1.4f, lash)
        if (!lively) for (d in listOf(-1f, 1f)) e(hx + d * 5.4f, hy - .6f, 2.8f, 2.4f, mix(hide, WHITE, .3f))
        eyes(q, hx, hy - .5f, 5.4f, 2.5f); mouth(q, hx, hy + 11)
        for (i in -2..2) l(hx + i * 1.7f, hy - 11f + abs(i) * .6f, hx + i * 2.2f + sway * .1f, hy - 5.6f - abs(i) * .4f, if (i % 2 == 0) dark else mix(hide, WHITE, .18f), 2f, 1f)
        if (graze > 5) for (i in 0..2) l(hx - 4 + i * 4, hy + 15, hx - 5 + i * 5, hy + 10, rgb(0x7FB03E), 1.2f)
        if (q.act > 0 && q.metro) for (i in 0..2) { val x = -14f + i * 11; e(x, -26f + low, 2f, 2f, rgb(intArrayOf(0xFF4F8B, 0xFFD54A, 0x35E0D0)[i])) }
        wear(q, hx, hy - 9, 7f)
    }
}
