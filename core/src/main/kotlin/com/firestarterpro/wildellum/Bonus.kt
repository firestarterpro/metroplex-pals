package com.firestarterpro.wildellum

/**
 * The power-ups. All of them are open from the start, any pal can use any of them at any time, and none can hurt a pal or take anything away.
 * The first twelve belong to one pal each, and so to one save slot. Messages use these names, so rename nothing and add new ones at the end.
 * `grub`, `hype` and `rest` are what it is good for. `tidy` cleans up, and `hurry` helps the train along. What it looks like is in [Stunt].
 */
enum class Bonus(val own: Species?, val secs: Float, val res: String, val title: Say, val how: Say, val grub: Int = 0, val hype: Int = 10, val rest: Int = 0, val tidy: Boolean = false, val hurry: Int = 0) {
    PINBALL(Species.ARMADILLO, 20f, "icon_beach_ball", Say("Pinball Shell", "Pinball Shell", "Pinball"), Say("Tap to launch it", "Tap to launch it", "Toca para lanzar"), tidy = true, hurry = 10),
    MAGNET(Species.LONGHORN, 25f, "icon_gameday_wings", Say("Horn Magnet", "Horn Magnet", "Imán de Cuernos"), Say("Tilt. Snacks come runnin'", "Tilt. Snacks come to you", "Inclina y atrae todo")),
    SONAR(Species.BAT, 30f, "icon_nye_disco_ball", Say("Sonar Disco", "Sonar Disco", "Disco Sonar"), Say("Tap to the beat", "Tap to the beat", "Toca al ritmo")),
    SKIDMARK(Species.ROADRUNNER, 15f, "icon_step_bonus_shoe", Say("Skidmark Warp", "Skidmark Warp", "Turbo Total"), Say("Tap for more speed", "Tap for more speed", "Toca para acelerar"), hurry = 25),
    SLIDE(Species.SLIDER, 25f, "icon_cinco_lime_drink", Say("Hydro-Slide", "Hydro-Slide", "Tobogán"), Say("Tilt to surf, tap to splash", "Tilt to surf, tap to splash", "Inclina y surfea"), tidy = true),
    STAMPEDE(Species.MUSTANG, 20f, "icon_july4_firework", Say("Stampede Echo", "Stampede Echo", "Estampida"), Say("Your echoes catch it all", "Your echoes catch it all", "Tus ecos atrapan todo")),
    CONFETTI(Species.LIZARD, 15f, "icon_nye_party_popper", Say("Neon Confetti Squirt", "Neon Confetti Squirt", "Chorro de Confeti"), Say("Tap to squirt again", "Tap to squirt again", "Toca para otro chorro"), tidy = true),
    HERD(Species.LACY, 20f, "icon_taco", Say("Herd the Snacks", "Herd the Snacks", "Arrea Botanas"), Say("Tap to chomp the pile", "Tap to chomp the pile", "Toca para comer")),
    PRISM(Species.BUNTING, 25f, "icon_easter_egg_basket", Say("Prism Molt", "Prism Molt", "Plumas Prisma"), Say("Tilt to catch feathers", "Tilt to catch feathers", "Inclina, atrapa plumas"), rest = 10),
    ROOFTOP(Species.BOBCAT, 25f, "icon_paw_print", Say("Roof-Hopper", "Roof-Hopper", "Salta Techos"), Say("Tap to jump sky high", "Tap to jump sky high", "Toca para saltar alto"), hurry = 10),
    HEIST(Species.FOX, 25f, "acc_explorer_hat", Say("Hat Heist", "Hat Heist", "Robo de Sombrero"), Say("Tap to steal another", "Tap to steal another", "Toca y roba otro")),
    ANTENNA(Species.JACKALOPE, 30f, "icon_vibration_watch", Say("Antler Antenna", "Antler Antenna", "Antena de Astas"), Say("Turn or tilt to tune in", "Turn or tilt to tune in", "Gira para sintonizar")),
    // Around Dallas and Texas.
    SOUNDCHECK(null, 30f, "icon_music_note", Say("Deep Ellum Soundcheck", "Deep Ellum Soundcheck", "Prueba de Sonido"), Say("Tap to swap the band", "Tap to change instrument", "Toca: otro instrumento")),
    TURBORAIL(null, 12f, "icon_commuter_train", Say("Turbo Rail", "Turbo Rail", "Tren Turbo"), Say("No more late trains", "No more late trains", "Adiós a los retrasos"), hurry = 40),
    PEGASUS(null, 25f, "icon_july4_rocket_pop", Say("Pegasus Lift", "Pegasus Lift", "Vuelo de Pegaso"), Say("Tilt to fly", "Tilt to fly", "Inclina para volar"), hurry = 10),
    FAIRTILT(null, 25f, "icon_cinco_pinata", Say("State Fair Tilt", "State Fair Tilt", "Feria Loca"), Say("Tilt the whole world", "Tilt the whole world", "Inclina el mundo")),
    BLUEBONNET(null, 25f, "icon_mothersday_bouquet", Say("Bluebonnet Bloom", "Bluebonnet Bloom", "Flores Saltarinas"), Say("Tap for a big bounce", "Tap for a big bounce", "Toca para rebotar"), tidy = true),
    RIVER(null, 30f, "icon_summer_watermelon", Say("Trinity Float", "Trinity Float", "Río Tranquilo"), Say("Tilt to paddle", "Tilt to paddle", "Inclina para remar"), rest = 15),
    // Wild ones.
    ORBIT(null, 25f, "icon_nye_midnight_clock", Say("Bezel Orbit", "Bezel Orbit", "Órbita"), Say("Turn to run, tap to hop", "Turn to run, tap to hop", "Gira y toca para saltar")),
    MACRO(null, 20f, "icon_gameday_trophy", Say("Great Big Pal", "Giant Pal", "Mascota Gigante"), Say("Tap to stomp", "Tap to stomp", "Toca para pisar fuerte"), tidy = true),
    HATTOWER(null, 25f, "acc_cinco_sombrero", Say("Hat Tower", "Hat Tower", "Torre de Sombreros"), Say("Tap for one more hat", "Tap for one more hat", "Toca: otro sombrero")),
    MIDNIGHT(null, 30f, "icon_sleep_moon", Say("Midnight Flip", "Midnight Flip", "Cambio de Hora"), Say("Tilt to catch the lights", "Tilt to catch the lights", "Inclina, atrapa luces")),
    UPSIDEDOWN(null, 20f, "icon_cinco_maracas", Say("Bouncy Upside-Down", "Bouncy Upside-Down", "Mundo al Revés"), Say("Tap to bounce", "Tap to bounce", "Toca para rebotar")),
    DOWNPOUR(null, 15f, "icon_ramen", Say("Taco Downpour", "Taco Downpour", "Lluvia de Tacos"), Say("Just eat!", "Just eat!", "¡A comer!"), grub = 15),
    KAZOO(null, 25f, "icon_megaphone", Say("Chiptune Kazoo", "Chiptune Kazoo", "Kazoo Loco"), Say("Tilt bends it, tap honks", "Tilt bends it, tap honks", "Inclina y toca")),
    SNOOZE(null, 30f, "icon_wakeup_sun", Say("Snooze Bubble", "Snooze Bubble", "Burbuja de Siesta"), Say("Tap to pop it", "Tap to pop it", "Toca para reventarla"), hype = 0, rest = 20),
    // These use the watch and the phone together when both are open.
    CATAPULT(null, 12f, "icon_gameday_football", Say("Pocket Catapult", "Pocket Catapult", "Catapulta"), Say("Up, up and over!", "Up, up and over!", "¡A volar!"), rest = 10),
    HATTOSS(null, 16f, "acc_baseball_cap", Say("Hat Toss", "Hat Toss", "Lanza Sombrero"), Say("Off it goes...", "Off it goes...", "Allá va...")),
    SHADOW(null, 25f, "icon_halloween_jackolantern", Say("Split Shadow", "Split Shadow", "Sombra Doble"), Say("Two pals, two snacks", "Two pals, two snacks", "Doble mascota, doble botana"));

    val pair get() = this == CATAPULT || this == HATTOSS || this == SHADOW
    companion object {
        /** The bonus that belongs to a pal and its save slot. */
        fun of(k: Species) = entries.first { it.own == k }
        fun named(s: String) = entries.find { it.name == s }
        /** The pal's own first, then the rest. */
        fun list(k: Species) = of(k).let { listOf(it) + (entries - it) }
    }
}
