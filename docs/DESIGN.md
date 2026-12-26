# Wild Ellum: design

Started 2026-12-25 from the owner's "Metroplex Dual-Life: Ranch and Metro" brief.

**Why:** a creative app to give away and make videos about. It must be fun sitting down.

## Approaches
| Way | Trade-off |
| --- | --- |
| **Own app, plain Kotlin (chosen)** | Small, runs on 32-bit and 64-bit watches |
| **Pals as pictures (chosen 2026-12-26)** | The owner likes Meta AI's art better than the pals drawn in code. A tool makes every age and face from eight poses, and hats, collars, wheels and dust are still drawn on top |
| Pals drawn in code (until 0.8.0) | Every part could move on its own, but new animals needed drawing code |
| Watch face | Seen more often, but too limited for play |

## How it fits together
Everything in `core/` is plain Kotlin with no Android code, so it is tested and previewed on a PC. The last three rows are the Android parts. Why there are three games in one world is in [the one-world design](superpowers/specs/2026-12-25-one-world-design.md).

| File | Job |
| --- | --- |
| `Pet.kt` | The rules: hunger, growth, events, talents and saving |
| `Animal.kt`, `animals/` | One file per animal, plus the sound maker |
| `Critters.kt`, `Px.kt` | Drawing tools, lighting, outlines, hats and headphones |
| `Sprites.kt`, `resources/pals/` | The pals' pictures, made by `tools/pal_art.py` |
| `Games.kt` | Seven mini-games |
| `Choices.kt` | Everything a player can set: looks, hats, seasons, scenery, light |
| `Workout.kt` | The heartbeat, the cartoon speed and boosts made from pulse and steps, and noticing a brisk walk |
| `Speed.kt` | Drawing the speed: smeared scenery, streaks, dust, flames, ribbons and the boost bar |
| `Scenes.kt`, `Icons.kt`, `Words.kt` | Places, pictures and all the text |
| `Care.kt`, `Link.kt`, `Passport.kt` | Requests that count once, what the watch and phone say to each other, and the code that carries progress to the website |
| `Wide.kt`, `Explore.kt`, `Trail.kt`, `Sprint.kt` | The phone's three wide games |
| `Yard.kt`, `Wild.kt`, `Strip.kt`, `Pocket.kt` | The phone's ranch, the 89 wild animals, picture sheets, and the phone's words |
| `app/`: `GameView.kt`, `MainActivity.kt`, `Along.kt` | The watch: screen, touch, crown, sensors, alerts, and what it shows while you play on the phone |
| `phone/`: `PhoneView.kt`, `PhoneActivity.kt`, `Kit.kt` | The phone: screens, touch, sensors, and the wood and paper frames |
| `shared/`: `Hands.kt`, `Air.kt` | Sound, touch and the link, used by both |

## Changed from the brief, and why
- **Steps** are a bonus. Time, Clock In, the mini-games and the crown move the commute.
- **Side button and crown press** belong to the watch, so tap selects and a hold starts Clock In.
- **Weather** is made up on the watch, so no internet or location is needed.
- **Names:** other companies' names and logos are not used.

## Version 0.2.0
- Seven more animals, and better art and movement for the first three.
- A talent, voice, favorite food, idle habit and grown-up names for every animal.
- Seven mini-games instead of one.
- Save Slots: every animal is one slot, so there are twelve, all open from the start. Time stops for the ones that are waiting. Starting a pal over (`Do.FRESH`) puts its old life in the same slot (`Barn.past`), and `Do.BACK` brings it out again, the newest first and then round. Nothing removes a life. An egg nobody hatched is not kept.
- The walkthrough (`Tour.kt`) shows at the first start and after starting over, can be skipped, and is replayed from the watch's Settings or the phone's More page.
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

## Version 0.6.0: one world
**Why:** the owner wants the watch, a phone app and their jungle game in the browser to share a world, with everything open so each game can be tried in full.

- **Heart rate stays on the watch.** The first plan sent the current beats per minute to the phone during a game. How still your hand is does the same job in Critter Watch, needs no permission, and never rewards a fast pulse.
- **A lost message costs nothing.** During a game both sides send totals and states, never single events, so the next message makes up for a lost one.
- **Requests say what is wanted,** not "switch it". "Focus off" that arrives late leaves focus off. Those that change one pal for good also name it, because another may be out by the time they arrive.
- **News is kept until it has been seen.** Growing up happens a few times in a life and is noticed only once, by whatever makes the pal older: a screen, a phone request or a reminder. So it is saved with the pals, and only the watch's own screen takes it out.
- **The link is quick over Bluetooth and useless for live play without it.** Measured on a Pixel Watch 3 and a Pixel 10a: 66 ms there and back, slowest 5% from 139 ms, none of 500 lost. With Bluetooth off it was 5 to 7 seconds and growing, while Android could still call the watch near for a few seconds. So live messages are only sent while the watch is near, each answer names the newest message it had heard so that late ones are ignored and the phone's own controls take over, the watch keeps its own heartbeat rhythm, and nothing needs a split-second tap on the wrist.
- **Ten messages a second,** and twenty only while tilt steers. Twenty was no quicker, and the link cost the watch about 29 mA in the test.
- **A paused game goes quiet,** so the watch returns to its own pal after six seconds and can sleep. Critter Watch pauses itself after three minutes without a touch.
- **Workout totals are not sent,** because the phone has no use for them.
- **Critter Watch:** creeping on while an animal looks up startles it; freezing never does. A shaky hand only matters while you move, so it can be played on a bus. Animals keep to their own part of the forest and never follow. Water animals have a pool.
- **Trail Drive** gets quicker as it goes. A person who pays attention brings home 9 of 10 or more in simulated drives, riding without the rope about 6, and doing nothing 2.
- **The phone's own steps** drive Downtown Dash through the motion sensor, so no permission is needed.
- **Backups:** request ids hold the time, so a phone app restored from a backup never reuses one that was already answered.

