package com.firestarterpro.metroplexpals

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint

/** Unpacks the shared pictures: animals from the core, frames and scenery from this app. */
class PhoneArt(private val ctx: Context) : Art {
    private val here = Strip.read(ctx.assets.open("art/strips.txt").bufferedReader().readText()); private val got = HashMap<String, Strip?>()
    val icons = ctx.assets.open("art/icons.txt").bufferedReader().readText().trim().split(" ")
    fun open(id: String): Bitmap? = (Wild.picture(id) ?: if (id in here) ctx.assets.open("art/$id.png") else null)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false }) }
    override fun strip(id: String): Strip? = got.getOrPut(id) { val b = open(id) ?: return@getOrPut null; val o = Px(b.width, b.height); b.getPixels(o.a, 0, b.width, 0, 0, b.width, b.height); b.recycle(); for (i in o.a.indices) o.a[i] = if (o.a[i] ushr 24 > 100) rgb(o.a[i] and 0xFFFFFF) else 0; Strip(o, Wild.strips[id] ?: here.getValue(id)) }
}

const val DARK = 0xFF1C1438.toInt(); const val DIM = 0xFF474272.toInt(); const val CREAM = 0xFFFFECCB.toInt(); const val GOLD = 0xFFFFD98A.toInt(); const val MIST = 0xFFB9B2DC.toInt()

