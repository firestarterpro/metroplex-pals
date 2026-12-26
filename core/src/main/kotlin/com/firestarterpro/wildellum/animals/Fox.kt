package com.firestarterpro.wildellum

import kotlin.math.sin

/** The hero of the website game. Dives nose first when tapped, and digs up a buried snack when it gets hungry. */
object Fox : Animal(Species.FOX, Say("Red Fox", "Red Fox", "Zorro Rojo"), Say("Buries snacks", "Buries snacks", "Guarda comida"),
    Say("Ranch Fox", "Ranch Fox", "Zorro del Rancho"), Say("City Fox", "City Fox", "Zorro de Ciudad"), Say("Neon Fox", "Neon Fox", "Zorro Neón")) {
    override val game = Games.POUNCE
    override val buzz = Buzz.HEART
    override val voice = listOf(Note(700, 1150, 60, 50), Note(740, 1200, 60, 60), Note(1250, 620, 260, 30, Wave.SOFT, .05f))
    override val egg = 0xE0633A
    override val mark = 0xF6EDE6
    override val pattern = 2
    override val roam = 13f
    override val bite = 29 to 26
    override val wheels = floatArrayOf(-11f, 12f)
    override val wheel = 8f
    override val leg = 0x33304A

    /** Crouch, then up and over, nose first. */
    override fun Brush.trick(q: Pose) { val k = 1 - q.trick; if (k < .25f) show(this@Fox, q, "act") else show(this@Fox, q, "trick", dx = (k - .5f) * 8, dy = -sin(((k - .25f) / .75f) * 3.14f) * 13) }
    /** Low, tail up, with a wiggle before the jump. */
    override fun Brush.act(q: Pose) = show(this@Fox, q, "act", dx = if (sin(q.t * 11f) > 0 && sin(q.t * 2f) > 0) 1f else 0f, sag = sin(q.t * 3f) > .3f)
    override fun dyeOf(q: Pose) = if (q.path == Path.HYBRID) 1 else 0
    /** Neon: the dark socks and ears glow. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if (h in 215f..285f && s > .2f && v in .14f..<.5f) mix(INK, rgb(0x35E0D0), (v * 2.8f).coerceAtMost(1f)) else c }
}
