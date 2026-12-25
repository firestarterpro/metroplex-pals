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
import android.content.pm.ActivityInfo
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
import android.os.Handler
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.VibrationEffect.Composition
import android.os.Vibrator
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.health.services.client.HealthServices
import androidx.health.services.client.PassiveListenerService
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.PassiveListenerConfig
import androidx.health.services.client.data.UserActivityInfo
import androidx.health.services.client.data.UserActivityState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/** Saved on the watch only. Nothing leaves it. */
class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("pals", Context.MODE_PRIVATE)
    val engine = Engine { Instant.ofEpochSecond(it * 60).atZone(ZoneId.systemDefault()).hour }.also { it.sky = Weather.entries.find { w -> w.name == sp.getString("sky", null) } }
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
    // What the player chose. A demo shows its own choices and never changes these.
    var scenery: Scenery get() = Scenery.read(sp.getString("scenery", null)); set(v) { if (!frozen) sp.edit().putString("scenery", v.code).apply() }
    var light: Light get() = Light.entries.find { it.name == sp.getString("light", null) } ?: Light.REAL; set(v) { if (!frozen) sp.edit().putString("light", v.name).apply() }
    fun saveSky() { if (!frozen) sp.edit().putString("sky", engine.sky?.name).apply() }
    var seasons: Boolean get() = sp.getBoolean("seasons", false); set(v) = sp.edit().putBoolean("seasons", v).apply()
    /** True the first time a season is met. It is remembered, so each is announced once. */
    fun firstSight(key: String): Boolean { val told = Season.tell(sp.getString("seasonsTold", "") ?: "", key) ?: return false; if (!frozen) sp.edit().putString("seasonsTold", told).apply(); return true }
    /** Spotting workouts: the switch, the last ten minutes of steps, and when it last asked. */
    var spot: Boolean get() = sp.getBoolean("spot", false); set(v) = sp.edit().putBoolean("spot", v).apply()
    var spotLog: String get() = sp.getString("spotLog", "") ?: ""; set(v) = sp.edit().putString("spotLog", v).apply()
    var spotAt: Long get() = sp.getLong("spotAt", 0); set(v) = sp.edit().putLong("spotAt", v).apply()
    /** The workout that is going on, in epoch minutes: when it began (0 for none) and when it was last on screen. */
    val sweatFrom: Long get() = if (frozen) 0 else sp.getLong("sweatFrom", 0)
    val sweatSeen: Long get() = sp.getLong("sweatSeen", 0)
    fun sweat(from: Long, seen: Long) { if (!frozen && (from != sweatFrom || seen != sweatSeen)) sp.edit().putLong("sweatFrom", from).putLong("sweatSeen", seen).apply() }
    var hint: Int get() = sp.getInt("hint", 1); set(v) = sp.edit().putInt("hint", v).apply()
}

