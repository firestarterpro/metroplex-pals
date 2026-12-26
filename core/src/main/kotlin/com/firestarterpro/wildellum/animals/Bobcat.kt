package com.firestarterpro.wildellum

import kotlin.math.sin

/** Pounces when tapped. Finds its own supper at night, when its eyes light up in the city. */
object Bobcat : Animal(Species.BOBCAT, Say("Bobcat", "Bobcat", "Gato Montés"), Say("Hunts at night", "Hunts at night", "Caza de noche"),
    Say("Ranch Bob", "Ranch Bobcat", "Montés del Rancho"), Say("Alley Bob", "Alley Bobcat", "Montés Callejero"), Say("Neon Bobcat", "Neon Bobcat", "Montés Neón")) {
    override val game = Games.POUNCE
    override val buzz = Buzz.PURR
    override val voice = listOf(Note(520, 860, 140, 0, Wave.SQUARE, .02f), Note(860, 420, 330, 70, Wave.SQUARE, .04f), Note(200, 160, 220, 40, Wave.NOISE))
    override val egg = 0xE6BE8A
    override val mark = 0x5C3A26
    override val roam = 13f
    override val bite = 26 to 25
    override val wheels = floatArrayOf(-9f, 10f)
    override val wheel = 8f
    override val leg = 0x7A5038

    override fun Brush.trick(q: Pose) { val k = 1 - q.trick; if (k < .2f) show(this@Bobcat, q, "act") else show(this@Bobcat, q, "trick", dx = (k - .5f) * 8, dy = -sin(((k - .2f) / .8f) * 3.14f) * 12) }
    /** Low to the ground, with a wiggle before the jump. */
    override fun Brush.act(q: Pose) = show(this@Bobcat, q, "act", dx = if (sin(q.t * 11f) > 0 && sin(q.t * 2f) > 0) 1f else 0f, sag = sin(q.t * 3f) > .3f)
    private fun glow(q: Pose) = q.dark > .5f && (q.metro || q.path == Path.HYBRID)
    override fun dyeOf(q: Pose) = (if (q.path == Path.HYBRID) 1 else 0) + if (glow(q)) 2 else 0
    /** Neon: spots and socks glow. In the city at night the eyes do too. */
    override fun dye(c: Int, kind: Int): Int { val (h, s, v) = tone(c); return if (kind and 1 != 0 && (h < 30f || h > 330f) && s in .2f..<.6f && v in .28f..<.5f) mix(INK, rgb(0x35E0D0), (v * 2.1f).coerceAtMost(1f)) else if (kind and 2 != 0 && h in 28f..40f && s > .78f && v > .75f) rgb(0xB8FF5C) else c }
}
