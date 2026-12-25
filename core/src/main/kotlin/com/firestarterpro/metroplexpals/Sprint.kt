package com.firestarterpro.metroplexpals

import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The cartoon dash on a wide screen: a run through the overgrown city that gets faster with every step.
 * Steps, taps and the crown all count the same, so thumbs on a sofa do as well as feet. It never asks for or uses a heart rate.
 */
class Sprint(val pal: Species, val stage: Stage, val path: Path, w: Int, h: Int, rnd: Random, val length: Float = 60f) : Wide(w, h, rnd) {
    private class Snack(val food: Food, var x: Float, val y: Float)
    val dash = Dash(); private val heart = Heart()
    /** How far it has run, in pixels. */
    var far = 0f; private set
    /** Height above the street, and how fast that changes. */
    var up = 0f; private set
    private var vy = 0f; private var was = false; private val snacks = ArrayList<Snack>(); private var next = 2.2f; private var chew = 0f
    var eaten = 0; private set
    private val ground = h - 20; private val home = w * .4f
    /** A blast-off is always seen through to its end. */
    override val over get() = time >= length && dash.act == Act.RUN && up <= 0f
    /** City blocks run, and two for every snack caught on the way. */
    val score get() = blocks + eaten * 2
    val blocks get() = (far / 120).toInt()
    private val pace get() = when (dash.act) { Act.GONE -> 620f; Act.WIND -> 14f; Act.BACK -> 180f; Act.RUN -> 58 + dash.blur * 250 }

    override fun step(dt: Float, r: Reins) {
        dash.steps(r.steps + (if (r.act) 1f else 0f) + abs(r.crown) / 28); heart.frame(dt); dash.frame(dt, heart); far += pace * dt; chew -= dt
        for (c in dash.cues) when (c) {
            Cue.FAST -> { buzz(Buzz.GALLOP); sounds += Sfx.jump }
            Cue.NEAR -> { buzz(Buzz.HEART); sounds += Sfx.warm(6) }
            Cue.WIND -> { buzz(Buzz.ROLL); sounds += Sfx.windUp; says += Say("Hang on now...", "Wait for it...", "Espera...") }
            Cue.ZOOM -> { buzz(Buzz.PARTY); sounds += Sfx.zoom; says += Say("YEEHAW!", "ZOOOM!", "¡ZUUUM!") }
            Cue.LAP -> buzz(Buzz.CLACK)
            Cue.BACK -> { buzz(Buzz.THUD); sounds += Animals.of(pal).voice }
        }
        dash.cues.clear()
        if (r.hold && !was && up <= 0f && dash.act == Act.RUN) { vy = 212f; buzz(Buzz.TICK, false); sounds += Sfx.jump }; was = r.hold
        // Holding on floats a little longer. The height is worked out exactly, so it is the same at any frame rate.
        if (up > 0f || vy > 0f) { val g = if (r.hold && vy > 0) 460f else 700f; up += vy * dt - g * dt * dt / 2; vy -= g * dt; if (up <= 0f) { up = 0f; vy = 0f } }
        next -= dt; if (next <= 0f && time < length - 2) { next = 1.5f + rnd.nextFloat() * 1.3f; snacks += Snack(Food.entries[rnd.nextInt(Food.entries.size)], w + 12f, 30f + rnd.nextInt(3) * 13) }
        val it = snacks.iterator(); while (it.hasNext()) { val s = it.next(); s.x -= minOf(pace, 210f) * dt
            if (dash.act == Act.RUN && abs(s.x - home) < 17 && abs(s.y - (up + 18)) < 15) { it.remove(); eaten++; chew = .5f; dash.steps(5f); pops += Pop("+5", home, ground - up - 48, .8f, true); buzz(Buzz.CHOMP); sounds += Sfx.win } else if (s.x < -14) it.remove() }
    }

