package com.firestarterpro.wildellum

/** Everything the player can set by hand. Saves use these names, so rename nothing. No Android here. */

/** Something for a pal's head. `wide` is how far it reaches past the head, `sink` how far it comes down over it, both in art pixels. `turn` is for art that faces left. */
enum class Hat(val title: Say, val res: String, val wide: Float = 5f, val sink: Float = 2f, val turn: Boolean = false) {
    OWN(Say("Own style", "Own style", "Su estilo"), ""),
    SEASON(Say("Whatever's in season", "Follows the season", "Según la temporada"), ""),
    CAP(Say("Ball Cap", "Ball Cap", "Gorra"), "acc_baseball_cap", 6f, 2.5f, true),
    BEANIE(Say("Beanie", "Beanie", "Gorro"), "acc_knit_beanie", 3f, 3f),
    EXPLORER(Say("Trail Hat", "Explorer Hat", "Sombrero de Explorador"), "acc_explorer_hat", 8f, 5f),
    SOMBRERO(Say("Sombrero", "Sombrero", "Sombrero"), "acc_cinco_sombrero", 11f, 2.5f),
    CHEF(Say("Pitmaster Hat", "Chef Hat", "Gorro de Chef"), "acc_fathersday_chef_hat", 4f, 2f),
    GRAD(Say("Grad Cap", "Grad Cap", "Birrete"), "acc_grad_cap", 7f, 2.5f),
    HELMET(Say("Football Helmet", "Football Helmet", "Casco"), "acc_gameday_helmet", 6f, 5f),
    PHONES(Say("Headphones", "Headphones", "Audífonos"), "acc_neon_headphones", 9f, 11f),
    DAISY(Say("Daisy Crown", "Daisy Crown", "Corona de Margaritas"), "acc_daisy_crown", 5f, 5f),
    BOW(Say("Big Ol' Bow", "Bow", "Moño"), "acc_mothersday_rose_bow", 2f, 3f),
    PARTY(Say("Party Hat", "Party Hat", "Gorro de Fiesta"), "acc_nye_party_hat", 2f, 2.5f),
    HEARTS(Say("Heart Band", "Heart Band", "Diadema de Corazones"), "acc_vday_heart_headband", 2f, 5f),
    CLOVER(Say("Lucky Hat", "Lucky Hat", "Sombrero de la Suerte"), "acc_stpats_leprechaun_hat", 6f, 2f),
    BUNNY(Say("Bunny Ears", "Bunny Ears", "Orejas de Conejo"), "acc_easter_bunny_ears", 2f, 5f),
    WITCH(Say("Witch Hat", "Witch Hat", "Sombrero de Bruja"), "acc_halloween_witch_hat", 8f, 2f),
    HARVEST(Say("Harvest Hat", "Harvest Hat", "Sombrero de Otoño"), "acc_thanksgiving_pilgrim_hat", 6f, 2f),
    SANTA(Say("Santa Hat", "Santa Hat", "Gorro Navideño"), "acc_winter_santa_hat", 5f, 3f)
}

/** The holiday seasons. `spans` are month * 100 + day, both ends included. The watch works them out by itself, offline. */
enum class Season(val title: Say, val art: String, val icon: String, val hat: Hat, vararg val spans: IntRange) {
    NEW_YEAR(Say("New Year's", "New Year's", "Año Nuevo"), "backdrop_nye_midnight", "icon_nye_party_popper", Hat.PARTY, 1226..1231, 101..105),
    GAME_DAY(Say("Game Day", "Game Day", "Día de Juego"), "backdrop_gameday_stadium", "icon_gameday_football", Hat.HELMET, 106..131),
    VALENTINES(Say("Valentine's", "Valentine's", "San Valentín"), "backdrop_valentines_patio", "icon_vday_red_rose", Hat.HEARTS, 201..214),
    SPRING(Say("Spring", "Spring", "Primavera"), "backdrop_spring_blossom", "icon_easter_egg_basket", Hat.BUNNY, 215..420, 507..621),
    CINCO(Say("Cinco de Mayo", "Cinco de Mayo", "Cinco de Mayo"), "backdrop_cinco_plaza", "icon_cinco_pinata", Hat.SOMBRERO, 421..506),
    SUMMER(Say("4th of July", "4th of July", "4 de Julio"), "backdrop_summer_fireworks", "icon_july4_firework", Hat.CAP, 622..725),
    HALLOWEEN(Say("Halloween & Harvest", "Halloween & Harvest", "Halloween y Cosecha"), "backdrop_halloween_lane", "icon_halloween_jackolantern", Hat.WITCH, 911..1127),
    WINTER(Say("Winter Holidays", "Winter Holidays", "Fiestas de Invierno"), "backdrop_winter_wonderland", "icon_winter_gift_box", Hat.SANTA, 1128..1225);

