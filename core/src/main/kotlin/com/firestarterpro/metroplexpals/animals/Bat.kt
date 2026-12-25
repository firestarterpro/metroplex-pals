package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Sleeps hanging upside down. Loops the loop when tapped, and perks up when the sun goes down. */
object Bat : Animal(Species.BAT, Say("Bridge Bat", "Night Bat", "Murciélago"), Say("Perks up at dusk", "Livelier at dusk", "Se anima al anochecer"),
    Say("Cave Bat", "Cave Bat", "Murciélago de Cueva"), Say("Bridge Bat", "Bridge Bat", "Murciélago del Puente"), Say("Skyline Bat", "Skyline Bat", "Murciélago Skyline")) {
    override val game = Games.ECHO
    override val buzz = Buzz.WING
    override val voice = listOf(Note(3600, 2300, 35, 45), Note(3900, 2400, 35, 45), Note(4200, 2500, 45))
    override val egg = 0x9A7BC4
    override val mark = 0x5B3F8C
    override val sideways = false
    override val bite = -6 to 17
    override val wheels = floatArrayOf()

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val neon = q.path == Path.HYBRID; val fur = rgb(0x7A5AA8); val dark = rgb(0x4B3470); val belly = rgb(0xC9A9E8); val wing = rgb(0x5E4388); val ear = rgb(0xF29BB6); val bone = if (neon) rgb(0x35E0D0) else dark
        val f = if (!lively) 0f else if (q.whirl) sin(q.spin * 2) else sin(q.t * (if (q.run || q.mood == Mood.HAPPY || q.act > 0) 20f else 9f)); val loop = if (q.trick > 0f) 1 - q.trick else 0f
        val hy = if (!lively) -18f else -26f + sin(q.t * 3f) * 2.5f - sin(loop * 3.14f) * 7 - if (q.act > 0) sin(q.act * 3.14f) * 9 else 0f; val spin = if (q.trick > 0) 1.15f else 1f
        if (loop > 0f) turn(sin(loop * 6.28f) * .5f, 0f, hy)
        for (d in listOf(-1f, 1f)) {
            if (!lively) { poly(wing, d * 3, hy - 12, d * 13, hy - 5, d * 12, hy + 10, d * 5, hy + 15, d * 1, hy + 4); l(d * 12, hy - 5, d * 6, hy + 14, dark, 1f); l(d * 8, hy - 8, d * 5, hy + 12, dark, 1f) }
            else {
                val u = -f * 13 * spin; val rx = 31f * spin; val ex = d * 17; val ey = hy - 11 + u * .6f
                poly(wing, d * 6, hy - 5, ex, ey, d * rx, hy - 4 + u, d * (rx - 4), hy + 6 + u * .8f, d * 24, hy + 3 + u * .6f, d * 19, hy + 9 + u * .45f, d * 14, hy + 5 + u * .3f, d * 7, hy + 8)
                poly(mix(wing, ear, .28f), d * 9, hy - 3, ex, ey + 3, d * 20, hy + 2 + u * .5f, d * 13, hy + 4 + u * .3f)
                l(d * 7, hy - 4, ex, ey, bone, 1.8f); l(ex, ey, d * rx, hy - 4 + u, bone, 1.5f); l(ex, ey, d * (rx - 5), hy + 4 + u * .8f, bone, 1f); l(ex, ey, d * 19, hy + 8 + u * .45f, bone, 1f); e(ex, ey - 1, 1.2f, 1.6f, belly)
            }
            val flick = if (lively && (q.t + d * .4f) % 3.9f < .25f) 2f else 0f
            poly(fur, d * 2, hy - 8, d * (10 + flick), hy - 22, d * 12, hy - 5); poly(ear, d * 4.8f, hy - 9, d * (9.4f + flick), hy - 18, d * 9.6f, hy - 7)
        }
        e(0f, hy, 11.5f, 11f, fur); e(0f, hy + 9, 8.5f, 7f, fur); mark(0f, hy + 10, 5.4f, 5f, belly); for (i in -3..3) e(i * 2.3f, hy + 7.6f + abs(i) * -.5f, 1.6f, 1.7f, mix(belly, WHITE, .35f))
        for (d in listOf(-1f, 1f)) { l(d * 3, hy + 15, d * 3, hy + 18, dark, 1.8f); e(d * 3, hy + 18, 2f, 1f, dark); mark(d * 8, hy + 2.6f, 1.9f, 1.2f, rgb(0xFF8FB0), .8f) }
        e(0f, hy + 3, 5.6f, 3.6f, belly); e(0f, hy + 1.6f, 1.6f, 1.1f, INK)
        eyes(q, 0f, hy - 2.4f, 5f, 3.1f, if (neon && q.dark > .5f) rgb(0x9FFFF0) else 0); mouth(q, 0f, hy + 4.4f)
        if (lively && !q.chew) { dot(-2f, hy + 6.4f, WHITE); dot(2f, hy + 6.4f, WHITE) }
        if (q.act > 0) air { for (i in 0..2) { val k = (q.act * 5 + i * .33f) % 1f; for (a in -5..5) dot(sin(a * .16f) * (14 + k * 20), hy + 2 + cos(a * .16f) * (14 + k * 20), rgb(0x9BE8FF)) } }
        wear(q, 0f, hy - 10, if (q.path == Path.STREETWISE) 10.5f else 7f)
    }
}
