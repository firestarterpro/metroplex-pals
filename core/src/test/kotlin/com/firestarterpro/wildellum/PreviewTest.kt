package com.firestarterpro.wildellum

import org.junit.Test
import java.io.File
import kotlin.random.Random

/** Draws the art and the launcher icon to preview/, so it can be looked at without a watch. */
class PreviewTest {
    private val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
    /** Plain RGBA pixels; tools/previews.py turns them into PNG files. */
    private fun save(o: Px, f: File, scale: Int) {
        val out = ByteArray(8 + o.a.size * 4); var k = 0
        fun int(v: Int) { for (s in 24 downTo 0 step 8) out[k++] = (v shr s).toByte() }
        int(o.w * 65536 + o.h); int(scale)
        for (c in o.a) int((c shl 8) or (c ushr 24))
        f.parentFile.mkdirs(); f.writeBytes(out)
    }
    private fun pet(o: Px, c: Critters, k: Species, q: Pose, x: Int, y: Int, flipY: Boolean = false) = o.blit(c.draw(k, q), x - Brush.FX.toInt(), y - Brush.FY.toInt(), flipY = flipY)

    @Test fun sheets() {
        val n = Scenes.N; val c = Critters(); val pad = 4
        for ((part, ks) in Species.entries.chunked(5).withIndex()) {
            val o = Px(9 * n, 5 * 84); o.a.fill(rgb(0x8FB7C9)); for (y in 0 until o.h) for (x in 6 * n until 7 * n) o.p(x, y, rgb(0x2A2350))
            for ((row, k) in ks.withIndex()) {
                val poses = listOf(Pose(1f, stage = Stage.EGG, lookY = 1), Pose(1f, stage = Stage.BABY), Pose(1.2f, stage = Stage.KID, mood = Mood.HAPPY), Pose(1f, path = Path.RANCH_HAND), Pose(1.1f, path = Path.STREETWISE, zone = Zone.METRO, chew = true),
                    Pose(1.3f, path = Path.STREETWISE, zone = Zone.METRO, act = .5f), Pose(1.3f, path = Path.HYBRID, zone = Zone.METRO, dark = 1f), Pose(1.3f, stage = Stage.TEEN, act = .5f), Pose(1.31f, trick = .45f))
                for ((i, q) in poses.withIndex()) pet(o, c, k, q, i * n + 57, row * 84 + 78)
            }
            save(o, File(root, "preview/pets-${part + 1}.rgba"), 2)
        }
        val rows = (Species.entries.size + 4) / 5; val naps = Px(5 * n, rows * n); val games = Px(5 * (n + pad), rows * (n + pad))
        for ((i, k) in Species.entries.withIndex()) {
            val z = if (i % 2 == 0) Zone.RANCH else Zone.METRO; val h = if (Animals.of(k).game == Games.ECHO) 20f else 11f
            val o = Px(n, n); if (z == Zone.RANCH) Scenes.ranch(o, 1f, 23f, Weather.CLEAR) else Scenes.metro(o, 1f, 23f, Weather.CLEAR)
            if (k == Species.BAT) c.put(o, k, Pose(1f, Mood.SLEEP, dark = 1f), 56f, 31, flipY = true) else c.put(o, k, Pose(1f, Mood.SLEEP, dark = 1f), 56f, 97); Scenes.ring(o, .8f, .5f, .4f, .4f, z, .1f); naps.blit(o, i % 5 * n, i / 5 * n)
            val g = MiniGame.of(Pet(k, Stage.TEEN, zone = z), Random(5)); val m = Moves(); while (g.time < 9.3f) { g.bot(m); g.frame(.033f, m) }
            if (z == Zone.RANCH) Scenes.ranch(o, 1f, h, Weather.CLEAR) else Scenes.metro(o, 1f, h, Weather.CLEAR); g.draw(o, c, 1f); Scenes.ring(o, .8f, .5f, .4f, .4f, z, .1f); games.blit(o, i % 5 * (n + pad), i / 5 * (n + pad))
        }
        save(naps, File(root, "preview/naps.rgba"), 3); save(games, File(root, "preview/games.rgba"), 3)
        val scenes = Px(4 * (n + pad), 3 * (n + pad))
        fun put(i: Int, f: (Px) -> Unit) { val o = Px(n, n); f(o); Scenes.ring(o, .8f, .5f, .2f, .4f, if (i % 2 == 0) Zone.RANCH else Zone.METRO, .1f); scenes.blit(o, (i % 4) * (n + pad), (i / 4) * (n + pad)) }
        put(0) { Scenes.ranch(it, 1f, 12f, Weather.CLEAR); pet(it, c, Species.ARMADILLO, Pose(1f), 54, 97) }
        put(1) { Scenes.metro(it, 1f, 12f, Weather.CLEAR, truck = true); pet(it, c, Species.LONGHORN, Pose(1f, path = Path.STREETWISE), 56, 98) }
        put(2) { Scenes.ranch(it, 1f, 19.2f, Weather.CLEAR, creek = true); pet(it, c, Species.LONGHORN, Pose(1f, path = Path.RANCH_HAND), 56, 97) }
        put(3) { Scenes.metro(it, 1f, 22f, Weather.CLEAR, fair = true); pet(it, c, Species.BAT, Pose(1.1f, path = Path.HYBRID), 56, 96) }
        put(4) { Scenes.ranch(it, 7.05f, 15f, Weather.STORM); pet(it, c, Species.ARMADILLO, Pose(1f, mood = Mood.SAD), 54, 97); Scenes.mess(it, Zone.RANCH, 2, 1f) }
        put(5) { Scenes.metro(it, 1f, 15f, Weather.HEAT); pet(it, c, Species.ARMADILLO, Pose(1f, trick = 1f), 54, 97); Scenes.mess(it, Zone.METRO, 2, 1f) }
        put(6) { Scenes.transit(it, 1f, 10f, Weather.CLEAR, .1f, 30f); pet(it, c, Species.ARMADILLO, Pose(1f, stage = Stage.BABY), 56, 78) }
        put(7) { Scenes.transit(it, 1f, 21f, Weather.CLEAR, .9f, 200f); pet(it, c, Species.BAT, Pose(1f, stage = Stage.BABY), 56, 80) }
        put(8) { Scenes.ranch(it, 1f, 23f, Weather.CLEAR); pet(it, c, Species.LONGHORN, Pose(1f, mood = Mood.SLEEP), 56, 98); Scenes.zzz(it, 66, 60, 1f) }
        put(9) { Scenes.metro(it, 1f, 9f, Weather.CLEAR); pet(it, c, Species.ARMADILLO, Pose(1f, mood = Mood.FOCUS, lookX = 1, path = Path.HYBRID), 48, 97); Scenes.sofa(it, Zone.METRO, 1f) }
        put(10) { it.a.fill(rgb(0x1A2238)); for ((i, v) in Food.entries.withIndex()) it.blit(Icons.food[v]!!, 28 + (i % 4) * 15, 30 + (i / 4) * 16); val ic = listOf(Icons.play, Icons.train, Icons.clean, Icons.sleep, Icons.manners, Icons.health, Icons.focus, Icons.stats); for ((i, v) in ic.withIndex()) it.blit(v, 28 + (i % 4) * 15, 62 + (i / 4) * 16) }
        put(11) { Scenes.ranch(it, 1f, 6.6f, Weather.CLEAR); pet(it, c, Species.BAT, Pose(1.5f, mood = Mood.SLEEP), 56, 98); it.blit(Icons.gear, 50, 20); it.blit(Icons.bell, 36, 20) }
        save(scenes, File(root, "preview/scenes.rgba"), 3)
        val icon = Px(48, 48); val big = Px(n, n); Scenes.ranch(big, 1f, 17.6f, Weather.CLEAR); for (y in 0 until 48) for (x in 0 until 48) icon.p(x, y, big.g(x + 58, y + 52))
        icon.blit(c.draw(Species.ARMADILLO, Pose(1f, stage = Stage.KID)), 21 - Brush.FX.toInt(), 40 - Brush.FY.toInt())
        for (y in 0 until 48) for (x in 0 until 48) { val dx = x - 23.5f; val dy = y - 23.5f; if (dx * dx + dy * dy > 24f * 24f) icon.p(x, y, 0) }
        save(icon, File(root, "preview/ic_launcher.rgba"), 4)
    }

