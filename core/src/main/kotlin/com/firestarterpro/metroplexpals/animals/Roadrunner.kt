package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Its legs blur into a wheel when it runs. Gets through the commute faster than anyone. */
object Roadrunner : Animal(Species.ROADRUNNER, Say("Roadrunner", "Roadrunner", "Correcaminos"), Say("Quick commuter", "Quick commuter", "Viaja rápido"),
    Say("Prairie Runner", "Prairie Runner", "Corredor de Pradera"), Say("Street Runner", "Street Runner", "Corredor Urbano"), Say("Commuter Roadrunner", "Commuter Roadrunner", "Correcaminos Viajero")) {
    override val game = Games.RUN
    override val buzz = Buzz.GALLOP
    override val voice = listOf(Note(1250, 950, 110, 50, Wave.SOFT), Note(1120, 860, 110, 50, Wave.SOFT), Note(1000, 760, 120, 50, Wave.SOFT), Note(880, 640, 170, 40, Wave.SOFT))
    override val egg = 0xF1ECD9
    override val mark = 0x7F6A50
    override val pattern = 2
    override val roam = 16f
    override val bite = 24 to 42
    override val wheels = floatArrayOf(1f)
    override val wheel = 9.5f
    override val leg = 0x8FA3B8

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val back = rgb(0x8A6A4B); val dark = rgb(0x46332A); val pale = rgb(0xEFE0C4); val leg = rgb(0x8FA3B8); val beak = rgb(0x5B5866); val low = if (!lively) 11f else 0f
        val dash = q.trick > 0f || q.run || q.act > 0f && !q.metro; val wag = if (lively) sin(q.t * 2.6f) * 2.5f else 3f; val lift = if (dash) 9f else 0f
        for (i in 0..2) { val y = i * 2.6f; l(-8f, -21f + low + y * .4f, -33f + i * 3, -36f + low + wag + lift + y * 2, if (i == 1) back else dark, 4f, 2.6f) }
        e(-33f, -35.6f + low + wag + lift, 1.6f, 1.4f, WHITE); e(-28f, -28.6f + low + wag + lift, 1.5f, 1.3f, WHITE)
        if (q.whirl) dust(q, -8f, 0f, rgb(0xD9C49A), 26f, 6)
        else if (dash) {
            for (i in 0..5) { val a = q.t * 26f + i * PI.toFloat() / 3; l(1f, -7f, 1f + cos(a) * 8, -7f + sin(a) * 7, if (i % 2 == 0) leg else mix(leg, WHITE, .5f), 2f, 1f) }
            for (a in 0..24) dot(1f + cos(a * .26f) * 8.6f, -7f + sin(a * .26f) * 7.4f, mix(leg, WHITE, .3f)); dust(q, -8f, 0f, rgb(0xD9C49A), 26f, 6)
        } else if (low == 0f) for ((x, d) in listOf(3f to 1f, -3f to -1f)) { val c = if (d > 0) mix(leg, INK, .25f) else leg; l(x, -14f, x - 3, -7f, c, 2.4f); l(x - 3, -7f, x, 0f, c, 2f); l(x - 2, 0f, x + 5, 0f, c, 1.6f) }
        e(-1f, -20f + low, 13.5f, 8.6f, back, -.2f); mark(4f, -15.5f + low, 9f, 5f, pale); e(-6f, -20.4f + low, 9f, 5f, mix(back, dark, .45f), -.25f)
        for (i in 0..6) l(-13f + i * 2.6f, -23f + low + i % 2 * 2.6f, -15.4f + i * 2.6f, -20.6f + low + i % 2 * 2.6f, pale, 1f)
        val peck = if (q.chew) abs(sin(q.t * 12f)) * 3 else 0f; val look = if (q.act > 0 && q.metro) sin(q.t * 5f) * 2.4f else 0f; val hx = 13f + (if (dash) 4f else 0f) + look; val hy = -38f + low * 1.25f + peck + if (dash) 5f else 0f
        l(7f, -24f + low, hx - 1, hy + 4, back, 9f, 7f); l(9.6f, -22f + low, hx + 2, hy + 5, pale, 4.4f, 4f); for (i in 0..3) dot(10f + i * .9f, -23f + low - i * 3.2f, dark)
        val crest = if (q.mood == Mood.SAD || !lively) .35f else if (q.trick > 0 || q.mood != Mood.OK) 1.2f else .85f + sin(q.t * 2f) * .1f
        for (i in 0..3) l(hx - 1 - i * 1.7f, hy - 4, hx - 4 - i * 3.2f, hy - 4 - (12 - i * 2) * crest, if (i % 2 == 0) dark else back, 3f, 1f)
        l(hx + 4, hy + .4f, hx + 16, hy + 1.4f, beak, 4f, 2f); l(hx + 16, hy + 1.4f, hx + 17.4f, hy + 3.4f, beak, 1.6f, 1f); l(hx + 5, hy + 2f, hx + 14, hy + 2.6f, mix(beak, INK, .5f), 1f)
        e(hx, hy, 7f, 6f, back); mark(hx + 2, hy + 4, 5f, 2.6f, pale); l(hx - 6.6f, hy + .4f, hx - 3.6f, hy, rgb(0xE8622C), 2.4f); l(hx - 3.4f, hy + .2f, hx - 1.2f, hy, rgb(0x3E8BE0), 2.4f)
        eyes(q, hx + 1.4f, hy - 1f, 2.9f, 2.2f, rgb(0xFFE08A)); wear(q, hx - .6f, hy - 5, 5.4f, side = true)
    }
}
