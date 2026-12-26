package com.firestarterpro.wildellum

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

val INK = rgb(0x1B1420)
val WHITE = rgb(0xFFFFFF)

enum class Mood { OK, HAPPY, SAD, SLEEP, FOCUS, WILD }

/** One frame of a pet. `t` is seconds. `trick` runs 1 to 0 after a tap; `act` runs 0 to 1 while it does its own thing. */
class Pose(val t: Float, val mood: Mood = Mood.OK, val stage: Stage = Stage.ADULT, val path: Path = Path.NONE, val chew: Boolean = false, val trick: Float = 0f,
           val lookX: Int = 0, val lookY: Int = 0, val run: Boolean = false, val zone: Zone = Zone.RANCH, val act: Float = 0f, val dark: Float = 0f,
           /** The picture of a chosen hat and how it fits. It takes the place of the grown pal's own hat or headphones. */
           val hat: Px? = null, val fit: Hat = Hat.OWN,
           /** Cartoon speed: above 0 it stretches forward, below 0 it leans back. `spin` turns the wheels its legs blur into; under 0 there are none. */
           val rush: Float = 0f, val spin: Float = -1f,
           /** Flat out, for games where it really runs. */
           val gallop: Boolean = false) {
    val whirl get() = spin >= 0
    /** True when each leg is drawn stepping by itself. */
    val steps get() = run && !whirl
    /** At the top of a boost it stretches out flat, and the wheels are gone. */
    val boost get() = whirl && rush > 1.15f
    val metro get() = zone == Zone.METRO
}

