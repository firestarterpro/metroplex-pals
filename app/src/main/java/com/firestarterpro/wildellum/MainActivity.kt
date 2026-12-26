package com.firestarterpro.wildellum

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
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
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
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

/** Saved on the watch. Only the pals ever leave it, and only for the player's own phone once its app has been heard from: see [Phone]. */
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
    /** Every pal here, with the requests already dealt with. A screen passes the pal it holds, which can be ahead of the saved one. */
    fun barn(out: Pet? = load()) = Barn(out, Species.entries.mapNotNull { k -> parked(k)?.let { k to it } }.toMap(LinkedHashMap()), legacy).also { it.readDone(sp.getString("done", null)); it.tell(news()); it.pickAt = pickAt; for (k in Species.entries) lives(k).let { l -> if (l.isNotEmpty()) it.past[k] = l } }
    /** The lives a slot had before its pal was started over. */
    fun lives(k: Species): MutableList<Pet> = if (frozen) ArrayList() else Save.readAll(sp.getString("past_$k", null))
    /** When the pal that is out was chosen, in milliseconds. The newest choice on any device wins, so a clock that was put back must not make a new one look old. */
    val pickAt: Long get() = sp.getLong("pickAt", 0)
    fun picked() { if (!frozen) sp.edit().putLong("pickAt", maxOf(System.currentTimeMillis(), pickAt + 1)).apply() }
    /** True once the walkthrough has been seen or skipped. */
    var toured: Boolean get() = sp.getBoolean("toured", false); set(v) { if (!frozen) sp.edit().putBoolean("toured", v).apply() }
    var synced: Boolean get() = sp.getBoolean("synced", false); set(v) { if (!frozen) sp.edit().putBoolean("synced", v).apply() }
    private fun news() = sp.getString("news", "").orEmpty().split(",").mapNotNull { n -> News.entries.find { it.name == n } }
    /** What happened to the pal while no screen was open. It is told once. */
    fun takeNews(): List<News> = if (frozen) emptyList() else news().also { if (it.isNotEmpty()) sp.edit().remove("news").apply() }
    fun keepNews(n: List<News>) { if (!frozen && n.isNotEmpty()) sp.edit().putString("news", (news() - n.toSet() + n).joinToString(",")).apply() }
    /** The whole barn in one write, so a restart in between can never count a request twice. It is on the disk before the phone hears the answer. */
    fun save(b: Barn) {
        if (frozen) return
        val e = sp.edit(); b.pet?.let { e.putString("pet", Save.write(it)) } ?: e.remove("pet"); for (k in Species.entries) b.parked[k]?.let { e.putString("park_$k", Save.write(it)) } ?: e.remove("park_$k")
        for ((k, l) in b.past) if (l.isEmpty()) e.remove("past_$k") else e.putString("past_$k", Save.writeAll(l))
        e.putString("legacy", b.legacy).putLong("pickAt", b.pickAt).putString("done", b.doneText()).putString("news", b.news.joinToString(",")).commit()
    }
    /** When the phone brings out another pal, the one that leaves gets its workout minutes first if the workout cannot go on: an egg cannot run, and one left open for three hours is long over. */
    fun cool(was: Pet?, b: Barn) { if (sweatFrom == 0L || was == null || was === b.pet || b.pet?.stage != Stage.EGG && System.currentTimeMillis() / 60_000 - sweatSeen <= 180) return; engine.workout(was, (sweatSeen - sweatFrom).coerceIn(0, 600).toInt()); sweat(0, 0) }
    /** True once a phone's requests have been heard. Until then nothing is ever sent. */
    var paired: Boolean get() = sp.getBoolean("paired", false); set(v) { if (!frozen) sp.edit().putBoolean("paired", v).apply() }
    /** The wild animals that live on the phone's ranch, as it last said. */
    var friends: List<String> get() = if (frozen) emptyList() else sp.getString("friends", "").orEmpty().split(",").filter { it.isNotEmpty() }; set(v) { if (!frozen) sp.edit().putString("friends", v.joinToString(",")).apply() }
    /** Numbers the reports. It keeps up with the clock, so it only goes up even if the app is removed and put back. */
    fun nextSeq(): Long = maxOf(sp.getLong("seq", 0) + 1, System.currentTimeMillis()).also { sp.edit().putLong("seq", it).apply() }
    /** The last game on the phone that this watch knew about, so each is offered once at most. */
    var offered: Long get() = sp.getLong("offered", 0); set(v) { if (!frozen) sp.edit().putLong("offered", v).apply() }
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
    private var trap: OnBackInvokedCallback? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); store = Store(this); view = GameView(this, store); Phone.screen = view
        if (phone) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT // Tilting is a control, so the picture must not turn with it.
        setContentView(view, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER)); demo(intent)
        if (b == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) alert(intent)
        if (store.spot) Spots.watch(this, true)
        Phone.catchUp(this)
    }
    override fun onDestroy() { super.onDestroy(); if (Phone.screen === view) Phone.screen = null }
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
        super.onResume(); getSystemService(NotificationManager::class.java).let { for (id in listOf(1, Seasons.ID, Spots.ID, Phone.ID)) it.cancel(id) }; Hollers.cancel(this); view.resume(); listen()
        Seasons.schedule(this, store); Phone.report(this)
    }
    private fun listen() {
        if (store.steps && allowed(Manifest.permission.ACTIVITY_RECOGNITION)) sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        if (view.mode == GameView.Mode.WORKOUT) pulse(true)
    }
    override fun onPause() { super.onPause(); sensors.unregisterListener(this); view.hinted(); view.pause(); if (store.hollers && !store.frozen) Hollers.schedule(this, store); Phone.report(this, true) }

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
    private var movedAt = 0L
    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_HEART_RATE) { if (e.accuracy > SensorManager.SENSOR_STATUS_UNRELIABLE) view.heart.hear(e.values[0].roundToInt()); return }
        if (e.sensor.type == Sensor.TYPE_STEP_DETECTOR) { view.dash.steps(1f); return }
        if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) { val x = e.values[0]; view.tilt = view.tilt * .7f + (if (kotlin.math.abs(x) < .7f) 0f else x) * .3f
            if (view.mode == GameView.Mode.ALONG) { view.still.hear(x, e.values[1], e.values[2], ((e.timestamp - movedAt) / 1e9f).coerceIn(0f, .2f), buzzing); movedAt = e.timestamp }; return }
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

    // ---- sound and touch ----
    private val hands by lazy { Hands(this, { store.sound }, { store.buzz }) }
    fun sing(notes: List<Note>) = hands.sing(notes)
    fun sfx(name: String, fallback: List<Note>) = hands.sfx(name, fallback)
    fun buzz(b: Buzz) = hands.buzz(b)
    /** True until the last buzz is over. It shakes the motion sensor. */
    val buzzing get() = SystemClock.elapsedRealtime() < hands.quietAt
}

