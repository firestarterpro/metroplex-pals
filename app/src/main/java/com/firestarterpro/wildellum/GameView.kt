package com.firestarterpro.wildellum

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/** The whole game screen: one pixel picture scaled up, with sharp text on top. */
@SuppressLint("ViewConstructor")
class GameView(private val host: MainActivity, val store: Store) : View(host) {
    /** ALONG is while a game is open on the phone: the watch is then the pal's senses. */
    enum class Mode { PICK, HOME, MENU, GAME, RIDE, STATS, WORKOUT, ALONG }
    /** What the picture chooser is choosing. */
    private enum class Pick { PAL, START, LOOK, HAT, SCENE }
    private class Item(val icon: Px, val label: String, val stay: Boolean = false, val res: String = "", val note: String = "", val run: () -> Unit)

    private val n = Scenes.N
    private val o = Px(n, n)
    private val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    private val critters = Critters()
    private val smooth = Paint().apply { isFilterBitmap = false }
    private val crisp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val iconCache = HashMap<String, Bitmap?>()
    private val bgCache = HashMap<String, IntArray?>()
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); textAlign = Paint.Align.CENTER }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val eng = store.engine
    var pet: Pet? = store.load()
    var words = Words(store.lang, host.phone)
    var mode = if (pet == null) Mode.PICK else Mode.HOME
    var demoHour: Float? = null; var demoDay: Int? = null; var demoBpm = 0; var demoSteps = 0f
    var scenery = store.scenery; var light = store.light

    private var items = listOf<Item>(); private var at = 0; private var slide = 0f
    /** Where back goes from a menu inside a menu, and how to draw the open menu again after something in it changed. */
    private var up: (() -> Unit)? = null; private var again: (Int) -> Unit = {}; private var rootAt = 0
    private var ask = Pick.PAL; private var askFor = Species.ARMADILLO
    private var sure = false
    private var said = ""; private var saidUntil = 0L
    private var trickAt = 0L; private var chewUntil = 0L; private var eating: Px? = null; private var sweepAt = 0L; private var partyUntil = 0L; private var awakeUntil = 0L
    private var px = 56f; private var goal = 56f; private var goalAt = 0L; private var left = false
    private var lookX = 0; private var lookY = 0; private var lookUntil = 0L
    private var playing = Games.CATCH; private var game: MiniGame? = null; private val moves = Moves(); var tilt = 0f
    private var actAt = 0L; private val actFor = 3600L
    /** Debug builds only: let the game play itself, or hold a pet at one point of its own act. */
    var autoplay = false; var demoAct = -1f
    private var driven = 0f; private var roll = 0f; private var clack = 0
    private var crownSum = 0f; private var crownRest = 0L
    private var lastFrame = 0L; private var tickAt = 0L
    /** True while the app is in front. */
    var running = false; private set
    private val factor = ViewConfiguration.get(host).scaledVerticalScrollFactor

    init { isFocusable = true; isFocusableInTouchMode = true; keepScreenOn = false }
    /** Always square, so a phone shows the same round picture in the middle of its screen. */
    override fun onMeasure(w: Int, h: Int) { val side = minOf(MeasureSpec.getSize(w), MeasureSpec.getSize(h)); setMeasuredDimension(side, side) }

    private val ms get() = SystemClock.elapsedRealtime()
    private val now get() = System.currentTimeMillis() / 60_000
    private val clock: Float get() = demoHour ?: Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) + it.get(Calendar.MINUTE) / 60f }
    /** The hour the scenery shows, which the player can hold still. Pals sleep by the real clock. */
    private val hour: Float get() = (light.hour ?: clock).let { (game as? Stunt)?.hour(it) ?: it }
    private val night get() = clock >= 22 || clock < 6
    /** Today as month * 100 + day. */
    private val today: Int get() = demoDay ?: Calendar.getInstance().let { (it.get(Calendar.MONTH) + 1) * 100 + it.get(Calendar.DAY_OF_MONTH) }

    /** Which card of the walkthrough is up, or -1. It comes by itself at the first start, after starting over, and from the settings. */
    private var tour = -1; private val cards by lazy { Tour.wrist(!host.phone) }
    private fun startTour(at: Int = 0) { tour = at; crownSum = 0f; host.backTrap(true); invalidate() }
    private fun turn(d: Int) { if (tour + d >= cards.size) endTour() else { tour = (tour + d).coerceAtLeast(0); host.buzz(Buzz.TICK) } }
    private fun endTour() { tour = -1; store.toured = true; crownSum = 0f; crownRest = ms + 700; host.buzz(Buzz.HEART); host.backTrap(trapped()) }
    /** The phone has just turned on sharing one pal. */
    fun joined() { if (running && (mode == Mode.HOME || mode == Mode.PICK)) { say(Pocket(store.lang).wristIn, 4000); host.buzz(Buzz.HEART) } }
    private fun card(c: Canvas) {
        val p = Pocket(store.lang); val k = cards.getOrNull(tour) ?: return; val last = tour == cards.size - 1; pill.color = 0xF00B0D18.toInt(); c.drawCircle(width / 2f, height / 2f, width / 2f, pill)
        resBmp(k.res)?.let { val r = width * .085f; c.drawBitmap(it, null, RectF(width / 2f - r, height * .15f - r, width / 2f + r, height * .15f + r), crisp) }
        line(c, words.of(k.title), .315f, .066f, Scenes.RAIL, .74f); for ((i, s) in k.text.withIndex()) line(c, words.of(s), .41f + i * .078f, .056f, wide = .84f)
        pill.color = Scenes.RAIL; c.drawRoundRect(width * .3f, height * .645f, width * .7f, height * .775f, height * .065f, height * .065f, pill); text.textSize = height * .058f; text.color = 0xFF0B0D18.toInt(); c.drawText(if (last) p.wristOk else p.next, width / 2f, height * .73f, text)
        for (d in cards.indices) { pill.color = if (d == tour) Color.WHITE else 0x55FFFFFF; c.drawCircle(width / 2f + (d - (cards.size - 1) / 2f) * width * .036f, height * .82f, width * .01f, pill) }
        if (!last) line(c, p.skip, .91f, .054f, 0xFFB8C0D8.toInt(), .3f)
    }
    fun resume() { running = true; if (tour < 0 && !store.toured && !store.frozen && !host.phone) startTour(); kept = pet?.let { store.lives(it.species).size } ?: 0; missed += store.takeNews(); tickAt = 0; lastFrame = 0; shared = null; visitor = ""; visitAt = ms + 12_000; requestFocus(); rejoin(); invalidate() }
    fun pause() { running = false; swept(); if (game is Stunt) endStunt(); if (mode == Mode.GAME || mode == Mode.ALONG) go(Mode.HOME); if (sweatFrom > 0) store.sweat(sweatFrom, now); pet?.let { store.save(it) }; store.keepNews(missed); missed.clear() }
    /** Says once that a new season has begun, when nothing else is being said. */
    private fun greet() {
        if (store.frozen || mode != Mode.HOME || ms < saidUntil) return
        val s = Season.on(today) ?: return; val key = Season.key(today, Calendar.getInstance().get(Calendar.YEAR)) ?: return
        if (store.firstSight(key) && (store.seasons || scenery.show == Show.EVENINGS || scenery.show == Show.ALL_DAY)) say(words.seasonHere(s), 4500)
    }
    fun say(s: String, forMs: Long = 2600) { said = s; saidUntil = ms + forMs }

    /** True while going back leads somewhere inside the app. */
    private fun trapped() = tour >= 0 || mode != Mode.HOME && !(mode == Mode.PICK && ask == Pick.PAL && pet == null)
    private fun go(m: Mode) {
        if (m != Mode.HOME && m != Mode.MENU) swept()
        mode = m; keepScreenOn = m == Mode.GAME || m == Mode.RIDE || m == Mode.ALONG; host.tiltOn(m == Mode.GAME || m == Mode.ALONG); host.pulse(m == Mode.WORKOUT); host.backTrap(trapped())
        sure = false; crownSum = 0f; slide = 0f
    }
    /** One step back. False when there is nowhere left to go. */
    fun back(): Boolean = if (tour >= 0) { endTour(); true } else when (mode) {
        Mode.MENU -> { up?.invoke() ?: go(Mode.HOME); true }
        Mode.WORKOUT -> { endWorkout(); true }
        Mode.GAME, Mode.STATS, Mode.RIDE -> { if (game is Stunt) endStunt() else go(Mode.HOME); true }
        Mode.ALONG -> { quitGame = sense?.game ?: 0; leaveAlong(); true }
        Mode.PICK -> when {
            ask == Pick.START && over -> { openMenu(12); openSettings(); true }
            ask == Pick.START -> { chooser(Pick.PAL, askFor.ordinal); true }
            ask != Pick.PAL -> { openStyle(ask.ordinal - Pick.LOOK.ordinal); true }
            pet != null -> { go(Mode.HOME); true }
            else -> false
        }
        else -> false
    }

    // ---- menus ----
    private fun open(list: List<Item>, start: Int, parent: (() -> Unit)?, redo: (Int) -> Unit) { items = list; at = start; up = parent; again = redo; slide = 0f; sure = false; if (mode != Mode.MENU) go(Mode.MENU) }
    private val toRoot = { openMenu(rootAt) }
    private fun openMenu(start: Int = 0) {
        val p = pet ?: return; val z = p.zone; rootAt = start
        open(listOf(
            Item(Icons.feed, words.feed(z), true, "icon_taco") { openFood() },
            Item(Icons.play, words.play(z), true, "icon_beach_ball") { openGames() },
            Item(Icons.train, words.ride(z.other), res = "icon_commuter_train") { startRide() },
            Item(Icons.boot, words.workout(z), true, "icon_step_bonus_shoe") { host.workout() },
            Item(Icons.clean, words.clean(z), res = "icon_sparkling_broom") { clean() },
            if (p.asleep) Item(Icons.wake, words.wake(), res = "icon_wakeup_sun") { p.asleep = false; awake(); host.buzz(Buzz.TICK) } else Item(Icons.sleep, words.sleep(z), res = "icon_sleep_moon") { p.asleep = true; awakeUntil = 0; host.buzz(Buzz.SOFT) },
            Item(Icons.focus, words.focus(z), res = "icon_laptop") { clockIn() },
            Item(Icons.manners, words.discipline(z), res = "icon_megaphone") { calledDown(eng.callDown(p)) },
            Item(Icons.health, words.health(z), res = "icon_health_heart") { cured(eng.cure(p)) },
            Item(Icons.paw, words.swap(), true, "icon_paw_print") { chooser(Pick.PAL, p.species.ordinal) },
            Item(Icons.gear, words.style(), true, "acc_explorer_hat") { openStyle() },
            Item(Icons.stats, words.stats(), true, "icon_bar_chart") { go(Mode.STATS) },
            Item(Icons.gear, words.settings(), true, "icon_settings_gear") { openSettings() },
            // Last, so one click back from the first is enough to get here.
            Item(Icons.play, words.bonuses(), true, "icon_nye_party_popper") { openBonuses() }), start, null, ::openMenu)
    }
    private fun foodRes(f: Food) = when (f) {
        Food.BREAKFAST_TACO -> "icon_taco"; Food.KOLACHE -> "icon_berry_pie"; Food.BRISKET -> "icon_food_bbq_brisket"; Food.SWEET_TEA -> "icon_food_sweet_tea"
        Food.TRUCK_TACO -> "icon_taco"; Food.RAMEN -> "icon_ramen"; Food.CORNER_SNACK -> "icon_food_boba"; Food.COFFEE -> "icon_iced_coffee"
    }
    private fun openFood(start: Int = 0) {
        val p = pet ?: return
        open(Food.entries.filter { it.zone == p.zone }.map { f -> Item(Icons.food[f]!!, words.food(f), res = foodRes(f)) { eat(f) } }, start, toRoot, ::openFood)
    }
    private fun gameRes(g: Games) = when (g) {
        Games.CATCH -> "icon_taco"; Games.ECHO -> "icon_sleep_moon"; Games.RUN -> "icon_step_bonus_shoe"; Games.SONG -> "icon_music_note"
        Games.POUNCE -> "icon_paw_print"; Games.BALANCE -> "icon_beach_ball"; Games.FREEZE -> "icon_gameday_foam_finger"
    }
    /** Every pal can play every game. Its own comes first. */
    private fun openGames(start: Int = 0) {
        val p = pet ?: return; val own = Animals.of(p.species).game
        open((listOf(own) + (Games.entries - own)).map { g -> Item(Icons.play, words.game(g), res = gameRes(g), note = store.best(g).let { if (it > 0) words.best(it) else "" }) { startGame(g) } }, start, toRoot, ::openGames)
    }
    /** Every power-up, always open. The pal's own comes first. */
    private fun openBonuses(start: Int = 0) { val p = pet ?: return; open(Bonus.list(p.species).map { b -> Item(Icons.play, words.of(b.title), res = b.res, note = b.own?.let { if (it == p.species) words.ownBonus() else words.slotOf(it) } ?: "") { setOff(b) } }, start, toRoot, ::openBonuses) }
    /** How the pal and its world look. None of this changes how it grows. The first three are in the order of [Pick]. */
    private fun openStyle(start: Int = 0) {
        val p = pet ?: return; val sky = eng.sky
        open(listOf(
            Item(Icons.egg, words.age(), true, "icon_spotted_egg", words.look(p.look, false)) { chooser(Pick.LOOK, p.look.ordinal) },
            Item(Icons.gear, words.hats(), true, "acc_baseball_cap", words.of(p.hat.title)) { chooser(Pick.HAT, p.hat.ordinal) },
            Item(Icons.ranch, words.scenery(), true, scenery.sample(today)?.icon ?: "icon_retire_barn", words.scenery(scenery)) { openScenery() },
            Item(Icons.wake, words.light(), true, if (light == Light.NIGHT) "icon_sleep_moon" else "icon_wakeup_sun", words.light(light)) { light = Light.entries[(light.ordinal + 1) % Light.entries.size]; store.light = light; openStyle(3) },
            Item(Icons.cloud, words.sky(), true, "", words.sky(sky)) { eng.sky = Weather.entries.getOrNull(if (sky == null) 0 else sky.ordinal + 1); store.saveSky(); openStyle(4) }), start, toRoot, ::openStyle)
    }
    fun openScenery() { if (pet != null && pet?.stage != Stage.EGG) chooser(Pick.SCENE, Scenery.all.indexOf(scenery)) }
    private fun openSettings(start: Int = 0) {
        val p = pet ?: return; val k = if (host.phone) 4 else 5 // Only a watch can notice workouts by itself.
        open(listOfNotNull(
            Item(Icons.lang, words.lang.label, true, "icon_language_globe") { store.lang = Lang.entries[(store.lang.ordinal + 1) % Lang.entries.size]; words = Words(store.lang, host.phone); openSettings(0) },
            Item(Icons.bell, words.hollers(store.hollers), true, "icon_notification_bell") { host.toggleHollers(); openSettings(1) },
            Item(Icons.bell, words.seasonAlerts(store.seasons), true, "icon_winter_gift_box") { host.toggleSeasons(); openSettings(2) },
            Item(Icons.boot, words.stepsBonus(store.steps), true, "icon_step_bonus_shoe") { host.toggleSteps(); openSettings(3) },
            if (host.phone) null else Item(Icons.health, words.spot(store.spot), true, "icon_health_heart") { host.toggleSpot(); openSettings(4) },
            Item(Icons.buzz, words.buzz(store.buzz), true, "icon_vibration_watch") { store.buzz = !store.buzz; host.buzz(Buzz.HEART); openSettings(k) },
            Item(Icons.note, words.sound(store.sound), true, "icon_music_note") { store.sound = !store.sound; host.sing(Animals.of(p.species).voice); openSettings(k + 1) },
            Item(Icons.paw, words.tour(), true, "icon_step_bonus_shoe") { go(Mode.HOME); startTour() },
            Item(Icons.egg, words.startOver(), true, "icon_spotted_egg", words.started()) { askFor = p.species; host.buzz(Buzz.TICK); chooser(Pick.START, 0, true) },
            store.lives(p.species).size.let { if (it == 0) null else Item(Icons.paw, words.bringBack(), true, "icon_wakeup_sun", words.kept(it)) { relive(Do.BACK) } },
            if (eng.canRetire(p, now)) Item(Icons.ranch, words.retire(), true, "icon_retire_barn") { confirm { retire(p) } } else null), start, toRoot, ::openSettings)
    }
    /** Retiring takes two taps. */
    private fun confirm(f: () -> Unit) { if (sure) { sure = false; f() } else { sure = true; host.buzz(Buzz.THUD) } }
    /** A retired pal earns its star and waits in its slot like any other. */
    private fun retire(p: Pet) { store.legacy = eng.retire(p); p.retired = true; store.picked(); store.park(p); pet = null; missed.clear(); store.clearPet(); chooser(Pick.PAL, p.species.ordinal) }
    /** How many earlier lives the slot of the pal that is out keeps. */
    private var kept = 0
    /** Starts the pal that is out over, or brings back the life before. The rules in Care keep the other one. */
    private fun relive(act: Do, look: Look = Look.OWN) {
        val p = pet ?: return; val b = store.barn(p); if (Care(eng).apply(b, Ask("here", act, "$look:${p.species}", now), now) != Answer.DONE) return
        store.save(b); pet = b.pet; fresh(); kept = b.lives(p.species); go(Mode.HOME); crownRest = ms + 1500; host.buzz(Buzz.HEART); if (pet?.stage != Stage.EGG) { awake(); host.sing(Animals.of(p.species).voice) }
        if (act == Do.FRESH) { say(words.started(), 3500); startTour() } else say(words.broughtBack(), 3000)
    }
    /** Debug builds only: opens a screen without touching the watch, so screenshots never send taps to a lock screen. */
    fun demoOpen(s: String, pick: Int = 0) {
        keepScreenOn = true; val p = pet
        when (s) { "game" -> startGame(); "ride" -> startRide(); "swap" -> chooser(Pick.PAL, (p?.species?.ordinal ?: 0) + 1); "menu" -> openMenu(pick); "games" -> { openMenu(1); openGames(pick) }; "bonus" -> play(Bonus.entries[pick.mod(Bonus.entries.size)]); "bonuses" -> { openMenu(13); openBonuses(pick) }; "style" -> { openMenu(10); openStyle(pick) }; "look" -> chooser(Pick.LOOK, pick); "hats" -> chooser(Pick.HAT, pick); "scenery" -> chooser(Pick.SCENE, pick); "start" -> { askFor = p?.species ?: Species.LACY; chooser(Pick.START, pick) }; "workout" -> startWorkout()
             "food" -> { openMenu(); openFood() }; "settings" -> { openMenu(); openSettings(pick) }; "sync" -> startTour(cards.size - 1); "tour" -> startTour(pick); "stats" -> go(Mode.STATS); "along", "alongtrail" -> demoAlong(s == "alongtrail", pick); "tap" -> tapPet(); "brisket" -> eat(Food.BRISKET); "love" -> p?.let { eat(it.species.ranchLove) } }
        keepScreenOn = true
    }
    fun refreshMenu() { if (mode == Mode.MENU) again(at) }

    // ---- actions ----
    private fun awake() { awakeUntil = ms + 90_000 }
    private fun eat(f: Food) { val p = pet ?: return; p.asleep = false; fed(p, f, if (f == p.species.wont) Answer.WONT else if (eng.feed(p, f)) Answer.DONE else Answer.FULL) }
    // What each kind of care looks, feels and sounds like, whether it was asked for here or on the phone.
    private fun fed(p: Pet, f: Food, what: Answer) {
        awake()
        if (what == Answer.WONT) { say(words.wont()); host.sing(Animals.of(p.species).voice); host.buzz(Buzz.THUD) }
        else if (what == Answer.DONE) { eating = Icons.food[f]; chewUntil = ms + 2400; host.buzz(Buzz.CHOMP); host.sfx("sfx_eat", Sfx.eat); if (p.species.loves(f)) { say(words.loved()); partyUntil = ms + 1200 } } else { say(words.full()); host.buzz(Buzz.SOFT) }
    }
    private fun calledDown(earned: Boolean) { awake(); if (earned) { say(words.thanks()); trickAt = ms } else say(words.noNeed()); host.buzz(Buzz.THUD) }
    private fun cured(was: Boolean) { awake(); if (was) { partyUntil = ms + 1500; say(words.thanks()) } else say(words.healthy()); host.buzz(Buzz.HEART) }
    private fun petted(p: Pet) { trickAt = ms; actAt = ms + 6000; host.buzz(Animals.of(p.species).buzz); host.sing(Animals.of(p.species).voice) }
    private fun warmed(p: Pet) {
        trickAt = ms; host.buzz(Buzz.TICK)
        if (p.stage != Stage.EGG) { say(words.hatched(), 3500); partyUntil = ms + 3000; awake(); host.buzz(Buzz.PARTY); host.sing(Animals.of(p.species).voice) } else host.sfx("sfx_warm", Sfx.warm(p.warmth))
    }
    private fun arrived(p: Pet) { px = 56f; partyUntil = ms + 1800; say(words.arrived(p.zone), 3200); host.buzz(Buzz.PARTY) }
    private fun clean() { val p = pet ?: return; awake(); if (p.mess > 0) { sweepAt = ms; host.buzz(Buzz.SWEEP); host.sfx("sfx_clean", Sfx.clean) } else say(words.tidy()) }
    /** Finishes a sweep that something else cuts short, so the mess is gone all the same. */
    private fun swept() { val p = pet ?: return; if (ms - sweepAt < SWEEP && p.mess > 0) eng.clean(p) }
    private fun clockIn() {
        val p = pet ?: return; awake()
        if (eng.clockedIn(p, now)) p.clockInUntil = 0 else { eng.clockIn(p, now); say("${words.focus(p.zone)} · ${words.minutes(Engine.CLOCK_IN)}") }
        host.buzz(Buzz.HEART); store.save(p)
    }
    private fun startGame(g: Games? = null) {
        val p = pet ?: return; p.asleep = false; awake(); moves.clear(); moves.held = false; playing = g ?: Animals.of(p.species).game
        game = MiniGame.of(p, pick = playing).also { it.fit = hatOf(p); it.hat = hatPx(it.fit) }; go(Mode.GAME); say(words.gameHint(playing), 2200)
    }
    /** The bonus last set off by hand here, for the phone to join in with. See [Barn.show]. */
    var shown = ""; private set
    /** Sets off a power-up. It never wakes a pal that sleeps. */
    private fun setOff(b: Bonus) { val p = pet ?: return; if (p.stage == Stage.EGG) return; eng.boon(p, b); store.save(p); play(b); if (!store.frozen) { shown = "$b:${System.currentTimeMillis()}"; if (store.paired) Phone.report(host, true) } }
    private fun play(b: Bonus, far: Boolean = false) { val p = pet ?: return; if (p.stage == Stage.EGG) return; swept(); moves.clear(); moves.held = false; val fit = hatOf(p); game = Stunt(b, p, far = far, hats = ::hatPx).also { it.fit = fit; it.hat = hatPx(fit) }; go(Mode.GAME); say(words.of(b.how), 2200); host.buzz(Buzz.PARTY); host.sing(Sfx.newBest) }
    private fun endStunt() { val g = game; game = null; go(Mode.HOME); crownRest = ms + 1500; px = 56f; val p = pet ?: return; if (g != null) eng.treats(p, g.score); store.save(p); partyUntil = ms + 1200 }
    private fun startRide() { driven = 0f; roll = 0f; clack = 0; pet?.let { it.asleep = false; it.clockInUntil = 0 }; awake(); go(Mode.RIDE); say(words.rideHint(), 2600) }

    // ---- working out together ----
    var heart = Heart(); private set
    var dash = Dash(); private set
    private var sweatFrom = 0L; private var brightUntil = 0L
    /** `since` is when a workout that the watch spotted began, in epoch minutes, so its first minutes count too. */
    fun startWorkout(since: Long = 0) {
        val p = pet ?: return; if (p.stage == Stage.EGG) return
        heart = Heart(); dash = Dash(); if (sweatFrom == 0L) sweatFrom = if (since in now - 60..now) since else now
        store.sweat(sweatFrom, now); p.asleep = false; awake(); brightUntil = ms + 120_000; go(Mode.WORKOUT); say(words.workoutHint(), 3500); host.buzz(Buzz.HEART)
    }
    private fun endWorkout(end: Long = now) {
        val min = (end - sweatFrom).coerceIn(0, 600).toInt(); sweatFrom = 0; store.sweat(0, 0); go(Mode.HOME); val p = pet ?: return
        eng.workout(p, min); store.save(p); awake(); px = 56f; crownRest = ms + 1500; say(words.workedOut(min), 4000)
        if (min > 0) { partyUntil = ms + 2600; host.buzz(Buzz.PARTY); host.sfx("sfx_level_up", Sfx.levelUp) }
    }
    /** A workout keeps counting while the screen is dark or the app is closed. One that was left alone for three hours ended when it was last seen. */
    private fun rejoin() {
        if (store.frozen) return
        if (sweatFrom == 0L) sweatFrom = store.sweatFrom
        if (sweatFrom == 0L) return
        if (pet?.stage == Stage.EGG) { sweatFrom = 0; store.sweat(0, 0); return } // The phone brought out an egg since, and eggs do not run.
        heart = Heart(); dash = Dash(); brightUntil = ms + 120_000; if (now - store.sweatSeen > 180) endWorkout(store.sweatSeen) else if (mode != Mode.WORKOUT) go(Mode.WORKOUT)
    }
    private fun workout(p: Pet, t: Float, dt: Float) {
        if (demoBpm > 0) heart.hear(demoBpm); dash.steps(demoSteps * dt); heart.frame(dt); dash.frame(dt, heart); dash.cues.forEach { cue(it) }; dash.cues.clear(); keepScreenOn = ms < brightUntil; if (sweatFrom > 0) store.sweat(sweatFrom, now)
        scene(p, t); Speed.world(o, dash.blur, roll); roll += dt * (heart.bpm * .42f + dash.blur * 280); val dark = Scenes.dark(hour); val trick = (1 - (ms - trickAt) / 900f).coerceIn(0f, 1f)
        val dust = mix(rgb(if (p.zone == Zone.RANCH) 0xE8D3A2 else 0xC9D2E6), rgb(0x101A4A), dark * .5f)
        for (i in 0 until 9) { val x = 114 - (roll * (1 + i % 3 * .25f) + i * 41) % 130; o.rect(x.toInt(), 93 + i * 5 % 13, 5 + i % 3 * 3, 1, dust) }
        val x = 56 + dash.x; val kind = Animals.of(p.species); val off = dash.act == Act.GONE
        if (dash.whirl) Speed.kick(o, x, 94f, t, if (off || dash.act == Act.WIND) 1f else dash.power.coerceAtMost(1f), dust, off || dash.act == Act.RUN && dash.effort == Effort.PEAK)
        if (off) { if (dash.at < 1.2f) Speed.cloud(o, 46f, 94f, dash.at, dust); Speed.ribbons(o, x, 66f, listOf(Scenes.HYPE, Scenes.RAIL, rgb(0x35E0D0))) }
        val mood = if (trick > 0 || off || dash.act == Act.BACK) Mood.HAPPY else if (dash.act == Act.WIND) Mood.WILD else Mood.OK
        critters.put(o, p.species, Pose(heart.step, mood, p.seenStage, p.seenPath, trick = if (dash.whirl) 0f else trick, run = true, zone = p.zone, dark = dark, hat = hatPx(hatOf(p)), fit = hatOf(p), rush = dash.rush, spin = if (dash.whirl) dash.spin else -1f),
            x, 94 - if (dash.whirl) (sin((1 - trick) * 3.14f) * 14 * (if (trick > 0) 1 else 0)).toInt() else 0, shadow = 94, ghosts = if (off) 4 else if (dash.act == Act.RUN && dash.fast) dash.effort.ordinal else 0, gap = if (off) 15 else if (kind.sideways) 8 else 6)
        Scenes.weather(o, t, eng.weather(p, now), 74); Scenes.ring(o, p.grub / 100, p.hype / 100, p.rest / 100, p.commute / 100, p.zone, t)
        Speed.bar(o, dash, t); val k = 1.5f + heart.thump * .8f; val c = rgb(0xFF4F6D); o.ell(38 - 1.5f * k, 21f, 1.9f * k, 1.9f * k, c); o.ell(38 + 1.5f * k, 21f, 1.9f * k, 1.9f * k, c); o.poly(c, 38 - 3.2f * k, 21 + .7f * k, 38 + 3.2f * k, 21 + .7f * k, 38f, 21 + 4.4f * k)
    }

    private fun cue(c: Cue) = when (c) {
        Cue.FAST -> { host.buzz(Buzz.GALLOP); host.sing(Sfx.jump) }
        Cue.NEAR -> { host.buzz(Buzz.HEART); host.sing(Sfx.warm(6)) }
        Cue.WIND -> { host.buzz(Buzz.ROLL); host.sing(Sfx.windUp) }
        Cue.ZOOM -> { host.buzz(Buzz.PARTY); host.sing(Sfx.zoom) }
        Cue.LAP -> host.buzz(Buzz.CLACK)
        Cue.BACK -> { host.buzz(Buzz.THUD); host.sing(Animals.of(pet?.species ?: Species.LACY).voice) }
    }

    private fun tapEgg() {
        val p = pet ?: return; val out = eng.warm(p, now); warmed(p); if (out) store.save(p)
    }

    // ---- what the phone asks for ----
    /** News that has not been told yet. It waits while the app is not in front, or while a menu hides the words. */
    private val missed = ArrayList<News>()
    /** Carries out the phone's requests on the pal that is out here, and shows them as if they had been done on the watch. */
    fun asked(asks: List<Ask>) {
        val was = pet; if (store.frozen) return
        val b = store.barn(was); was?.let { b.tell(eng.tick(it, now)) }
        val new = asks.filter { it.id !in b.done }.sortedBy { it.at }; val any = Care(eng).work(b, asks, now); if (!any && b.news.isEmpty()) return
        // Off screen it stays in the save, and is told on the way back in.
        val news = if (running) b.takeNews() else emptyList()
        store.cool(was, b); store.save(b); pet = b.pet; val p = b.pet ?: return; if (p !== was) fresh(); kept = b.lives(p.species); missed += news; if (!any) return
        val got = new.mapNotNull { a -> b.done[a.id]?.second?.takeIf { it in SHOWN }?.let { a to it } }; if (got.isEmpty()) return
        val left = got.any { it.first.act == Do.RIDE && it.second == Answer.DONE }
        if (p !== was) {
            // Whatever is open belongs to the pal that left. Only a workout goes on with the new one, unless that is an egg or the workout was long over.
            if (p.stage == Stage.EGG || store.sweatFrom == 0L) sweatFrom = 0
            if (mode != Mode.HOME && mode != Mode.ALONG && (mode != Mode.WORKOUT || sweatFrom == 0L)) { go(Mode.HOME); crownRest = ms + 1500 }
        } else if (mode == Mode.MENU || mode == Mode.STATS || mode == Mode.RIDE && left) { go(Mode.HOME); crownRest = ms + 1500 }
        // Nothing buzzes or talks over a game. The ring around the edge moves all the same.
        if (!running || mode == Mode.GAME || mode == Mode.ALONG) return
        for ((a, what) in got.drop(got.indexOfLast { it.first.act in listOf(Do.SWAP, Do.FRESH, Do.BACK) }.coerceAtLeast(0))) show(p, a, what)
    }
    private fun show(p: Pet, a: Ask, what: Answer) {
        val done = what == Answer.DONE; if (a.act != Do.SLEEP && a.act != Do.BONUS) awake()
        when (a.act) {
            Do.FEED -> Food.entries.find { it.name == a.arg }?.let { fed(p, it, what) }
            Do.CLEAN -> if (done) { sweepAt = ms; partyUntil = ms + 1600; host.buzz(Buzz.SWEEP); host.sfx("sfx_clean", Sfx.clean) } else say(words.tidy())
            Do.SLEEP -> { awakeUntil = 0; host.buzz(Buzz.SOFT) }
            Do.WAKE -> host.buzz(Buzz.TICK)
            Do.FOCUS -> { if (eng.clockedIn(p, now)) say("${words.focus(p.zone)} · ${words.minutes(Engine.CLOCK_IN)}"); host.buzz(Buzz.HEART) }
            Do.MANNERS -> calledDown(done)
            Do.CURE -> cured(done)
            Do.PET -> petted(p)
            Do.WARM -> if (done) warmed(p)
            Do.HAT, Do.LOOK -> if (a.arg.substringAfter(':', p.species.name) == p.species.name) { trickAt = ms; host.buzz(Buzz.HEART) }
            Do.SWAP -> { host.buzz(Buzz.HEART); if (p.stage != Stage.EGG) host.sing(Animals.of(p.species).voice) }
            Do.FRESH, Do.BACK -> { say(if (a.act == Do.BACK) words.broughtBack() else words.started(), 3000); host.buzz(Buzz.HEART); if (p.stage != Stage.EGG) host.sing(Animals.of(p.species).voice) }
            Do.RIDE -> arrived(p)
            Do.PLAY -> { partyUntil = ms + 1200; host.buzz(Buzz.HEART) }
            // One that travelled for long still did its good, but the moment to show it is over.
            Do.BONUS -> Bonus.named(a.arg)?.let { if (done && now - a.at <= 1) { go(Mode.HOME); play(it, far = true) } }
        }
    }
    /** The pal as the phone last heard of it, or null when it has not since the app came to the front. */
    private var shared: String? = null; private var shareAt = 0L
    /** Tells the phone when anything about the pal has changed. */
    private fun share(m: Long) {
        if (m < shareAt) return; shareAt = m + 2000; if (!store.paired) return
        val k = pet?.let { Save.write(it) }.orEmpty(); if (shared != null && k != shared) Phone.report(host); shared = k
    }

    // ---- playing along with the phone ----
    /** The phone's last word on its game, and when it was heard. */
    private var sense: Sense? = null; private var senseAt = 0L
    /** The game the player backed out of here. It does not pull them in again. */
    private var quitGame = 0L
    /** Totals since the game began, so a lost message costs nothing. */
    private var crown = 0f; private var taps = 0; private var since = 0L; private var feltAt = 0L
    /** How still the hand is, read from the motion sensor and never from the heart. */
    var still = Still(); private set
    private var near = 0f; private var who = ""; private var pulse = 0f; private var lope = 0f; private var hitAt = 0L; private var friend = ""; private var friendAt = 0L
    fun sense(s: Sense) {
        val was = sense; val m = ms
        // Late, repeated, or left over from the game before.
        if (was != null && (s.game == was.game && s.seq <= was.seq || s.game < was.game && m - senseAt < QUIET)) return
        sense = s; senseAt = m
        if (s.scene == Outing.NONE) { if (mode == Mode.ALONG) leaveAlong(); return }
        // What just happened here is shown first: a score, workout minutes, a new pal. The next message joins.
        if (mode != Mode.ALONG) { if ((mode == Mode.HOME || mode == Mode.MENU) && pet != null && s.game != quitGame && m > saidUntil && m > partyUntil && m - sweepAt > SWEEP) join(s); return }
        if (was == null || s.game != was.game) { join(s); return }
        if (s.hits > was.hits) { hitAt = m; host.buzz(s.buzz) }
        if (s.friend != was.friend && s.friend.isNotEmpty()) { friend = s.friend; friendAt = m }
    }
    private fun join(s: Sense) {
        val f = Phone.felt?.takeIf { it.game == s.game }; crown = f?.crown ?: 0f; taps = f?.taps ?: 0; since = f?.since ?: System.currentTimeMillis(); feltAt = 0; still = Still(); near = 0f; who = s.who; pulse = 0f; lope = 0f; hitAt = 0; friendAt = 0
        go(Mode.ALONG); say(Pocket(words.lang).play(s.scene, s.who), 3200); host.buzz(Buzz.TICK)
    }
    private fun leaveAlong() { go(Mode.HOME); crownRest = ms + 1500 }
    private fun tapped() { taps++; stir(.3f) }
    /** Turning and tapping get the pal on this screen going, so the hand sees at once that it counts. */
    private fun stir(k: Float) { lope = min(1f, lope + k) }
    /** Debug builds only: a made-up moment of a game, which nothing has to send. */
    private fun demoAlong(trail: Boolean, pick: Int) {
        val s = if (trail) Sense(1, 1, Outing.TRAIL, near = .6f, score = 8) else Sense(1, 1, Outing.EXPLORE, 96f, .55f, Wild.all[pick.mod(Wild.all.size)].id)
        sense = s; senseAt = Long.MAX_VALUE; join(s); near = s.near
    }
    private fun along(p: Pet, t: Float, dt: Float) {
        val m = ms; val s = sense; if (s == null || m - senseAt > QUIET) { leaveAlong(); home(p, t, dt); return }
        near += (s.near - near) * min(1f, dt * 4)
        when (s.scene) {
            Outing.EXPLORE -> {
                if (s.who.isNotEmpty() && s.who != who) { who = s.who; near = min(near, .1f) }
                // A beat waits its turn while something else is buzzing, so the two never cut each other off.
                if (s.beat > 0f) { pulse += dt * s.beat / 60; if (pulse >= 1f) { pulse %= 1f; if (!host.buzzing) host.buzz(Buzz.SOFT) } } else pulse = 0f
                Along.woods(o, t, near); art.strip(who)?.let { Along.beast(o, it, "idle", t * 1.6f, 57f, 83, 74, 50, dark = 1 - min(1f, near * 1.5f)) }; Along.leaves(o, t); Along.heart(o, if (s.beat > 0f) 1 - pulse else -1f)
            }
            Outing.TRAIL -> { if (!wall(homeArt(Zone.METRO))) Scenes.metro(o, t, hour, Weather.CLEAR); o.shade(rgb(0x0B0D18), .5f); Along.rope(o, crown * PI.toFloat() / 180, near) }
            else -> {
                val dash = s.scene == Outing.DASH; val lean = if (dash) 0f else (-tilt * 4).coerceIn(-22f, 22f); val hat = hatOf(p); val side = Animals.of(p.species).sideways; lope = (lope - dt * .7f).coerceAtLeast(0f); roll += dt * (30 + lope * 300)
                scene(p, t); if (dash) Speed.world(o, lope, roll)
                critters.put(o, p.species, Pose(t, if (m - hitAt < 700) Mood.HAPPY else Mood.OK, p.seenStage, p.seenPath, lookX = if (abs(lean) > 4 && !side) sign(lean).toInt() else 0, run = dash || lope > 0f, zone = p.zone, dark = Scenes.dark(hour), hat = hatPx(hat), fit = hat, rush = if (dash) lope else 0f, spin = if (dash && lope > .4f && p.stage != Stage.EGG) t * 22 else -1f), 57 + lean, 97, flipX = lean < -4 && side)
            }
        }
        if (m - friendAt < HOP) art.strip(friend)?.let { Along.hop(o, it, (m - friendAt) / HOP.toFloat(), t) }
        if (s.scene == Outing.EXPLORE) Along.calm(o, still.calm) else Scenes.ring(o, p.grub / 100, p.hype / 100, p.rest / 100, if (s.scene == Outing.DASH) s.near else p.commute / 100, p.zone, t) // In the dash the bottom of the ring is the boost.
        feel(s, m)
    }
    /** Tells the phone what the wrist is doing: ten times a second at most, twenty while tilting steers, and now and then when nothing moves so it knows the watch is there. */
    private fun feel(s: Sense, m: Long) {
        val was = Phone.felt?.takeIf { it.game == s.game }; val calm = still.calm
        val moved = was == null || crown != was.crown || taps != was.taps || abs(tilt - was.tilt) > .12f || abs(calm - was.calm) > .02f
        if (m - feltAt < if (!moved) 350 else if (s.scene == Outing.ARCADE) 50 else 100) return
        feltAt = m; Phone.feel(host, Feel(s.game, maxOf((was?.seq ?: 0) + 1, System.currentTimeMillis()), crown, tilt, taps, calm, since, s.seq))
    }
    /** Degrees the crown turns for one unit of scroll. The watch itself says how many units make a radian. One that does not say is taken to click every 15 degrees, as bezels do. */
    private fun degrees(e: MotionEvent): Float { val r = e.device?.getMotionRange(MotionEvent.AXIS_SCROLL, InputDevice.SOURCE_ROTARY_ENCODER)?.resolution ?: 0f; return (if (r > 0f) 180 / PI.toFloat() / r else 0f).let { if (it in 1f..120f) it else 15f } }
    /** Pictures of the wild animals. Each is unpacked in the background when it is first needed, and appears a moment later. */
    private val art = object : Art {
        private val got = HashMap<String, Strip?>(); private val busy = HashSet<String>()
        override fun strip(id: String): Strip? {
            if (id in got || !busy.add(id)) return got[id]
            unpack.execute { val s = open(id); post { if (got.size > 12) got.clear(); got[id] = s; busy -= id } }; return null
        }
        private fun open(id: String): Strip? {
            val cut = Wild.strips[id] ?: return null; val b = Wild.picture(id)?.use { BitmapFactory.decodeStream(it) } ?: return null
            return Strip(Px(b.width, b.height).also { x -> b.getPixels(x.a, 0, b.width, 0, 0, b.width, b.height); for (i in x.a.indices) x.a[i] = if (x.a[i] ushr 24 > 100) rgb(x.a[i]) else 0 }, cut)
        }
    }

    // ---- visitors ----
    private var visitor = ""; private var visitAt = 0L; private var visitFor = 0L
    /** Now and then one of the wild friends from the phone's ranch strolls by behind the pal. */
    private fun stroll(p: Pet, t: Float, m: Long) {
        if (mode != Mode.HOME || p.zone != Zone.RANCH || m < visitAt) return
        if (visitor.isEmpty()) {
            val small = store.friends.mapNotNull { Wild.of(it) }.filter { (Wild.strips[it.id]?.cw ?: 99) <= 60 }
            visitor = small.filter { it.spot == Spot.GROUND }.ifEmpty { small }.randomOrNull()?.id ?: run { visitAt = m + 40_000; return }; visitFor = 8000 + Random.nextLong(4000)
        }
        val k = (m - visitAt) / visitFor.toFloat(); if (k >= 1f) { visitor = ""; visitAt = maxOf(m, visitAt + 36_000 + Random.nextLong(8000)); return }
        val s = art.strip(visitor) ?: return; val right = visitFor % 2 == 0L; val x = (if (right) k else 1 - k) * (n + s.cw * 2) - s.cw; val up = if (Wild.of(visitor)?.spot == Spot.AIR) 22 + (sin(t * 2.4f) * 3).toInt() else 0
        for (i in -s.cw / 4..s.cw / 4) o.shadeAt((x + i).toInt(), 87, INK, .3f)
        o.stand(s, s.frame("move", t * 8), x, 86 - up, right, rgb(0x101A4A), Scenes.dark(hour) * .4f)
    }

    // ---- input ----
    private var downX = 0f; private var downY = 0f; private var lastX = 0f; private var downMode = Mode.HOME; private var held = false
    /** True for a touch that began right after a game or a ride. Those taps were meant for what has just ended. A swipe still counts. */
    private var resting = false
    /** True for a finger that came down on the walkthrough, so it does nothing to what is underneath. */
    private var touring = false
    private val hold = Runnable { if (downMode == Mode.HOME && mode == Mode.HOME) { if (pet?.stage != Stage.EGG) { held = true; clockIn() } else if (kept > 0) { held = true; relive(Do.BACK) } } }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (tour >= 0) {
            if (e.actionMasked == MotionEvent.ACTION_DOWN) { downX = e.x; downY = e.y; touring = true }
            if (e.actionMasked == MotionEvent.ACTION_UP && touring) { touring = false; val dx = e.x - downX; if (abs(dx) > width * .14f) turn(if (dx < 0) 1 else -1) else if (e.y > height * .85f && tour < cards.size - 1) endTour() else turn(1) }
            return true
        }
        if (touring) { if (e.actionMasked == MotionEvent.ACTION_DOWN) touring = false else return true }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = e.x; downY = e.y; lastX = e.x; downMode = mode; held = false; resting = mode == Mode.HOME && ms < crownRest; if (!resting) postDelayed(hold, 600); if (mode == Mode.GAME) { moves.held = true; moves.taps += e.x / width * n to e.y / height * n }; if (mode == Mode.ALONG && e.x >= width * .16f) tapped() }
            MotionEvent.ACTION_MOVE -> {
                if (abs(e.x - downX) + abs(e.y - downY) > width * .06f) removeCallbacks(hold)
                if (mode == Mode.GAME) moves.drag = e.x / width * n
                if (mode == Mode.RIDE) { val d = abs(e.x - lastX) / width; driven += d * .12f; roll += d * 90 }; lastX = e.x
                lookX = sign(e.x / width * n - px).toInt() * 1; lookY = if (e.y > height * .7f) 1 else -1; lookUntil = ms + 1500
            }
            MotionEvent.ACTION_CANCEL -> { removeCallbacks(hold); moves.held = false }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(hold); moves.held = false
                if (held || mode != downMode) return true // The screen changed under the finger, for example when a game ran out: that touch was not meant for the new one.
                val dx = e.x - downX; val dy = e.y - downY; val far = width * .14f
                when {
                    abs(dx) < far && abs(dy) < far -> if (!resting) tap(e.x / width * n, e.y / height * n)
                    downX < width * .16f && dx > far && abs(dx) > abs(dy) -> if (!back()) host.leave()
                    abs(dx) > abs(dy) -> swipe(if (dx < 0) 1 else -1)
                    dy < 0 -> if (mode == Mode.HOME && pet?.stage != Stage.EGG) openMenu()
                    else -> if (mode == Mode.HOME) swipe(0) else if (mode == Mode.MENU || mode == Mode.STATS) back()
                }
            }
        }
        return true
    }
    private fun swipe(d: Int) { when (mode) { Mode.MENU, Mode.PICK -> if (d != 0) move(d); Mode.HOME -> if ((pet?.mess ?: 0) > 0) clean() else tapPet(); Mode.WORKOUT -> if (d < 0) endWorkout(); else -> {} } }
    private fun tap(tx: Float = 57f, ty: Float = 57f) {
        when (mode) {
            Mode.HOME -> if (pet?.stage == Stage.EGG) tapEgg() else if (!tapBubble(tx, ty)) tapPet()
            Mode.WORKOUT -> { trickAt = ms; brightUntil = ms + 120_000; dash.steps(3f); host.buzz(Buzz.TICK) }
            Mode.MENU -> { val i = items.getOrNull(at) ?: return; if (up == null) rootAt = at; if (!i.stay) go(Mode.HOME); i.run(); pet?.let { store.save(it) } }
            Mode.PICK -> choose(at.mod(choices))
            Mode.STATS -> go(Mode.HOME)
            Mode.ALONG -> if (downX < width * .16f) tapped() // At the edge it could have been the start of a swipe back, so it only counts now.
            else -> {}
        }
    }
    /** Tapping the floating ! need bubble jumps straight to the matching care action. */
    private fun tapBubble(tx: Float, ty: Float): Boolean {
        val p = pet ?: return false; if (sleeping(p) || eng.clockedIn(p, now)) return false
        val need = eng.need(p, now); if (need == Need.NONE) return false
        val bx = px + if (px < 60) 26 else -26; if (abs(tx - bx) > 14 || abs(ty - 50f) > 14) return false
        when (need) {
            Need.GRUB -> { openMenu(); openFood() }
            Need.MESS -> clean()
            Need.SICK -> { if (eng.cure(p)) { partyUntil = ms + 1500; say(words.thanks()); host.buzz(Buzz.HEART); store.save(p) } }
            Need.MANNERS, Need.OVERSTIM -> { if (eng.callDown(p)) { say(words.thanks()); trickAt = ms; host.buzz(Buzz.THUD); store.save(p) } }
            Need.HYPE -> startGame()
            Need.REST -> { p.asleep = true; awakeUntil = 0; host.buzz(Buzz.SOFT); store.save(p) }
            else -> return false
        }
        return true
    }
    private val choices get() = when (ask) { Pick.PAL -> Species.entries.size; Pick.START, Pick.LOOK -> Look.entries.size; Pick.HAT -> Hat.entries.size; Pick.SCENE -> Scenery.all.size }
    /** True while a pal that is already here is being started over. */
    private var over = false
    private fun chooser(a: Pick, start: Int, again: Boolean = false) { over = again; ask = a; at = start; go(Mode.PICK) }
    private fun choose(i: Int) {
        when (ask) {
            Pick.PAL -> { val k = Species.entries[i]; if (pet?.species == k || store.parked(k) != null) bring(k) else { askFor = k; host.buzz(Buzz.TICK); chooser(Pick.START, 0) }; return }
            Pick.START -> { if (over) relive(Do.FRESH, Look.entries[i]) else bring(askFor, Look.entries[i]); return }
            Pick.LOOK -> pet?.look = Look.entries[i]
            Pick.HAT -> pet?.hat = Hat.entries[i]
            Pick.SCENE -> { scenery = Scenery.all[i]; store.scenery = scenery }
        }
        pet?.let { store.save(it) }; awake(); trickAt = ms; host.buzz(Buzz.HEART); go(Mode.HOME)
    }
    /** Brings out another pal, or a new one if there is none of that kind yet: an egg, or the age that was asked for. The one that was out waits, unchanged, until it is picked again. */
    private fun bring(k: Species, look: Look = Look.OWN) {
        val out = pet; store.picked()
        if (out?.species != k) { out?.let { store.park(it) }; pet = (store.parked(k)?.let { eng.fetch(it, now, store.legacy) } ?: eng.ready(k, look, now, store.legacy)).also { store.save(it) }; store.unpark(k); fresh(); kept = store.lives(k).size }
        host.buzz(Buzz.HEART); if (pet?.stage != Stage.EGG) { awake(); host.sing(Animals.of(k).voice) }; go(Mode.HOME)
    }
    /** A pal that has just come out starts from the middle, with nothing left over from the one before. */
    private fun fresh() { px = 56f; goal = 56f; trickAt = 0; chewUntil = 0; sweepAt = 0; missed.clear(); actAt = ms + 5000 }
    private var combo = 0; private var comboAt = 0L
    private fun tapPet() {
        val p = pet ?: return; combo = if (ms - comboAt < 500) combo + 1 else 1; comboAt = ms; if (combo >= 3) { combo = 0; setOff(Bonus.of(p.species)); return } // The cheat code: three quick taps.
        val need = eng.need(p, now); val wasAsleep = sleeping(p); awake(); p.asleep = false
        if (wasAsleep) { host.buzz(Buzz.SOFT); return }
        if (ms - trickAt > 900) { eng.dap(p); petted(p) }
        if (need != Need.NONE) say(words.need(need, p.zone))
    }
    private fun move(d: Int) { val size = if (mode == Mode.PICK) choices else items.size; at = (at + d).mod(size); slide = d.toFloat(); sure = false; host.buzz(Buzz.TICK); host.sfx("sfx_tick", Sfx.tick) }

    override fun onGenericMotionEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_SCROLL || !e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) return super.onGenericMotionEvent(e)
        val d = -e.getAxisValue(MotionEvent.AXIS_SCROLL) * factor; crownSum += d
        if (tour >= 0) { if (abs(crownSum) > 56) { turn(sign(crownSum).toInt()); crownSum = 0f }; return true }
        when (mode) {
            Mode.HOME -> if (ms < crownRest) { crownSum = 0f; crownRest = maxOf(crownRest, ms + 700) } else if (abs(crownSum) > 40) { crownSum = 0f; if (pet?.stage == Stage.EGG) tapEgg() else openMenu() }
            Mode.MENU, Mode.PICK -> if (abs(crownSum) > 56) { move(sign(crownSum).toInt()); crownSum = 0f }
            Mode.GAME -> moves.crown += d
            Mode.RIDE -> { driven += abs(d) / 5200f; roll += abs(d) * .16f }
            Mode.WORKOUT -> { dash.steps(abs(d) / 28); brightUntil = ms + 120_000 }
            Mode.ALONG -> { val turn = -e.getAxisValue(MotionEvent.AXIS_SCROLL) * degrees(e); crown += turn; stir(abs(turn) / 120) }
            Mode.STATS -> {}
        }
        return true
    }

    // ---- frames ----
    private fun sleeping(p: Pet) = p.asleep || (night && ms > awakeUntil && !eng.clockedIn(p, now))

    private val nextFrame = Runnable { invalidate() }
    override fun onDraw(c: Canvas) {
        val m = ms; val dt = if (lastFrame == 0L) .03f else ((m - lastFrame) / 1000f).coerceAtMost(.2f); lastFrame = m; val t = (m % 3_600_000) / 1000f
        pet?.let { p ->
            val tick = m > tickAt; if (tick) { tickAt = m + 5000; missed += eng.tick(p, now) }
            if (missed.isNotEmpty() && mode != Mode.PICK && mode != Mode.MENU && mode != Mode.STATS) { val news = missed.toList(); missed.clear(); hear(news) }
            if (tick) greet()
        }; share(m)
        slide *= .72f
        val p = pet
        if (p == null || mode == Mode.PICK) pick(t) else when (mode) { Mode.GAME -> game(p, t, dt); Mode.RIDE -> ride(p, t, dt); Mode.WORKOUT -> workout(p, t, dt); Mode.ALONG -> along(p, t, dt); else -> home(p, t, dt) }
        if (host.phone) for (y in 0 until n) for (x in 0 until n) if ((x - 56.5f) * (x - 56.5f) + (y - 56.5f) * (y - 56.5f) > 57 * 57) o.a[y * n + x] = Color.BLACK
        bmp.setPixels(o.a, 0, n, 0, 0, n, n)
        c.drawColor(Color.BLACK); c.drawBitmap(bmp, null, RectF(0f, 0f, width.toFloat(), height.toFloat()), smooth)
        if (mode == Mode.MENU) drawMenuIcons(c)
        if (tour >= 0) card(c) else words(c, p, t)
        // One booking at a time, or every interruption would leave one more loop running. Fast scenes count the drawing time in, and book a little early to catch every second screen refresh: 30 a second. Calm ones rest after drawing, to save the battery.
        val quick = mode == Mode.GAME || mode == Mode.RIDE || abs(slide) > .05f || mode == Mode.WORKOUT && dash.whirl || mode == Mode.ALONG && sense?.scene != Outing.EXPLORE
        removeCallbacks(nextFrame); if (running) postDelayed(nextFrame, if (quick) (28 - (ms - m)).coerceAtLeast(1) else if (mode == Mode.WORKOUT || mode == Mode.ALONG) 33 else 70)
    }

    private fun resBmp(name: String): Bitmap? {
        if (name.isEmpty()) return null
        return iconCache.getOrPut(name) {
            val id = resources.getIdentifier(name, "drawable", host.packageName)
            if (id == 0) null else android.graphics.BitmapFactory.decodeResource(resources, id)
        }
    }
    private fun bgPixels(name: String): IntArray? = bgCache.getOrPut(name) {
        val b = resBmp(name) ?: return@getOrPut null
        val s = Bitmap.createScaledBitmap(b, n, n, true)
        IntArray(n * n).also { s.getPixels(it, 0, n, 0, 0, n, n); if (s !== b) s.recycle() }
    }
    private fun wall(name: String): Boolean { val b = bgPixels(name) ?: return false; System.arraycopy(b, 0, o.a, 0, o.a.size); return true }
    private fun homeArt(z: Zone) = (if (z == Zone.RANCH) "bg_ranch_" else "bg_metro_") + if (Scenes.dark(hour) > .5f) "night" else "day"

    // ---- hats ----
    private val hats = HashMap<Hat, Px?>()
    /** The hat to draw right now. A seasonal one follows the date, or the season the player keeps all year. */
    private fun hatOf(p: Pet): Hat = if (p.hat != Hat.SEASON) p.hat else ((if (scenery.show == Show.ALWAYS) scenery.always else null) ?: Season.on(today))?.hat ?: Hat.OWN
    private fun hatPx(h: Hat): Px? = if (h.res.isEmpty()) null else hats.getOrPut(h) { resBmp(h.res)?.let { b -> cut(IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }, b.width, b.height) } }

    private fun drawMenuIcons(c: Canvas) {
        if (items.isEmpty()) return
        val sx = slide * 30f / n * width
        for (d in intArrayOf(-1, 1)) {
            val b = resBmp(items[(at + d).mod(items.size)].res) ?: continue
            val cx = (57f + d * 33f) / n * width + sx; val cy = 54f / n * height; val r = 7.5f / n * width
            c.drawBitmap(b, null, RectF(cx - r, cy - r, cx + r, cy + r), crisp)
        }
        val b = resBmp(items[at.mod(items.size)].res) ?: return
        val cx = 57f / n * width + sx; val cy = 54f / n * height; val r = 17f / n * width
        c.drawBitmap(b, null, RectF(cx - r, cy - r, cx + r, cy + r), crisp)
    }

    /** The big moments use a holiday sound in its weeks, or all year with that scenery. Turning holiday art off turns these off too. */
    private fun holidaySfx(): String = when {
        scenery.show == Show.OFF -> "sfx_level_up"
        scenery.show == Show.ALWAYS -> when (scenery.always) { Season.NEW_YEAR -> "sfx_holiday_newyear"; Season.SUMMER -> "sfx_holiday_july4"; Season.HALLOWEEN -> "sfx_holiday_halloween"; Season.WINTER -> "sfx_holiday_december"; else -> "sfx_level_up" }
        today >= 1231 || today <= 105 -> "sfx_holiday_newyear"
        today in 701..707 -> "sfx_holiday_july4"
        today in 1015..1031 -> "sfx_holiday_halloween"
        today in 1201..1230 -> "sfx_holiday_december"
        else -> "sfx_level_up"
    }
    private fun hear(news: List<News>) {
        val p = pet ?: return
        when (News.top(news)) {
            News.GREW -> { say(words.grew(), 4000); partyUntil = ms + 3000; host.buzz(Buzz.PARTY); host.sfx("sfx_level_up", Sfx.levelUp) }
            News.EVOLVED -> { say(words.grown(p) + "!", 5000); partyUntil = ms + 4000; host.buzz(Buzz.PARTY); host.sfx(holidaySfx(), Sfx.levelUp) }
            News.CLOCKED_OUT -> { say(words.clockedOut(), 4000); partyUntil = ms + 2500; host.buzz(Buzz.PARTY); host.sfx(holidaySfx(), Sfx.levelUp) }
            News.EVENT -> if (p.event != Event.NONE) say(words.event(p.event), 4000)
            else -> {}
        }
        if (news.isNotEmpty()) store.save(p)
    }

    private fun scene(p: Pet, t: Float) {
        val w = eng.weather(p, now)
        // These three events have scenery of their own, and the games move over the drawn scene. A season kept for good stays put.
        val own = p.event == Event.CREEK || p.event == Event.FOOD_TRUCK || p.event == Event.FAIR; val season = scenery.season(today, hour, p.zone)
        val bgName = when { mode == Mode.GAME && game !is Stunt || own && scenery.show != Show.ALWAYS -> ""; season != null -> season.art; else -> homeArt(p.zone) }
        val pxBg = if (bgName.isNotEmpty()) bgPixels(bgName) else null
        if (pxBg != null) {
            when (w) {
                Weather.CLEAR -> System.arraycopy(pxBg, 0, o.a, 0, o.a.size)
                Weather.STORM -> { val c = rgb(0x2B3244); for (i in pxBg.indices) o.a[i] = mix(pxBg[i], c, .5f) }
                Weather.HEAT -> { val c = rgb(0xFFD98A); for (i in pxBg.indices) o.a[i] = mix(pxBg[i], c, .18f) }
            }
            return
        }
        if (p.zone == Zone.RANCH) Scenes.ranch(o, t, hour, w, p.event == Event.CREEK) else Scenes.metro(o, t, hour, w, p.event == Event.FOOD_TRUCK, p.event == Event.FAIR)
    }

    private fun home(p: Pet, t: Float, dt: Float) {
        val m = ms; scene(p, t); stroll(p, t, m); Scenes.mess(o, p.zone, p.mess, t)
        val asleep = sleeping(p); val focus = eng.clockedIn(p, now); val need = eng.need(p, now); val chew = m < chewUntil; val party = m < partyUntil
        val trick = ((900 - (m - trickAt)) / 900f).coerceIn(0f, 1f).let { if (m - trickAt > 900) 0f else it }
        val kind = Animals.of(p.species); val busy = asleep || focus || chew || trick > 0 || need != Need.NONE || party || p.stage == Stage.EGG || mode != Mode.HOME
        if (busy) actAt = maxOf(actAt, m + 3000) else if (m - actAt > actFor) actAt = m + 7000 + Random.nextLong(9000)
        val act = if (demoAct >= 0) demoAct else if (!busy && m > actAt) (m - actAt) / actFor.toFloat() else 0f; val dark = Scenes.dark(hour)
        val still = act > 0 || asleep || focus || chew || trick > 0 || p.stage == Stage.EGG || mode != Mode.HOME
        val stage = p.seenStage; val fit = hatOf(p)
        val room = if (stage == Stage.ADULT) kind.roam else maxOf(kind.roam, 12f)
        if (still) goal = if (focus) 46f else px else if (m > goalAt) { goalAt = m + 3000 + Random.nextLong(5000); goal = 56 + (Random.nextFloat() * 2 - 1) * room }
        val gap = goal - px; val moving = abs(gap) > .8f; if (moving) { px += sign(gap) * dt * 11; if (!focus) left = gap < 0 } else if (focus) left = false
        if (m > lookUntil && (t * 10).toInt() % 23 == 0) { lookX = Random.nextInt(-1, 2); lookY = Random.nextInt(-1, 2) }
        if (p.stage == Stage.EGG) critters.put(o, p.species, Pose(t, stage = Stage.EGG, trick = trick, lookY = if (p.warmth >= 8) 2 else if (p.warmth >= 4) 1 else 0, dark = dark), 56f, 95)
        else {
            val mood = when { asleep -> Mood.SLEEP; party || trick > 0 -> Mood.HAPPY; p.rowdy || p.overstim -> Mood.WILD; need != Need.NONE -> Mood.SAD; focus -> Mood.FOCUS; else -> Mood.OK }
            val pose = Pose(t, mood, stage, p.seenPath, chew, trick, if (focus) 1 else lookX * (if (left) -1 else 1), if (focus) 1 else lookY, moving && !asleep, p.zone, act, dark, hatPx(fit), fit)
            if (asleep && p.species == Species.BAT) { val b = rgb(if (p.zone == Zone.RANCH) 0x4A3526 else 0x8A93A8); o.line(8f, 30f, 105f, 34f, b, 3f); critters.put(o, p.species, pose, 56f, 31, flipY = true); Scenes.zzz(o, 72, 62, t) }
            else { critters.put(o, p.species, pose, px, 97, flipX = left && kind.sideways); if (asleep) Scenes.zzz(o, 68, 62, t) }
            if (focus && !asleep) Scenes.sofa(o, p.zone, t)
            if (chew) eating?.let { val k = when (stage) { Stage.BABY -> .62f; Stage.KID -> .76f; Stage.TEEN -> .9f; else -> 1.05f }; val front = kind.bite.first * k * (if (left && kind.sideways) -1 else 1) - 6; val left2 = (chewUntil - m) / 2400f; val bite = Px(12, 12); bite.a.indices.forEach { i -> if (i % 12 < 12 * left2 + 2) bite.a[i] = it.a[i] }; o.blit(bite, (px + front).toInt(), (97 - kind.bite.second * k - 6).toInt()) }
            if (trick > 0) for (i in 0..2) Scenes.heart(o, px + (i - 1) * 13 + sin(t * 6 + i) * 2, 56 - (1 - trick) * 18 - i % 2 * 5)
            if (!asleep && !focus && need != Need.NONE && mode == Mode.HOME) Scenes.bubble(o, (px + if (px < 60) 26 else -26).toInt(), 50, t)
        }
        if (m - sweepAt < SWEEP) { val k = (m - sweepAt) / SWEEP.toFloat(); o.blit(Icons.clean, (14 + k * 74).toInt(), 80 + (sin(k * 25) * 3).toInt(), scale = 2); if (k > .8f && p.mess > 0) { eng.clean(p); partyUntil = m + 900; store.save(p) } }
        if (party) confetti(t)
        Scenes.weather(o, t, eng.weather(p, now), 74)
        if (mode == Mode.MENU || mode == Mode.STATS) { o.shade(rgb(0x0B0D18), if (mode == Mode.STATS) .8f else .68f); if (mode == Mode.MENU) carousel { i -> items[i.mod(items.size)].icon } }
        Scenes.ring(o, p.grub / 100, p.hype / 100, p.rest / 100, p.commute / 100, p.zone, t)
    }

    private fun carousel(icon: (Int) -> Px) {
        val x = (slide * 30).toInt()
        for (d in intArrayOf(-1, 1)) { val it = items[(at + d).mod(items.size)]; o.ell(57f + d * 33 + x, 54f, 10f, 10f, rgb(0x161A2B)); if (resBmp(it.res) == null) o.blit(icon(at + d), 57 + d * 33 - 6 + x, 48) }
        o.ell(57f + x, 54f, 23f, 23f, rgb(0x3D4663)); o.ell(57f + x, 54f, 21.5f, 21.5f, rgb(0x161A2B))
        if (resBmp(items[at.mod(items.size)].res) == null) o.blit(icon(at), 57 - 18 + x, 36, scale = 3)
    }
    private fun confetti(t: Float) { val cs = intArrayOf(0xFF4F8B, 0xFFD54A, 0x5BC8FF, 0x5FB85A, 0x7A5CFF); for (i in 0 until 46) { val y = ((i * 37 % 114) + t * (30 + i % 5 * 9)) % 114; val x = (i * 53 % 114) + sin(t * 3 + i) * 4; o.rect(x.toInt(), y.toInt(), 2, 1 + i % 2, rgb(cs[i % 5])) } }

    /** Shows what each choice will look like. */
    private fun preview(t: Float) {
        val i = at.mod(choices); val p = pet; val k = if (ask == Pick.START || p == null) askFor else p.species; val x = 56f + slide * 40
        val scene = if (ask == Pick.SCENE) Scenery.all[i].sample(today)?.art ?: homeArt(p?.zone ?: Zone.RANCH) else homeArt(p?.zone ?: Zone.RANCH); wall(scene)
        if (ask != Pick.SCENE) o.shade(rgb(0x0B0D18), .3f)
        val look = if (ask == Pick.START || ask == Pick.LOOK) Look.entries[i] else p?.look ?: Look.OWN; val hat = if (ask == Pick.HAT) Hat.entries[i] else null
        if (ask == Pick.START && look == Look.OWN) critters.put(o, k, Pose(t, stage = Stage.EGG, trick = .35f), x, 92)
        else {
            val shown = p?.copy(hat = hat ?: p.hat, look = look); val fit = if (ask == Pick.START || shown == null) Hat.OWN else hatOf(shown)
            critters.put(o, k, Pose(t, stage = look.stage ?: p?.stage ?: Stage.BABY, path = if (look.stage == null) p?.path ?: Path.NONE else look.path, zone = p?.zone ?: Zone.RANCH, hat = hatPx(fit), fit = fit), x, 92)
        }
        Scenes.ring(o, 1f, 1f, 1f, 0f, p?.zone ?: Zone.RANCH, t)
    }

    private fun pick(t: Float) {
        if (ask != Pick.PAL) { preview(t); return }
        Scenes.ranch(o, t, 18.2f, Weather.CLEAR); o.shade(rgb(0x0B0D18), .25f); val all = Species.entries
        for (d in intArrayOf(-1, 1, 0)) {
            val k = all[(at + d).mod(all.size)]; val pal = if (pet?.species == k) pet else store.parked(k); val egg = pal == null || pal.stage == Stage.EGG
            val stage = if (egg) Stage.EGG else if (d != 0) Stage.BABY else if (k == Species.LONGHORN) Stage.KID else minOf(pal!!.seenStage, Stage.TEEN)
            val s = critters.draw(k, Pose(t, stage = stage, path = pal?.seenPath ?: Path.NONE, trick = if (egg && d == 0) .35f else 0f, hat = if (egg) null else hatPx(hatOf(pal!!)), fit = if (egg) Hat.OWN else hatOf(pal!!))); if (d != 0) s.shade(rgb(0x0B0D18), .5f)
            o.blit(s, (57 + d * 34 + slide * 32 - Brush.FX).toInt(), (if (d == 0) 80 else 76) - Brush.FY.toInt())
        }
        Scenes.ring(o, 1f, 1f, 1f, 0f, Zone.RANCH, t)
    }

    private fun ride(p: Pet, t: Float, dt: Float) {
        driven += dt * .012f; roll += dt * 26
        val k = (p.commute / 100f * .7f + driven).coerceIn(0f, 1f); val trip = if (p.zone == Zone.RANCH) k else 1 - k
        Scenes.transit(o, t, hour, eng.weather(p, now), trip, roll)
        val q = Pose(t, Mood.OK, if (p.species == Species.LONGHORN) Stage.KID else Stage.BABY, lookX = 1, hat = hatPx(hatOf(p)), fit = hatOf(p)); critters.put(o, p.species, q, 57f, 78 + if ((roll / 7).toInt() % 2 == 0) 0 else 1)
        Scenes.weather(o, t, eng.weather(p, now), 70); Scenes.ring(o, p.grub / 100, p.hype / 100, p.rest / 100, k, p.zone, t)
        if ((k * 14).toInt() != clack) { clack = (k * 14).toInt(); host.buzz(Buzz.CLACK); host.sfx("sfx_clack", Sfx.clack) }
        if (k >= 1f) { eng.arrive(p); store.save(p); go(Mode.HOME); crownRest = ms + 2200; arrived(p) }
    }

    private fun game(p: Pet, t: Float, dt: Float) {
        val g = game ?: return go(Mode.HOME); val m = ms
        moves.tilt = -tilt; if (autoplay) g.bot(moves); g.frame(dt, moves)
        g.buzzes.lastOrNull()?.let { host.buzz(it) }; g.sounds.lastOrNull()?.let { host.sing(it) }; g.buzzes.clear(); g.sounds.clear()
        scene(p, t); g.draw(o, critters, t)
        Scenes.ring(o, p.grub / 100, p.hype / 100, p.rest / 100, (1 - g.time / g.length).coerceIn(0f, 1f), p.zone, 0f)
        if (g.over && g is Stunt) endStunt()
        else if (g.over) {
            eng.play(p, g.score); store.save(p); val best = store.recordBest(playing, g.score)
            game = null; px = 56f; go(Mode.HOME); crownRest = m + 1500; partyUntil = m + (if (best) 2600 else 1800); awake()
            say(if (best) words.newBest(g.score) else words.score(g.score), 3200); host.buzz(Buzz.PARTY)
            if (best) host.sfx("sfx_new_best", Sfx.newBest) else host.sing(Animals.of(p.species).voice)
        }
    }

    private fun bar(c: Canvas, label: String, v: Float, y: Float, color: Int) {
        val left = width * .24f; val right = width * .76f; val cy = height * y; val bh = height * .026f; val r = bh * .5f
        text.textSize = height * .042f; text.color = Color.WHITE; c.drawText("$label ${(v * 100).toInt()}", width / 2f, cy - bh * .7f, text)
        pill.color = 0x55FFFFFF; c.drawRoundRect(left, cy, right, cy + bh, r, r, pill)
        pill.color = color; c.drawRoundRect(left, cy, left + (right - left) * v.coerceIn(0f, 1f), cy + bh, r, r, pill)
    }

    // ---- sharp text ----
    private fun line(c: Canvas, s: String, y: Float, size: Float, color: Int = Color.WHITE, wide: Float = .74f, box: Boolean = false) {
        if (s.isEmpty()) return
        text.textSize = height * size; val max = width * wide; val w0 = text.measureText(s); if (w0 > max) text.textSize *= max / w0
        val cx = width / 2f; val cy = height * y; val h = text.textSize
        if (box) { val hw = text.measureText(s) / 2 + h * .5f; pill.color = 0xD90B0D18.toInt(); c.drawRoundRect(cx - hw, cy - h * .95f, cx + hw, cy + h * .42f, h * .4f, h * .4f, pill) }
        text.color = 0xFF0B0D18.toInt(); if (!box) { c.drawText(s, cx + h * .07f, cy + h * .07f, text) }
        text.color = color; c.drawText(s, cx, cy, text)
    }
    private fun words(c: Canvas, p: Pet?, t: Float) {
        when {
            mode == Mode.PICK && ask != Pick.PAL -> {
                val i = at.mod(choices)
                val (title, label) = when (ask) {
                    Pick.START -> words.startAs() to words.look(Look.entries[i], true); Pick.LOOK -> words.age() to words.look(Look.entries[i], false)
                    Pick.HAT -> words.hats() to words.of(Hat.entries[i].title); else -> words.scenery() to words.scenery(Scenery.all[i])
                }
                line(c, title, .165f, .05f, wide = .46f, box = true); line(c, label, .895f, .06f, Scenes.RAIL, .56f, true)
                for ((s, x) in listOf("‹" to .1f, "›" to .9f)) { text.textSize = height * .11f; text.color = 0xCCFFFFFF.toInt(); c.drawText(s, width * x, height * .53f, text) }
            }
            mode == Mode.WORKOUT && p != null -> {
                line(c, if (heart.live) "${heart.bpm.toInt()}" else "--", .225f, .115f, Color.WHITE, .4f)
                if (dash.boosts > 0) { text.textSize = height * .05f; text.color = 0xFF0B0D18.toInt(); c.drawText("x${dash.boosts}", width * .735f + 2, height * .295f + 2, text); text.color = Scenes.RAIL; c.drawText("x${dash.boosts}", width * .735f, height * .295f, text) }
                if (dash.act == Act.GONE) line(c, words.zoom(), .56f + sin(t * 40) * .008f, .19f, Scenes.RAIL, .8f)
                val pace = when { dash.act == Act.WIND -> words.windUp(); dash.near -> words.stepsLeft(dash.left); dash.whirl -> words.effort(dash.effort, true); host.feeling || heart.live -> words.effort(Effort.WARM, heart.live); else -> words.noPulse() }
                if (ms < saidUntil && dash.act == Act.RUN) line(c, said, .9f, .05f, box = true, wide = .54f)
                else line(c, if (dash.near || dash.act == Act.WIND) pace else "$pace · ${words.minutes((now - sweatFrom).toInt())}", .9f, .05f, Scenes.RAIL, .54f, true)
            }
            p == null || mode == Mode.PICK -> { val k = Species.entries[at.mod(Species.entries.size)]; val here = if (p?.species == k) p else store.parked(k); line(c, words.slot(k), .165f, .05f, Scenes.RAIL, .46f, true); line(c, if (p == null) words.pickEgg() else words.pickPal(), .245f, .056f, box = true); line(c, words.species(k), .79f, .068f, Scenes.RAIL, .66f); line(c, if (here == null) words.slotNew() else words.stage(here), .87f, .05f, wide = .5f) }
            mode == Mode.MENU -> {
                val i = items.getOrNull(at) ?: return
                line(c, if (sure) words.sure() else i.label, .76f, .078f, if (sure) Scenes.GRUB else Color.WHITE); line(c, i.note, .825f, .052f, Scenes.RAIL, .6f); val low = if (i.note.isEmpty()) .84f else .875f
                val dots = items.size; for (d in 0 until dots) { pill.color = if (d == at) Color.WHITE else 0x55FFFFFF; c.drawCircle(width / 2f + (d - (dots - 1) / 2f) * width * .032f, height * low, width * .009f, pill) }
            }
            mode == Mode.STATS -> {
                line(c, words.species(p.species), .21f, .068f, Scenes.RAIL, .6f); line(c, words.stage(p), .29f, .056f)
                line(c, "${words.day((now - p.bornAt) / 1440 + 1)} · ${words.raised(p.misses)}", .37f, .048f, 0xFFB8C0D8.toInt(), .8f)
                bar(c, words.grubBar(), p.grub / 100f, .46f, Scenes.GRUB)
                bar(c, words.hypeBar(), p.hype / 100f, .54f, Scenes.HYPE)
                bar(c, words.restBar(), p.rest / 100f, .62f, Scenes.REST)
                val r = p.ranchMin * 100 / (p.ranchMin + p.metroMin).coerceAtLeast(1)
                val trend = if (p.stage == Stage.ADULT) words.path(p.path) else words.path(eng.pathFor(p.ranchMin, p.metroMin))
                line(c, if (p.ranchMin + p.metroMin == 0) words.zone(p.zone) else "${words.zone(Zone.RANCH)} $r% · $trend", .72f, .046f, wide = .72f)
                val hi = store.best(Animals.of(p.species).game); line(c, listOfNotNull(if (hi > 0) words.best(hi) else null, if (p.workoutMin > 0) words.workedTotal(p.workoutMin) else null).joinToString(" · "), .80f, .046f, Scenes.RAIL, .6f)
                if (p.legacyCount > 0) line(c, "★".repeat(p.legacyCount.coerceAtMost(6)), .87f, .05f, Scenes.RAIL, .4f)
            }
            mode == Mode.GAME -> {
                val g = game
                if (ms < saidUntil) line(c, said, .24f, .064f, box = true, wide = .7f) else if (g !is Stunt) line(c, "${g?.score ?: 0}", .2f, .11f, Scenes.RAIL)
                if (g != null && g.warmup > 0f) line(c, if (g.warmup > .22f) words.ready() else words.go(), .52f, .095f, if (g.warmup > .22f) Color.WHITE else Scenes.RAIL, box = true)
                g?.pops?.forEach { pop ->
                    text.textSize = height * .065f; val px2 = pop.x / n * width; val py2 = pop.y / n * height
                    text.color = 0xFF0B0D18.toInt(); c.drawText(pop.text, px2 + 2f, py2 + 2f, text)
                    text.color = if (pop.good) 0xFF7CFF6B.toInt() else 0xFFFF5A5A.toInt(); c.drawText(pop.text, px2, py2, text)
                }
            }
            mode == Mode.ALONG -> {
                val s = sense; if (s?.scene == Outing.TRAIL) line(c, "${s.score}", .585f, .17f, Scenes.RAIL)
                if (ms < saidUntil) line(c, said, .24f, .064f, box = true, wide = .7f) else if (s?.scene == Outing.ARCADE || s?.scene == Outing.DASH) line(c, "${s.score}", .2f, .11f, Scenes.RAIL)
            }
            ms < saidUntil -> line(c, said, .24f, .064f, box = true, wide = .7f)
            mode == Mode.HOME && p.stage == Stage.EGG -> { line(c, words.rubEgg(), .24f, .064f, box = true); if (kept > 0) line(c, words.holdBack(), .9f, .048f, Scenes.RAIL, .54f, true) }
            mode == Mode.HOME -> {
                if (eng.clockedIn(p, now)) line(c, "${words.focus(p.zone)} ${words.minutes((p.clockInUntil - now).toInt())}", .24f, .064f, box = true)
                else if (store.hint > 0) line(c, words.crownHint(), .24f, .058f, box = true)
                else Calendar.getInstance().let { line(c, android.text.format.DateFormat.getTimeFormat(host).format(it.time), .22f, .066f, wide = .5f) }
            }
        }
    }
    fun hinted() { if (mode == Mode.MENU) store.hint = 0 }
    private companion object {
        /** With no word from the phone for this long, its game is taken to be over. */
        const val QUIET = 6000L
        const val HOP = 2800L
        /** How long the broom takes. */
        const val SWEEP = 900L
        val unpack: java.util.concurrent.Executor = java.util.concurrent.Executors.newSingleThreadExecutor { Thread(it, "Pals pictures").apply { isDaemon = true } }
        /** Answers worth showing here. The rest changed nothing and are the phone's to explain. */
        val SHOWN = setOf(Answer.DONE, Answer.FULL, Answer.WONT, Answer.TIDY, Answer.GOOD, Answer.WELL)
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
