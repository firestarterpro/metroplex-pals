package com.firestarterpro.wildellum

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

fun rgb(c: Int) = c or (0xFF shl 24)

fun mix(a: Int, b: Int, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    fun ch(s: Int) = ((a shr s and 255) + ((b shr s and 255) - (a shr s and 255)) * k).roundToInt()
    return (255 shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

/** The color's place on the color wheel in degrees, how strong it is and how light, both 0 to 1. */
fun tone(c: Int): Triple<Float, Float, Float> {
    val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val hi = maxOf(r, g, b); val lo = minOf(r, g, b); val d = (hi - lo).coerceAtLeast(1).toFloat()
    val h = when (hi) { r -> (g - b) / d + 6; g -> (b - r) / d + 2; else -> (r - g) / d + 4 }
    return Triple(h * 60 % 360, if (hi == 0) 0f else (hi - lo) / hi.toFloat(), hi / 255f)
}

/** Turns a picture into a canvas trimmed to what can be seen. `argb` is row by row. */
fun cut(argb: IntArray, w: Int, h: Int): Px {
    fun on(x: Int, y: Int) = (argb[y * w + x] ushr 24) > 100
    val xs = (0 until w).filter { x -> (0 until h).any { on(x, it) } }; val ys = (0 until h).filter { y -> (0 until w).any { on(it, y) } }
    if (xs.isEmpty()) return Px(1, 1)
    val o = Px(xs.last() - xs.first() + 1, ys.last() - ys.first() + 1)
    for (y in 0 until o.h) for (x in 0 until o.w) if (on(x + xs.first(), y + ys.first())) o.p(x, y, rgb(argb[(y + ys.first()) * w + x + xs.first()] and 0xFFFFFF))
    return o
}

/** A tiny pixel canvas. 0 means see-through. Pure Kotlin, so the same art can be previewed on a PC. */
class Px(val w: Int, val h: Int) {
    val a = IntArray(w * h)
    fun clear() = a.fill(0)
    fun p(x: Int, y: Int, c: Int) { if (x in 0 until w && y in 0 until h) a[y * w + x] = c }
    fun g(x: Int, y: Int) = if (x in 0 until w && y in 0 until h) a[y * w + x] else 0
    fun rect(x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        for (j in max(0, y) until min(h, y + rh)) for (i in max(0, x) until min(w, x + rw)) a[j * w + i] = c
    }
    fun ell(cx: Float, cy: Float, rx: Float, ry: Float, c: Int, below: Float = 1e6f, above: Float = -1e6f) {
        if (rx <= 0f || ry <= 0f) return
        for (y in (cy - ry).toInt() - 1..ceil(cy + ry).toInt()) {
            if (y > below || y < above) continue
            for (x in (cx - rx).toInt() - 1..ceil(cx + rx).toInt()) {
                val dx = (x - cx) / rx; val dy = (y - cy) / ry
                if (dx * dx + dy * dy <= 1f) p(x, y, c)
            }
        }
    }
    /** An ellipse turned by `rot` radians. */
    fun ellR(cx: Float, cy: Float, rx: Float, ry: Float, rot: Float, c: Int) {
        if (rx <= 0f || ry <= 0f) return
        if (abs(rot) < .01f) { ell(cx, cy, rx, ry, c); return }
        val r = max(rx, ry); val co = cos(rot); val si = sin(rot)
        for (y in (cy - r).toInt() - 1..ceil(cy + r).toInt()) for (x in (cx - r).toInt() - 1..ceil(cx + r).toInt()) {
            val dx = x - cx; val dy = y - cy; val u = (dx * co + dy * si) / rx; val v = (dy * co - dx * si) / ry
            if (u * u + v * v <= 1f) p(x, y, c)
        }
    }
    fun line(x0: Float, y0: Float, x1: Float, y1: Float, c: Int, t0: Float = 1f, t1: Float = t0) {
        val n = max(1, (max(abs(x1 - x0), abs(y1 - y0)) * 1.5f).toInt())
        for (i in 0..n) {
            val k = i / n.toFloat(); val x = x0 + (x1 - x0) * k; val y = y0 + (y1 - y0) * k; val t = t0 + (t1 - t0) * k
            if (t <= 1.2f) p(x.roundToInt(), y.roundToInt(), c) else ell(x, y, t / 2, t / 2, c)
        }
    }
    fun poly(c: Int, vararg v: Float) {
        val n = v.size / 2; var lo = Float.MAX_VALUE; var hi = -Float.MAX_VALUE
        for (i in 0 until n) { lo = min(lo, v[i * 2 + 1]); hi = max(hi, v[i * 2 + 1]) }
        for (y in lo.roundToInt()..hi.roundToInt()) {
            val xs = ArrayList<Float>(); val fy = y + 0.01f
            for (i in 0 until n) {
                val j = (i + 1) % n; val y0 = v[i * 2 + 1]; val y1 = v[j * 2 + 1]
                if ((y0 <= fy) != (y1 <= fy)) xs.add(v[i * 2] + (fy - y0) / (y1 - y0) * (v[j * 2] - v[i * 2]))
            }
            xs.sort(); var i = 0
            while (i + 1 < xs.size) { for (x in xs[i].roundToInt()..xs[i + 1].roundToInt()) p(x, y, c); i += 2 }
        }
    }
    fun blit(s: Px, dx: Int, dy: Int, flipX: Boolean = false, flipY: Boolean = false, scale: Int = 1) {
        for (y in 0 until s.h * scale) for (x in 0 until s.w * scale) {
            val c = s.a[(if (flipY) s.h - 1 - y / scale else y / scale) * s.w + (if (flipX) s.w - 1 - x / scale else x / scale)]
            if (c != 0) p(dx + x, dy + y, c)
        }
    }
    /** One dark pixel around everything drawn so far, which keeps the pet readable on any background. */
    fun outline(c: Int) {
        val s = a.copyOf()
        // Light from above: brighten the top edge and darken the underside before the outline goes on.
        for (y in 0 until h) for (x in 0 until w) {
            val i = y * w + x; if (s[i] == 0) continue
            fun gone(d: Int) = y + d !in 0 until h || s[i + d * w] == 0
            if (gone(-1)) a[i] = mix(s[i], -1, .26f) else if (gone(-2)) a[i] = mix(s[i], -1, .12f) else if (gone(1)) a[i] = mix(s[i], c, .3f) else if (gone(2)) a[i] = mix(s[i], c, .14f)
        }
        fun on(x: Int, y: Int) = x in 0 until w && y in 0 until h && s[y * w + x] != 0
        for (y in 0 until h) for (x in 0 until w) if (s[y * w + x] == 0 && (on(x - 1, y) || on(x + 1, y) || on(x, y - 1) || on(x, y + 1))) a[y * w + x] = c
    }
    fun shade(c: Int, t: Float) { for (i in a.indices) if (a[i] != 0) a[i] = mix(a[i], c, t) }
    fun shadeAt(x: Int, y: Int, c: Int, t: Float) { val o = g(x, y); if (o != 0) p(x, y, mix(o, c, t)) }
}
