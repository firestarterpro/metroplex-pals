package com.firestarterpro.metroplexpals

/** Where to find the frames on a sprite sheet shared with the website: cells side by side, facing left, feet at (fx, fy). */
class Cut(val id: String, val cw: Int, val ch: Int, val fx: Int, val fy: Int, val tags: Map<String, IntArray>)

/** A sheet that has been unpacked, ready to draw. */
class Strip(val sheet: Px, val cut: Cut) {
    val cw get() = cut.cw; val ch get() = cut.ch
    fun frame(tag: String, k: Float): Int { val f = cut.tags[tag] ?: cut.tags["idle"] ?: return 0; return f[Math.floorMod(k.toInt(), f.size)] }
    companion object {
        fun read(text: String): Map<String, Cut> = text.lines().filter { it.isNotBlank() }.associate { l ->
            val w = l.split(" ").filter { it.isNotEmpty() }
            w[0] to Cut(w[0], w[1].toInt(), w[2].toInt(), w[3].toInt(), w[4].toInt(), w.drop(5).associate { t -> t.substringBefore('=') to t.substringAfter('=').split(",").map { it.toInt() }.toIntArray() })
        }
    }
}

/** Finds pictures by name. Android and the PC tests each open PNG files their own way. */
interface Art { fun strip(id: String): Strip? }

/** Draws one cell with its corner at (x, y). `tint` darkens or colours it. */
fun Px.cell(s: Strip, f: Int, x: Int, y: Int, flip: Boolean = false, tint: Int = 0, k: Float = 0f, solid: Int = 0) {
    val sx = f * s.cw; if (sx + s.cw > s.sheet.w) return
    for (j in maxOf(0, -y) until minOf(s.ch, h - y)) for (i in maxOf(0, -x) until minOf(s.cw, w - x)) {
        val c = s.sheet.a[j * s.sheet.w + sx + if (flip) s.cw - 1 - i else i]; if (c != 0) a[(y + j) * w + x + i] = if (solid != 0) solid else if (k > 0f) mix(c, tint, k) else c
    }
}
/** Draws a frame with its feet at (x, y). Sheets face left, so `right` turns it round. */
fun Px.stand(s: Strip, f: Int, x: Float, y: Int, right: Boolean = false, tint: Int = 0, k: Float = 0f, solid: Int = 0) = cell(s, f, (x - if (right) s.cw - 1 - s.cut.fx else s.cut.fx).toInt(), y - s.cut.fy, right, tint, k, solid)
/** A backdrop that repeats sideways for ever. `top` is the first row of it to show. */
fun Px.layer(s: Strip, off: Float, top: Int, y0: Int = 0, y1: Int = h, tint: Int = 0, k: Float = 0f) {
    val sw = s.sheet.w; val o = Math.floorMod(off.toInt(), sw)
    for (y in y0 until y1) { val r = y - y0 + top; if (r !in 0 until s.sheet.h) continue; for (x in 0 until w) { val c = s.sheet.a[r * sw + (x + o) % sw]; if (c != 0) a[y * w + x] = if (k > 0f) mix(c, tint, k) else c } }
}
