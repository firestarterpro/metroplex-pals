package com.firestarterpro.wildellum

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** One per kind of animal: see `game` in each file in animals/. */
enum class Games { CATCH, ECHO, RUN, SONG, POUNCE, BALANCE, FREEZE;
    /** True when it matters where you tap. A tap on the wrist has no place on the phone's picture, so it cannot play these. */
    val aimed get() = this == SONG || this == POUNCE
}

/** What the player did since the last frame. Tilt and crown are positive to the right; drag and taps are in screen pixels. */
class Moves { var tilt = 0f; var crown = 0f; var drag: Float? = null; var held = false; val taps = ArrayList<Pair<Float, Float>>(); fun clear() { crown = 0f; drag = null; taps.clear() } }

/** Floating score feedback drawn over mini-games. */
class Pop(val text: String, val x: Float, var y: Float, var life: Float, val good: Boolean)

/** A short game on the 114 x 114 grid, drawn over the pet's current home. No Android here, so the PC can play it in tests. */
abstract class MiniGame(val p: Pet, val rnd: Random, val length: Float, ready: Float = .65f) {
    var score = 0; private set
    var time = 0f; private set
    var warmup = ready; private set
    protected var hurt = 0f
    val over get() = time >= length
    /** Ends it before its time is up. */
    protected fun end() { time = length }
    /** Touch, sound and floating popups to play now. The screen empties buzzes/sounds every frame. */
    val buzzes = ArrayList<Buzz>(); val sounds = ArrayList<List<Note>>(); val pops = ArrayList<Pop>()
    protected val metro = p.zone == Zone.METRO
    protected val stage = Stage.KID
    /** The picture of the hat it is wearing, if any. */
    var hat: Px? = null; var fit = Hat.OWN

    fun frame(dt: Float, m: Moves) {
        val it = pops.iterator(); while (it.hasNext()) { val pop = it.next(); pop.y -= dt * 24f; pop.life -= dt; if (pop.life <= 0f) it.remove() }
        if (warmup > 0f) { warmup = max(0f, warmup - dt); m.clear(); return }
        time += dt; hurt = max(0f, hurt - dt); step(dt, m); m.clear()
    }
    /** `x` and `y` are where it happened. `chime` is off when the game plays its own sound for it. */
    protected fun win(x: Float, y: Float, n: Int = 1, chime: Boolean = true) { score += n; buzzes += Buzz.TICK; if (chime) sounds += Sfx.win; pops += Pop("+$n", x, y, .65f, true) }
    protected fun lose(x: Float, y: Float, n: Int = 2) { val lost = minOf(n, score); score -= lost; hurt = .6f; buzzes += Buzz.THUD; sounds += Sfx.lose; if (lost > 0) pops += Pop("-$lost", x, y, .7f, false) }
    protected fun pose(t: Float, run: Boolean = false, look: Int = 0, mood: Mood = Mood.OK, trick: Float = 0f, gallop: Boolean = false) = Pose(t, if (hurt > 0) Mood.SAD else mood, stage, p.seenPath, run = run, lookY = look, zone = p.zone, trick = trick, hat = hat, fit = fit, gallop = gallop)
    protected fun flash(o: Px) { if (hurt > 0 && (hurt * 12).toInt() % 2 == 0) o.shade(rgb(0xE0483E), .22f) }

    protected abstract fun step(dt: Float, m: Moves)
    abstract fun draw(o: Px, c: Critters, t: Float)
    /** Plays the game well. Used by the tests and by demo mode for videos. */
    abstract fun bot(m: Moves)

    companion object {
        /** Any pal can play any game. Without a pick it plays its own. */
        fun of(p: Pet, rnd: Random = Random.Default, pick: Games = Animals.of(p.species).game): MiniGame = when (pick) {
            Games.CATCH -> Catch(p, rnd, false); Games.ECHO -> Catch(p, rnd, true); Games.RUN -> Run(p, rnd); Games.SONG -> Song(p, rnd)
            Games.POUNCE -> Pounce(p, rnd); Games.BALANCE -> Balance(p, rnd); Games.FREEZE -> Freeze(p, rnd)
        }
    }
}

