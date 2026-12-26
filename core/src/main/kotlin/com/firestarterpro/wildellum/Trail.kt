package com.firestarterpro.wildellum

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * A cattle drive down a street the forest has taken back. The herd walks on its own; now and then one wanders off, and the train's horn sends two.
 * Ride up behind a stray to turn it, or wind the rope and throw. Tilt or a thumb rides, the crown or a held button winds, a tap throws. Nothing gets hurt: a lost one just goes home early.
 */
class Trail(val pal: Species, val friends: List<Wild>, w: Int, h: Int, rnd: Random, val length: Float = 80f) : Wide(w, h, rnd) {
    companion object { /** Seconds a stray waits off the screen before it heads home. */ const val LOST = 3.5f }
    enum class Way { HERD, STRAY, ROPED, GONE }
    inner class Head(val i: Int, val wild: Wild?) { var x = 0f; var y = 0f; var way = Way.HERD; var vx = 0f; var vy = 0f; var out = 0f; val ph = rnd.nextFloat() * 6; val sx = (i % 4) * 33f + (i / 4) * 9f + rnd.nextFloat() * 8; val sy = (i / 4) * 19f + rnd.nextFloat() * 5; var pull = 0f; var left = false }
    private val top = h * .5f; private val bottom = h - 8f
    val heads: List<Head>
    var x = w * .3f; private set
    var y = h * .74f; private set
    private var left = false; private var moving = false; private var roll = 0f; private var next = 3.5f; private var train = -200f; private var horn = 14f
    /** How much rope is wound, 0 to 1, and how far a throw of it reaches. */
    var wound = .25f; private set
    val reach get() = 34 + wound * 104
    private var fly = 0f; private var miss = 0f; private var aim: Head? = null; private var tx = 0f; private var ty = 0f; private var spin = 0f
    var back = 0; private set
    override val over get() = time >= length
    val left0 get() = heads.count { it.way != Way.GONE }
    /** Strays get quicker as the drive goes on. */
    private val hurry get() = 1.5f + 1.2f * time / length
    /** Five for each one that made it and one for each stray turned back. */
    val score get() = left0 * 5 + back
    val strays get() = heads.filter { it.way == Way.STRAY }
    init {
        val f = friends.filter { it.size < 2 && it.spot == Spot.GROUND && (Wild.strips[it.id]?.cw ?: 99) <= 64 }.shuffled(rnd).take(3); heads = (0 until 10).map { Head(it, f.getOrNull(it - 7)) }
        for (a in heads) { a.x = home(a); a.y = homeY(a) }
    }
    private fun home(a: Head) = w * .46f + a.sx + sin(time * .5f + a.ph) * 7
    private fun homeY(a: Head) = top + 16 + a.sy + sin(time * .7f + a.ph * 2) * 4
    /** The stray a throw would go for: the nearest one, on screen or just off it. */
    val target get() = strays.minByOrNull { hypot(it.x - x, it.y - y) }
    val near get() = target?.let { (1 - hypot(it.x - x, it.y - y) / w).coerceIn(0f, 1f) } ?: 0f

