package com.firestarterpro.wildellum

enum class Lang(val label: String) { TX("Texas"), EN("English"), ES("Español") }

/** Every word on screen. Texas mode changes with the zone; English and Spanish stay put. */
class Words(val lang: Lang, val phone: Boolean = false) {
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
    fun bonuses() = s("Power-ups", "Power-ups", "Superpoderes"); fun ownBonus() = s("Its very own", "Its very own", "El suyo"); fun slotOf(k: Species) = "${slot(k).substringBefore('/')} · ${species(k)}"
    fun settings() = s("Fixin's", "Settings", "Ajustes")
    fun zone(z: Zone) = if (z == Zone.RANCH) s("Ranch", "Ranch", "Rancho") else s("Metro", "Metro", "Metro")
    fun hollers(on: Boolean) = s("Hollers", "Alerts", "Avisos") + if (on) " ✓" else " –"
    fun stepsBonus(on: Boolean) = s("Trail Miles", "Step bonus", "Pasos") + if (on) " ✓" else " –"
    fun buzz(on: Boolean) = s("Buzz", "Vibration", "Vibración") + if (on) " ✓" else " –"
    fun sound(on: Boolean) = s("Racket", "Sound", "Sonido") + if (on) " ✓" else " –"
    fun swap() = s("Save Slots", "Save Slots", "Partidas")
    fun slot(k: Species) = s("Slot", "Slot", "Partida") + " ${k.ordinal + 1}/${Species.entries.size}"
    fun slotNew() = s("Brand new", "New", "Nueva")
    fun bringBack() = s("Bring it back", "Bring it back", "Traerla"); fun kept(n: Int) = s("$n kept safe", "$n kept safe", "$n a salvo")
    fun started() = s("Old one's kept safe", "The old one is kept", "La anterior está a salvo"); fun broughtBack() = s("Welcome back!", "Welcome back!", "¡Volviste!"); fun holdBack() = s("Hold for the old one", "Hold for the old one", "Mantén: la anterior")
    fun tour() = s("Show me around", "Walkthrough", "Recorrido")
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
    fun workout(z: Zone) = w(z, "Break a Sweat", "Hit the Gym", "Work out", "Entrenar")
    fun effort(e: Effort, live: Boolean) = if (!live) s("Feelin' for a pulse", "Finding your pulse", "Buscando tu pulso") else when (e) {
        Effort.WARM -> s("Warmin' up", "Warming up", "Calentando"); Effort.MOVING -> s("Hold yer hat!", "Zooming!", "¡Volando!"); Effort.STRONG -> s("Like greased lightnin'", "Turbo!", "¡Turbo!"); Effort.PEAK -> s("Boots on fire!", "On fire!", "¡En llamas!")
    }
    fun workoutHint() = s("Swipe right when you're done", "Swipe right to finish", "Desliza para terminar")
    fun stepsLeft(n: Int) = s("$n steps to blastoff!", "$n steps to blast off!", "¡$n pasos para despegar!")
    fun windUp() = s("Hang on now...", "Wait for it...", "Espera...")
    fun zoom() = s("YEEHAW!", "ZOOOM!", "¡ZUUUM!")
    fun noPulse() = s("No pulse", "No pulse", "Sin pulso")
    fun workedOut(min: Int) = if (min < 1) s("Just gettin' started", "Short and sweet", "¡Cortito!") else s("Dang fine work! $min min", "Great workout! $min min", "¡Gran entreno! $min min")
    fun workedTotal(min: Int) = s("Sweat $min min", "Workouts $min min", "Entrenos $min min")
    fun spotted(pal: String) = s("Workin' out? $pal wants in", "Working out? $pal wants to join", "¿Entrenando? $pal quiere ir")
    fun spot(on: Boolean) = s("Spot workouts", "Spot workouts", "Notar entrenos") + if (on) " ✓" else " –"

    fun privacy() = s("Your heart rate is only read while a workout is open here. It sets your pal's pace. It is never saved and never sent anywhere.\n\nYour steps speed your pal up while a workout is open. Outside of one they feed the step bonus and help spot workouts, and only if you turn those on.\n\nIf you use the phone app too, the watch sends your own phone its pal. While a shared game's open, it sends crown turns, taps, tilt and how still your hand is. When Bluetooth's off, Android may carry that through Google's servers.\n\nThis app can't use the internet itself. Once you add the website in the phone app, your phone tells it which pal you picked and when, your last power-up and when, and what each save slot holds. Nothin' about you.",
        "Your heart rate is only read while a workout is open in this app. It sets your pal's pace. It is never saved and never sent anywhere.\n\nYour steps speed your pal up while a workout is open. Outside of one they are used for the step bonus and to notice workouts, and only if you turn those on.\n\nIf you use the phone app too, the watch sends your own phone its pal. While a shared game is open, it also sends crown turns, taps, tilt and how still your hand is. When Bluetooth is off, Android may carry that through Google's servers.\n\nThis app itself cannot use the internet. Once you add the website in the phone app, your phone tells it which pal you picked and when, your last power-up and when, and what each save slot holds. It tells it nothing about you.",
        "Tu pulso solo se lee mientras hay un entreno abierto en esta app. Marca el ritmo de tu mascota. Nunca se guarda ni se envía.\n\nTus pasos aceleran a tu mascota mientras hay un entreno abierto. Fuera de él se usan para el bono de pasos y para notar entrenos, y solo si los activas.\n\nSi también usas la app del teléfono, el reloj le envía a tu propio teléfono su mascota. Durante un juego compartido también envía los giros de la corona, los toques, la inclinación y qué tan quieta está tu mano. Sin Bluetooth, Android puede llevarlo por los servidores de Google.\n\nEsta app no puede usar internet por sí misma. Cuando añades el sitio web en el teléfono, este le dice qué mascota elegiste y cuándo, tu último poder y cuándo, y qué guarda cada partida. Nada sobre ti.")

