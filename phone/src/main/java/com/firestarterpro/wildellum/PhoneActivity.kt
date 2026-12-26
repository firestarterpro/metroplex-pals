package com.firestarterpro.wildellum

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import java.time.Instant
import java.time.ZoneId
import kotlin.random.Random

/** Saved on the phone only. */
class PhoneStore(ctx: Context) {
    private val sp = ctx.getSharedPreferences("pals", Context.MODE_PRIVATE)
    val engine = Engine { Instant.ofEpochSecond(it * 60).atZone(ZoneId.systemDefault()).hour }.also { it.sky = Weather.entries.find { w -> w.name == sp.getString("sky", null) } }
    /** Set for made-up pals in demos, so they are never saved. */
    var frozen = false
    val barn = Barn(Save.read(sp.getString("pet", null)), Species.entries.mapNotNull { k -> Save.read(sp.getString("park_$k", null))?.let { k to it } }.toMap(LinkedHashMap()), sp.getString("legacy", "") ?: "").also { it.pickAt = sp.getLong("pickAt", 0); for (k in Species.entries) Save.readAll(sp.getString("past_$k", null)).let { l -> if (l.isNotEmpty()) it.past[k] = l } }
    var book = Book(sp.getString("book", null)); private set
    fun fill(all: Boolean) { book = Book(if (all) Wild.all.joinToString(",") { "${it.id}:3" } else null); save() }
    fun save() { if (frozen) return; val e = sp.edit(); barn.pet?.let { e.putString("pet", Save.write(it)) } ?: e.remove("pet"); for (k in Species.entries) barn.parked[k]?.let { e.putString("park_$k", Save.write(it)) } ?: e.remove("park_$k"); for ((k, l) in barn.past) if (l.isEmpty()) e.remove("past_$k") else e.putString("past_$k", Save.writeAll(l)); e.putString("legacy", barn.legacy).putLong("pickAt", barn.pickAt).putString("book", book.write()).putString("sky", engine.sky?.name).apply() }
    /** This phone's own name in its requests, made up once. */
    private val me: String get() = sp.getString("me", null) ?: Random.nextInt(0x1000, 0xFFFF).toString(16).also { sp.edit().putString("me", it).apply() }
    val outbox = Outbox(me, sp.getString("outbox", null)); fun saveOutbox() = sp.edit().putString("outbox", outbox.write()).apply()
    var report: String? get() = sp.getString("report", null); set(v) = sp.edit().putString("report", v).apply()
    var pass: String? get() = sp.getString("pass", null); set(v) = sp.edit().putString("pass", v).apply()
    // One pal on every device: whether the player wants it, the code shared with the website, the newest choice anywhere, and this phone's own pal while it rests.
    /** True once the walkthrough has been shown. */
    var toured: Boolean get() = sp.getBoolean("toured", false); set(v) { if (!frozen) sp.edit().putBoolean("toured", v).apply() }
    /** True once the pop-up has been shown. It comes by itself only the first time. */
    var askedSync: Boolean get() = sp.getBoolean("askedSync", false); set(v) { if (!frozen) sp.edit().putBoolean("askedSync", v).apply() }
    /** On from the start, until the player stops it (owner, 2026-12-26). Made-up pals in demos keep to themselves. */
    var synced: Boolean get() = sp.getBoolean("synced", !frozen); set(v) { if (!frozen) sp.edit().putBoolean("synced", v).apply() }
    var code: String? get() = sp.getString("code", null); set(v) { if (!frozen) sp.edit().putString("code", v).apply() }
    /** What this phone last said its slots hold, and what the website said about its own. */
    var told: String get() = sp.getString("told", "") ?: ""; set(v) { if (!frozen) sp.edit().putString("told", v).apply() }
    var forests: String get() = sp.getString("forests", "") ?: ""; set(v) { if (!frozen) sp.edit().putString("forests", v).apply() }
    var webbed: Boolean get() = sp.getBoolean("webbed", false); set(v) { if (!frozen) sp.edit().putBoolean("webbed", v).apply() }
    var choice: Choice? get() = sp.getString("choice", null)?.split("|")?.let { Choice(it[0], it.getOrNull(1)?.toLongOrNull() ?: 0) }; set(v) { if (!frozen) sp.edit().putString("choice", v?.let { "${it.who}|${it.at}" }).apply() }
    var resting: Species? get() = Species.entries.find { it.name == sp.getString("resting", null) }; set(v) { if (!frozen) sp.edit().putString("resting", v?.name).apply() }
    fun best(k: String) = sp.getInt("best_$k", 0)
    fun recordBest(k: String, n: Int): Boolean { if (n <= best(k)) return false; if (!frozen) sp.edit().putInt("best_$k", n).apply(); return true }
    var sound: Boolean get() = sp.getBoolean("sound", true); set(v) = sp.edit().putBoolean("sound", v).apply()
    var buzz: Boolean get() = sp.getBoolean("buzz", true); set(v) = sp.edit().putBoolean("buzz", v).apply()
    var lang: Lang get() = Lang.entries[sp.getInt("lang", Lang.EN.ordinal).coerceIn(0, 2)]; set(v) = sp.edit().putInt("lang", v.ordinal).apply()
    var light: Light get() = Light.entries.find { it.name == sp.getString("light", null) } ?: Light.REAL; set(v) = sp.edit().putString("light", v.name).apply()
}

