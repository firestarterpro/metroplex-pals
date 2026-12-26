package com.firestarterpro.wildellum

/** One card of the walkthrough. `res` is a picture both apps have. The watch shows each line of `text` by itself, and the phone runs them together. */
class TourCard(val res: String, val title: Say, vararg val text: Say)

/** The walkthrough, shown at the first start and again whenever the player asks. It only explains. Nothing waits for it and nothing is locked. */
object Tour {
    private fun same(en: String, es: String) = Say(en, en, es)
    private val slots = arrayOf(same("Each pal is its own", "Cada mascota es"), same("slot. Starting over", "una partida. Nada"), same("never erases one.", "se borra nunca."))

    /** Three short lines each, for a small round screen. `crown` is false where the game runs on a phone. */
    fun wrist(crown: Boolean = true) = listOf(
        TourCard("icon_spotted_egg", Say("Howdy!", "Welcome!", "¡Hola!"), same("Pick any pal, then", "Elige una mascota"), same("tap its egg", "y toca su huevo"), same("till it hatches.", "hasta que nazca.")),
        TourCard("icon_taco", same("The menu", "El menú"), if (crown) same("Turn the crown", "Gira la corona") else same("Swipe up", "Desliza hacia arriba"), same("for food, games,", "para comida, juegos,"), same("naps and hats.", "siestas y sombreros.")),
        TourCard("icon_health_heart", same("The ring", "El anillo"), same("It shows food, fun", "Muestra comida,"), same("and rest. Tap your", "ánimo y descanso."), same("pal to say hi.", "Toca para saludar.")),
        TourCard("icon_paw_print", same("12 save slots", "12 partidas"), *slots),
        TourCard("icon_vibration_watch", same("Same pal all over", "La misma en todo"), same("Open Wild Ellum on", "Abre Wild Ellum en"), same("your phone once to", "el teléfono una vez"), same("share this pal.", "para compartirla.")))

    val phone = listOf(
        TourCard("icon_spotted_egg", Say("Howdy!", "Welcome!", "¡Hola!"), Say("Pick any of the twelve pals and tap its egg till it hatches. You can start with a grown one too. Everything's open from the start.", "Pick any of the twelve pals and tap its egg until it hatches. You can start with a grown one too. Everything is open from the start.", "Elige cualquiera de las doce mascotas y toca su huevo hasta que nazca. También puedes empezar con una adulta. Todo está abierto desde el principio.")),
        TourCard("icon_taco", Say("Home", "Home", "Casa"), Say("The bars show food, fun and rest, and the buttons look after 'em. Tap your pal to say hi. The train takes it between the ranch and the metro.", "The bars show food, fun and rest, and the buttons look after them. Tap your pal to say hi. The train takes it between the ranch and the metro.", "Las barras muestran comida, ánimo y descanso, y los botones los cuidan. Toca a tu mascota para saludarla. El tren la lleva entre el rancho y el metro.")),
        TourCard("icon_step_bonus_shoe", Say("Go and Book", "Go and Book", "Salir y Libro"), Say("Go has the games. Sneak up on wild critters in Critter Watchin' and they move to your ranch and into your field book.", "Go has the games. Make friends with wild animals in Critter Watch and they move to your ranch and into your field book.", "En Salir están los juegos. Hazte amigo de los animales salvajes y se mudan a tu rancho y a tu libro.")),
        TourCard("icon_paw_print", Say("12 save slots", "12 save slots", "12 partidas"), Say("Each pal's its own slot, and the ones you put away never go hungry. Starting over never erases one: the old one stays in the slot, and you can bring it back from Pals.", "Each pal is its own slot, and the ones you put away never go hungry. Starting over never erases one: the old one stays in the slot, and you can bring it back from Pals.", "Cada mascota es una partida, y las que guardas nunca pasan hambre. Empezar de nuevo no borra nada: la anterior se queda guardada y puedes traerla de vuelta desde Amigos.")))
}
