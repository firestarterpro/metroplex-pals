package com.firestarterpro.wildellum

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import java.security.SecureRandom
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.random.asKotlinRandom

/** Keeps one animal on the watch, this phone and the website, from the start and until the player stops it. All of it runs on the main thread except the wait for the website. The rules are in the core's Together.kt. */
class Together private constructor(c: Context, val store: PhoneStore) {
    companion object {
        private var one: Together? = null
        /** The same one for the screen and for the service that hears the watch while the app is closed, so neither writes over the other. Made-up pals in demos get their own. */
        fun of(c: Context): Together = one?.takeIf { !it.store.frozen } ?: Together(c.applicationContext, PhoneStore(c.applicationContext)).also { one = it }
        val site = BuildConfig.SITE.isNotEmpty()
    }
    val air = Air(c); private val main = Handler(Looper.getMainLooper()); private val pool = Executors.newSingleThreadExecutor { Thread(it, "Website").apply { isDaemon = true } }
    val herd = Herd(store.choice); val share = Share(store.told, store.forests); private val care = Care(store.engine)
    /** The open screen, which wants to know when something changes. */
    var screen: PhoneActivity? = null
    /** The watch's last word on its pal, kept so it can be shown while the watch is away. */
    var report: Report? = Report.read(store.report); private set
    /** True when the watch has a newer app, whose words this one cannot read. */
    var behind = false; private set
    /** True while the watch's pal is the one everybody shares. This phone's own pals rest then, and nothing happens to them. */
    val linked get() = store.synced && report?.let { it.knows && !it.fresh } == true
    /** When the website last answered, by the clock since the phone started. */
    private var webAt = 0L
    /** True while there is something new that the website has not been told. */
    private var unsent = false
    /** True once a browser has joined in, as far as this phone can tell: it was opened from here, it sent the code, or a pal was picked there. */
    val web get() = store.webbed
    private val now get() = System.currentTimeMillis() / 60_000

    init { if (store.synced && !store.frozen && learn(report)) store.choice = herd.choice; settle() }
    private fun learn(r: Report?) = herd.hear(r?.choice) || herd.lend(r, store.barn.pet, store.barn.pickAt)

    // ---- the watch ----
    /** Leaves every unanswered request, and who lives on the ranch, for the watch. Safe to do as often as you like. */
    fun publish(): Task<*>? { store.saveOutbox(); return if (store.frozen) null else air.publish(Paths.ASKS, store.outbox.write(store.book.friends, store.synced)).also { sent = it } }
    /** The last word on its way out, so a service that is about to end can wait for it. */
    @Volatile var sent: Task<*>? = null; private set
    fun ask(act: Do, arg: String) { store.outbox.add(act, arg, now); publish() }
    /** Takes in a report. It may be heard twice, by the screen and by the service, and counts once. */
    fun hear(text: String) {
        val r = Report.read(text) ?: run { if (Wire.newer(text)) { behind = true; screen?.changed() }; return }
        behind = false; val got = store.outbox.hear(r) ?: return
        report = r; store.report = text; val new = store.synced && learn(r); settle(); if (new) store.choice = herd.choice
        val shown = store.synced && share.watch(r.show, System.currentTimeMillis()); if (new || shown) { unsent = true; tell() }
        screen?.heard(r, got); if (!owe() && got.isNotEmpty()) publish()
    }

    // ---- choosing ----
    /** The player picked a pal on this phone, for everyone. */
    fun choose(k: Species, look: Look) { val c = herd.choose(k, System.currentTimeMillis()); store.choice = c; unsent = true; if (linked) ask(Do.SWAP, c.ask(look)) else { mine(c, look); owe() }; tell() }
    private fun mine(c: Choice, look: Look) { care.apply(store.barn, Ask("me", Do.SWAP, c.ask(look), now), now); store.save(); screen?.changed() }
    /** The player set off a power-up on this phone. The watch hears of it through the request, and this tells the website. */
    fun show(b: Bonus) { if (!store.synced || store.frozen) return; share.set(b, System.currentTimeMillis()); unsent = true; tell() }
    /** One was set off on the website. The shared pal gets its good once, wherever that pal is, and both screens join in if they are free. */
    private fun join(b: Bonus) { if (linked) ask(Do.BONUS, b.name) else if (store.barn.pet != null) { care.apply(store.barn, Ask("web", Do.BONUS, b.name, now), now); store.save() }; screen?.joined(b) }
    /** Brings out the pal that was chosen last, wherever that was. True when the watch was asked. */
    private fun owe(): Boolean {
        if (!store.synced || store.frozen) return false
        if (!linked) herd.owed(store.barn.pet?.species, store.barn.pickAt)?.let { mine(it, Choice.ELSEWHERE) }
        val r = report?.takeIf { it.knows } ?: return false
        val c = herd.owed(r.pet?.species, r.pickAt) ?: return false
        if (store.outbox.waiting.any { it.act == Do.SWAP && it.arg.endsWith(":${c.at}") }) return false
        ask(Do.SWAP, c.ask(c.species?.let { store.barn.find(it) })); return true
    }
    /** Lets this phone's own pal rest while the watch's is shared, and brings it back afterwards. Time stands still for it meanwhile. */
    private fun settle() {
        if (store.frozen) return; val b = store.barn; val p = b.pet
        if (linked && p != null) { store.engine.tick(p, now); b.parked[p.species] = p; b.pet = null; b.news.clear(); store.resting = p.species; store.save() }
        else if (!linked && p == null) store.resting?.let { k -> b.pet = b.parked.remove(k)?.let { store.engine.fetch(it, now, b.legacy) }; store.resting = null; store.save() }
    }

