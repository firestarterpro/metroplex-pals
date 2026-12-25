package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** The two homes, the train between them, and the ring around the edge. Everything is drawn on a 114 x 114 grid. */
object Scenes {
    const val N = 114
    private val bayer = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

    private class Key(val h: Float, top: Int, low: Int, val dark: Float) { val top = rgb(top); val low = rgb(low) }
    private val keys = listOf(Key(0f, 0x0A0E28, 0x1D2450, 1f), Key(5.4f, 0x141A40, 0x3A3468, .9f), Key(6.8f, 0x4A5A9A, 0xF7AE73, .35f), Key(9f, 0x4AA3E0, 0xC4E9F5, 0f),
        Key(17f, 0x4A9FDD, 0xCDE9EE, 0f), Key(19.3f, 0x5A3C8C, 0xF5774A, .35f), Key(20.8f, 0x1C1C4C, 0x6A3A72, .8f), Key(24f, 0x0A0E28, 0x1D2450, 1f))

    fun dark(h: Float) = at(h) { a, b, k -> a.dark + (b.dark - a.dark) * k }
    private fun <T> at(h: Float, f: (Key, Key, Float) -> T): T { val i = keys.indexOfLast { it.h <= h }.coerceIn(0, keys.size - 2); val a = keys[i]; val b = keys[i + 1]; return f(a, b, (h - a.h) / (b.h - a.h)) }

    private fun night(c: Int, d: Float) = mix(rgb(c), rgb(0x0C1234), d * .62f)
    private fun hash(i: Int) = ((i * 7919 + 104729) xor (i * 31)).let { (it and 0x7fffffff) }

    private fun sky(o: Px, t: Float, h: Float, w: Weather, horizon: Int) {
        val storm = w == Weather.STORM; val d = dark(h)
        val top = at(h) { a, b, k -> mix(a.top, b.top, k) }.let { if (storm) mix(it, rgb(0x2B3244), .7f) else it }
        val low = at(h) { a, b, k -> mix(a.low, b.low, k) }.let { if (storm) mix(it, rgb(0x5A6473), .7f) else if (w == Weather.HEAT) mix(it, rgb(0xFFD98A), .35f) else it }
        for (y in 0 until horizon) for (x in 0 until N) {
            val v = y / horizon.toFloat() * 7; val b = v.toInt(); val up = (v - b) * 16 > bayer[(y and 3) * 4 + (x and 3)]
            o.a[y * N + x] = mix(top, low, (b + if (up) 1 else 0) / 7f)
        }
        if (d > .55f && !storm) for (i in 0 until 34) { val x = hash(i) % N; val y = hash(i + 50) % (horizon - 14); if (sin(t * 1.5f + i) > -.6f) o.p(x, y, if (i % 5 == 0) WHITE else rgb(0xA9B4E0)) }
        val a = ((h - 6f) / 13.5f)
        if (!storm) {
            if (a in 0f..1f) { val x = 14 + a * 86; val y = 46 - sin(a * PI.toFloat()) * 30; val r = if (w == Weather.HEAT) 8.5f else 6.5f
                if (w == Weather.HEAT) o.ell(x, y, r + 2 + sin(t * 3), r + 2 + sin(t * 3), rgb(0xFFE9A8)); o.ell(x, y, r, r, rgb(0xFFD54A)) }
            else { o.ell(80f, 26f, 6.5f, 6.5f, rgb(0xF4F0D8)); o.ell(83f, 24f, 5.6f, 5.6f, mix(top, low, .25f)) }
        }
        val cloud = if (storm) rgb(0x3E4656) else mix(WHITE, rgb(0x5A6390), d * .8f)
        for (i in 0 until if (storm) 5 else 2) { val x = ((t * (1.2f + i * .4f) + i * 47) % (N + 50)) - 25; val y = if (storm) 12f + i * 6 else 24f + i * 13
            o.ell(x, y, 11f, 3.4f, cloud); o.ell(x - 4, y - 3, 5f, 3.6f, cloud); o.ell(x + 4, y - 2, 4f, 3f, cloud) }
    }

