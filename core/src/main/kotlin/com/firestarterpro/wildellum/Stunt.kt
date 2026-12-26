package com.firestarterpro.wildellum

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * One bonus while it runs, on the same 114 x 114 grid as the small games. The screen draws the pal's home first and this goes over it.
 * `far` is true on the device that did not start it: a catapulted pal or a tossed hat lands there. `hats` finds the picture of a hat.
 * Leaving early is always fine, and nothing here ever loses a point.
 */
class Stunt(val kind: Bonus, p: Pet, rnd: Random = Random.Default, val far: Boolean = false, private val hats: (Hat) -> Px? = { null }) : MiniGame(p, rnd, kind.secs, 0f) {
    private class Bit(var x: Float, var y: Float, var vx: Float, var vy: Float, val pic: Px, var seen: Float = 1f)
    private class Spark(var x: Float, var y: Float, val vx: Float, var vy: Float, var life: Float, val c: Int, val fall: Float)
    private val bits = ArrayList<Bit>(); private val sparks = ArrayList<Spark>()
    /** The middle of the pal, how it moves and how it is turned. */
    private var x = 57f; private var y = 80f; private var vx = 0f; private var vy = 0f; private var rot = 0f; private var left = false; private var moved = false
    private var a = BOTTOM; private var w = 0f; private var hop = 0f; private var hopV = 0f
    private var wait = .3f; private var pulse = 0f; private var beats = 0; private var ring = 0f; private var ringX = 57f; private var ringY = 60f; private var roll = 0f
    private var tapped = 0f; private var part = 0; private var lit = -1; private var glow = 0f; private var popped = -1f; private var lean = 0f; private var leanV = 0f; private var high = 0; private var flip = 0f
    private val tower = ArrayList<Hat>(); private var prize = Hat.OWN; private var turnTo = -1
    private val snacks = Food.entries.filter { it != Food.COFFEE && it != p.species.wont }.map { Icons.food[it]!! }
    private val worn = Hat.entries.filter { it.res.isNotEmpty() }
    private var spots = List(3) { rnd.nextFloat() * TAU }.toMutableList()

    init {
        when (kind) {
            Bonus.PINBALL, Bonus.UPSIDEDOWN -> { y = 57f; vx = 95f; vy = -80f }
            Bonus.SONAR -> repeat(6) { hide() }
            Bonus.SNOOZE -> { y = 60f; vx = 11f; vy = -9f }
            Bonus.PEGASUS -> y = 58f
            Bonus.BLUEBONNET -> { x = FLOWERS[1]; vy = -120f }
            Bonus.FAIRTILT -> y = 85f
            Bonus.SKIDMARK -> w = -5f; Bonus.TURBORAIL -> w = -2.6f; Bonus.SLIDE, Bonus.ORBIT -> w = -1.7f
            else -> {}
        }
    }

    // ---- moving things ----
    private fun color() = rgb(NEON[rnd.nextInt(NEON.size)])
    private fun spark(sx: Float, sy: Float, n: Int, speed: Float, c: Int? = null, fall: Float = 90f, life: Float = .7f) = repeat(n) { if (sparks.size < 130) { val g = rnd.nextFloat() * TAU; val v = speed * (.4f + rnd.nextFloat() * .6f); sparks += Spark(sx, sy, cos(g) * v, sin(g) * v, life * (.6f + rnd.nextFloat() * .6f), c ?: color(), fall) } }
    private fun bit(bx: Float, by: Float, bvx: Float = 0f, bvy: Float = 0f, pic: Px = snacks[rnd.nextInt(snacks.size)], seen: Float = 1f) { if (bits.size < 16) bits += Bit(bx, by, bvx, bvy, pic, seen) }
    private fun rain(every: Float, speed: Float = 38f, pic: Px? = null) { if (wait <= 0f && time < length - 1.5f) { wait = every; bit(18 + rnd.nextFloat() * 78, 2f, 0f, speed * (.8f + rnd.nextFloat() * .4f), pic ?: snacks[rnd.nextInt(snacks.size)]) } }
    private fun hide() { val g = rnd.nextFloat() * TAU; val r = 18 + rnd.nextFloat() * 26; bit(57 + cos(g) * r, 52 + sin(g) * r * .8f, seen = 0f) }
    private fun got(b: Bit, n: Int = 1) { val back = kind == Bonus.UPSIDEDOWN; win(if (back) 113 - b.x else b.x, if (back) 113 - b.y else b.y - 6, n); spark(b.x, b.y, 5, 40f) }
    /** Moves the snacks and eats the ones the test says are caught. */
    private fun eat(dt: Float, n: Int = 1, hit: (Bit) -> Boolean) { val it = bits.iterator(); while (it.hasNext()) { val b = it.next(); b.x += b.vx * dt; b.y += b.vy * dt; if (hit(b)) { it.remove(); got(b, n) } else if (b.y > 122 || b.x < -14 || b.x > 128 || b.y < -30) it.remove() } }
    private fun near(b: Bit, r: Float) = hypot(b.x - x, b.y - y) < r
    /** Walks left and right by tilt, crown or finger. */
    private fun walk(dt: Float, m: Moves, lo: Float = 27f, hi: Float = 87f) { val was = x; m.drag?.let { x += (it - x) * min(1f, dt * 9) }; x = (x + m.tilt * dt * 17 + m.crown * .14f).coerceIn(lo, hi); moved = abs(x - was) > .12f; if (moved) left = x < was }
    /** Keeps a round thing inside the glass. True when it hit the edge. */
    private fun rim(r: Float, bounce: Float = 1f): Boolean {
        val dx = x - 57; val dy = y - 57; val d = hypot(dx, dy); if (d <= r) return false
        val nx = dx / d; val ny = dy / d; x = 57 + nx * r; y = 57 + ny * r; val v = vx * nx + vy * ny; if (v <= 0) return false
        vx -= (1 + bounce) * v * nx; vy -= (1 + bounce) * v * ny; if (v > 25) spark(57 + nx * 55, 57 + ny * 55, 5, 45f); return v > 25
    }
    private fun pace(lo: Float, hi: Float) { val v = hypot(vx, vy).coerceAtLeast(1f); val k = v.coerceIn(lo, hi) / v; vx *= k; vy *= k }
    private fun beat(dt: Float, every: Float): Boolean { pulse += dt; if (pulse < every) return false; pulse -= every; beats++; return true }
    private fun hum(hz: Int, ms: Int = 90, wave: Wave = Wave.SQUARE, to: Int = hz) = listOf(Note(hz, to, ms, 0, wave))
    /** Follows the edge of the glass. `a` is where it is, with its feet outward. */
    private fun lap(dt: Float) { a = (a + w * dt + TAU) % TAU; left = w > 0; hopV -= 170 * dt; hop = max(0f, hop + hopV * dt); if (hop == 0f) hopV = 0f; val r = LAP - hop; x = 57 + cos(a) * r; y = 57 + sin(a) * r; rot = a - BOTTOM }
    private fun rimSnack(every: Float, depth: Float) { if (wait <= 0f && time < length - 1.5f) { wait = every; val g = a + PI.toFloat() * (.7f + rnd.nextFloat() * .6f); val r = LAP - rnd.nextFloat() * depth; bit(57 + cos(g) * r, 57 + sin(g) * r) } }
    private fun anyHat(): Hat = (worn - prize).random(rnd)