object Props {
    val weed = Px(12, 12).apply { ell(5.5f, 5.5f, 5.5f, 5.5f, rgb(0xA9803F)); for (i in 0..11) { shadeAt(i, (i * 5 + 2) % 12, rgb(0x6E4F22), 1f); shadeAt((i * 7 + 3) % 12, i, rgb(0x6E4F22), 1f) } }
    val scooter = Px(12, 12).apply { val g = rgb(0x2EC4B6); line(9f, 1f, 9f, 9f, g, 1f); line(7f, 1f, 11f, 1f, INK, 1f); line(2f, 9f, 9f, 9f, g, 1f); rect(2, 8, 7, 2, g); ell(2f, 10f, 1.6f, 1.6f, INK); ell(9.6f, 10f, 1.6f, 1.6f, INK) }
    val moth = Px(12, 12).apply { ell(3.4f, 5f, 3.2f, 3.6f, rgb(0xF6EAD7)); ell(8.6f, 5f, 3.2f, 3.6f, rgb(0xF6EAD7)); ell(3f, 5f, 1f, 1f, rgb(0xC98F3C)); ell(9f, 5f, 1f, 1f, rgb(0xC98F3C)); rect(5, 2, 2, 8, rgb(0x8E6245)); p(4, 0, rgb(0x8E6245)); p(7, 0, rgb(0x8E6245)) }
    val branch = Px(12, 12).apply { line(0f, 9f, 11f, 3f, rgb(0x8E6245), 2f); line(5f, 6f, 4f, 1f, rgb(0x8E6245), 1f); line(8f, 5f, 10f, 9f, rgb(0x8E6245), 1f) }
    val cactus = Px(12, 16).apply { val g = rgb(0x4E9A57); rect(4, 1, 4, 15, g); rect(0, 5, 2, 5, g); rect(0, 9, 5, 2, g); rect(10, 3, 2, 6, g); rect(7, 7, 5, 2, g); rect(5, 1, 1, 15, rgb(0x7CC77F)); p(5, 0, rgb(0xFF4F8B)); p(6, 0, rgb(0xFF4F8B)) }
    val cone = Px(12, 13).apply { poly(rgb(0xFF7A2E), 5.5f, 0f, 9f, 11f, 2f, 11f); rect(4, 4, 4, 2, WHITE); rect(3, 8, 6, 1, WHITE); rect(0, 11, 12, 2, rgb(0xD9581A)) }
    private fun face(f: Px.() -> Unit) = Px(18, 16).apply(f)
    val hog = face { ell(8.5f, 9f, 8f, 7f, rgb(0x7A5548)); poly(rgb(0x5C3D34), 1f, 5f, 3f, 0f, 7f, 4f); poly(rgb(0x5C3D34), 16f, 5f, 14f, 0f, 10f, 4f); ell(8.5f, 11f, 4f, 3f, rgb(0xE9A9A0)); rect(6, 10, 2, 2, INK); rect(10, 10, 2, 2, INK); rect(4, 6, 2, 2, WHITE); rect(12, 6, 2, 2, WHITE); p(5, 7, INK); p(12, 7, INK); rect(3, 12, 1, 3, WHITE); rect(14, 12, 1, 3, WHITE) }
    val mouse = face { ell(3.5f, 4f, 3.6f, 3.6f, rgb(0xA8A2B4)); ell(13.5f, 4f, 3.6f, 3.6f, rgb(0xA8A2B4)); ell(3.5f, 4f, 1.8f, 1.8f, rgb(0xF2A9B8)); ell(13.5f, 4f, 1.8f, 1.8f, rgb(0xF2A9B8)); ell(8.5f, 9.5f, 6.4f, 6f, rgb(0xB9B3C4)); rect(5, 7, 2, 3, INK); rect(11, 7, 2, 3, INK); ell(8.5f, 12f, 1.2f, 1f, rgb(0xFF6F91)) }
    val ping = face { ell(8.5f, 7f, 8f, 6.4f, rgb(0x3E8BE0)); poly(rgb(0x3E8BE0), 4f, 11f, 9f, 12f, 3f, 15f); rect(8, 3, 2, 5, WHITE); rect(8, 9, 2, 2, WHITE); ell(15f, 2.5f, 2.6f, 2.6f, rgb(0xE0483E)) }
    val skunk = face { ell(8.5f, 9f, 7.4f, 7f, rgb(0x22202B)); rect(7, 1, 4, 8, WHITE); ell(3.4f, 4f, 2f, 2f, rgb(0x22202B)); ell(13.6f, 4f, 2f, 2f, rgb(0x22202B)); rect(4, 8, 2, 2, WHITE); rect(12, 8, 2, 2, WHITE); ell(8.5f, 13f, 1.4f, 1.1f, rgb(0xFF8FA3)) }
    val ant = Px(9, 6).apply { val r = rgb(0xB3261E); ell(1.6f, 3f, 1.6f, 1.6f, r); ell(4.4f, 3f, 1.3f, 1.2f, r); ell(7f, 2.6f, 1.6f, 1.6f, r); for (x in listOf(3, 4, 5)) p(x, 5, r); p(8, 0, r) }
    init { for (s in listOf(hog, mouse, ping, skunk, moth, branch)) { s.outline(INK) } }
}

