package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sin

/** How hard you are working. Only sets how the pal looks and what it says: this is a game, not health advice. */
enum class Effort { WARM, MOVING, STRONG, PEAK }

/** Keeps the pal's feet on your heartbeat. The watch reports beats per minute, so the pace is yours even though the exact moment of a beat is not known. No Android here. */
class Heart {
    companion object {
        /** The pace while there is no pulse to follow. */
        const val EASY = 100f
        /** A running pal lands once every this many seconds of drawing time: see the hop in [Critters.draw]. */
        val HOP = PI.toFloat() / 14
    }
    var bpm = 0f; private set
    /** Counts beats. Each whole number is one landing. */
    var beats = 0f; private set
    private var heard = 0; private var age = 99f
    /** False when the watch has not felt a pulse for a while, for example off the wrist. */
    val live get() = age < 10f
    /** 1 on the beat, fading to 0 just before the next one. */
    val thump get() = 1 - beats % 1
    /** The time to draw a running pal at, so that it lands on the beat. */
    val step get() = beats * HOP

    fun hear(v: Int) { if (v in 30..230) { heard = v; age = 0f } }
    fun frame(dt: Float) {
        age += dt; val want = if (live) heard.toFloat() else EASY
        bpm = if (bpm == 0f) want else bpm + (want - bpm) * min(1f, dt * 1.5f); beats += bpm / 60 * dt
    }
}

enum class Act { RUN, WIND, GONE, BACK }
/** Moments worth a buzz or a sound. The screen empties the list every frame. */
enum class Cue { FAST, NEAR, WIND, ZOOM, LAP, BACK }

/**
 * Turns a pulse and steps into cartoon speed. Both add up to [power], and past [FAST] the legs blur into wheels.
 * Steps also fill a boost. When it is full the pal winds up, rockets off the screen, does some laps and skids back in.
 * Taps and the crown count as steps, so it all works sitting down. No Android here.
 */
class Dash {
    companion object {
        /** A pulse of about 100 gets here by itself, and so does a calm pulse with a brisk walk. */
        const val FAST = .47f
        private const val WINDOW = 10f; private const val WIND = 1.3f; private const val LAP = .5f; private const val BACK = .9f
    }
    /** How fast the pal goes: 0 is a trot, 1 is a blur, and a hard run can go past that. */
    var power = 0f; private set
    var fast = false; private set
    var act = Act.RUN; private set
    /** Seconds since the act began. */
    var at = 0f; private set
    /** Steps saved up for the next boost. */
    var charge = 0f; private set
    var boosts = 0; private set
    /** How far the legs have whirled, in radians. */
    var spin = 0f; private set
    /** Above 0 the pal stretches forward, below 0 it leans back. */
    var rush = 0f; private set
    /** How much the world smears past, 0 to 1. */
    var blur = 0f; private set
    val cues = ArrayList<Cue>()
    private var time = 0f; private var warned = false; private val strides = ArrayDeque<Pair<Float, Float>>()

    /** Every boost takes more steps than the one before, up to a point. */
    val full get() = (60f + boosts * 20).coerceAtMost(140f)
    val fill get() = if (act == Act.RUN) (charge / full).coerceIn(0f, 1f) else 1f
    val near get() = act == Act.RUN && fill > .75f
    val left get() = ceil(full - charge).toInt().coerceAtLeast(1)
    val whirl get() = fast || act != Act.RUN
    /** Steps a minute over the last ten seconds. */
    val cadence get() = strides.sumOf { it.second.toDouble() }.toFloat() * 60 / WINDOW
    val effort get() = when { !fast -> Effort.WARM; power < .72f -> Effort.MOVING; power < .95f -> Effort.STRONG; else -> Effort.PEAK }
    private val laps get() = 2 + boosts % 3

