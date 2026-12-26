package com.firestarterpro.wildellum

import kotlin.random.Random

/** One thing each animal is naturally good at. The rules for each are in [Engine]. */
enum class Trait { DIGGER, TOUGH, DUSK, FAST, BASKER, TIRELESS, HEATPROOF, WATCHDOG, SONGBIRD, PROWLER, CACHER, LUCKY }

/** Saves use these names and retired pets use their order, so only ever add new ones at the end. */
enum class Species(val trait: Trait, val ranchLove: Food, val metroLove: Food, val wont: Food? = null) {
    ARMADILLO(Trait.DIGGER, Food.KOLACHE, Food.CORNER_SNACK), LONGHORN(Trait.TOUGH, Food.SWEET_TEA, Food.RAMEN, wont = Food.BRISKET), BAT(Trait.DUSK, Food.SWEET_TEA, Food.COFFEE),
    ROADRUNNER(Trait.FAST, Food.BREAKFAST_TACO, Food.COFFEE), SLIDER(Trait.BASKER, Food.KOLACHE, Food.RAMEN), MUSTANG(Trait.TIRELESS, Food.SWEET_TEA, Food.CORNER_SNACK),
    LIZARD(Trait.HEATPROOF, Food.BREAKFAST_TACO, Food.TRUCK_TACO), LACY(Trait.WATCHDOG, Food.BRISKET, Food.TRUCK_TACO), BUNTING(Trait.SONGBIRD, Food.KOLACHE, Food.CORNER_SNACK),
    BOBCAT(Trait.PROWLER, Food.BRISKET, Food.RAMEN), FOX(Trait.CACHER, Food.KOLACHE, Food.TRUCK_TACO),
    JACKALOPE(Trait.LUCKY, Food.BREAKFAST_TACO, Food.CORNER_SNACK);
    fun loves(f: Food) = f == ranchLove || f == metroLove
}
enum class Zone { RANCH, METRO; val other get() = if (this == RANCH) METRO else RANCH }
enum class Stage { EGG, BABY, KID, TEEN, ADULT }
enum class Path { NONE, RANCH_HAND, STREETWISE, HYBRID }
enum class Weather { CLEAR, HEAT, STORM }
enum class Event(val zone: Zone?) {
    NONE(null), MUD(Zone.RANCH), TUMBLEWEED(Zone.RANCH), CREEK(Zone.RANCH), CHORES(Zone.RANCH),
    FOOD_TRUCK(Zone.METRO), DELAY(Zone.METRO), FAIR(Zone.METRO), PINGS(Zone.METRO)
}
enum class Need { NONE, GRUB, HYPE, REST, MESS, SICK, MANNERS, OVERSTIM }

/** What each food does. `zone` is where it is served. */
enum class Food(val zone: Zone, val grub: Int, val hype: Int, val rest: Int) {
    BREAKFAST_TACO(Zone.RANCH, 30, 5, 0), KOLACHE(Zone.RANCH, 22, 10, 0), BRISKET(Zone.RANCH, 40, 6, -4), SWEET_TEA(Zone.RANCH, 8, 12, 4),
    TRUCK_TACO(Zone.METRO, 30, 8, 0), RAMEN(Zone.METRO, 38, 4, 2), CORNER_SNACK(Zone.METRO, 16, 10, 0), COFFEE(Zone.METRO, 4, 14, 14)
}

/** Times are epoch minutes. Nothing here touches Android, so the rules can be tested on the PC. */
data class Pet(
    var species: Species = Species.ARMADILLO, var stage: Stage = Stage.EGG, var path: Path = Path.NONE, var zone: Zone = Zone.RANCH,
    var bornAt: Long = 0, var last: Long = 0, var warmth: Int = 0,
    var grub: Float = 70f, var hype: Float = 70f, var rest: Float = 90f,
    var mess: Int = 0, var messClock: Int = 0, var sick: Boolean = false, var rough: Int = 0,
    var rowdy: Boolean = false, var rowdyFor: Int = 0, var overstim: Boolean = false,
    var misses: Int = 0, var manners: Int = 0,
    var ranchMin: Int = 0, var metroMin: Int = 0, var commute: Float = 0f,
    var asleep: Boolean = false, var clockInUntil: Long = 0, var clockIns: Int = 0,
    var event: Event = Event.NONE, var eventUntil: Long = 0, var seed: Int = 1,
    var legacy: String = "",
    var look: Look = Look.OWN, var hat: Hat = Hat.OWN, var workouts: Int = 0, var workoutMin: Int = 0,
    /** Its star has been counted. It still waits in its slot and can come out again. */
    var retired: Boolean = false
) {
    /** How old and which style it is drawn as. Dressing up never changes its real age, path or needs. */
    val seenStage get() = if (stage == Stage.EGG) stage else look.stage ?: stage
    val seenPath get() = if (look.stage == null) path else look.path
    val legacyCount get() = if (legacy.isEmpty()) 0 else legacy.split(",").size
}

