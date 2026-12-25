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
