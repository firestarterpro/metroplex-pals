package com.firestarterpro.wildellum

import kotlin.math.abs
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
    override val bite = 21 to 31
    override val wheels = floatArrayOf()

    override fun Brush.trick(q: Pose) { show(this@Bunting, q, if (sin(q.t * 16f) > -.2f) "trick" else "stand", dy = -abs(sin(q.t * 8f)) * 3); tune(q, 23f, -36f) }
    override fun Brush.act(q: Pose) { show(this@Bunting, q, if ((q.t * 6).toInt() % 3 != 0) "act" else "stand"); tune(q, 23f, -36f) }
    override fun Brush.zoom(q: Pose) = show(this@Bunting, q, if (q.rush < 0f) "trick" else "fast", dy = -10f + sin(q.spin) * 2)
    override fun Brush.step(q: Pose) = if (q.gallop) show(this@Bunting, q, if (beat(q.t) % 2 == 0) "fast" else "trick", dy = -6f) else show(this@Bunting, q, when (beat(q.t)) { 0 -> "walk1"; 2 -> "walk2"; else -> "stand" })
    override fun dyeOf(q: Pose) = if (q.path == Path.HYBRID) 1 else 0
    /** Neon: every color turned up. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if (s < .45f || v < .3f) c else if (h in 210f..250f) mix(INK, rgb(0x4D74FF), v * 1.25f.coerceAtMost(1f)) else if (h > 335f || h < 12f) mix(INK, rgb(0xFF3D7E), (v * 1.15f).coerceAtMost(1f)) else if (h in 70f..110f) mix(INK, rgb(0xC8FF3C), (v * 1.1f).coerceAtMost(1f)) else c }
}