/** Something worth telling the player about. */
enum class News { HATCHED, GREW, EVOLVED, CLOCKED_OUT, EVENT;
    companion object {
        /** The one to tell when there are several. Growing up happens a few times in a life, so nothing may push it aside. */
        fun top(all: List<News>) = listOf(EVOLVED, GREW, CLOCKED_OUT, EVENT).firstOrNull { it in all }
    }
}

class Engine(val hourAt: (Long) -> Int) {
    companion object {
        const val STEP = 5
        const val MAX_AWAY = 3 * 24 * 60L
        const val CLOCK_IN = 25
        const val HATCH = 12
        const val FLOOR = 4f
        val KID_AT = 60L; val TEEN_AT = 24 * 60L; val ADULT_AT = 3 * 24 * 60L; val RETIRE_AT = 10 * 24 * 60L
    }

    fun newEgg(species: Species, now: Long, legacy: String = "") =
        Pet(species = species, bornAt = now, last = now, seed = Random(now).nextInt(1, 1_000_000), legacy = legacy)

    /** A pal that is already hatched, at the start of the age it was asked for. OWN gives an egg, as usual. */
    fun ready(species: Species, look: Look, now: Long, legacy: String = ""): Pet = newEgg(species, now, legacy).also { p ->
        val stage = look.stage ?: return@also
        val age = when (stage) { Stage.ADULT -> ADULT_AT; Stage.TEEN -> TEEN_AT; Stage.KID -> KID_AT; else -> 0L }
        p.stage = stage; p.path = look.path; p.warmth = HATCH; p.bornAt = now - age
        if (stage == Stage.ADULT) { val m = age.toInt(); p.ranchMin = when (look.path) { Path.STREETWISE -> 0; Path.HYBRID -> m / 2; else -> m }; p.metroMin = m - p.ranchMin }
    }

    /** Set when the player picks the weather. It changes the sky and the rules together. */
    var sky: Weather? = null

    fun isNight(min: Long) = hourAt(min).let { it >= 22 || it < 6 }

    /** One weather per three hours, the same however often the app is opened. */
    fun weather(p: Pet, min: Long): Weather {
        sky?.let { return it }
        val r = Random(p.seed * 31L + min / 180).nextInt(100)
        val h = hourAt(min)
        return when { r < 16 -> Weather.STORM; r < 42 && h in 11..18 -> Weather.HEAT; else -> Weather.CLEAR }
    }

    fun clockedIn(p: Pet, now: Long) = p.clockInUntil > now

    /** Brings the pet up to `now`. Long absences are capped and stats never reach zero: the pet gets grumpy, it never dies. */
    fun tick(p: Pet, now: Long): List<News> {
        val news = ArrayList<News>()
        if (p.last > now) p.last = now
        if (p.stage == Stage.EGG) { p.last = now; return news }
        if (now - p.last > MAX_AWAY) p.last = now - MAX_AWAY
        while (now - p.last >= STEP) { p.last += STEP; step(p, news) }
        clockOut(p, now, news); return news
    }
    /** Counts a focus session that is over. It cannot wait for the next step, because starting another or taking the train before then would throw it away. */
    private fun clockOut(p: Pet, t: Long, news: MutableList<News>) { if (p.clockInUntil !in 1..t) return; p.clockInUntil = 0; p.clockIns++; p.commute = (p.commute + 50).coerceAtMost(100f); add(p, hype = 6f); news += News.CLOCKED_OUT }