    fun style() = s("Gussy Up", "Style", "Estilo")
    fun scenery() = s("Scenery", "Scenery", "Escenario")
    fun scenery(x: Scenery) = when (x.show) {
        Show.EVENINGS -> s("Holiday evenings", "Holiday evenings", "Fiestas de noche"); Show.ALL_DAY -> s("Holidays all day", "Holidays all day", "Fiestas todo el día")
        Show.OFF -> s("No holiday art", "No holiday art", "Sin fiestas"); Show.ALWAYS -> s("Always ", "Always ", "Siempre ") + of(x.always!!.title)
    }
    fun seasonHere(x: Season) = s("${of(x.title)} season's here!", "${of(x.title)} season is here!", "¡Temporada: ${of(x.title)}!")
    fun seasonMore() = s("Tap to pick your scenery", "Tap to choose your scenery", "Toca para elegir escenario")
    fun seasonAlerts(on: Boolean) = s("Season alerts", "Season alerts", "Avisos de temporada") + if (on) " ✓" else " –"
    fun age() = s("Age & Duds", "Age & look", "Edad y estilo")
    /** `fresh` is for choosing how a new pal starts. */
    fun look(x: Look, fresh: Boolean) = when (x) {
        Look.OWN -> if (fresh) s("Hatch from an egg", "Start from an egg", "Desde el huevo") else s("Its real age", "Its real age", "Su edad real")
        Look.BABY -> s("Lil' Bit", "Baby", "Bebé"); Look.KID -> s("Youngin'", "Kid", "Pequeño"); Look.TEEN -> s("Teenager", "Teen", "Joven")
        Look.COUNTRY, Look.CITY, Look.DUAL -> s("Grown", "Adult", "Adulto") + " · " + path(x.path)
    }
    fun startAs() = s("How you startin'?", "How to start?", "¿Cómo empezar?")
    fun hats() = s("Hats", "Hats", "Sombreros")
    fun light() = s("Time of day", "Time of day", "Hora del día")
    fun light(x: Light) = when (x) { Light.REAL -> s("Real time", "Real time", "Hora real"); Light.DAY -> s("Always day", "Always day", "Siempre día"); Light.NIGHT -> s("Always night", "Always night", "Siempre noche") }
    fun sky() = s("Weather", "Weather", "Clima")
    fun sky(x: Weather?) = when (x) { null -> s("Comes and goes", "Changes by itself", "Cambia solo"); Weather.CLEAR -> s("Always clear", "Always clear", "Siempre despejado"); Weather.HEAT -> s("Always hot", "Always hot", "Siempre calor"); Weather.STORM -> s("Always stormy", "Always stormy", "Siempre tormenta") }
    fun game(g: Games) = when (g) {
        Games.CATCH -> s("Taco Catch", "Taco Catch", "Atrapa Tacos"); Games.ECHO -> s("Moth Echo", "Moth Echo", "Eco de Polillas"); Games.RUN -> s("Run & Jump", "Run & Jump", "Corre y Salta"); Games.SONG -> s("Bell Tune", "Bell Tune", "Campanas")
        Games.POUNCE -> s("Pounce", "Pounce", "Al Ataque"); Games.BALANCE -> s("Log Balance", "Log Balance", "Equilibrio"); Games.FREEZE -> s("Hawk Freeze", "Hawk Freeze", "¡Halcón!")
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
    fun crownHint() = if (phone) s("Swipe up for menu", "Swipe up for menu", "Desliza hacia arriba") else s("Turn crown for menu", "Turn crown for menu", "Gira la corona")
    fun rideHint() = if (phone) s("Rub to drive the train", "Rub to drive the train", "Frota para avanzar") else s("Crown drives the train", "Turn crown to drive", "Gira para avanzar")
    fun gameHint(g: Games) = when (g) {
        Games.CATCH -> if (phone) s("Tilt or drag to dodge", "Tilt or drag to dodge", "Inclina o arrastra") else s("Tilt or crown to dodge", "Tilt or crown to dodge", "Inclina o gira")
        Games.ECHO -> s("Catch moths by echo", "Catch moths by echo", "Atrapa polillas")
        Games.RUN -> s("Tap to jump", "Tap to jump", "Toca para saltar")
        Games.SONG -> s("Listen, then repeat", "Listen, then repeat", "Escucha y repite")
        Games.POUNCE -> s("Tap 'em, not the skunk", "Tap it, not the skunk", "Toca, menos al zorrillo")
        Games.BALANCE -> s("Tilt to stay on", "Tilt to stay on", "Inclina, no caigas")
        Games.FREEZE -> if (phone) s("Hold to creep. Hawk? Let go!", "Hold to creep. Hawk? Let go!", "Mantén. ¿Halcón? ¡Suelta!") else s("Crown to creep. Hawk? Freeze!", "Crown to creep. Hawk? Freeze!", "Gira. ¿Halcón? ¡Quieto!")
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