/** Drawing tools shared by every animal. Units are art pixels from the feet at (0, 0): x to the right, y negative going up. */
class Brush {
    companion object { const val W = 144; const val H = 84; const val FX = 72f; const val FY = 74f }
    val px = Px(W, H)
    private var s = 1f; private var oy = 0f; private var rot = 0f; private var co = 1f; private var si = 0f; private var ax = 0f; private var ay = 0f
    private val airy = ArrayList<() -> Unit>()
    /** Dust, sparkles and sound waves: drawn last, without the dark outline. */
    fun air(f: () -> Unit) { val r = rot; val x = ax; val y = ay; airy += { turn(r, x, y); f() } }
    /** The pal's picture. Everything else is drawn in front of it, with an outline of its own. */
    private val base = Px(W, H)
    fun finish() { px.outline(INK); for (i in px.a.indices) if (px.a[i] == 0) px.a[i] = base.a[i]; airy.forEach { it() }; airy.clear() }
    /** Draws one of the pal's pictures, with its hat and collar. (dx, dy) moves it. `sag` lets the upper body sink one pixel, which is how it breathes, nods and chews. */
    fun show(a: Animal, q: Pose, name: String, dx: Float = 0f, dy: Float = 0f, sag: Boolean = false, hat: Boolean = true) {
        val shot = Album.of(a).shot(q.stage, name); val dye = a.dyeOf(q); val cut = if (sag) (-shot.h * .36f).toInt() else -10_000; base.clear()
        fun at(u: Int, v: Int) = shot.at(u - shot.left, (if (v <= cut) v - 1 else v) - shot.top, dye)
        if (rot == 0f && kx == 1f && ky == 1f && lean == 0f) {
            val x = FX.toInt() + (dx * s).roundToInt(); val y = FY.toInt() + ((dy + oy) * s).roundToInt()
            for (v in shot.top..0) for (u in shot.left until shot.left + shot.w) { val c = at(u, v); if (c != 0) base.p(x + u, y + v, c) }
        } else for (j in 0 until H) { val b = ((j + .5f - FY) / s - oy) / ky; for (i in 0 until W) {
            val m = ((i + .5f - FX) / s + b * lean) / kx; val u = ((m - ax) * co + (b - ay) * si + ax - dx) * s; val v = ((b - ay) * co - (m - ax) * si + ay - dy) * s; val c = at(floor(u).toInt(), floor(v).toInt()); if (c != 0) base.p(i, j, c) } }
        val sink = if (sag) 1f else 0f
        shot.collar?.let { collar(q, it.x / s + dx, (it.y + sink) / s + dy, it.w / 1.05f) }
        if (hat) shot.hat?.let { wear(q, it.x / s + dx, (it.y + sink) / s + dy, it.w / 1.05f, side = a.sideways && a.species != Species.BAT) }
    }
    private var kx = 1f; private var ky = 1f; private var lean = 0f
    fun start(scale: Float, hop: Float, rush: Float = 0f) { px.clear(); base.clear(); airy.clear(); s = scale; oy = hop; kx = 1 + rush * if (rush > 0) .2f else .1f; ky = 1 - rush * if (rush > 0) .13f else -.02f; lean = rush * if (rush > 0) .2f else .42f; turn(0f, 0f, 0f) }
    /** Leans everything drawn after this around a point. Negative tips the nose up. */
    fun turn(a: Float, x: Float, y: Float) { rot = a; co = cos(a); si = sin(a); ax = x; ay = y }
    private fun X(x: Float, y: Float) = FX + (((x - ax) * co - (y - ay) * si + ax) * kx - ((x - ax) * si + (y - ay) * co + ay) * lean) * s
    private fun Y(x: Float, y: Float) = FY + (((x - ax) * si + (y - ay) * co + ay) * ky + oy) * s
    fun e(x: Float, y: Float, rx: Float, ry: Float, c: Int, tilt: Float = 0f) = px.ellR(X(x, y), Y(x, y), rx * s * kx, ry * s * ky, rot + tilt, c)
    fun l(x0: Float, y0: Float, x1: Float, y1: Float, c: Int, a: Float, b: Float = a) = px.line(X(x0, y0), Y(x0, y0), X(x1, y1), Y(x1, y1), c, a * s, b * s)
    fun dot(x: Float, y: Float, c: Int) = px.p(X(x, y).toInt(), Y(x, y).toInt(), c)
    fun poly(c: Int, vararg v: Float) { val o = FloatArray(v.size); for (i in v.indices step 2) { o[i] = X(v[i], v[i + 1]); o[i + 1] = Y(v[i], v[i + 1]) }; px.poly(c, *o) }
    /** Recolours a spot only where the animal is already drawn, so markings never spill over the edge. */
    fun mark(x: Float, y: Float, rx: Float, ry: Float, c: Int, k: Float = 1f) {
        val cx = X(x, y); val cy = Y(x, y); val a = rx * s * kx; val b = ry * s * ky
        for (j in (cy - b).toInt()..(cy + b).toInt() + 1) for (i in (cx - a).toInt()..(cx + a).toInt() + 1) { val u = (i - cx) / a; val v = (j - cy) / b; if (u * u + v * v <= 1f) px.shadeAt(i, j, c, k) }
    }

    fun eyes(q: Pose, x: Float, y: Float, gap: Float, size: Float = 2.6f, iris: Int = 0, slit: Boolean = false) {
        val blink = q.mood == Mood.SLEEP || (q.t % 3.7f) < 0.14f || (q.t % 9.1f) in 0.3f..0.42f
        for (d in listOf(-gap, gap)) {
            val cx = x + d
            when {
                q.mood == Mood.HAPPY || q.trick > 0.5f -> { l(cx - 2, y + 1, cx, y - 1, INK, 1f); l(cx, y - 1, cx + 2, y + 1, INK, 1f) }
                blink -> { l(cx - 2.2f, y + .2f, cx, y + 1.4f, INK, 1.3f); l(cx, y + 1.4f, cx + 2.2f, y + .2f, INK, 1.3f) }
                else -> {
                    val lx = cx + q.lookX * .8f; val ly = y + q.lookY * .8f
                    e(cx, y, size, size * 1.2f, if (iris != 0) iris else WHITE)
                    if (slit && q.dark < .5f) e(lx, ly, size * .36f, size * .9f, INK) else e(lx, ly, size * .66f, size * .8f, INK)
                    dot(lx - .9f, ly - .9f, WHITE)
                    if (q.mood == Mood.SAD) l(cx - 2.6f, y - size - 1.6f + if (d < 0) 1.4f else -.4f, cx + 2.6f, y - size - 1.6f + if (d < 0) -.4f else 1.4f, INK, 1f)
                    if (q.mood == Mood.WILD) l(cx - 2.6f, y - size - 1.6f + if (d < 0) -.6f else 1.6f, cx + 2.6f, y - size - 1.6f + if (d < 0) 1.6f else -.6f, INK, 1f)
                }
            }
        }
    }

