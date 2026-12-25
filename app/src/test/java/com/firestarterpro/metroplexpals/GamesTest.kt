package com.firestarterpro.metroplexpals

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** The PC plays every animal's mini-game in both homes: well, badly and not at all. */
class GamesTest {
    private fun play(k: Species, z: Zone, seed: Int, input: (MiniGame, Moves, Int) -> Unit): MiniGame {
        val g = MiniGame.of(Pet(k, Stage.TEEN, zone = z), Random(seed)); val m = Moves(); val o = Px(Scenes.N, Scenes.N); val c = Critters(); var i = 0
        while (!g.over) { input(g, m, i); g.frame(.033f, m); if (i++ % 60 == 0) g.draw(o, c, i * .033f); assertTrue("$k never ends", i < 3000); assertTrue(g.score >= 0) }
        return g
    }
    @Test fun `playing well beats doing nothing in every game`() {
        for (k in Species.entries) for (z in Zone.entries) {
            val good = (1..4).map { play(k, z, it) { g, m, _ -> g.bot(m) }.score }.average(); val idle = (1..4).map { play(k, z, it) { _, _, _ -> }.score }.average()
            println("SCORE $k $z good=$good idle=$idle"); assertTrue("$k $z good $good", good >= 7); assertTrue("$k $z good $good idle $idle", good > idle + 4)
        }
    }
    @Test fun `mashing the screen is never the best plan`() {
        for (k in listOf(Species.LACY, Species.BUNTING, Species.LIZARD)) { val good = (1..4).map { play(k, Zone.RANCH, it) { g, m, _ -> g.bot(m) }.score }.average(); val mash = (1..4).map { s -> val r = Random(s); play(k, Zone.RANCH, s) { _, m, i -> if (i % 4 == 0) m.taps += r.nextInt(114).toFloat() to 50f }.score }.average(); println("MASH $k good=$good mash=$mash"); assertTrue("$k good $good mash $mash", good > mash) }
    }
}
