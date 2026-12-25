package com.firestarterpro.metroplexpals

enum class Lang(val label: String) { TX("Texas"), EN("English"), ES("Español") }

/** Every word on screen. Texas mode changes with the zone; English and Spanish stay put. */
class Words(val lang: Lang) {
    private fun w(zone: Zone, ranch: String, metro: String, en: String, es: String) = when (lang) {
        Lang.TX -> if (zone == Zone.RANCH) ranch else metro
        Lang.EN -> en
        Lang.ES -> es
    }
    private fun s(tx: String, en: String, es: String) = when (lang) { Lang.TX -> tx; Lang.EN -> en; Lang.ES -> es }

    fun feed(z: Zone) = w(z, "Grub", "Fuel Up", "Feed", "Alimentar")
    fun play(z: Zone) = w(z, "Trail Time", "Link Up", "Play", "Jugar")
    fun clean(z: Zone) = w(z, "Dust Off", "Tidy", "Clean", "Limpiar")
    fun sleep(z: Zone) = w(z, "Bed Down", "Recharge", "Sleep", "Dormir")
    fun wake() = s("Rise & Shine", "Wake up", "Despertar")
    fun discipline(z: Zone) = w(z, "Call Down", "Mute Pings", "Discipline", "Corregir")
    fun health(z: Zone) = w(z, "Vet Check", "Check-In", "Health", "Salud")
    fun focus(z: Zone) = w(z, "Chores", "Clock In", "Focus", "Enfoque")
    fun ride(to: Zone) = if (to == Zone.METRO) s("Head to Metro", "Go to Metro", "Ir al Metro") else s("Head to Ranch", "Go to Ranch", "Ir al Rancho")
    fun grubBar() = s("Grub", "Food", "Comida")
    fun hypeBar() = s("Hype", "Fun", "Ánimo")
    fun restBar() = s("Rest", "Rest", "Descanso")
    fun stats() = s("How ya doin'", "Status", "Estado")
    fun settings() = s("Fixin's", "Settings", "Ajustes")
    fun zone(z: Zone) = if (z == Zone.RANCH) s("Ranch", "Ranch", "Rancho") else s("Metro", "Metro", "Metro")
    fun hollers(on: Boolean) = s("Hollers", "Alerts", "Avisos") + if (on) " ✓" else " –"
    fun stepsBonus(on: Boolean) = s("Trail Miles", "Step bonus", "Pasos") + if (on) " ✓" else " –"
    fun buzz(on: Boolean) = s("Buzz", "Vibration", "Vibración") + if (on) " ✓" else " –"
    fun sound(on: Boolean) = s("Racket", "Sound", "Sonido") + if (on) " ✓" else " –"
    fun swap() = s("Swap Pals", "Swap Pals", "Cambiar")
    fun pickPal() = s("Who's up?", "Pick a pal", "¿Quién sigue?")
    fun wont() = s("That's kinfolk!", "Not eating that!", "¡Es mi primo!")
    fun loved() = s("Now that's good eatin'", "My favorite!", "¡Mi favorito!")
    fun retire() = s("Retire to Ranch", "Retire", "Retirar")
    fun startOver() = s("Start over", "Start over", "Empezar de nuevo")
    fun sure() = s("You sure? Tap", "Sure? Tap", "¿Seguro? Toca")

