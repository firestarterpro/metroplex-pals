package com.firestarterpro.wildellum

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Sleeps hanging upside down. Loops the loop when tapped, and perks up when the sun goes down. */
object Bat : Animal(Species.BAT, Say("Bridge Bat", "Night Bat", "Murciélago"), Say("Perks up at dusk", "Livelier at dusk", "Se anima al anochecer"),
    Say("Cave Bat", "Cave Bat", "Murciélago de Cueva"), Say("Bridge Bat", "Bridge Bat", "Murciélago del Puente"), Say("Skyline Bat", "Skyline Bat", "Murciélago Skyline")) {
    override val game = Games.ECHO
    override val buzz = Buzz.WING
    override val voice = listOf(Note(3600, 2300, 35, 45), Note(3900, 2400, 35, 45), Note(4200, 2500, 45))
    override val egg = 0x9A7BC4
    override val mark = 0x5B3F8C
    override val bite = 0 to 29
    override val wheels = floatArrayOf()

    private val flap = listOf("walk1", "stand", "walk2", "stand")
    /** The body stays put while the wings beat, so each picture is lifted by how high its eyes are. */
    private fun Brush.fly(q: Pose, name: String, up: Float) {
        val s = Album.of(this@Bat); val drop = ((s.shot(q.stage, "stand").eye?.y ?: 0f) - (s.shot(q.stage, name).eye?.y ?: s.shot(q.stage, "stand").eye?.y ?: 0f)) / when (q.stage) { Stage.BABY -> .62f; Stage.KID -> .76f; Stage.TEEN -> .9f; else -> 1.05f }
        show(this@Bat, q, name, dy = -up + drop)
    }
    /** Hangs by its feet with its wings folded. The scene turns it upside down. */
    override fun Brush.doze(q: Pose) = show(this@Bat, q, "rest", hat = false)
    override fun Brush.idle(q: Pose) {
        if (q.mood == Mood.FOCUS) { show(this@Bat, q, "rest"); return }
        val wing = flap[(q.t * (if (q.mood == Mood.HAPPY) 11f else 6f)).toInt() % 4]; val blink = (q.t % 3.7f) < .3f
        fly(q, if (wing != "stand") wing else if (q.mood == Mood.HAPPY) "glad" else if (q.mood == Mood.SAD) "sad" else if (blink) "blink" else "stand", 9f + sin(q.t * 3f) * 2)
    }
    override fun Brush.step(q: Pose) = if (q.gallop) show(this@Bat, q, "fast", dy = -11f + sin(q.t * 14f) * 2) else fly(q, flap[(q.t * 13).toInt() % 4], 9f + sin(q.t * 3f) * 2)
    override fun Brush.zoom(q: Pose) = if (q.rush > .5f) show(this@Bat, q, "fast", dy = -11f + sin(q.spin) * 2) else fly(q, flap[(q.t * 15).toInt() % 4], 9f)
    override fun Brush.trick(q: Pose) { val k = 1 - q.trick; val up = 9f + sin(k * PI.toFloat()) * 8; if (k in .22f..<.72f) show(this@Bat, q, "trick", dy = -up) else fly(q, flap[(q.t * 15).toInt() % 4], up) }
    override fun Brush.act(q: Pose) {
        val up = 9f + sin(q.act * 3.14f) * 5; show(this@Bat, q, "act", dy = -up)
        air { for (i in 0..2) { val k = (q.act * 5 + i * .33f) % 1f; for (a in -5..5) dot(-4 + sin(a * .16f) * (12 + k * 20), -up - 18 + cos(a * .16f) * (12 + k * 20), rgb(0x9BE8FF)) } }
    }
    override fun dyeOf(q: Pose) = if (q.path == Path.HYBRID) 1 else 0
    /** Neon: the eyes and the insides of the ears glow. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if (h in 10f..50f && s > .5f && v > .45f) mix(INK, rgb(0x9FFFF0), v) else if ((h > 318f) && s > .4f && v > .6f) mix(INK, rgb(0x35E0D0), v) else c }
}