    fun mouth(q: Pose, x: Float, y: Float, open: Boolean = false) {
        when {
            q.chew -> e(x, y, 1.6f, if ((q.t * 6).toInt() % 2 == 0) 2f else .8f, rgb(0x7A2638))
            open -> e(x, y + .6f, 2.4f, 2.6f, rgb(0x7A2638))
            q.mood == Mood.SLEEP -> e(x, y, 1f, .8f, INK)
            q.mood == Mood.SAD -> { l(x - 2, y + 1, x, y, INK, 1f); l(x, y, x + 2, y + 1, INK, 1f) }
            q.mood == Mood.HAPPY || q.trick > .5f -> e(x, y, 2.2f, 1.8f, rgb(0xC2415A))
            else -> { l(x - 2, y, x, y + 1, INK, 1f); l(x, y + 1, x + 2, y, INK, 1f) }
        }
    }

    /** What the grown pet wears: its path in one glance. (x, y) is the top of the head, w half its width. From the side only the near ear cup shows. */
    fun wear(q: Pose, x: Float, y: Float, w: Float, side: Boolean = false) {
        if (q.hat != null) { put(q.hat, q.fit, x, y, w); return }
        if (q.stage != Stage.ADULT) return
        if (q.path == Path.RANCH_HAND || q.path == Path.HYBRID) {
            val hat = if (q.path == Path.HYBRID) rgb(0x2A2F45) else rgb(0x9A6236); val band = if (q.path == Path.HYBRID) rgb(0x35E0D0) else rgb(0xE8D3A2)
            e(x, y, w + 4, 2.2f, hat); l(x - w - 4, y, x - w - 5, y - 3, hat, 2f); l(x + w + 4, y, x + w + 5, y - 3, hat, 2f)
            e(x, y - 4, w * .62f, 5f, hat); e(x - w * .2f, y - 6, w * .26f, 2.4f, mix(hat, WHITE, .16f)); l(x - w * .6f, y - 1.6f, x + w * .6f, y - 1.6f, band, 1.4f)
        }
        if (q.path == Path.STREETWISE) {
            val c = rgb(0xFF3D81)
            if (side) { val r = x - w * .8f - 2.6f; l(r, y + 6, r + 1.4f, y + 1.2f, c, 2f); l(r + 1.4f, y + 1.2f, x + w * .2f, y - .2f, c, 2.2f); e(r, y + 8, 2.6f, 3.6f, rgb(0x2B2B3A)); e(r, y + 8, 1.2f, 2f, rgb(0x35E0D0)); return }
            l(x - w - 1, y + 7, x - w * .7f, y, c, 2f); l(x - w * .7f, y, x + w * .7f, y, c, 2f); l(x + w * .7f, y, x + w + 1, y + 7, c, 2f)
            for (d in listOf(-1f, 1f)) { e(x + d * (w + 1), y + 9, 2.4f, 4f, rgb(0x2B2B3A)); e(x + d * (w + 1), y + 9, 1f, 2f, rgb(0x35E0D0)) }
        }
    }
    /** Shrinks a hat to fit the head and draws it last, because it has an outline of its own. */
    private fun put(h: Px, f: Hat, x: Float, y: Float, w: Float) = air {
        val hw = ((w * 2 + f.wide * 1.4f) * s).toInt().coerceAtLeast(6); val hh = (hw * h.h / h.w.toFloat()).toInt().coerceAtLeast(4)
        val left = (X(x, y) - hw / 2f).toInt(); val top = (Y(x, y + f.sink) - hh).toInt()
        for (j in 0 until hh) for (i in 0 until hw) {
            val x0 = i * h.w / hw; val x1 = maxOf(x0 + 1, (i + 1) * h.w / hw); val y0 = j * h.h / hh; val y1 = maxOf(y0 + 1, (j + 1) * h.h / hh)
            var r = 0; var g = 0; var b = 0; var on = 0
            for (v in y0 until y1) for (u in x0 until x1) { val c = h.g(if (f.turn) h.w - 1 - u else u, v); if (c != 0) { r += c shr 16 and 255; g += c shr 8 and 255; b += c and 255; on++ } }
            if (on * 2 >= (x1 - x0) * (y1 - y0)) px.p(left + i, top + j, rgb((r / on shl 16) or (g / on shl 8) or (b / on)))
        }
    }
    /** A neckerchief for ranch pets, a glowing collar for city ones. Only teens and up. */
    fun collar(q: Pose, x: Float, y: Float, w: Float, tilt: Float = 0f) {
        if (q.stage < Stage.TEEN) return
        val c = if (q.path == Path.STREETWISE || q.path == Path.NONE && q.metro) rgb(0x35E0D0) else if (q.path == Path.HYBRID) rgb(0xFFB52E) else rgb(0xD43D3D)
        e(x, y, w, 2f, c, tilt); if (c == rgb(0xD43D3D)) poly(c, x - w * .5f, y + 1, x + w * .6f, y + 1, x + w * .2f, y + 6) else e(x + w * .3f, y + 2.6f, 1.5f, 1.5f, rgb(0xFFD54A))
    }
    /** Two little music notes drifting up. */
    fun tune(q: Pose, x: Float, y: Float) = air { for (i in 0..1) { val k = (q.t * .9f + i * .5f) % 1f; val nx = x + k * 9 + sin(q.t * 6 + i) * 1.5f; val ny = y - k * 16; val c = rgb(if (i == 0) 0xFFD54A else 0x35E0D0); e(nx, ny, 1.8f, 1.4f, c); l(nx + 1.4f, ny, nx + 1.4f, ny - 5, c, 1f); l(nx + 1.4f, ny - 5, nx + 3.6f, ny - 4, c, 1f) } }
    /** Legs going too fast to see: a blurred wheel that stands on the ground at x. */
    fun wheel(x: Float, r: Float, c: Int, spin: Float) {
        val y = -r + .5f; e(x, y, r, r, c); e(x, y, r * .86f, r * .86f, mix(c, INK, .3f))
        for (i in 0..2) for (j in 0..6) { val a = spin + i * 2.094f - j * .13f; val u = r * (.28f + j * .1f); e(x + cos(a) * u, y + sin(a) * u, r * .2f, r * .2f, mix(c, WHITE, .55f - j * .05f)) }
        e(x, y, r * .24f, r * .24f, mix(c, INK, .5f))
    }
    /** Bits of dirt or dust flying back from the feet. */
    fun dust(q: Pose, x: Float, y: Float, c: Int, wide: Float = 22f, n: Int = 6) = air { for (i in 0 until n) { val k = (q.t * 1.9f + i / n.toFloat()) % 1f; e(x - k * wide, y - sin(k * 3.1f) * (6 + i % 3 * 3), 1.7f - k, 1.5f - k, c) } }
}

