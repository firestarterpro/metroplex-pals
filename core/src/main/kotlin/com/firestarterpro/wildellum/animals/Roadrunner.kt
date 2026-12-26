package com.firestarterpro.wildellum

import kotlin.math.sin

/** Its legs blur into a wheel when it runs. Gets through the commute faster than anyone. */
object Roadrunner : Animal(Species.ROADRUNNER, Say("Roadrunner", "Roadrunner", "Correcaminos"), Say("Quick commuter", "Quick commuter", "Viaja rápido"),
    Say("Prairie Runner", "Prairie Runner", "Corredor de Pradera"), Say("Street Runner", "Street Runner", "Corredor Urbano"), Say("Commuter Roadrunner", "Commuter Roadrunner", "Correcaminos Viajero")) {
    override val game = Games.RUN
    override val buzz = Buzz.GALLOP
    override val voice = listOf(Note(1250, 950, 110, 50, Wave.SOFT), Note(1120, 860, 110, 50, Wave.SOFT), Note(1000, 760, 120, 50, Wave.SOFT), Note(880, 640, 170, 40, Wave.SOFT))
    override val egg = 0xF1ECD9
    override val mark = 0x7F6A50
    override val pattern = 2
    override val roam = 16f
    override val bite = 30 to 28
    override val wheels = floatArrayOf(0f)
    override val wheel = 9.5f
    override val leg = 0x5C6E8C

    /** Naps sitting up. Curled in its tail it looked like a fox. */
    override fun Brush.doze(q: Pose) = show(this@Roadrunner, q, "rest", sag = sin(q.t * 1.3f) > .2f)
    /** Runs on the spot, then skids. */
    override fun Brush.trick(q: Pose) { val skid = q.trick < .45f; show(this@Roadrunner, q, if (skid) "trick" else if (beat(q.t) % 2 == 0) "fast" else "walk1"); dust(q, if (skid) 14f else -8f, 0f, rgb(0xD9C49A), 26f, 6) }
    override fun Brush.act(q: Pose) = show(this@Roadrunner, q, if (sin(q.t * 7f) > -.2f) "act" else "stand", sag = sin(q.t * 14f) > 0)
    override fun Brush.zoom(q: Pose) { show(this@Roadrunner, q, if (q.boost) "fast" else "stand"); dust(q, -8f, 0f, rgb(0xD9C49A), 26f, 6) }
}
