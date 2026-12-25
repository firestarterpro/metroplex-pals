package com.firestarterpro.metroplexpals

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** Saved on the watch only. Nothing leaves it. */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("pals", Context.MODE_PRIVATE)
    val engine = Engine { Instant.ofEpochSecond(it * 60).atZone(ZoneId.systemDefault()).hour }
    /** Set for demo pets so they never replace the real one. */
    var frozen = false
    fun load(): Pet? = Save.read(sp.getString("pet", null))
    fun save(p: Pet) { if (!frozen) sp.edit().putString("pet", Save.write(p)).putString("legacy", p.legacy).apply() }
    fun clearPet() { if (!frozen) sp.edit().remove("pet").apply() }
    /** Pals waiting their turn, one of each kind. */
    fun park(p: Pet) { if (!frozen) sp.edit().putString("park_${p.species}", Save.write(p)).apply() }
    fun parked(k: Species): Pet? = if (frozen) null else Save.read(sp.getString("park_$k", null))
    fun unpark(k: Species) { if (!frozen) sp.edit().remove("park_$k").apply() }
    var sound: Boolean get() = sp.getBoolean("sound", true); set(v) = sp.edit().putBoolean("sound", v).apply()
    var legacy: String get() = sp.getString("legacy", "") ?: ""; set(v) = sp.edit().putString("legacy", v).apply()
    var lang: Lang get() = Lang.entries[sp.getInt("lang", Lang.EN.ordinal).coerceIn(0, 2)]; set(v) = sp.edit().putInt("lang", v.ordinal).apply()
    fun best(g: Games): Int = sp.getInt("best_${g.name}", 0)
    fun recordBest(g: Games, score: Int): Boolean {
        if (frozen || score <= best(g)) return false
        sp.edit().putInt("best_${g.name}", score).apply(); return true
    }
    var buzz: Boolean get() = sp.getBoolean("buzz", true); set(v) = sp.edit().putBoolean("buzz", v).apply()
    var hollers: Boolean get() = sp.getBoolean("hollers", false); set(v) = sp.edit().putBoolean("hollers", v).apply()
    var steps: Boolean get() = sp.getBoolean("steps", false); set(v) = sp.edit().putBoolean("steps", v).apply()
    var stepBase: Float get() = sp.getFloat("stepBase", -1f); set(v) = sp.edit().putFloat("stepBase", v).apply()
    var hint: Int get() = sp.getInt("hint", 1); set(v) = sp.edit().putInt("hint", v).apply()
}

