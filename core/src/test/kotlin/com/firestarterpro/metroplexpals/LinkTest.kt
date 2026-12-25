package com.firestarterpro.metroplexpals

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** The watch and phone rules, over a pretend link that loses, repeats, delays and shuffles messages. */
class LinkTest {
    private class Bad(val r: Random, val lose: Int = 35) { private val air = ArrayList<Pair<Int, String>>()
        fun send(t: Int, s: String) { if (r.nextInt(100) >= lose) air += t + r.nextInt(12) to s; if (r.nextInt(100) < 30) air += t + r.nextInt(30) to s }
        fun take(t: Int): List<String> { val got = air.filter { it.first <= t }.shuffled(r); air -= got.toSet(); return got.map { it.second } } }
    private val eng = Engine { 12 }
    private fun barn(now: Long) = Barn(eng.ready(Species.LACY, Look.KID, now).also { it.grub = 20f })
    /** A watch that was closed and opened again. */
    private fun reopened(b: Barn) = Barn(Save.read(Save.write(b.pet!!)), b.parked.mapValuesTo(LinkedHashMap()) { Save.read(Save.write(it.value))!! }, b.legacy).also { it.readDone(b.doneText()) }

    @Test fun `every request counts exactly once, whatever the link does and however often either app restarts`() {
        for (seed in 1..60) {
            val r = Random(seed); val now = 10_000L; var watch = barn(now); val care = Care(eng); var box = Outbox("a"); val toWatch = Bad(r); val toPhone = Bad(r); var seq = 0L; val asked = ArrayList<Ask>(); val answered = ArrayList<String>()
            for (t in 0 until 900) {
                if (t < 400 && r.nextInt(12) == 0) { val act = Do.entries.random(r); val arg = when (act) { Do.FEED -> Food.entries.random(r).name; Do.SWAP -> Species.entries.random(r).name + ":KID"; Do.HAT -> Hat.entries.random(r).name + ":" + Species.entries.random(r); Do.LOOK -> Look.entries.random(r).name + ":" + Species.entries.random(r); else -> "" }; asked += box.add(act, arg, now) }
                if (t % 7 == 0) toWatch.send(t, box.write())
                for (m in toWatch.take(t)) care.work(watch, Outbox.read(m), now)
                if (t % 9 == 0) toPhone.send(t, Report.of(watch, ++seq, now).write())
                for (m in toPhone.take(t)) box.hear(Report.read(m)!!)?.forEach { answered += it.first.id }
                if (r.nextInt(80) == 0) watch = reopened(watch)
                if (r.nextInt(80) == 0) box = Outbox("a", box.write())
            }
            assertTrue("seed $seed left ${box.waiting.size}", box.waiting.isEmpty()); assertEquals("each answered once", asked.map { it.id }, answered.sortedBy { it.substringAfter('-').toInt() })
            val once = barn(now); val direct = Care(eng); for (a in asked) direct.work(once, listOf(a), now)
            fun plain(p: Pet?) = p?.let { Save.write(it.copy(seed = 0)) }
            assertEquals("seed $seed", plain(once.pet), plain(watch.pet)); assertEquals(once.parked.keys, watch.parked.keys); for (k in once.parked.keys) assertEquals(plain(once.parked[k]), plain(watch.parked[k]))
        }
    }
    @Test fun `an old copy that turns up late changes nothing on the phone`() {
        val b = barn(0); val box = Outbox("a"); val a = box.add(Do.PET, "", 0); val old = Report.of(b, 1, 0); Care(eng).work(b, listOf(a), 0); val new = Report.of(b, 2, 0)
        assertEquals(listOf(a to Answer.DONE), box.hear(new)); assertNull(box.hear(old)); assertNull(box.hear(new))
    }
    @Test fun `a request that waited too long is dropped on both sides`() {
        val b = barn(0); val was = b.pet!!.manners; val box = Outbox("a"); val a = box.add(Do.FEED, Food.RAMEN.name, 0); val late = Care.STALE + 1
        Care(eng).work(b, listOf(a), late); assertEquals(Answer.STALE, b.done[a.id]!!.second); assertEquals(was, b.pet!!.manners); assertEquals(listOf(a), box.drop(late)); assertTrue(box.waiting.isEmpty())
    }
    @Test fun `answers are forgotten only after their request can no longer count`() {
        val b = barn(0); val a = Ask("a-1", Do.RIDE, "", 0); val c = Care(eng); c.work(b, listOf(a), 0); val z = b.pet!!.zone
        for (t in 0L..2000L step 7) c.work(b, listOf(a), t); assertEquals(z, b.pet!!.zone)
    }
    @Test fun `the phone can never feed a pal what it will not eat, or overfill it`() {
        val c = Care(eng); val cow = Barn(eng.ready(Species.LONGHORN, Look.KID, 0).also { it.grub = 20f }); assertEquals(Answer.WONT, c.apply(cow, Ask("1", Do.FEED, Food.BRISKET.name, 0), 0)); assertEquals(20f, cow.pet!!.grub)
        val full = Barn(eng.ready(Species.LACY, Look.KID, 0).also { it.grub = 99f }); assertEquals(Answer.FULL, c.apply(full, Ask("1", Do.FEED, Food.BRISKET.name, 0), 0))
        assertEquals(Answer.NOBODY, c.apply(Barn(), Ask("1", Do.PET, "", 0), 0)); assertEquals(Answer.EGG, c.apply(Barn(eng.newEgg(Species.BAT, 0)), Ask("1", Do.CLEAN, "", 0), 0))
    }
    @Test fun `swapping parks the pal that was out, and it comes back as it was`() {
        val c = Care(eng); val b = barn(0); b.pet!!.manners = 7; c.apply(b, Ask("1", Do.SWAP, "BAT:TEEN", 0), 0); assertEquals(Species.BAT, b.pet!!.species); assertEquals(Stage.TEEN, b.pet!!.stage); assertEquals(7, b.find(Species.LACY)!!.manners)
        val hungry = b.find(Species.LACY)!!.grub; c.apply(b, Ask("2", Do.SWAP, "LACY", 9000), 9000); assertEquals(Species.LACY, b.pet!!.species); assertEquals(7, b.pet!!.manners); assertEquals(hungry, b.pet!!.grub); assertEquals(setOf(Species.BAT), b.parked.keys)
    }
    @Test fun `messages from a newer or unknown app are left alone`() {
        val s = Report.of(barn(0), 3, 5).write(); val r = Report.read(s)!!; assertEquals(3L, r.seq); assertEquals(Species.LACY, r.pet!!.species)
        assertNull(Report.read(s.replace("pals 1", "pals 2"))); assertTrue(Wire.newer("pals 2\nseq\t1")); assertFalse(Wire.newer(s)); assertNotNull(Report.read("$s\nlater\tthing"))
        for (junk in listOf(null, "", "x", "pals 1", "pals 1\nseq\tq", "pals one\nseq\t1")) { assertNull(Report.read(junk)); assertNull(Feel.read(junk)); assertNull(Sense.read(junk)); assertTrue(Outbox.read(junk).isEmpty()) }
        assertEquals(0f, Feel.read(Feel(1, 1, Float.NaN, Float.POSITIVE_INFINITY, 0, .5f).write())!!.crown)
    }
    @Test fun `crown turns and taps add up the same on a bad link`() {
        for (seed in 1..40) { val r = Random(seed); val air = Bad(r); val w = Wrist(); var crown = 0f; var taps = 0; var got = 0f; var tapped = false
            for (t in 0 until 400) { if (t < 300) { crown += r.nextFloat() * 20 - 6; if (r.nextInt(30) == 0) taps++ }; air.send(t, Feel(5, t + 1L, crown, 1f, taps, .8f).write()); for (m in air.take(t)) { w.hear(Feel.read(m)!!, 5); w.hear(Feel.read(m)!!, 4) }; w.frame(.05f); got += w.crown(); if (w.tapped()) tapped = true }
            assertEquals("seed $seed", crown, got, .05f); assertTrue(tapped || taps == 0); assertTrue(w.live); repeat(40) { w.frame(.05f) }; assertFalse(w.live) }
    }
    @Test fun `what the wrist feels survives the trip`() { val s = Sense(9, 4, Outing.EXPLORE, 88f, .5f, "olinguito", 3, Buzz.PARTY, "agouti", 12); assertEquals(s, Sense.read(s.write())) }
    @Test fun `the phone tells the watch who lives on the ranch`() { val t = Outbox("a").write(listOf("agouti", "olinguito")); assertEquals(listOf("agouti", "olinguito"), Outbox.friends(t)); assertTrue(Outbox.friends(t.replace("agouti", "dragon")).size == 1) }
    @Test fun `a still hand is calm, a shaking one is not, and buzzing does not count`() {
        val s = Still(); repeat(60) { s.hear(0f, 0f, 9.8f + it % 2 * .05f, .05f) }; assertTrue(s.calm > .9f); repeat(20) { s.hear(it % 2 * 6f, 0f, 9.8f, .05f, buzzing = true) }; assertTrue(s.calm > .9f); repeat(20) { s.hear(it % 2 * 6f, 0f, 9.8f, .05f) }; assertTrue("${s.calm}", s.calm < .2f)
    }
    @Test fun `passports match the website's, and damaged ones are turned away`() {
        val p = Passport("phone", "bat", listOf("olinguito", "rabbit"), mapOf("CATCH" to 31)); val code = "MP1-Zj1waG9uZTtoPWJhdDtrPW9saW5ndWl0byxyYWJiaXQ7Yj1DQVRDSDozMQ.f129"
        assertEquals(code, p.write()); assertEquals(p, Passport.read("https://x.test/#pass=$code")); assertEquals("fox", Passport.read("MP1-Zj13ZWI7aD1iYXQ7az07Yj0.5a84")!!.let { if (it.hero == "bat" && it.from == "web") "fox" else "?" })
        for (bad in listOf(code.dropLast(1), code.replace("MP1-Z", "MP1-A"), "hello", "", null, "MP1-!!.0000")) assertNull(Passport.read(bad))
    }
    @Test fun `a second game starts from nothing`() {
        val w = Wrist(); for (i in 1..600) w.hear(Feel(100, i.toLong(), i * 3f, 2f, i / 100, .4f), 100); w.crown(); w.tapped(); w.hear(Feel(100, 601, 1900f, 2f, 9, .4f), 100)
        w.clear(); assertEquals(0f, w.crown()); assertFalse(w.tapped()); w.hear(Feel(100, 602, 2000f, 2f, 12, .4f), 200); assertEquals(0f, w.crown())
        for (i in 1..600) w.hear(Feel(200, 700L + i, i * 3f, 2f, 0, .4f), 200); assertEquals(1800f, w.crown(), .01f); assertFalse(w.tapped()); assertTrue(w.live)
    }
    @Test fun `a watch app that was closed during a game never turns the crown backwards`() {
        val w = Wrist(); w.hear(Feel(7, 1, 600f, 0f, 4, 1f, since = 50), 7); w.crown(); w.tapped(); w.hear(Feel.read(Feel(7, 2, 12f, 0f, 1, 1f, since = 90).write())!!, 7)
        assertEquals(12f, w.crown()); assertTrue(w.tapped()); w.hear(Feel(7, 3, 20f, 0f, 1, 1f, since = 90), 7); assertEquals(8f, w.crown()); assertFalse(w.tapped())
    }
    @Test fun `answers that come late are not taken for live ones`() {
        // Ten messages a second, there and back in `trip` ms. The watch answers with the newest one it has.
        fun late(trip: Int, every: Int = 100): Int { val l = Lag(); var n = 0; for (i in 1..200) { val now = i * every.toLong(); l.sent(i.toLong(), now); val heard = (now - trip) / every; if (heard >= 1 && l.late(heard, now)) n++ }; return n }
        assertEquals(0, late(66)); assertEquals(0, late(640)); assertTrue(late(2500) > 150); assertTrue(late(9000) > 100)
        assertEquals("one every two seconds, before the watch has joined", 0, late(66, 2000)); assertFalse(Lag().late(0, 5000))
    }
    @Test fun `a phone app restored from a backup never reuses an answered request`() {
        val b = barn(0); val c = Care(eng); val saved = Outbox("a").write(); c.work(b, listOf(Outbox("a", saved).add(Do.CLEAN, "", 0)), 0); val again = Outbox("a", saved).add(Do.FEED, Food.BRISKET.name, 30); c.work(b, listOf(again), 30)
        assertEquals(Answer.DONE, b.done[again.id]!!.second); assertTrue(b.pet!!.grub > 25f)
    }
    @Test fun `an answer waits for as long as the phone still asks`() {
        val b = barn(0); val c = Care(eng); val box = Outbox("a"); val a = box.add(Do.FEED, Food.BRISKET.name, 0); c.work(b, listOf(a), 1); c.work(b, box.waiting, 900); assertEquals(listOf(a to Answer.DONE), box.hear(Report.of(b, 5, 900))); c.work(b, box.waiting, 901); assertTrue(b.done.isEmpty())
    }
    @Test fun `focus and rides end up where the button said, however late or often it was tapped`() {
        val b = barn(0); val c = Care(eng); val p = b.pet!!; val go = p.zone.other; for (i in 1..2) c.work(b, listOf(Ask("r$i", Do.RIDE, go.name, 0)), 0); assertEquals(go, p.zone)
        c.work(b, listOf(Ask("f1", Do.FOCUS, "ON", 0)), 0); assertTrue(eng.clockedIn(p, 1)); c.work(b, listOf(Ask("f2", Do.FOCUS, "OFF", 10)), 60); assertFalse(eng.clockedIn(p, 60)); c.work(b, listOf(Ask("f3", Do.FOCUS, "ON", 60), Ask("f4", Do.FOCUS, "ON", 60)), 60); assertTrue(eng.clockedIn(p, 61))
    }
    @Test fun `a finished focus session counts, even when the next thing is asked for at once`() {
        for (from in 0L..4L) for (late in 0L..5L) for (next in listOf("FOCUS", "RIDE")) { val b = barn(0); val c = Care(eng); val p = b.pet!!; eng.tick(p, from); c.work(b, listOf(Ask("on", Do.FOCUS, "ON", from)), from); val then = p.clockInUntil + late; val was = p.clockIns
            c.work(b, listOf(if (next == "FOCUS") Ask("again", Do.FOCUS, "ON", then) else Ask("go", Do.RIDE, p.zone.other.name, then)), then); assertEquals("$from $late $next", was + 1, p.clockIns); eng.tick(p, then + 5); assertEquals("only once", was + 1, p.clockIns) }
    }
    @Test fun `the wrist is only told to do what the game hears`() {
        for (g in Games.entries) { val says = Pocket(Lang.EN).play(Outing.ARCADE, g.name); assertEquals(g.name, g.aimed, "phone" in says) }
        for (g in listOf(Games.CATCH, Games.ECHO, Games.BALANCE)) assertEquals("Crown and tilt steer", Pocket(Lang.EN).play(Outing.ARCADE, g.name)); assertEquals("Crown and tilt steer", Pocket(Lang.EN).play(Outing.ARCADE))
    }
    @Test fun `a stamp says where it came from`() { for (l in Lang.entries) assertNotEquals(Pocket(l).stamp(Passport("web", "fox", listOf("okapi"))), Pocket(l).stamp(Passport("phone", "bat", listOf("okapi")))) }
    @Test fun `hours of tapping cannot fill the link`() {
        val box = Outbox("a"); val food = box.add(Do.FEED, Food.BRISKET.name, 0); repeat(5000) { box.add(Do.PET, "", 0) }; assertEquals(100, box.waiting.size); assertTrue(food in box.waiting); assertTrue(box.write().length < 6000)
        val b = barn(0); for (i in 0 until 7000) b.done["a.0-$i"] = 0L to Answer.DONE; assertTrue(Report.of(b, 1, 0).write().length < 9000); assertTrue("a.0-6999" in Report.of(b, 1, 0).done)
    }
    @Test fun `workout totals stay on the watch`() { val b = barn(0); b.pet!!.workouts = 2; b.pet!!.workoutMin = 75; val r = Report.read(Report.of(b, 1, 0).write())!!; assertEquals(0, r.pet!!.workoutMin); assertEquals(0, r.pet!!.workouts); assertEquals(75, b.pet!!.workoutMin) }
    @Test fun `a hat goes to the pal it was picked for, even after a swap`() {
        val care = Care(eng); val b = barn(0); val before = b.pet!!.hat; val hat = Hat.entries.last { it != before }; val look = Look.entries.last { it != b.pet!!.look }; val box = Outbox("a")
        val lost = box.add(Do.HAT, "${hat.name}:BOBCAT", 0); box.add(Do.HAT, "${hat.name}:LACY", 0); box.add(Do.LOOK, "${look.name}:LACY", 0)
        care.apply(b, Ask("watch", Do.SWAP, "BAT:KID", 1), 1); val bat = Save.write(b.pet!!); val lacy = b.find(Species.LACY)!!; val last = lacy.last
        care.work(b, Outbox.read(box.write()), 1); assertEquals(bat, Save.write(b.pet!!)); assertEquals(hat, lacy.hat); assertEquals(look, lacy.look); assertEquals("a waiting pal does not get older", last, lacy.last); assertEquals(Answer.NOBODY, b.done[lost.id]!!.second)
        care.apply(b, Ask("me", Do.HAT, hat.name, 1), 1); assertEquals("without a name it is for the one that is out", hat, b.pet!!.hat)
    }
    @Test fun `growing up during a phone request is kept until it can be shown`() {
        for (look in listOf(Look.KID, Look.TEEN)) {
            fun pal() = eng.ready(Species.LACY, look, 0)
            val big = setOf(News.GREW, News.EVOLVED)
            val t = (1L..60_000L step 15).first { n -> eng.tick(pal(), n).any { it in big } }; val seen = eng.tick(pal(), t).filter { it in big }
            val b = Barn(pal()); val c = Care(eng); c.work(b, listOf(Ask("a", Do.PET, "", t), Ask("b", Do.HAT, "OWN:LACY", t), Ask("c", Do.CLEAN, "", t + 1)), t + 1)
            assertEquals(seen, b.news.filter { it in big }); assertEquals(seen, b.takeNews().filter { it in big }); assertTrue(b.news.isEmpty())
            for ((act, arg) in listOf(Do.PET to "", Do.HAT to "OWN:LACY", Do.LOOK to "OWN:LACY", Do.RIDE to "METRO:LACY")) { val one = Barn(pal()); c.work(one, listOf(Ask("x", act, arg, t)), t); assertEquals("$act", seen, one.news.filter { it in big }) }
            assertEquals("a focus session never hides it", seen.last(), News.top(seen + News.CLOCKED_OUT + News.EVENT))
            val gone = Barn(pal()); c.work(gone, listOf(Ask("a", Do.PET, "", t), Ask("b", Do.SWAP, "BAT:KID", t)), t); assertTrue("it is not told about somebody else", gone.news.isEmpty())
        }
    }
    @Test fun `what the wrist did during a long silence does not all land at once`() {
        val w = Wrist(); w.hear(Feel(7, 1, 0f, 0f, 0, 1f), 7); w.frame(.05f); w.hear(Feel(7, 3, 30f, 0f, 1, 1f), 7); assertEquals(30f, w.crown()); assertTrue(w.tapped())
        repeat(40) { w.frame(.05f) }; assertFalse(w.live); w.hear(Feel(7, 40, 500f, 0f, 3, 1f), 7); assertTrue(w.live)
        for (i in 41..60) w.hear(Feel(7, i.toLong(), 500f + i, 0f, 3 + i, 1f), 7); assertEquals("held up and then all at once", 0f, w.crown()); assertFalse(w.tapped()); repeat(6) { w.frame(.05f) }
        w.hear(Feel(7, 61, 570f, 0f, 64, 1f), 7); assertEquals(10f, w.crown()); assertTrue(w.tapped())
        repeat(40) { w.frame(.05f) }; w.hear(Feel(7, 70, 90f, 0f, 9, 1f, since = 5), 7); assertEquals(0f, w.crown()); repeat(6) { w.frame(.05f) }; w.hear(Feel(7, 71, 95f, 0f, 9, 1f, since = 5), 7); assertEquals(5f, w.crown())
        w.clear(); repeat(3) { w.frame(.05f) }; w.hear(Feel(8, 80, 12f, 0f, 1, 1f), 8); assertEquals("a watch that joins at once counts from the start", 12f, w.crown()); assertTrue(w.tapped())
        w.clear(); repeat(80) { w.frame(.05f) }; w.hear(Feel(9, 90, 400f, 0f, 9, 1f), 9); assertEquals("one that is late does not", 0f, w.crown()); assertFalse(w.tapped())
    }
    @Test fun `a ride or a focus session never lands on another pal`() {
        val c = Care(eng); val b = barn(0); val go = b.pet!!.zone.other.name; c.apply(b, Ask("w", Do.SWAP, "BAT:KID", 0), 0); val bat = Save.write(b.pet!!)
        assertEquals(Answer.NOBODY, c.apply(b, Ask("1", Do.RIDE, "$go:LACY", 0), 0)); assertEquals(Answer.NOBODY, c.apply(b, Ask("2", Do.FOCUS, "ON:LACY", 0), 0)); assertEquals(bat, Save.write(b.pet!!))
        val to = b.pet!!.zone.other; for (i in 3..4) assertEquals(Answer.DONE, c.apply(b, Ask("$i", Do.RIDE, "${to.name}:BAT", 0), 0)); assertEquals(to, b.pet!!.zone)
        for (i in 5..6) c.apply(b, Ask("$i", Do.FOCUS, "ON:BAT", 0), 0); assertTrue(eng.clockedIn(b.pet!!, 0)); c.apply(b, Ask("7", Do.FOCUS, "OFF:BAT", 0), 0); assertFalse(eng.clockedIn(b.pet!!, 0))
    }
    @Test fun `every answer has words that fit it`() { for (l in Lang.entries) { val p = Pocket(l); val w = Words(l); assertNotEquals(p.late, p.answer(Answer.NOBODY, w)); assertNotEquals(p.late, p.answer(Answer.UNKNOWN, w)); assertEquals(p.late, p.answer(Answer.STALE, w)) } }
    @Test fun `a focus session is over by the time the reminder comes`() {
        // The app is left at every minute of a session and just after it, whatever the pal's own five-minute steps are.
        for (at in 0L..14L) for (left in at..at + 34) {
            val p = eng.ready(Species.LACY, Look.KID, 0); eng.tick(p, at); eng.clockIn(p, at); val end = p.clockInUntil; if (News.CLOCKED_OUT in eng.tick(p, left)) { assertTrue(left >= end); assertTrue(eng.nextAlert(p, left)!! >= 30); continue }
            val rings = left + eng.nextAlert(p, left)!!; assertTrue("$at $left", rings > left && rings <= maxOf(end + Engine.STEP, left + 1)); assertTrue("$at $left", News.CLOCKED_OUT in eng.tick(p, rings))
        }
    }
}
