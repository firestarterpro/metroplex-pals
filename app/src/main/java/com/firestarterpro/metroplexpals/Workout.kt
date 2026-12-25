package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.min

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
    val effort get() = when { !live || bpm < 100 -> Effort.WARM; bpm < 130 -> Effort.MOVING; bpm < 155 -> Effort.STRONG; else -> Effort.PEAK }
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