    /** The player said yes. `k` is the pal that comes along, or null when there is none yet. `code` came from the website. */
    fun join(k: Species?, code: String? = null) {
        if (code != null) { if (code != store.code) webAt = 0; store.webbed = true; store.code = code }
        store.synced = true; if (k != null) { store.choice = herd.choose(k, System.currentTimeMillis()) }; settle(); if (!owe()) publish(); tell(); screen?.changed()
    }
    /** Makes the code that lets the website join. Nothing goes over the internet before this. */
    fun open() { if (!store.synced || store.code != null || !site || store.frozen) return; store.code = Code.make(SecureRandom().asKotlinRandom()); if (herd.choice == null) store.barn.pet?.let { store.choice = herd.choose(it.species, System.currentTimeMillis()) }; tell(); screen?.changed() }
    /** Back to a pal on each device. The website forgets the code when nobody has used it for a while. */
    fun part() { store.synced = false; store.code = null; store.choice = null; herd.choice = null; share.web = ""; store.forests = ""; store.webbed = false; webAt = 0; settle(); publish(); screen?.changed() }

    // ---- the website ----
    /** Tells the website what was chosen and hears what was chosen there. `done` always comes, on the main thread. */
    fun tell(done: () -> Unit = {}) {
        val code = store.code; if (!store.synced || code == null || !site || store.frozen) { done(); return }; val mine = herd.choice; val ms = System.currentTimeMillis()
        share.slots(if (linked) report?.slots.orEmpty() else store.barn.slots(), ms); val more = share.out(ms); unsent = false
        pool.execute { val a = Site(BuildConfig.SITE).swap(code, mine, more); main.post {
            if (a == null) unsent = true
            if (a != null && store.code == code) { webAt = SystemClock.elapsedRealtime(); val b = share.hear(a, more); store.told = share.app; store.forests = share.web; if (herd.hear(a.choice)) { store.choice = herd.choice; store.webbed = true; owe() }; b?.let { join(it) }; screen?.changed() }
            done() } }
    }
    /** The same, unless the website was asked in the last minute and there is nothing new to say. */
    fun look(done: () -> Unit = {}) { if (!unsent && webAt > 0 && SystemClock.elapsedRealtime() - webAt < 60_000) done() else tell(done) }
    /** The website has been opened with this phone's code. */
    fun shown() { store.webbed = true }
}

/** Android starts this when the watch has news of its pal, even while the app is closed, so a choice made on the wrist reaches the website and the other way round. It does nothing once the player has stopped syncing. */
class WatchService : WearableListenerService() {
    override fun onDataChanged(all: DataEventBuffer) {
        for (e in all) if (e.type == DataEvent.TYPE_CHANGED && e.dataItem.uri.path == Paths.REPORT) {
            val text = String(e.dataItem.data ?: continue); val over = CountDownLatch(1); var t: Together? = null
            // Waits until it is done, because Android may close the app once this returns.
            Handler(mainLooper).post { try { val g = Together.of(this); t = g; if (g.store.synced) { g.hear(text); g.look { over.countDown() } } else over.countDown() } catch (x: RuntimeException) { over.countDown(); throw x } }
            over.await(12, TimeUnit.SECONDS)
            try { t?.sent?.let { Tasks.await(it, 3, TimeUnit.SECONDS) } } catch (x: Exception) { Log.w("Pals", "Request still on its way: ${x.message}") }
        }
    }
}
