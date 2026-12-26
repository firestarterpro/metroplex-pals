package com.firestarterpro.wildellum

import kotlin.math.sin

/** Maverick Mustang. Rears up when tapped, and never wears out from playing. */
object Mustang : Animal(Species.MUSTANG, Say("Maverick Mustang", "Mustang", "Mustang"), Say("Plays all day", "Never tires of play", "Juega sin cansarse"),
    Say("Ranch Mav", "Ranch Mustang", "Mustang del Rancho"), Say("Rodeo Mav", "Rodeo Mustang", "Mustang de Rodeo"), Say("Metroplex Mav", "Metroplex Mustang", "Mustang Metroplex")) {
    override val game = Games.RUN
    override val buzz = Buzz.GALLOP
    override val voice = listOf(Note(900, 1300, 120, 0, Wave.SQUARE, .1f), Note(1300, 480, 560, 60, Wave.SQUARE, .16f), Note(400, 300, 110, 40, Wave.NOISE))
    override val egg = 0xE7C48C
    override val mark = 0x4A3328
    override val pattern = 1
    override val roam = 10f
    override val bite = 26 to 26
    override val wheels = floatArrayOf(-9f, 9f)
    override val wheel = 8.5f
    override val leg = 0xD98A2B

    override fun Brush.act(q: Pose) = show(this@Mustang, q, if (sin(q.t * 5f) > -.3f) "act" else "stand", sag = sin(q.t * 10f) > .4f)
    override fun Brush.step(q: Pose) { show(this@Mustang, q, when (beat(q.t)) { 0 -> "walk1"; 2 -> "walk2"; else -> if (q.gallop) "fast" else "stand" }); dust(q, -14f, 0f, rgb(0xD9C49A), 22f, 5) }
    override fun dyeOf(q: Pose) = if (q.path == Path.HYBRID) 1 else 0
    /** Neon: a midnight blue mane and tail. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if ((h < 26f || h > 340f) && s > .3f && v in .17f..<.46f) mix(INK, rgb(0x3E6BC8), (v * 1.9f).coerceAtMost(1f)) else c }
}