/** Draws any pet at any age: a picture from [Album] for the pose it is in, then its hat, wheels, dust and music on top. */
class Critters {
    private val b = Brush()

    fun draw(k: Species, q: Pose): Px {
        val scale = when (q.stage) { Stage.EGG -> 1f; Stage.BABY -> 0.62f; Stage.KID -> 0.76f; Stage.TEEN -> 0.9f; Stage.ADULT -> 1.05f }
        val lively = q.mood != Mood.SLEEP
        b.start(scale, if (q.run) -abs(sin(q.t * 14f)) * 3f else if (q.mood == Mood.HAPPY || q.mood == Mood.WILD) -abs(sin(q.t * 8f)) * 5f else 0f, q.rush)
        val a = Animals.of(k)
        if (q.stage == Stage.EGG) egg(a, q) else with(a) { b.draw(q, lively) }
        if (q.whirl && !q.boost) for ((i, x) in a.wheels.withIndex()) b.wheel(x, a.wheel, rgb(a.leg), q.spin + i * 1.1f)
        b.finish()
        if (q.dark > 0f) b.px.shade(rgb(0x101A4A), q.dark * .16f)
        return b.px
    }

    /** Draws a pet into a scene with its feet at (x, y), and a soft shadow under it. */
    fun put(o: Px, k: Species, q: Pose, x: Float, y: Int, flipX: Boolean = false, flipY: Boolean = false, shadow: Int = y, ghosts: Int = 0, gap: Int = 9) {
        val s = draw(k, q)
        if (!flipY) { val r = when (q.stage) { Stage.EGG -> 11f; Stage.BABY -> 11f; Stage.KID -> 14f; Stage.TEEN -> 17f; Stage.ADULT -> 20f }
            for (j in -3..3) for (i in -r.toInt()..r.toInt()) if (i * i / (r * r) + j * j / 9f <= 1f) o.shadeAt(x.toInt() + i, shadow + j, INK, .26f) }
        // Afterimages, faintest first.
        for (g in ghosts downTo 1) { val gx = (x - Brush.FX).toInt() - g * gap; val gy = y - Brush.FY.toInt(); val a = .5f / g; for (j in 0 until s.h) for (i in 0 until s.w) { val c = s.a[j * s.w + i]; if (c != 0) o.shadeAt(gx + i, gy + j, mix(c, WHITE, .25f), a) } }
        o.blit(s, (x - if (flipX) Brush.W - 1 - Brush.FX else Brush.FX).toInt(), y - if (flipY) Brush.H - 1 - Brush.FY.toInt() else Brush.FY.toInt(), flipX, flipY)
    }

