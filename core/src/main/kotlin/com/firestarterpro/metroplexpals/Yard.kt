package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/** How a pal looks right now: what it needs decides its mood. */
fun Engine.mood(p: Pet, now: Long, awake: Boolean, happy: Boolean) = when { !awake -> Mood.SLEEP; happy -> Mood.HAPPY; p.rowdy || p.overstim -> Mood.WILD; need(p, now) != Need.NONE -> Mood.SAD; clockedIn(p, now) -> Mood.FOCUS; else -> Mood.OK }

/**
 * The phone's front yard: your pal, the watch's pal when it visits, and the wild animals that have moved in, all wandering about.
 * Nearer things stand lower on the screen. No Android here, so the PC can draw it too.
 */
class Yard(val w: Int, val h: Int, private val rnd: Random = Random.Default) {
    enum class Kind { MINE, GUEST, WILD }
    class One(val kind: Kind, val id: String, var x: Float, var y: Float) { var gx = x; var gy = y; var wait = 0f; var left = false; var moving = false; var joy = 0f; var chew = 0f; var food: Px? = null }
    /** A pal and how it feels. Null when there is none. */
    class Pal(val pet: Pet, val mood: Mood, val need: Need, val hat: Px?, val fit: Hat, val faded: Boolean = false)

    val ground = (h * .5f).toInt(); val all = ArrayList<One>(); private var big: Wild? = null; private var bigX = -200f; private var t = 0f; private var friends = emptyList<String>()
    private fun yAt(k: Float) = ground + 14 + (h - ground - 18) * k
    init { all += One(Kind.MINE, "", w * .34f, yAt(.7f)); all += One(Kind.GUEST, "", w * .7f, yAt(.45f)) }
    /** True while two pals are home. Then each keeps to its own side, so neither stands on the other. */
    var both = false; set(v) { if (field != v) { field = v; for (a in all) if (a.kind != Kind.WILD) a.wait = 0f; if (v) { one(Kind.MINE).gx = w * .28f; one(Kind.GUEST).gx = w * .73f } } }
    fun one(k: Kind) = all.first { it.kind == k }
    /** Who lives here. Small and middling animals wander among the pals, a few at a time; big ones stroll past behind the fence, and a new one is seen straight away. */
    fun live(ids: List<String>) {
        if (ids == friends) return; val new = ids.lastOrNull().takeIf { ids.size > friends.size && friends.isNotEmpty() }; friends = ids; all.removeAll { it.kind == Kind.WILD }
        val small = ids.filter { (Wild.strips[it]?.cw ?: 999) <= 66 }; for (i in (small.filter { it != new }.shuffled(rnd).take(4) + listOfNotNull(new?.takeIf { it in small }))) all += One(Kind.WILD, i, w * (.1f + rnd.nextFloat() * .8f), yAt(rnd.nextFloat()))
        if (new != null && new !in small) { big = Wild.of(new); bigX = -40f } else if (big == null) { big = stroller(); bigX = w * rnd.nextFloat() }
    }
    /** True while a big one is in sight. */
    val strolling get() = big != null && bigX in 0f..w.toFloat()
    private fun stroller() = friends.filter { (Wild.strips[it]?.cw ?: 0) > 66 }.randomOrNull(rnd)?.let { Wild.of(it) }
    fun frame(dt: Float, still: (Kind) -> Boolean) {
        t += dt
        for (a in all) { a.joy = (a.joy - dt).coerceAtLeast(0f); a.chew = (a.chew - dt).coerceAtLeast(0f); a.wait -= dt; val gap = hypot(a.gx - a.x, a.gy - a.y); a.moving = gap > 1.5f && !still(a.kind) && hung(a.id) == 0 && a.chew <= 0f && a.joy <= 0f
            if (a.moving) { val v = if (a.kind == Kind.WILD) 15f else 13f; a.x += (a.gx - a.x) / gap * v * dt; a.y += (a.gy - a.y) / gap * v * dt; if (abs(a.gx - a.x) > 1) a.left = a.gx < a.x } else if (a.wait <= 0f) { a.wait = 3 + rnd.nextFloat() * 6; val (from, wide) = when { a.kind == Kind.WILD -> .06f to .88f; !both -> .28f to .44f; a.kind == Kind.MINE -> .25f to .09f; else -> .68f to .08f }; a.gx = w * (from + rnd.nextFloat() * wide); a.gy = yAt(rnd.nextFloat()) } }
        bigX += dt * 13; if (bigX > w + 80) { big = stroller(); bigX = -80f - rnd.nextInt(60) }
    }
    private var gone = emptySet<Kind>()
    /** Some sheets hang from their hands, like the sloth's. In the yard those hang from a low bar, feet just off the grass. */
    private fun hung(id: String) = Wild.strips[id]?.let { if (it.fy < it.ch / 2) it.ch - 1 - it.fy else 0 } ?: 0
    /** Who is under a touch, the nearest one first. A pal that is not home is not there to be touched. */
    fun at(x: Float, y: Float): One? = all.filter { a -> val s = if (a.kind == Kind.WILD) 16 else 26; a.kind !in gone && abs(a.x - x) < s && y in a.y - (if (a.kind == Kind.WILD) maxOf(28, hung(a.id) + 8) else 56)..a.y + 6 }.maxByOrNull { it.y }

