package com.firestarterpro.metroplexpals

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * Exploring on foot. Animals look up, listen, then go back to what they were doing. Get near by moving while they are busy, keep still while they look, and stay a while: soon you know them well and they move to the ranch.
 * The forest's rules hold here too: every animal is calm, warns first, and never comes after you. A pal that stands still is never bothered, and nobody gets hurt.
 */
class Explore(val place: Place, val pal: Species, val book: Book, w: Int, h: Int, rnd: Random) : Wide(w, h, rnd) {
    enum class Act { CALM, WARN, AWAY, CURL, FRIEND }
    inner class Beast(val w: Wild, var x: Float, val up: Float) {
        var act = Act.CALM; var wary = 0f; var study = if (book.stage(w.id) >= 3) 1f else if (book.stage(w.id) == 2) .5f else 0f; var right = rnd.nextBoolean(); var left = 0f; var goal = x
        /** True while its head is up. */
        var looking = false; var turn = 1f + rnd.nextFloat() * 2; var walking = false; var shown = book.stage(w.id) > 0
        val known get() = book.stage(w.id) >= 3
        /** Where it lives. It never strays far, and a water animal never leaves its pool. */
        val den = x; val wet get() = w.spot == Spot.WATER
    }
    val len = 1500f
    /** Where the pal can hide, and the dry leaves that give it away. */
    val covers: List<Float>; val leaves: List<ClosedFloatingPointRange<Float>>; private val trees: List<Pair<Float, String>>; private val props: List<Pair<Float, String>>
    val beasts = ArrayList<Beast>()
    var x = 60f; private set
    private var left = false; private var go = 0f; private var cam = aim(); private var hop = 0f; private var hopV = 0f; private var shove = 0f
    private var scent = 0f; private var sniffed = 0f; private var called = 0f
    /** Who moved to the ranch on this walk, newest last. */
    val joined = ArrayList<Wild>()
    /** What was just learned: the animal and its stage. The screen empties it. */
    val finds = ArrayList<Pair<Wild, Int>>()

    init {
        val here = Wild.at(place.id).shuffled(rnd).sortedBy { if (book.stage(it.id) >= 3) 1 else 0 }.take(8); val home = Wild.all.filter { it.place.isEmpty() }.shuffled(rnd)
        val all = (here + home.take(max(1, 6 - here.size))).shuffled(rnd); val gap = (len - 260) / all.size
        for ((i, k) in all.withIndex()) beasts += Beast(k, 200 + gap * i + rnd.nextFloat() * gap * .5f, when (k.spot) { Spot.BRANCH -> 58f; Spot.TRUNK -> 30f; Spot.AIR -> 40f; else -> 0f })
        // No bush right on top of an animal that never moves, or it would never be seen.
        covers = (0..8).map { i -> var v = 130 + i * 160 + rnd.nextFloat() * 70; beasts.find { it.up == 0f && it.w.temper == Temper.STILL && abs(it.x - v) < 34 }?.let { v = it.x + if (v < it.x) -36 else 36 }; v }; leaves = (0..6).map { val a = 210 + it * 190 + rnd.nextFloat() * 80; a..a + 46 + rnd.nextFloat() * 30 }
        trees = beasts.filter { it.up > 0 && it.w.spot != Spot.AIR }.map { it.x to if (it.w.spot == Spot.BRANCH) "brazil-nut-tree" else listOf("strangler-fig", "walking-palm-myth").random(rnd) }
        props = (0..10).map { 40 + it * 140 + rnd.nextFloat() * 60 to listOf("city-lamp", "city-stop", "city-signal", "city-car", "city-taco", "city-paw", "city-boot", "ancient-cacao", "titan-arum", "fox-cherry-eugenia").random(rnd) }
    }
    private val quiet = Animals.of(pal).species.trait == Trait.PROWLER; private val fast = pal.trait == Trait.FAST
    val covered get() = covers.any { abs(it - x) < 15 }
    val crunchy get() = leaves.any { x in it }
    fun far(b: Beast) = abs(b.x - x) + b.up * .25f
    /** The animal being watched: the nearest one that is close enough and not yet known well. */
    val focus get() = beasts.filter { !it.known && it.act != Act.FRIEND && far(it) < 125 }.minByOrNull { far(it) }
    /** How fast the watched animal's heart beats, to feel on the wrist. Small animals beat faster and worry shows. */
    val beat get() = focus?.let { 46 + (2 - it.w.size) * 24 + it.wary * 92 } ?: 0f
    val near get() = focus?.let { (1 - far(it) / 125).coerceIn(0f, 1f) } ?: 0f
    /** How much the pal gives away, from 0 to about 2. */
    var noise = 0f; private set

