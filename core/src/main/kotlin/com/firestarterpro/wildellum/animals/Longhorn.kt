package com.firestarterpro.wildellum

import kotlin.math.sin

/** Its horns grow until they touch both sides of the watch. Swings them when tapped. Turns brisket down: that's kinfolk. */
object Longhorn : Animal(Species.LONGHORN, Say("Longhorn", "Longhorn", "Longhorn"), Say("Storm? What storm?", "Weatherproof", "Aguanta el clima"),
    Say("Ranch Longboi", "Ranch Longboi", "Longhorn del Rancho"), Say("Parade Longhorn", "Parade Longhorn", "Longhorn de Desfile"), Say("Metroplex Longhorn", "Metroplex Longhorn", "Longhorn Metroplex")) {
    override val game = Games.CATCH
    override val buzz = Buzz.THUD
    override val voice = listOf(Note(210, 330, 160, 0, Wave.SQUARE, .02f), Note(330, 190, 620, 40, Wave.SQUARE, .03f))
    override val egg = 0xF4EBDD
    override val mark = 0xB5522B
    override val roam = 7f
    override val bite = 24 to 25
    override val wheels = floatArrayOf(-15f, 7f)
    override val wheel = 7.5f
    override val leg = 0xCC3A32

    // Only a grown one has the horns for the big swings, so the young ones have quieter pictures.
    override fun Brush.doze(q: Pose) = show(this@Longhorn, q, if (q.stage == Stage.ADULT) "asleep" else "rest", sag = sin(q.t * 1.3f) > .2f)
    override fun Brush.trick(q: Pose) { val up = sin(q.t * 14f) > 0; show(this@Longhorn, q, if (!up) "glad" else if (q.stage == Stage.ADULT) "trick" else "walk2") }
    override fun Brush.act(q: Pose) {
        if (q.metro) { show(this@Longhorn, q, when ((q.t * 6).toInt() % 4) { 0 -> "walk1"; 2 -> "walk2"; else -> "stand" }); for (i in 0..2) { val x = -20f + i * 9; e(x, -30.5f, 2f, 2f, rgb(intArrayOf(0xFF4F8B, 0xFFD54A, 0x35E0D0)[i])) } }
        else if (q.stage == Stage.ADULT) { show(this@Longhorn, q, "act", sag = sin(q.t * 9f) > 0); for (i in 0..2) l(20f + i * 4, 0f, 19f + i * 5, -5f, rgb(0x7FB03E), 1.2f) }
        else show(this@Longhorn, q, "stand", sag = sin(q.t * 9f) > 0)
    }
}
