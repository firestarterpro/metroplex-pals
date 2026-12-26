# Wild Ellum agent rules

<!-- stack-sync: rules header v1 -->
Agent rules: follow [firestarterpro/stacks-attacks `AGENTS.md`](https://github.com/firestarterpro/stacks-attacks/blob/main/AGENTS.md) (local clone `C:\Templar Archives\Cybernetics Core\stacks-attacks\AGENTS.md`). Registry record: `index/sources/proj-metroplex-pals.md` in stacks-attacks. This file adds only what is specific to this repo.

## This repo
- Purpose: a free pixel pet for Wear OS watches and Android phones that lives between a Texas ranch and a Dallas the jungle has grown through. Made to be given away. A browser game in another, private repo shares its animals and city; never name that repo's address or copy its private notes here.
- This repo is public. No private code, keys, device addresses or personal details in files, pictures or commits. Commit with the GitHub no-reply address.
- **Watch and phone sync by themselves** (owner, 2026-12-26), until the player stops it. **Nothing goes over the internet until the player adds the website** (owner, 2026-12-25; before that, neither app could use the internet). Only the phone app has the `INTERNET` permission, and only `Site` in `core/.../Together.kt` uses it: under a random code, the pal's name and when it was picked, the last power-up and when it was set off, and what each save slot holds (owner, 2026-12-26). The watch app has no such permission. Sending anything else needs the owner's yes and a change to both privacy texts.
- **One pal everywhere:** the newest choice wins, on every device. The rules are in `Together.kt` here and `together.js` in the website's repo. Change both together.
- Never use the word "Tamagotchi" (a Bandai trademark), StarCraft names or real transit logos in the app or its listing.
- It must stay fun sitting down. Steps are only ever a bonus.
- Plain Android views and Kotlin, no UI libraries. `core/` has no Android classes at all, so it is tested and previewed on the PC. `app/` (watch), `phone/` and `shared/` (sound, touch, link) may use them. New rules, games and drawing go in `core/`.
- The watch alone changes the watch's pals. The phone sends requests with an id, and the watch keeps the ids it has answered in the same save as the pal. Heart rate never leaves the watch.
- The app was called Metroplex Pals until 0.7.0 (2026-12-25). The signing key's folder and the registry record's id keep that name. `MP1-` at the start of a passport is its format, shared with the website, so it stays too.
- Both apps have the same application id and signing key, or the link does not work. Give both the same version, and raise it together.
- Facts about real animals come from the shared, checked list in `core/src/main/resources/wild/`. Do not write new ones from memory.
- One file per animal in `animals/`. New `Species` go at the end of the list, never in the middle. See "Add a pal" in the README.
- Try things on a watch with the debug build (Ellum Demo), never by replacing the real app's data. Taps and swipes over ADB are approved (owner, 2026-12-25), but only while Ellum Demo is in front: check before each batch. If the watch is locked, stop and ask the owner to unlock it. Never enter or guess the pattern. `tools/shots.sh` takes pictures without any touches.
- The signing key is outside the repo. Never commit it. Losing it means nobody can update their copy.