    fun weather(o: Px, t: Float, w: Weather, horizon: Int) {
        if (w == Weather.STORM) {
            if (t % 7f < .1f || t % 7f in .2f.. .27f) for (i in o.a.indices) o.a[i] = mix(o.a[i], WHITE, .4f)
            if (t % 7f < .27f) { var x = 74f; var y = 14f; for (i in 0..5) { val nx = x + if (i % 2 == 0) -5 else 3; o.line(x, y, nx, y + 8, rgb(0xFFF6B0), 1.6f); x = nx; y += 8 } }
            for (i in 0 until 60) { val y = (hash(i) % N * o.h / N + t * 120).toInt() % o.h; val x = (hash(i + 99) % N * o.w / N + o.w * 4 - y / 4) % o.w; o.p(x, y, rgb(0x9FC4E8)); o.p(x, y + 1, rgb(0x9FC4E8)); o.p(x - 1, y + 2, rgb(0x7FA4CC)) }
        } else if (w == Weather.HEAT) for (y in horizon - 6 until horizon + 4) { val sh = (sin(y * 1.1f + t * 5) * 1.4f).toInt(); if (sh != 0 && y in 1 until o.h) { val row = o.a.copyOfRange(y * o.w, y * o.w + o.w); for (x in 0 until o.w) o.a[y * o.w + x] = row[(x + sh).coerceIn(0, o.w - 1)] } }
    }

    fun ranch(o: Px, t: Float, h: Float, w: Weather, creek: Boolean = false) {
        val d = dark(h); val H = 72; sky(o, t, h, w, H)
        o.ell(28f, 78f, 44f, 15f, night(0x7FA05A, d), below = H + 0f); o.ell(92f, 80f, 40f, 15f, night(0x6C9150, d), below = H + 0f)
        val steel = night(0xC9CED6, d); val wx = 91f; val wy = 40f
        o.line(wx, wy, wx - 6, 74f, steel); o.line(wx, wy, wx + 6, 74f, steel); for (i in 1..4) o.line(wx - i * 1.4f, wy + i * 8, wx + i * 1.4f, wy + i * 8, steel)
        val sp = t * (if (w == Weather.STORM) 7f else 1.6f)
        for (i in 0 until 6) { val a = sp + i * PI.toFloat() / 3; o.line(wx + cos(a) * 2, wy + sin(a) * 2, wx + cos(a) * 9, wy + sin(a) * 9, if (i % 2 == 0) night(0xF4F4F4, d) else night(0xC8452F, d), 2.2f) }
        o.line(wx + 2, wy, wx + 13, wy + 1, night(0xC8452F, d), 2.4f)
        for (y in H until N) for (x in 0 until N) { val n = hash(x + y * 131) % 11; o.p(x, y, night(if (y < 80) 0x9DB85C else if (n == 0) 0xC9B05E else if (n < 3) 0x86A24E else 0x94AE56, d)) }
        val wood = night(0x7B5636, d); for (i in 0..7) { val x = i * 16 - 2; o.rect(x, 70, 3, 13, wood); o.p(x + 1, 69, wood) }; o.line(0f, 74f, 113f, 74f, wood); o.line(0f, 78f, 113f, 78f, wood)
        val bark = night(0x5E4430, d); val leaf = night(0x6E8F3E, d); val leaf2 = night(0x8DAE52, d); val sw = sin(t * 1.4f) * (if (w == Weather.STORM) 3 else 1)
        o.line(17f, 86f, 15f, 68f, bark, 4f, 3f); o.line(15f, 69f, 7f, 57f, bark, 2.6f, 1.6f); o.line(15f, 69f, 25f, 56f, bark, 2.6f, 1.6f)
        for ((x, y, r) in listOf(Triple(6f, 54f, 8f), Triple(17f, 48f, 9f), Triple(27f, 54f, 8f), Triple(15f, 55f, 8f))) { o.ell(x + sw, y, r, r * .6f, leaf); o.ell(x + sw - 1, y - 2, r * .7f, r * .34f, leaf2) }
        for (i in 0 until 26) { val x = hash(i + 7) % N; val y = 84 + hash(i + 300) % 26; if (x in 38..76 && y < 100) continue; val b = if (i % 6 == 0) 0xE0603A else 0x4F63D8; o.p(x, y + 1, night(0x5E7A34, d)); o.p(x, y, night(b, d)); o.p(x, y - 1, night(b, d)); o.p(x, y - 2, night(if (i % 6 == 0) 0xF2C14A else 0xE8ECFF, d)) }
        val top = if (creek) 98 else 104
        for (y in top until N) for (x in 0 until N) { val e = top + sin(x * .13f) * 2; if (y >= e) o.p(x, y, night(if ((x + (t * 9).toInt() + y * 5) % 17 < 3) 0xBFE8F0 else 0x4E9DB8, d)) }
    }