    private fun step(p: Pet, news: MutableList<News>) {
        val t = p.last; val m = STEP.toFloat()
        val w = weather(p, t); val sleeping = p.asleep || isNight(t)
        clockOut(p, t, news)
        val trait = p.species.trait; val hour = hourAt(t); val hot = w == Weather.HEAT && trait != Trait.TOUGH && trait != Trait.HEATPROOF
        val ease = 1f - (p.legacyCount * 0.05f).coerceAtMost(0.2f)
        if (sleeping) add(p, (if (trait == Trait.PROWLER) 0.03f else -0.05f) * m, -0.02f * m, 0.28f * m)
        else {
            val quiet = if (p.clockInUntil > t) 0.5f else 1f
            val bored = (if (w == Weather.STORM && trait != Trait.TOUGH) 0.24f else 0.17f) * if (trait == Trait.SONGBIRD) 0.6f else 1f
            val sunny = trait == Trait.BASKER && w != Weather.STORM && hour in 8..17
            add(p, -(if (hot) 0.27f else 0.21f) * m * ease * quiet, -bored * m * ease * quiet, if (sunny) 0f else -(if (p.overstim) 0.2f else 0.1f) * m * ease)
            if (trait == Trait.DUSK && hour >= 17 || trait == Trait.HEATPROOF && w == Weather.HEAT) add(p, hype = 0.22f * m)
            if (trait == Trait.DIGGER && t % 240 < STEP) add(p, grub = 12f)
            // Only when it gets hungry, so it still likes to be fed.
            if (trait == Trait.CACHER && p.grub < 45f && t % 60 < STEP) add(p, grub = 10f)
            p.commute = (p.commute + m * 0.42f * if (trait == Trait.FAST) 1.6f else 1f).coerceAtMost(100f)
            p.messClock += STEP
            if (p.messClock >= 200) { p.messClock = 0; if (p.mess < 3) p.mess++ }
        }
        if (p.zone == Zone.RANCH) p.ranchMin += STEP else p.metroMin += STEP
        if (p.asleep && p.rest >= 99f && !isNight(t)) p.asleep = false

        if (p.eventUntil in 1..t) { p.event = Event.NONE; p.eventUntil = 0 }
        if (!sleeping && p.event == Event.NONE && t % 60 < STEP) {
            val r = Random(p.seed * 17L + t / 60)
            if (r.nextInt(100) < 34) {
                p.event = Event.entries.filter { it.zone == p.zone && !(trait == Trait.LUCKY && (it == Event.MUD || it == Event.DELAY)) }.random(r); p.eventUntil = t + 90; news += News.EVENT
                when (p.event) {
                    Event.MUD -> if (p.mess < 3) p.mess++
                    Event.CREEK -> add(p, hype = 10f)
                    Event.FAIR -> add(p, hype = 14f)
                    Event.DELAY -> p.commute = (p.commute - 20).coerceAtLeast(0f)
                    Event.PINGS -> { if (trait != Trait.WATCHDOG) p.overstim = true; add(p, hype = 8f) }
                    else -> {}
                }
            } else if (r.nextInt(100) < (if (trait == Trait.WATCHDOG) 3 else 9) && !p.rowdy) { p.rowdy = true; p.rowdyFor = 0 }
        }
        if (p.rowdy) { p.rowdyFor += STEP; if (p.rowdyFor >= 90) { p.rowdy = false; p.misses++ } }

        val bad = p.grub <= FLOOR || p.mess >= 3 || p.rest <= FLOOR
        p.rough = if (bad) p.rough + STEP else 0
        if (p.rough == 180) { p.misses++; p.sick = true }
        grow(p, t, news)
    }

    private fun grow(p: Pet, t: Long, news: MutableList<News>) {
        val age = t - p.bornAt
        val next = when { age >= ADULT_AT -> Stage.ADULT; age >= TEEN_AT -> Stage.TEEN; age >= KID_AT -> Stage.KID; else -> Stage.BABY }
        if (next.ordinal <= p.stage.ordinal) return
        p.stage = next
        if (next == Stage.ADULT) { p.path = pathFor(p.ranchMin, p.metroMin); news += News.EVOLVED } else news += News.GREW
    }

    fun pathFor(ranch: Int, metro: Int): Path {
        if (ranch + metro == 0) return Path.NONE
        val share = ranch.toFloat() / (ranch + metro).coerceAtLeast(1)
        return when { share > 0.65f -> Path.RANCH_HAND; share < 0.35f -> Path.STREETWISE; else -> Path.HYBRID }
    }

    private fun add(p: Pet, grub: Float = 0f, hype: Float = 0f, rest: Float = 0f) {
        p.grub = (p.grub + grub).coerceIn(FLOOR, 100f); p.hype = (p.hype + hype).coerceIn(FLOOR, 100f); p.rest = (p.rest + rest).coerceIn(FLOOR, 100f)
    }

