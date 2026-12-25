package com.firestarterpro.metroplexpals

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sign
import java.io.File
import kotlin.random.Random

/** The PC plays the two wide games in every place, and draws them to preview/. */
class WideTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
    private fun open(s: java.io.InputStream): Px { val b = s.use { javax.imageio.ImageIO.read(it) }; val o = Px(b.width, b.height); b.getRGB(0, 0, b.width, b.height, o.a, 0, b.width); for (i in o.a.indices) o.a[i] = if (o.a[i] ushr 24 > 100) rgb(o.a[i]) else 0; return o }
    private val art = object : Art { val phone = Strip.read(File(root, "phone/src/main/assets/art/strips.txt").readText()); val got = HashMap<String, Strip?>()
        override fun strip(id: String) = got.getOrPut(id) { val c = Wild.strips[id] ?: phone[id]; if (c == null) null else Strip(open(Wild.picture(id) ?: File(root, "phone/src/main/assets/art/$id.png").inputStream()), c) } }
    private fun save(o: Px, name: String) { val b = java.awt.image.BufferedImage(o.w * 2, o.h * 2, 1); for (y in 0 until o.h * 2) for (x in 0 until o.w * 2) b.setRGB(x, y, o.a[y / 2 * o.w + x / 2]); File(root, "preview").mkdirs(); javax.imageio.ImageIO.write(b, "png", File(root, "preview/$name.png")) }

    @Test fun `every animal has facts, a picture and a place`() {
        assertEquals(89, Wild.all.size); assertEquals(9, Wild.places.size)
        for (w in Wild.all) { assertNotNull(w.id, art.strip(w.id)); assertTrue(w.id, art.strip(w.id)!!.let { it.sheet.w % it.cw == 0 && it.sheet.h == it.ch }); if (w.place.isNotEmpty()) { assertTrue(w.id, w.fact.length > 20 && w.cite.isNotEmpty()); assertNotNull(Wild.places.find { it.id == w.place }) } }
    }
    @Test fun `patience makes friends in every place`() {
        for ((i, p) in Wild.places.withIndex()) { val book = Book(); val g = Explore(p, Species.entries[i], book, 303, 135, Random(i)); val r = Reins(); var t = 0f; while (t < 240 && g.beasts.any { !it.known }) { g.bot(r); g.frame(.033f, r); t += .033f }
            println("EXPLORE ${p.name}: ${book.friends.size} of ${g.beasts.size} in ${t.toInt()} s"); assertTrue(p.name, book.friends.size >= g.beasts.size - 1); assertEquals(book.friends.toSet(), g.joined.map { it.id }.toSet()) }
    }
    @Test fun `the pal never stands behind the thumb pad or the buttons`() {
        val g = Explore(Wild.places.first(), Species.BAT, Book(), 303, 135, Random(1)); val r = Reins(); for (i in 0 until 1600) { r.x = if (i < 60) 0f else if (i < 200) -1f else if (i < 1200) 1f else -1f; g.frame(.033f, r); assertTrue("$i ${g.across}", g.across in .29f..(.72f)) }
    }
    @Test fun `running at everything makes no friends, and standing still never upsets anyone`() {
        for (p in Wild.places) { val book = Book(); val g = Explore(p, Species.MUSTANG, book, 303, 135, Random(4)); val r = Reins(); for (i in 0 until 2400) { r.x = if (i / 600 % 2 == 0) 1f else -1f; r.calm = 0f; g.frame(.033f, r) }; assertTrue(p.name, book.friends.isEmpty())
            for (at in 0..5) { val s = Explore(p, Species.ARMADILLO, Book(), 303, 135, Random(at)); val q = Reins(); for (i in 0 until at * 60) { q.x = 1f; q.creep = true; s.frame(.033f, q) }; for (b in s.beasts) { b.wary = 0f; b.act = Explore.Act.CALM }; q.x = 0f; q.creep = false; for (i in 0 until 900) { s.frame(.033f, q); assertTrue(s.beasts.none { it.act == Explore.Act.WARN || it.act == Explore.Act.AWAY }) } } }
    }
    @Test fun `an animal that has warned you never follows`() {
        for (seed in 0..20) { val g = Explore(Wild.places.first { it.id == "af" }, Species.LONGHORN, Book(), 303, 135, Random(seed)); val r = Reins(); for (i in 0 until 3000) { r.x = 1f; val was = g.beasts.map { it.x }; val acts = g.beasts.map { it.act }; g.frame(.033f, r); for ((k, b) in g.beasts.withIndex()) if (acts[k] == Explore.Act.WARN && b.act == Explore.Act.WARN) assertEquals(was[k], b.x) } }
    }
    @Test fun `standing still is safe even with a shaky hand`() {
        for (p in Wild.places) for (seed in 0..4) { val g = Explore(p, Species.LACY, Book(), 303, 135, Random(seed)); val r = Reins(); for (i in 0 until 90 + seed * 70) { r.x = 1f; r.creep = true; r.calm = 0f; g.frame(.033f, r) }; for (b in g.beasts) { b.wary = 0f; b.act = Explore.Act.CALM }; r.x = 0f; r.creep = false; repeat(1500) { r.calm = 0f; g.frame(.033f, r); assertTrue(p.name, g.beasts.none { it.act == Explore.Act.WARN || it.act == Explore.Act.AWAY || it.act == Explore.Act.CURL }) } }
    }
    @Test fun `freezing when an animal looks up is better than creeping on`() {
        fun walk(careful: Boolean): Pair<Int, Int> { var spooks = 0; var made = 0; for ((i, p) in Wild.places.withIndex()) for (seed in 0..2) { val g = Explore(p, Species.LACY, Book(), 303, 135, Random(seed * 10 + i)); val r = Reins(); var was = g.beasts.map { it.act }
            for (n in 0 until 3600) { if (careful) g.bot(r) else { r.x = 0f; r.creep = true; r.calm = 1f; g.beasts.filter { !it.known }.minByOrNull { abs(it.x - g.x) }?.let { b -> if (g.far(b) > 24) r.x = sign(b.x - g.x) } }; g.frame(.033f, r); val now = g.beasts.map { it.act }; for (k in now.indices) if (now[k] != was[k] && now[k] in listOf(Explore.Act.WARN, Explore.Act.AWAY, Explore.Act.CURL)) spooks++; was = now }; made += g.joined.size }; return spooks to made }
        val good = walk(true); val rash = walk(false); println("EXPLORE careful=$good creep-only=$rash (spooks to friends)"); assertTrue("$good", good.first <= 2); assertTrue("$rash", rash.first > 20); assertTrue(good.second >= rash.second * .9)
    }
    @Test fun `animals keep to their own part of the forest`() {
        for ((i, p) in Wild.places.withIndex()) for (seed in 0..5) { val g = Explore(p, Species.BOBCAT, Book(), 303, 135, Random(seed * 10 + i)); val r = Reins(); for (n in 0 until 4000) { r.creep = true; r.x = if (n / 45 % 3 == 0) 0f else if (n / 1500 % 2 == 0) 1f else -1f; val was = g.beasts.map { it.x }; val px = g.x; g.frame(.033f, r)
            for ((k, b) in g.beasts.withIndex()) { if (b.wet) assertTrue("${b.w.id} left its pool", abs(b.x - b.den) < 30); if (b.act == Explore.Act.AWAY && b.left > .4f) assertTrue("${b.w.id} ran at the pal", abs(b.x - px) >= abs(was[k] - px) - .01f); if (b.w.temper == Temper.CURIOUS && b.act == Explore.Act.CALM && !b.known && g.beasts[k].goal == g.x - sign(g.x - b.x) * 40) assertTrue(abs(b.goal - b.den) < 61) } } }
    }
    @Test fun `only who is home can be touched, and a big new friend shows up at once`() {
        val c = Critters(); val o = Px(120, 168); val pet = Engine { 12 }.ready(Species.LACY, Look.KID, 0); val y = Yard(120, 168, Random(1)); val me = Yard.Pal(pet, Mood.OK, Need.NONE, null, Hat.OWN)
        y.live(listOf("agouti")); y.frame(.03f) { true }; y.draw(o, c, art, 12f, Zone.RANCH, Weather.HEAT, me, null, 0); val g = y.one(Yard.Kind.GUEST); assertTrue(y.at(g.x, g.y - 20)?.kind != Yard.Kind.GUEST); y.draw(o, c, art, 12f, Zone.RANCH, Weather.STORM, me, me, 0); assertNotNull(y.at(g.x, g.y - 20))
        fun seen(ids: List<String>): Float { val z = Yard(120, 168, Random(2)); val a = Px(120, 168); val b = Px(120, 168); z.live(ids.dropLast(1)); z.live(ids); var t = 0f; while (t < 40) { z.frame(.1f) { true }; t += .1f; z.draw(a, c, art, 12f, Zone.RANCH, Weather.CLEAR, null, null, 0); if (z.strolling) return t }; return 99f }
        assertTrue(seen(listOf("fox")) < 6f); assertTrue(seen(listOf("agouti", "deer")) < 8f)
    }
    @Test fun `the field book keeps its place and never goes back`() {
        val b = Book(); assertTrue(b.note("jaguar", 1)); assertTrue(b.note("jaguar", 3)); assertFalse(b.note("jaguar", 2)); assertFalse(b.note("dragon", 1)); b.note("agouti", 2); val c = Book(b.write()); assertEquals(3, c.stage("jaguar")); assertEquals(2, c.stage("agouti")); assertEquals(listOf("jaguar"), c.friends); assertEquals(0, Book("x:9,:,jaguar").count(1))
    }
    private fun drive(k: Species, seed: Int, input: (Trail, Reins, Int) -> Unit): Trail { val g = Trail(k, listOf(Wild.of("agouti")!!, Wild.of("fox")!!), 303, 135, Random(seed)); val r = Reins(); var i = 0; while (!g.over) { input(g, r, i++); g.frame(.033f, r) }; return g }
    @Test fun `a good drover brings the herd home and a sleeping one loses some`() {
        for (k in Species.entries) { val good = (1..4).map { drive(k, it) { g, r, _ -> g.bot(r) } }; val idle = (1..4).map { drive(k, it) { _, _, _ -> } }; val a = good.map { it.left0 }.average(); val b = idle.map { it.left0 }.average()
            println("TRAIL $k good=$a (${good.map { it.score }.average()}) idle=$b (${idle.map { it.score }.average()})"); assertTrue("$k good $a", a >= 8.5); assertTrue("$k idle $b", b < a - 1.5) }
    }
    /** Someone playing: sees where things were a moment ago, and steers a little wide. */
    private fun person(late: Int, sloppy: Float, rope: Boolean): (Trail, Reins, Int) -> Unit { val past = ArrayDeque<FloatArray?>(); val r2 = Random(9); var ox = 0f; var oy = 0f
        return { g, r, i -> if (i % 20 == 0) { ox = (r2.nextFloat() - .5f) * sloppy; oy = (r2.nextFloat() - .5f) * sloppy }; past.addLast(g.target?.let { floatArrayOf(it.x, it.y) }); val t = if (past.size > late) past.removeFirst() else null
            r.x = 0f; r.y = 0f; r.hold = rope && g.wound < .9f; if (t != null) { val dx = t[0] + ox - g.x; val dy = t[1] + oy - g.y; r.x = (dx / 14).coerceIn(-1f, 1f); r.y = (dy / 14).coerceIn(-1f, 1f); if (rope && kotlin.math.hypot(dx, dy) < g.reach * .85f && i % 12 == 0) r.act = true } else { r.x = ((g.w * .45f - g.x) / 30).coerceIn(-1f, 1f) } } }
    @Test fun `trail drive rewards paying attention, and the rope helps`() {
        fun mean(f: () -> (Trail, Reins, Int) -> Unit) = (1..24).map { drive(Species.LACY, it, f()) }.let { l -> l.map { it.left0 }.average() to l.map { it.score }.average() }
        val quick = mean { person(9, 14f, true) }; val slow = mean { person(24, 26f, true) }; val ride = mean { person(12, 16f, false) }; val idle = mean { { _, _, _ -> } }; println("TRAIL person quick=$quick slow=$slow ride-only=$ride idle=$idle")
        assertTrue("$quick $slow", quick.first >= 8 && slow.first >= 5.5 && quick.second > slow.second); assertTrue("$ride", ride.first in 5.0..quick.first); assertTrue("$idle", idle.first in 2.0..3.0)
    }
    @Test fun `the crown alone winds the rope and riding alone works too`() {
        val crown = (1..4).map { drive(Species.BOBCAT, it) { g, r, i -> val hold = Reins(); g.bot(hold); r.x = hold.x; r.y = hold.y; r.act = hold.act; r.crown = if (hold.hold) 9f else 0f } }.map { it.left0 }.average()
        val ride = (1..4).map { drive(Species.MUSTANG, it) { g, r, _ -> r.x = 0f; r.y = 0f; g.target?.let { t -> r.x = ((t.x - g.x) / 12).coerceIn(-1f, 1f); r.y = ((t.y - g.y) / 12).coerceIn(-1f, 1f) } } }.map { it.left0 }.average(); println("TRAIL crown=$crown ride=$ride"); assertTrue(crown >= 8); assertTrue(ride >= 6)
    }
    @Test fun pictures() {
        val c = Critters(); val o = Px(303, 135); val hours = listOf(10f, 21f, 18.5f)
        for ((i, id) in listOf("af", "cf", "bf").withIndex()) { val g = Explore(Wild.places.first { it.id == id }, listOf(Species.ARMADILLO, Species.LACY, Species.BUNTING)[i], Book(), 303, 135, Random(i + 2)); val r = Reins(); for (n in 0 until 500) { g.bot(r); if (n == 440) r.act = true; g.frame(.033f, r) }; g.draw(o, c, art, hours[i]); save(o, "explore-$id") }
        for ((i, k) in listOf(Species.MUSTANG, Species.BAT).withIndex()) { val g = Trail(k, listOf(Wild.of("agouti")!!, Wild.of("fox")!!, Wild.of("bush-dog")!!), 303, 135, Random(i)); val r = Reins(); for (n in 0 until 470) { g.bot(r); if (n > 440) r.act = false; g.frame(.033f, r) }; g.draw(o, c, art, hours[i]); save(o, "trail-$i") }
        val eng = Engine { 12 }; for ((i, z) in Zone.entries.withIndex()) { val y = Yard(120, 168, Random(3)); y.live(listOf("agouti", "olinguito", "fox", "okapi", "hoatzin")); repeat(900) { y.frame(.033f) { false } }; y.one(Yard.Kind.MINE).joy = 1f
            val p = Px(120, 168); val a = eng.ready(Species.LACY, Look.COUNTRY, 0); val b = eng.ready(Species.BAT, Look.KID, 0); y.draw(p, c, art, if (i == 0) 11f else 21f, z, Weather.CLEAR, Yard.Pal(a, Mood.HAPPY, Need.NONE, null, Hat.OWN), Yard.Pal(b, Mood.OK, Need.GRUB, null, Hat.OWN, true), i); save(p, "yard-$i") }
        // The odd ones: in the water, curled up, hanging, and a big one behind the fence.
        for ((id, want) in listOf("araguaian-river-dolphin" to Explore.Act.CALM, "volta-electric-eel" to Explore.Act.AWAY)) Wild.of(id)?.let { b -> val g = (0..60).map { Explore(Wild.places.first { p -> p.id == b.place }, Species.LACY, Book(), 303, 135, Random(it)) }.firstOrNull { it.beasts.any { q -> q.w.id == id } } ?: return@let; val q = g.beasts.first { it.w.id == id }; val r = Reins(); var n = 0; while (g.x < q.x - 50 && n++ < 1200) { r.x = 1f; r.creep = true; g.frame(.033f, r) }; q.act = want; q.left = 2f; q.shown = true; r.x = 0f; repeat(8) { g.frame(.033f, r) }; g.draw(o, c, art, 12f); save(o, "explore-$id") }
        Wild.all.filter { it.temper == Temper.BALL && it.place.isNotEmpty() }.take(2).forEach { b -> val g = (0..60).map { Explore(Wild.places.first { p -> p.id == b.place }, Species.ARMADILLO, Book(), 303, 135, Random(it)) }.firstOrNull { it.beasts.any { q -> q.w.id == b.id } } ?: return@forEach; val q = g.beasts.first { it.w.id == b.id }; val r = Reins(); var n = 0; while (g.x < q.x - 50 && n++ < 1200) { r.x = 1f; r.creep = true; g.frame(.033f, r) }; q.act = Explore.Act.CURL; q.left = 3f; q.shown = true; r.x = 0f; repeat(5) { g.frame(.033f, r) }; g.draw(o, c, art, 12f); save(o, "explore-curl-${b.id}") }
        run { val y = Yard(120, 168, Random(5)); y.live(listOf("sloth-moth-algae")); y.live(listOf("sloth-moth-algae", "deer")); repeat(60) { y.frame(.1f) { false } }; val p = Px(120, 168); y.draw(p, c, art, 12f, Zone.RANCH, Weather.STORM, Yard.Pal(eng.ready(Species.LACY, Look.COUNTRY, 0), Mood.OK, Need.NONE, null, Hat.OWN), null, 0); save(p, "yard-sloth") }
        val t = System.nanoTime(); val g = Explore(Wild.places[3], Species.LACY, Book(), 303, 135, Random(1)); repeat(200) { g.draw(o, c, art, 12f) }; println("DRAW explore ${(System.nanoTime() - t) / 200_000_000f} ms")
    }
}
