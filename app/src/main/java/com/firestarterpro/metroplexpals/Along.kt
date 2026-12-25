package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** What the watch shows while a game is open on the phone. Only drawing and no Android here, so a PC can make pictures of it. The screen in GameView keeps the numbers. */
object Along {
    private const val N = Scenes.N
    private val DEEP = rgb(0x04080C); private val FAR = rgb(0x0F2A28); private val EDGE = rgb(0x0B0D18)

    /** A forest at night. It gets lighter in the middle as something comes near. */
    fun woods(o: Px, t: Float, near: Float) {
        for (y in 0 until N) o.a.fill(mix(FAR, DEEP, abs(y - 60) / 56f), y * N, y * N + N)
        for (i in 0..8) o.rect(i * 14 - 3 + i * 37 % 7, 0, 3 + i % 2 * 2, 84, mix(FAR, DEEP, .5f))
        Land.glow(o, 57f, 58f, 44, rgb(0x8FE0A8), near * .42f)
        val soil = mix(rgb(0x0C1D16), rgb(0x2C5A3C), near * .5f); for (y in 82 until N) o.a.fill(mix(soil, DEEP, (y - 82) / 26f), y * N, y * N + N)
        for (i in 0 until N) { val q = i * 7919 % 7; o.rect(i, 82 - q % 4, 1, q % 4, soil) }
        for (i in 0..5) if (sin(t * (1.1f + i * .23f) + i * 2) > .35f) o.p((16 + i * 37 % 86 + sin(t * .5f + i) * 5).toInt(), (24 + i * 23 % 46 + cos(t * .4f + i) * 4).toInt(), rgb(0xE8F59A))
    }
    /** Trunks and leaves right in front of you, over everything else. */
    fun leaves(o: Px, t: Float) {
        for ((x, w) in listOf(3f to 13f, 111f to 11f)) { o.line(x, 0f, x, 114f, DEEP, w); o.line(x, 104f, x + (57 - x) * .2f, 114f, DEEP, 9f, 5f) }
        for (i in 0..7) o.ell(4f + i * 15 + sin(t * .8f + i) * 1.5f, 4f + i * 5 % 4, 11f, 7f + i * 3 % 5, DEEP)
    }

    /** An animal with its feet at (x, y), as big as fits, because they come in every size. Small ones grow in whole steps so their pixels stay square. `dark` hides it. */
    fun beast(o: Px, s: Strip, tag: String, k: Float, x: Float, y: Int, wide: Int, tall: Int, right: Boolean = false, dark: Float = 0f) {
        val z = min(wide / s.cw.toFloat(), tall / s.ch.toFloat()).let { if (it >= 1f) min(3f, floor(it)) else it }; val x0 = s.frame(tag, k) * s.cw; if (x0 + s.cw > s.sheet.w) return
        val left = (x - (if (right) s.cw - 1 - s.cut.fx else s.cut.fx) * z).toInt(); val top = y - (s.cut.fy * z).toInt()
        for (j in 0 until (s.ch * z).toInt()) for (i in 0 until (s.cw * z).toInt()) {
            val u = min(s.cw - 1, (i / z).toInt()); val c = s.sheet.a[min(s.ch - 1, (j / z).toInt()) * s.sheet.w + x0 + if (right) s.cw - 1 - u else u]; if (c != 0) o.p(left + i, top + j, if (dark > 0f) mix(c, DEEP, dark) else c)
        }
    }
    /** A new friend hops from one side to the other. `k` runs 0 to 1. */
    fun hop(o: Px, s: Strip, k: Float, t: Float) {
        val x = -24 + k * 162; val y = 86 - (abs(sin(k * PI.toFloat() * 5)) * 13).toInt(); beast(o, s, "move", t * 9, x, y, 52, 38, true)
        for (i in 0..2) Scenes.heart(o, x + (i - 1) * 13 - 4, 38 + sin(t * 5 + i * 2) * 4 + i % 2 * 5)
    }

    /** The animal's heart. `thump` is 1 on the beat and fades to 0. Below 0 there is nobody to feel. */
    fun heart(o: Px, thump: Float) {
        val k = 2.1f + thump.coerceAtLeast(0f) * 1.3f; val y = 95f; val c = if (thump < 0f) rgb(0x3A2030) else mix(rgb(0xB02C48), rgb(0xFF6A86), thump)
        fun one(g: Float, c: Int) { o.ell(57 - 1.5f * k, y, 1.9f * k + g, 1.9f * k + g, c); o.ell(57 + 1.5f * k, y, 1.9f * k + g, 1.9f * k + g, c); o.poly(c, 57 - 3.2f * k - g, y + .7f * k, 57 + 3.2f * k + g, y + .7f * k, 57f, y + 4.4f * k + g) }
        one(1.2f, DEEP); one(0f, c)
    }

    private val rad = FloatArray(N * N); private val up = FloatArray(N * N)
    init { for (y in 0 until N) for (x in 0 until N) { val dx = x - 56.5f; val dy = y - 56.5f; rad[y * N + x] = sqrt(dx * dx + dy * dy); up[y * N + x] = abs(atan2(dx, dy)) / PI.toFloat() } }
    /** How still the hand is: a ring that fills from the bottom up both sides, and turns green when it is still enough. */
    fun calm(o: Px, v: Float) {
        val c = if (v > .6f) rgb(0x7CC77F) else Scenes.GRUB
        for (i in rad.indices) { val r = rad[i]; if (r > 57f) o.a[i] = rgb(0) else if (r >= 50.6f) o.a[i] = if (r < 51.6f || r > 56f) EDGE else if (up[i] <= v) c else mix(c, EDGE, .8f) }
    }

    /** A rope loop seen from above, with its tail in your hand. `turn` is in radians, and `near` is how close the stray is. */
    fun rope(o: Px, turn: Float, near: Float) {
        val light = mix(rgb(0xE8C98A), WHITE, near * .5f); val dark = rgb(0x9A7440); val y = 60f; val rx = 33f; val ry = 27f
        val kx = 57 + cos(turn) * rx; val ky = y + sin(turn) * ry; for ((c, w) in listOf(INK to 5.4f, dark to 3f)) { o.line(kx, ky, 57 + cos(turn) * 12, 96f, c, w); o.line(57 + cos(turn) * 12, 96f, 57f, 114f, c, w) }
        for (i in 0 until 72) { val a = i / 36f * PI.toFloat(); o.ell(57 + cos(a) * rx, y + sin(a) * ry, 3.4f, 3.4f, INK) }
        for (i in 0 until 72) { val a = turn + i / 36f * PI.toFloat(); o.ell(57 + cos(a) * rx, y + sin(a) * ry, 2.2f, 2.2f, if (i % 6 < 3) light else dark) }
        o.ell(kx, ky, 4.6f, 4.6f, INK); o.ell(kx, ky, 3.2f, 3.2f, light)
    }
}