## Version 0.8.0: one pal everywhere
**Why:** the owner wants the same animal on the watch, the phone and the website. Picking one anywhere changes it everywhere, and each device offers this when it first starts.

- **Online is a choice.** The owner dropped "always offline" as a rule and asked for an online mode the player turns on. Without it, both apps work as before and send nothing over the internet.
- **The newest choice wins.** Every device keeps the newest choice it knows of and when it was made, so it does not matter in which order they meet or how long one was away. A choice never goes stale, unlike a request to feed or play.
- **The phone stands in the middle.** It talks to the watch over Android's link and to the website over the internet. The watch keeps working alone and never uses the internet.
- **With a watch, the watch's pal is the shared one,** with one hunger and one mood. The phone's own pals rest meanwhile: time stands still for them, and they come back when syncing stops. Games on the phone cheer up the watch's pal.
- **The website remembers little** under a random code of twelve letters and digits: which pal and when, the last power-up and when, and a line on what the save slots hold on each side. Whoever has the code can change the pal, set off a power-up and see those lines, and do no other harm.
- **Slots are shown, not moved.** A pal's life here and a forest on the website are different things, so each side lists what the other keeps and changes nothing.
- **A power-up plays on the other devices** if it gets there within 30 seconds. The website's own clock measures that, because clocks differ. The website reaches the watch only while the phone app is open. A code nobody uses is forgotten after 180 days.
- **A code that arrives in a link joins by itself,** unless that device already uses another code or the player had stopped syncing. See 0.8.1.
- **A pal picked on the website is grown up,** because that is how the website draws it. One that is already waiting on the watch comes back as it was.
- **How quick it is:** the website and the open phone app ask every 10 to 20 seconds. With the phone app closed, a pick on the watch still reaches the website. A pick on the website reaches the watch when the phone app is opened or the watch next reports, because there are no push messages.
- **A phone whose clock is set ahead by hand** wins until the real time catches up. Phones set their own clocks, so this is left alone.

## Version 0.8.1: syncing by itself
**Why:** the owner asked "can we just make them autosync?" on 2026-12-26, which replaces the opt-in of 0.8.0 for watch and phone.

- **Watch and phone share the watch's pal from the first time they meet.** Nobody is asked anything. A watch without a pal gets the phone's, at the same age. The pop-up at the first start only tells the player, and offers the website.
- **The website joins with one tap,** because a browser cannot know whose phone it belongs to. The code is made at that tap, and nothing goes over the internet before it.
- **"Stop syncing" is remembered,** and brings the phone's own pal back.

## Version 0.9.0: the fox
**Why:** the owner wanted the website's fox on the watch and phone too, and made its pictures with Meta AI (version 2).

- **Talent:** it buries snacks. Once it is hungry it digs one up every hour, which slows its hunger but never fills it.
- **On the website** it keeps the look it has there. Only the choice is shared, as with every pal.
- **Order matters:** the website's service must know the fox before an app offers it, and an app from before 0.9.0 ignores a fox and keeps its own pal.

### The jackalope, also in 0.9.0
**Why:** the owner wanted a twelfth pal so the list is even, and chose the jackalope over an opossum, an otter and a javelina. It is the only made-up animal, straight from a Texas postcard.

- **Talent:** luck. Mud and train delays never happen to it.
- **Its antlers grow with it:** nubs, one fork, then the full rack. `tools/pal_art.py` draws the small ones, because the pictures only show a grown one.

## Version 0.11.0: power-ups
- 29 bonuses in `Bonus.kt`, all open. The first twelve are one for each pal, in slot order. `Stunt.kt` plays them, and both apps host it like a small game, over the pal's own scenery.
- Set one off from Power-ups in the menu, or with three quick taps on the pal for its own. On the phone, a flick up on the pal is the catapult.
- They can only add. `Engine.boon` gives the good at the start and `Engine.treats` counts the snacks at the end. No best scores are kept, and nothing has to be earned.
- Leaving early is always fine, and a sleeping pal stays asleep.
- **Two devices:** the phone asks with `Do.BONUS`, and the watch says what it just set off with `show` in the report. The one that did not start it plays the other half (`far`). Only the watch changes a shared pal. A message that arrives late still does its good but is not shown.
- Add new bonuses at the end of the list. Their names travel between devices.