    private val tall = intArrayOf(20, 27, 16, 35, 24, 42, 30, 22, 38, 26, 18, 31)
    private fun skyline(o: Px, d: Float, base: Int, shift: Int, scale: Float, lit: Boolean) {
        for (i in tall.indices) {
            val x = i * 11 - 6 + shift; val hgt = (tall[i] * scale).toInt(); val c = night(intArrayOf(0x7C8AA8, 0x687796, 0x93A0B8)[i % 3], d)
            o.rect(x, base - hgt, 10, hgt, c); o.rect(x, base - hgt, 2, hgt, mix(c, WHITE, .16f))
            if (i % 4 == 1) o.poly(c, x + 0f, base - hgt + 0f, x + 5f, base - hgt - 7f, x + 9f, base - hgt + 0f)
            if (i == 5) { val g = if (d > .3f) rgb(0x3CFF8A) else night(0x59C98A, d); o.line(x + 0f, base - hgt + 0f, x + 0f, base + 0f, g); o.line(x + 9f, base - hgt + 0f, x + 9f, base + 0f, g); o.line(x + 0f, base - hgt + 0f, x + 9f, base - hgt + 0f, g) }
            if (lit) for (wy in 3 until hgt - 1 step 4) for (wx in 3..7 step 3) if (hash(i * 97 + wy * 13 + wx) % 10 < if (d > .4f) 6 else 3) o.p(x + wx, base - hgt + wy, if (d > .4f) rgb(0xFFD873) else night(0xC4D6EC, d))
        }
    }