/** The watch's end of the link to the player's phone, all of it on the main thread. The other end is PhoneActivity, and the rules are in the core's Link.kt and Care.kt. */
object Phone {
    const val ID = 5
    private const val GAP = 2000L
    private val main = Handler(Looper.getMainLooper()); private var air: Air? = null; private var node: String? = null
    private fun air(c: Context) = air ?: Air(c).also { air = it }
    /** The screen, from when it is made until it is gone, because it keeps its pal in memory all that time. Requests go to that pal and never to a second copy. */
    var screen: GameView? = null
    /** What the wrist last told the phone. Kept here so the totals go on if the screen is made again during a game. */
    var felt: Feel? = null; private set

    /** Reads what the phone left before this app was put on the watch. Only the newest is kept, and whatever was dealt with before does not count again. */
    fun catchUp(c: Context) { val a = c.applicationContext; air(a).read(Paths.ASKS) { asked(a, it) } }
    fun asked(c: Context, text: String) {
        val v = screen; val s = v?.store ?: Store(c); if (Wire.newer(text) && v?.running == true) v.say(Pocket(s.lang).update); if (s.frozen || Wire.read(text) == null) return
        val asks = Outbox.read(text); val first = !s.paired; if (first) s.paired = true; Outbox.sync(text).let { if (it != s.synced) { s.synced = it; if (it) v?.joined() } }; Outbox.friends(text).let { if (it != s.friends) s.friends = it }
        if (asks.isNotEmpty()) {
            if (v != null) v.asked(asks) else { val b = s.barn(); val was = b.pet; if (Care(s.engine).work(b, asks, System.currentTimeMillis() / 60_000)) { s.cool(was, b); s.save(b) } }
            // The same as when the app is opened and left: the old alert is out of date, and the next one is worked out again.
            if (v?.running != true) { c.getSystemService(NotificationManager::class.java).cancel(1); if (s.hollers) Hollers.schedule(c, s) }
        }
        if (first || asks.isNotEmpty()) report(c, true)
    }