class PhoneActivity : Activity(), SensorEventListener {
    lateinit var store: PhoneStore; private set
    private lateinit var view: PhoneView
    lateinit var all: Together; private set
    val air get() = all.air
    val hands by lazy { Hands(this, { store.sound }, { store.buzz }) }
    private val sensors by lazy { getSystemService(SensorManager::class.java) }; private val main = Handler(Looper.getMainLooper())
    val report get() = all.report
    val behind get() = all.behind
    val wrist = Wrist(); val still = Still(); private val stride = Stride(); var tilt = 0f; private set
    /** True while the phone lies on a table. The watch's tilt steers then, and the phone's own does the rest of the time. */
    var lying = false; private set; private var up = 0f

    override fun onCreate(b: Bundle?) {
        super.onCreate(b); all = Together.of(this); store = all.store; if (Build.VERSION.SDK_INT >= 30) window.setDecorFitsSystemWindows(false)
        view = PhoneView(this, store); setContentView(view); all.screen = this; open(intent, b == null)
    }
    override fun onDestroy() { super.onDestroy(); if (all.screen === this) all.screen = null }
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); open(i, true) }
    private fun open(i: Intent?, fresh: Boolean) {
        // A passport in a link comes from outside. It is only ever shown, and never changes what was done here.
        i?.data?.takeIf { fresh && it.scheme == "wildellum" }?.let { if (it.host == "sync") view.invited(it.toString()) else view.stamp(it.toString()) }
        if (i == null || applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val now = System.currentTimeMillis() / 60_000
        i.getStringExtra("demo")?.let { s -> store.frozen = true; store.barn.pet = Save.read("$s;last=$now")?.also { if (it.bornAt == 0L) it.bornAt = now - 6000 } }
        view.auto = i.getBooleanExtra("auto", false); if (i.hasExtra("hour")) view.demoHour = i.getFloatExtra("hour", 12f); i.getStringExtra("open")?.let { view.demoOpen(it, i.getStringExtra("pick") ?: "") }
    }

    // ---- the watch ----
    /** False until the watch's latest word has been looked for, so a request it already answered is never called late. */
    var caughtUp = false; private set
    override fun onResume() { super.onResume(); caughtUp = false; air.listen(::hear); air.read(Paths.REPORT, { caughtUp = true }) { hear(Paths.REPORT, it) }; reach(); web.run(); view.resume(); motion(view.playing) }
    override fun onPause() { super.onPause(); main.removeCallbacks(again); main.removeCallbacks(web); view.pause(); test?.stop(); air.deaf(); sensors.unregisterListener(this); store.save() }
    private val again = Runnable { reach() }
    /** Asks the website every ten seconds while this screen is in front, so a power-up set off there is still running when it gets here. */
    private val web = object : Runnable { override fun run() { main.removeCallbacks(this); if (!view.playing) all.tell(); main.postDelayed(this, 10_000) } }
    /** Looks for the watch now, and again every so often: more often during a game, which stops talking to a watch that has gone. */
    fun reach() { main.removeCallbacks(again); air.find { if (it && !view.playing) publish(); view.invalidate() }; main.postDelayed(again, if (view.playing) 5_000 else 20_000) }
    fun publish() { all.publish() }
    /** Something was chosen or heard elsewhere. */
    fun changed() { if (all.behind) view.say(Pocket(store.lang).update); view.invalidate() }
    /** Someone set off a power-up on the website. */
    fun joined(b: Bonus) = view.join(b)
    /** The watch has spoken. What it answered is only felt while this screen is in front. */
    fun heard(r: Report, got: List<Pair<Ask, Answer>>) { view.guest(r); view.echo(r); if (view.running) for ((a, what) in got) view.answered(a, what) }
    private fun hear(path: String, text: String) {
        when (path) {
            Paths.REPORT -> all.hear(text)
            Paths.FEEL -> Feel.read(text)?.let { if (!view.late(it)) wrist.hear(it, view.gameId) }
            Paths.PONG -> test?.pong(text)
        }
    }
    fun ask(act: Do, arg: String) { all.ask(act, arg); if (air.peer == null) reach() }
    /** How long ago the watch was last known, in minutes. A watch in reach is here now, even if its pal has had no news. */
    fun since(at: Long, now: Long) = if (air.near) 0L else now - at
    /** Live play needs the watch close by. Through anything slower the messages pile up and arrive many seconds late, so then only the end of a game is sent. */
    fun sense(s: Sense) { if (air.near || s.scene == Outing.NONE) air.send(Paths.SENSE, s.write()) }

    /** Measures the link: 500 messages there and back, ten a second and then twenty. The screen stays on for it, because a sleeping app hears nothing. */
    inner class LinkTest(val done: (String) -> Unit) {
        private val times = ArrayList<Long>(); private var sent = 0; private var gap = 100L; private val lines = ArrayList<String>(); private val run = Random.nextInt(100_000); private val seen = HashSet<String>(); private var to: String? = null
        private val step = object : Runnable { override fun run() { if (test !== this@LinkTest) return; if (sent < 500) { sent++; air.send(Paths.PING, "${this@LinkTest.run}|$gap|$sent|${SystemClock.elapsedRealtime()}", to); main.postDelayed(this, gap) } else main.postDelayed({ tally() }, 2500) } }
        val progress get() = (sent + if (gap == 50L) 500 else 0) / 10
        fun start() { view.keepScreenOn = true; air.find { if (test !== this) return@find; if (it) { to = air.peer; main.post(step) } else stop() } }
        /** Ends early, with whatever was measured. */
        fun stop() { if (test !== this) return; test = null; view.keepScreenOn = false; done(lines.joinToString("\n")) }
        fun pong(s: String) { val p = s.split("|"); if (p.size == 4 && p[0] == "$run" && p[1] == "$gap" && seen.add("${p[1]}-${p[2]}")) times += SystemClock.elapsedRealtime() - (p[3].toLongOrNull() ?: return) }
        private fun tally() { if (test !== this) return; times.sort(); lines += if (times.isEmpty()) "${1000 / gap}/s: nothing came back" else "${1000 / gap}/s: median ${times[times.size / 2]} ms, slowest 5% over ${times[(times.size * 95 / 100).coerceAtMost(times.size - 1)]} ms, lost ${500 - times.size} of 500"
            android.util.Log.i("PalsLink", lines.last()); if (gap == 100L) { gap = 50; sent = 0; times.clear(); main.post(step) } else stop() }
    }
    var test: LinkTest? = null; private set
    fun testLink(done: (String) -> Unit) { if (test == null) test = LinkTest(done).also { it.start() } }

    // ---- motion, only while a game is open ----
    fun motion(on: Boolean) { sensors.unregisterListener(this); if (on) sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { last = 0; sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } }
    private var last = 0L
    override fun onSensorChanged(e: SensorEvent) {
        val dt = if (last == 0L) .02f else ((e.timestamp - last) / 1e9f).coerceIn(0f, .2f); last = e.timestamp; still.hear(e.values[0], e.values[1], e.values[2], dt, SystemClock.elapsedRealtime() < hands.quietAt)
        if (SystemClock.elapsedRealtime() > hands.quietAt && stride.hear(e.values[0], e.values[1], e.values[2], dt) > 0) view.stepped()
        up = up * .9f + e.values[2] * .1f; lying = up > 9.3f; val x = e.values[0]; tilt = tilt * .7f + (if (kotlin.math.abs(x) < .7f) 0f else x) * .3f
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    // ---- the screen ----
    /** Turns the phone sideways for the wide games and hides the system bars. */
    fun sideways(on: Boolean) {
        requestedOrientation = if (on) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        window.insetsController?.let { it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE; if (on) it.hide(WindowInsets.Type.systemBars()) else it.show(WindowInsets.Type.systemBars()) }
    }
    private var trap: OnBackInvokedCallback? = null
    fun backTrap(on: Boolean) {
        if (Build.VERSION.SDK_INT < 33 || on == (trap != null)) return
        trap?.let { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(it) }; trap = null
        if (on) trap = OnBackInvokedCallback { view.back() }.also { onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, it) }
    }
    @Deprecated("Used before Android 13") override fun onBackPressed() { if (!view.back()) finish() }

    fun copy(s: String) = getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Wild Ellum passport", s))
    /** Reads the clipboard, only when the stamp button is tapped. */
    fun pasted(): String = getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
    fun openSite(what: String) { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.SITE + "/#" + what))) } catch (e: android.content.ActivityNotFoundException) { android.util.Log.w("Pals", "No browser") } }
}