    override fun step(dt: Float, r: Reins) {
        roll += dt * 34; miss = max(0f, miss - dt)
        val sp = when (pal.trait) { Trait.FAST, Trait.TIRELESS -> 108f; else -> 90f }; val vx = r.x.coerceIn(-1f, 1f) * sp; val vy = r.y.coerceIn(-1f, 1f) * sp * .75f
        x = (x + vx * dt).coerceIn(10f, w - 10f); y = (y + vy * dt).coerceIn(top + 6, bottom); moving = abs(vx) + abs(vy) > 5; if (abs(vx) > 4) left = vx < 0
        wound = (wound + abs(r.crown) / 540f + (if (r.hold) dt * .75f else 0f) - (if (r.hold || r.crown != 0f) 0f else dt * .05f)).coerceIn(.12f, 1f); spin += dt * (6 + wound * 9)
        if ((r.hold || r.crown != 0f) && (spin / PI / 2).toInt() != ((spin - dt * (6 + wound * 9)) / PI / 2).toInt()) buzz(Buzz.SOFT)
        if (r.act && fly <= 0f && miss <= 0f && heads.none { it.way == Way.ROPED }) cast()
        if (fly > 0f) { fly -= dt; if (fly <= 0f) land() }
        // The train runs behind the street. Its horn is the one thing the herd never gets used to.
        horn -= dt; if (horn <= 0f && time < length - 10) { horn = 24f; train = -200f; sounds += listOf(Note(370, 370, 340, 60, Wave.SQUARE), Note(311, 311, 520, 0, Wave.SQUARE)); buzz(Buzz.ROLL); says += Say("Train's a-comin'! Hold 'em", "Here comes the train!", "¡Viene el tren!"); repeat(3) { stray() } }; train += dt * 190
        next -= dt; if (next <= 0 && time < length - 5) { next = 2.7f - 1.3f * time / length + rnd.nextFloat() * .9f; stray() }
        for (a in heads) roam(a, dt)
    }
    /** The two old cows in front never wander, so nobody comes home alone. */
    private fun stray() { val a = heads.filter { it.way == Way.HERD && it.i > 1 }.randomOrNull(rnd) ?: return; if (strays.size >= 5) return; a.way = Way.STRAY; a.out = 0f; val k = rnd.nextInt(3); a.vx = if (k == 0) -30f else if (rnd.nextBoolean()) 26f else -26f; a.vy = if (k == 0) 0f else if (rnd.nextBoolean()) 14f else -14f; buzz(Buzz.GALLOP); sounds += listOf(Note(300, 220, 190, 0, Wave.SQUARE, .05f)) }
    private fun roam(a: Head, dt: Float) {
        when (a.way) {
            Way.GONE -> {}
            Way.HERD -> { val gx = home(a); val gy = homeY(a); a.left = gx < a.x - 6; a.x += ((gx - a.x) * 1.9f).coerceIn(-70f, 70f) * dt; a.y += ((gy - a.y) * 1.9f).coerceIn(-50f, 50f) * dt }
            Way.ROPED -> { a.pull -= dt; val d = hypot(x - a.x, y - a.y); if (d > 24) { a.x += (x - a.x) / d * 105 * dt; a.y += (y - a.y) / d * 105 * dt }; a.left = x < a.x; if (a.pull <= 0f || d <= 26) home1(a) }
            Way.STRAY -> { a.x += a.vx * hurry * dt; a.y = a.y + a.vy * hurry * dt; if (a.y < top + 4 || a.y > bottom - 2) { a.vy = -a.vy; a.y = a.y.coerceIn(top + 4, bottom - 2) }; a.left = a.vx < 0
                val gone = a.x < -12 || a.x > w + 12; a.x = a.x.coerceIn(-24f, w + 24f); if (gone) a.out += dt; if (a.out > LOST) { a.way = Way.GONE; buzz(Buzz.SWEEP); sounds += Sfx.lose; pops += Pop("-5", if (a.x < 0) 16f else w - 20f, a.y - 14, .9f, false); return }
                // Riding right up to it turns it round, so the rope is never needed. It has farther reach, that is all.
                if (hypot(a.x - x, (a.y - y) * 1.3f) < if (gone) 40f else 22f) home1(a) }
        }
    }
    private fun home1(a: Head) { a.way = Way.HERD; back++; pops += Pop("+1", a.x.coerceIn(12f, w - 16f), a.y - 20, .8f, true); buzz(Buzz.TICK); sounds += Sfx.win }
    private fun cast() { val a = target; val d = a?.let { hypot(it.x - x, it.y - y) } ?: 1e6f; fly = .3f; sounds += listOf(Note(900, 300, 130, 0, Wave.NOISE)); buzz(Buzz.SWEEP)
        if (a != null && d <= reach) { aim = a; tx = a.x; ty = a.y } else { aim = null; val k = if (a == null) 1f else min(1f, reach / d); tx = if (a == null) x + (if (left) -reach else reach) else x + (a.x - x) * k; ty = if (a == null) y else y + (a.y - y) * k } }
    private fun land() { val a = aim; aim = null; wound = .2f; if (a != null && a.way == Way.STRAY) { a.way = Way.ROPED; a.pull = 1.6f; buzz(Buzz.CLACK); sounds += Sfx.clack } else miss = .45f }

    // Drawing every animal afresh each frame would be slow, so the herd's four steps are drawn once.
    private val stock = HashMap<Int, Px>()
    private fun cow(c: Critters, coat: Int, f: Int) = stock.getOrPut(coat * 8 + f) { val q = Pose(f / 4f * PI.toFloat() / 7, Mood.OK, if (coat == 2) Stage.BABY else Stage.KID, if (coat == 1) Path.STREETWISE else Path.RANCH_HAND, run = true); val o = Px(Brush.W, Brush.H); o.blit(c.draw(Species.LONGHORN, q), 0, 0); o }