/** Slide along the ground: catch supper, dodge trouble. In the dark version only the bat's echo shows what is coming. */
class Catch(p: Pet, rnd: Random, private val dark: Boolean) : MiniGame(p, rnd, 22f) {
    private class Drop(var x: Float, var y: Float, val v: Float, val good: Boolean, var seen: Float)
    private var x = 57f; private var left = false; private var moved = false; private var wait = .7f; private var ring = 0f
    private val drops = ArrayList<Drop>()
    private val feet = if (dark) 96f else 98f
    override fun step(dt: Float, m: Moves) {
        val x0 = x; x = ((m.drag ?: x) + m.tilt * dt * 17 + m.crown * .14f).coerceIn(20f, 94f); moved = abs(x - x0) > .15f; if (moved) left = x < x0
        val fast = time / length; wait -= dt
        if (wait <= 0 && time < length - 1.4f) { wait = .62f - fast * .26f; drops += Drop(24f + rnd.nextFloat() * 66, 8f, (34 + fast * 26 + rnd.nextFloat() * 10) * if (dark) .8f else 1f, rnd.nextInt(100) < 62, if (dark) 0f else 99f) }
        if (dark) { val r0 = ring; ring += dt * 85; for (d in drops) { val r = sqrt((d.x - x) * (d.x - x) + (d.y - 70) * (d.y - 70)); if (r in r0..ring) d.seen = .75f else d.seen -= dt }; if (ring > 105) { ring = 0f; sounds += Animals.of(p.species).voice.take(1) } }
        val it = drops.iterator()
        while (it.hasNext()) { val d = it.next(); d.y += d.v * dt; if (!d.good && !dark) d.x += sin(time * 5 + d.v) * dt * 14
            if (d.y in 70f..96f && abs(d.x - x) < 14) { it.remove(); if (d.good) win(d.x, 66f) else lose(d.x, 66f) } else if (d.y > 104) it.remove() }
    }
    override fun draw(o: Px, c: Critters, t: Float) {
        if (dark) { o.shade(rgb(0x05060F), .74f); for (a in 0 until 220) { val k = a / 220f * 2 * PI.toFloat(); o.p((x + cos(k) * ring).toInt(), (70 + sin(k) * ring).toInt(), mix(rgb(0x9BE8FF), rgb(0x05060F), ring / 120)) } }
        val food = if (metro) Icons.food[Food.TRUCK_TACO]!! else Icons.food[Food.BREAKFAST_TACO]!!
        for (d in drops) if (d.seen > 0) o.blit(if (dark) (if (d.good) Props.moth else Props.branch) else if (d.good) food else if (metro) Props.scooter else Props.weed, d.x.toInt() - 6, d.y.toInt() - 6)
        c.put(o, p.species, pose(t, moved, -1, Mood.HAPPY), x, feet.toInt(), left && Animals.of(p.species).sideways, shadow = 98); flash(o)
    }
    override fun bot(m: Moves) {
        val bad = drops.filter { !it.good && it.y in 40f..98f }; val good = drops.filter { d -> d.good && d.y < 92 && bad.none { abs(it.x - d.x) < 16 && abs(it.y - d.y) < 26 } }.maxByOrNull { it.y }
        val near = bad.firstOrNull { abs(it.x - x) < 17 && it.y > 52 }; val to = if (near != null) x + (if (near.x > x) -20 else 20) else good?.x ?: 57f; m.tilt = ((to - x) * .8f).coerceIn(-7f, 7f)
    }
}

