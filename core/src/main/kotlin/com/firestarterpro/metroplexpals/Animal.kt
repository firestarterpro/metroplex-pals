package com.firestarterpro.metroplexpals

import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Touch patterns. MainActivity turns them into vibration. */
enum class Buzz { TICK, SOFT, CHOMP, THUD, HEART, ROLL, WING, SWEEP, CLACK, PARTY, GALLOP, PURR }

/** The same words three ways: Texas, plain English, Spanish. */
class Say(val tx: String, val en: String, val es: String)

enum class Wave { SQUARE, SOFT, NOISE }
/** One chirp, bark or moo: slides between two pitches, then rests. `wobble` shakes the pitch. */
class Note(val from: Int, val to: Int, val ms: Int, val rest: Int = 40, val wave: Wave = Wave.SQUARE, val wobble: Float = 0f)

/** Turns notes into sound, so the app needs no audio files. */
object Synth {
    const val RATE = 22_050
    fun render(notes: List<Note>): ShortArray {
        val out = ShortArray(notes.sumOf { (it.ms + it.rest) * RATE / 1000 }); var k = 0; val r = Random(7); var hold = 0f
        for (n in notes) {
            val len = n.ms * RATE / 1000; var ph = 0f
            for (i in 0 until len) {
                val u = i / len.toFloat(); val hz = (n.from + (n.to - n.from) * u) * (1 + n.wobble * sin(i * 2 * PI.toFloat() * 13 / RATE))
                ph = (ph + hz / RATE) % 1f; if (i % (RATE / hz.toInt().coerceAtLeast(60)).coerceAtLeast(1) == 0) hold = r.nextFloat() * 2 - 1
                val v = when (n.wave) { Wave.SQUARE -> if (ph < .5f) .6f else -.6f; Wave.SOFT -> if (ph < .5f) ph * 4 - 1 else 3 - ph * 4; Wave.NOISE -> hold * .8f }
                val env = (i / (RATE * .006f)).coerceAtMost(1f) * ((1 - u) / .3f).coerceAtMost(1f)
                out[k++] = (v * env * 15_000).toInt().toShort()
            }
            k += n.rest * RATE / 1000
        }
        return out
    }
}

/** Crisp retro SFX built from Synth notes. Used directly or as a fallback when no custom res/raw audio is dropped in. */
object Sfx {
    val tick = listOf(Note(880, 660, 22, 0, Wave.SOFT))
    val eat = listOf(Note(420, 180, 55, 20, Wave.NOISE), Note(260, 140, 40, 55, Wave.SOFT), Note(460, 190, 55, 20, Wave.NOISE), Note(320, 560, 65, 0, Wave.SOFT))
    val clean = listOf(Note(1800, 3200, 55, 15, Wave.NOISE), Note(1047, 1047, 50, 12, Wave.SOFT), Note(1319, 1319, 50, 12, Wave.SOFT), Note(1568, 1568, 55, 12, Wave.SOFT), Note(2093, 2093, 130, 0, Wave.SOFT, .02f))
    val clack = listOf(Note(240, 150, 38, 35, Wave.NOISE), Note(190, 110, 48, 0, Wave.NOISE))
    val jump = listOf(Note(240, 620, 110, 0, Wave.SQUARE), Note(620, 740, 45, 0, Wave.SOFT))
    val windUp = List(7) { Note(180 + it * 70, 300 + it * 95, 120, 25, Wave.SOFT, .02f) }
    val zoom = listOf(Note(500, 2600, 170, 0, Wave.SQUARE), Note(2600, 900, 260, 60, Wave.NOISE), Note(900, 2200, 120, 160, Wave.SOFT), Note(1100, 2500, 110, 0, Wave.SOFT))
    val win = listOf(Note(988, 988, 60, 10, Wave.SQUARE), Note(1319, 1319, 140, 0, Wave.SQUARE))
    val lose = listOf(Note(360, 170, 130, 0, Wave.SQUARE, .03f))
    val levelUp = listOf(Note(523, 523, 85, 20, Wave.SQUARE), Note(659, 659, 85, 20, Wave.SQUARE), Note(784, 784, 85, 20, Wave.SQUARE), Note(1047, 1047, 130, 25, Wave.SQUARE), Note(784, 784, 80, 20, Wave.SQUARE), Note(1047, 1047, 300, 0, Wave.SQUARE, .022f))
    val newBest = listOf(Note(523, 523, 45, 10, Wave.SQUARE), Note(659, 659, 45, 10, Wave.SQUARE), Note(784, 784, 45, 10, Wave.SQUARE), Note(1047, 1080, 180, 0, Wave.SQUARE, .025f))
    fun warm(step: Int) = listOf(Note(440 + step * 55, 520 + step * 65, 55, 0, Wave.SOFT))
}

/**
 * Everything that makes one animal itself: names, voice, touch, mini-game and how it is drawn.
 * To add one: add it to the end of [Species], copy a file in `animals/`, and list it in [Animals]. The tests say if something is missing.
 */
abstract class Animal(val species: Species, val name: Say, val knack: Say, val ranch: Say, val metro: Say, val hybrid: Say) {
    abstract val game: Games
    abstract val buzz: Buzz
    abstract val voice: List<Note>
    abstract val egg: Int
    abstract val mark: Int
    /** 0 spots, 1 stripes, 2 speckles. */
    open val pattern = 0
    /** True for animals drawn from the side, which turn round when they walk left. */
    open val sideways = true
    /** How far it wanders, in pixels, once grown. */
    open val roam = 11f
    /** Where food is held, sideways and up from its feet. */
    open val bite = 24 to 17
    /** Where its legs blur into wheels at full speed, sideways from the middle, with their size and color. None for those that fly. */
    open val wheels = floatArrayOf(-10f, 8f)
    open val wheel = 8f
    open val leg = 0x9A6236
    /** Draws one frame. `lively` is false while it sleeps. */
    abstract fun Brush.draw(q: Pose, lively: Boolean)

    fun grown(p: Path) = when (p) { Path.STREETWISE -> metro; Path.HYBRID -> hybrid; else -> ranch }
}

object Animals {
    val all = listOf(Armadillo, Longhorn, Bat, Roadrunner, Slider, Mustang, Lizard, Lacy, Bunting, Bobcat)
    private val by = all.associateBy { it.species }
    fun of(k: Species) = by.getValue(k)
}