    fun metro(o: Px, t: Float, h: Float, w: Weather, truck: Boolean = false, fair: Boolean = false) {
        val d = dark(h); val H = 76; sky(o, t, h, w, H); skyline(o, d, H, 0, 1f, true)
        val br = night(0xF2F4F8, d); for (i in 0..36) { val a = i / 36f * PI.toFloat(); val x = 30 - cos(a) * 28; val y = 76 - sin(a) * 44; o.rect(x.toInt(), y.toInt(), 2, 2, br); if (i % 4 == 2) o.line(x, y, 30f + (x - 30) * .5f, 75f, mix(br, rgb(0x7788AA), .5f)) }
        o.rect(0, 75, 60, 2, br)
        o.rect(0, H, N, 14, night(0x9A5A48, d)); for (y in H until 90 step 3) { for (x in 0 until N) o.p(x, y, night(0x7E4638, d)); for (x in (if (y % 2 == 0) 0 else 5) until N step 10) { o.p(x, y + 1, night(0x7E4638, d)); o.p(x, y + 2, night(0x7E4638, d)) } }
        val mural = intArrayOf(0xFF4F8B, 0xFFB52E, 0x2EC4B6, 0x7A5CFF)
        for (i in mural.indices) { o.ell(12f + i * 9, 84f + (i % 2) * 2, 5.4f, 5f, night(mural[i], d * .6f), below = 89f, above = 77f) }; o.ell(25f, 83f, 2.4f, 2.4f, night(0xFFFFFF, d * .5f))
        for (y in 90 until 101) for (x in 0 until N) o.p(x, y, night(if (y == 90) 0xD9DCE2 else if (x % 19 == 0) 0x9EA3AD else 0xB9BEC8, d))
        for (y in 101 until N) for (x in 0 until N) o.p(x, y, night(if (y == 101) 0x7F848E else 0x3F434E, d)); for (i in 0..5) o.rect(i * 22 + 2, 107, 11, 2, night(0xF2C94C, d * .6f))
        o.rect(63, 54, 2, 38, night(0x3B4050, d)); o.rect(59, 53, 10, 2, night(0x3B4050, d)); o.rect(60, 55, 8, 2, if (d > .3f) rgb(0xFFE9A0) else night(0xDDE2EA, d))
        if (d > .3f) for (y in 57 until 92) { val r = 3 + (y - 57) / 4; for (x in 64 - r..64 + r) o.shadeAt(x, y, rgb(0xFFE9A0), .2f) }
        if (truck) {
            val bob = if ((t * 3).toInt() % 2 == 0) 0 else 1; val c = night(0xF25C54, d * .5f)
            o.rect(78, 70 + bob, 36, 22, c); o.rect(82, 75 + bob, 20, 9, night(0x2A2030, d * .3f)); for (i in 0..5) o.rect(80 + i * 4, 72 + bob, 4, 4, if (i % 2 == 0) WHITE else rgb(0xFFC93C)); o.rect(81, 84 + bob, 22, 2, night(0xF6EAD7, d * .4f))
            o.ell(86f, 93f, 4f, 4f, rgb(0x20202A)); o.ell(105f, 93f, 4f, 4f, rgb(0x20202A)); o.ell(86f, 93f, 1.6f, 1.6f, rgb(0xB0B4C0)); o.ell(105f, 93f, 1.6f, 1.6f, rgb(0xB0B4C0))
            for (i in 0..2) { val y = 66 - ((t * 8 + i * 5) % 14); o.ell(95f + sin(t * 2 + i) * 2, y, 1.6f, 1.6f, rgb(0xD8DCE6)) }
        }
        if (fair) for (i in 0..12) { val x = i * 9 + 2; val y = 60 + (sin(i * .9f) * 3).toInt(); o.p(x - 4, y, WHITE); o.poly(rgb(mural[i % 4]), x - 2f, y + 0f, x + 2f, y + 0f, x + 0f, y + 5f) }
    }