    fun steps(n: Float) { if (n > 0) { strides.addLast(time to n); charge += n * if (fast) 1.25f else 1f } }
    /** How far the pal is from the middle, in pixels. */
    val x: Float get() = when (act) {
        Act.RUN -> (if (fast) sin(time * 2.3f) * 4 - 5 else 0f) + if (near) sin(time * 46) * (fill - .7f) * 6 else 0f
        Act.WIND -> { val k = (at / WIND).coerceAtMost(1f); -13 * (1 - (1 - k) * (1 - k)) + sin(time * 50) * 1.4f * k }
        Act.GONE -> { val u = at % LAP / LAP; if (at < LAP) -13 + 130 * u * u else -115 + 230 * u }
        Act.BACK -> { val u = (at / BACK).coerceAtMost(1f) - 1; 100 * (2.7f * u * u * u + 1.7f * u * u) }
    }

    fun frame(dt: Float, h: Heart) {
        time += dt; at += dt; while (strides.isNotEmpty() && strides.first().first < time - WINDOW) strides.removeFirst()
        val pulse = if (h.live) ((h.bpm - 60) / 80).coerceIn(0f, 1f) else .3f
        power += (pulse + (cadence / 300).coerceAtMost(.5f) - power) * min(1f, dt * 1.6f)
        val was = fast; fast = power > if (was) FAST - .06f else FAST; if (fast && !was) cues += Cue.FAST
        if (fast && act == Act.RUN) charge += dt * .8f // A fast heart fills it slowly without steps, for bikes and weights.
        spin = (spin + dt * if (whirl) 22f else 9f) % (2 * PI.toFloat())
        when (act) {
            Act.RUN -> { if (near && !warned) { warned = true; cues += Cue.NEAR }; if (charge >= full) { charge = 0f; warned = false; turn(Act.WIND, Cue.WIND) } }
            Act.WIND -> if (at >= WIND) turn(Act.GONE, Cue.ZOOM)
            Act.GONE -> { if ((at / LAP).toInt() != ((at - dt) / LAP).toInt() && at < laps * LAP) cues += Cue.LAP; if (at >= laps * LAP) turn(Act.BACK, Cue.BACK) }
            Act.BACK -> if (at >= BACK) { boosts++; act = Act.RUN; at = 0f }
        }
        val run = if (fast) .5f + power.coerceAtMost(1.2f) * .45f else 0f; val soon = min(1f, dt * 11)
        rush += (when (act) { Act.RUN -> run; Act.WIND -> -1f - at * .3f; Act.GONE -> 1.7f; Act.BACK -> if (at < BACK * .4f) 1.2f else -1.1f } - rush) * soon
        blur += (when (act) { Act.RUN -> if (fast) (power - .25f).coerceIn(.2f, 1f) else 0f; Act.WIND -> 0f; Act.GONE -> 1f; Act.BACK -> .3f } - blur) * soon
    }
    private fun turn(a: Act, c: Cue) { act = a; at = 0f; cues += c }
}

/** Notices a brisk walk or run from step counts, for workouts that no app is tracking. The log is plain text because the watch may restart the app between counts. */
object Spotter {
    const val WINDOW = 10 * 60_000L
    /** Steps in ten minutes. An easy stroll stays under this. */
    const val BRISK = 900
    fun add(log: String, from: Long, to: Long, steps: Long): String = (log.split(";").filter { s -> val e = s.split(":"); e.size == 3 && (e[1].toLongOrNull() ?: 0) > to - WINDOW } + "$from:$to:$steps").joinToString(";")
    /** True when the ten minutes up to `end` were brisk. */
    fun brisk(log: String, end: Long): Boolean {
        val from = end - WINDOW
        return log.split(";").sumOf { s ->
            val e = s.split(":").mapNotNull { it.toLongOrNull() }; if (e.size != 3) return@sumOf 0.0
            val long = (e[1] - e[0]).coerceAtLeast(1); val shared = (minOf(e[1], end) - maxOf(e[0], from)).coerceAtLeast(0); e[2] * shared / long.toDouble()
        } >= BRISK
    }
}