    override fun step(dt: Float, m: Moves) {
        val tap = m.taps.lastOrNull(); val go = tap != null; wait -= dt; glow -= dt; tapped = max(0f, tapped - dt * 2.5f); if (go) tapped = 1f
        val si = sparks.iterator(); while (si.hasNext()) { val s = si.next(); s.x += s.vx * dt; s.y += s.vy * dt; s.vy += s.fall * dt; s.life -= dt; if (s.life <= 0) si.remove() }
        when (kind) {
            Bonus.PINBALL -> {
                vx += m.tilt * dt * 45; vy += 35 * dt; if (tap != null) { val dx = tap.first - x; val dy = tap.second - y; val d = hypot(dx, dy).coerceAtLeast(1f); vx = dx / d * 210; vy = dy / d * 210; sounds += Sfx.jump; buzzes += Buzz.SOFT }
                pace(100f, 215f + abs(m.crown)); x += vx * dt; y += vy * dt; rot += (if (vx < 0) -1 else 1) * dt * 11
                if (rim(43f)) { buzzes += Buzz.CLACK; sounds += hum(520 + rnd.nextInt(5) * 90, 45) }
                for ((i, b) in BUMPERS.withIndex()) { val dx = x - b.first; val dy = y - b.second; val d = hypot(dx, dy).coerceAtLeast(.1f); if (d < 18) { x = b.first + dx / d * 18; y = b.second + dy / d * 18; val v = vx * dx / d + vy * dy / d; if (v < 0) { vx -= 2 * v * dx / d; vy -= 2 * v * dy / d; lit = i; glow = .3f; win(b.first, b.second - 8, chime = false); sounds += hum(880 + i * 220, 70, to = 1500) } } }
            }
            Bonus.MAGNET -> {
                walk(dt, m); y = 74f; if (wait <= 0 && time < length - 1.5f) { wait = .55f; val g = PI.toFloat() * (1 + rnd.nextFloat()); bit(57 + cos(g) * 56, 57 + sin(g) * 56) }
                for (b in bits) { val dx = x - b.x; val dy = y - 14 - b.y; val d = hypot(dx, dy).coerceAtLeast(6f); b.vx += (dx / d * 150 - dy / d * 60 - b.vx) * dt * 2.2f; b.vy += (dy / d * 150 + dx / d * 60 - b.vy) * dt * 2.2f }; eat(dt) { hypot(it.x - x, it.y - y + 14) < 12 }
            }
            Bonus.SONAR -> {
                walk(dt, m); y = 66f; val was = ring; ring += dt * 95; if (beat(dt, .48f)) { sounds += hum(if (beats % 4 == 0) 130 else if (beats % 2 == 0) 196 else 98, 110, Wave.SOFT, 80); if (beats % 2 == 0) buzzes += Buzz.SOFT }
                if (ring > 95) { ring = 0f; ringX = x; ringY = y - 8 }; if (tap != null) { ring = 0f; ringX = tap.first; ringY = tap.second; sounds += DRUMS[beats % DRUMS.size] }
                for (b in bits) { val d = hypot(b.x - ringX, b.y - ringY); if (d in min(was, ring)..ring) b.seen = 1f; b.seen -= dt * .35f; if (b.seen > 0) { b.vx = (x - b.x) * .7f; b.vy = (y - b.y) * .7f } else { b.vx = 0f; b.vy = 0f } }
                eat(dt) { near(it, 15f) }; if (wait <= 0 && time < length - 2) { wait = .9f; hide() }
            }
            Bonus.SKIDMARK -> {
                w = (w - (if (go) 1.6f else 0f) - abs(m.crown) * .004f).coerceAtLeast(-9f); w += (-5f - w) * dt * .8f; lap(dt); if (go) { sounds += Sfx.zoom; buzzes += Buzz.GALLOP }
                repeat(3) { sparks += Spark(57 + cos(a + .25f) * 50, 57 + sin(a + .25f) * 50, rnd.nextFloat() * 20 - 10, rnd.nextFloat() * 20 - 10, .45f, rgb(FIRE[rnd.nextInt(3)]), -30f) }
                if (beat(dt, .5f)) buzzes += Buzz.TICK; rimSnack(.55f, 0f); eat(dt) { near(it, 15f) }
            }
            Bonus.SLIDE -> {
                w += ((-1.7f - m.tilt * .3f - m.crown * .05f).coerceIn(-4f, -.8f) - w) * dt * 2; if (go && hop < 4) { hopV = 75f; sounds += hum(500, 160, Wave.NOISE, 1600); spark(57 + cos(a) * 48, 57 + sin(a) * 48, 14, 55f, rgb(0xBFF6FF)); buzzes += Buzz.SWEEP }
                lap(dt); if (rnd.nextInt(3) == 0) sparks += Spark(57 + cos(a + .3f) * 46, 57 + sin(a + .3f) * 46, -cos(a) * 25, -sin(a) * 25, .5f, rgb(0xBFF6FF), 40f); rimSnack(.9f, 14f); eat(dt) { near(it, 16f) }
            }
            Bonus.STAMPEDE -> { walk(dt, m); y = 80f; roll += dt * 120; rain(.42f, 46f); if (beat(dt, .42f)) { buzzes += Buzz.GALLOP; sounds += listOf(Note(150, 90, 40, 45, Wave.NOISE), Note(170, 90, 40, 60, Wave.NOISE), Note(140, 80, 50, 0, Wave.NOISE)) }; if (go) spark(x, 94f, 10, 50f, rgb(0xB48CFF)); eat(dt) { b -> b.y in 68f..94f && (-2..2).any { abs(b.x - x - it * 22) < 13 } } }
            Bonus.CONFETTI -> {
                walk(dt, m); y = 80f; if (go || beats == 0) { beats++; pulse = .5f; buzzes += Buzz.PARTY; sounds += listOf(Note(300, 2400, 160, 0, Wave.NOISE), Note(1200, 1900, 90, 0, Wave.SOFT)) }
                if (pulse > 0) { pulse -= dt; for (d in listOf(-1f, 1f)) repeat(3) { if (sparks.size < 130) sparks += Spark(x + d * 6, y - 16, d * (35 + rnd.nextFloat() * 40), -95 - rnd.nextFloat() * 40, 1.6f, if (rnd.nextBoolean()) rgb(0xFF4FA8) else rgb(0xA8FF3E), 120f) } }
                rain(.3f, 30f, SPRINKLES[rnd.nextInt(3)]); eat(dt) { near(it, 17f) }
            }
            Bonus.ROOFTOP -> {
                roll += dt * 48; x = 46f; if (go) { vy = -92f; sounds += Sfx.jump; buzzes += Buzz.SOFT; spark(x, y + 14, 6, 35f) }; vy += 105 * dt; y += vy * dt; if (y < 24) { y = 24f; vy = max(vy, 0f) }; if (y > 74) { y = 74f; vy = -66f; buzzes += Buzz.TICK; spark(x, 88f, 4, 30f) }
                if (wait <= 0 && time < length - 2.5f) { wait = .75f; bit(122f, 28 + rnd.nextFloat() * 42, -50f) }; eat(dt) { near(it, 17f) }
            }
            Bonus.HERD -> {
                w = if (time < length - 1) 4.2f else w * .9f; a = (a - w * dt + TAU) % TAU; x = 57 + cos(a) * 34; y = 60 + sin(a) * 26; left = sin(a) > 0 == false; moved = true
                if (wait <= 0 && time < length - 2) { wait = .5f; val g = rnd.nextFloat() * TAU; bit(57 + cos(g) * 54, 60 + sin(g) * 44) }
                for ((i, b) in bits.withIndex()) { val tx = 57 + cos(i * 2.4f) * i.coerceAtMost(9) * 1.4f; val ty = 60 + sin(i * 2.4f) * i.coerceAtMost(9) * 1.1f; b.vx = (tx - b.x) * 1.8f + sin(time * 13 + i) * 7; b.vy = (ty - b.y) * 1.8f }
                eat(dt) { false }; if (go) { val l = bits.filter { hypot(it.x - 57, it.y - 60) < 24 }.take(2); if (l.isNotEmpty()) { bits -= l.toSet(); l.forEach { got(it) }; buzzes += Buzz.CHOMP; sounds += Sfx.eat } }; if (beat(dt, 1.5f)) sounds += Animals.of(Species.LACY).voice.take(1)
            }
            Bonus.PRISM -> { walk(dt, m); y = 78f; if (wait <= 0 && time < length - 2) { wait = .4f; bit(16 + rnd.nextFloat() * 82, 6f, 0f, 20f, FEATHERS[rnd.nextInt(FEATHERS.size)]) }; for (b in bits) b.vx = sin(time * 2.4f + b.vy + b.y * .08f) * 22 + m.tilt * 3; if (go) { spark(x, y - 10, 16, 70f, fall = 15f, life = 1.2f); sounds += hum(1500 + rnd.nextInt(6) * 130, 240, Wave.SOFT) }; if (beat(dt, .7f)) sounds += hum(CHIMES[rnd.nextInt(CHIMES.size)], 200, Wave.SOFT); eat(dt) { near(it, 18f) } }
            Bonus.HEIST -> {
                y = 80f; if (time < 1.3f) { x = 57 + time * time * 55; left = false; moved = true } else if (part == 0) { x = -34f; part = 1; prize = anyHat(); sounds += listOf(Note(500, 300, 90, 40), Note(300, 500, 90, 40)); buzzes += Buzz.ROLL }
                else if (part == 1) { x += dt * 62; moved = true; left = false; if (x >= 57) { part = 2; vy = 0f; sounds += Sfx.newBest; buzzes += Buzz.PARTY; spark(57f, 40f, 24, 80f) } }
                else { walk(dt, m); lean += (vx - lean) * dt; if (go) { prize = anyHat(); glow = .35f; spark(x, 40f, 14, 70f); sounds += Sfx.win; buzzes += Buzz.CLACK }; rain(.6f); eat(dt, 2) { abs(it.x - x) < 26 && it.y in 30f..94f } }
            }
            Bonus.ANTENNA -> {
                a = (a + m.tilt * dt * .5f + m.crown * .006f + (if (go) .5f else .35f * dt) + TAU) % TAU; if (beat(dt, .9f)) { sounds += hum(1900, 50, Wave.SOFT, 1500) }; ring = (ring + dt * 60) % 60
                val i = spots.indexOfFirst { val d = abs(it - a) % TAU; min(d, TAU - d) < .2f }; if (i >= 0) { vx += dt; if (vx > .3f) { vx = 0f; val g = spots[i]; bit(57 + cos(g) * 42, 57 + sin(g) * 42, -cos(g) * 60, -sin(g) * 60 + 8); lit = i; glow = .8f; spots[i] = (g + 1.6f + rnd.nextFloat() * 2.6f) % TAU; ringX = 57 + cos(g) * 42; ringY = 57 + sin(g) * 42; buzzes += Buzz.HEART; sounds += Sfx.win } } else vx = 0f
                x = 57f; y = 62f; eat(dt, 2) { near(it, 15f) }
            }
            Bonus.SOUNDCHECK -> {
                walk(dt, m); if (go) { part = (part + 1) % 3; buzzes += Buzz.CLACK }; if (beat(dt, .23f)) { val k = beats % 16; sounds += when (part) { 0 -> hum(BASS[k], 130, Wave.SQUARE); 1 -> if (k % 4 == 0) listOf(Note(170, 60, 90, 0, Wave.SOFT)) else if (k % 4 == 2) listOf(Note(2400, 1500, 60, 0, Wave.NOISE)) else listOf(Note(4000, 3600, 25, 0, Wave.NOISE)); else -> hum(BASS[k] * 4 + (k % 3) * 60, 110, Wave.SOFT) }; if (k % 2 == 0) { hopV = 52f; buzzes += Buzz.TICK }; if (k % 4 == 0 && time < length - 1.5f) bit(24 + rnd.nextFloat() * 66, 6f, 0f, 42f) }
                hopV -= 230 * dt; hop = max(0f, hop + hopV * dt); y = 80 - hop; eat(dt) { near(it, 19f) }
            }
            Bonus.TURBORAIL -> { w = -min(5.5f, 1.2f + time * .8f) - (if (go) .8f else 0f); lap(dt); val r = 27f; x = 57 + cos(a) * r; y = 57 + sin(a) * r; if (beat(dt, .22f)) { buzzes += Buzz.CLACK; sounds += Sfx.clack; spark(57 + cos(a + .5f) * 54, 57 + sin(a + .5f) * 54, 5, 50f, rgb(0xFFE36B)) }; rimSnack(.7f, 14f); for (b in bits) if (hypot(b.x - 57, b.y - 57) > 33) { b.vx = (57 - b.x) * .4f; b.vy = (57 - b.y) * .4f }; eat(dt) { near(it, 17f) } }
            Bonus.PEGASUS -> { walk(dt, m, 34f, 78f); roll += dt * 40; vy += ((if (go) -70f else 0f) / dt.coerceAtLeast(.01f) * dt) + (58 - y) * dt * 5 - vy * dt * 1.5f; vy = vy.coerceIn(-70f, 70f); y = (y + vy * dt + sin(time * 2.6f) * dt * 9).coerceIn(42f, 72f); if (go) { sounds += hum(500, 160, Wave.NOISE, 900); buzzes += Buzz.WING }; if (wait <= 0 && time < length - 2.5f) { wait = .6f; bit(120f, 22 + rnd.nextFloat() * 56, -46f, 0f, STAR) }; eat(dt) { abs(it.x - x) < 18 && abs(it.y - y - 6) < 24 } }
            Bonus.FAIRTILT -> {
                lean += ((m.tilt / 9.8f * 1.5f + m.crown * .05f + sin(time * 1.1f) * .75f).coerceIn(-1.5f, 1.5f) - lean) * dt * 4; val gx = sin(lean) * 170; val gy = cos(lean) * 170; if (go) { vx -= gx * .7f; vy -= gy * .7f; sounds += Sfx.jump }
                vx += gx * dt; vy += gy * dt; vx *= 1 - .5f * dt; vy *= 1 - .5f * dt; x += vx * dt; y += vy * dt; rot += vx * dt / 14; if (rim(41f, .45f)) buzzes += Buzz.SOFT; if (wait <= 0 && time < length - 2) { wait = .85f; bit(57 - sin(lean) * 40, 57 - cos(lean) * 40) }
                for (b in bits) { b.vx = (b.vx + gx * dt * .7f) * (1 - .4f * dt); b.vy = (b.vy + gy * dt * .7f) * (1 - .4f * dt); val dx = b.x - 57; val dy = b.y - 57; val d = hypot(dx, dy); if (d > 47) { b.x = 57 + dx / d * 47; b.y = 57 + dy / d * 47; val v = (b.vx * dx + b.vy * dy) / d; if (v > 0) { b.vx -= 1.5f * v * dx / d; b.vy -= 1.5f * v * dy / d } } }; eat(dt) { near(it, 17f) }
                if (beat(dt, .42f)) sounds += hum(FAIR[beats % FAIR.size], 120, Wave.SOFT)
            }
            Bonus.BLUEBONNET -> {
                if (go) { part = 1 }; vy += 190 * dt; y += vy * dt; if (turnTo < 0) turnTo = 2; val aim = FLOWERS[turnTo] + m.tilt * 2; x += (aim - x) * min(1f, dt * 2.4f); left = aim < x - 1
                if (y > 76 && vy > 0) { y = 76f; vy = if (part == 1) -138f else -104f; part = 0; spark(x, 92f, 12, 60f, rgb(0x6D7CFF), 60f); buzzes += Buzz.SOFT; sounds += hum(400, 120, Wave.SOFT, 900); turnTo = (turnTo + 1 + rnd.nextInt(FLOWERS.size - 1)) % FLOWERS.size }
                if (wait <= 0 && time < length - 2) { wait = .8f; bit(20 + rnd.nextFloat() * 74, 24 + rnd.nextFloat() * 34, sin(time) * 6) }; eat(dt) { near(it, 18f) }
            }
            Bonus.RIVER -> { vx += (m.tilt * 6 + m.crown * .3f + sin(time * .8f) * 7 - vx) * dt * 2; m.drag?.let { vx += (it - x) * dt * 3 }; x = (x + vx * dt).coerceIn(24f, 90f); y = 64 + sin(time * 1.9f) * 2.5f; rot = sin(time * 1.4f) * .12f + vx * .004f; if (go) { vx += if (tap!!.first > x) 26 else -26; spark(x, 74f, 10, 45f, rgb(0xBFF6FF)); sounds += hum(400, 130, Wave.NOISE, 1300); buzzes += Buzz.SWEEP }; if (wait <= 0 && time < length - 3) { wait = 1f; bit(120f, 74 + rnd.nextFloat() * 8, -24f) }; for (b in bits) b.vy = sin(time * 3 + b.vx) * 3; eat(dt) { near(it, 19f) } }
            Bonus.ORBIT -> { val push = m.tilt * .35f + m.crown * .09f; if (abs(push) > .05f) w = (w - push * dt * 9).coerceIn(-4.6f, 4.6f); if (abs(w) < 1.1f) w += (if (w < 0) -1 else 1) * dt * 1.5f; if (go && hop < 3) { hopV = 88f; sounds += Sfx.jump; buzzes += Buzz.SOFT }; lap(dt); if (beat(dt, .32f)) buzzes += Buzz.TICK; rimSnack(.8f, 20f); eat(dt) { near(it, 17f) } }
            Bonus.MACRO -> { walk(dt, m, 38f, 76f); if (!moved) x += (57 + sin(time * .9f) * 14 - x) * dt; y = 60f; rain(.4f, 44f); if (go || beat(dt, .62f)) { glow = if (go) .3f else .14f; buzzes += Buzz.THUD; sounds += listOf(Note(110, 45, 120, 0, Wave.NOISE)); if (go) spark(57f, 104f, 16, 70f, rgb(0xE8D3A2)) }; eat(dt) { near(it, 36f) } }
            Bonus.HATTOWER -> {
                walk(dt, m, 38f, 76f); y = 86f; if (popped < 0 && (go || beat(dt, 2.2f)) && tower.size < 10) { tower += anyHat().also { prize = it }; glow = .25f; leanV += (rnd.nextFloat() - .5f) * .8f; win(x, 30f, chime = false); sounds += hum(500 + tower.size * 90, 80, to = 700 + tower.size * 110) }
                leanV += (lean * (.35f * tower.size) + m.tilt * .12f + sin(time * 2.2f) * .5f - lean * 2.6f - leanV * .8f) * dt; lean += leanV * dt
                if (popped < 0 && (abs(lean) > .62f || tower.size >= 10 && beat(dt, 1.6f))) { popped = 1f; for (i in tower.indices) spark(x + lean * i * 7, 62f - i * 6, 7, 85f); win(x, 40f, 3); buzzes += Buzz.PARTY; sounds += Sfx.newBest; tower.clear(); lean = 0f; leanV = 0f }; if (popped >= 0) popped -= dt
                rain(.7f, 34f); eat(dt) { abs(it.x - x) < 16 && it.y > 58 - tower.size * 6 && it.y < 100 }
            }
            Bonus.MIDNIGHT -> { walk(dt, m); y = 80f; if (part == 0) { part = 1; sounds += listOf(Note(1200, 300, 420, 60, Wave.SOFT), Note(300, 900, 200, 0, Wave.SOFT)); buzzes += Buzz.ROLL }; if (wait <= 0 && time > 1.2f && time < length - 2) { wait = .7f; bit(20 + rnd.nextFloat() * 74, 22 + rnd.nextFloat() * 24, 0f, 9f, if (night) FIREFLY else SUNNY) }; for ((i, b) in bits.withIndex()) { b.vx = sin(time * 1.7f + i * 2) * 16; b.vy = 9 + cos(time * 2.3f + i) * 14 }; if (go) for (b in bits) { b.vx += (x - b.x) * 5; b.vy += (y - b.y) * 5 }; eat(dt) { near(it, 21f) } }
            Bonus.UPSIDEDOWN -> { vx -= m.tilt * dt * 45; vy += 120 * dt; if (go) { vy = -140f; vx += rnd.nextFloat() * 120 - 60; sounds += Sfx.jump }; pace(40f, 190f); x += vx * dt; y += vy * dt; rot = sin(time * 3) * .3f; if (rim(42f, 1.05f)) { lit = ((Math.atan2((y - 57).toDouble(), (x - 57).toDouble()) + TAU) / TAU * 12).toInt() % 12; glow = .3f; buzzes += Buzz.CLACK; sounds += hum(260, 120, Wave.SOFT, 620) }; if (wait <= 0 && time < length - 2) { wait = .75f; bit(24 + rnd.nextFloat() * 66, 24 + rnd.nextFloat() * 60) }; eat(dt) { near(it, 18f) } }
            Bonus.DOWNPOUR -> {
                rain(.17f, 58f); for (b in bits) { b.vy += 90 * dt; if (b.y > 92 && b.vy > 0) { b.y = 92f; b.vy *= -.62f; b.vx = rnd.nextFloat() * 40 - 20 } }; val near = bits.filter { it.y > 40 }.minByOrNull { abs(it.x - x) }; val steer = m.tilt != 0f || m.crown != 0f || m.drag != null
                walk(dt, m, 14f, 100f); if (!steer && near != null) { val d = near.x - x; x += d.coerceIn(-75 * dt, 75 * dt); moved = abs(d) > 3; if (moved) left = d < 0 }; y = 82f; if (go) { vy = -80f; sounds += Sfx.jump }; hop = max(0f, hop - vy * dt); vy += 260 * dt; if (hop == 0f) vy = 0f; y -= hop; if (beat(dt, .5f)) sounds += Sfx.eat; eat(dt) { near(it, 17f) }
            }
            Bonus.KAZOO -> {
                walk(dt, m); flip = max(0f, flip - dt * 1.3f); rot = flip * TAU; y = 80 - sin(flip * PI.toFloat()) * 26; val hz = 300f * 2f.pow((m.tilt / 7f).coerceIn(-1.2f, 1.2f)) * if (go) 2f else 1f
                if (go || beat(dt, .42f)) { val n = hz.toInt(); sounds += listOf(Note(n, (n * 1.25f).toInt(), 90, 0, Wave.SQUARE, .09f), Note((n * 1.25f).toInt(), n, 80, 0, Wave.SQUARE, .09f)); pops += Pop(HONKS[rnd.nextInt(HONKS.size)], (x + rnd.nextInt(-24, 25)).coerceIn(30f, 84f), 52f - rnd.nextInt(14), .7f, true); buzzes += Buzz.TICK; if (go) win(x, 44f, chime = false); high = if (hz > 430) high + 1 else 0; if (high >= 3) { high = 0; flip = 1f; win(x, 40f, 3); buzzes += Buzz.PARTY; spark(x, 60f, 18, 80f) } }
            }
            Bonus.SNOOZE -> if (popped >= 0) { popped += dt; y = min(80f, y + 90 * dt); if (popped > 1.4f) end() } else {
                vx += m.tilt * dt * 9; pace(9f, 26f); x += vx * dt; y += vy * dt; rot = sin(time * .9f) * .25f; rim(31f); if (beat(dt, 1.6f)) sounds += listOf(Note(160, 110, 320, 0, Wave.SOFT, .05f)); if (wait <= 0 && time < length - 3) { wait = 1.6f; bit(20 + rnd.nextFloat() * 74, 4f, 0f, 14f, DREAM) }; eat(dt) { near(it, 26f) }
                if (go && time > .8f || time > length - 1.5f) { popped = 0f; spark(x, y, 30, 95f, rgb(0xE6C8FF), 40f); buzzes += Buzz.PARTY; sounds += listOf(Note(900, 2600, 50, 30, Wave.NOISE)) + Animals.of(p.species).voice }
            }
            Bonus.CATAPULT -> catapult(dt, m, go)
            Bonus.HATTOSS -> {
                walk(dt, m); y = 80f; val land = if (far) 99f else 4.4f; if (part == 0) { part = 1; sounds += hum(400, 260, Wave.NOISE, 1500); buzzes += Buzz.WING }; if (far && part == 1 && time > 1.4f) { part = 3; prize = anyHat(); sounds += Sfx.zoom; buzzes += Buzz.ROLL }
                if (part == 1 && time > land) { part = 2; prize = anyHat(); spark(x, 48f, 26, 85f); buzzes += Buzz.PARTY; sounds += Sfx.newBest; win(x, 40f, 3) }
                if (go && part == 2) { prize = anyHat(); spark(x, 48f, 14, 70f); sounds += Sfx.win }; if (time > 4.5f) { rain(.6f); eat(dt) { near(it, 18f) } }
            }
            Bonus.SHADOW -> { walk(dt, m, 30f, 84f); ringX += (x - ringX) * min(1f, dt * 6); if (go && hop == 0f) { hopV = 88f; sounds += Sfx.jump; buzzes += Buzz.SOFT }; hopV -= 200 * dt; hop = max(0f, hop + hopV * dt); if (hop == 0f) hopV = 0f; y = 80 - hop; rain(.55f, 40f); val s = shadeAt(); eat(dt, 1) { b -> near(b, 17f) || hypot(b.x - s, b.y - y) < 17 } }
        }
    }
    private fun shadeAt() = 114 - ringX
    /** On the device that started it the pal is flung off the top and drops back in later. On the other one it lands, bounces about and leaves the same way. */
    private fun catapult(dt: Float, m: Moves, go: Boolean) {
        val at = if (far) 2.4f else 4.6f; val out = if (far) length - 2.4f else length
        when {
            time < at -> { x = 57f; if (!far && time < 1.5f) { y = 70 + time * 13; moved = false } else if (!far && part == 0) { part = 1; sounds += Sfx.zoom; buzzes += Buzz.PARTY; spark(57f, 80f, 30, 95f) }; if (part == 1) y -= dt * 230; if (far) y = -40f; vy = 0f; if (y < -40) y = -40f }
            time > out -> { y -= dt * 230; rot = 0f }
            else -> { if (part < 2) { part = 2; y = -30f; vx = 40f; vy = 60f; sounds += hum(1500, 420, Wave.SOFT, 300) }; vx += m.tilt * dt * 30; vy += 240 * dt; if (go && y > 40) { vy = -140f; sounds += Sfx.jump }; x += vx * dt; y += vy * dt; rot += vx * dt / 16
                if (y > 80 && vy > 0) { y = 80f; vy *= -.78f; if (-vy > 20) { win(x, 60f, chime = false); buzzes += Buzz.THUD; sounds += hum(200, 130, Wave.SOFT, 480); spark(x, 94f, 10, 60f) } else rot *= .8f }; if (x < 24 || x > 90) { vx = -vx; x = x.coerceIn(24f, 90f) } }
        }
    }

