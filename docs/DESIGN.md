# Metroplex Pals: design

Started 2026-12-25 from the owner's "Metroplex Dual-Life: Ranch and Metro" brief.

**Why:** a creative app to give away and make videos about. It must be fun sitting down.

## Approaches
| Way | Trade-off |
| --- | --- |
| **Own app, plain Kotlin, art drawn in code (chosen)** | Small, runs on 32-bit and 64-bit watches, every part of a pal can move. New animals need drawing code |
| Sprite pictures | Easier to draw by hand, but every pose, age and outfit needs its own picture |
| Watch face | Seen more often, but too limited for play |

## How it fits together
| File | Job |
| --- | --- |
| `Pet.kt` | The rules: hunger, growth, events, talents and saving |
| `Animal.kt`, `animals/` | One file per animal, plus the sound maker |
| `Critters.kt`, `Px.kt` | Drawing tools, lighting, outlines, hats and headphones |
| `Games.kt` | Seven mini-games |
| `Choices.kt` | Everything a player can set: looks, hats, seasons, scenery, light |
| `Workout.kt` | The heartbeat, the cartoon speed and boosts made from pulse and steps, and noticing a brisk walk |
| `Speed.kt` | Drawing the speed: smeared scenery, streaks, dust, flames, ribbons and the boost bar |
| `Scenes.kt`, `Icons.kt`, `Words.kt` | Places, pictures and all the text |
| `GameView.kt`, `MainActivity.kt` | The only Android parts: screen, touch, crown, sensors, sound and alerts |

Everything except the last row uses no Android code, so it is tested and previewed on a PC.

## Changed from the brief, and why
- **Steps** are a bonus. Time, Clock In, the mini-games and the crown move the commute.
- **Side button and crown press** belong to the watch, so tap selects and a hold starts Clock In.
- **Weather** is made up on the watch, so no internet or location is needed.
- **Names:** other companies' names and logos are not used.

## Version 0.2.0
- Seven more animals, and better art and movement for the first three.
- A talent, voice, favorite food, idle habit and grown-up names for every animal.
- Seven mini-games instead of one.
- Swap Pals: one of each animal can be kept, and time stops for the ones that are waiting.
- Sound, which follows the watch's silent mode and has its own switch.

## Version 0.4.0: your choice, and workouts
**Why:** the owner wants holiday art to be optional and the same freedom across the whole game, with starting from an egg still there.

- **Looks are paint.** A chosen age, style or hat only changes the drawing. The real age, path and needs carry on underneath, so any choice can be undone.
- **Holiday art** has four settings: evenings in season (the default), all day in season, never, and one season for good. In season it shows only in the metro, because the ranch has its own pictures. A season kept for good shows in both homes. Turning it off also turns off the holiday sounds.
- **Heartbeat:** the watch reports beats per minute, not the moment of each beat. The pal lands once per beat at your pace, but not on the exact instant your heart beats.
- **The app never starts an exercise through Health Services.** Only one app on a watch can track one at a time, so ours would end the workout your fitness app is recording. It reads the sensor directly instead.
- **Spotting a workout** uses two signals: the watch saying another app is tracking one, and 900 steps in ten minutes for a walk or run that nothing tracks. Lifting weights or cycling without a tracking app is not noticed. It asks at most once every three hours.
- **Heart rate** is read only while the workout is on screen, and is never saved or sent. A workout is only ever a bonus, and counts for no more after an hour.
- **Alerts** are set again after the watch restarts or the app updates.

## Version 0.5.0: cartoon speed, and phones
**Why:** the owner tried 0.4.0 with a real pulse. It worked, but it felt like a pal jogging beside you. They wanted a cartoon dash once the pulse reaches about 100, with steps adding speed and suspense.

- **Speed** adds up two things. Pulse goes from nothing at 60 to full at 140. Steps from the last ten seconds add up to half as much again. Past 0.47 the legs become wheels: that is a pulse of about 100 alone, or a calm pulse with a brisk walk. Flames start at 0.95.
- **The boost** fills by one for each step, or 1.25 at full speed. The first takes 60, and each one after takes 20 more, up to 140. A fast heart fills it slowly without steps, so a bike or weights still get there.
- **Playing sitting down:** a tap counts as three steps and the crown counts too. A boost gives no reward beyond the show, so nobody has to chase a high heart rate.
- **What still follows the heart:** the heart picture and the pal's bounce. The wheels turn at their own speed.
- **Steps in a workout** come from the watch's step detector, which reports each step as it happens. They are asked for together with heart rate, and never saved.
- **On a phone** the app is the same one, square in the middle of the screen with round edges. Touch stands in for the crown, and spotting workouts is hidden because only a watch can do it. This is not the companion app: nothing is shared between the phone and the watch yet.
- **Drawing speed:** fast scenes (games, the train, the dash) draw 30 times a second. A calm workout rests between frames, because it can stay on for an hour. Only one frame is ever booked at a time.