    companion object {
        /** Adds a season to the ones already announced. Null when it was. Spring comes back after Cinco de Mayo, so the last one alone is not enough. */
        fun tell(told: String, key: String): String? = told.split(",").filter { it.isNotEmpty() }.let { if (key in it) null else (it.takeLast(11) + key).joinToString(",") }
        fun on(md: Int): Season? = entries.firstOrNull { s -> s.spans.any { md in it } }
        /** The day the next season begins, looking past `md`. January 1 only carries New Year's on, so it does not count. */
        fun nextStart(md: Int): Int = entries.flatMap { s -> s.spans.map { it.first } }.filter { it != 101 }.sorted().let { days -> days.firstOrNull { it > md } ?: days.first() }
        /** One name per season and year, so each is announced once. */
        fun key(md: Int, year: Int): String? = on(md)?.let { "$it-${if (md <= 105) year - 1 else year}" }
    }
}

enum class Show { EVENINGS, ALL_DAY, OFF, ALWAYS }

/** When holiday art is shown: in the metro during its season, never, or one favorite everywhere for good. */
data class Scenery(val show: Show = Show.EVENINGS, val always: Season? = null) {
    fun season(md: Int, hour: Float, zone: Zone): Season? = when (show) {
        Show.OFF -> null
        Show.ALWAYS -> always
        Show.ALL_DAY -> if (zone == Zone.METRO) Season.on(md) else null
        Show.EVENINGS -> if (zone == Zone.METRO && (hour >= 18 || hour < 6)) Season.on(md) else null
    }
    /** What to show behind the list while choosing. */
    fun sample(md: Int): Season? = when (show) { Show.OFF -> null; Show.ALWAYS -> always; else -> Season.on(md) }
    val code get() = if (show == Show.ALWAYS) "ALWAYS:$always" else show.name

    companion object {
        val all = listOf(Scenery(Show.EVENINGS), Scenery(Show.ALL_DAY), Scenery(Show.OFF)) + Season.entries.map { Scenery(Show.ALWAYS, it) }
        fun read(s: String?): Scenery = all.firstOrNull { it.code == s } ?: Scenery()
    }
}

/** An age and style to start with, or to dress up as. OWN means the real one, and an egg for a new pal. */
enum class Look(val stage: Stage?, val path: Path = Path.NONE) {
    OWN(null), BABY(Stage.BABY), KID(Stage.KID), TEEN(Stage.TEEN), COUNTRY(Stage.ADULT, Path.RANCH_HAND), CITY(Stage.ADULT, Path.STREETWISE), DUAL(Stage.ADULT, Path.HYBRID);
    companion object {
        /** The start that comes closest to a pal as it is now. */
        fun like(p: Pet) = entries.firstOrNull { it.stage == p.stage && it.path == p.path } ?: entries.firstOrNull { it.stage == p.stage } ?: OWN
    }
}

/** The light in both homes. Only how it looks: pals still sleep by the real clock. */
enum class Light(val hour: Float?) { REAL(null), DAY(12f), NIGHT(23f) }
