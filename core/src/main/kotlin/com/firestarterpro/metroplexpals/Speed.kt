package com.firestarterpro.metroplexpals

import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/** Cartoon speed around a running pal: a smeared world, streaks, dust, flames and the boost bar. No Android here. */
object Speed {
    private const val N = Scenes.N
    private fun hash(i: Int) = ((i * 7919 + 104729) xor (i * 31)) and 0x7fffffff
    /** Half the width of the round screen at row y. */
    private fun half(y: Int) = sqrt((56.5f * 56.5f - (y - 57f) * (y - 57f)).coerceAtLeast(0f)).toInt()
    private fun puff(o: Px, x: Float, y: Float, r: Float, c: Int, a: Float) {
        for (j in (y - r).toInt()..(y + r).toInt() + 1) for (i in (x - r).toInt()..(x + r).toInt() + 1) { val d = (i - x) * (i - x) + (j - y) * (j - y); if (d <= r * r) o.shadeAt(i, j, if (j < y - r * .35f) mix(c, WHITE, .35f) else c, a) }
    }

    /** Smears the scenery sideways and sends streaks past. `k` is how fast, 0 to 1; `roll` is how far it has run. */
    fun world(o: Px, k: Float, roll: Float) {
        if (k < .03f) return
        val r = (3 + k * 20).toInt(); val w = o.w; val px = o.a; val row = IntArray(w); val round = w == N && o.h == N // A phone's wide screen is smeared from edge to edge.
        val t = ((k * 1.5f).coerceAtMost(.94f) * 256).toInt(); val u = 256 - t
        for (y in 1 until o.h - 1) {
            val hw = if (round) half(y) else w; if (hw < 3) continue; val a = if (round) 57 - hw else 0; val b = if (round) (56 + hw).coerceAtMost(N - 1) else w - 1; val at = y * w; System.arraycopy(px, at, row, 0, w)
            // A running average, written out by hand: this touches every pixel of every fast frame.
            var rr = 0; var gg = 0; var bb = 0; var n = 0
            for (x in a..minOf(a + r - 1, b)) { val c = row[x]; rr += c shr 16 and 255; gg += c shr 8 and 255; bb += c and 255; n++ }
            for (x in a..b) {
                if (x + r <= b) { val c = row[x + r]; rr += c shr 16 and 255; gg += c shr 8 and 255; bb += c and 255; n++ }
                val c = row[x]; px[at + x] = (0xFF shl 24) or (((c shr 16 and 255) * u + rr / n * t shr 8) shl 16) or (((c shr 8 and 255) * u + gg / n * t shr 8) shl 8) or ((c and 255) * u + bb / n * t shr 8)
                if (x - r >= a) { val d = row[x - r]; rr -= d shr 16 and 255; gg -= d shr 8 and 255; bb -= d and 255; n-- }
            }
            val h = hash(y * 31 + 7); if (h % 100 >= 8 + k * 34) continue
            val len = 10 + (h / 100 % 34) * k; val x0 = w + 30 - (roll * (1 + h / 7 % 5 * .22f) + h % 211) % (w + 90); val c = if (h / 3 % 4 == 0) INK else WHITE
            for (i in 0 until len.toInt()) { val x = (x0 + i).toInt(); if (x in a..b) o.shadeAt(x, y, c, (.25f + k * .4f) * (1 - i / len)) }
        }
    }

    /** Dust thrown up behind the feet at (x, y), and flames once it is really flying. */
    fun kick(o: Px, x: Float, y: Float, t: Float, k: Float, dust: Int, hot: Boolean) {
        val n = (5 + k * 11).toInt(); val pale = mix(dust, WHITE, .35f)
        for (i in 0 until n) { val u = (t * (1.5f + k) + i / n.toFloat()) % 1f; puff(o, x - 10 - u * (26 + k * 34), y - 1 - sin(u * 3.1f) * (4 + i % 4 * 4) * (.6f + k), (2f + u * 6) * (.6f + k * .7f), pale, .95f * (1 - u)) }
        if (hot) for (i in 14 downTo 0) {
            val w = 1 - i / 15f; val f = .55f + .45f * abs(sin(t * 23 + i * 1.9f)); val fx = x - 6 - i * 3.8f; val fh = 24 * w * f + 2f
            for ((c, s) in listOf(0xE8432C to 1f, 0xFF9A2E to .68f, 0xFFE36B to .36f)) o.poly(rgb(c), fx - 5f * s, y + 1, fx + 4.4f * s, y + 1, fx - 1f, y + 1 - fh * s * .6f, fx - 9f * s, y + 1 - fh * s)
        }
    }

    /** Colored ribbons behind a pal that is off on its laps. */
    fun ribbons(o: Px, x: Float, y: Float, cs: List<Int>) {
        for ((i, c) in cs.withIndex()) for (d in 0 until 96) { val px = (x - 12 - d).toInt(); for (j in 0..5) o.shadeAt(px, (y + i * 6 + j + sin(d * .16f + i) * 1.6f).toInt(), c, 1 - d / 110f) }
    }
    /** The cloud left hanging where it took off. */
    fun cloud(o: Px, x: Float, y: Float, age: Float, c: Int) {
        if (age > 1.2f) return; val k = age / 1.2f
        for (i in 0 until 9) puff(o, x + (i - 4) * (3 + k * 5), y - 3 - hash(i) % 5 * (1 + k * 3), 4 + hash(i + 40) % 4 + k * 5, c, .85f * (1 - k))
    }

    /** The boost, filling up. It shakes and flashes when it is nearly there. */
    fun bar(o: Px, d: Dash, t: Float) {
        val on = d.near || d.act != Act.RUN; val x = 39 + if (on) (sin(t * 44) * 1.4f).toInt() else 0; val y = 29; val w = 38
        o.rect(x - 1, y - 1, w + 2, 6, INK); val v = (d.fill * w).toInt()
        for (i in 0 until w) { val c = if (i >= v) rgb(0x3A3F58) else if (on && (t * 9).toInt() % 2 == 0) WHITE else mix(rgb(0xFFD54A), rgb(0xFF3D81), i / w.toFloat()); for (j in 0..3) o.p(x + i, y + j, if (j == 0 && i < v) mix(c, WHITE, .45f) else c) }
        for (i in 1..3) for (j in 0..3) o.shadeAt(x + i * w / 4, y + j, INK, .45f)
        o.poly(INK, x - 4f, y - 4f, x - 10f, y + 3f, x - 6f, y + 3f, x - 8f, y + 8f, x - 1f, y + 0f, x - 5f, y + 0f, x - 2f, y - 4f)
        o.poly(rgb(0xFFD54A), x - 4f, y - 2f, x - 8f, y + 2f, x - 5f, y + 2f, x - 7f, y + 6f, x - 2f, y + 1f, x - 5f, y + 1f, x - 3f, y - 2f)
    }
}