/** Runs by itself. Tap or flick the crown to jump. */
class Run(p: Pet, rnd: Random) : MiniGame(p, rnd, 24f) {
    private class Thing(var x: Float, val kind: Int, val h: Float, var done: Boolean = false)
    private val things = ArrayList<Thing>(); private var y = 0f; private var vy = 0f; private var gap = 40f; private var flick = 0f; private var ground = 0f; private var jumpBuf = 0f
    private val at = 38f; private val feet = 94
    private val speed get() = (46 + time / length * 26) * if (hurt > 0) .55f else 1f
    override fun step(dt: Float, m: Moves) {
        flick = flick * .8f + abs(m.crown); val go = m.taps.isNotEmpty() || flick > 40
        if (go) { jumpBuf = .14f; flick = 0f } else jumpBuf = max(0f, jumpBuf - dt)
        if (jumpBuf > 0f && y <= 0f) { vy = 112f; jumpBuf = 0f; buzzes += Buzz.SOFT; sounds += Sfx.jump }
        vy -= 262 * dt; y = max(0f, y + vy * dt); if (y == 0f) vy = max(0f, vy)
        val dx = speed * dt; ground += dx; gap -= dx
        if (gap <= 0 && time < length - 2.2f) { gap = 62f + rnd.nextFloat() * 40; things += Thing(120f, rnd.nextInt(2), 0f); if (rnd.nextInt(3) > 0) things += Thing(120f + 6, 2, 27f) }
        val it = things.iterator()
        while (it.hasNext()) { val o = it.next(); o.x -= dx * if (o.kind == 1) 1.15f else 1f
            if (!o.done && o.kind == 2) { if (abs(o.x - at) < 12 && abs(y + 14 - o.h) < 17 && y > 6) { o.done = true; win(at + 14, feet - o.h - 22) } }
            else if (!o.done && abs(o.x - at) < 8 && y < 9) { o.done = true; lose(at, feet - 36f, 1) } else if (!o.done && o.x < at - 11) { o.done = true; win(at - 10, feet - 36f) }
            if (o.x < -14 || o.kind == 2 && o.done) it.remove() }
    }
    override fun draw(o: Px, c: Critters, t: Float) {
        val d = if (metro) rgb(0x8C929E) else rgb(0x7E9446); for (i in 0..7) o.rect((((i * 19 - ground) % 133 + 133) % 133 - 12).toInt(), feet + 5 + i % 2 * 5, 8, 1, d)
        for (i in 0..3) { val x = (((i * 41 - ground * 1.4f) % 150 + 150) % 150 - 18).toInt(); o.rect(x, 50 + i * 9, 10, 1, mix(o.g(x.coerceIn(0, 113), 50 + i * 9), WHITE, .4f)) }
        for (s in things) { val b = sin(t * 5 + s.x * .02f) * 2
            when (s.kind) { 0 -> { val q = if (metro) Props.cone else Props.cactus; o.blit(q, s.x.toInt() - 6, feet + 2 - q.h) }; 1 -> { val q = if (metro) Props.scooter else Props.weed; o.blit(q, s.x.toInt() - 6, feet - 10 - if (metro) 0 else abs(b * 2).toInt()) }
                else -> o.blit(if (metro) Icons.food[Food.TRUCK_TACO]!! else Icons.food[Food.BREAKFAST_TACO]!!, s.x.toInt() - 6, (feet - s.h - 12 + b).toInt()) } }
        c.put(o, p.species, pose(t, y <= 0f, gallop = true), at, (feet - y).toInt(), shadow = feet); flash(o)
    }
    override fun bot(m: Moves) { if (y <= 0f && things.any { !it.done && it.kind != 2 && it.x - at in 10f..(speed * .34f + 4) }) m.taps += 57f to 57f }
}