    fun draw(o: Px, c: Critters, art: Art, hour: Float, zone: Zone, weather: Weather, mine: Pal?, guest: Pal?, mess: Int) {
        val d = Scenes.dark(hour); val metro = zone == Zone.METRO; gone = setOfNotNull(Kind.MINE.takeIf { mine == null }, Kind.GUEST.takeIf { guest == null })
        fun night(k: Int) = mix(rgb(k), rgb(0x101840), d * .6f)
        Land.back(o, art, null, 60f + t * .8f, ground, hour, t, if (metro) (t * 60) % (w + 500) - 200 else null)
        if (!metro) { art.strip("bg-americas-far")?.let { val y1 = ground; for (y in 0 until y1) { val r = y + 252 - y1 - 4; if (r in 0..251) for (x in 0 until w) { if (x in (w * .3f).toInt()..(w * .56f).toInt()) continue; val q = it.sheet.a[r * it.sheet.w + (x + 90) % it.sheet.w]; if (q != 0) o.a[y * w + x] = mix(q, night(0x9FC3D8), .18f) } } }; barn(o, w - 30, ground + 3, ::night); mill(o, w * .36f, ground - 42f, weather, ::night) }
        else { art.strip("city-stop")?.let { o.stand(it, 0, w * .24f, ground + 3) }; art.strip("city-lamp")?.let { if (d > .3f) Land.glow(o, w * .62f - 8, ground - 80f, 26, rgb(0xFFE3A0), .45f); o.stand(it, it.frame("idle", t * 3), w * .62f, ground + 3) }; art.strip("city-taco")?.let { o.stand(it, it.frame("idle", t * 3), w * .86f, ground + 3) } }
        val g = if (metro) night(0x7C8290) else night(0x6FA04E)
        for (y in ground until h) { val k = (y - ground) / (h - ground).toFloat(); val row = mix(g, night(if (metro) 0x5D6270 else 0x4C7E3E), k); for (x in 0 until w) { val q = (x * 73 + y * 151) % 211; o.a[y * w + x] = if (q < 5) mix(row, WHITE, .16f) else if (q in 90..96) mix(row, INK, .16f) else row } }
        if (metro) for (i in 0..w / 24) o.rect(i * 24 + 4, ground + (h - ground) / 2, 12, 2, night(0xF6D98A))
        big?.let { b -> art.strip(b.id)?.let { o.stand(it, it.frame("move", t * 6), bigX, ground + 6, true) } }
        val wood = night(0x9A6236); if (!metro) { for (y in listOf(ground - 6, ground)) o.rect(0, y, w, 2, wood); for (i in 0..w / 17) { o.rect(i * 17 + 3, ground - 10, 3, 17, wood); o.rect(i * 17 + 3, ground - 10, 1, 17, mix(wood, WHITE, .25f)) } } else o.rect(0, ground, w, 3, night(0x4E9A57))
        for (i in 0 until mess) { val x = w * floatArrayOf(.2f, .8f, .5f)[i]; val y = yAt(floatArrayOf(.9f, .95f, .55f)[i]); if (!metro) { o.ell(x, y, 8f, 3f, rgb(0x5B3C22)); o.ell(x - 1, y - 1, 5f, 1.6f, rgb(0x7B5433)) } else { o.poly(rgb(0xF6EAD7), x - 5, y + 2, x - 3, y - 5, x + 4, y - 4, x + 5, y + 2); o.rect((x - 2).toInt(), (y - 3).toInt(), 4, 2, rgb(0xE0483E)) } }
        for (a in all.sortedBy { it.y }) when (a.kind) {
            Kind.WILD -> art.strip(a.id)?.let { for (i in -7..7) o.shadeAt((a.x + i).toInt(), a.y.toInt() + 1, INK, .3f); val up = hung(a.id); if (up > 0) { val y = a.y - up; for (sx in listOf(-15f, 15f)) o.line(a.x + sx, y, a.x + sx, a.y, rgb(0x5C3D2A), 2f); o.line(a.x - 18, y, a.x + 18, y, rgb(0x8E6245), 2f) }; o.stand(it, it.frame(if (a.moving) "move" else "idle", if (a.moving) t * 8 else t * 1.4f + a.x), a.x, a.y.toInt() - up, !a.left); if (a.joy > 0) hearts(o, a, 20f) }
            else -> (if (a.kind == Kind.MINE) mine else guest)?.let { pal(o, c, a, it, zone, d) }
        }
        Scenes.weather(o, t, weather, ground)
    }
    private fun pal(o: Px, c: Critters, a: One, p: Pal, zone: Zone, d: Float) {
        val k = Animals.of(p.pet.species); val y = a.y.toInt()
        if (p.pet.stage == Stage.EGG) { c.put(o, p.pet.species, Pose(t, stage = Stage.EGG, trick = if (a.joy > 0) .5f else 0f, lookY = if (p.pet.warmth >= 8) 2 else if (p.pet.warmth >= 4) 1 else 0, dark = d), a.x, y); return }
        val asleep = p.mood == Mood.SLEEP; val stage = p.pet.seenStage; val joy = (a.joy / 1.2f).coerceIn(0f, 1f)
        val q = Pose(t, p.mood, stage, p.pet.seenPath, a.chew > 0, joy, if (sin(t * .7f + a.x) > .4f) 1 else 0, 0, a.moving && !asleep, zone, 0f, d, p.hat, p.fit)
        c.put(o, p.pet.species, q, a.x, y, a.left && k.sideways)
        if (a.chew > 0) a.food?.let { f -> val s = when (stage) { Stage.BABY -> .62f; Stage.KID -> .76f; Stage.TEEN -> .9f; else -> 1.05f }; val left = a.chew / 2.4f; val b = Px(12, 12); for (i in b.a.indices) if (i % 12 < 12 * left + 2) b.a[i] = f.a[i]; o.blit(b, (a.x + k.bite.first * s * (if (a.left && k.sideways) -1 else 1) - 6).toInt(), (y - k.bite.second * s - 6).toInt()) }
        if (joy > 0) hearts(o, a, 50f); if (asleep) Scenes.zzz(o, a.x.toInt() + 12, y - 34, t); if (p.need != Need.NONE && !asleep && a.chew <= 0f) Scenes.bubble(o, (a.x + if (a.x < w * .5f) 24 else -24).toInt(), y - 44, t)
        if (p.faded) { val r = 6; for (i in 0..2) { val g = (t * .8f + i / 3f) % 1f; for (q2 in 0 until 24) { val an = PI.toFloat() * (1.2f + q2 / 24f * .6f); o.p((a.x + cos(an) * (r + g * 10)).toInt(), (y - 52 + sin(an) * (r + g * 10)).toInt(), mix(rgb(0x5BC8FF), WHITE, g)) } } }
    }
    private fun hearts(o: Px, a: One, up: Float) { for (i in 0..2) Scenes.heart(o, a.x + (i - 1) * 12 + sin(t * 6 + i) * 2, a.y - up - (1 - a.joy.coerceAtMost(1f)) * 14 - i % 2 * 5) }
    /** A red barn the vines have found. */
    private fun barn(o: Px, x: Int, y: Int, n: (Int) -> Int) {
        val r = n(0xB4392F); val dk = n(0x7E2420); val tr = n(0xF4EBDD); val v = n(0x3E8A4A); o.rect(x - 25, y - 34, 50, 34, r); for (i in 0..8) o.rect(x - 25 + i * 6, y - 34, 1, 34, dk)
        o.poly(n(0x5A3B34), x - 29f, y - 33f, x - 20f, y - 48f, x + 0f, y - 57f, x + 20f, y - 48f, x + 29f, y - 33f); o.poly(r, x - 21f, y - 34f, x - 15f, y - 45f, x + 0f, y - 52f, x + 15f, y - 45f, x + 21f, y - 34f)
        o.rect(x - 6, y - 46, 12, 9, tr); o.rect(x - 4, y - 44, 8, 6, n(0x2B2030)); o.rect(x - 12, y - 22, 24, 22, tr); o.rect(x - 10, y - 20, 20, 20, dk); o.line(x - 10f, y - 20f, x + 9f, y - 1f, tr, 2f); o.line(x + 9f, y - 20f, x - 10f, y - 1f, tr, 2f)
        for (i in 0..5) { val vx = x - 24 + i * 10; val l = 8 + i * 7 % 16; for (j in 0..l) { o.p(vx + (sin(j * .7f + i) * 1.6f).toInt(), y - 34 + j, v); if (j % 3 == 0) o.rect(vx - 1 + j % 2, y - 34 + j, 3, 2, mix(v, WHITE, .16f)) } }
    }
    private fun mill(o: Px, x: Float, y: Float, w: Weather, n: (Int) -> Int) {
        val s = n(0xC9CED6); o.line(x, y, x - 6, y + 42, s); o.line(x, y, x + 6, y + 42, s); for (i in 1..4) o.line(x - i * 1.4f, y + i * 8, x + i * 1.4f, y + i * 8, s); val sp = t * if (w == Weather.STORM) 7f else 1.6f
        for (i in 0 until 6) { val a = sp + i * PI.toFloat() / 3; o.line(x + cos(a) * 2, y + sin(a) * 2, x + cos(a) * 9, y + sin(a) * 9, if (i % 2 == 0) n(0xF4F4F4) else n(0xC8452F), 2.2f) }
    }
}
