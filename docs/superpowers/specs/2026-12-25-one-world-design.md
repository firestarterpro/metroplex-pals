# One world: watch, phone and website

Started 2026-12-25. Last updated: 2026-12-25 1:20 PM Central.

**Why:** the owner wants the watch pet, a phone app and their jungle website to be one world, with every feature open for now so each game can be played from end to end and checked.

## The idea
The jungle grew up through Dallas overnight, and the trains still run. That is enough of a reason for a longhorn, an okapi and a taco truck to share a street, so nothing had to be redrawn to fit.

| Where | What it is for | Complete by itself? |
| --- | --- | --- |
| Watch | The pal, always with you. While you play on the phone, it is the pal's senses | Yes |
| Phone | Looking after pals, Critter Watch, Trail Drive, Downtown Dash and the seven small games | Yes, with no watch at all |
| Website | The big jungle adventure, as the fox or any of the ten pals | Yes |

## Decided by the owner
- One world in all three places, with shared art that is adapted to each.
- Themes do not have to match perfectly. This is a science-fiction Dallas.
- What you do in one place does not have to change the others. It may open things in them later.
- **Everything is open for now.** What unlocks what will be designed after the games have been played.
- Befriended animals are small wild ones that move onto the ranch.
- Later the same day: one pal on all three, if the player turns syncing on. See version 0.8.0 in [DESIGN.md](../../DESIGN.md).

## Approaches
| Way | Trade-off |
| --- | --- |
| **One set of rules and art, three programs (chosen)** | Each place gets a game that suits it, and a pal is only drawn once. Three programs to build |
| The website inside a phone app | One game to look after, but it needs a web view, the care screens would be second best, and it could not use the watch well |
| The watch app stretched to a phone | Quick, and 0.5.0 does it. It gives a round picture in the middle of a large screen |
| One shared account online | Everything in step everywhere, but it needs a server, sign-in and internet, and this app promises none of those |

## Who may change what
- **The watch alone changes the watch's pals.** The phone shows the last thing the watch said, and how long ago.
- **The phone asks.** Each request has its own id, and the watch keeps the ids it has answered in the same save as the pal, so a request counts once however often it arrives. Requests older than two hours never count.
- **The phone has its own pals too**, so it is a whole game without a watch.
- **The website and the phone swap a passport**, a short code in a link or on the clipboard. It holds progress in the game and nothing about the player. It needs no internet in the app. Sharing one pal (0.8.0) does, and only when the player turns it on.

## While you play
| Phone to watch, about ten a second | Watch to phone, up to twenty a second |
| --- | --- |
| Which game, the heartbeat of the animal you are watching, how near it is, the score, and the last buzz | Crown turns and taps since the game began, tilt, and how still the hand is |

- Totals are sent instead of single events, so a lost message is made up by the next one.
- **Heart rate never leaves the watch.** How calm you are comes from how still the watch or phone is. Resting the phone on a desk counts as calm.
- The three wide games and the seven small ones can all be played with thumbs alone, sitting down.

## The code
| Folder | Job |
| --- | --- |
| `core/` | Rules, games, words, drawing, link messages. No Android, so a PC tests and draws all of it |
| `shared/` | Sound, touch and the link, used by both apps |
| `app/` | The watch app |
| `phone/` | The phone app |

Art moves both ways. `tools/share_art.py pals` writes the ten pals as sprites for the website, and `tools/share_art.py wild` brings 89 animals and their checked facts back, along with the field book's frames and lettering.

## Left for later
- What unlocks what, and where.
- The Spread, Big-Screen Workout, Postcards and Night Echo.
- Two watches on one phone at the same time.
