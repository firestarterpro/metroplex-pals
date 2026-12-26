package com.firestarterpro.wildellum

import kotlin.math.sin

/** Blue Lacy, the state dog of Texas. Howls when tapped, points when it spots something, and minds its manners. */
object Lacy : Animal(Species.LACY, Say("Blue Lacy", "Ranch Hound", "Blue Lacy"), Say("Raised with manners", "Good manners", "Bien portado"),
    Say("Ranch Lacy", "Ranch Lacy", "Lacy del Rancho"), Say("City Lacy", "City Lacy", "Lacy de Ciudad"), Say("Metroplex Lacy", "Metroplex Lacy", "Lacy Metroplex")) {
    override val game = Games.POUNCE
    override val buzz = Buzz.THUD
    override val voice = listOf(Note(620, 330, 80, 70), Note(660, 330, 90, 110), Note(480, 760, 160, 0, Wave.SOFT), Note(760, 700, 420, 40, Wave.SOFT, .02f))
    override val egg = 0xC9D3E0
    override val mark = 0x5A6880
    override val roam = 13f
    override val bite = 29 to 28
    override val wheels = floatArrayOf(-10f, 11f)
    override val wheel = 8.5f
    override val leg = 0x4F6480

    override fun Brush.trick(q: Pose) { show(this@Lacy, q, "trick"); tune(q, 26f, -48f) }
    override fun Brush.act(q: Pose) {
        show(this@Lacy, q, "act", sag = sin(q.t * 3f) > .5f)
        val c = if (q.metro) rgb(0x35E0D0) else rgb(0xFFD54A); val b = if ((q.t * 5).toInt() % 2 == 0) 1f else 0f; l(35f, -46f - b, 35f, -39f - b, c, 2.6f); e(35f, -35f - b, 1.6f, 1.6f, c)
    }
}
