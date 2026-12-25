package com.firestarterpro.metroplexpals

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Sound and touch, the same on the watch and the phone. */
class Hands(private val ctx: Context, private val sound: () -> Boolean, private val buzz: () -> Boolean) {
    private val vib by lazy { ctx.getSystemService(Vibrator::class.java) }

    // ---- sound ----
    private val voice = ThreadPoolExecutor(1, 1, 5, TimeUnit.SECONDS, ArrayBlockingQueue(1), ThreadPoolExecutor.DiscardOldestPolicy()).apply { allowCoreThreadTimeOut(true) }
    /** Plays a few notes, unless sound is off here or the device is silenced. */
    fun sing(notes: List<Note>) {
        if (!sound() || notes.isEmpty() || ctx.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        voice.execute {
            try {
                val d = Synth.render(notes)
                val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(Synth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(d.size * 2).build()
                try { t.write(d, 0, d.size); t.play(); Thread.sleep(d.size * 1000L / Synth.RATE + 40) } finally { t.release() }
            } catch (e: Exception) { android.util.Log.w("Pals", "No sound: ${e.message}") }
        }
    }

    /** Clips that are playing. Android may clean up a player that nothing points to and cut the sound off. */
    private val clips = java.util.Collections.synchronizedSet(HashSet<android.media.MediaPlayer>())
    /** Drop-in audio slot: plays res/raw/<name>.ogg if present, otherwise falls back to Synth notes. */
    fun sfx(name: String, fallback: List<Note>) {
        if (!sound() || ctx.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = ctx.resources.getIdentifier(name, "raw", ctx.packageName)
        if (id == 0) { sing(fallback); return }
        voice.execute {
            try {
                android.media.MediaPlayer.create(ctx, id)?.apply {
                    clips += this
                    setOnCompletionListener { clips -= it; it.release() }
                    setOnErrorListener { mp, _, _ -> clips -= mp; mp.release(); true }
                    start()
                }
            } catch (e: Exception) { android.util.Log.w("Pals", "Raw sfx $name failed: ${e.message}") }
        }
    }

    // ---- touch feedback ----
    /** When the last buzz will be over. Buzzing shakes the motion sensor, so readings until then do not count. */
    @Volatile var quietAt = 0L; private set
    fun buzz(b: Buzz) {
        if (!buzz() || !vib.hasVibrator()) return
        val low = if (Build.VERSION.SDK_INT >= 31) Composition.PRIMITIVE_LOW_TICK else Composition.PRIMITIVE_TICK; val thud = if (Build.VERSION.SDK_INT >= 31) Composition.PRIMITIVE_THUD else Composition.PRIMITIVE_CLICK
        val click = Composition.PRIMITIVE_CLICK; val tick = Composition.PRIMITIVE_TICK; val rise = Composition.PRIMITIVE_QUICK_RISE
        // primitive, strength, pause before it in ms
        val s: List<Triple<Int, Float, Int>> = when (b) {
            Buzz.TICK -> listOf(Triple(tick, .7f, 0)); Buzz.SOFT -> listOf(Triple(low, .5f, 0), Triple(low, .3f, 90))
            Buzz.CHOMP -> List(5) { Triple(click, if (it % 2 == 0) .9f else .5f, if (it == 0) 0 else 260) }
            Buzz.THUD -> listOf(Triple(thud, .8f, 0)); Buzz.HEART -> listOf(Triple(low, 1f, 0), Triple(low, .6f, 110), Triple(low, 1f, 420), Triple(low, .6f, 110))
            Buzz.ROLL -> List(9) { Triple(low, 1f - it * .09f, 28 + it * 9) }; Buzz.WING -> List(7) { Triple(tick, .5f + (it % 2) * .4f, 45) }
            Buzz.GALLOP -> List(8) { Triple(low, if (it % 2 == 0) .9f else .5f, if (it % 2 == 0) 110 else 55) }; Buzz.PURR -> List(12) { Triple(low, .35f + (it % 6) * .08f, 34) }
            Buzz.SWEEP -> List(4) { Triple(low, .8f, 150) }; Buzz.CLACK -> listOf(Triple(click, .6f, 0), Triple(low, .7f, 90))
            Buzz.PARTY -> listOf(Triple(rise, .7f, 0), Triple(click, 1f, 40), Triple(click, .8f, 90), Triple(thud, .8f, 60))
        }
        quietAt = android.os.SystemClock.elapsedRealtime() + 130 + s.sumOf { it.third + 12 }
        if (vib.areAllPrimitivesSupported(*s.map { it.first }.distinct().toIntArray())) { val c = VibrationEffect.startComposition(); s.forEach { c.addPrimitive(it.first, it.second, it.third) }; vib.vibrate(c.compose()) }
        else vib.vibrate(VibrationEffect.createPredefined(if (b == Buzz.THUD || b == Buzz.PARTY) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK))
    }
}