    private var toldAt = 0L; private var due = false
    /** The report on its way out, so a service that is about to end can wait for it. */
    @Volatile var sent: Task<*>? = null; private set
    /** Leaves the phone a fresh copy of the pals, at most one every two seconds. One that comes too soon waits, so the last change always gets there. Answers, and the last word before the app closes, go `now`: nothing may run here later. */
    fun report(c: Context, now: Boolean = false) {
        val v = screen; val s = v?.store ?: Store(c); if (due && !now || s.frozen || !s.paired) return
        val a = c.applicationContext; val t = SystemClock.elapsedRealtime(); val wait = if (now || toldAt == 0L) 0 else toldAt + GAP - t
        if (wait > 0) { due = true; main.postDelayed({ due = false; report(a) }, wait); return }
        toldAt = t; sent = air(a).publish(Paths.REPORT, Report.of(if (v != null) s.barn(v.pet).also { it.show = v.shown } else s.barn(), s.nextSeq(), System.currentTimeMillis() / 60_000).write())
    }

    /** Sends the wrist's side of a game. It never holds a heart rate. */
    fun feel(c: Context, f: Feel) { felt = f; air(c).send(Paths.FEEL, f.write(), node) }
    fun sense(c: Context, s: Sense, from: String) {
        val v = screen; if (v?.store?.frozen == true) return; node = from; val here = v?.running == true; if (here) v?.sense(s)
        val nm = c.getSystemService(NotificationManager::class.java); if (s.scene == Outing.NONE) { if (!here) nm.cancel(ID); return }
        if (s.game == offer) return; offer = s.game
        val st = v?.store ?: Store(c); if (st.offered == s.game) return; st.offered = s.game
        if (here || !st.paired || !nm.areNotificationsEnabled()) return
        val w = Pocket(st.lang); Alerts.post(c, ID, "Phone games", w.along, w.alongTap, Intent(c, MainActivity::class.java), 120_000, quiet = true)
    }
    /** The same as the saved one, because messages come ten times a second. */
    private var offer = 0L
}

/** Android starts this when the phone leaves requests or sends a message, even while the app is closed. */
class PhoneService : WearableListenerService() {
    private val main by lazy { Handler(mainLooper) }; private val air by lazy { Air(this) }
    override fun onDataChanged(all: DataEventBuffer) {
        for (e in all) if (e.type == DataEvent.TYPE_CHANGED && e.dataItem.uri.path == Paths.ASKS) {
            val text = String(e.dataItem.data ?: continue); val over = CountDownLatch(1)
            // Waits until it is done and saved, because Android may close the app once this returns.
            main.post { try { Phone.asked(this, text) } finally { over.countDown() } }; over.await(5, TimeUnit.SECONDS)
            try { Phone.sent?.let { Tasks.await(it, 3, TimeUnit.SECONDS) } } catch (e: Exception) { Log.w("Pals", "Answer still on its way: ${e.message}") }
        }
    }
    override fun onMessageReceived(e: MessageEvent) {
        when (e.path) {
            Paths.PING -> air.send(Paths.PONG, String(e.data), e.sourceNodeId)
            Paths.SENSE -> { val s = Sense.read(String(e.data)) ?: return; val from = e.sourceNodeId; main.post { Phone.sense(this, s, from) } }
        }
    }
}

/** One gentle notification when the pet will next want something. The next one waits until the app has been opened again. */
object Hollers {
    private fun intent(c: Context) = PendingIntent.getBroadcast(c, 1, Intent(c, HollerReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    fun cancel(c: Context) = c.getSystemService(AlarmManager::class.java).cancel(intent(c))
    fun schedule(c: Context, s: Store) {
        val p = s.load() ?: return; val now = System.currentTimeMillis() / 60_000
        val wait = s.engine.nextAlert(p, now) ?: return
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + wait * 60_000L, intent(c))
    }
}

class HollerReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        // A screen that was left open still holds the pal, so it is that one that gets older and never a second copy.
        val v = Phone.screen?.takeIf { !it.store.frozen }; if (v?.running == true) return
        val s = v?.store ?: Store(c); if (!s.hollers) return
        val p = (if (v != null) v.pet else s.load()) ?: return; val now = System.currentTimeMillis() / 60_000; val w = Words(s.lang)
        val news = s.engine.tick(p, now); val done = News.CLOCKED_OUT in news; val need = s.engine.need(p, now)
        s.save(p); s.keepNews(news - News.CLOCKED_OUT)
        if (!done && need == Need.NONE) { Hollers.schedule(c, s); return }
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
    fun post(c: Context, id: Int, channel: String, title: String, text: String, open: Intent, forMs: Long = 0, quiet: Boolean = false) {
        val nm = c.getSystemService(NotificationManager::class.java); val name = channel.lowercase(); nm.createNotificationChannel(NotificationChannel(name, channel, if (quiet) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT))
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