    override fun step(dt: Float, r: Reins) {
        val want = r.x.coerceIn(-1f, 1f) * if (r.creep) (if (quiet) 44f else 30f) else if (fast) 100f else 80f
        go += (want - go) * min(1f, dt * 12); if (want == 0f && abs(go) < 2) go = 0f; shove = max(0f, shove - dt)
        if (shove <= 0f) x += go * dt; x = x.coerceIn(20f, len - 20); if (abs(go) > 4) left = go < 0
        if (r.hold && hop <= 0f) { hopV = 118f; sounds += Sfx.jump }; hopV -= 330 * dt; hop = max(0f, hop + hopV * dt); if (hop == 0f) hopV = max(0f, hopV)
        // A shaky hand only gives you away while you move. Keeping still is always safe, even on a bumpy bus.
        noise = (abs(go) / 80f).let { if (r.creep) it * .62f else it } + (if (abs(go) > 4) (1 - r.calm.coerceIn(0f, 1f)) * .3f else 0f) + (if (hop > 0) .5f else 0f); if (quiet) noise *= .7f
        if (crunchy && !r.creep && abs(go) > 20) { noise *= 1.8f; if ((time * 4).toInt() != ((time - dt) * 4).toInt()) sounds += listOf(Note(1500, 900, 40, 0, Wave.NOISE)) }
        if (covered) noise *= .35f
        scent = max(0f, scent - dt); sniffed = max(0f, sniffed - dt); called = max(0f, called - dt)
        if (r.act && sniffed <= 0f) { scent = 6f; sniffed = 1.5f; buzz(Buzz.SOFT); if (beasts.none { !it.known }) says += Say("Nobody new 'round here", "Nobody new here", "Nadie nuevo por aquí") }
        if (r.call && called <= 0f) { called = 2f; sounds += Animals.of(pal).voice; for (b in beasts) if (far(b) < 150 && b.act == Act.CALM) if (b.known) { b.right = x > b.x; if (b.up == 0f && !b.wet || b.w.spot == Spot.AIR) b.goal = x } else if (pal.trait != Trait.SONGBIRD) b.wary = min(1f, b.wary + .3f) else b.wary = 0f }
        for (b in beasts) mind(b, dt, r)
        cam += (aim() - cam) * min(1f, dt * 3.5f)
    }

    /** Where the picture should start. It goes a little past both ends of the forest, so the pal never stands behind the thumb pad or the buttons. */
    private fun aim() = (x - w * .42f + (if (left) -22 else 22)).coerceIn(-w * .26f, len - w * .74f)
    /** How far across the screen the pal stands, from 0 to 1. */
    val across get() = (x - cam) / w