class MainActivity : Activity(), SensorEventListener {
    /** The same game on a phone: a round window, and touch where the watch has its crown. */
    val phone by lazy { !packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH) }
    private lateinit var store: Store
    private lateinit var view: GameView
    private val sensors by lazy { getSystemService(SensorManager::class.java) }
    private val vib by lazy { getSystemService(Vibrator::class.java) }
    private var trap: OnBackInvokedCallback? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); store = Store(this); view = GameView(this, store)
        if (phone) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT // Tilting is a control, so the picture must not turn with it.
        setContentView(view, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)); demo(intent)
        if (b == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) alert(intent)
        if (store.spot) Spots.watch(this, true)
    }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); demo(i); alert(i) }
    /** Opens what an alert was about. */
    private fun alert(i: Intent?) { when (i?.getStringExtra("go")) { "scenery" -> view.openScenery(); "workout" -> workout(i.getLongExtra("since", 0)) } }

    /** Debug builds only: show a made-up pet for screenshots and videos without touching the real one. */
    private fun demo(i: Intent?) {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val now = System.currentTimeMillis() / 60_000
        i?.getStringExtra("demo")?.let { s -> store.frozen = true; view.pet = Save.read("$s;last=$now")?.also { if (it.bornAt == 0L) it.bornAt = now - 6000; if (it.clockInUntil == 1L) it.clockInUntil = now + 25 }; view.mode = if (view.pet == null) GameView.Mode.PICK else GameView.Mode.HOME; store.hint = 0 }
        view.autoplay = i?.getBooleanExtra("auto", false) == true; i?.getFloatExtra("act", -1f)?.let { view.demoAct = it }
        if (i?.hasExtra("hour") == true) view.demoHour = i.getFloatExtra("hour", 12f)
        if (store.frozen && i != null) { view.scenery = Scenery.read(i.getStringExtra("scenery")); view.light = Light.valueOf(i.getStringExtra("light") ?: "REAL"); view.demoDay = if (i.hasExtra("md")) i.getIntExtra("md", 101) else 805 }
        view.demoBpm = i?.getIntExtra("bpm", 0) ?: 0; view.demoSteps = i?.getFloatExtra("pace", 0f) ?: 0f
        i?.getStringExtra("open")?.let { view.demoOpen(it, i.getIntExtra("pick", 0)) }
    }

    override fun onResume() {
        super.onResume(); getSystemService(NotificationManager::class.java).let { for (id in listOf(1, Seasons.ID, Spots.ID)) it.cancel(id) }; Hollers.cancel(this); view.resume(); listen()
        Seasons.schedule(this, store)
    }
    private fun listen() {
        if (store.steps && allowed(Manifest.permission.ACTIVITY_RECOGNITION)) sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        if (view.mode == GameView.Mode.WORKOUT) pulse(true)
    }
    override fun onPause() { super.onPause(); sensors.unregisterListener(this); view.hinted(); view.pause(); if (store.hollers && !store.frozen) Hollers.schedule(this, store) }

    // ---- sensors ----
    fun tiltOn(on: Boolean) {
        val a = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        if (on) sensors.registerListener(this, a, SensorManager.SENSOR_DELAY_GAME) else sensors.unregisterListener(this, a)
        view.tilt = 0f; if (!on) view.hinted()
    }
    private val heartPermission = if (Build.VERSION.SDK_INT >= 36) "android.permission.health.READ_HEART_RATE" else Manifest.permission.BODY_SENSORS
    /** False when there is no pulse to follow: no sensor, or the player said no. */
    var feeling = false; private set
    /** Reads the heart rate only while a workout is on screen. It is used to draw the pal and then forgotten. */
    fun pulse(on: Boolean) {
        val h = sensors.getDefaultSensor(Sensor.TYPE_HEART_RATE); if (h != null && !on) sensors.unregisterListener(this, h)
        feeling = on && h != null && allowed(heartPermission) && sensors.registerListener(this, h, SensorManager.SENSOR_DELAY_NORMAL)
        if (on && !feeling) android.util.Log.i("Pals", "No pulse: sensor ${if (h == null) "missing" else "found"}, ${if (allowed(heartPermission)) "allowed" else "not allowed"}")
        val s = sensors.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR) ?: return
        if (!on) sensors.unregisterListener(this, s) else if (allowed(Manifest.permission.ACTIVITY_RECOGNITION)) sensors.registerListener(this, s, SensorManager.SENSOR_DELAY_GAME)
    }
    private var since = 0L
    /** Asks for the heart rate and steps the first time. A workout goes ahead without them too. */
    fun workout(from: Long = 0) {
        since = from
        val need = listOf(PackageManager.FEATURE_SENSOR_HEART_RATE to heartPermission, PackageManager.FEATURE_SENSOR_STEP_DETECTOR to Manifest.permission.ACTIVITY_RECOGNITION).filter { (has, p) -> packageManager.hasSystemFeature(has) && !allowed(p) }.map { it.second }
        if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 3) else view.startWorkout(from)
    }
    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_HEART_RATE) { if (e.accuracy > SensorManager.SENSOR_STATUS_UNRELIABLE) view.heart.hear(e.values[0].roundToInt()); return }
        if (e.sensor.type == Sensor.TYPE_STEP_DETECTOR) { view.dash.steps(1f); return }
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
        else if (!allowed(Manifest.permission.ACTIVITY_RECOGNITION)) requestPermissions(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION), 2) else { store.stepBase = -1f; store.steps = true; listen() }
    }
    fun toggleSeasons() {
        if (!store.seasons && Build.VERSION.SDK_INT >= 33 && !allowed(Manifest.permission.POST_NOTIFICATIONS)) { requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 4); return }
        store.seasons = !store.seasons; Seasons.schedule(this, store)
    }
    fun toggleSpot() {
        val need = (listOf(Manifest.permission.ACTIVITY_RECOGNITION) + if (Build.VERSION.SDK_INT >= 33) listOf(Manifest.permission.POST_NOTIFICATIONS) else emptyList()).filter { !allowed(it) }
        if (!store.spot && need.isNotEmpty()) { requestPermissions(need.toTypedArray(), 5); return }
        store.spot = !store.spot; store.spotLog = ""; Spots.watch(this, store.spot)
    }
    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) {
        if (code == 3) { view.startWorkout(since); return }
        if (r.isNotEmpty() && r.all { it == PackageManager.PERMISSION_GRANTED }) when (code) { 1 -> store.hollers = true; 2 -> { store.stepBase = -1f; store.steps = true }; 4 -> toggleSeasons(); 5 -> toggleSpot() }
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

/** Tells the player when a holiday season starts, once each. */
object Seasons {
    const val ID = 3
    private fun intent(c: Context) = PendingIntent.getBroadcast(c, 3, Intent(c, WakeReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    /** Sets the alarm for the next season, at ten in the morning. */
    fun schedule(c: Context, s: Store) {
        val alarms = c.getSystemService(AlarmManager::class.java); if (!s.seasons) { alarms.cancel(intent(c)); return }
        val today = LocalDate.now(); val md = Season.nextStart(today.monthValue * 100 + today.dayOfMonth)
        val day = LocalDate.of(today.year, md / 100, md % 100).let { if (it.isAfter(today)) it else it.plusYears(1) }
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, day.atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), intent(c))
    }
    fun tell(c: Context, s: Store) {
        val today = LocalDate.now(); val md = today.monthValue * 100 + today.dayOfMonth; val key = Season.key(md, today.year) ?: return
        if (!s.seasons || !c.getSystemService(NotificationManager::class.java).areNotificationsEnabled() || !s.firstSight(key)) return
        val w = Words(s.lang)
        Alerts.post(c, ID, "Seasons", w.seasonHere(Season.on(md)!!), w.seasonMore(), Intent(c, MainActivity::class.java).putExtra("go", "scenery"))
    }
}

object Alerts {
    fun post(c: Context, id: Int, channel: String, title: String, text: String, open: Intent, forMs: Long = 0) {
        val nm = c.getSystemService(NotificationManager::class.java); val name = channel.lowercase(); nm.createNotificationChannel(NotificationChannel(name, channel, NotificationManager.IMPORTANCE_DEFAULT))
        val tap = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(id, Notification.Builder(c, name).setSmallIcon(R.drawable.ic_holler).setContentTitle(title).setContentText(text).setContentIntent(tap).setAutoCancel(true).apply { if (forMs > 0) setTimeoutAfter(forMs) }.build())
    }
}

/** Runs on the season alarm, and sets every alert again after a restart or an update. */
class WakeReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val s = Store(c); Seasons.tell(c, s); Seasons.schedule(c, s)
        if (i.action == null) return
        if (s.hollers) Hollers.schedule(c, s)
        if (s.spot) { val wait = goAsync(); val over = AtomicBoolean(); val end = { if (over.compareAndSet(false, true)) wait.finish() }; Spots.watch(c, true, end); Handler(c.mainLooper).postDelayed(end, 8000) }
    }
}