/** Listen, then tap the bells in the same order. The tune grows by one each time. */
class Song(p: Pet, rnd: Random) : MiniGame(p, rnd, 28f) {
    private val tune = ArrayList<Int>(); private var at = 0; private var listen = true; private var wait = 1f; private var lit = -1; private var glow = 0f; private var clean = true
    private val xs = floatArrayOf(27f, 57f, 87f); private val ys = floatArrayOf(52f, 38f, 52f); private val cs = intArrayOf(0x35E0D0, 0xFFD54A, 0xFF4F8B); private val hz = intArrayOf(1320, 1760, 2350)
    init { repeat(2) { tune += rnd.nextInt(3) } }
    private fun ring(i: Int) { lit = i; glow = .34f; sounds += listOf(Note(hz[i], hz[i] + 60, 170, 20, Wave.SOFT)); buzzes += Buzz.TICK }
    override fun step(dt: Float, m: Moves) {
        glow -= dt; wait -= dt; if (glow <= 0) lit = -1
        if (listen) { if (wait <= 0) { if (at < tune.size) { ring(tune[at++]); wait = max(.36f, .56f - tune.size * .03f) } else { listen = false; at = 0 } }; return }
        for ((x, _) in m.taps) { if (listen || wait > 0) continue
            val i = if (x < 42) 0 else if (x < 72) 1 else 2; ring(i)
            if (i == tune[at]) { if (clean) win(xs[i], ys[i] + 22, chime = false); if (++at == tune.size) { tune += rnd.nextInt(3); clean = true; again(.9f) } } else { lose(xs[i], ys[i] + 22, 1); clean = false; again(1.1f) } }
    }
    private fun again(s: Float) { listen = true; at = 0; wait = s }
    override fun draw(o: Px, c: Critters, t: Float) {
        for (i in 0..2) { val on = lit == i; val k = rgb(cs[i]); val x = xs[i]; val y = ys[i] + if (on) -2 else 0; o.line(x, 0f, x, y - 8, mix(rgb(0x3B4050), WHITE, .2f), 1f); o.ell(x, y, 11f, 10f, INK); o.ell(x, y, 9.6f, 8.6f, if (on) k else mix(k, INK, .45f)); o.ell(x - 3, y - 3, 3f, 2.4f, mix(k, WHITE, if (on) .8f else .25f)); o.ell(x, y + 9, 2.4f, 2f, if (on) WHITE else rgb(0x8A90A0)); if (on) for (a in 0..7) { val g = a * .785f; o.line(x + cos(g) * 13, y + sin(g) * 12, x + cos(g) * 16, y + sin(g) * 15, k, 1f) } }
        c.put(o, p.species, pose(t, look = -1, trick = if (lit >= 0) .4f else 0f), 55f, 98); flash(o)
        if (!listen) for (i in tune.indices) o.rect(57 - tune.size * 2 + i * 4, 69, 2, 2, if (i < at) rgb(0x5FB85A) else WHITE)
    }
    override fun bot(m: Moves) { if (!listen && wait <= 0 && glow < .1f) m.taps += xs[tune[at]] to 50f }
}