    /** `trip` runs 0 (ranch) to 1 (metro); `roll` is how far the train has moved. */
    fun transit(o: Px, t: Float, h: Float, w: Weather, trip: Float, roll: Float) {
        val d = dark(h); val H = 70; sky(o, t, h, w, H)
        val gone = ((1 - trip) * 90).toInt(); if (trip > .25f) skyline(o, d, H, (gone * .5f).toInt() - 6, ((trip - .25f) / .75f).coerceIn(0f, 1f), true)
        for (i in 0..3) o.ell(((i * 46 - roll * .3f) % 184 + 184) % 184 - 30, 76f, 32f, 14f * (1 - trip * .8f), night(0x7FA05A, d), below = H + 0f)
        o.rect(0, H, N, N - H, night(if (trip < .5f) 0x94AE56 else 0x8A8F9A, d))
        for (i in 0..5) { val x = (((i * 30 - roll * .8f) % 180 + 180) % 180 - 20).toInt(); if (i / 5f > trip) { o.rect(x, 62, 2, 9, night(0x7B5636, d)); o.ell(x + 1f, 60f, 6f, 4f, night(0x6E8F3E, d)) } else { o.rect(x, 52, 2, 19, night(0x3B4050, d)); o.rect(x - 2, 51, 6, 2, if (d > .3f) rgb(0xFFE9A0) else night(0xDDE2EA, d)) } }
        o.rect(0, 94, N, 3, night(0x6A6F7A, d)); for (i in 0..14) o.rect((((i * 9 - roll * 2) % 126 + 126) % 126 - 8).toInt(), 97, 5, 3, night(0x5E4430, d))
        val b = if ((roll / 7).toInt() % 2 == 0) 0 else 1
        o.rect(10, 44 + b, 94, 46, rgb(0xF2F4F8)); o.rect(8, 48 + b, 98, 40, rgb(0xF2F4F8)); o.rect(8, 80 + b, 98, 4, rgb(0xFFC72C)); o.rect(8, 84 + b, 98, 4, rgb(0x1C5FB8)); o.rect(12, 42 + b, 90, 2, rgb(0x9AA2B0))
        o.rect(24, 50 + b, 66, 28, rgb(0x2B3148)); o.rect(26, 52 + b, 62, 26, if (d > .4f) rgb(0xF7DFA6) else rgb(0xCFE6F2))
        for (i in 0..1) { val gx = 32 + i * 28; o.line(gx + 0f, 54f + b, gx + 10f, 75f + b, mix(WHITE, rgb(0xCFE6F2), .45f), 2f) }
        o.rect(12, 52 + b, 8, 14, rgb(0x2B3148)); o.rect(94, 52 + b, 8, 14, rgb(0x2B3148)); o.p(106, 76 + b, rgb(0xFFF1A8)); o.p(106, 77 + b, rgb(0xFFF1A8))
        for (x in listOf(22f, 34f, 80f, 92f)) { o.ell(x, 91f, 4f, 4f, rgb(0x2A2D38)); val a = roll * .3f; o.line(x - cos(a) * 3, 91 - sin(a) * 3, x + cos(a) * 3, 91 + sin(a) * 3, rgb(0xB0B4C0)) }
    }

    fun sofa(o: Px, zone: Zone, t: Float) {
        val lap = rgb(0x2B3148); o.rect(68, 82, 18, 11, lap); o.rect(69, 83, 16, 8, if ((t * 2).toInt() % 5 == 0) rgb(0x9BE8FF) else rgb(0x6FD3F2)); o.rect(66, 93, 22, 2, rgb(0xB0B4C0))
        for (i in 0..2) o.rect(71, 84 + i * 2, 4 + (hash(i + (t * 1.5f).toInt()) % 9), 1, rgb(0x1C5FB8))
        o.rect(90, 88, 5, 6, if (zone == Zone.METRO) rgb(0xF6EAD7) else rgb(0xC98F3C)); for (i in 0..1) o.p(91 + i * 2, (85 - (t * 3 + i * 2) % 5).toInt(), WHITE)
    }

    fun mess(o: Px, zone: Zone, n: Int, t: Float) {
        for (i in 0 until n) {
            val x = floatArrayOf(28f, 86f, 56f)[i]; val y = floatArrayOf(97f, 98f, 101f)[i]
            if (zone == Zone.RANCH) { o.ell(x, y, 8f, 3f, rgb(0x5B3C22)); o.ell(x - 1, y - 1, 5f, 1.6f, rgb(0x7B5433)) }
            else { o.poly(rgb(0xF6EAD7), x - 5, y + 2, x - 3, y - 5, x + 4, y - 4, x + 5, y + 2); o.rect((x - 2).toInt(), (y - 3).toInt(), 4, 2, rgb(0xE0483E)); o.ell(x + 8, y + 1, 2.4f, 1.4f, rgb(0x9FB4C8)) }
            val a = t * 6 + i * 2; o.p((x + cos(a) * 6).toInt(), (y - 9 + sin(a * 1.7f) * 3).toInt(), rgb(0x1B1420))
        }
    }