    // ---- what the scenery needs to know ----
    /** What the clock shows when it began, so the sky can turn over and back. */
    private var night = false
    /** The hour to draw the sky at. Only the look changes. Bedtime goes by the real clock. */
    fun hour(real: Float): Float { if (kind != Bonus.MIDNIGHT) return real; night = Scenes.dark(real) <= .5f; return if (time < .6f || time > length - .4f) real else if (night) 23f else 12f }

    // ---- drawing ----
    private fun look(t: Float, run: Boolean = false, mood: Mood = Mood.HAPPY, fast: Boolean = false, bare: Boolean = false, old: Stage = Stage.KID) = Pose(t, mood, old, p.seenPath, run = run || fast, zone = p.zone, hat = if (bare) null else hat, fit = if (bare) Hat.OWN else fit, gallop = fast)
    private val side = Animals.of(p.species).sideways
    /** Draws a picture turned and scaled about its own point (ax, ay). `see` under 1 lets the background through. */
    private fun stamp(o: Px, s: Px, cx: Float, cy: Float, turn: Float = 0f, size: Float = 1f, ax: Float = s.w / 2f, ay: Float = s.h / 2f, flipX: Boolean = false, tint: Int = 0, dye: Float = 0f, see: Float = 1f) {
        val r = hypot(max(ax, s.w - ax), max(ay, s.h - ay)) * size; val co = cos(turn) / size; val si = sin(turn) / size
        for (j in max(0, (cy - r).toInt())..min(o.h - 1, (cy + r).toInt())) for (i in max(0, (cx - r).toInt())..min(o.w - 1, (cx + r).toInt())) {
            val dx = i - cx; val dy = j - cy; val u = (dx * co + dy * si).let { if (flipX) -it else it } + ax; val v = dy * co - dx * si + ay; if (u < 0 || v < 0) continue; val c = s.g(u.toInt(), v.toInt()); if (c == 0) continue
            val k = if (dye > 0) mix(c, tint, dye) else c; o.a[j * o.w + i] = if (see >= 1f) k else mix(o.a[j * o.w + i], k, see)
        }
    }
    private fun pal(o: Px, c: Critters, q: Pose, cx: Float, cy: Float, turn: Float = 0f, size: Float = 1f, flipX: Boolean = false, tint: Int = 0, dye: Float = 0f, see: Float = 1f) = stamp(o, c.draw(p.species, q), cx, cy, turn, size, Brush.FX, Brush.FY - 14, flipX && side, tint, dye, see)
    private fun stand(o: Px, c: Critters, q: Pose) = c.put(o, p.species, q, x, (y + 14).toInt(), left && side, shadow = 95)
    private fun loot(o: Px) { for (b in bits) if (b.seen > 0) o.blit(b.pic, b.x.toInt() - b.pic.w / 2, b.y.toInt() - b.pic.h / 2) }
    private fun fizz(o: Px) { for (s in sparks) { val i = s.x.toInt(); val j = s.y.toInt(); o.p(i, j, s.c); if (s.life > .25f) { o.p(i + 1, j, s.c); o.p(i, j + 1, s.c) } } }
    private fun hoop(o: Px, cx: Float, cy: Float, r: Float, c: Int, see: Float = 1f) { if (r < 1) return; val n = (r * 7).toInt(); for (i in 0 until n) { val g = i * TAU / n; o.shadeAt((cx + cos(g) * r).toInt(), (cy + sin(g) * r).toInt(), c, see) } }
    private fun big(o: Px, h: Hat, cx: Float, base: Float, wide: Float, turn: Float = 0f) { val s = hats(h) ?: DISCO; val k = wide / s.w; stamp(o, s, cx, base, turn, k, s.w / 2f, s.h * .92f, h.turn) }
    /** Slides the whole picture, as if the ground shook. */
    private fun shake(o: Px, dx: Int, dy: Int) { if (dx == 0 && dy == 0) return; val s = o.a.copyOf(); for (j in 0 until o.h) for (i in 0 until o.w) o.a[j * o.w + i] = s[(j + dy).coerceIn(0, o.h - 1) * o.w + (i + dx).coerceIn(0, o.w - 1)] }
    /** Turns every colour round the wheel. `k` goes from 0 to 3 and then starts again. */
    private fun prism(o: Px, k: Float) {
        val i = k.toInt() % 3; val f = ((k - k.toInt()) * 256).toInt()
        for (j in o.a.indices) { val c = o.a[j]; val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val x0 = if (i == 0) r else if (i == 1) g else b; val x1 = if (i == 0) g else if (i == 1) b else r; val x2 = if (i == 0) b else if (i == 1) r else g
            o.a[j] = (255 shl 24) or ((x0 * (256 - f) + x1 * f shr 8) shl 16) or ((x1 * (256 - f) + x2 * f shr 8) shl 8) or (x2 * (256 - f) + x0 * f shr 8) }
    }

