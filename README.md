# Metroplex Pals

A free pixel pet for Wear OS watches. Ten Texas animals live a double life between the ranch and the Dallas metro, and you drive the train between them with the crown.

![Ten screens from the watch: choosing a pal, a running roadrunner, a turtle in sunglasses, a neon bobcat and more](docs/img/pals.png)

- **Ten pals**, each with its own voice, trick, favorite food, talent and mini-game. Swap between them any time; the ones you leave wait for you and never go hungry.
- **They grow up differently.** Time at the ranch makes a Country / Ranch Hand pal, time in the city makes them City / Streetwise, and a mix makes a Dual-Life / Metroplex Hybrid.
- **Plain English by default**, with optional **Texas** dialect and **Español** in Settings.
- **Play it your way.** Start from an egg or bring in a pal at any age. Dress it in any of 17 hats, play any game with any pal, and pick the time of day and the weather.
- **Holiday scenery is up to you:** evenings in season, all day, never, or one favorite season for good. An alert can tell you when each season starts.
- **Work out together, cartoon style.** Once your pulse passes about 100, or you walk briskly, your pal's legs blur into wheels and the world smears past. Every step fills a boost, and a full one sends your pal rocketing off the screen. The watch can offer to start when it notices you exercising.
- **Arcade polish:** Personal Best high scores per mini-game, pre-game countdown, floating score popups, tap-the-bubble quick care, and visual stat bars.
- **No ads, no account, no internet permission.** Your pals are saved on the watch. Your heart rate is read only while a workout is open, and is never saved or sent.
- **They never die.** After ten days a pal can retire to the ranch and pass a small bonus to the next egg.

## The pals

| Pal | Talent | Mini-game | Tap it and it... |
| --- | --- | --- | --- |
| Armadillo | Digs up its own snacks | Catch tacos, dodge tumbleweeds | rolls into a ball |
| Longhorn | Heat and storms don't bother it | Catch tacos, dodge scooters | swings horns as wide as the watch |
| Bridge Bat | Perks up at dusk | Find moths in the dark by echo | loops the loop |
| Roadrunner | Gets through the commute fastest | Run and jump | spins its legs into a wheel |
| Red-Eared Slider | Stays rested in daylight | Balance on a log | tucks into its shell |
| Maverick Mustang | Never tires of playing | Run and jump | rears up |
| Horned Lizard | Loves the heat | Creep to the ants, freeze for the hawk | puffs up and squirts from its eyes, like the real one |
| Blue Lacy | Good manners, ignores pings | Tap what peeks out, but not the skunk | howls |
| Painted Bunting | Sings itself happy | Repeat the tune | sings |
| Bobcat | Feeds itself at night | Tap what peeks out, but not the skunk | pounces |

![The ten mini-games on the watch](docs/img/games.png)

## Your choices

![Ten screens from the watch: starting with a grown pal, a bat in headphones, holiday scenery, two workouts and more](docs/img/choices.png)

| Where | What you can choose |
| --- | --- |
| Swap Pals | Which pal is out. A new one can hatch from an egg as usual, or start as a baby, kid, teen or adult |
| Play | Any of the seven games. The pal's own game comes first |
| Style | Age and look, hats, scenery, time of day, weather. Dressing up never changes a pal's real age or how it grows |
| Work out | A workout together. Your pulse and your steps set the speed, and steps fill the boost bar. Taps and the crown fill it too, so it works at a desk. Swipe right to finish. It keeps counting while the screen is off |
| Settings | Season alerts, workout spotting (watch only), the step bonus, vibration, sound and language. Anything that needs a permission asks when you turn it on |

![A boost from start to finish: at full speed, close to a boost, winding up, launching and skidding back in](docs/img/speed.png)

Workouts and steps are only ever a bonus. Your pal does just as well if you play sitting down, and nothing here is health advice.

## Controls

| Do this | To |
| --- | --- |
| Turn the crown or swipe up | Open the menu |
| Tap | Pet it, or choose in a menu |
| Hold | Clock In: a 25-minute focus session that moves the commute halfway |
| Swipe across | Clean up, or move through choices |
| Tilt, crown, drag or tap | Play the mini-games |

## Install

Needs a Wear OS 3 watch or newer. It isn't on the Play Store yet, so it has to be installed from a computer:

1. Download the APK from [Releases](../../releases/latest).
2. On the watch, turn on Developer options (tap Settings > System > About > Versions > Build number seven times), then turn on **ADB debugging** and **Wireless debugging**.
3. Put the watch and the computer on the same Wi-Fi. With [Android platform-tools](https://developer.android.com/tools/releases/platform-tools), run `adb pair` and then `adb connect` using the addresses the watch shows.
4. Run `adb install -r` followed by the APK's file name.

The same file also installs on an Android 11 or newer phone. It shows the round picture in the middle of the screen, with touch in place of the crown. Pals on a phone and on a watch are separate for now.

Menu names can differ a little between watches. It has only been tried on a Pixel Watch 3.

## Add a pal

Each animal is one file in [`animals/`](app/src/main/java/com/firestarterpro/metroplexpals/animals): names, voice, egg, game and drawing.

1. Add its name to the end of `Species` in `Pet.kt`, with a talent and two favorite foods. Never reorder the list, because saves depend on it.
2. Copy the closest file in `animals/`, then change the words, sounds and shapes. Pals are drawn from the feet up with simple shapes, so ears, legs and tails can move on their own.
3. List it in `Animals` in `Animal.kt`. For a new talent, add its rule to `Engine`; for a new game, add a class to `Games.kt`.
4. Run the tests. They check that nothing is missing and play its game, and they draw every pose to `preview/`.

## Build

Needs JDK 17 and Android SDK 36.

- `./gradlew :app:testDebugUnitTest` checks the rules, plays every game and draws the art. `python tools/previews.py` turns the art into PNG files.
- `./gradlew :app:assembleDebug` makes **Pals Demo**, which installs beside the real app so your own pals are safe.
- `./gradlew :app:assembleRelease` makes the app to share. Without the signing key it is left unsigned.

What's next is in [the roadmap](docs/ROADMAP.md).
