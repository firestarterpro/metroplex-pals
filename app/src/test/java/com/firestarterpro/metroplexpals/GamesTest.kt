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
    /** Plays the lizard's game by touch alone. `rest` says when to lift the finger. */
    private fun creep(seed: Int, dt: Float = .033f, rest: (Freeze) -> Boolean): Int {
        val g = Freeze(Pet(Species.LIZARD, Stage.TEEN), Random(seed)); val m = Moves(); while (!g.over) { m.held = !rest(g); g.frame(dt, m) }; return g.score
    }
    @Test fun `letting go when the shadow comes beats never letting go`() {
        val wise = (1..20).map { s -> creep(s) { it.danger > 0 } }.average(); val stubborn = (1..20).map { s -> creep(s) { false } }.average()
        println("CREEP wise=$wise stubborn=$stubborn"); assertTrue("wise $wise stubborn $stubborn", wise > stubborn * 1.5)
    }
    @Test fun `holding to creep is as fast on a slow watch as on a quick one`() {
        val quick = (1..20).map { s -> creep(s, 1 / 60f) { it.danger > 0 } }.average(); val slow = (1..20).map { s -> creep(s, 1 / 15f) { it.danger > 0 } }.average()
        println("CREEP quick=$quick slow=$slow"); assertTrue("quick $quick slow $slow", kotlin.math.abs(quick - slow) < quick * .15)
    }
    @Test fun `a bell tapped in the tune rings with its own note`() {
        val g = Song(Pet(Species.BUNTING, Stage.TEEN), Random(3)); val m = Moves(); var right = 0
        while (!g.over) { val was = g.score; g.bot(m); g.frame(.033f, m); if (g.score > was) { right++; assertTrue("right tap $right played ${g.sounds.last().first().from} Hz", g.sounds.last().first().from in listOf(1320, 1760, 2350)) }; g.sounds.clear() }
        assertTrue(right > 5)
    }
    @Test fun `a popup never shows more points lost than there were`() {
        val g = Freeze(Pet(Species.LIZARD, Stage.TEEN), Random(1)); val m = Moves()
        while (!g.over) { val was = g.score; val n = g.pops.size; m.held = g.danger == 2; g.frame(.033f, m); g.pops.drop(minOf(n, g.pops.size)).filter { !it.good }.forEach { assertEquals("-${was - g.score}", it.text) } }
    }
    @Test fun `popups appear where it happened`() {
        val at = HashSet<Float>(); val g = Song(Pet(Species.BUNTING, Stage.TEEN), Random(3)); val m = Moves(); while (!g.over) { g.bot(m); g.frame(.033f, m); g.pops.forEach { at += it.x } }
        assertTrue("$at", at.size > 1)
    }
}