    fun of(x: Say) = s(x.tx, x.en, x.es)
    fun species(k: Species) = of(Animals.of(k).name)
    fun knack(k: Species) = of(Animals.of(k).knack)
    fun grown(p: Pet) = of(Animals.of(p.species).grown(p.path))
    fun stage(p: Pet) = when (p.stage) {
        Stage.EGG -> s("Egg", "Egg", "Huevo"); Stage.BABY -> s("Lil' Bit", "Baby", "Bebé"); Stage.KID -> s("Youngin'", "Kid", "Pequeño"); Stage.TEEN -> s("Teenager", "Teen", "Joven")
        Stage.ADULT -> grown(p)
    }
    fun path(p: Path) = when (p) {
        Path.RANCH_HAND -> s("Ranch Hand", "Country", "Vaquero"); Path.STREETWISE -> s("Streetwise", "City", "Urbano")
        Path.HYBRID -> s("Metroplex Hybrid", "Dual-Life", "Híbrido"); Path.NONE -> s("Grown", "Adult", "Adulto")
    }
    fun food(f: Food) = when (f) {
        Food.BREAKFAST_TACO -> s("Breakfast Taco", "Breakfast Taco", "Taco de Desayuno"); Food.KOLACHE -> "Kolache"
        Food.BRISKET -> s("Brisket Bite", "Brisket", "Brisket"); Food.SWEET_TEA -> s("Sweet Tea", "Sweet Tea", "Té Dulce")
        Food.TRUCK_TACO -> s("Truck Taco", "Street Taco", "Taco Callejero"); Food.RAMEN -> "Ramen"
        Food.CORNER_SNACK -> s("Corner Snack", "Snack", "Botana"); Food.COFFEE -> s("Coffee", "Coffee", "Café")
    }
    fun event(e: Event) = when (e) {
        Event.NONE -> ""
        Event.MUD -> s("Mud everywhere!", "Muddy!", "¡Lodo!"); Event.TUMBLEWEED -> s("Tumbleweed!", "Tumbleweed!", "¡Rodadora!")
        Event.CREEK -> s("Creek's up!", "Creek day!", "¡Al arroyo!"); Event.CHORES -> s("Chores need doin'", "Chore time", "Hay tareas")
        Event.FOOD_TRUCK -> s("Food truck's here!", "Food truck!", "¡Food truck!"); Event.DELAY -> s("Train's runnin' late", "Train delay", "Tren retrasado")
        Event.FAIR -> s("Street fair!", "Street fair!", "¡Feria!"); Event.PINGS -> s("Too many pings", "Too many pings", "Muchos avisos")
    }
    fun need(n: Need, z: Zone) = when (n) {
        Need.NONE -> ""
        Need.GRUB -> w(z, "Hungry as all get-out", "Runnin' on empty", "I'm hungry", "Tengo hambre")
        Need.HYPE -> w(z, "Bored stiff", "Dead out here", "I'm bored", "Me aburro")
        Need.REST -> w(z, "Plumb tuckered", "Battery low", "I'm tired", "Tengo sueño")
        Need.MESS -> w(z, "It's a pigsty", "Street's a mess", "Clean up please", "Está sucio")
        Need.SICK -> w(z, "Feelin' puny", "Need a check-in", "I feel sick", "Me siento mal")
        Need.MANNERS -> w(z, "Actin' a fool", "Showin' out", "Acting up", "Se porta mal")
        Need.OVERSTIM -> s("Mute them pings", "Too much noise", "Mucho ruido")
    }
    fun pickEgg() = s("Pick your egg", "Pick an egg", "Elige un huevo")
    fun rubEgg() = s("Tap to warm it", "Tap to warm it", "Toca para calentar")
    fun hatched() = s("Well, howdy!", "It hatched!", "¡Nació!")
    fun grew() = s("Gettin' big!", "It grew!", "¡Creció!")
    fun clockedOut() = s("Clocked out! Nice.", "Focus done!", "¡Listo!")
    fun full() = s("Full as a tick", "I'm full", "Estoy lleno")
    fun noNeed() = s("Hey! I was bein' good", "I was good!", "¡Me porté bien!")
    fun thanks() = s("Much obliged", "Thanks!", "¡Gracias!")
    fun healthy() = s("Fit as a fiddle", "All healthy", "Todo bien")
    fun tidy() = s("Already spotless", "Already clean", "Ya está limpio")
    fun crownHint() = s("Turn crown for menu", "Turn crown for menu", "Gira la corona")
    fun rideHint() = s("Crown drives the train", "Turn crown to drive", "Gira para avanzar")
    fun gameHint(g: Games) = when (g) {
        Games.CATCH -> s("Tilt or crown to dodge", "Tilt or crown to dodge", "Inclina o gira")
        Games.ECHO -> s("Catch moths by echo", "Catch moths by echo", "Atrapa polillas")
        Games.RUN -> s("Tap to jump", "Tap to jump", "Toca para saltar")
        Games.SONG -> s("Listen, then repeat", "Listen, then repeat", "Escucha y repite")
        Games.POUNCE -> s("Tap 'em, not the skunk", "Tap it, not the skunk", "Toca, menos al zorrillo")
        Games.BALANCE -> s("Tilt to stay on", "Tilt to stay on", "Inclina, no caigas")
        Games.FREEZE -> s("Crown to creep. Hawk? Freeze!", "Crown to creep. Hawk? Freeze!", "Gira. ¿Halcón? ¡Quieto!")
    }
    fun score(n: Int) = s("$n caught!", "Score $n", "$n puntos")
    fun newBest(n: Int) = s("New best! $n", "New best! $n", "¡Récord! $n")
    fun best(n: Int) = s("Best $n", "Best $n", "Récord $n")
    fun ready() = s("Ready...", "Ready...", "Listo...")
    fun go() = s("GO!", "GO!", "¡YA!")
    fun arrived(z: Zone) = s("Made it to the ${if (z == Zone.RANCH) "ranch" else "metro"}", "Welcome to ${zone(z)}", "Llegaste: ${zone(z)}")
    fun minutes(n: Int) = "$n min"
    fun day(n: Long) = s("Day $n", "Day $n", "Día $n")
    fun raised(misses: Int) = if (misses <= 2) s("Raised right", "Great care", "Bien criado") else if (misses <= 6) s("A lil' rowdy", "Okay care", "Algo travieso") else s("Wild child", "Needs care", "Muy travieso")
}