    /** Ring angles in degrees, clockwise from the top. */
    private val ang = FloatArray(N * N); private val rad = FloatArray(N * N)
    init { for (y in 0 until N) for (x in 0 until N) { val dx = x - 56.5f; val dy = y - 56.5f; rad[y * N + x] = sqrt(dx * dx + dy * dy); ang[y * N + x] = ((atan2(dx, -dy) * 180 / PI).toFloat() + 360) % 360 } }

    val GRUB = rgb(0xFF9A3C); val HYPE = rgb(0xFF4F8B); val REST = rgb(0x5BC8FF); val RAIL = rgb(0xFFD54A)
    private fun low(c: Int, v: Float, t: Float) = if (v < .25f && (t * 3).toInt() % 2 == 0) rgb(0xFFFFFF) else c

    fun ring(o: Px, grub: Float, hype: Float, rest: Float, commute: Float, zone: Zone, t: Float) {
        for (i in ang.indices) {
            val r = rad[i]; if (r > 57f) { o.a[i] = rgb(0); continue }; if (r < 50.6f) continue
            val a = ang[i]; if (r < 51.6f || r > 56f) { o.a[i] = rgb(0x0B0D18); continue }
            fun arc(from: Float, span: Float, v: Float, c: Int): Int? { val k = ((a - from) + 360) % 360; return if (k > span) null else if (k <= span * v) low(c, v, t) else mix(c, rgb(0x0B0D18), .78f) }
            o.a[i] = arc(268f, 58f, grub, GRUB) ?: arc(331f, 58f, hype, HYPE) ?: arc(34f, 58f, rest, REST) ?: run {
                if (a in 110f..250f) { val k = (250 - a) / 140; val done = if (zone == Zone.RANCH) k <= commute else k >= 1 - commute; if (done) RAIL else mix(if (k < .5f) rgb(0x8DAE52) else rgb(0x7A5CFF), rgb(0x0B0D18), .45f) } else rgb(0x0B0D18)
            }
        }
        val k = if (zone == Zone.RANCH) commute else 1 - commute; val a = (250 - k * 140) * PI.toFloat() / 180
        val x = 56.5f + sin(a) * 53.6f; val y = 56.5f - cos(a) * 53.6f
        val ready = commute >= .99f && (t * 4).toInt() % 2 == 0
        o.ell(x, y, if (ready) 3.8f else 3f, if (ready) 3.8f else 3f, if (ready) RAIL else rgb(0x0B0D18)); o.ell(x, y, 2.2f, 2.2f, WHITE)
    }

    fun zzz(o: Px, x: Int, y: Int, t: Float) { for (i in 0..2) { val k = (t * .6f + i / 3f) % 1f; val zx = (x + k * 12).toInt(); val zy = (y - k * 18).toInt(); val n = 2 + (k * 3).toInt(); for (j in 0..n) { o.p(zx + j, zy, WHITE); o.p(zx + j, zy + n, WHITE); o.p(zx + n - j, zy + j, WHITE) } } }
    fun heart(o: Px, x: Float, y: Float, c: Int = rgb(0xFF4F6D)) { o.ell(x - 1.5f, y, 1.8f, 1.8f, c); o.ell(x + 1.5f, y, 1.8f, 1.8f, c); o.poly(c, x - 3, y + .6f, x + 3, y + .6f, x, y + 4) }
    fun bubble(o: Px, x: Int, y: Int, t: Float) { val b = if (abs(sin(t * 4)) > .5f) 1 else 0; o.ell(x + 0f, y - b + 0f, 6f, 5.4f, WHITE); o.poly(WHITE, x - 3f, y + 3f - b, x + 1f, y + 4f - b, x - 5f, y + 9f - b); o.rect(x - 1, y - 3 - b, 2, 4, rgb(0xE0342E)); o.rect(x - 1, y + 2 - b, 2, 1, rgb(0xE0342E)) }
}