    private fun mind(b: Beast, dt: Float, r: Reins) {
        val d = far(b); val side = sign(x - b.x); b.turn -= dt; b.left -= dt
        if (b.turn <= 0) { b.looking = !b.looking; b.turn = if (b.looking) .9f + rnd.nextFloat() * .8f else 1.5f + rnd.nextFloat() * 1.8f; if (!b.looking && b.act == Act.CALM && b.w.temper != Temper.STILL && b.up == 0f && rnd.nextInt(3) == 0) b.goal = if (b.wet) b.den + rnd.nextInt(-14, 15) else (b.x + rnd.nextInt(-40, 41)).coerceIn(120f, len - 40) }
        val speed = when (b.act) { Act.AWAY -> 120f; Act.FRIEND -> 46f; else -> 16f }; val gap = b.goal - b.x; b.walking = abs(gap) > 2 && (b.act == Act.AWAY || b.act == Act.FRIEND || !b.looking && b.act == Act.CALM)
        if (b.walking) { b.right = gap > 0; b.x += sign(gap) * min(abs(gap), speed * dt) } else if (b.act != Act.CURL && (b.looking && d < b.w.minds * 1.3f || b.act == Act.WARN)) b.right = side > 0
        if (b.act == Act.FRIEND) return
        if (b.act != Act.CALM && b.left <= 0f && (b.act != Act.AWAY || !b.walking)) { b.act = Act.CALM; b.wary = min(b.wary, .35f) }
        if (b.known) return
        // Seeing it at all. The ones that hide by keeping still are only seen up close or by scent.
        if (!b.shown && abs(b.x - x) < (if (b.w.temper == Temper.STILL) (if (scent > 0) 80f else 36f) else w * .4f)) { b.shown = true; tell(b, 1) }
        if (b.act != Act.CALM) { if (b.act == Act.WARN) push(b, d, side); return }
        val minds = b.w.minds; val close = ((minds - d) / minds).coerceIn(0f, 1f)
        b.wary = if (noise > .06f && close > 0) b.wary + noise * (.35f + close) * (if (b.looking) 5f else .38f) * dt else b.wary - .3f * dt
        b.wary = b.wary.coerceIn(0f, if (b.w.temper == Temper.STILL) .5f else 1f)
        if (b.wary >= 1f) startle(b, side)
        else if (noise < .32f && d < 62 + b.w.size * 12 && b.shown) { val was = b.study; b.study = min(1f, b.study + dt * (.13f + .2f * close) * (.5f + .5f * r.calm.coerceIn(0f, 1f)))
            if (was < .5f && b.study >= .5f) tell(b, 2); if (b.study >= 1f) { tell(b, 3); b.act = Act.FRIEND; b.goal = if (b.up == 0f && !b.wet) x - 22 * side else b.x; joined += b.w } }
        if (b.w.temper == Temper.CURIOUS && noise < .1f && d in 44f..110f && !b.looking && b.up == 0f && abs(x - side * 40 - b.den) < if (b.wet) 14f else 60f) b.goal = x - side * 40
    }
    private fun startle(b: Beast, side: Float) {
        when (b.w.temper) {
            Temper.BOLD, Temper.LOUD -> { b.act = Act.WARN; b.left = 2.8f; buzz(Buzz.ROLL); says += Say("It's warnin' you. Ease on back", "It is warning you. Back away", "Te avisa. Aléjate despacio") }
            Temper.BALL -> { b.act = Act.CURL; b.left = 4f; buzz(Buzz.SOFT); says += Say("It curled up. Give it a minute", "It curled up. Wait a moment", "Se hizo bolita. Espera un poco") }
            else -> { b.act = Act.AWAY; b.left = if (b.wet) 3f else .5f; b.goal = if (b.up > 0 || b.wet) b.x else (b.x - side * (130 + rnd.nextFloat() * 70)).coerceIn(60f, len - 40); buzz(Buzz.WING); b.study = max(b.study - .12f, if (book.stage(b.w.id) == 2) .5f else 0f) }
        }
    }
    /** An animal that has warned you holds its ground. Walk into it anyway and it nudges you back; it never follows. */
    private fun push(b: Beast, d: Float, side: Float) { if (b.up == 0f && d < 30 + b.w.size * 8 && abs(go) > 6 && sign(go) == -side && shove <= 0f) { shove = .35f; x = (x + side * 26).coerceIn(20f, len - 20); go = 0f; buzz(Buzz.THUD); sounds += Sfx.lose } }
    private fun tell(b: Beast, stage: Int) { if (!book.note(b.w.id, stage)) return; finds += b.w to stage; if (stage == 3) { buzz(Buzz.PARTY); sounds += Sfx.levelUp } else { buzz(Buzz.TICK); sounds += Sfx.win } }

