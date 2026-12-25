package com.firestarterpro.metroplexpals

/** How a wild animal takes to company. */
enum class Temper { SHY, BOLD, LOUD, BALL, CURIOUS, STILL }
enum class Spot { GROUND, WATER, BRANCH, TRUNK, AIR }

/** One place on the trail map. */
class Place(val id: String, val name: String, val realm: String, val level: String)

/** A wild animal. The words are the website's, and every fact there has been checked twice. The four old friends from home say no facts, because none have been checked for them. */
class Wild(val id: String, val name: String, val sci: String, val place: String, val size: Int, val temper: Temper, val spot: Spot, val act: String, val fact: String, val more: List<String>, val cite: String) {
    /** How far off it minds you, in art pixels. */
    val minds get() = (when (size) { 2 -> 96f; 1 -> 78f; else -> 52f }) * when (temper) { Temper.BOLD, Temper.LOUD -> .9f; Temper.STILL -> .5f; Temper.CURIOUS -> .7f; else -> 1f }

    companion object {
        private val lines by lazy { Wild::class.java.getResourceAsStream("/wild/wild.tsv")!!.bufferedReader().readLines().map { it.split("\t") } }
        val places by lazy { lines.filter { it[0] == "#" }.map { Place(it[1], it[2], it[3], it[4]) } }
        private val home = listOf(Wild("rabbit", "Rabbit", "", "", 1, Temper.SHY, Spot.GROUND, "any", "", emptyList(), ""), Wild("deer", "Deer", "", "", 2, Temper.SHY, Spot.GROUND, "any", "", emptyList(), ""),
            Wild("owl", "Great horned owl", "", "", 1, Temper.STILL, Spot.BRANCH, "any", "", emptyList(), ""), Wild("fox", "Red fox", "", "", 1, Temper.CURIOUS, Spot.GROUND, "any", "", emptyList(), ""))
        val all by lazy { home + lines.filter { it[0] != "#" }.map { Wild(it[0], it[1], it[2], it[3], when (it[4]) { "big" -> 2; "mid" -> 1; else -> 0 }, Temper.valueOf(it[5].uppercase()), Spot.valueOf(it[6].uppercase()), it[7], it[8], it[9].split("|").filter { m -> m.isNotEmpty() }, it[10]) } }
        private val by by lazy { all.associateBy { it.id } }
        fun of(id: String) = by[id]
        fun at(place: String) = all.filter { it.place == place }
        /** Pictures of the animals: name, cell size, feet and frames. The PNG files sit beside it. */
        val strips by lazy { Strip.read(Wild::class.java.getResourceAsStream("/wild/strips.txt")!!.bufferedReader().readText()) }
        fun picture(id: String): java.io.InputStream? = if (id in strips) Wild::class.java.getResourceAsStream("/wild/$id.png") else null
    }
}

/** The field book. 1 glimpsed, 2 studied, 3 known well, which also means it has moved to the ranch. */
class Book(text: String? = null) {
    private val at = LinkedHashMap<String, Int>()
    init { for (e in text.orEmpty().split(",")) { val n = e.substringAfter(':', "").toIntOrNull() ?: continue; if (Wild.of(e.substringBefore(':')) != null) at[e.substringBefore(':')] = n.coerceIn(1, 3) } }
    fun stage(id: String) = at[id] ?: 0
    /** Never goes back a stage. True when this is news. */
    fun note(id: String, stage: Int): Boolean { if (Wild.of(id) == null || stage <= stage(id)) return false; at.remove(id); at[id] = stage; return true }
    val friends get() = at.filter { it.value >= 3 }.keys.toList()
    fun count(stage: Int) = at.values.count { it >= stage }
    fun write() = at.entries.joinToString(",") { "${it.key}:${it.value}" }
}