    /** The PC's own picture reader, found by name because Android has no such class. */
    private fun picture(name: String): Px {
        val b = Class.forName("javax.imageio.ImageIO").getMethod("read", File::class.java).invoke(null, File(root, "app/src/main/res/drawable-nodpi/$name.png")); val i = Int::class.java
        val w = b.javaClass.getMethod("getWidth").invoke(b) as Int; val h = b.javaClass.getMethod("getHeight").invoke(b) as Int
        return cut(b.javaClass.getMethod("getRGB", i, i, i, i, IntArray::class.java, i, i).invoke(b, 0, 0, w, h, null, 0, w) as IntArray, w, h)
    }
    /** Every hat on every pal, in rows of one pal, then a few at other ages. */
    @Test fun hats() {
        val c = Critters(); val worn = Hat.entries.filter { it.res.isNotEmpty() }; val art = worn.associateWith { picture(it.res) }
        for ((part, ks) in Species.entries.chunked(5).withIndex()) {
            val o = Px(worn.size * 80, ks.size * 84); o.a.fill(rgb(0x8FB7C9))
            for ((row, k) in ks.withIndex()) for ((i, h) in worn.withIndex()) pet(o, c, k, Pose(1f, stage = if (i % 6 == 5) Stage.BABY else if (i % 6 == 4) Stage.KID else Stage.ADULT, hat = art[h], fit = h), i * 80 + 36, row * 84 + 78)
            save(o, File(root, "preview/hats-${part + 1}.rgba"), 1)
        }
    }