    override fun draw(o: Px, c: Critters, t: Float) {
        when (kind) {
            Bonus.PINBALL -> { o.shade(rgb(0x120824), .55f); for ((i, b) in BUMPERS.withIndex()) { val on = lit == i && glow > 0; val k = rgb(NEON[i]); o.ell(b.first, b.second, 8f, 8f, INK); o.ell(b.first, b.second, 7f, 7f, if (on) WHITE else k); o.ell(b.first, b.second, 4f, 4f, if (on) k else mix(k, INK, .5f)) }; for (i in 1..4) hoop(o, x - vx * .02f * i, y - vy * .02f * i, 13f - i * 2, rgb(0xFF3DC8), .7f - i * .14f); o.ell(x, y, 15f, 15f, rgb(0xFF3DC8)); o.ell(x, y, 13.4f, 13.4f, rgb(0x4A0F46)); pal(o, c, look(t, bare = true), x, y, rot, .62f); hoop(o, x, y, 14.6f, WHITE, .6f); fizz(o) }
            Bonus.MAGNET -> { val y0 = y - 16; for (r in 0..2) hoop(o, x, y0, 12 + (r * 16 + 48 - time * 30 % 48) % 48, rgb(0x35E0FF), .5f); stand(o, c, look(t, moved)); for (b in bits) if (hypot(b.x - x, b.y - y0) < 46) bolt(o, x + if (b.x < x) -10 else 10, y0 - 4, b.x, b.y, t); bolt(o, x - 13, y0 - 6, x + 13, y0 - 6, t); loot(o); fizz(o) }
            Bonus.SONAR -> { o.shade(rgb(0x040A12), .84f); val g = rgb(0x39FF88); for (i in 0..5) { val yy = 84 + i * i * 1.3f; o.line(0f, yy, 113f, yy, mix(rgb(0x04140C), g, .3f + (beats % 2) * .15f)) }; for (i in -6..6) o.line(57f + i * 7, 84f, 57f + i * 24, 114f, mix(rgb(0x04140C), g, .35f)); for (i in 0..2) hoop(o, ringX, ringY, ring - i * 3, g, .9f - i * .3f); for (b in bits) if (b.seen > 0) hoop(o, b.x, b.y, 9f, g, b.seen); loot(o); pal(o, c, look(t, true), x, y, flipX = left, tint = g, dye = if (pulse < .12f) .35f else 0f); fizz(o) }
            Bonus.SKIDMARK -> { for (i in 0..70) { val g = a + i * .05f; val k = 1 - i / 70f; for (r in listOf(52f, 48f)) o.shadeAt((57 + cos(g) * r).toInt(), (57 + sin(g) * r).toInt(), rgb(if (i % 4 < 2) 0xFF7A1A else 0xFFD54A), k) }; loot(o); fizz(o); for (i in 3 downTo 1) pal(o, c, look(t, fast = true), 57 + cos(a + i * .16f) * LAP, 57 + sin(a + i * .16f) * LAP, rot + i * .16f, .8f, tint = rgb(0xFF9A3C), dye = .6f, see = .5f - i * .1f); pal(o, c, look(t, fast = true), x, y, rot, .8f) }
            Bonus.SLIDE -> { for (j in 0 until 114) for (i in 0 until 114) { val dx = i - 56.5f; val dy = j - 56.5f; val d = dx * dx + dy * dy; if (d < 1500) continue; val g = kotlin.math.atan2(dy, dx); val e = 43.5f + sin(g * 7 + t * 5) * 2.4f - max(0f, 6 - abs(angle(g, a)) * 9); val r = hypot(dx, dy); if (r > e) o.a[j * 114 + i] = if (r < e + 1.6f) WHITE else if ((g * 20 + t * 9 + r).toInt() % 7 == 0) rgb(0x9CF5FF) else rgb(0x18B8DC) }; loot(o); pal(o, c, look(t, fast = true), x, y, rot, .85f, flipX = left); fizz(o) }
            Bonus.STAMPEDE -> { for (i in 0 until 12) { val dx = 114 - (roll * (1 + i % 3 * .3f) + i * 37) % 130; o.rect(dx.toInt(), 91 + i * 5 % 14, 6, 1, rgb(0xC9A8FF)) }; loot(o); val s = look(t, fast = true); for (i in listOf(-2, 2, -1, 1)) pal(o, c, s, x + i * 22, y + abs(i) * -2f, tint = rgb(0x9A5CFF), dye = .75f, see = .62f - abs(i) * .12f); stand(o, c, s); fizz(o) }
            Bonus.CONFETTI -> { for (i in 0 until 150) { if (i / 150f > time) continue; val g = i * 2.399f; val r = 50 + i % 7; o.rect((57 + cos(g) * r).toInt(), (57 + sin(g) * r).toInt(), 2, 2, rgb(if (i % 2 == 0) 0xFF4FA8 else 0xA8FF3E)) }; loot(o); stand(o, c, look(t, moved)); fizz(o) }
            Bonus.ROOFTOP -> { for (i in 0..5) { val bx = ((i * 26 - roll) % 156 + 156) % 156 - 30; val k = rgb(NEON[i % NEON.size]); val hgt = 88 + (i * 7) % 4; o.rect(bx.toInt(), hgt, 23, 30, rgb(0x1A1036)); o.rect(bx.toInt(), hgt, 23, 2, k); for (j in 0..2) o.rect(bx.toInt() + 3 + j * 7, hgt + 6, 4, 4, mix(k, INK, .35f)); if (i % 2 == 0) { o.line(bx + 18, hgt.toFloat(), bx + 18, hgt - 8f, k); o.line(bx + 14, hgt - 7f, bx + 22, hgt - 7f, k) } }; loot(o); pal(o, c, look(t, fast = vy < 0), x, y, (vy / 420).coerceIn(-.3f, .3f)); fizz(o) }
            Bonus.HERD -> { for (i in 1..26) { val g = a + i * .07f; o.shadeAt((57 + cos(g) * 34).toInt(), (72 + sin(g) * 26).toInt(), rgb(0x7CD8FF), 1 - i / 26f) }; if (sin(a) < 0) pal(o, c, look(t, fast = true), x, y, size = .75f, flipX = left); loot(o); if (sin(a) >= 0) pal(o, c, look(t, fast = true), x, y, size = .75f, flipX = left); fizz(o) }
            Bonus.PRISM -> { stand(o, c, look(t, moved)); prism(o, time * .55f % 3); loot(o); fizz(o) }
            Bonus.HEIST -> { loot(o); if (part > 0 || time < 1.3f) stand(o, c, look(t, moved, bare = true)); if (part > 0) big(o, prize, x + sin(time * 5) * 2, 62 - abs(sin(time * 5)) * 5 - max(0f, glow) * 30, 58f, sin(time * 5) * .12f); fizz(o) }
            Bonus.ANTENNA -> {
                o.shade(rgb(0x061018), .6f); for (i in 0 until 114 * 114) { val dx = i % 114 - 56.5f; val dy = i / 114 - 56.5f; if (abs(angle(kotlin.math.atan2(dy, dx), a)) < .22f) o.a[i] = mix(o.a[i], rgb(0xFFF08A), .35f) }
                for (i in 0..2) hoop(o, 57f, 46f, (ring + i * 20) % 60, rgb(0x5BFFC8), .6f); for ((i, g) in spots.withIndex()) if (sin(time * 5 + i) > .75f) o.ell(57 + cos(g) * 44, 57 + sin(g) * 44, 1.4f, 1.4f, rgb(0x5BFFC8)); if (glow > 0) landmark(o, ringX, ringY, lit); loot(o); pal(o, c, look(t), x, y); for (d in listOf(-1, 1)) bolt(o, 57f + d * 5, 44f, 57f + d * 12, 32f, t + d); fizz(o)
            }
            Bonus.SOUNDCHECK -> { o.shade(rgb(0x1A0A22), .4f); for (i in 0 until 40) { val g = i * TAU / 40; val hgt = 4 + abs(sin(i * 1.7f + beats * 2.1f + part)) * 11 * (1 - pulse / .23f * .5f); val k = rgb(NEON[(i / 4 + part * 2) % NEON.size]); o.line(57 + cos(g) * 55, 57 + sin(g) * 55, 57 + cos(g) * (55 - hgt), 57 + sin(g) * (55 - hgt), k, 2.6f) }; loot(o); stand(o, c, look(t, mood = if (part == 1) Mood.WILD else Mood.HAPPY)); fizz(o) }
            Bonus.TURBORAIL -> { hoop(o, 57f, 57f, 54.5f, rgb(0x5A6070)); hoop(o, 57f, 57f, 53.5f, rgb(0xC9CED6)); for (i in 0..4) { val g = a + (i - 2) * .44f; stamp(o, CAR, 57 + cos(g) * 47, 57 + sin(g) * 47, g - BOTTOM) }; loot(o); pal(o, c, look(t), x, y, rot, .8f); fizz(o) }
            Bonus.PEGASUS -> { o.shade(rgb(0x140A30), .3f); for (i in 0..7) { val bx = ((i * 19 - roll) % 152 + 152) % 152 - 20; val hgt = 14 + i * 37 % 17; o.rect(bx.toInt(), 114 - hgt, 14, hgt, rgb(0x241848)); for (j in 0 until hgt / 5) o.rect(bx.toInt() + 3 + j % 2 * 5, 117 - hgt + j * 5, 2, 2, rgb(0xFFD54A)) }; loot(o); pal(o, c, look(t, true), x, y + 21, sin(time * 3) * .16f, .85f, left); horse(o, x, y - 10, t); fizz(o) }
            Bonus.FAIRTILT -> { o.shade(rgb(0x1A0A2C), .45f); for (i in 0..11) { val g = i * TAU / 12 + time * .5f + lean; o.line(57f, 57f, 57 + cos(g) * 46, 57 + sin(g) * 46, rgb(0x6A5A9A)); o.ell(57 + cos(g) * 47, 57 + sin(g) * 47, 3.4f, 3.4f, rgb(NEON[i % NEON.size])) }; hoop(o, 57f, 57f, 46f, rgb(0xFFD54A)); hoop(o, 57f, 57f, 28f, rgb(0xFF4FA8), .7f); loot(o); pal(o, c, look(t, bare = true), x, y, rot, .8f); fizz(o) }
            Bonus.BLUEBONNET -> { for (i in 0 until 26) flower(o, 4f + i * 4.3f, 100f + i * 7 % 12, .5f, t); for ((i, f) in FLOWERS.withIndex()) flower(o, f, 97f, if (abs(f - x) < 7 && y > 66) .8f else 1.25f, t + i); loot(o); pal(o, c, look(t, fast = vy < 0), x, y, flipX = left); fizz(o) }
            Bonus.RIVER -> { val top = 74; for (j in top - 3 until 114) for (i in 0 until 114) { val e = top + sin(i * .14f + t * 2) * 1.8f; if (j < e) continue; o.a[j * 114 + i] = if (j < e + 1.4f) rgb(0xD8FFFA) else if ((i + (t * 14).toInt() + j * 5) % 29 < 4) rgb(0x7CF5E4) else mix(rgb(0x18C8B8), rgb(0x0B4A66), (j - top) / 44f) }; loot(o); val pink = rgb(0xFF4FA8); o.ell(x, y + 11, 21f, 7f, mix(pink, INK, .3f)); pal(o, c, look(t, mood = Mood.HAPPY), x, y - 2, rot); o.ell(x, y + 13, 21f, 6f, pink, above = y + 12); for (i in -3..3) o.rect((x + i * 6).toInt(), (y + 14).toInt(), 2, 3, WHITE); fizz(o) }
            Bonus.ORBIT -> { hoop(o, 57f, 57f, 55f, rgb(0x35E0FF)); for (i in 0 until 24) { val g = i * TAU / 24; o.p((57 + cos(g) * 53).toInt(), (57 + sin(g) * 53).toInt(), WHITE) }; loot(o); pal(o, c, look(t, true), x, y, rot, .85f, left); fizz(o) }
            Bonus.MACRO -> { loot(o); val k = min(1f, time * 1.2f) * min(1f, (length - time) * 1.6f + .3f); pal(o, c, look(t, moved, old = Stage.TEEN), x, y + 14 - k * 4, size = 1f + k * 1.25f, flipX = left); fizz(o); if (glow > 0) shake(o, if ((glow * 60).toInt() % 2 == 0) 1 else -1, (glow * 9).toInt()) }
            Bonus.HATTOWER -> { loot(o); stand(o, c, look(t, moved, bare = true)); var hx = x; var hy = y - 13; for ((i, h) in tower.withIndex()) { val g = lean * (i + 1) / 5f; big(o, h, hx, hy - if (i == tower.size - 1) max(0f, glow) * 40 else 0f, 26f, g); hx += sin(g) * 9; hy -= cos(g) * 7 }; fizz(o) }
            Bonus.MIDNIGHT -> { if (night && time > .6f) for (b in bits) o.ell(b.x, b.y, 5f, 5f, mix(o.g(b.x.toInt(), b.y.toInt()), rgb(0xD8FF5A), .35f)); loot(o); stand(o, c, look(t, moved)); fizz(o); if (time < 1.2f) { val e = if (time < .6f) time / .6f * 114 else 114f; val s = if (time < .6f) 0f else (time - .6f) / .6f * 114; for (j in s.toInt() until e.toInt().coerceAtMost(114)) for (i in 0 until 114) o.a[j * 114 + i] = rgb(if (night) 0x1A1450 else 0xFFC93C); if (time < .6f) o.ell(57f, e - 16, 11f, 11f, rgb(if (night) 0xF4F0D8 else 0xFFF3B0)); if (night && time < .6f) o.ell(62f, e - 19, 10f, 10f, rgb(0x1A1450)) } }
            Bonus.UPSIDEDOWN -> { for (i in 0 until 12) { val g = (i + .5f) * TAU / 12; val on = lit == i && glow > 0; o.ell(57 + cos(g) * 50, 57 + sin(g) * 50, if (on) 8f else 6f, if (on) 8f else 6f, if (on) WHITE else rgb(NEON[i % NEON.size])) }; loot(o); pal(o, c, look(t), x, y, rot, .85f); fizz(o); o.a.reverse() }
            Bonus.DOWNPOUR -> { for (i in 0..5) { val cx = 8f + i * 20 + sin(t + i) * 3; o.ell(cx, 14f, 14f, 9f, rgb(if (i % 2 == 0) 0x6B3FA8 else 0x8A4FD0)); o.ell(cx, 21f, 10f, 2f, rgb(NEON[i % NEON.size])) }; loot(o); stand(o, c, look(t, moved)); fizz(o) }
            Bonus.KAZOO -> { for (i in 0..2) { val g = (t * 1.6f + i / 3f) % 1f; hoop(o, x, y - 14, 10 + g * 34, rgb(NEON[i]), 1 - g) }; if (flip > 0) pal(o, c, look(t), x, y, -rot) else stand(o, c, look(t, true)); fizz(o) }
            Bonus.SNOOZE -> { loot(o); if (popped < 0) { val r = 25f + sin(time * 2.2f) * 1.2f; for (j in -26..26) for (i in -26..26) if (i * i + j * j < r * r) o.shadeAt((x + i).toInt(), (y + j).toInt(), rgb(0xC8A8FF), .28f); pal(o, c, look(t, mood = Mood.SLEEP), x, y + 2, rot, .82f); for (i in 0 until 90) { val g = i * TAU / 90; o.p((x + cos(g) * r).toInt(), (y + sin(g) * r).toInt(), rgb(NEON[((g + time) * 1.2f).toInt() % NEON.size])) }; o.ell(x - 11, y - 13, 4f, 2.6f, WHITE); Scenes.zzz(o, (x + 10).toInt(), (y - 14).toInt(), t) } else pal(o, c, look(t), x, y); fizz(o) }
            Bonus.CATAPULT -> { val sling = !far && time < 2.4f; if (sling) { val wood = rgb(0x8E5A34); o.line(57f, 112f, 57f, 92f, wood, 5f); o.line(57f, 92f, 34f, 66f, wood, 4f); o.line(57f, 92f, 80f, 66f, wood, 4f) }; val low = if (time < 1.5f) y + 8 else 66 + sin(time * 40) * 3; if (sling) o.line(80f, 66f, 57f, low, rgb(0xFF4FA8), 3f); if (y > -36) pal(o, c, look(t, fast = part == 1), x, y, rot); if (sling) o.line(34f, 66f, 57f, low, rgb(0xFF4FA8), 3f); if (y < -20 && time > 2.2f) { val k = rgb(0xFFD54A); val b = sin(t * 7) * 2; o.poly(k, 57f, 14 + b, 64f, 22 + b, 50f, 22 + b) }; fizz(o) }
            Bonus.HATTOSS -> { loot(o); stand(o, c, look(t, moved, bare = part == 2 || part == 1 && !far)); val own = if (fit.res.isEmpty()) Hat.CAP else fit; if (!far && part == 1) { if (time < 1.4f) big(o, own, x + time * 8, 62 - time * time * 60, 24 + time * 18, time * 9) else if (time > 3.6f) big(o, own, x + (4.4f - time) * 40, 62 - (4.4f - time) * 90, 30f, time * 9) }; if (part == 2) big(o, prize, x, 65f, 32f, sin(time * 4) * .08f); if (part == 3 && time < 4.2f) { val k = (time - 1.4f) / 2.8f; big(o, prize, -40 + k * 194, 90 - sin(k * PI.toFloat()) * 34, 78f, time * 5) }; fizz(o) }
            Bonus.SHADOW -> { val v = rgb(0x8A3DFF); val s = shadeAt(); loot(o); val away = min(1f, time / 1.2f); val q = look(t, moved || hop > 0); for (i in 0..1) pal(o, c, q, x + (s - x) * away - i * 2, y - i, flipX = !left, tint = v, dye = .92f, see = .75f - i * .3f); stand(o, c, if (far) look(t, moved) else q); if (abs(s - x) > 24) bolt(o, x + 10 * (if (s > x) 1 else -1), y, s, y, t); fizz(o) }
        }
    }
    private fun angle(g: Float, h: Float): Float { var d = (g - h) % TAU; if (d > PI) d -= TAU; if (d < -PI) d += TAU; return d }
    private fun bolt(o: Px, x0: Float, y0: Float, x1: Float, y1: Float, t: Float) { var px = x0; var py = y0; val f = (t * 18).toInt(); for (i in 1..6) { val k = i / 6f; val j = if (i == 6) 0f else ((f * 31 + i * 17) % 9 - 4).toFloat(); val nx = x0 + (x1 - x0) * k + j; val ny = y0 + (y1 - y0) * k - j; o.line(px, py, nx, ny, if (i % 2 == 0) rgb(0x9CF5FF) else rgb(0x35E0FF)); px = nx; py = ny } }
    private fun flower(o: Px, fx: Float, base: Float, k: Float, t: Float) { val sx = fx + sin(t * 2 + fx) * k; o.line(fx, base + 10 * k, sx, base - 4 * k, rgb(0x3E8A4A), 1.6f * k); for (r in 0..4) { val wide = (1 + r) * 1.2f * k; val yy = base - 14 * k + r * 3 * k; o.ell(sx - wide * .6f, yy, wide * .8f, 1.7f * k, rgb(0x3D52F0)); o.ell(sx + wide * .6f, yy, wide * .8f, 1.7f * k, rgb(0x6D7CFF)); o.p(sx.toInt(), yy.toInt(), WHITE) }; o.ell(sx, base - 16 * k, 1.4f * k, 1.6f * k, WHITE) }
    /** A flying horse in red neon, wings beating. */
    private fun horse(o: Px, cx: Float, cy: Float, t: Float) {
        val r = rgb(0xFF2E3C); val l = rgb(0xFF8A7A); val f = sin(t * 9) * 9
        o.poly(mix(r, INK, .35f), cx - 2, cy - 2, cx - 20, cy - 13 - f, cx - 27, cy - 9 - f * 1.3f, cx - 9, cy + 3); o.ell(cx, cy + 2, 13f, 5.5f, r); o.line(cx + 10, cy, cx + 17, cy - 9, r, 6f, 4f); o.ell(cx + 20, cy - 10, 4.6f, 2.8f, r); o.poly(r, cx + 16, cy - 12, cx + 17, cy - 16, cx + 19, cy - 12)
        for ((i, lx) in listOf(-9f, -5f, 6f, 10f).withIndex()) { val s = sin(t * 8 + i * 1.6f) * 4; o.line(cx + lx, cy + 5, cx + lx + s, cy + 13, r, 2f) }; o.line(cx - 12, cy, cx - 21, cy + 5 + f * .2f, l, 3f, 1f); for (i in 0..3) o.line(cx + 9 + i * 2, cy - 4 - i * 2, cx + 5 + i * 2, cy - 6 - i * 2, l)
        o.poly(l, cx + 4, cy - 2, cx - 9, cy - 17 - f, cx - 17, cy - 16 - f * 1.4f, cx - 6, cy + 3); o.p((cx + 20).toInt(), (cy - 11).toInt(), WHITE)
    }
    /** Something to find on the dial: a tower with a ball on top, a big wheel, or a bridge. */
    private fun landmark(o: Px, cx: Float, cy: Float, i: Int) { val k = rgb(NEON[(i + 1).mod(NEON.size)]); when (i.mod(3)) { 0 -> { o.line(cx, cy + 9, cx, cy - 4, k, 2f); o.ell(cx, cy - 6, 4.5f, 4.5f, k) }; 1 -> { hoop(o, cx, cy, 8f, k); for (j in 0..5) { val g = j * TAU / 6 + time; o.line(cx, cy, cx + cos(g) * 8, cy + sin(g) * 8, k) } }; else -> { for (j in -8..8) o.p((cx + j).toInt(), (cy + 5 - 11 * cos(j * .19f)).toInt(), k); o.line(cx - 10, cy + 6, cx + 10, cy + 6, k, 2f); for (j in -2..2) o.line(cx + j * 3, cy + 5, cx + j * 3, cy - 3 + abs(j) * 2, k) } } }