    private fun egg(a: Animal, q: Pose) = with(b) {
        val sh = if (q.trick > 0) sin(q.t * 40f) * 2.5f * q.trick else sin(q.t * 2f) * 0.6f; val base = rgb(a.egg); val spot = rgb(a.mark); val ink = INK
        e(sh, -15f, 13f, 15.5f, base); mark(sh + 5, -9f, 11f, 11f, ink, .08f)
        when (a.pattern) {
            0 -> { e(sh + 5, -10f, 4f, 3f, spot); e(sh - 7, -9f, 2.6f, 2.6f, spot); e(sh + 6, -22f, 2.4f, 2f, spot) }
            1 -> for (i in 0..2) for (x in -13..13) mark(sh + x, -23f + i * 7.5f + sin(x * .9f) * 1.6f, .9f, 1.3f, spot)
            else -> for (i in 0..14) mark(sh + (i * 37 % 23) - 11f, -4f - (i * 53 % 24), 1.1f + i % 2 * .5f, 1f + i % 3 * .3f, spot)
        }
        mark(sh - 4, -20f, 4f, 5f, WHITE, .45f)
        if (q.lookY > 0) { l(sh - 9, -17f, sh - 4, -14f, ink, 1f); l(sh - 4, -14f, sh, -18f, ink, 1f); if (q.lookY > 1) { l(sh, -18f, sh + 5, -14f, ink, 1f); l(sh + 5, -14f, sh + 10, -17f, ink, 1f) } }
    }
}