    /** Every pal at full speed, then one boost from wind-up to skid. */
    @Test fun speed() {
        val n = Scenes.N; val c = Critters(); val o = Px(5 * n, 4 * n)
        fun shot(k: Species, z: Zone, d: Dash, h: Heart, t: Float): Px { val s = Px(n, n)
            if (z == Zone.RANCH) Scenes.ranch(s, t, 11f, Weather.CLEAR) else Scenes.metro(s, t, 11f, Weather.CLEAR); val off = d.act == Act.GONE; val x = 56 + d.x; Speed.world(s, d.blur, t * 280)
            if (d.whirl) Speed.kick(s, x, 94f, t, if (d.act == Act.RUN) d.power.coerceAtMost(1f) else 1f, rgb(0xE8D3A2), off || d.effort == Effort.PEAK && d.act == Act.RUN); if (off) { Speed.cloud(s, 46f, 94f, d.at, rgb(0xE8D3A2)); Speed.ribbons(s, x, 66f, listOf(Scenes.HYPE, Scenes.RAIL, rgb(0x35E0D0))) }
            c.put(s, k, Pose(h.step, path = Path.RANCH_HAND, run = true, rush = d.rush, spin = if (d.whirl) d.spin else -1f), x, 94, shadow = 94, ghosts = if (off) 4 else if (d.act == Act.RUN && d.fast) d.effort.ordinal else 0, gap = if (off) 15 else 8)
            Scenes.ring(s, .8f, .5f, .4f, .4f, z, .1f); Speed.bar(s, d, t); return s }
        for ((i, k) in Species.entries.withIndex()) { val d = Dash(); val h = Heart(); val bpm = 104 + i % 5 * 14; repeat(150 + i * 3) { h.hear(bpm); h.frame(.033f); d.frame(.033f, h) }; o.blit(shot(k, if (i < 5) Zone.RANCH else Zone.METRO, d, h, 5f + i * .13f), i % 5 * n, i / 5 * n) }
        val d = Dash(); val h = Heart(); var t = 0f; var shown = 0; val want = listOf(Act.RUN to .5f, Act.WIND to .2f, Act.WIND to 1.1f, Act.GONE to .25f, Act.GONE to .4f, Act.GONE to .7f, Act.GONE to .85f, Act.BACK to .15f, Act.BACK to .5f, Act.BACK to .8f)
        while (shown < 10 && t < 200) { h.hear(112); d.steps(.08f); h.frame(.033f); d.frame(.033f, h); t += .033f; val (a, at) = want[shown]; if (d.act == a && (if (a == Act.RUN) d.near else d.at >= at)) { o.blit(shot(Species.LACY, Zone.RANCH, d, h, t), shown % 5 * n, (2 + shown / 5) * n); shown++ } }
        save(o, File(root, "preview/speed.rgba"), 3)
    }
}