    /** Rubbing the egg warms it. True when it hatches. */
    fun warm(p: Pet, now: Long): Boolean {
        if (p.stage != Stage.EGG) return false
        if (++p.warmth < HATCH) return false
        p.stage = Stage.BABY; p.bornAt = now; p.last = now; return true
    }

    fun feed(p: Pet, f: Food): Boolean {
        if (f == p.species.wont || p.grub >= 97f && f.grub > 10) return false
        val truck = p.event == Event.FOOD_TRUCK
        add(p, f.grub.toFloat() + if (truck) 10 else 0, f.hype.toFloat() + (if (truck) 8 else 0) + (if (p.species.loves(f)) 10 else 0), f.rest.toFloat()); p.messClock += 45; return true
    }
    fun dap(p: Pet) = add(p, hype = 2f)
    fun clean(p: Pet): Boolean { if (p.mess == 0) return false; p.mess = 0; add(p, hype = 4f); if (p.event == Event.MUD) p.event = Event.NONE; return true }
    fun callDown(p: Pet): Boolean {
        val earned = p.rowdy || p.overstim
        if (earned) { p.manners++; p.rowdy = false; p.overstim = false; if (p.event == Event.PINGS) p.event = Event.NONE } else add(p, hype = -10f)
        return earned
    }
    fun cure(p: Pet): Boolean { if (!p.sick) return false; p.sick = false; p.rough = 0; add(p, 10f, 5f, 15f); return true }
    fun play(p: Pet, score: Int) { add(p, -4f, (10 + score * 3).coerceAtMost(45).toFloat(), if (p.species.trait == Trait.TIRELESS) 0f else -5f); p.commute = (p.commute + score).coerceAtMost(100f) }
    /** What a bonus is good for. It only ever adds, and it does not wake a pal that sleeps. */
    fun boon(p: Pet, b: Bonus) {
        if (p.stage == Stage.EGG) return
        add(p, b.grub.toFloat(), b.hype.toFloat(), b.rest.toFloat())
        if (b.tidy) { p.mess = 0; if (p.event == Event.MUD) { p.event = Event.NONE; p.eventUntil = 0 } }
        if (b.hurry > 0) { p.commute = (p.commute + b.hurry).coerceAtMost(100f); if (p.event == Event.DELAY) { p.event = Event.NONE; p.eventUntil = 0 } }
    }
    /** The snacks a pal caught during a bonus. */
    fun treats(p: Pet, n: Int) { if (p.stage != Stage.EGG && n > 0) add(p, grub = n.coerceAtMost(12).toFloat(), hype = n.coerceAtMost(15).toFloat()) }
    fun clockIn(p: Pet, now: Long) { p.asleep = false; p.clockInUntil = now + CLOCK_IN }
    fun arrive(p: Pet) { p.zone = p.zone.other; p.commute = 0f; p.event = Event.NONE; p.eventUntil = 0; add(p, hype = 12f, rest = -6f) }
    /** A workout is only ever a bonus too, and longer ones stop counting for more after an hour. */
    fun workout(p: Pet, minutes: Int) {
        if (minutes < 1) return
        val m = minutes.coerceAtMost(60); p.workouts++; p.workoutMin += minutes
        add(p, hype = (10f + m).coerceAtMost(45f)); p.commute = (p.commute + m * 2f).coerceAtMost(100f)
    }
    /** Steps are only ever a bonus: 80 steps move the commute one percent. */
    fun steps(p: Pet, n: Int) { if (n > 0) p.commute = (p.commute + n / 80f).coerceAtMost(100f) }

    /** Picks a pet up where it was left: while another pal is out, its clock stands still. */
    fun fetch(p: Pet, now: Long, legacy: String): Pet {
        val away = (now - p.last).coerceAtLeast(0); p.bornAt += away; p.last = now; p.legacy = legacy
        if (p.clockInUntil > 0) p.clockInUntil += away; if (p.eventUntil > 0) p.eventUntil += away
        return p
    }

    fun canRetire(p: Pet, now: Long) = !p.retired && p.stage == Stage.ADULT && now - p.bornAt >= RETIRE_AT
    fun retire(p: Pet): String = (if (p.legacy.isEmpty()) "" else p.legacy + ",") + "${p.species.ordinal}${p.path.ordinal}"