/** Something peeks out of one of three spots. Tap it before it ducks, but never the skunk. */
class Pounce(p: Pet, rnd: Random) : MiniGame(p, rnd, 24f) {
    private val xs = floatArrayOf(28f, 57f, 86f); private val ys = floatArrayOf(75f, 45f, 75f)
    private var spot = -1; private var bad = false; private var up = 0f; private var stay = 1f; private var wait = .8f; private var leap = 0f; private var from = 57f; private var to = 57f; private var hit = -1f
    override fun step(dt: Float, m: Moves) {
        leap = max(0f, leap - dt * 3.2f); hit -= dt; val fast = time / length
        if (spot < 0) { wait -= dt; if (wait <= 0 && time < length - 1) { spot = rnd.nextInt(3); bad = rnd.nextInt(100) < 26; up = 0f; stay = 1.35f - fast * .6f } } else { up += dt; if (up > stay) { spot = -1; wait = .3f + rnd.nextFloat() * .4f } }
        m.taps.lastOrNull()?.let { (x, _) -> val i = if (x < 41) 0 else if (x < 73) 1 else 2; from = 57f; to = xs[i]; leap = 1f
            if (i == spot && hit <= 0) { if (bad) lose(xs[i], ys[i] - 14) else win(xs[i], ys[i] - 14); hit = .35f; spot = -1; wait = .45f } else buzzes += Buzz.SOFT }
    }
    override fun draw(o: Px, c: Critters, t: Float) {
        // Something for the middle spot to stand on: a loading dock in town, stacked hay at the ranch.
        if (metro) { o.rect(43, 58, 29, 32, rgb(0x8A5145)); for (y in 60 until 90 step 4) for (x in 43 until 72) if (y % 8 == 4 || x % 7 == 0) o.p(x, y, rgb(0x744036)); o.rect(41, 57, 33, 3, rgb(0xC9CED6)) }
        else for ((x, y) in listOf(38 to 76, 58 to 76, 47 to 61)) { o.rect(x, y, 20, 15, rgb(0xB98A34)); o.rect(x + 1, y + 1, 18, 13, rgb(0xE0B85A)); for (j in 0..4) o.rect(x + 2 + j * 3 % 7, y + 3 + j * 2, 9, 1, rgb(0xC79A42)); o.rect(x + 5, y, 1, 15, rgb(0x9A6236)); o.rect(x + 14, y, 1, 15, rgb(0x9A6236)) }
        for (i in 0..2) { val x = xs[i].toInt(); val y = ys[i].toInt()
            if (i == spot) { val k = (minOf(up, stay - up) / .14f).coerceIn(0f, 1f); val s = if (bad) Props.skunk else if (p.species == Species.LACY) (if (metro) Props.ping else Props.hog) else Props.mouse; o.blit(s, x - 9, y - (k * 15).toInt()) }
            if (metro) { o.rect(x - 11, y, 22, 14, rgb(0x5B6474)); o.rect(x - 12, y - 1, 24, 3, rgb(0x8C96A8)); for (j in -2..2) o.rect(x + j * 4, y + 4, 1, 8, rgb(0x444C5A)) }
            else { for ((a, b, r) in listOf(Triple(-7, 7, 7f), Triple(7, 7, 7f), Triple(0, 6, 8f))) o.ell(x + a + 0f, y + b + 0f, r, r * .8f, rgb(0x55803A)); o.ell(x - 4f, y + 4f, 4f, 2.4f, rgb(0x7CA850)); for (j in 0..3) o.p(x - 9 + j * 6, y + 5 + j % 2 * 4, rgb(0xE0483E)) } }
        val k = sin(leap * PI.toFloat()); c.put(o, p.species, pose(t, leap > 0, -1), from + (to - from) * k * .55f, (99 - k * 16).toInt(), to < 50 && leap > 0, shadow = 99); flash(o)
    }
    override fun bot(m: Moves) { if (spot >= 0 && !bad && up > .3f && leap <= 0) m.taps += xs[spot] to 60f }
}

/** Stay on the log. A point for every second near the middle. */
class Balance(p: Pet, rnd: Random) : MiniGame(p, rnd, 24f) {
    private var b = 0f; private var v = 0f; private var good = 0f; private var splash = 0f; private var gust = 0f; private val ph = rnd.nextFloat() * 6
    override fun step(dt: Float, m: Moves) {
        if (splash > 0) { splash -= dt; if (splash <= 0) { b = 0f; v = 0f }; return }
        val wind = sin(time * 1.3f + ph) * .9f + sin(time * 2.9f + ph * 2) * .7f; gust = wind; val push = (m.tilt * .62f + m.crown * .035f + (m.drag?.let { (it - 57) / 14 } ?: 0f)).coerceIn(-4f, 4f)
        v += (b * (1.6f + time * .05f) + wind + push) * dt; v *= 1 - .55f * dt; b += v * dt * 1.35f
        if (abs(b) > 1.15f) { lose(57 + b * 27, 50f); splash = .9f; good = 0f; buzzes += Buzz.SWEEP } else if (abs(b) < .62f) { good += dt; if (good >= 1f) { good -= 1f; win(57 + b * 27, 50f) } }
    }
    override fun draw(o: Px, c: Critters, t: Float) {
        val sea = if (metro) rgb(0x3F7FA6) else rgb(0x4E9DB8)
        for (i in 0..2) { val wx = (((i * 39 + t * gust * 22f) % 114 + 114) % 114).toInt(); o.rect(wx, 34 + i * 13, 8, 1, mix(WHITE, sea, .35f)) }
        for (y in 82 until 114) for (x in 0 until 114) { val e = 84 + sin(x * .16f + t * 2) * 1.6f; if (y >= e) o.p(x, y, if (y < e + 1.4f) rgb(0xD8F0F5) else if ((x + (t * 12).toInt() + y * 5) % 23 < 3) mix(sea, WHITE, .4f) else mix(sea, INK, (y - 84) / 90f)) }
        val a = b * .3f; val dx = cos(a) * 34; val dy = sin(a) * 34; o.line(57 - dx, 88 - dy, 57 + dx, 88 + dy, INK, 11f); o.line(57 - dx, 88 - dy, 57 + dx, 88 + dy, rgb(0x8A6038), 9f); o.line(57 - dx, 86 - dy, 57 + dx, 86 + dy, rgb(0xAD7D4C), 3f); o.ell(57 + dx, 88 + dy, 3.4f, 4.4f, rgb(0xE0BC86)); o.ell(57 + dx, 88 + dy, 1.6f, 2.2f, rgb(0xAD7D4C))
        for (d in listOf(-1, 1)) o.rect(57 + d * 21, 99, 1, 4, WHITE); o.rect(57 + (b * 21).toInt() - 1, 99, 3, 4, if (abs(b) < .62f) rgb(0x5FB85A) else Scenes.HYPE)
        if (splash > 0) { for (i in 0..9) { val k = 1 - splash / .9f; o.ell(57 + sign(b) * 30 + (i - 4.5f) * 5 * k, 84 - sin(k * 3.1f) * (14 + i % 3 * 6), 2f, 2f, rgb(0xD8F0F5)) } }
        else c.put(o, p.species, pose(t, abs(v) > .7f), 57 + b * 27, (84 + sin(a) * b * 27).toInt()); flash(o)
    }
    private fun sign(f: Float) = if (f < 0) -1f else 1f
    override fun bot(m: Moves) { m.tilt = (-b * 6 - v * 4).coerceIn(-7f, 7f) }
}