    /** Plays along, for the tests and for pictures. */
    override fun bot(m: Moves) {
        val b = bits.filter { it.y < y + 10 }.maxByOrNull { it.y }; m.tilt = if (b == null) 0f else ((b.x - x) * .5f).coerceIn(-6f, 6f)
        if (kind != Bonus.SNOOZE && (time * 30).toInt() % 36 == 0) m.taps += (30f + (time * 47) % 54) to 40f
    }

    companion object {
        private const val TAU = 6.2831855f; private const val BOTTOM = 1.5707964f; private const val LAP = 37f
        private val NEON = intArrayOf(0xFF3DC8, 0x35E0FF, 0xA8FF3E, 0xFFD54A, 0xFF7A1A, 0x9A5CFF)
        private val FIRE = intArrayOf(0xFF5A1A, 0xFFA02E, 0xFFE36B)
        private val BUMPERS = listOf(57f to 30f, 34f to 68f, 80f to 68f)
        private val FLOWERS = floatArrayOf(24f, 46f, 68f, 90f)
        private val DRUMS = listOf(listOf(Note(2600, 1400, 55, 0, Wave.NOISE)), listOf(Note(700, 500, 70, 0, Wave.SOFT)), listOf(Note(1300, 1320, 80, 0, Wave.SQUARE)), listOf(Note(4200, 3900, 30, 0, Wave.NOISE)))
        private val BASS = intArrayOf(98, 98, 147, 98, 117, 117, 175, 147, 98, 98, 147, 196, 175, 147, 117, 110)
        private val FAIR = intArrayOf(523, 659, 784, 659, 587, 698, 880, 698)
        private val CHIMES = intArrayOf(1047, 1319, 1568, 1760, 2093)
        private val HONKS = listOf("HONK", "BZZT", "WEEE", "TOOT", "BRAP")
        private val SPRINKLES = listOf(0xFF4FA8, 0xA8FF3E, 0x35E0FF).map { k -> Px(6, 5).apply { line(1f, 3f, 4f, 1f, rgb(k), 2f); outline(INK) } }
        private val FEATHERS = NEON.map { k -> Px(13, 13).apply { poly(rgb(k), 2f, 10f, 1f, 6f, 5f, 2f, 11f, 1f, 10f, 7f, 6f, 11f); line(0f, 12f, 9f, 3f, WHITE); outline(INK) } }
        private val STAR = Px(11, 11).apply { poly(rgb(0xFFD54A), 5f, 0f, 6.5f, 3.5f, 10f, 4f, 7.5f, 6.5f, 8.5f, 10f, 5f, 8f, 1.5f, 10f, 2.5f, 6.5f, 0f, 4f, 3.5f, 3.5f); p(5, 4, WHITE); p(4, 5, WHITE) }
        private val FIREFLY = Px(5, 5).apply { ell(2f, 2f, 2f, 2f, rgb(0xD8FF5A)); p(2, 2, WHITE) }
        private val SUNNY = Px(9, 9).apply { for (i in 0..3) { val g = i * .785f; line(4 - cos(g) * 4, 4 - sin(g) * 4, 4 + cos(g) * 4, 4 + sin(g) * 4, rgb(0xFF9A3C)) }; ell(4f, 4f, 2.6f, 2.6f, rgb(0xFFE36B)) }
        private val DREAM = Px(9, 9).apply { ell(4f, 4f, 4f, 4f, rgb(0xFFF3B0)); ell(6f, 3f, 3.4f, 3.4f, 0) }
        /** Stands in for a hat when there is no picture: a mirror ball. */
        private val DISCO = Px(24, 24).apply { ell(11.5f, 11.5f, 11f, 11f, rgb(0xB9C4E8)); for (j in 0 until 24) for (i in 0 until 24) if (g(i, j) != 0) { if (i % 4 == 0 || j % 4 == 0) p(i, j, rgb(0x5A6390)) else if ((i / 4 + j / 4) % 3 == 0) p(i, j, rgb(NEON[(i / 4 + j) % NEON.size])) } }
        /** One car, its wheels to the edge of the glass. No line's colours or badge: it belongs to nobody. */
        private val CAR = Px(19, 13).apply { rect(1, 0, 17, 10, rgb(0xFFD54A)); rect(0, 2, 19, 7, rgb(0xFFD54A)); for (i in 0..2) rect(2 + i * 6, 2, 4, 3, rgb(0x1A3A5A)); rect(0, 7, 19, 1, rgb(0xFF7A1A)); rect(3, 10, 3, 3, INK); rect(13, 10, 3, 3, INK) }
    }
}