/** Offers to join a workout. The watch says when an app is tracking one; brisk walks and runs that nothing tracks are noticed from step counts. */
object Spots {
    const val ID = 4
    private const val REST = 3 * 3_600_000L; private const val FRESH = 30 * 60_000L
    fun watch(c: Context, on: Boolean, done: () -> Unit = {}) {
        try {
            val health = HealthServices.getClient(c).passiveMonitoringClient
            val f = if (on) health.setPassiveListenerServiceAsync(SpotService::class.java, PassiveListenerConfig.builder().setDataTypes(setOf(DataType.STEPS)).setShouldUserActivityInfoBeRequested(true).build()) else health.clearPassiveListenerServiceAsync()
            f.addListener({ try { f.get() } catch (e: Exception) { android.util.Log.w("Pals", "Workout spotting: ${e.message}") }; done() }, { it.run() })
        } catch (e: Exception) { android.util.Log.w("Pals", "Workout spotting: ${e.message}"); done() }
    }
    /** Asks at most once every three hours, and not when a workout is already on here. */
    fun tell(c: Context, s: Store, since: Long) {
        val now = System.currentTimeMillis(); val p = s.load() ?: return
        if (!s.spot || p.stage == Stage.EGG || s.sweatFrom > 0 || now - s.spotAt < REST || now - since > 2 * FRESH) return
        s.spotAt = now; val w = Words(s.lang)
        Alerts.post(c, ID, "Workouts", w.workout(p.zone), w.spotted(w.species(p.species)), Intent(c, MainActivity::class.java).putExtra("go", "workout").putExtra("since", since / 60_000), FRESH)
    }
}

class SpotService : PassiveListenerService() {
    override fun onUserActivityInfoReceived(info: UserActivityInfo) { if (info.userActivityState == UserActivityState.USER_ACTIVITY_EXERCISE) Spots.tell(this, Store(this), info.stateChangeTime.toEpochMilli()) }
    override fun onNewDataPointsReceived(dataPoints: DataPointContainer) {
        val s = Store(this); if (!s.spot) return
        val now = System.currentTimeMillis(); val boot = Instant.ofEpochMilli(now - SystemClock.elapsedRealtime()); var log = s.spotLog; var end = 0L
        for (d in dataPoints.getData(DataType.STEPS)) { val to = d.getEndInstant(boot).toEpochMilli(); log = Spotter.add(log, d.getStartInstant(boot).toEpochMilli(), to, d.value); end = maxOf(end, to) }
        s.spotLog = log
        // Counts can arrive late, in a bunch. A walk that is long over is not worth asking about.
        if (now - end < Spotter.WINDOW && Spotter.brisk(log, end)) Spots.tell(this, s, end - Spotter.WINDOW)
    }
}

/** What the app reads and why. */
class PrivacyActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b); val side = resources.displayMetrics.widthPixels / 7
        setContentView(ScrollView(this).apply { addView(TextView(this@PrivacyActivity).apply { text = Words(Store(this@PrivacyActivity).lang).privacy(); textSize = 15f; setTextColor(-1); setPadding(side, side * 2, side, side * 2) }) })
    }
}