class MainActivity : Activity(), SensorEventListener {
    private lateinit var store: Store
    private lateinit var view: GameView
    private val sensors by lazy { getSystemService(SensorManager::class.java) }
    private val vib by lazy { getSystemService(Vibrator::class.java) }
    private var trap: OnBackInvokedCallback? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); store = Store(this); view = GameView(this, store); setContentView(view); demo(intent)
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); demo(i) }

    /** Debug builds only: show a made-up pet for screenshots and videos without touching the real one. */
    private fun demo(i: Intent?) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val now = System.currentTimeMillis() / 60_000
        i?.getStringExtra("demo")?.let { s -> store.frozen = true; view.pet = Save.read("$s;last=$now")?.also { if (it.bornAt == 0L) it.bornAt = now - 6000; if (it.clockInUntil == 1L) it.clockInUntil = now + 25 }; view.mode = if (view.pet == null) GameView.Mode.PICK else GameView.Mode.HOME; store.hint = 0 }
        view.autoplay = i?.getBooleanExtra("auto", false) == true; i?.getFloatExtra("act", -1f)?.let { view.demoAct = it }
        if (i?.hasExtra("hour") == true) view.demoHour = i.getFloatExtra("hour", 12f)
        i?.getStringExtra("open")?.let { view.demoOpen(it) }
    }

    override fun onResume() {
        super.onResume(); getSystemService(NotificationManager::class.java).cancel(1); Hollers.cancel(this); view.resume()
        if (store.steps && allowed(Manifest.permission.ACTIVITY_RECOGNITION)) sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
    }
    override fun onPause() { super.onPause(); sensors.unregisterListener(this); view.hinted(); view.pause(); if (store.hollers && !store.frozen) Hollers.schedule(this, store) }

    // ---- sensors ----
    fun tiltOn(on: Boolean) {
        val a = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        if (on) sensors.registerListener(this, a, SensorManager.SENSOR_DELAY_GAME) else sensors.unregisterListener(this, a)
        view.tilt = 0f; if (!on) view.hinted()
    }
    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) { val x = e.values[0]; view.tilt = view.tilt * .7f + (if (kotlin.math.abs(x) < .7f) 0f else x) * .3f; return }
        val total = e.values[0]; val base = store.stepBase; store.stepBase = total
        if (base in 0f..total) view.pet?.let { store.engine.steps(it, (total - base).toInt()) }
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    // ---- leaving and going back ----
    fun backTrap(on: Boolean) {
        view.hinted()
        if (Build.VERSION.SDK_INT < 33) return
        trap?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }; trap = null
        if (on) trap = OnBackInvokedCallback { view.back() }.also { onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, it) }
    }
    @Deprecated("Used before Android 13") override fun onBackPressed() { if (!view.back()) leave() }
    fun leave() { finish() }

    // ---- permissions, asked only when a switch is turned on ----
    private fun allowed(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    fun toggleHollers() {
        if (store.hollers) store.hollers = false
        else if (Build.VERSION.SDK_INT >= 33 && !allowed(Manifest.permission.POST_NOTIFICATIONS)) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1) else store.hollers = true
    }
    fun toggleSteps() {
        if (store.steps) store.steps = false
        else if (!allowed(Manifest.permission.ACTIVITY_RECOGNITION)) requestPermissions(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION), 2) else { store.stepBase = -1f; store.steps = true; onResume() }
    }
    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        if (r.firstOrNull() == PackageManager.PERMISSION_GRANTED) { if (code == 1) store.hollers = true else { store.stepBase = -1f; store.steps = true } }
        view.refreshMenu()
    }

    // ---- sound ----
    private val voice = ThreadPoolExecutor(1, 1, 5, TimeUnit.SECONDS, ArrayBlockingQueue(1), ThreadPoolExecutor.DiscardOldestPolicy()).apply { allowCoreThreadTimeOut(true) }
    /** Plays a few notes, unless sound is off here or the watch is silenced. */
    fun sing(notes: List<Note>) {
        if (!store.sound || notes.isEmpty() || getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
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
        if (!store.sound || getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = resources.getIdentifier(name, "raw", packageName)
        if (id == 0) { sing(fallback); return }
        voice.execute {
            try {
                android.media.MediaPlayer.create(this, id)?.apply {
                    clips += this
                    setOnCompletionListener { clips -= it; it.release() }
                    setOnErrorListener { mp, _, _ -> clips -= mp; mp.release(); true }
                    start()
                }
            } catch (e: Exception) { android.util.Log.w("Pals", "Raw sfx $name failed: ${e.message}") }
        }
    }

    // ---- touch feedback ----
    fun buzz(b: Buzz) {
        if (!store.buzz || !vib.hasVibrator()) return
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
        if (vib.areAllPrimitivesSupported(*s.map { it.first }.distinct().toIntArray())) { val c = VibrationEffect.startComposition(); s.forEach { c.addPrimitive(it.first, it.second, it.third) }; vib.vibrate(c.compose()) }
        else vib.vibrate(VibrationEffect.createPredefined(if (b == Buzz.THUD || b == Buzz.PARTY) VibrationEffect.EFFECT_HEAVY_CLICK else VibrationEffect.EFFECT_CLICK))
    }
}

/** One gentle notification when the pet will next want something. The next one waits until the app has been opened again. */
object Hollers {
    private fun intent(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, HollerReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    fun cancel(c: Context) = c.getSystemService(AlarmManager::class.java).cancel(intent(c))
    fun schedule(c: Context, s: Store) {
        val p = s.load() ?: return; val now = System.currentTimeMillis() / 60_000
        val wait = if (s.engine.clockedIn(p, now)) (p.clockInUntil - now).toInt() + 1 else (s.engine.nextNeed(p, now)?.first ?: return).coerceAtLeast(30)
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + wait * 60_000L, intent(c))
    }
}

class HollerReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val s = Store(c); if (!s.hollers) return
        val p = s.load() ?: return; val now = System.currentTimeMillis() / 60_000; val w = Words(s.lang)
        val done = News.CLOCKED_OUT in s.engine.tick(p, now); val need = s.engine.need(p, now)
        if (!done && need == Need.NONE) return
        s.save(p)
        val nm = c.getSystemService(NotificationManager::class.java); nm.createNotificationChannel(NotificationChannel("hollers", "Hollers", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(c, 2, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(1, Notification.Builder(c, "hollers").setSmallIcon(R.drawable.ic_holler).setContentTitle(w.species(p.species)).setContentText(if (done) w.clockedOut() else w.need(need, p.zone)).setContentIntent(open).setAutoCancel(true).build())
    }
}
