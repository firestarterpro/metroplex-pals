package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** A painted bunting: blue head, green back, red belly. Real sound, real tune. Keeps itself cheerful by singing. */
object Bunting : Animal(Species.BUNTING, Say("Painted Bunting", "Painted Bunting", "Sietecolores"), Say("Sings itself happy", "Sings itself happy", "Canta y se alegra"),
    Say("Ranch Songbird", "Ranch Songbird", "Cantor del Rancho"), Say("Park Songbird", "Park Songbird", "Cantor del Parque"), Say("Neon Bunting", "Neon Bunting", "Sietecolores Neón")) {
    override val game = Games.SONG
    override val buzz = Buzz.WING
    override val voice = listOf(Note(2400, 2900, 70, 25), Note(3100, 2700, 60, 25), Note(2300, 2300, 80, 25), Note(2900, 3500, 90, 30), Note(2600, 2000, 110, 40))
    override val egg = 0xDCEBF2
    override val mark = 0xA9603F
    override val pattern = 2
    override val roam = 15f
    override val bite = 14 to 34
    override val wheels = floatArrayOf()

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val neon = q.path == Path.HYBRID; val blue = if (neon) rgb(0x3D5BFF) else rgb(0x3F5CC8); val red = if (neon) rgb(0xFF3D6E) else rgb(0xE5452F); val green = if (neon) rgb(0xB8FF3C) else rgb(0xA6CB3E); val wing = rgb(0x4F8A42); val tail = rgb(0x5B3B52); val beak = rgb(0x8C96A6); val leg = rgb(0x6A5A5E)
        val low = if (!lively) 5f else 0f; val sing = q.trick > 0f || q.act > 0f; val hop = if (q.whirl) -9f else if (q.run) -abs(sin(q.t * 11f)) * 4 else 0f; val br = sin(q.t * 2.4f) * .5f
        val fl = if (q.whirl) sin(q.spin * 2).let { if (it < 0) it - .3f else it + .3f } else if (q.trick > 0 || q.run) sin(q.t * 34f) else if (sing) sin(q.t * 16f) * .4f else 0f
        l(-9f, -15f + low + hop, -24f, -9f + low + hop - (if (sing) 7f else 0f), tail, 6f, 4f); l(-10f, -16f + low + hop, -23f, -11f + low + hop - (if (sing) 7f else 0f), mix(tail, red, .4f), 2f)
        if (low == 0f && !q.whirl) for (x in listOf(-1f, 5f)) { l(x, -7f + hop, x + .6f, hop * .4f, leg, 1.8f); l(x - 1.4f, hop * .4f, x + 4, hop * .4f, leg, 1.4f) }
        e(0f, -16f + low + hop, 13.4f, 11f + br, red, -.22f); mark(2f, -9f + low + hop, 8f, 4f, rgb(0xFF9A5C), .6f); e(-4.6f, -20.6f + low + hop, 9.4f, 6f, green, -.35f); mark(-5f, -23f + low + hop, 5f, 2f, WHITE, .3f)
        if (abs(fl) > .05f) { poly(wing, -10f, -20f + hop, 2f, -21f + hop, -4f, -21f + hop - fl * 18, -15f, -20f + hop - fl * 20); l(-10f, -20f + hop, -15f, -20f + hop - fl * 20, tail, 2f) }
        else { e(-6f, -15.4f + low, 8.6f, 4.8f, wing, -.3f); l(-13f, -12f + low, -3f, -13.6f + low, tail, 1.6f); l(-12f, -14.6f + low, -2f, -17f + low, mix(wing, green, .5f), 1f) }
        val hx = 7f; val hy = -30f + low * 1.5f + hop + (if (q.chew) abs(sin(q.t * 13f)) * 2 else 0f) - if (sing) 1.6f else 0f; if (sing) turn(-.18f, hx, hy)
        e(hx, hy, 9.4f, 8.8f, blue); mark(hx - 2, hy - 5, 5f, 2.6f, WHITE, .24f); mark(hx + 3, hy + 7.4f, 6f, 3f, red)
        val o = if (sing && (q.t * 9).toInt() % 2 == 0) 2.2f else .4f; poly(beak, hx + 7, hy - 2.4f, hx + 15.4f, hy + .6f - o, hx + 7, hy + 1.4f); poly(mix(beak, INK, .25f), hx + 7, hy + 1, hx + 14, hy + 1.4f + o, hx + 7, hy + 4)
        for (d in listOf(-3.2f, 3.2f)) e(hx + 2f + d, hy - .8f, 3.1f, 3.3f, red); eyes(q, hx + 2f, hy - .8f, 3.2f, 2.2f)
        turn(0f, 0f, 0f); if (sing) tune(q, 23f, -34f + low); wear(q, hx, hy - 7.4f, 6.6f, side = true)
    }
}