    override fun draw(o: Px, c: Critters, art: Art, hour: Float) {
        val g = h - 20; val d = Scenes.dark(hour); val pic = place.realm; land(o, art, pic, cam, g, hour)
        fun sx(v: Float) = v - cam
        // The picture can start left of the forest, and a pattern must not count below 0.
        val at = (cam + 3000).toInt()
        for ((px, k) in props) if (sx(px) in -60f..w + 60f) art.strip(k)?.let { if (k == "city-lamp" && d > .3f) glow(o, sx(px) - 8, g - 84f, 26, rgb(0xFFE3A0), .4f); o.stand(it, it.frame("idle", time * 3 + px), sx(px), g + 2, tint = rgb(0x241B4E), k = .18f) }
        for ((px, k) in trees) if (sx(px) in -60f..w + 60f) art.strip(k)?.let { o.stand(it, 0, sx(px), g + 3) }
        val soil = rgb(0x3A2438); val grass = mix(rgb(0x4E9A57), rgb(0x1F4A4A), d * .7f)
        for (y in g until h) for (i in 0 until w) { val q = (i + at) * 7 + y * 13; o.a[y * w + i] = if (y < g + 3) grass else if (q % 31 == 0) mix(soil, WHITE, .16f) else mix(soil, INK, (y - g) / 40f) }
        for (i in 0 until w step 3) { val q = (i + at) / 3 * 7919 % 7; if (q < 3) o.rect(i - at % 3, g - q, 1, q + 1, mix(grass, WHITE, .12f)) }
        for (l in leaves) for (i in 0..((l.endInclusive - l.start) / 3).toInt()) { val a = sx(l.start + i * 3); val q = (i * 37 + l.start.toInt()) % 5; o.rect(a.toInt(), g - 1 + q % 3, 3, 2, rgb(intArrayOf(0xC98F3C, 0xA9603A, 0xD9B35A, 0x8E5A32, 0xB8762E)[q])) }
        for (b in beasts) if (b.wet) pool(o, sx(b.den), g + 4, b, d)
        val f = focus
        for (b in beasts) { val a = sx(b.x); if (b.wet && b.act == Act.AWAY) { for (i in 0..3) { val k = (time * .9f + i / 4f) % 1f; o.ell(a + i * 7 - 10, g + 2 - k * 9, 1.8f, 1.8f, mix(rgb(0x8FD0EA), WHITE, k)) }; continue }; if (a !in -110f..w + 110f) continue; val s = art.strip(b.w.id) ?: continue; val y = g + 1 - b.up.toInt() - if (b.w.spot == Spot.AIR) (sin(time * 2.4f + b.x) * 5).toInt() else 0
            val hid = b.w.temper == Temper.STILL && !b.shown; val fr = if (b.act == Act.WARN) s.frame("warn", time * 5) else if (b.act == Act.CURL) s.frame("warn", if (b.left > 3.7f) 0f else 1f) else if (b.walking || b.w.spot == Spot.AIR) s.frame("move", time * if (b.act == Act.AWAY) 14 else 8) else s.frame("idle", if (b.looking) 0f else time * 1.6f)
            if (b.up == 0f && !b.wet) for (i in -s.cw / 4..s.cw / 4) o.shadeAt((a + i).toInt(), g + 2, INK, .35f)
            if (b.w.spot == Spot.BRANCH) { o.line(a - 20, y + 3f, a + 24, y + 1f, rgb(0x5C3D2A), 4f, 2f); o.line(a - 20, y + 2f, a + 24, y + 0f, rgb(0x8E6245), 1f) }
            if (b === f && !hid) o.stand(s, fr, a + 1, y, b.right, solid = rgb(if (b.wary > .6f) 0xE0483E else 0xFFE9A8)); if (b === f && !hid) o.stand(s, fr, a - 1, y, b.right, solid = rgb(if (b.wary > .6f) 0xE0483E else 0xFFE9A8))
            o.stand(s, fr, a, y, b.right, if (hid) grass else INK, if (hid) .62f else 0f)
            val top = max(14, y - min(s.ch, 80) - 8)
            if (b.act == Act.FRIEND) Scenes.heart(o, a, top - wave(3f) * 4) else if (b.act == Act.WARN) { o.rect(a.toInt() - 1, top - 5, 3, 6, rgb(0xFF9A3C)); o.rect(a.toInt() - 1, top + 2, 3, 2, rgb(0xFF9A3C)) }
            else if (b.shown && !b.known && far(b) < 150) eye(o, a.toInt(), top, b)
            if (scent > 0 && !b.known) for (i in 0..2) { val k = (time * .7f + i / 3f) % 1f; o.ell(a + sin(time * 3 + i * 2) * 5, y - 6 - k * 26, 1.6f, 1.6f, mix(rgb(0x9DE8A0), WHITE, k)) } }
        val a = Animals.of(pal); val q = Pose(time, if (shove > 0) Mood.SAD else if (abs(go) < 3) Mood.FOCUS else Mood.OK, Stage.KID, Path.HYBRID, run = abs(go) > 4, zone = Zone.RANCH, act = if (called > 1.4f) .5f else 0f)
        c.put(o, pal, q, sx(x), g + 2 - hop.toInt(), left && a.sideways, shadow = g + 2)
        beasts.find { it.wet && abs(it.den - x) < span(it) }?.let { if (hop <= 0f) for (i in -1..1) o.ell(sx(x) + i * 9, g + 3f + i * i, 5f, 1.2f, rgb(0x9FD8EE)) }
        for (v in covers) bush(o, sx(v), g + 4, d)
        if (scent > 0) beasts.filter { !it.known }.sortedBy { abs(it.x - x) }.take(3).forEach { b -> val v = sx(b.x); if (v < 0) arrow(o, 4 + (wave(4f) * 3).toInt(), g - 34, false, rgb(0x9DE8A0)) else if (v > w) arrow(o, w - 5 - (wave(4f) * 3).toInt(), g - 34, true, rgb(0x9DE8A0)) }
    }
    private fun span(b: Beast) = (Wild.strips[b.w.id]?.cw ?: 40) * .5f + 20
    /** The water it lives in. */
    private fun pool(o: Px, x: Float, y: Int, b: Beast, d: Float) { val r = span(b); if (x < -r || x > w + r) return; val c = mix(rgb(0x3F8FC4), rgb(0x1C2F66), d * .7f); o.ell(x, y + 1f, r + 2, 6f, mix(rgb(0x3A2438), INK, .3f)); o.ell(x, y + .5f, r, 5f, c); o.ell(x, y - .5f, r - 5, 3f, mix(c, WHITE, .14f)); for (i in 0..4) { val v = x - r * .7f + (i * 23 + time * 5) % (r * 1.4f); o.rect(v.toInt(), y - 2 + i * 3 % 5, 5, 1, mix(c, WHITE, .5f)) } }
    /** An eye that opens while it looks, with how worried it is on the left and how well you know it on the right. */
    private fun eye(o: Px, x: Int, y: Int, b: Beast) {
        o.ell(x.toFloat(), y.toFloat(), 8f, 5f, INK)
        if (b.looking) { o.ell(x.toFloat(), y.toFloat(), 6.6f, 3.8f, rgb(0xFFF4DC)); o.ell(x.toFloat(), y.toFloat(), 2.9f, 3.2f, rgb(if (b.wary > .6f) 0xE0483E else 0x3F7FD0)); o.rect(x - 1, y - 1, 2, 3, INK); o.p(x + 1, y - 2, WHITE) }
        else { o.ell(x.toFloat(), y.toFloat(), 6.6f, 3.8f, rgb(0x6C5F96)); for (i in -5..5) o.p(x + i, y + 2 - i * i / 12, INK); for (i in listOf(-4, 0, 4)) o.p(x + i, y + 3 - i * i / 12, INK) }
        fun gauge(gx: Int, k: Float, c: Int) { o.rect(gx - 1, y - 5, 5, 11, INK); o.rect(gx, y - 4, 3, 9, rgb(0x3A3F58)); val v = (k.coerceIn(0f, 1f) * 9).toInt(); o.rect(gx, y + 5 - v, 3, v, c) }
        gauge(x - 14, b.wary, mix(rgb(0xFFD54A), rgb(0xE0483E), b.wary)); gauge(x + 12, b.study, rgb(0x6FD06A))
    }
    private fun bush(o: Px, x: Float, y: Int, d: Float) { if (x < -30 || x > w + 30) return; val a = mix(rgb(0x2F6B4A), rgb(0x123238), d * .7f)
        for ((i, r) in listOf(-15f to 8f, -5f to 11f, 7f to 10f, 16f to 7f)) o.ell(x + i, y - r * .8f, r, r, mix(a, INK, .35f)); for ((i, r) in listOf(-14f to 6f, -4f to 9f, 8f to 8f, 16f to 5f)) o.ell(x + i - 1, y - r * .9f - 1, r, r * .9f, a); for (i in 0..11) o.p((x - 18 + i * 3.3f).toInt(), y - 6 - i * 7 % 11, mix(a, WHITE, .3f)) }

    override fun bot(r: Reins) {
        r.x = 0f; r.creep = false; r.calm = 1f
        val b = beasts.filter { !it.known && it.act != Act.FRIEND }.minByOrNull { abs(it.x - x) } ?: return; val d = far(b); val to = sign(b.x - x)
        if (b.act == Act.WARN) { if (d < 80) { r.x = -to; r.creep = true }; return }
        val stop = if (b.w.temper == Temper.STILL) 24f else 46f
        if (d > b.w.minds * 1.25f + 12) r.x = to else if (d > stop + b.up * .25f && !b.looking && b.wary < .7f) { r.x = to; r.creep = true }
    }
}
