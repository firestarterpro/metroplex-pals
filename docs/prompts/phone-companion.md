# Prompt: Wild Ellum phone companion

Last updated: 2026-12-25. Paste everything below the line into a fresh session opened in this repo.

---

Build a companion **Android phone app** for Wild Ellum, the Wear OS pixel pet in this repo. The phone and watch play together in real time. The phone brings the big screen and deeper play. The watch brings what a phone does not have: a crown, a wrist that tilts, buzzes only the player can feel, and a heartbeat.

Read `AGENTS.md`, `docs/DESIGN.md`, `docs/ROADMAP.md` and the newest file in `docs/handoffs/` first. Then work in the order below, and stop at each gate.

## Step 1: the spike (throwaway, no polish)

Answer one question: **is the link fast enough to play over?**

- Bare phone app plus a debug screen on the watch, joined by the Wearable Data Layer.
- Turning the crown moves a dot on the phone. Tapping the phone buzzes the watch.
- Measure the round trip for 500 messages at 10 and 20 a second. Report the median, the slowest 5% and how many were lost. Do it with Bluetooth on, then with Bluetooth off and Wi-Fi on.
- Measure watch battery used in 15 minutes of play.

**Gate:** show me the numbers and which game ideas they rule out. My starting point: under 100 ms median means live control works. From 100 to 250 ms, use games where the phone predicts and the watch corrects. Slower than that, take turns. Do not go on until I say so.

## Step 2: shared code and sync

- Split the project into `:core` (rules, games, words and drawing, which are already plain Kotlin with no Android), `:app` (watch) and `:phone`. The watch app must look and play exactly as before. The existing tests must still pass.
- **The watch owns the pal.** The phone never writes the save. It sends requests such as "feed ramen", each with its own id, and the watch applies them through `Engine` and sends back the new state. The same request arriving twice must count once.
- **State** goes over `DataClient`, marked urgent. It waits and catches up when the two are apart. **Live input** (crown, tilt, taps, heart rate) goes over `MessageClient`, which is quick but can drop messages, so never put anything there that must arrive.
- Put a version number in every message. If one side is older, say so and keep the watch playable.
- Watch out of reach: the phone shows the last known pal and how old that is, and holds requests back instead of pretending they worked.
- The watch app must stay complete by itself. Nobody should ever need the phone.

Test the sync rules on the PC with a fake link that drops, repeats, delays and reorders messages.

**Gate:** feed, clean, play and swap from either device, with both screens agreeing. Pull the link mid-action and show that nothing is lost or doubled.

## Step 3: play that needs both

Build the first two. Pitch me the rest with a one-line verdict each once those two are fun.

1. **Trail Drive.** The phone shows a wide trail with a herd to bring home. The crown is your lasso: spin to wind up, stop to throw. Strays off the screen are *felt* as buzzes on the wrist, faster as you get closer.
2. **Shy Critter.** A wild pal peeks out on the phone and only comes closer while you stay calm. A settling heartbeat and a still wrist bring it in. Startle it and it hides. It is best played sitting down.
3. **The Spread.** All your pals live together on the phone in a ranch and a city block you decorate. The watch still carries one of them, and what happens on your wrist shows up there.
4. **Big-Screen Workout.** Prop the phone up while you exercise. The pal runs large, in step with your heartbeat from the watch's workout mode.
5. **Postcards.** Pose your pals with hats, season scenery and a caption, then share the picture.
6. **Night Echo.** The phone goes dark. Tilt your wrist to listen, and buzzes lead you to the moths.

Every game needs a way to play without heart rate, and a way to play at a desk.

## Rules

- Everything in `AGENTS.md`. Above all: public repo, no private details, no trademarks, and fun sitting down.
- **No internet permission** in either app. (Changed in 0.8.0: the phone app has it for syncing, which is off until the player turns it on.) Check the merged manifests after adding Google's library, and tell me if it adds one.
- **Heart rate:** ask for it only when a game needs it. Send only the current beats per minute, only while that game is open. Never save, log or chart it. A high heart rate is never required or rewarded more than a calm one. Update `Words.privacy()`, because the watch currently promises that heart rate is never sent anywhere.
- Keep the look: the same pixel art, drawn by the same code, in Texas, English and Spanish. Keep every choice the watch has: scenery, hats, ages, any pal, any game.
- Free only. No Play Store listing, fees, accounts, ads or GitHub Actions.
- Test with the demo builds. Never touch the real app's saved pals.

## Known facts, from Android's docs on 2026-12-25

- The phone and watch apps must have the **same package name and the same signing key**, or they cannot talk. Here that is `com.firestarterpro.wildellum`, plus `.demo` for debug builds. The key is outside the repo.
- `DataClient` items hold up to 100 KB. Without `setUrgent()` they can take up to 30 minutes.
- `MessageClient` does not retry and does not work while the two are apart.
- Find the other device with `CapabilityClient`. Both sides need a capability name in `res/values/wear.xml`, protected from resource shrinking.
- The Data Layer does not work when the watch is paired with an iPhone.
- Data is encrypted, but it can pass through Google's servers when Bluetooth is out of reach. The privacy text has to say so.
- Pages: `developer.android.com/training/wearables/data/overview`, `/data/client-types`, `/data/data-items`, `/data/events`, and `/training/wearables/apps/standalone-apps`. Check them again before you start.

## Done means

- Both gates passed, two games playable on a real phone and watch, and all tests passing.
- Measured delay and battery use in the handoff, along with anything you could not test.
- README, DESIGN, ROADMAP and a dated handoff updated.

Decide small, reversible things yourself and tell me afterward. Ask me before spending money, publishing, or changing how the watch app plays.