/** Creep up on the ants with the crown, taps or a held finger. When the hawk's shadow passes, do not move: it keeps taking points until you stop. */
class Freeze(p: Pet, rnd: Random) : MiniGame(p, rnd, 28f) {
    private var x = 28f; private var right = true; private var hawk = 0; private var left = 2.2f; private var moving = 0f; private var spared = 0f
    /** 0 all clear, 1 shadow coming, 2 hawk watching. */
    val danger get() = hawk
    override fun step(dt: Float, m: Moves) {
        left -= dt; spared -= dt; if (left <= 0) { hawk = (hawk + 1) % 3; spared = 0f; left = when (hawk) { 0 -> 1.5f + rnd.nextFloat() * 1.6f; 1 -> .75f; else -> 1.2f + rnd.nextFloat() }; if (hawk == 1) { buzzes += Buzz.HEART; sounds += listOf(Note(2600, 1700, 260, 20, Wave.SOFT, .03f)) } }
        val go = (abs(m.crown) * .07f + m.taps.size * 5f).coerceAtMost(3.4f + m.taps.size * 3f) + if (m.held) 72 * dt else 0f; moving = if (go > .05f) .16f else moving - dt
        if (go <= .05f) return
        if (hawk == 2) { if (spared <= 0 && go > .3f) { spared = .6f; lose(x, 62f); x = if (right) 28f else 86f }; return }
        x += if (right) go else -go; if (right && x >= 86 || !right && x <= 28) { right = !right; win(x, 62f, 2); buzzes += Buzz.CHOMP }
    }
    override fun draw(o: Px, c: Critters, t: Float) {
        val ax = if (right) 90 else 16; for (i in 0..2) o.blit(Props.ant, ax + (i - 1) * 7 + (sin(t * 7 + i) * 1.5f).toInt(), 90 + i % 2 * 4 - i, flipX = right)
        if (hawk > 0) { val k = if (hawk == 1) 1 - left / .75f else 1f; o.shade(rgb(0x14182E), .34f * k); val hx = 57 + sin(t * 1.6f) * 14 - (1 - k) * 70; val hy = 36f; val f = sin(t * 5) * 3
            for (d in listOf(-1f, 1f)) o.poly(INK, hx, hy - 3, hx + d * 13, hy - 9 + f, hx + d * 27, hy - 2 + f * 1.6f, hx + d * 12, hy + 1, hx, hy + 5); o.ell(hx, hy, 4f, 8f, INK); o.poly(INK, hx - 4, hy + 13, hx + 4, hy + 13, hx, hy + 4); if (hawk == 2) { o.rect(hx.toInt() - 2, hy.toInt() - 5, 2, 2, rgb(0xFF5A3C)); o.rect(hx.toInt() + 1, hy.toInt() - 5, 2, 2, rgb(0xFF5A3C)) } }
        c.put(o, p.species, pose(t, moving > 0, mood = if (hawk == 2) Mood.FOCUS else Mood.OK), x, 98, !right); flash(o)
    }
    override fun bot(m: Moves) { if (hawk == 0 || hawk == 1 && left > .3f) m.crown = 12f }
}
