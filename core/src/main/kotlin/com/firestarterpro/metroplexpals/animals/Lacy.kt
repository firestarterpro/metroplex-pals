package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Blue Lacy, the state dog of Texas. Howls when tapped, points when it spots something, and minds its manners. */
object Lacy : Animal(Species.LACY, Say("Blue Lacy", "Ranch Hound", "Blue Lacy"), Say("Raised with manners", "Good manners", "Bien portado"),
    Say("Ranch Lacy", "Ranch Lacy", "Lacy del Rancho"), Say("City Lacy", "City Lacy", "Lacy de Ciudad"), Say("Metroplex Lacy", "Metroplex Lacy", "Lacy Metroplex")) {
    override val game = Games.POUNCE
    override val buzz = Buzz.THUD
    override val voice = listOf(Note(620, 330, 80, 70), Note(660, 330, 90, 110), Note(480, 760, 160, 0, Wave.SOFT), Note(760, 700, 420, 40, Wave.SOFT, .02f))
    override val egg = 0xC9D3E0
    override val mark = 0x5A6880
    override val roam = 13f
    override val bite = 25 to 30
    override val wheels = floatArrayOf(-10f, 8f)
    override val wheel = 8.5f
    override val leg = 0x6C7B94

    override fun Brush.draw(q: Pose, lively: Boolean) {
        val coat = rgb(0x6C7B94); val dark = rgb(0x4B586F); val light = rgb(0x97A5BC); val chest = rgb(0xEEF1F5); val nose = rgb(0x2B2F3C); val low = if (!lively) 13f else 0f
        val howl = q.trick > 0f; val point = q.act > 0f; val st = if (q.run) q.t * 20f else 0f; val wag = if (!lively || point) 0f else sin(q.t * (if (q.mood == Mood.HAPPY) 22f else 7f)) * 5
        if (point) l(-16f, -24f, -31f, -27f, coat, 3.4f, 1.6f) else if (lively) l(-16f, -23f, -26f + wag * .3f, -34f + abs(wag) * .3f, coat, 3.4f, 1.6f) else l(-15f, -6f, -24f, -2f, coat, 3.4f, 1.8f)
        if (low == 0f) for ((i, x) in listOf(-8f, 10f, -13f, 5f).withIndex()) {
            val far = i < 2; val c = if (far) dark else coat; val sw = if (q.steps) sin(st + (if (x > 0) 1.8f else 0f) + (if (far) .8f else 0f)) * 7 else 0f
            if (point && i == 3) { l(x, -14f, x + 7, -10f, c, 4.4f, 3.6f); l(x + 7, -10f, x + 5, -5f, c, 3.4f, 3f); continue }
            l(x, -15f, x + sw * .4f - (if (x < 0) 1.6f else 0f), -7f, c, 5.6f, 3.8f); l(x + sw * .4f - (if (x < 0) 1.6f else 0f), -7f, x + sw, -1f, c, 3.6f, 3f); e(x + sw + 1.2f, -.4f, 3f, 1.7f, if (far) dark else light)
        } else { l(4f, -3f, 17f, -1.6f, coat, 4.6f, 4f); e(-10f, -5f, 7f, 5f, dark) }
        e(-5f, -20f + low, 14f, 7.6f, coat); e(6f, -20f + low, 8.6f, 8.8f, coat); mark(9f, -15f + low, 5.4f, 6f, chest); mark(-6f, -14f + low, 8f, 2.4f, dark, .55f); mark(-7f, -25f + low, 8f, 2.6f, light, .6f)
        val hx = if (howl) 13f else 16f; val hy = -34f + low * 1.55f + (if (q.chew) sin(q.t * 15f) * 1.2f else sin(q.t * 1.8f) * .5f) - if (howl) 3f else 0f
        l(8f, -23f + low, hx - 2, hy + 3, coat, 10f, 9f); collar(q, 10.6f, -27f + low * 1.2f, 6f, .35f)
        if (howl) turn(-.6f * sin((1 - q.trick) * 3.14f).coerceAtLeast(0f), hx, hy)
        val flap = if (q.run) sin(st) * 3 else if (lively && q.t % 5f < .4f) 2f else 0f
        l(hx - 1f, hy - 5, hx - 3, hy - 10 , dark, 4.6f, 3f)
        e(hx, hy, 8.6f, 7.8f, coat); l(hx + 4, hy + 2, hx + 11, hy + 3.4f, coat, 8.6f, 6.6f); mark(hx + 9, hy + 5.6f, 5f, 2.2f, light, .7f); mark(hx + 5f, hy - 3, 1.8f, 5f, light, .55f); e(hx + 13.6f, hy + 1.2f, 2.3f, 1.9f, nose); dot(hx + 13f, hy + .4f, WHITE)
        poly(dark, hx - 7, hy - 6, hx - 1.4f, hy - 7.4f, hx - 3.4f, hy + 2 - flap, hx - 8.6f, hy + 4 - flap * 1.4f); l(hx - 6.4f, hy - 5, hx - 6.6f, hy + 1.6f - flap, mix(dark, INK, .3f), 1f)
        eyes(q, hx + 2.8f, hy - 1.4f, 3.5f, 2.3f, rgb(0xF2A93B)); mouth(q, hx + 9f, hy + 6.6f, howl)
        if (lively && q.mood == Mood.HAPPY && !howl) l(hx + 9, hy + 7, hx + 9.6f, hy + 11 + sin(q.t * 12f), rgb(0xFF8FA3), 3f, 2.4f)
        turn(0f, 0f, 0f); if (point) { val c = if (q.metro) rgb(0x35E0D0) else rgb(0xFFD54A); val b = if ((q.t * 5).toInt() % 2 == 0) 1f else 0f; l(35f, -46f - b, 35f, -39f - b, c, 2.6f); e(35f, -35f - b, 1.6f, 1.6f, c) }
        if (howl) tune(q, hx + 14, hy - 8) else wear(q, hx + .4f, hy - 7, 6.4f, side = true)
    }
}
