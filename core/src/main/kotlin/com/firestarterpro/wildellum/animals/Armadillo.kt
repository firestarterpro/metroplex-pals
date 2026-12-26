package com.firestarterpro.wildellum

import kotlin.math.sin

/** Rolls into a ball when tapped. Digs at the ranch, noses through takeout in town. */
object Armadillo : Animal(Species.ARMADILLO, Say("Armadillo", "Armadillo", "Armadillo"), Say("Digs up snacks", "Finds snacks", "Encuentra botanas"),
    Say("Ranch Digger", "Ranch Digger", "Excavador del Rancho"), Say("Street Scavenger", "Street Scavenger", "Buscador Urbano"), Say("Metroplex Armadillo", "Metroplex Armadillo", "Armadillo Metroplex")) {
    override val game = Games.CATCH
    override val buzz = Buzz.ROLL
    override val voice = listOf(Note(900, 500, 50, 40, Wave.NOISE), Note(900, 500, 50, 60, Wave.NOISE), Note(1100, 1700, 90))
    override val egg = 0xE8C9A0
    override val mark = 0xB4805A
    override val wheels = floatArrayOf(-8f, 10f)
    override val wheel = 6.5f
    override val leg = 0xF48CA0
    override val bite = 33 to 12

    /** It curls up for a trick and for a boost. */
    private fun Brush.ball(q: Pose, r: Float) { turn(r, 0f, -17.6f); show(this@Armadillo, q, "trick"); turn(0f, 0f, 0f); dust(q, -12f, 0f, rgb(0xCDB48A), 16f, 4) }
    override fun Brush.trick(q: Pose) = ball(q, q.t * 9f)
    override fun Brush.zoom(q: Pose) = if (q.boost || q.rush < -.5f) ball(q, q.spin) else show(this@Armadillo, q, "stand")
    override fun Brush.act(q: Pose) {
        show(this@Armadillo, q, "act", sag = sin(q.t * 20f) > 0)
        if (q.metro) { poly(rgb(0xF6EAD7), 30f, -8f, 41f, -8f, 39f, 0f, 32f, 0f); l(32f, -5f, 39f, -5f, rgb(0xE0483E), 1.6f) } else dust(q, 18f, 0f, rgb(0x7B5433), 30f, 7)
    }
}