    override fun draw(o: Px, c: Critters, art: Art, hour: Float) {
        val g = ground - 26; val d = Scenes.dark(hour); land(o, art, null, far * 1.1f, g, hour, w + 160 - (far * .55f) % (w + 900))
        val tar = mix(rgb(0x6C6478), rgb(0x2B2644), d); val grass = mix(rgb(0x4E9A57), rgb(0x1F4A4A), d * .7f)
        for (y in g until h) o.a.fill(mix(tar, mix(tar, INK, .35f), (y - g) / (h - g).toFloat()), y * w, y * w + w)
        o.rect(0, g, w, 3, grass); for (i in 0..w / 4 + 1) { val q = (i * 7919 + (far / 4).toInt() * 7919) % 9; o.rect(i * 4 - (far % 4).toInt(), g - q % 5, 2, q % 5 + 1, mix(grass, WHITE, .1f)) }
        for (i in 0..w / 46 + 1) o.rect((i * 46 - far % 46).toInt(), ground + 8, 20, 2, mix(rgb(0xF6D98A), tar, .35f))
        val names = listOf("city-taco", "fox-cherry-eugenia", "city-lamp", "city-boot", "city-stop", "ancient-cacao", "city-car", "city-signal", "strangler-fig", "city-paw"); val step = 118; val first = (far / step).toInt()
        for (i in first - 1..first + w / step + 1) { val k = names[Math.floorMod(i * 3, names.size)]; art.strip(k)?.let { val a = i * step - far + 20; if (k == "city-lamp" && d > .3f) glow(o, a - 8, g - 80f, 24, rgb(0xFFE3A0), .4f); o.stand(it, it.frame("idle", time * 3 + i), a, g + 3) } }
        Speed.world(o, dash.blur * .8f, far)
        for (s in snacks) { val i = Icons.food[s.food] ?: continue; glow(o, s.x, ground - s.y, 12, rgb(0xFFE3A0), .35f); o.blit(i, (s.x - i.w / 2).toInt(), (ground - s.y - i.h / 2 + sin(time * 4 + s.x * .02f) * 2).toInt()) }

        val off = dash.act == Act.GONE; val x = home + dash.x * w / 125f; val dust = mix(rgb(0xC9D2E6), rgb(0x101A4A), d * .5f); val y = (ground - up).toInt(); val hot = off || dash.power > .74f && dash.act == Act.RUN; val kind = Animals.of(pal)
        if (dash.whirl && up <= 0f) Speed.kick(o, x, ground.toFloat(), time, if (off || dash.act == Act.WIND) 1f else dash.power.coerceAtMost(1f), dust, hot)
        if (off) { if (dash.at < 1.2f) Speed.cloud(o, home - 13, ground.toFloat(), dash.at, dust); Speed.ribbons(o, x, ground - 28f, listOf(Scenes.HYPE, Scenes.RAIL, rgb(0x35E0D0))) }
        val mood = if (chew > 0f || off || dash.act == Act.BACK) Mood.HAPPY else if (dash.act == Act.WIND) Mood.WILD else Mood.OK
        c.put(o, pal, Pose(heart.step, mood, stage, path, run = true, zone = Zone.METRO, dark = d, rush = dash.rush, spin = if (dash.whirl) dash.spin else -1f), x, y, shadow = ground, ghosts = if (off) 4 else if (dash.fast && dash.act == Act.RUN) dash.effort.ordinal else 0, gap = if (off) 15 else if (kind.sideways) 8 else 6)
    }

    private var beat = 0
    override fun bot(r: Reins) { val b = (time * 5).toInt(); if (b != beat) { beat = b; r.steps = 1f }; val s = snacks.minByOrNull { abs(it.x - home - 40) }; r.hold = s != null && s.x - home in 0f..70f && s.y > 28 && (up > 0f || vy == 0f) }
}

/** Counts steps from the motion sensor by itself, so the phone needs no permission for it. Only runs while the dash is open. */
class Stride {
    private var slow = 9.8f; private var fast = 9.8f; private var gap = 1f; private var high = false
    /** Gives back 1 when this reading finishes a step. */
    fun hear(x: Float, y: Float, z: Float, dt: Float): Int {
        val g = sqrt(x * x + y * y + z * z); gap += dt; slow += (g - slow) * (dt * 1.2f).coerceAtMost(1f); fast += (g - fast) * (dt * 14f).coerceAtMost(1f); val v = fast - slow
        if (!high && v > 1.1f && gap > .26f) { high = true; val real = gap < 2f; gap = 0f; return if (real) 1 else 0 }
        if (v < .2f) high = false; return 0
    }
}
