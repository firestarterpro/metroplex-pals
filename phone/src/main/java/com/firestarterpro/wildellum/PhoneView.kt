package com.firestarterpro.wildellum

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.WindowInsets
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Every screen of the phone app: the yard with its care buttons, places to go, the field book, the pals and the rest. Games are drawn on small pixel canvases and scaled up; frames and words are drawn on top. */
@SuppressLint("ViewConstructor")
class PhoneView(private val host: PhoneActivity, private val store: PhoneStore) : View(host) {
    private enum class Tab(val icon: String, val res: String) { RANCH("", "icon_retire_barn"), GO("", "icon_step_bonus_shoe"), BOOK("journal", ""), PALS("", "icon_paw_print"), MORE("", "icon_settings_gear") }
    private enum class Sheet { NONE, FOOD, ENTRY, PLACES, START, LOOK, HATS, READS, DONE, SYNC, TOUR, BONUS }
    private class Slip(val title: String, val body: String, val pic: String, val stage: Int, var left: Float)

    private val art = PhoneArt(host); private val kit = Kit(host, art); private val critters = Critters(); private val eng = store.engine; private val care = Care(eng); private val barn get() = store.barn
    private var words = Words(store.lang, true); private var pocket = Pocket(store.lang)
    var auto = false; var demoHour: Float? = null
    private val linked get() = host.all.linked; private val home get() = barn.pet ?: guest.takeIf { linked }
    private var tab = if (barn.pet == null && !host.all.linked) Tab.PALS else Tab.RANCH; private var sheet = Sheet.NONE; private var entry = ""; private var askFor = Species.ARMADILLO
    /** Whose buttons these are: the pal on this phone, or the one on the watch. */
    private var sel = Yard.Kind.MINE; get() = if (linked) Yard.Kind.GUEST else field
    private var guest: Pet? = null; private var guestAt = 0L
    private val scroll = HashMap<String, Float>(); private var fling = 0f; private var deep = 0f
    private val slips = ArrayDeque<Slip>(); private var said = ""; private var saidUntil = 0L
    private var yard = Yard(120, 150); private var o = Px(120, 150); private var bmp: Bitmap? = null; private val sharp = Paint().apply { isFilterBitmap = false }
    private var awakeUntil = 0L; private var guestAwake = 0L; private var tickAt = 0L; private var lastFrame = 0L; var running = false; private set
    private var insetTop = 0; private var insetBottom = 0; private var insetLeft = 0; private var insetRight = 0

    private var wide: Wide? = null; private var making: ((Int, Int) -> Wide)? = null; private var makingAt = 0L; private var outing = Outing.NONE; private val reins = Reins(); private var paused = false
    private var mini: MiniGame? = null; private var game = Games.CATCH; private val moves = Moves(); private var doneLines = emptyList<String>(); private var doneIds = emptyList<String>(); private var redo: () -> Unit = {}
    /** Tells one game from the next, so late messages from the wrist never reach the wrong one. */
    var gameId = 0L; private set
    private var senseSeq = 0L; private var senseAt = 0L; private var lastHits = 0; private var miniHits = 0; private var newFriend = ""; private var beatAt = 0L; private var movedAt = 0L
    val playing get() = wide != null || mini != null || making != null