    override fun draw(o: Px, c: Critters, art: Art, hour: Float) {
        val g = top.toInt() - 4; val d = Scenes.dark(hour); land(o, art, null, roll * 1.2f, g, hour, train - 90)
        val tar = mix(rgb(0x6C6478), rgb(0x2B2644), d); val grass = mix(rgb(0x4E9A57), rgb(0x1F4A4A), d * .7f)
        for (yy in g until h) { val k = (yy - g) / (h - g).toFloat(); o.a.fill(mix(tar, mix(tar, INK, .35f), k), yy * w, yy * w + w) }
        o.rect(0, g, w, 4, grass); for (i in 0..w / 4) { val q = (i * 7919 + (roll / 4).toInt() * 7919) % 9; o.rect(i * 4 - (roll % 4).toInt(), g - q % 5, 2, q % 5 + 1, mix(grass, WHITE, .1f)) }
        for (i in 0..w / 46 + 1) { val a = i * 46 - roll % 46; o.rect(a.toInt(), g + (h - g) / 2, 20, 2, mix(rgb(0xF6D98A), tar, .35f)); val e = i * 46 - (roll * 1.0f + 17) % 46; for (j in 0..3) o.p((e + j * 5).toInt(), g + 14 + (i * 23 + j * 17) % (h - g - 18), mix(grass, tar, .3f)) }
        val names = listOf("city-lamp", "fox-cherry-eugenia", "city-stop", "city-taco", "ancient-cacao", "city-signal", "city-boot", "strangler-fig", "city-car", "city-paw", "walking-palm-myth"); val step = 104; val first = (roll / step).toInt()
        for (i in first - 1..first + w / step + 1) { val k = names[Math.floorMod(i * 5, names.size)]; art.strip(k)?.let { val a = i * step - roll + 20; if (k == "city-lamp" && d > .3f) glow(o, a - 8, g - 80f, 24, rgb(0xFFE3A0), .4f); o.stand(it, it.frame("idle", time * 3 + i), a, g + 3) } }
        val me = Head(99, null); val f = time * 7
        for (a in (heads.filter { it.way != Way.GONE } + me).sortedBy { if (it === me) y else it.y }) if (a === me) rider(o, c) else {
            for (i in -11..11) for (j in 0..2) o.shadeAt((a.x + i).toInt(), a.y.toInt() + j, INK, .3f)
            val s = a.wild?.let { art.strip(it.id) }; if (s != null) o.stand(s, s.frame("move", f + a.ph), a.x, a.y.toInt(), !a.left) else { val p = cow(c, a.i % 3, (f + a.ph).toInt() % 4); o.blit(p, (a.x - if (a.left) Brush.W - 1 - Brush.FX else Brush.FX).toInt(), (a.y - Brush.FY).toInt(), a.left) }
            if (a.way == Way.STRAY) { val yy = a.y.toInt() - 40 - (wave(5f) * 3).toInt(); o.rect(a.x.toInt() - 1, yy, 3, 6, rgb(0xFF9A3C)); o.rect(a.x.toInt() - 1, yy + 7, 3, 2, rgb(0xFF9A3C)) }
            if (a.way == Way.STRAY && (a.x < 4 || a.x > w - 4)) arrow(o, if (a.x < 4) 5 else w - 6, a.y.toInt() - 12, a.x > 4, if (a.out > LOST * .4f && wave(9f) > .5f) rgb(0xE0483E) else rgb(0xFF9A3C)) }
    }
    private fun rider(o: Px, c: Critters) {
        val a = Animals.of(pal); c.put(o, pal, Pose(time, Mood.OK, Stage.TEEN, Path.RANCH_HAND, run = true, zone = Zone.RANCH, gallop = true), x, y.toInt(), left && a.sideways, shadow = y.toInt()); val rope = rgb(0xE8C98A); val hx = x + if (left) -4 else 4; val hy = y - 42
        val roped = heads.firstOrNull { it.way == Way.ROPED }
        if (roped != null) { o.line(hx, hy + 12, roped.x, roped.y - 14, rope, 1f); ring(o, roped.x, roped.y - 14, 6f, 3f, rope) }
        else if (fly > 0f) { val k = 1 - fly / .3f; val ax = hx + (tx - hx) * k; val ay = hy + (ty - 14 - hy) * k - sin(k * PI.toFloat()) * 12; o.line(hx, hy + 12, ax, ay, rope, 1f); ring(o, ax, ay, 8f, 3.4f, rope) }
        else if (miss <= 0f) { val q = 5 + wound * 11; ring(o, hx + cos(spin) * 2, hy, q, q * .36f, rope); o.line(hx, hy + 12, hx + cos(spin) * q, hy + sin(spin) * q * .36f, rope, 1f) }
        target?.let { t -> val dd = hypot(t.x - x, t.y - y); if (dd <= reach) for (i in 0..11) { val k = i / 12f * 2 * PI.toFloat() + time * 2; o.p((t.x + cos(k) * 15).toInt(), (t.y - 10 + sin(k) * 13).toInt(), rgb(0xFFF1C9)) } }
    }
    private fun ring(o: Px, x: Float, y: Float, rx: Float, ry: Float, c: Int) { for (i in 0 until 40) { val k = i / 40f * 2 * PI.toFloat(); o.p((x + cos(k) * rx).toInt(), (y + sin(k) * ry).toInt(), c) } }

    override fun bot(r: Reins) {
        r.x = 0f; r.y = 0f; val t = target; r.hold = t == null && wound < .8f || t != null && wound < .55f
        if (t == null) { r.x = ((w * .42f - x) / 30).coerceIn(-1f, 1f); r.y = ((h * .76f - y) / 30).coerceIn(-1f, 1f); return }
        val d = hypot(t.x - x, t.y - y); if (d < reach * .96f) { r.act = true; return }; r.x = ((t.x - x) / 20).coerceIn(-1f, 1f); r.y = ((t.y - y) / 20).coerceIn(-1f, 1f)
    }
}
