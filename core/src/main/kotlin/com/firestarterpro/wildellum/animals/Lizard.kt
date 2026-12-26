package com.firestarterpro.wildellum

import kotlin.math.sin

/** The Texas horned lizard, or horny toad. Puffs up and, like the real one, squirts from its eyes when startled. Loves a hot day. */
object Lizard : Animal(Species.LIZARD, Say("Horned Lizard", "Spiky Lizard", "Lagarto Cornudo"), Say("Loves the heat", "Loves the heat", "Ama el calor"),
    Say("Prairie Toad", "Prairie Lizard", "Lagarto de Pradera"), Say("Park Toad", "Park Lizard", "Lagarto de Parque"), Say("Metroplex Toad", "Metroplex Horned Lizard", "Lagarto Metroplex")) {
    override val game = Games.FREEZE
    override val buzz = Buzz.SOFT
    override val voice = listOf(Note(3000, 2200, 260, 50, Wave.NOISE), Note(700, 500, 60))
    override val egg = 0xF3DDB4
    override val mark = 0xA8552F
    override val pattern = 2
    override val roam = 10f
    override val bite = 31 to 15
    override val wheels = floatArrayOf(-14f, 11f)
    override val wheel = 6f
    override val leg = 0xD89A58

    override fun Brush.trick(q: Pose) {
        val k = sin((1 - q.trick) * 3.14f); show(this@Lizard, q, if (k > .25f) "trick" else "stand"); if (k <= .25f) return
        air { for (i in 0..5) { val u = (q.t * 3f + i / 6f) % 1f; e(26 + u * 17, -27 - sin(u * 2.6f) * 8 + i % 2 * 2, 1.4f, 1.2f, rgb(0xD43D3D)) } }
    }
    override fun Brush.act(q: Pose) {
        show(this@Lizard, q, "act")
        air { for (i in 0..2) { val y = -24f - (q.t * 7 + i * 4) % 10; l(-14f + i * 9 + sin(q.t * 5 + i), y, -13f + i * 9 - sin(q.t * 5 + i), y - 3, if (q.metro) rgb(0xFFB52E) else rgb(0xFFE08A), 1f) } }
    }
}