    fun need(p: Pet, now: Long): Need = when {
        p.stage == Stage.EGG -> Need.NONE
        p.sick -> Need.SICK
        p.asleep || isNight(now) || clockedIn(p, now) -> Need.NONE
        p.grub < 25 -> Need.GRUB
        p.mess >= 2 -> Need.MESS
        p.overstim -> Need.OVERSTIM
        p.rowdy -> Need.MANNERS
        p.rest < 20 -> Need.REST
        p.hype < 25 -> Need.HYPE
        else -> Need.NONE
    }

    /** Minutes until the pet next needs something, or null if nothing comes up within a day. Works on a copy. */
    fun nextNeed(p: Pet, now: Long): Pair<Int, Need>? {
        val c = p.copy()
        for (i in STEP..24 * 60 step STEP) { tick(c, now + i); val n = need(c, now + i); if (n != Need.NONE) return i to n }
        return null
    }

    /** Minutes to wait before a reminder, or null when there is nothing to come back for. A focus session ends with the first step after its time is up, so until that step it still has to be told, even when it is no longer running. */
    fun nextAlert(p: Pet, now: Long): Int? = if (p.clockInUntil > 0) ((p.clockInUntil - now).toInt() + STEP).coerceAtLeast(1) else nextNeed(p, now)?.first?.coerceAtLeast(30)
}

/** Plain text save, so a newer version can add fields without losing an older pet. */
object Save {
    fun write(p: Pet): String = listOf(
        "species" to p.species.name, "stage" to p.stage.name, "path" to p.path.name, "zone" to p.zone.name, "bornAt" to p.bornAt, "last" to p.last, "warmth" to p.warmth,
        "grub" to p.grub, "hype" to p.hype, "rest" to p.rest, "mess" to p.mess, "messClock" to p.messClock, "sick" to p.sick, "rough" to p.rough, "rowdy" to p.rowdy,
        "rowdyFor" to p.rowdyFor, "overstim" to p.overstim, "misses" to p.misses, "manners" to p.manners, "ranchMin" to p.ranchMin, "metroMin" to p.metroMin,
        "commute" to p.commute, "asleep" to p.asleep, "clockInUntil" to p.clockInUntil, "clockIns" to p.clockIns, "event" to p.event.name, "eventUntil" to p.eventUntil,
        "seed" to p.seed, "legacy" to p.legacy, "look" to p.look.name, "hat" to p.hat.name, "workouts" to p.workouts, "workoutMin" to p.workoutMin, "retired" to p.retired
    ).joinToString(";") { "${it.first}=${it.second}" }

    /** Several pals, one to a line. */
    fun writeAll(l: List<Pet>) = l.joinToString("\n") { write(it) }
    fun readAll(s: String?): MutableList<Pet> = s.orEmpty().split("\n").mapNotNullTo(ArrayList()) { read(it) }

    fun read(s: String?): Pet? {
        if (s.isNullOrBlank()) return null
        val m = s.split(";").mapNotNull { val i = it.indexOf('='); if (i < 0) null else it.substring(0, i) to it.substring(i + 1) }.toMap()
        fun i(k: String, d: Int = 0) = m[k]?.toIntOrNull() ?: d
        fun l(k: String) = m[k]?.toLongOrNull() ?: 0L
        fun f(k: String, d: Float) = m[k]?.toFloatOrNull()?.takeIf { it.isFinite() } ?: d
        fun b(k: String) = m[k] == "true"
        val species = Species.entries.find { it.name == m["species"] } ?: return null
        return Pet(species, Stage.entries.find { it.name == m["stage"] } ?: Stage.BABY, Path.entries.find { it.name == m["path"] } ?: Path.NONE,
            Zone.entries.find { it.name == m["zone"] } ?: Zone.RANCH, l("bornAt"), l("last"), i("warmth"), f("grub", 70f), f("hype", 70f), f("rest", 90f),
            i("mess").coerceIn(0, 3), i("messClock"), b("sick"), i("rough"), b("rowdy"), i("rowdyFor"), b("overstim"), i("misses"), i("manners"), i("ranchMin"), i("metroMin"),
            f("commute", 0f), b("asleep"), l("clockInUntil"), i("clockIns"), Event.entries.find { it.name == m["event"] } ?: Event.NONE, l("eventUntil"), i("seed", 1), m["legacy"] ?: "",
            Look.entries.find { it.name == m["look"] } ?: Look.OWN, Hat.entries.find { it.name == m["hat"] } ?: Hat.OWN, i("workouts"), i("workoutMin"), b("retired"))
    }
}