/** The field book's look: wood for what the pal does, paper for what it has written down. Measures are in units; one unit is one pixel of the frames' art. */
class Kit(private val ctx: Context, val art: PhoneArt) {
    class Hit(val l: Float, val t: Float, val r: Float, val b: Float, val run: () -> Unit)
    lateinit var c: Canvas; var k = 5f; val hits = ArrayList<Hit>()
    /** Where a finger is resting, so the button under it can light up. */
    var fx = -1f; var fy = -1f
    private val near = Paint().apply { isFilterBitmap = false }; private val soft = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); private val flat = Paint()
    private val ink = TextPaint(Paint.ANTI_ALIAS_FLAG); private val px = Typeface.createFromAsset(ctx.assets, "art/fieldnote.ttf"); private val plain = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val sheets = HashMap<String, Bitmap?>(); private val cells = HashMap<String, Bitmap?>()
    private val shade = Paint().apply { isFilterBitmap = false; colorFilter = ColorMatrixColorFilter(ColorMatrix(floatArrayOf(0f, 0f, 0f, 0f, 71f, 0f, 0f, 0f, 0f, 66f, 0f, 0f, 0f, 0f, 114f, 0f, 0f, 0f, .55f, 0f))) }
    private fun sheet(n: String) = sheets.getOrPut(n) { art.open(n) }
    private val src = Rect(); private val dst = RectF()
    private fun blit(b: Bitmap, sx: Int, sy: Int, sw: Int, sh: Int, x: Float, y: Float, w: Float, h: Float, p: Paint = near) { src.set(sx, sy, sx + sw, sy + sh); dst.set(Math.round(x * k).toFloat(), Math.round(y * k).toFloat(), Math.round((x + w) * k).toFloat(), Math.round((y + h) * k).toFloat()); c.drawBitmap(b, src, dst, p) }

    private val edge = mapOf("ui-sign" to 12, "ui-btn" to 6, "ui-btn-on" to 6, "ui-btn-hi" to 6, "ui-slot" to 8, "ui-slot-on" to 8, "ui-tab" to 8, "ui-tab-on" to 8, "ui-cover" to 11, "ui-slip" to 6, "ui-page" to 6, "ui-bar" to 5)
    fun frame(n: String, x: Float, y: Float, w: Float, h: Float) {
        val b = sheet(n) ?: return; val e = edge[n] ?: 6; val f = e.toFloat(); val mw = b.width - e * 2; val mh = b.height - e * 2; val tile = n == "ui-cover"
        fun run(sx: Int, sy: Int, sw: Int, sh: Int, dx: Float, dy: Float, dw: Float, dh: Float) { if (!tile) { blit(b, sx, sy, sw, sh, dx, dy, dw, dh); return }
            var yy = 0f; while (yy < dh) { val ph = minOf(sh.toFloat(), dh - yy); var xx = 0f; while (xx < dw) { val pw = minOf(sw.toFloat(), dw - xx); blit(b, sx, sy, Math.ceil(pw.toDouble()).toInt(), Math.ceil(ph.toDouble()).toInt(), dx + xx, dy + yy, pw, ph); xx += sw }; yy += sh } }
        run(e, e, mw, mh, x + f, y + f, w - f * 2, h - f * 2); run(e, 0, mw, e, x + f, y, w - f * 2, f); run(e, b.height - e, mw, e, x + f, y + h - f, w - f * 2, f); run(0, e, e, mh, x, y + f, f, h - f * 2); run(b.width - e, e, e, mh, x + w - f, y + f, f, h - f * 2)
        blit(b, 0, 0, e, e, x, y, f, f); blit(b, b.width - e, 0, e, e, x + w - f, y, f, f); blit(b, 0, b.height - e, e, e, x, y + h - f, f, f); blit(b, b.width - e, b.height - e, e, e, x + w - f, y + h - f, f, f)
    }
    fun paper(x: Float, y: Float, w: Float, h: Float) { val b = sheet("ui-paper") ?: return; c.save(); c.clipRect(x * k, y * k, (x + w) * k, (y + h) * k); var yy = y; while (yy < y + h) { var xx = x; while (xx < x + w) { blit(b, 0, 0, 64, 64, xx, yy, 64f, 64f); xx += 64 }; yy += 64 }; c.restore() }
    fun fill(x: Float, y: Float, w: Float, h: Float, color: Int) { flat.color = color; c.drawRect(x * k, y * k, (x + w) * k, (y + h) * k, flat) }
    /** One of the field book's own icons, 20 units square. */
    fun icon(n: String, x: Float, y: Float, s: Float = 20f) { val i = art.icons.indexOf(n); val b = sheet("ui-icons") ?: return; if (i >= 0) blit(b, i % 10 * 20, i / 10 * 20, 20, 20, x, y, s, s) }
    fun pip(on: Boolean, x: Float, y: Float) { sheet(if (on) "ui-pip" else "ui-pip-off")?.let { blit(it, 0, 0, it.width, it.height, x, y, it.width.toFloat(), it.height.toFloat()) } }
    /** A picture shared with the watch, by name. */
    fun pic(res: String, x: Float, y: Float, s: Float) { val b = cells.getOrPut("res:$res") { val id = ctx.resources.getIdentifier(res, "drawable", ctx.packageName); if (id == 0) null else BitmapFactory.decodeResource(ctx.resources, id) } ?: return; dst.set(x * k, y * k, (x + s) * k, (y + s) * k); c.drawBitmap(b, null, dst, soft) }
    fun tiny(p: Px, key: String, x: Float, y: Float, scale: Float) { cells.getOrPut("px:$key") { bitmap(p) }?.let { blit(it, 0, 0, it.width, it.height, x, y, it.width * scale, it.height * scale) } }
    fun bitmap(p: Px): Bitmap = Bitmap.createBitmap(p.a, p.w, p.h, Bitmap.Config.ARGB_8888)
    /** Draws a picture as big as fits in the box, in whole steps when it can, standing on the bottom edge. */
    fun fit(b: Bitmap, x: Float, y: Float, w: Float, h: Float, dark: Boolean = false) { val s = minOf(w / b.width, h / b.height).let { if (it >= 1f) Math.floor(it.toDouble()).toFloat() else it }; blit(b, 0, 0, b.width, b.height, x + (w - b.width * s) / 2, y + h - b.height * s, b.width * s, b.height * s, if (dark) shade else near) }
    fun beast(id: String): Bitmap? = cells.getOrPut("wild:$id") { val s = art.strip(id) ?: return@getOrPut null; val o = Px(s.cw, s.ch); o.cell(s, s.frame("idle", 0f), 0, 0, true); bitmap(cut(o.a, o.w, o.h)) }
    fun made(key: String, f: () -> Px): Bitmap = cells.getOrPut("made:$key") { bitmap(f()) }!!

    // ---- words ----
    fun width(s: String, size: Float = 10f, pixel: Boolean = true): Float { ink.typeface = if (pixel) px else plain; ink.textSize = size * k; return ink.measureText(s) / k }
    /** One line. `at` is -1 for left, 0 for centred, 1 for right. It shrinks to fit `max`. */
    fun text(s: String, x: Float, y: Float, color: Int = CREAM, size: Float = 10f, at: Int = -1, max: Float = 1e6f, pixel: Boolean = true, edge: Int = 0) {
        val w = width(s, size, pixel); if (w > max) ink.textSize *= max / w; ink.textAlign = when (at) { -1 -> Paint.Align.LEFT; 0 -> Paint.Align.CENTER; else -> Paint.Align.RIGHT }
        if (edge != 0) { ink.color = edge; for ((dx, dy) in listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f)) c.drawText(s, (x + dx) * k, (y + dy) * k, ink) }; ink.color = color; c.drawText(s, x * k, y * k, ink)
    }
    private fun cutTo(s: String, size: Float, max: Float): String { if (width(s, size, false) <= max) return s; var n = s.length; while (n > 1 && width(s.take(n).trimEnd() + "…", size, false) > max) n--; return s.take(n).trimEnd() + "…" }
    /** A short label in the middle of a card: one line, or two smaller ones when it is long. `y` is where one line would sit. */
    fun label(s: String, x: Float, y: Float, color: Int, size: Float, max: Float) {
        if (width(s, size, false) <= max * 1.12f) { text(s, x, y, color, size, 0, max, false); return }; val z = size * .86f; val words = s.split(" ")
        if (words.size == 1) { text(s, x, y, color, size, 0, max, false); return }; val at = (1 until words.size).minByOrNull { i -> maxOf(width(words.take(i).joinToString(" "), z, false), width(words.drop(i).joinToString(" "), z, false)) }!!
        val a = words.take(at).joinToString(" "); val b = words.drop(at).joinToString(" "); val fit = maxOf(width(a, z, false), width(b, z, false)); if (fit <= max * 1.3f) { text(a, x, y - z * .62f, color, z, 0, max, false); text(b, x, y + z * .42f, color, z, 0, max, false) }
        else { var n = 1; while (n < words.size && width(words.take(n + 1).joinToString(" "), z, false) <= max) n++; text(words.take(n).joinToString(" "), x, y - z * .62f, color, z, 0, max, false); text(cutTo(words.drop(n).joinToString(" "), z, max), x, y + z * .42f, color, z, 0, max, false) }
    }
    private val laid = HashMap<String, StaticLayout>()
    private fun lay(s: String, w: Float, size: Float, color: Int, mid: Boolean) = laid.getOrPut("$w|$size|$color|$mid|$s") { if (laid.size > 200) laid.clear(); val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = plain; textSize = size * k; this.color = color }; StaticLayout.Builder.obtain(s, 0, s.length, p, (w * k).toInt().coerceAtLeast(1)).setLineSpacing(0f, 1.12f).setAlignment(if (mid) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL).build() }
    fun tall(s: String, w: Float, size: Float = 8f) = lay(s, w, size, DARK, false).height / k
    /** A paragraph, from its top left corner. Gives back how tall it is. */
    fun para(s: String, x: Float, y: Float, w: Float, color: Int = DARK, size: Float = 8f, mid: Boolean = false): Float { val l = lay(s, w, size, color, mid); c.save(); c.translate(x * k, y * k); l.draw(c); c.restore(); return l.height / k }

    // ---- touch ----
    /** Scrolled pages draw their buttons moved up by this much, and only those inside the window can be touched. */
    var shift = 0f; var top = 0f; var bottom = 1e6f
    fun hit(x: Float, y: Float, w: Float, h: Float, run: () -> Unit) { val a = maxOf(y - shift, top); val b = minOf(y + h - shift, bottom); if (b > a) hits += Hit(x, a, x + w, b, run) }
    fun lit(x: Float, y: Float, w: Float, h: Float) = fx in x..x + w && fy + shift in y..y + h && fy in top..bottom
    /** A wooden button. `res` is a picture shared with the watch, `icon` one of the field book's. */
    fun button(x: Float, y: Float, w: Float, h: Float, label: String, icon: String = "", res: String = "", on: Boolean = false, note: String = "", run: () -> Unit) {
        frame(if (on) "ui-btn-on" else if (lit(x, y, w, h)) "ui-btn-hi" else "ui-btn", x, y, w, h); val pic = icon.isNotEmpty() || res.isNotEmpty()
        if (h > 42 || h > 34 && w < 80) { val s = h - 21; if (res.isNotEmpty()) pic(res, x + (w - s) / 2, y + 4, s) else icon(icon, x + (w - 20) / 2, y + (h - 34) / 2); label(label, x + w / 2, y + h - 6.5f, CREAM, 8f, w - 7) }
        else { val s = if (res.isNotEmpty()) h - 9 else 20f; if (res.isNotEmpty()) pic(res, x + 6, y + 4, s) else if (pic) icon(icon, x + 5, y + (h - 21) / 2); val tx = x + if (pic) s + 11 else 9f; val mw = x + w - tx - 7; if (note.isEmpty()) text(label, tx, y + h / 2 + 2.6f, max = mw, size = 8.4f, pixel = false) else { text(label, tx, y + h / 2 - 1.5f, max = mw, size = 8.4f, pixel = false); text(note, tx, y + h / 2 + 8.2f, MIST, 7f, max = mw, pixel = false) } }
        hit(x, y, w, h, run)
    }
    fun bar(x: Float, y: Float, w: Float, v: Float, color: Int) { frame("ui-bar", x, y, w, 12f); val n = ((w - 8) * v.coerceIn(0f, 1f)); fill(x + 4, y + 4, n, 4f, color); fill(x + 4, y + 4, n, 1f, mix(color, -1, .35f)) }
}
