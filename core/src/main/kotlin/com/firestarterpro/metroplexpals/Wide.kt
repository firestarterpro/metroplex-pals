package com.firestarterpro.metroplexpals

import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** What the player is doing in a wide game. `x` and `y` are a stick from -1 to 1. `crown` is degrees since last frame, `calm` how still the wrist or hand is, and `steps` how many steps were taken. */
class Reins { var x = 0f; var y = 0f; var creep = false; var act = false; var call = false; var hold = false; var crown = 0f; var calm = 1f; var steps = 0f; fun clear() { act = false; call = false; crown = 0f; steps = 0f } }

/** A game on the phone's wide screen, drawn in art pixels. No Android here, so the PC can play it in tests. */
abstract class Wide(val w: Int, val h: Int, val rnd: Random) {
    val buzzes = ArrayList<Buzz>(); val sounds = ArrayList<List<Note>>(); val pops = ArrayList<Pop>()
    /** Things to say, newest last. The screen empties it. */
    val says = ArrayList<Say>()
    var time = 0f; private set
    /** One-off buzzes so far, for the watch: a lost message is made up by the next one. */
    var hits = 0; private set
    var lastBuzz = Buzz.TICK; private set
    protected fun buzz(b: Buzz, wrist: Boolean = true) { buzzes += b; if (wrist) { hits++; lastBuzz = b } }
    open val over get() = false
    fun frame(dt: Float, r: Reins) {
        val it = pops.iterator(); while (it.hasNext()) { val p = it.next(); p.y -= dt * 20f; p.life -= dt; if (p.life <= 0f) it.remove() }
        time += dt; step(dt, r); r.clear()
    }
    protected abstract fun step(dt: Float, r: Reins)
    /** `hour` sets the light. */
    abstract fun draw(o: Px, c: Critters, art: Art, hour: Float)
    abstract fun bot(r: Reins)

    protected fun land(o: Px, art: Art, realm: String?, cam: Float, ground: Int, hour: Float, train: Float? = null) = Land.back(o, art, realm, cam, ground, hour, time, train)
    protected fun glow(o: Px, x: Float, y: Float, r: Int, c: Int, k: Float) = Land.glow(o, x, y, r, c, k)
    protected fun arrow(o: Px, x: Int, y: Int, right: Boolean, c: Int) { val s = if (right) 1 else -1; for (i in 0..5) { val r = 5 - i; o.rect(x + i * s, y - r - 1, 1, r * 2 + 3, INK) }; for (i in 0..4) { val r = 4 - i; o.rect(x + i * s, y - r, 1, r * 2 + 1, c) } }
    protected fun wave(k: Float) = abs(sin(time * k))
}

/** Scenery that the wide games and the phone's ranch share. */
object Land {
    /** The sky, the overgrown city and the forest in front of it. Everything ends at `ground`. */
    fun back(o: Px, art: Art, realm: String?, cam: Float, ground: Int, hour: Float, t: Float, train: Float? = null) {
        val w = o.w
        val d = Scenes.dark(hour); val top = mix(rgb(0x3E6FA8), rgb(0x120E30), d); val low = mix(rgb(0xE8B98A), rgb(0x43306E), d)
        for (y in 0 until ground) { val c = mix(top, low, y / ground.toFloat()); o.a.fill(c, y * w, y * w + w) }
        val haze = mix(rgb(0x9FC3D8), rgb(0x241B4E), d); val s = ground + 6
        art.strip("bg-metro")?.let { o.layer(it, cam * .12f, 252 - s + (if (realm == null) -8 else -26), 0, ground, haze, .22f - d * .1f) }
        if (train != null) art.strip("city-train")?.let { val y = ground - 46; o.rect(0, y + 1, w, 2, mix(rgb(0x4A4F60), haze, .4f)); for (i in 0..w / 60 + 1) o.rect(Math.floorMod((i * 60 - cam * .3f).toInt(), w + 60) - 30, y + 3, 3, ground - y, mix(rgb(0x3B4050), haze, .4f)); o.stand(it, it.frame("idle", t * 6), train, y, true) }
        if (realm != null) { art.strip("bg-$realm-far")?.let { o.layer(it, cam * .32f, 252 - s, 0, ground, haze, .3f * (1 - d)) }; art.strip("bg-$realm-near")?.let { o.layer(it, cam * .6f, 252 - s - 12, 0, ground, haze, .12f * (1 - d)) } }
    }
    fun glow(o: Px, x: Float, y: Float, r: Int, c: Int, k: Float) { for (j in -r..r) for (i in -r..r) { val q = (i * i + j * j) / (r * r).toFloat(); if (q < 1f) o.shadeAt((x + i).toInt(), (y + j).toInt(), c, k * (1 - q)) } }
}
