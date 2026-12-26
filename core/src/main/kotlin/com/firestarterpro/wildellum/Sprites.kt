package com.firestarterpro.wildellum

import java.io.ByteArrayOutputStream
import java.util.zip.InflaterInputStream
import kotlin.math.abs

/** Where something sits on a picture, in pixels from the feet: x forward, y negative going up, w half its width. */
class Pin(val x: Float, val y: Float, val w: Float)

/** One picture of a pal at one age. (left, top) is its corner measured from the feet. */
class Shot(val w: Int, val h: Int, val left: Int, val top: Int, val hat: Pin?, val collar: Pin?, val eye: Pin?, private val look: Album, private val sx: Int, private val sy: Int) {
    /** The color at (x, y), or 0. `dye` is one of the animal's other color sets. */
    fun at(x: Int, y: Int, dye: Int): Int { if (x !in 0 until w || y !in 0 until h) return 0; val i = look.px[(sy + y) * look.w + sx + x].toInt() and 255; return if (i == 0) 0 else look.colors(dye)[i] }
}

/** Every picture of one pal: the owner's Meta AI art, shrunk by tools/pal_art.py to one pixel per game pixel at each age. */
class Album(val a: Animal) {
    val w: Int; val px: ByteArray; private val own: IntArray; private val dyed = HashMap<Int, IntArray>(); private val shots = HashMap<String, Shot>()
    init {
        val name = a.species.name.lowercase(); fun open(f: String) = Album::class.java.getResourceAsStream("/pals/$f")!!
        val png = open("$name.png").use { it.readBytes() }; fun int(i: Int) = (0..3).fold(0) { v, k -> (v shl 8) or (png[i + k].toInt() and 255) }
        var at = 8; var wide = 0; var tall = 0; var pal = IntArray(0); val zip = ByteArrayOutputStream()
        while (at < png.size) {
            val n = int(at); val d = at + 8
            when (String(png, at + 4, 4, Charsets.US_ASCII)) {
                "IHDR" -> { wide = int(d); tall = int(d + 4); require(png[d + 8].toInt() == 8 && png[d + 9].toInt() == 3 && png[d + 12].toInt() == 0) { "$name.png must be a plain 8-bit picture with a palette" } }
                "PLTE" -> pal = IntArray(n / 3) { rgb((png[d + it * 3].toInt() and 255 shl 16) or (png[d + it * 3 + 1].toInt() and 255 shl 8) or (png[d + it * 3 + 2].toInt() and 255)) }
                "IDAT" -> zip.write(png, d, n)
            }
            at = d + n + 4
        }
        val raw = InflaterInputStream(zip.toByteArray().inputStream()).use { it.readBytes() }; w = wide; own = pal; px = ByteArray(wide * tall)
        for (y in 0 until tall) { val kind = raw[y * (wide + 1)].toInt(); for (x in 0 until wide) {
            val left = if (x > 0) px[y * wide + x - 1].toInt() and 255 else 0; val up = if (y > 0) px[(y - 1) * wide + x].toInt() and 255 else 0; val both = if (x > 0 && y > 0) px[(y - 1) * wide + x - 1].toInt() and 255 else 0
            val guess = when (kind) { 1 -> left; 2 -> up; 3 -> (left + up) / 2; 4 -> { val p = left + up - both; val l = abs(p - left); val u = abs(p - up); val b = abs(p - both); if (l <= u && l <= b) left else if (u <= b) up else both }; else -> 0 }
            px[y * wide + x] = (raw[y * (wide + 1) + 1 + x] + guess).toByte() } }
        fun spot(s: String) = if (s == "-") null else s.split(",").map { it.toFloat() }.let { Pin(it[0], it[1], it.getOrElse(2) { 0f }) }
        for (r in open("$name.txt").bufferedReader().readLines()) { val v = r.split(" "); if (v.size < 11) continue; val n = v.subList(2, 8).map { it.toInt() }; shots[v[0] + v[1]] = Shot(n[2], n[3], n[4], n[5], spot(v[8]), spot(v[9]), spot(v[10]), this, n[0], n[1]) }
    }
    fun colors(dye: Int) = if (dye == 0) own else dyed.getOrPut(dye) { IntArray(own.size) { a.dye(own[it] and 0xFFFFFF, dye).let(::rgb) } }
    fun shot(stage: Stage, name: String) = shots.getValue(stage.name + name)
    fun has(stage: Stage, name: String) = stage.name + name in shots

    companion object { private val all = HashMap<Species, Album>(); @Synchronized fun of(a: Animal) = all.getOrPut(a.species) { Album(a) } }
}