    private val ms get() = SystemClock.elapsedRealtime(); private val now get() = System.currentTimeMillis() / 60_000
    private val clock: Float get() = demoHour ?: Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f }
    private val hour: Float get() = store.light.hour ?: clock
    private val today: Int get() = Calendar.getInstance().let { (it.get(Calendar.MONTH) + 1) * 100 + it.get(Calendar.DAY_OF_MONTH) }
    private val uw get() = width / kit.k; private val uh get() = height / kit.k

    init { isFocusable = true; host.report?.let { guest(it) }; setOnApplyWindowInsetsListener { _, i -> val b = i.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()); insetTop = b.top; insetBottom = b.bottom; insetLeft = b.left; insetRight = b.right; invalidate(); i } }
    private val nextFrame = Runnable { invalidate() }
    fun resume() { running = true; lastFrame = 0; tickAt = 0; invalidate() }
    /** Forgets every finger. One that is still down when a game ends or starts belongs to neither the next game nor the page under it. */
    private fun letGo() { reins.x = 0f; reins.y = 0f; reins.hold = false; moves.held = false; fingers.clear(); stick = -1; stickDx = 0f; stickDy = 0f; pressing = false; kit.fx = -1f; kit.fy = -1f }
    fun pause() { running = false; letGo(); if (wide != null) { paused = true; hushed = true }; if (playing) quiet(); if (mini != null) { mini = null; keepScreenOn = false } }
    fun say(s: String, forMs: Long = 2800) { said = s; saidUntil = ms + forMs; invalidate() }

    // ---- the watch's pal ----
    fun guest(r: Report) { guest = r.pet?.also { eng.tick(it, now) }; guestAt = r.at; invalidate() }
    /** The watch has dealt with something that was asked for here. */
    fun answered(a: Ask, what: Answer) { if (what == Answer.DONE) felt(Yard.Kind.GUEST, a) else if (a.act != Do.PLAY && what != Answer.OLDER && (a.act != Do.WARM || what != Answer.GOOD)) say(pocket.answer(what, words)) } // Extra rubs sent before the news of the hatching came back are nothing to talk about.

    // ---- looking after a pal ----
    /** Why nothing is known of a pal on the watch: this app is too old to read it, the watch's app is missing, closed or too old, or there is no watch yet. */
    private val unmet get() = if (host.behind) pocket.update else if (host.air.peer != null) pocket.unheard else pocket.alone
    private val pal get() = if (sel == Yard.Kind.MINE) barn.pet else guest
    private fun ask(act: Do, arg: String = "") {
        host.hands.buzz(Buzz.TICK)
        if (sel == Yard.Kind.GUEST) { if (guest == null && (act != Do.SWAP || host.report == null)) { say(unmet); return }; guestAwake = ms + 90_000; host.ask(act, arg); say(pocket.sent); return }
        val a = Ask("me", act, arg, now); val got = care.apply(barn, a, now); awakeUntil = if (act == Do.SLEEP) 0 else ms + 90_000
        if (got == Answer.DONE) felt(Yard.Kind.MINE, a) else { say(if (got == Answer.NOBODY) words.pickEgg() else pocket.answer(got, words)); host.hands.buzz(Buzz.SOFT) }
        store.save()
    }
    /** Brings out another pal: for every device once they are in step, and otherwise only where it was picked. */
    private fun bring(k: Species, look: Look) { if (!store.synced || store.frozen) { ask(Do.SWAP, "${k.name}:$look:${System.currentTimeMillis()}"); return }; host.hands.buzz(Buzz.HEART); val far = linked; host.all.choose(k, look); if (far) { guestAwake = ms + 90_000; say(pocket.sent); host.reach() } else felt(Yard.Kind.MINE, Ask("me", Do.SWAP, k.name, now)) }
    /** What a game was worth to the pal that played it. The watch keeps count for its own. */
    private fun reward(n: Int) { val p = barn.pet; if (p != null) { if (p.stage != Stage.EGG) eng.play(p, n) } else if (linked && guest?.let { it.stage != Stage.EGG } == true) host.ask(Do.PLAY, "$n") }
    /** The pal is named, because the watch may have another one out by the time it hears this. */
    private fun named(act: Do, what: String) { pal?.let { ask(act, "$what:${it.species.name}") } }
    private fun felt(who: Yard.Kind, a: Ask) {
        val one = yard.one(who); val p = (if (who == Yard.Kind.MINE) barn.pet else guest) ?: return; val h = host.hands; val voice = Animals.of(p.species).voice; val mine = who == Yard.Kind.MINE
        when (a.act) {
            Do.FEED -> { val f = Food.entries.find { it.name == a.arg } ?: return; one.food = Icons.food[f]; one.chew = 2.4f; h.buzz(Buzz.CHOMP); h.sfx("sfx_eat", Sfx.eat); if (p.species.loves(f)) say(words.loved()) }
            Do.CLEAN -> { one.joy = 1.2f; h.buzz(Buzz.SWEEP); h.sfx("sfx_clean", Sfx.clean); say(words.thanks()) }
            Do.PET -> { one.joy = 1.2f; h.buzz(Animals.of(p.species).buzz); h.sing(voice) }
            Do.CURE, Do.MANNERS -> { one.joy = 1.2f; h.buzz(Buzz.HEART); say(words.thanks()) }
            Do.FOCUS -> say(if (eng.clockedIn(p, now)) "${words.focus(p.zone)} · ${words.minutes(Engine.CLOCK_IN)}" else words.thanks())
            Do.SWAP -> { one.joy = 1.2f; if (mine) awakeUntil = ms + 90_000; h.buzz(Buzz.HEART); if (p.stage != Stage.EGG) h.sing(voice); say(words.species(p.species)) }
            Do.WARM -> { one.joy = .5f; h.sfx("sfx_warm", Sfx.warm(p.warmth)); if (p.stage != Stage.EGG) { say(words.hatched()); h.buzz(Buzz.PARTY); h.sing(voice); one.joy = 2f } }
            Do.RIDE -> { say(words.arrived(p.zone)); h.buzz(Buzz.PARTY); h.sfx("sfx_clack", Sfx.clack) }
            Do.HAT, Do.LOOK -> { val k = a.arg.substringAfter(':', p.species.name); h.buzz(Buzz.HEART); if (k == p.species.name) one.joy = 1.2f else Species.entries.find { it.name == k }?.let { say("${words.species(it)} · ${words.thanks()}") } }
            Do.FRESH, Do.BACK -> { one.joy = 1.2f; h.buzz(Buzz.HEART); if (p.stage != Stage.EGG) h.sing(voice); say(if (a.act == Do.BACK) words.broughtBack() else words.started()) }
            Do.SLEEP, Do.WAKE -> h.buzz(Buzz.SOFT)
            Do.PLAY -> {}
            Do.BONUS -> if (mine) Bonus.named(a.arg)?.let { play(it) } // The watch's own is already running here.
        }
    }
    private fun hatOf(p: Pet): Hat = if (p.hat != Hat.SEASON) p.hat else Season.on(today)?.hat ?: Hat.OWN
    private val hats = HashMap<Hat, Px?>()
    private fun hatPx(h: Hat): Px? = if (h.res.isEmpty()) null else hats.getOrPut(h) { val id = resources.getIdentifier(h.res, "drawable", host.packageName); if (id == 0) null else android.graphics.BitmapFactory.decodeResource(resources, id)?.let { b -> cut(IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }, b.width, b.height) } }
    private fun up(p: Pet, until: Long) = !(p.asleep || (clock >= 22 || clock < 6) && ms > until && !eng.clockedIn(p, now))
    private fun seen(p: Pet?, who: Yard.Kind): Yard.Pal? { p ?: return null; val awake = up(p, if (who == Yard.Kind.MINE) awakeUntil else guestAwake); val fit = hatOf(p); return Yard.Pal(p, eng.mood(p, now, awake, yard.one(who).joy > 0), if (p.stage == Stage.EGG) Need.NONE else eng.need(p, now), hatPx(fit), fit, who == Yard.Kind.GUEST) }

    // ---- games ----
    private fun begin(what: Outing, f: (Int, Int) -> Wide) { sheet = Sheet.NONE; slips.clear(); reins.clear(); letGo(); making = f; makingAt = ms; outing = what; newGame(); redo = { begin(what, f) }; keepScreenOn = true; host.sideways(true); host.motion(true); host.reach(); invalidate() }
    private fun newGame() { gameId = System.currentTimeMillis(); senseSeq = 0; lastHits = 0; miniHits = 0; newFriend = ""; paused = false; feet = 0f; senseAt = 0; movedAt = ms; begunAt = ms; lag = Lag(); joined = false; host.wrist.clear() }
    private val who get() = barn.pet?.takeIf { it.stage != Stage.EGG } ?: guest?.takeIf { it.stage != Stage.EGG }
    private fun explore(p: Place) = begin(Outing.EXPLORE) { w, h -> Explore(p, who?.species ?: Species.ARMADILLO, store.book, w, h, Random.Default) }
    private fun trail() = begin(Outing.TRAIL) { w, h -> Trail(who?.species ?: Species.MUSTANG, store.book.friends.mapNotNull { Wild.of(it) }, w, h, Random.Default) }
    private fun dash() = begin(Outing.DASH) { w, h -> val p = who; val old = p?.seenStage?.takeIf { it != Stage.EGG } ?: Stage.KID; Sprint(p?.species ?: Species.ROADRUNNER, old, p?.seenPath ?: Path.NONE, w, h, Random.Default) }
    private fun play(g: Games) {
        val p = who ?: Pet(Species.ARMADILLO, Stage.KID); game = g; sheet = Sheet.NONE; moves.clear(); letGo(); newGame(); outing = Outing.ARCADE; mini = MiniGame.of(p, pick = g).also { it.fit = hatOf(p); it.hat = hatPx(it.fit) }
        redo = { play(g) }; keepScreenOn = true; host.motion(true); host.reach(); say(words.gameHint(g), 2600)
    }
    // ---- power-ups ----
    /** Sets one off for the pal whose buttons these are. A shared pal does it on the watch and here at once. */
    private fun setOff(b: Bonus) { sheet = Sheet.NONE; val p = pal; if (p != null && p.stage == Stage.EGG) { say(pocket.answer(Answer.EGG, words)); return }; val far = sel == Yard.Kind.GUEST; ask(Do.BONUS, b.name); if (p != null) host.all.show(b); if (far && p != null) play(b) }
    /** One that was set off on the website plays here too, unless the player is busy with something else. */
    fun join(b: Bonus) { if (running && !playing && sheet == Sheet.NONE && tab == Tab.RANCH) { if (linked) sel = Yard.Kind.GUEST; if (pal?.stage != Stage.EGG) play(b, far = true) } }
    private fun play(b: Bonus, far: Boolean = false) { val p = pal ?: return; sheet = Sheet.NONE; tab = Tab.RANCH; moves.clear(); letGo(); newGame(); outing = Outing.NONE; val fit = hatOf(p); mini = Stunt(b, p, far = far, hats = ::hatPx).also { it.fit = fit; it.hat = hatPx(fit) }; keepScreenOn = true; host.motion(true); host.hands.buzz(Buzz.PARTY); host.hands.sing(Sfx.newBest); invalidate() }
    private var echoed = 0L
    /** The watch has just set one off: join in, if the pal is on screen and nothing else is going on. */
    fun echo(r: Report) { val (b, at) = r.show ?: return; if (at <= echoed) return; echoed = at; if (running && linked && !playing && sheet == Sheet.NONE && tab == Tab.RANCH && abs(System.currentTimeMillis() - at) < 15_000) play(b, far = true) }
    private var combo = 0; private var comboAt = 0L; private var yardU = 1f
    private fun quiet() { host.sense(Sense(gameId, ++senseSeq, Outing.NONE)) }
    private fun finish(done: Boolean = true) {
        if (mini is Stunt) { val n = mini?.score ?: 0; mini = null; letGo(); keepScreenOn = false; host.motion(false); if (sel == Yard.Kind.MINE) barn.pet?.let { eng.treats(it, n); store.save() }; yard.one(sel).joy = 1.2f; invalidate(); return }
        quiet(); letGo(); val g = wide; val m = mini; wide = null; making = null; mini = null; keepScreenOn = false; host.motion(false); host.sideways(false); outing = Outing.NONE; val lines = ArrayList<String>(); var ids = emptyList<String>(); var best = false
        when {
            g is Explore -> { ids = g.joined.map { it.id }; if (ids.isEmpty()) lines += pocket.nobody else lines += g.joined.map { "${it.name} ${pocket.moved}" }; lines += pocket.known(store.book.count(3), Wild.all.size); reward(3 + ids.size * 5); if (ids.isNotEmpty()) host.publish() }
            g is Trail && done -> { lines += pocket.herd(g.left0); lines += pocket.turned(g.back); best = store.recordBest("TRAIL", g.score); lines += if (best) words.newBest(g.score) else words.best(store.best("TRAIL")); reward(g.score / 4) }
            g is Sprint && done -> { lines += pocket.blocks(g.blocks); lines += pocket.boosts(g.dash.boosts); best = store.recordBest("DASH", g.score); lines += words.score(g.score); lines += if (best) words.newBest(g.score) else words.best(store.best("DASH")); reward(g.score / 6) }
            m != null && done -> { best = store.recordBest(game.name, m.score); lines += words.score(m.score); lines += if (best) words.newBest(m.score) else words.best(store.best(game.name)); reward(m.score) }
        }
        store.save(); if (lines.isNotEmpty()) { doneLines = lines; doneIds = ids; sheet = Sheet.DONE; doneAt = ms; host.hands.buzz(Buzz.PARTY); if (best) host.hands.sfx("sfx_new_best", Sfx.newBest) else host.hands.sfx("sfx_level_up", Sfx.levelUp) }
        yard.live(store.book.friends); invalidate()
    }
    /** Tells the wrist what to feel: ten times a second, and at once when something happens. */
    /** While paused the watch hears one last message, with no heartbeat, and goes back to its own pal. Until it answers, it is only asked every two seconds. */
    private var hushed = false; private var lag = Lag(); private var joined = false
    /** A watch that is close by but has Wild Ellum closed is mentioned once, a few seconds into a game. Its own notice needs a permission that most watches never gave. */
    private var met = false; private var begunAt = 0L; private var toldAt = 0L
    private fun invite(live: Boolean): Boolean { if (live) met = true else if (!met && toldAt == 0L && !paused && host.air.near && ms - begunAt > 5000) { toldAt = ms; return true }; return false }
    /** True for an answer that is too old to steer with. */
    fun late(f: Feel) = f.game == gameId && lag.late(f.heard, ms)
    private fun sense(hits: Int, buzz: Buzz, beat: Float = 0f, near: Float = 0f, animal: String = "", score: Int = 0) {
        if (paused) { if (hushed) return } else if (ms - senseAt < if (host.wrist.live) 100 else 2000) { if (hits == lastHits || !host.wrist.live) return }
        hushed = paused; senseAt = ms; lastHits = hits; lag.sent(senseSeq + 1, ms); host.sense(Sense(gameId, ++senseSeq, outing, if (paused) 0f else beat, near, animal, hits, buzz, newFriend, score))
    }

    fun back(): Boolean { when { playing -> finish(false); sheet == Sheet.START -> sheet = Sheet.NONE; sheet != Sheet.NONE -> { sheet = Sheet.NONE }; tab != Tab.RANCH && home != null -> tab = Tab.RANCH; else -> return false }; invalidate(); return true }
    fun stamp(link: String) { val p = Passport.read(link); if (p == null) { say(pocket.bad); return }; store.pass = p.write(); tab = Tab.MORE; sheet = Sheet.NONE; scroll["MORE"] = 0f; say(pocket.stamped); host.hands.buzz(Buzz.CLACK) }
    private fun passport() = Passport("phone", ((who ?: barn.pet ?: guest)?.species ?: Species.ARMADILLO).name.lowercase(), store.book.friends, Games.entries.filter { store.best(it.name) > 0 }.associate { it.name to store.best(it.name) } + listOf("TRAIL", "DASH").filter { store.best(it) > 0 }.associateWith { store.best(it) })
    /** Debug builds only: opens a screen without any touches, for pictures. */
    fun demoOpen(s: String, pick: String) {
        when (s) { "ranch" -> tab = Tab.RANCH; "watch" -> { tab = Tab.RANCH; sel = Yard.Kind.GUEST }; "go" -> tab = Tab.GO; "book" -> tab = Tab.BOOK; "pals" -> tab = Tab.PALS; "more" -> tab = Tab.MORE; "food" -> { tab = Tab.RANCH; sheet = Sheet.FOOD }; "places" -> { tab = Tab.GO; sheet = Sheet.PLACES }; "entry" -> { tab = Tab.BOOK; entry = pick.ifEmpty { "olinguito" }; sheet = Sheet.ENTRY }
            "look" -> { tab = Tab.PALS; sheet = Sheet.LOOK }; "hats" -> { tab = Tab.PALS; sheet = Sheet.HATS }; "reads" -> { tab = Tab.MORE; sheet = Sheet.READS }; "tour" -> { tab = Tab.RANCH; startTour(pick.toIntOrNull() ?: 0) }; "over" -> { tab = Tab.PALS; over = true; askFor = pal?.species ?: Species.ARMADILLO; sheet = Sheet.START }; "sync" -> { tab = Tab.RANCH; step = pick.toIntOrNull() ?: 0; sheet = Sheet.SYNC }; "fill" -> store.fill(true); "explore" -> explore(Wild.places.find { it.id == pick } ?: Wild.places[3]); "trail" -> trail(); "dash" -> dash(); "bonuses" -> sheet = Sheet.BONUS; "bonus" -> play(Bonus.named(pick) ?: Bonus.PINBALL); "game" -> play(Games.entries.find { it.name == pick } ?: Games.CATCH); "test" -> { tab = Tab.MORE; host.testLink { result = it; invalidate() } } }
        if (!playing) invalidate()
    }
    private var result = ""

    // ---- frames ----
    override fun onDraw(c: Canvas) {
        val m = ms; val dt = if (lastFrame == 0L) .016f else ((m - lastFrame) / 1000f).coerceIn(.001f, .1f); lastFrame = m
        kit.c = c; kit.k = maxOf(2, Math.round(minOf(width, height) / 216f)).toFloat(); kit.hits.clear(); kit.shift = 0f; kit.top = 0f; kit.bottom = 1e6f
        if (m > tickAt) { tickAt = m + 5000; barn.pet?.let { hear(barn.takeNews() + eng.tick(it, now)) }; guest?.let { eng.tick(it, now) }; if (host.caughtUp && store.outbox.drop(now).isNotEmpty()) { say(pocket.late); host.publish() } }
        host.wrist.frame(dt); c.drawColor(0xFF0B0820.toInt())
        making?.let { if (width > height || m - makingAt > 1600) { val u = maxOf(1, Math.round(height / 135f)); wide = it((width + u - 1) / u, (height + u - 1) / u); making = null } }
        if (making != null) {} else if (wide != null) wideFrame(dt) else if (mini != null) miniFrame(dt) else page(dt)
        host.backTrap(playing || sheet != Sheet.NONE || tab != Tab.RANCH && home != null)
        removeCallbacks(nextFrame); if (running) if (playing) postInvalidateOnAnimation() else postDelayed(nextFrame, if (tab == Tab.RANCH || abs(fling) > 1f) 16 else 50) // One booking at a time, or every touch would leave one more loop running.
    }
    private fun hear(news: List<News>) { when (News.top(news)) { News.GREW -> { say(words.grew()); host.hands.sfx("sfx_level_up", Sfx.levelUp) }; News.EVOLVED -> { barn.pet?.let { say(words.grown(it) + "!", 4500) }; host.hands.sfx("sfx_level_up", Sfx.levelUp) }; News.CLOCKED_OUT -> { say(words.clockedOut()); host.hands.buzz(Buzz.PARTY) }; News.EVENT -> barn.pet?.let { if (it.event != Event.NONE) say(words.event(it.event)) }; else -> {} }; if (news.isNotEmpty()) store.save() }
    /** Puts the pixel canvas on the screen, `u` screen pixels to each of its own. */
    private fun show(x: Float, y: Float, u: Float) { val b = bmp?.takeIf { it.width == o.w && it.height == o.h } ?: Bitmap.createBitmap(o.w, o.h, Bitmap.Config.ARGB_8888).also { bmp?.recycle(); bmp = it }; b.setPixels(o.a, 0, o.w, 0, 0, o.w, o.h); kit.c.drawBitmap(b, null, RectF(x, y, x + o.w * u, y + o.h * u), sharp) }

    private val top get() = insetTop / kit.k; private val low get() = uh - insetBottom / kit.k
    private val navY get() = low - 40

    private fun page(dt: Float) {
        if (!store.toured && !store.frozen && sheet == Sheet.NONE) startTour()
        if (!store.askedSync && !store.frozen && sheet == Sheet.NONE) { store.askedSync = true; openSync(); if (store.synced) step = 3 }
        if (abs(fling) > 1f) { move(fling * dt); fling *= Math.pow(.04, dt.toDouble()).toFloat() } else fling = 0f
        when (tab) { Tab.RANCH -> ranch(dt); Tab.GO -> paged("GO", pocket.go) { go(it) }; Tab.BOOK -> paged("BOOK", pocket.book) { book(it) }; Tab.PALS -> paged("PALS", if (home == null) words.pickEgg() else pocket.slots) { pals(it) }; Tab.MORE -> paged("MORE", pocket.more) { more(it) } }
        nav(); if (sheet != Sheet.NONE) sheet(dt); if (ms < saidUntil && said.isNotEmpty()) { val w = minOf(kit.width(said, 8.6f, false) + 24, uw - 16); val y = if (tab == Tab.RANCH && sheet == Sheet.NONE) top + 34 else top + 4; kit.frame("ui-slip", (uw - w) / 2, y, w, 25f); kit.text(said, uw / 2, y + 15f, DARK, 8.6f, 0, w - 14, false) }
    }
    private fun nav() { val y = navY; kit.fill(0f, y - 2, uw, uh - y + 2, 0xFF1A0F36.toInt()); val w = (uw - 8) / 5
        for (t in Tab.entries) { val x = 4 + t.ordinal * w; val on = tab == t; kit.frame(if (on) "ui-tab-on" else "ui-tab", x, y, w - 1, 38f); if (t.res.isNotEmpty()) kit.pic(t.res, x + w / 2 - 9.5f, y + 3.5f, 18f) else kit.icon(t.icon, x + w / 2 - 10.5f, y + 3f)
            kit.text(when (t) { Tab.RANCH -> pocket.ranch; Tab.GO -> pocket.go; Tab.BOOK -> pocket.book; Tab.PALS -> pocket.pals; Tab.MORE -> pocket.more }, x + w / 2 - .5f, y + 32, if (on) DARK else MIST, 8f, 0, w - 6, false)
            kit.hit(x, y, w, 40f) { tab = t; sheet = Sheet.NONE; fling = 0f; host.hands.buzz(Buzz.TICK) } } }

    /** A paper page that scrolls. `f` draws from the given y down and gives back where it ended. */
    private fun paged(key: String, title: String, f: (Float) -> Float) {
        val y0 = top; val h = navY - y0 - 4; kit.frame("ui-cover", 2f, y0, uw - 4, h); kit.paper(11f, y0 + 9, uw - 22, h - 18); val a = y0 + 9; val b = y0 + h - 9; val s = scroll[key] ?: 0f
        kit.c.save(); kit.c.clipRect(11 * kit.k, a * kit.k, (uw - 11) * kit.k, b * kit.k); kit.c.translate(0f, -s * kit.k); kit.shift = s; kit.top = a; kit.bottom = b
        kit.text(title, 20f, a + 22, DARK, 20f, max = uw - 40); val end = f(a + 32) + 10; kit.c.restore(); kit.shift = 0f; kit.top = 0f; kit.bottom = 1e6f; deep = (end - b).coerceAtLeast(0f); if (s > deep) scroll[key] = deep
        if (deep > 0) { val t = (b - a) * (b - a) / (end - a); kit.fill(uw - 14, a + 2 + (b - a - 4 - t) * (s / deep).coerceIn(0f, 1f), 2f, t, 0x88474272.toInt()) }
    }
    private fun move(d: Float) { val key = if (sheet == Sheet.ENTRY || sheet == Sheet.READS || sheet == Sheet.PLACES || sheet == Sheet.HATS || sheet == Sheet.BONUS) "sheet" else tab.name; scroll[key] = ((scroll[key] ?: 0f) + d).coerceIn(0f, deep) }

    // ---- home ----
    private fun ranch(dt: Float) {
        val panel = 170f; val sceneH = navY - panel; val u = maxOf(1f, Math.round(width / 120f).toFloat()); val w = Math.ceil((width / u).toDouble()).toInt(); val h = Math.ceil((sceneH * kit.k / u).toDouble()).toInt().coerceAtLeast(60)
        if (yard.w != w || yard.h != h) { yard = Yard(w, h); o = Px(w, h) }; if (o.w != w || o.h != h) o = Px(w, h); yard.live(store.book.friends); yard.both = barn.pet != null && guest != null
        val mine = seen(barn.pet, Yard.Kind.MINE); val theirs = seen(guest, Yard.Kind.GUEST); val main = pal ?: barn.pet ?: guest; val zone = main?.zone ?: Zone.RANCH
        yard.frame(dt) { k -> val a = if (k == Yard.Kind.MINE) mine else if (k == Yard.Kind.GUEST) theirs else null; k != Yard.Kind.WILD && (a == null || a.mood == Mood.SLEEP || a.pet.stage == Stage.EGG) }
        yard.draw(o, critters, art, hour, zone, main?.let { eng.weather(it, now) } ?: Weather.CLEAR, mine, theirs, main?.mess ?: 0); show(0f, 0f, u)
        kit.hit(0f, 0f, uw, sceneH) { touchYard(tapX * kit.k / u, tapY * kit.k / u) }
        yardU = u; if (pal?.let { it.stage != Stage.EGG } == true) kit.button(uw - 42, sceneH - 40, 34f, 34f, "", res = "icon_nye_party_popper") { sheet = Sheet.BONUS; scroll["sheet"] = 0f; host.hands.buzz(Buzz.TICK) }
        val p = pal; val name = p?.let { words.species(it.species) + if (it.stage == Stage.EGG) "" else " · " + words.stage(it) } ?: if (sel == Yard.Kind.GUEST) pocket.watch else words.pickEgg(); val nw = minOf(kit.width(name) + 30, uw - 12); kit.frame("ui-sign", (uw - nw) / 2, top + 4, nw, 26f); kit.text(name, uw / 2, top + 20.5f, CREAM, 10f, 0, nw - 24)

        val y = navY - panel; kit.fill(0f, y - 1, uw, panel, 0xFF1A0F36.toInt()); kit.frame("ui-cover", 2f, y + 22, uw - 4, panel - 25); val tw = (uw - 20) / 2
        if (linked) { val n = store.outbox.waiting.size; kit.frame("ui-tab-on", 10f, y + 1, uw - 20, 25f); kit.text(pocket.shared + if (n > 0) " ($n)" else "", uw / 2, y + 16f, DARK, 8.4f, 0, uw - 40, false); kit.hit(10f, y, uw - 20, 26f) { openSync(); host.hands.buzz(Buzz.TICK) } }
        else for ((i, k) in listOf(Yard.Kind.MINE, Yard.Kind.GUEST).withIndex()) { val x = 10 + i * tw; val on = sel == k; val wait = if (k == Yard.Kind.GUEST && store.outbox.waiting.isNotEmpty()) " (${store.outbox.waiting.size})" else ""; kit.frame(if (on) "ui-tab-on" else "ui-tab", x, y + 1, tw - 1, 25f); kit.text((if (k == Yard.Kind.MINE) pocket.mine else pocket.watch) + wait, x + tw / 2, y + 16f, if (on) DARK else CREAM, 8.4f, 0, tw - 12, false); kit.hit(x, y, tw, 26f) { sel = k; host.hands.buzz(Buzz.TICK) } }
        kit.paper(11f, y + 31, uw - 22, panel - 43)
        if (p == null) { val sent = sel == Yard.Kind.GUEST && store.outbox.waiting.any { it.act == Do.SWAP }; val open = !sent && (sel == Yard.Kind.MINE || host.report != null); kit.para(if (sent) pocket.sent else if (open) words.pickEgg() else unmet, 24f, y + 56, uw - 48, DARK, 9f, true); if (open) kit.button(uw / 2 - 45, y + 92, 90f, 28f, pocket.pals, res = "icon_paw_print") { tab = Tab.PALS }; return }
        val bw = (uw - 40) / 3; for ((i, b) in listOf(Triple(words.grubBar(), p.grub, Scenes.GRUB), Triple(words.hypeBar(), p.hype, Scenes.HYPE), Triple(words.restBar(), p.rest, Scenes.REST)).withIndex()) { val x = 17 + i * (bw + 3); kit.text(b.first, x + 1, y + 41, DARK, 7.4f, pixel = false); kit.text("${b.second.toInt()}", x + bw - 1, y + 41, DIM, 7.4f, 1, pixel = false); kit.bar(x, y + 43, bw, b.second / 100, b.third) }
        if (p.stage == Stage.EGG) { kit.button(uw / 2 - 60, y + 78, 120f, 40f, words.rubEgg(), res = "icon_spotted_egg") { ask(Do.WARM) }; return }
        val z = p.zone; val awake = up(p, if (sel == Yard.Kind.MINE) awakeUntil else guestAwake); val cw = (uw - 32) / 4
        val acts = listOf<Triple<String, String, () -> Unit>>(Triple(words.feed(z), "icon_taco") { sheet = Sheet.FOOD }, Triple(words.clean(z), "icon_sparkling_broom") { ask(Do.CLEAN) }, if (awake) Triple(words.sleep(z), "icon_sleep_moon") { ask(Do.SLEEP) } else Triple(words.wake(), "icon_wakeup_sun") { ask(Do.WAKE) }, Triple(words.focus(z), "icon_laptop") { named(Do.FOCUS, if (eng.clockedIn(p, now)) "OFF" else "ON") },
            Triple(words.discipline(z), "icon_megaphone") { ask(Do.MANNERS) }, Triple(words.health(z), "icon_health_heart") { ask(Do.CURE) }, Triple(words.ride(z.other), "icon_commuter_train") { named(Do.RIDE, z.other.name) }, Triple(words.style(), "acc_explorer_hat") { tab = Tab.PALS; scroll["PALS"] = 0f })
        for ((i, a) in acts.withIndex()) kit.button(16 + i % 4 * cw, y + 57 + i / 4 * 47, cw - 2, 45f, a.first, res = a.second, run = a.third)
        if (sel == Yard.Kind.GUEST) kit.text(pocket.seen(host.since(guestAt, now)), uw / 2, y + 156.5f, DIM, 7.4f, 0, uw - 40, false)
    }
    private var tapX = 0f; private var tapY = 0f
    private fun touchYard(x: Float, y: Float) { val a = yard.at(x, y) ?: return; when (a.kind) { Yard.Kind.WILD -> { a.joy = 1.4f; host.hands.buzz(Buzz.SOFT); Wild.of(a.id)?.let { say(it.name) } }
        else -> { if ((if (a.kind == Yard.Kind.MINE) barn.pet else guest) == null) return; sel = a.kind; combo = if (ms - comboAt < 500) combo + 1 else 1; comboAt = ms; if (combo >= 3 && pal?.stage != Stage.EGG) { combo = 0; pal?.let { setOff(Bonus.of(it.species)) }; return }; ask(if (pal?.stage == Stage.EGG) Do.WARM else Do.PET) } } }

    // ---- places to go ----
    private val shots = HashMap<String, Bitmap>()
    /** A picture of a game for its card, drawn once by letting it play itself for a moment. */
    private fun shot(k: String): Bitmap = shots.getOrPut(k) { val g: Wide = when (k) { "EXPLORE" -> Explore(Wild.places[3], Species.LACY, Book(), 170, 84, Random(3)); "DASH" -> Sprint(Species.ROADRUNNER, Stage.ADULT, Path.NONE, 170, 84, Random(5)); else -> Trail(Species.MUSTANG, emptyList(), 170, 84, Random(1)) }; val r = Reins(); repeat(if (k == "EXPLORE") 260 else 110) { g.bot(r); r.act = false; r.hold = r.hold && k != "DASH"; g.frame(.033f, r) }; val p = Px(170, 84); g.draw(p, critters, art, if (k == "EXPLORE") 19f else 17.5f); kit.bitmap(p) }
    private fun go(y0: Float): Float {
        var y = y0; val w = uw - 34
        if (pal?.let { it.stage != Stage.EGG } == true) { kit.button(17f, y, w, 32f, words.bonuses(), res = "icon_nye_party_popper", note = words.of(Bonus.of(pal!!.species).title)) { sheet = Sheet.BONUS; scroll["sheet"] = 0f; host.hands.buzz(Buzz.TICK) }; y += 36 }
        for ((k, t, d) in listOf(Triple("EXPLORE", pocket.explore, pocket.exploreHow), Triple("TRAIL", pocket.trail, pocket.trailHow), Triple("DASH", pocket.dash, pocket.dashHow))) { kit.frame("ui-page", 17f, y, w, 122f); kit.fit(shot(k), 17 + (w - 170) / 2, y + 6, 170f, 84f); kit.text(t, 25f, y + 102, DARK, 10f, max = w - 76); kit.text(if (k != "EXPLORE" && store.best(k) > 0) words.best(store.best(k)) else if (k == "EXPLORE") "${store.book.count(3)}/${Wild.all.size}" else "", 17 + w - 8, y + 102, DIM, 8f, 1, pixel = false); kit.text(d, 25f, y + 113, DIM, 7.6f, max = w - 16, pixel = false)
            kit.hit(17f, y, w, 122f) { host.hands.buzz(Buzz.TICK); if (k == "EXPLORE") { sheet = Sheet.PLACES; scroll["sheet"] = 0f } else if (k == "DASH") dash() else trail() }; y += 126 }
        kit.text(pocket.arcade, 20f, y + 14, DARK, 10f); y += 20; val own = who?.let { Animals.of(it.species).game }
        for (g in (listOfNotNull(own) + (Games.entries - listOfNotNull(own).toSet()))) { kit.button(17f, y, w, 30f, words.game(g), res = when (g) { Games.CATCH -> "icon_taco"; Games.ECHO -> "icon_sleep_moon"; Games.RUN -> "icon_step_bonus_shoe"; Games.SONG -> "icon_music_note"; Games.POUNCE -> "icon_paw_print"; Games.BALANCE -> "icon_beach_ball"; Games.FREEZE -> "icon_gameday_foam_finger" }, note = store.best(g.name).let { if (it > 0) words.best(it) else words.gameHint(g) }) { play(g) }; y += 32 }
        return y
    }

    // ---- the field book ----
    private fun book(y0: Float): Float {
        var y = y0; kit.text(pocket.known(store.book.count(3), Wild.all.size), 20f, y + 2, DIM, 8f, pixel = false); y += 8; val n = 4; val w = (uw - 34) / n
        for (p in listOf<Place?>(null) + Wild.places) {
            val l = Wild.all.filter { it.place == (p?.id ?: "") }; kit.text(p?.name ?: pocket.ranch, 20f, y + 14, DARK, 10f); y += 19
            for ((i, a) in l.withIndex()) { val x = 17 + i % n * w; val yy = y + i / n * 60; if (yy - kit.shift > kit.bottom || yy + 60 - kit.shift < kit.top) continue; val s = store.book.stage(a.id); kit.frame("ui-page", x, yy, w - 2, 58f); kit.beast(a.id)?.let { kit.fit(it, x + 4, yy + 4, w - 10, 26f, s == 0) }
                kit.label(if (s == 0) "?" else a.name, x + w / 2 - 1, yy + 41, DARK, 6.8f, w - 7); for (j in 0..2) kit.pip(s > j, x + w / 2 - 18 + j * 11.5f, yy + 46.5f); kit.hit(x, yy, w - 2, 58f) { entry = a.id; sheet = Sheet.ENTRY; scroll["sheet"] = 0f; host.hands.buzz(Buzz.TICK) } }
            y += ((l.size + n - 1) / n) * 60 + 2
        }
        return y
    }

    // ---- pals ----
    private fun pals(y0: Float): Float {
        var y = y0; val tw = (uw - 34) / 2
        if (linked) y -= 28 else for ((i, k) in listOf(Yard.Kind.MINE, Yard.Kind.GUEST).withIndex()) kit.button(17 + i * tw, y, tw - 2, 24f, if (k == Yard.Kind.MINE) pocket.mine else pocket.watch, on = sel == k) { sel = k; host.hands.buzz(Buzz.TICK) }; y += 28
        val p = pal; if (p != null && p.stage != Stage.EGG) { kit.button(17f, y, tw - 2, 30f, words.age(), res = "icon_spotted_egg", note = words.look(p.look, false)) { sheet = Sheet.LOOK }; kit.button(17 + tw, y, tw - 2, 30f, words.hats(), res = "acc_baseball_cap", note = words.of(p.hat.title)) { sheet = Sheet.HATS; scroll["sheet"] = 0f }; y += 34 }
        val slots = (if (sel == Yard.Kind.GUEST) host.report?.slots.orEmpty() else barn.slots()).associateBy { it.kind }; val lives = p?.let { slots[it.species]?.past } ?: 0
        if (p != null) { kit.button(17f, y, if (lives > 0) tw - 2 else tw * 2 - 2, 30f, words.startOver(), res = "icon_spotted_egg", note = words.started()) { askFor = p.species; over = true; sheet = Sheet.START; host.hands.buzz(Buzz.TICK) }; if (lives > 0) kit.button(17 + tw, y, tw - 2, 30f, words.bringBack(), res = "icon_wakeup_sun", note = words.kept(lives)) { named(Do.BACK, ""); tab = Tab.RANCH }; y += 34 }
        y += kit.para(pocket.slotsHow, 20f, y, uw - 40, DIM, 7.8f) + 5
        val away = if (sel == Yard.Kind.GUEST) host.report?.parked.orEmpty() else barn.parked.keys.toList()
        for ((i, k) in Species.entries.withIndex()) { val x = 17 + i % 2 * tw; val yy = y + i / 2 * 80; val out = p?.species == k; val waits = k in away; kit.frame(if (out) "ui-slip" else "ui-page", x, yy, tw - 2, 78f)
            val old = if (sel == Yard.Kind.MINE) barn.find(k) else if (out) p else null; val slot = slots[k]; val stage = old?.seenStage ?: slot?.stage ?: if (waits) Stage.KID else Stage.EGG; val path = old?.seenPath ?: slot?.path ?: Path.NONE; kit.fit(kit.made("pal:$k:$stage:$path") { cutPal(critters.draw(k, Pose(1f, stage = stage, path = path))) }, x + 4, yy + 5, tw - 10, 40f)
            kit.text("${i + 1}", x + 7, yy + 13, DIM, 10f)
            kit.text(words.species(k), x + tw / 2 - 1, yy + 55, DARK, 10f, 0, tw - 10); kit.text(words.knack(k), x + tw / 2 - 1, yy + 64, DIM, 6.8f, 0, tw - 10, false); kit.text(if (out || waits) words.stage(Pet(k, stage, path)) + " · " + (if (out) pocket.out else pocket.waits) else pocket.fresh, x + tw / 2 - 1, yy + 72.5f, if (out) 0xFF2F7A3A.toInt() else 0xFF8C3A26.toInt(), 7f, 0, tw - 10, false)
            kit.hit(x, yy, tw - 2, 78f) { if (sel == Yard.Kind.GUEST && guest == null && host.report == null) say(unmet) else if (out) { tab = Tab.RANCH } else if (waits) { bring(k, Look.OWN); tab = Tab.RANCH } else { askFor = k; over = false; sheet = Sheet.START; host.hands.buzz(Buzz.TICK) } } }
        y += (Species.entries.size + 1) / 2 * 80 + 6
        // The website's slots hold forests, not pals, so they are listed and not mixed in.
        val far = if (store.code != null) host.all.share.forests() else emptyMap(); if (far.isNotEmpty()) { kit.text(pocket.webSlots, 20f, y + 8, DARK, 10f); y += 14; for ((k, f) in far) y += kit.para("${words.species(k)}: ${pocket.forest(f)}", 20f, y, uw - 40, DIM, 7.8f) + 2; y += 6 }
        return y
    }
    private fun cutPal(p: Px) = cut(p.a, p.w, p.h)

    // ---- everything else ----
    /** Which of the two field book buttons was tapped once. Both replace what was earned, so they take two taps. */
    private var sure = -1; private var sureUntil = 0L
    private fun more(y0: Float): Float {
        var y = y0; val w = uw - 34; val half = w / 2
        fun head(s: String, icon: String) { kit.icon(icon, 17f, y); kit.text(s, 41f, y + 14, DARK, 10f, max = w - 30); y += 23 }
        head(pocket.syncT, "bond"); y += kit.para(if (store.synced) pocket.shared else pocket.syncAsk, 20f, y, w - 6, DIM, 7.8f) + 5; kit.button(17f, y, w, 28f, if (store.synced) pocket.syncSee else pocket.syncYes, "check") { openSync(); host.hands.buzz(Buzz.TICK) }; y += 37
        head(pocket.passport, "pin"); y += kit.para(pocket.passHow, 20f, y, w - 6, DIM, 7.8f) + 5
        kit.button(17f, y, half - 2, 28f, pocket.copy, "notes") { host.copy(passport().write()); say(pocket.copied); host.hands.buzz(Buzz.CLACK) }; kit.button(17 + half, y, half, 28f, pocket.paste, "check") { stamp(host.pasted()) }; y += 31
        if (BuildConfig.SITE.isNotEmpty()) { kit.button(17f, y, w, 28f, pocket.site, "map") { host.openSite("pass=" + passport().write()) }; y += 31 }
        val got = Passport.read(store.pass); y += kit.para(if (got == null) pocket.noStamp else pocket.stamp(got), 20f, y + 2, w - 6, DARK, 8f) + 5
        if (got != null) { val ids = got.known.filter { Wild.of(it) != null }.take(12); val s = w / 6; for ((i, a) in ids.withIndex()) { val x = 17 + i % 6 * s; val yy = y + i / 6 * 30; kit.frame("ui-page", x, yy, s - 2, 28f); kit.beast(a)?.let { kit.fit(it, x + 3, yy + 3, s - 8, 20f) } }; y += (ids.size + 5) / 6 * 30 + 4 }
        y += 6; head(pocket.link, "controls"); y += kit.para(host.report?.let { r -> (r.pet?.let { words.species(it.species) + " · " } ?: "") + pocket.seen(host.since(r.at, now)) } ?: unmet, 20f, y, w - 6, DIM, 7.8f) + 5
        val t = host.test; kit.button(17f, y, w, 28f, if (t != null) "${pocket.testing} ${t.progress}%" else pocket.test, "sniff") { result = ""; host.testLink { result = it.ifEmpty { if (host.air.peer == null) pocket.alone else "" }; invalidate() } }; y += 31; if (result.isNotEmpty()) y += kit.para(result, 20f, y, w - 6, DARK, 7.8f) + 5
        y += 6; head(words.settings(), "all"); fun two(i: Int, label: String, icon: String, note: String = "", run: () -> Unit) { kit.button(17 + i % 2 * half, y + i / 2 * 31, half - 2, 29f, label, icon, note = note) { run(); host.hands.buzz(Buzz.TICK) } }
        two(0, words.lang.label, "help") { store.lang = Lang.entries[(store.lang.ordinal + 1) % Lang.entries.size]; words = Words(store.lang, true); pocket = Pocket(store.lang) }; two(1, words.sound(store.sound), if (store.sound) "sound" else "mute") { store.sound = !store.sound }; two(2, words.buzz(store.buzz), "shake") { store.buzz = !store.buzz }
        two(3, words.light(), if (store.light == Light.NIGHT) "night" else "day", words.light(store.light)) { store.light = Light.entries[(store.light.ordinal + 1) % Light.entries.size] }; two(4, words.sky(), "mist", words.sky(eng.sky)) { eng.sky = Weather.entries.getOrNull(eng.sky?.let { it.ordinal + 1 } ?: 0); store.save() }; two(5, pocket.privacy, "lock") { sheet = Sheet.READS; scroll["sheet"] = 0f }; y += 93; kit.button(17f, y, w, 29f, words.tour(), "walk") { startTour(); host.hands.buzz(Buzz.TICK) }; y += 35
        head(pocket.tools, "cheats"); for ((i, all) in listOf(true, false).withIndex()) { val on = sure == i && ms < sureUntil; kit.button(17 + i * half, y, half - 2 + i * 2, 28f, if (on) pocket.sure else if (all) pocket.fill else pocket.empty, if (all) "journal" else "close", on = on) { if (on) { sure = -1; store.fill(all); host.publish() } else { sure = i; sureUntil = ms + 4000; host.hands.buzz(Buzz.THUD) } } }; y += 34
        kit.text("Wild Ellum ${BuildConfig.VERSION_NAME}", uw / 2, y + 4, DIM, 7f, 0, pixel = false); return y + 8
    }

    // ---- sheets ----
    private fun board(h: Float, title: String): Float { kit.fill(0f, 0f, uw, uh, 0xB20B0820.toInt()); kit.hits.clear(); kit.hit(0f, 0f, uw, uh) { sheet = Sheet.NONE }; val y = maxOf(top, (low - h) / 2); kit.frame("ui-cover", 6f, y, uw - 12, h); kit.paper(15f, y + 9, uw - 30, h - 18); kit.hit(6f, y, uw - 12, h) {}; kit.text(title, 23f, y + 27, DARK, 20f, max = uw - 74); kit.button(uw - 45, y + 12, 26f, 26f, "", "close") { sheet = Sheet.NONE; host.hands.buzz(Buzz.TICK) }; return y + 40 }
    /** The same, with a middle that scrolls. */
    private fun tallBoard(title: String, f: (Float) -> Float) { val h = low - top - 8; val a = board(h, title); val b = maxOf(top, (low - h) / 2) + h - 12; val s = scroll["sheet"] ?: 0f; kit.c.save(); kit.c.clipRect(15 * kit.k, a * kit.k, (uw - 15) * kit.k, b * kit.k); kit.c.translate(0f, -s * kit.k); kit.shift = s; kit.top = a; kit.bottom = b; val end = f(a + 2) + 8; kit.c.restore(); kit.shift = 0f; kit.top = 0f; kit.bottom = 1e6f; deep = (end - b).coerceAtLeast(0f); if (s > deep) scroll["sheet"] = deep }
    private fun sheet(dt: Float) {
        val w = uw - 42; val x = 21f; val p = pal
        when (sheet) {
            Sheet.FOOD -> { val y = board(172f, p?.let { words.feed(it.zone) } ?: ""); for ((i, f) in Food.entries.filter { it.zone == p?.zone }.withIndex()) { val bx = x + i % 2 * w / 2; val by = y + 4 + i / 2 * 58; kit.button(bx, by, w / 2 - 2, 56f, words.food(f), res = when (f) { Food.BREAKFAST_TACO, Food.TRUCK_TACO -> "icon_taco"; Food.KOLACHE -> "icon_berry_pie"; Food.BRISKET -> "icon_food_bbq_brisket"; Food.SWEET_TEA -> "icon_food_sweet_tea"; Food.RAMEN -> "icon_ramen"; Food.CORNER_SNACK -> "icon_food_boba"; Food.COFFEE -> "icon_iced_coffee" }) { sheet = Sheet.NONE; ask(Do.FEED, f.name) }; if (p?.species?.loves(f) == true) kit.icon("bond", bx + w / 2 - 20, by + 3, 14f) } }
            Sheet.START -> { val y = board(268f, words.startAs()); for ((i, l) in Look.entries.withIndex()) kit.button(x, y + 2 + i * 31, w, 29f, words.look(l, true), if (l == Look.OWN) "event" else "walk") { sheet = Sheet.NONE; tab = Tab.RANCH; if (over) { ask(Do.FRESH, "$l:$askFor"); startTour() } else bring(askFor, l) } }
            Sheet.LOOK -> { val y = board(268f, words.age()); for ((i, l) in Look.entries.withIndex()) kit.button(x, y + 2 + i * 31, w, 29f, words.look(l, false), "walk", on = p?.look == l) { sheet = Sheet.NONE; named(Do.LOOK, l.name); tab = Tab.RANCH } }
            Sheet.HATS -> tallBoard(words.hats()) { y -> val cw = w / 3; for ((i, h) in Hat.entries.withIndex()) { val res = h.res.ifEmpty { if (h == Hat.SEASON) "icon_winter_gift_box" else "icon_paw_print" }; kit.button(x + i % 3 * cw, y + i / 3 * 60, cw - 2, 58f, words.of(h.title), res = res, on = p?.hat == h) { sheet = Sheet.NONE; named(Do.HAT, h.name); tab = Tab.RANCH } }; y + (Hat.entries.size + 2) / 3 * 60 }
            Sheet.PLACES -> tallBoard(pocket.where) { y0 -> var y = y0; for (l in Wild.places) { val a = Wild.at(l.id); val n = a.count { store.book.stage(it.id) >= 3 }; kit.button(x, y, w, 40f, l.name, when (l.level) { "canopy" -> "leaf"; "roots" -> "dig"; else -> "treefall" }, note = "$n / ${a.size}") { explore(l) }; val met = a.filter { store.book.stage(it.id) > 0 }.take(2).ifEmpty { a.take(2) }; for ((i, b) in met.withIndex()) kit.beast(b.id)?.let { kit.fit(it, x + w - 28 - i * 28, y + 6, 24f, 26f, store.book.stage(b.id) == 0) }; y += 42 }; y }
            Sheet.ENTRY -> { val a = Wild.of(entry) ?: return; val s = store.book.stage(a.id); val place = Wild.places.find { it.id == a.place }
                tallBoard(if (s == 0) "?" else a.name) { y0 -> var y = y0; kit.frame("ui-twig", x + 2, y, w - 4, 100f); kit.fill(x + 12, y + 10, w - 24, 80f, 0xFF16224A.toInt()); kit.beast(a.id)?.let { kit.fit(it, x + 16, y + 14, w - 32, 72f, s == 0) }; y += 106; for (j in 0..2) kit.pip(s > j, x + 2 + j * 13, y); kit.text(pocket.stage(s), x + 44, y + 8, DARK, 8.4f, pixel = false); y += 16
                    if (a.sci.isNotEmpty() && s > 0) { kit.text(a.sci, x + 2, y + 7, DIM, 8f, max = w - 4, pixel = false); y += 13 }; if (place != null) { kit.text(place.name, x + 2, y + 7, DIM, 8f, max = w - 4, pixel = false); y += 15 }
                    if (s >= 1 && a.fact.isNotEmpty()) y += kit.para(a.fact, x + 2, y, w - 4, DARK, 8.8f) + 6; if (s >= 2) for ((i, m) in a.more.withIndex()) if (s >= 3 || i == 0) y += kit.para("• $m", x + 2, y, w - 4, DARK, 8.2f) + 4; if (s >= 3 && a.cite.isNotEmpty()) y += kit.para(a.cite, x + 2, y + 3, w - 4, DIM, 6.6f) + 8
                    val to = place ?: Wild.places[3]; kit.button(x, y + 2, w, 30f, "${pocket.explore}: ${to.name}", "walk") { explore(to) }; y + 34 } }
            Sheet.READS -> tallBoard(pocket.privacy) { y -> y + kit.para(pocket.reads(), x + 2, y, w - 4, DARK, 8.6f) }
            Sheet.DONE -> { val rows = doneLines.take(9); val h = 118f + rows.size * 14 + if (doneIds.isEmpty()) 0f else 44f; var y = board(h, pocket.back); if (doneIds.isNotEmpty()) { val l = doneIds.take(6); val cw = w / l.size; for ((i, a) in l.withIndex()) kit.beast(a)?.let { kit.fit(it, x + i * cw + 1, y, cw - 2, 38f) }; y += 44 }; for (l in rows) { kit.text(l, uw / 2, y + 9, DARK, 9f, 0, w - 6, false); y += 14 }; y += 6
                kit.button(x, y, w / 2 - 2, 32f, pocket.again, "endless") { sheet = Sheet.NONE; redo() }; kit.button(x + w / 2, y, w / 2, 32f, pocket.home, "den") { sheet = Sheet.NONE; tab = Tab.RANCH } }
            Sheet.SYNC -> syncSheet(x, w)
            Sheet.TOUR -> tourSheet(x, w)
            Sheet.BONUS -> tallBoard(words.bonuses()) { y0 -> var y = y0; for (b in Bonus.list(p?.species ?: Species.ARMADILLO)) { kit.button(x, y, w, 32f, words.of(b.title), res = b.res, note = b.own?.let { if (it == p?.species) words.ownBonus() else words.slotOf(it) } ?: words.of(b.how)) { setOff(b) }; y += 34 }; y }
            Sheet.NONE -> {}
        }
    }

    /** True while a pal that is already here is being started over. */
    private var over = false
    // ---- the walkthrough ----
    private var card = 0
    /** Shown at the first start, after starting over, and from More. Closing it early is fine: it counts as seen. */
    private fun startTour(at: Int = 0) { store.toured = true; card = at.coerceIn(0, Tour.phone.size - 1); sheet = Sheet.TOUR; invalidate() }
    private fun tourSheet(x: Float, w: Float) {
        val t = Tour.phone[card]; val last = card == Tour.phone.size - 1; val room = Tour.phone.maxOf { kit.tall(pocket.of(it.text[0]), w - 4, 9.4f) }; var y = board(168f + room, pocket.of(t.title))
        kit.pic(t.res, uw / 2 - 24, y + 2, 48f); y += 60; kit.para(pocket.of(t.text[0]), x + 2, y, w - 4, DARK, 9.4f); y += room + 6
        for (i in Tour.phone.indices) kit.pip(i <= card, uw / 2 - Tour.phone.size * 6 + i * 12, y); y += 14
        kit.button(x, y, w / 2 - 2, 32f, pocket.skip, "close") { sheet = Sheet.NONE; host.hands.buzz(Buzz.TICK) }
        kit.button(x + w / 2, y, w / 2, 32f, if (last) pocket.done else pocket.next, "check", on = true) { host.hands.buzz(Buzz.TICK); if (!last) card++ else { store.askedSync = true; openSync(); if (store.synced) step = 3 } }
    }

    // ---- one pal everywhere ----
    /** Where the pop-up is: 0 asks, 1 asks who comes along when the watch and phone have different pals, 2 shows what is in step. */
    private var step = 0
    /** A code the website sent, until the player says yes to it. It only has to ask when the player had stopped syncing. */
    private var offered: String? = null
    private fun addSite() { host.all.open(); step = 2; host.hands.buzz(Buzz.HEART); invalidate() }
    private fun openSync() { step = if (store.synced) 2 else 0; sheet = Sheet.SYNC; invalidate() }
    fun invited(link: String) { val c = Code.read(link) ?: run { say(pocket.bad); return }; if (playing) finish(false); store.askedSync = true; if (store.synced && (store.code == c || host.all.web)) { openSync(); return }; offered = c; sheet = Sheet.SYNC; if (store.synced) agree(home?.species) else step = 0; invalidate() }
    private fun agree(k: Species?) { host.all.join(k, offered); offered = null; step = 2; if (home != null) tab = Tab.RANCH; host.hands.buzz(Buzz.HEART); host.reach() }
    private fun face(k: Species, p: Pet?, x: Float, y: Float, w: Float, h: Float) { val s = p?.seenStage ?: Stage.KID; val q = p?.seenPath ?: Path.NONE; kit.fit(kit.made("pal:$k:$s:$q") { cutPal(critters.draw(k, Pose(1f, stage = s, path = q))) }, x, y, w, h) }
    private fun syncSheet(x: Float, w: Float) {
        val all = host.all; val watch = guest; val own = barn.pet
        fun row(y: Float, icon: String, title: String, note: String, ok: Boolean): Float { kit.frame("ui-page", x, y, w, 32f); kit.icon(icon, x + 6, y + 6); kit.text(title, x + 32, y + 14, DARK, 8.8f, max = w - 62, pixel = false); kit.text(note, x + 32, y + 25, DIM, 7.2f, max = w - 62, pixel = false); if (ok) kit.icon("check", x + w - 26, y + 6); return y + 35 }
        when (step) {
            0 -> { val ask = if (offered != null) pocket.syncWeb else pocket.syncAsk; val h = 156f + kit.tall(ask, w - 4, 9f) + kit.tall(pocket.syncRest, w - 4, 7.8f); var y = board(h, pocket.syncT); y += kit.para(ask, x + 2, y, w - 4, DARK, 9f) + 8
                val a = watch?.takeIf { it.stage != Stage.EGG || own == null } ?: watch; val s = minOf(3, listOfNotNull(a, own).size); if (s > 0) for ((i, p) in listOfNotNull(a, own).withIndex()) { val cw = w / s; face(p.species, p, x + i * cw, y, cw, 44f) } else face(Species.ARMADILLO, null, x, y, w, 44f); y += 50
                y += kit.para(pocket.syncRest, x + 2, y, w - 4, DIM, 7.8f) + 8
                kit.button(x, y, w / 2 - 2, 32f, pocket.syncNo, "close") { offered = null; sheet = Sheet.NONE; host.hands.buzz(Buzz.TICK) }
                kit.button(x + w / 2, y, w / 2, 32f, pocket.syncYes, "check", on = true) { if (watch != null && own != null && watch.species != own.species) { step = 1; host.hands.buzz(Buzz.TICK) } else agree(watch?.species ?: own?.species) } }
            1 -> { val y = board(150f, pocket.syncWho); if (watch == null || own == null) { step = 0; return }; for ((i, q) in listOf(watch to pocket.watch, own to pocket.mine).withIndex()) { val (p, where) = q; val bx = x + i * w / 2; kit.frame("ui-page", bx, y + 2, w / 2 - 2, 92f); face(p.species, p, bx + 4, y + 8, w / 2 - 10, 48f); kit.text(words.species(p.species), bx + w / 4 - 1, y + 70, DARK, 10f, 0, w / 2 - 12); kit.text(where, bx + w / 4 - 1, y + 83, DIM, 7.4f, 0, w / 2 - 12, false); kit.hit(bx, y + 2, w / 2 - 2, 92f) { agree(p.species) } } }
            3 -> { val h = 156f + kit.tall(pocket.syncAuto, w - 4, 9f) + kit.tall(pocket.syncRest, w - 4, 7.8f); var y = board(h, pocket.syncT); y += kit.para(pocket.syncAuto, x + 2, y, w - 4, DARK, 9f) + 8
                val p = home; face(p?.species ?: Species.ARMADILLO, p, x, y, w, 44f); y += 50; y += kit.para(pocket.syncRest, x + 2, y, w - 4, DIM, 7.8f) + 8
                val two = Together.site && store.code == null; kit.button(x, y, if (two) w / 2 - 2 else w, 32f, pocket.done, "check", on = !two) { sheet = Sheet.NONE; host.hands.buzz(Buzz.TICK) }; if (two) kit.button(x + w / 2, y, w / 2, 32f, pocket.syncAdd, "map", on = true) { addSite() } }
            else -> { val web = Together.site; val code = store.code?.takeIf { web }; val far = if (code == null) "" else pocket.syncCode(android.net.Uri.parse(BuildConfig.SITE).host ?: ""); val h = 126f + (if (code != null) 78 + kit.tall(far, w - 4, 7.8f) else if (web) 69f else 0f); var y = board(h, pocket.syncT)
                y = row(y, "clock".takeIf { it in art.icons } ?: "bond", pocket.watch, if (host.report?.knows == false) pocket.syncOld else host.report?.let { r -> r.pet?.let { words.species(it.species) + " · " }.orEmpty() + pocket.seen(host.since(r.at, now)) } ?: pocket.syncOpen, host.report?.knows == true)
                if (code != null) { y = row(y, "map", pocket.website, if (all.web) pocket.syncOk else pocket.syncYet, all.web); kit.button(x, y, w, 28f, pocket.syncGo, "walk") { all.shown(); host.openSite("sync=$code") }; y += 34; y += kit.para(far, x + 2, y, w - 4, DIM, 7.8f) + 13; kit.text(Code.show(code), uw / 2, y, DARK, 12f, 0, w - 4); y += 8 }
                else if (web) { y = row(y, "map", pocket.website, pocket.syncNot, false); kit.button(x, y, w, 28f, pocket.syncAdd, "walk") { addSite() }; y += 34 }
                kit.button(x, y, w / 2 - 2, 28f, pocket.syncOff, "close") { all.part(); sheet = Sheet.NONE; if (home == null) tab = Tab.PALS }; kit.button(x + w / 2, y, w / 2, 28f, pocket.done, "check", on = true) { sheet = Sheet.NONE; host.hands.buzz(Buzz.TICK) } }
        }
    }

    // ---- the wide games ----
    private var stick = -1; private var stickX = 0f; private var stickY = 0f; private var stickDx = 0f; private var stickDy = 0f; private var feet = 0f; private var footAt = 0L
    private fun foot() { feet++; footAt = ms }
    /** A real step, felt by the phone. Tapping shakes it too, so that does not count twice. */
    fun stepped() { if (wide is Sprint && !paused && ms - footAt > 700) feet++ }
    private class Pad(val id: String, val x: Float, val y: Float, val r: Float)
    /** The small games count the crown as the watch's scrolling does, about this many steps to a degree. */
    private val CROWN = 8.5f
    private val pads = ArrayList<Pad>(); private val fingers = HashMap<Int, String>()
    private fun wideFrame(dt: Float) {
        val g = wide ?: return; val u = maxOf(1, Math.round(height / 135f)).toFloat(); if (o.w != g.w || o.h != g.h) o = Px(g.w, g.h); val r = reins; val wrist = host.wrist; val live = wrist.live
        if (stick >= 0 || fingers.isNotEmpty() || auto) movedAt = ms
        // Nobody has touched it for a while: the forest waits, and the screen may go dark.
        if (g is Explore && ms - movedAt > 180_000) paused = true
        if (keepScreenOn == paused) keepScreenOn = !paused
        if (live) joined = true else if (joined) { joined = false; if (!paused) say(pocket.hush) }
        if (invite(live)) say(pocket.join, 4500)
        if (!paused) {
            if (auto) g.bot(r) else { val m = hypot(stickDx, stickDy); if (g is Explore) { r.creep = abs(stickDx) < .62f; r.x = if (abs(stickDx) < .16f) 0f else if (stickDx > 0) 1f else -1f } else { val k = if (m < .16f) 0f else 1f / maxOf(1f, m); r.x = stickDx * k; r.y = stickDy * k } }
            r.calm = if (auto) 1f else if (live) wrist.calm else host.still.calm; r.crown += wrist.crown(); if (wrist.tapped()) { movedAt = ms; if (g is Sprint) r.steps += 3f else r.act = true }; r.steps += feet; feet = 0f
            // Long gaps are played in small steps, so a slow phone never skips past anything.
            var left = dt; while (left > 0f) { g.frame(minOf(left, .034f), r); left -= .034f }
        }
        g.draw(o, critters, art, hour); show(0f, 0f, u)
        for (b in g.buzzes.takeLast(1)) host.hands.buzz(b); g.buzzes.clear(); g.sounds.lastOrNull()?.let { host.hands.sing(it) }; g.sounds.clear(); g.says.lastOrNull()?.let { say(pocket.of(it), 2400) }; g.says.clear()
        for (p in g.pops) kit.text(p.text, p.x * u / kit.k, p.y * u / kit.k, if (p.good) 0xFF7CFF6B.toInt() else 0xFFFF6A5A.toInt(), 10f, 0, edge = DARK)
        if (g is Explore) { for ((a, s) in g.finds) { if (s == 3) { newFriend = a.id; store.save() }; slips.removeAll { it.pic == a.id }; slips += Slip(a.name + if (s == 3) " ${pocket.moved}" else "", if (s == 1 || a.fact.isEmpty()) pocket.stage(s) else if (s == 2) a.fact else a.more.firstOrNull() ?: a.fact, a.id, s, if (s == 1) 2.2f else 5.5f) }; g.finds.clear()
            sense(g.hits, g.lastBuzz, g.beat, g.near, g.focus?.w?.id ?: "", g.joined.size)
            // With no watch on, the phone itself gives the heartbeat, softly.
            if (!live && !paused && g.beat > 0 && ms - beatAt > 60_000 / g.beat) { beatAt = ms; if (g.near > .15f) host.hands.buzz(Buzz.TICK) } }
        if (g is Trail) sense(g.hits, g.lastBuzz, 0f, g.near, "", g.left0)
        if (g is Sprint) sense(g.hits, g.lastBuzz, 0f, g.dash.fill, "", g.score)
        hud(g, live, dt); if (g.over) finish()
    }
    private fun hud(g: Wide, live: Boolean, dt: Float) {
        val l = insetLeft / kit.k + 6; val rt = uw - insetRight / kit.k - 6; pads.clear(); val b = uh - 6
        if (g is Explore) { pads += Pad("jump", rt - 28, b - 28, 27f); pads += Pad("sniff", rt - 80, b - 22, 21f); pads += Pad("call", rt - 26, b - 80, 21f) } else if (g is Sprint) { pads += Pad("left", l + 34, b - 34, 33f); pads += Pad("right", rt - 34, b - 34, 33f); pads += Pad("leap", rt - 26, b - 94, 24f) } else pads += Pad("rope", rt - 34, b - 34, 33f)
        for (p in pads) { val on = p.id in fingers.values; kit.frame(if (on) "ui-btn-on" else "ui-btn", p.x - p.r, p.y - p.r, p.r * 2, p.r * 2); val s = if (p.r > 25) 30f else 20f; kit.icon(when (p.id) { "jump" -> "jump"; "sniff" -> "sniff"; "call" -> "bark"; "left", "right" -> "walk"; "leap" -> "jump"; else -> "endless" }, p.x - s / 2, p.y - s / 2 - 4, s); kit.text(when (p.id) { "jump" -> pocket.jump; "sniff" -> pocket.sniff; "call" -> pocket.call; "left", "right" -> pocket.step; "leap" -> pocket.leap; else -> pocket.rope }, p.x, p.y + p.r - 6, CREAM, 7.4f, 0, p.r * 2 - 6, false) }
        if (g !is Sprint) { val sx = if (stick >= 0) stickX else l + 38; val sy = if (stick >= 0) stickY else b - 38; kit.frame("ui-slot", sx - 30, sy - 30, 60f, 60f); kit.frame(if (stick >= 0) "ui-btn-on" else "ui-btn", sx - 13 + stickDx * 22, sy - 13 + stickDy * 22, 26f, 26f) }
        kit.button(rt - 26, 6f, 26f, 26f, "", "close") { finish(g is Explore) }
        if (g is Explore) { kit.frame("ui-sign", l, 6f, 122f, 26f); kit.text(g.place.name, l + 61, 22.5f, CREAM, 10f, 0, 100f); val calm = reins.calm; kit.text((if (live) pocket.watch else pocket.mine) + " · " + pocket.calm, l + 3, 41f, CREAM, 7f, edge = DARK, pixel = false, max = 100f); kit.bar(l, 43f, 90f, calm, if (calm > .6f) 0xFF7CC77F.toInt() else Scenes.GRUB)
            kit.text("${store.book.count(3)}", rt - 34, 23f, CREAM, 10f, 1, edge = DARK); kit.icon("journal", rt - 66 - kit.width("${store.book.count(3)}") + 8, 8f) }
        if (g is Trail) { kit.frame("ui-sign", l, 6f, 90f, 26f); kit.text("${g.left0} / 10", l + 45, 22.5f, CREAM, 10f, 0); kit.bar(l, 35f, 90f, 1 - g.time / g.length, Scenes.RAIL); kit.bar(rt - 68, b - 82, 68f, g.wound, if (g.target?.let { hypot(it.x - g.x, it.y - g.y) <= g.reach } == true) 0xFF7CC77F.toInt() else Scenes.HYPE); kit.text("${g.score}", rt - 34, 23f, GOLD, 10f, 1, edge = DARK) }
        if (g is Sprint) { kit.frame("ui-sign", l, 6f, 112f, 26f); kit.text(pocket.blocks(g.blocks), l + 56, 22.5f, CREAM, 10f, 0, 92f); kit.bar(l, 35f, 112f, 1 - g.time / g.length, Scenes.RAIL); kit.text("${g.score}", rt - 34, 23f, GOLD, 10f, 1, edge = DARK)
            val w = uw * .36f; val d = g.dash; val shake = if (d.near || d.act == Act.WIND) sin(ms / 20f) * 1.5f else 0f; val x = (uw - w) / 2 + shake; kit.icon("speed", x - 21, b - 20); kit.frame("ui-bar", x, b - 16, w, 12f); kit.fill(x + 4, b - 12, (w - 8) * d.fill, 4f, if (d.near && ms / 110 % 2 == 0L) CREAM else mix(GOLD, 0xFFFF3D81.toInt(), d.fill)); if (d.boosts > 0) kit.text("x${d.boosts}", x + w + 5, b - 6, GOLD, 10f, edge = DARK) }
        slips.firstOrNull()?.let { s -> s.left -= dt; val w = minOf(240f, uw - 280); val x = (uw - w) / 2 + 4; val h = if (s.stage == 1) 34f else maxOf(40f, 24 + kit.tall(s.body, w - 56, 7.6f)); kit.frame("ui-slip", x, 6f, w, h); kit.beast(s.pic)?.let { kit.fit(it, x + 5, 9f, 38f, 26f) }; kit.text(s.title, x + 48, 20f, DARK, 10f, max = w - 56); kit.para(s.body, x + 48, 23.5f, w - 56, DIM, 7.6f); if (s.left <= 0) slips.removeFirst() }
        if (slips.isEmpty() && ms < saidUntil || slips.isEmpty() && g.time < 5f) { val t = if (ms < saidUntil) said else if (g is Explore) pocket.still else if (g is Sprint) pocket.feet else pocket.drive; val w = minOf(kit.width(t, 8.6f, false) + 20, uw - 260); kit.frame("ui-slip", (uw - w) / 2, 8f, w, 24f); kit.text(t, uw / 2, 22.6f, DARK, 8.6f, 0, w - 12, false) }
        if (paused) { kit.fill(0f, 0f, uw, uh, 0x990B0820.toInt()); kit.hits.clear(); kit.hit(0f, 0f, uw, uh) { paused = false; movedAt = ms }; kit.icon("pause", uw / 2 - 20, uh / 2 - 20, 40f) }
    }

    // ---- the arcade ----
    private var miniX = 0f; private var miniY = 0f; private var miniU = 9f
    private fun miniFrame(dt: Float) {
        val g = mini ?: return; val n = Scenes.N; if (o.w != n || o.h != n) o = Px(n, n); miniU = maxOf(1f, Math.floor(width * .97 / n).toFloat()); miniX = (width - n * miniU) / 2; miniY = (top + 46) * kit.k; val wrist = host.wrist; val p = g.p
        moves.tilt = -(if (wrist.live && host.lying) wrist.tilt else host.tilt); val show = g as? Stunt; moves.crown += wrist.crown() * CROWN; if (wrist.tapped() && !game.aimed) moves.taps += 57f to 57f; if (show == null) invite(wrist.live); val sky = show?.hour(hour) ?: hour; if (auto) g.bot(moves); g.frame(dt, moves)
        if (p.zone == Zone.RANCH) Scenes.ranch(o, ms % 3_600_000 / 1000f, sky, eng.weather(p, now)) else Scenes.metro(o, ms % 3_600_000 / 1000f, sky, eng.weather(p, now)); g.draw(o, critters, ms % 3_600_000 / 1000f)
        kit.frame("ui-cover", miniX / kit.k - 5, miniY / kit.k - 5, n * miniU / kit.k + 10, n * miniU / kit.k + 10); show(miniX, miniY, miniU)
        for (b in g.buzzes.takeLast(1)) { host.hands.buzz(b); miniHits++; miniBuzz = b }; g.buzzes.clear(); g.sounds.lastOrNull()?.let { host.hands.sing(it) }; g.sounds.clear(); if (show == null) sense(miniHits, miniBuzz, animal = game.name, score = g.score)
        for (q in g.pops) kit.text(q.text, (miniX + q.x * miniU) / kit.k, (miniY + q.y * miniU) / kit.k, if (q.good) 0xFF7CFF6B.toInt() else 0xFFFF6A5A.toInt(), 10f, 0, edge = DARK)
        kit.frame("ui-sign", 8f, top + 8, uw - 46, 28f); kit.text(show?.let { words.of(it.kind.title) } ?: words.game(game), 20f, top + 25.5f, CREAM, 10f, max = uw - 110); kit.text("${g.score}", uw - 50, top + 25.5f, GOLD, 10f, 1); kit.button(uw - 34, top + 9, 26f, 26f, "", "close") { finish(false) }
        val y = (miniY + n * miniU) / kit.k + 12; kit.bar(12f, y, uw - 24, 1 - g.time / g.length, Scenes.RAIL); kit.para(if (show != null) words.of(show.kind.how) else if (!met && toldAt > 0 && ms - toldAt < 4500) pocket.join else words.gameHint(game), 20f, y + 22, uw - 40, CREAM, 10f, true); kit.frame("ui-slot", 12f, y + 42, uw - 24, (low - y - 52).coerceAtLeast(20f)); kit.icon("walk", uw / 2 - 14, (y + 42 + low - 10) / 2 - 14, 28f)
        if (g.warmup > 0f) { val s = if (g.warmup > .22f) words.ready() else words.go(); kit.text(s, uw / 2, (miniY + n * miniU / 2) / kit.k, CREAM, 20f, 0, edge = DARK) }
        if (g.over) finish()
    }
    private var miniBuzz = Buzz.TICK

    // ---- touch ----
    /** True for a touch that began on the page itself. Hands that were busy in a game take a moment to stop, so the results ignore them for a second. */
    private var pressing = false; private var doneAt = 0L
    private var downX = 0f; private var downY = 0f; private var lastY = 0f; private var dragging = false; private var speed: VelocityTracker? = null
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean { if (making != null) return true; if (wide != null) wideTouch(e) else if (mini != null) miniTouch(e) else pageTouch(e); if (!playing) invalidate(); return true }
    private fun press(x: Float, y: Float): Boolean { val h = kit.hits.lastOrNull { x in it.l..it.r && y in it.t..it.b } ?: return false; tapX = x; tapY = y; h.run(); performClick(); return true }
    private fun pageTouch(e: MotionEvent) {
        val x = e.x / kit.k; val y = e.y / kit.k; (speed ?: VelocityTracker.obtain().also { speed = it }).addMovement(e)
        if (e.actionMasked == MotionEvent.ACTION_DOWN) pressing = sheet != Sheet.DONE || ms - doneAt > 1000
        if (!pressing) { speed?.recycle(); speed = null; return }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = x; downY = y; lastY = y; dragging = false; fling = 0f; kit.fx = x; kit.fy = y }
            MotionEvent.ACTION_MOVE -> { if (!dragging && hypot(x - downX, y - downY) > 5) { dragging = true; kit.fx = -1f; kit.fy = -1f }; if (dragging && (tab != Tab.RANCH || sheet != Sheet.NONE)) move(lastY - y); lastY = y }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { kit.fx = -1f; kit.fy = -1f; val v = speed; v?.computeCurrentVelocity(1000); if (e.actionMasked == MotionEvent.ACTION_UP) { if (!dragging) press(x, y) else if (tab == Tab.RANCH && sheet == Sheet.NONE && downY - y > 40 && (v?.yVelocity ?: 0f) < -400 * kit.k && yard.at(downX * kit.k / yardU, downY * kit.k / yardU)?.let { it.kind != Yard.Kind.WILD } == true) setOff(Bonus.CATAPULT) else if (tab != Tab.RANCH || sheet != Sheet.NONE) fling = -(v?.yVelocity ?: 0f) / kit.k }; v?.recycle(); speed = null }
        }
    }
    private fun wideTouch(e: MotionEvent) {
        val i = e.actionIndex; val id = e.getPointerId(i); val x = e.getX(i) / kit.k; val y = e.getY(i) / kit.k; val g = wide
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> { val p = pads.firstOrNull { hypot(x - it.x, y - it.y) < it.r * 1.35f }
                if (paused) press(x, y) else if (p != null) { fingers[id] = p.id; when (p.id) { "jump" -> reins.hold = true; "sniff" -> reins.act = true; "call" -> reins.call = true; "rope" -> reins.hold = true; "leap" -> reins.hold = true; "left", "right" -> foot() } } else if (press(x, y)) {} else if (g is Sprint) foot() else if (stick < 0 && x < uw * .55f) { stick = id; stickX = x; stickY = y; stickDx = 0f; stickDy = 0f } }
            MotionEvent.ACTION_MOVE -> for (j in 0 until e.pointerCount) if (e.getPointerId(j) == stick) { stickDx = ((e.getX(j) / kit.k - stickX) / 26).coerceIn(-1f, 1f); stickDy = ((e.getY(j) / kit.k - stickY) / 26).coerceIn(-1f, 1f) }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> lift(id, g)
            MotionEvent.ACTION_CANCEL -> { for (f in fingers.keys.toList()) lift(f, null); lift(stick, null) }
        }
    }
    private fun lift(id: Int, g: Wide?) { if (id == stick) { stick = -1; stickDx = 0f; stickDy = 0f }; when (fingers.remove(id)) { "jump", "leap" -> reins.hold = false; "rope" -> { reins.hold = false; if (g is Trail) reins.act = true } } }
    private fun miniTouch(e: MotionEvent) {
        val i = e.actionIndex; val x = e.getX(i); val y = e.getY(i); val gx = ((x - miniX) / miniU).coerceIn(0f, 113f); val gy = ((y - miniY) / miniU).coerceIn(0f, 113f)
        when (e.actionMasked) { MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> if (!press(x / kit.k, y / kit.k)) { moves.held = true; moves.taps += gx to gy }; MotionEvent.ACTION_MOVE -> moves.drag = ((e.getX(0) - miniX) / miniU).coerceIn(0f, 113f); MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> moves.held = false }
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
