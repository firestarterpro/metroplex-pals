package com.firestarterpro.wildellum

import kotlin.math.PI
import kotlin.math.sin

/** The Texas tall tale: a jackrabbit with antlers, which grow as it does. Leaps over the moon when tapped, and trouble always just misses it. */
object Jackalope : Animal(Species.JACKALOPE, Say("Jackalope", "Jackalope", "Jackalope"), Say("Trouble misses it", "Avoids bad luck", "Evita la mala suerte"),
    Say("Ranch Jack", "Ranch Jackalope", "Jackalope del Rancho"), Say("City Jack", "City Jackalope", "Jackalope de Ciudad"), Say("Neon Jack", "Neon Jackalope", "Jackalope Neón")) {
    override val game = Games.RUN
    override val buzz = Buzz.THUD
    override val voice = listOf(Note(420, 760, 55, 40), Note(560, 1020, 55, 40), Note(760, 1500, 130, 30, Wave.SOFT, .04f))
    override val egg = 0xB4B6C0
    override val mark = 0xC48A2C
    override val pattern = 1
    override val sideways = true
    override val roam = 13f
    override val bite = 23 to 28
    override val wheels = floatArrayOf(-8f, 12f)
    override val wheel = 7.5f
    override val leg = 0x6A6878

    /** A crouch, one huge leap that tips over at the top, and a landing. */
    override fun Brush.trick(q: Pose) {
        val k = 1 - q.trick; if (k < .18f || k > .86f) { show(this@Jackalope, q, "walk2"); return }
        val u = (k - .18f) / .68f; turn(u * .95f, 0f, -30f); show(this@Jackalope, q, "trick", dx = (u - .5f) * 10, dy = -sin(u * PI.toFloat()) * 10); turn(0f, 0f, 0f)
    }
    /** Up on its back legs, boxing the air the way hares do. */
    override fun Brush.act(q: Pose) {
        val jab = sin(q.t * 13f) > .1f; show(this@Jackalope, q, "act", dx = if (jab) 1.5f else 0f, sag = !jab)
        if (jab) air { val c = if (q.metro) rgb(0x35E0D0) else rgb(0xFFF3D0); l(24f, -34f, 28f, -36f, c, 1.2f); l(25f, -29f, 30f, -29f, c, 1.2f); l(24f, -24f, 28f, -22f, c, 1.2f) }
    }
    /** It hops: off with the back feet, a moment in the air, down on the front ones. */
    override fun Brush.step(q: Pose) = when (beat(q.t)) { 0 -> show(this@Jackalope, q, "walk1"); 1 -> show(this@Jackalope, q, if (q.gallop) "fast" else "walk1", dy = -3f); 2 -> show(this@Jackalope, q, "walk2"); else -> show(this@Jackalope, q, if (q.gallop) "fast" else "stand") }
    override fun dyeOf(q: Pose) = if (q.path == Path.HYBRID) 1 else 0
    /** Neon: the antlers and eyes glow. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if (h in 22f..46f && s > .5f && v > .3f) mix(INK, rgb(0x35E0D0), (v * 1.3f).coerceAtMost(1f)) else c }
}
