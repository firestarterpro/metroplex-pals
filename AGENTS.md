# Wild Ellum agent rules

<!-- stack-sync: rules header v1 -->
Agent rules: follow [firestarterpro/stacks-attacks `AGENTS.md`](https://github.com/firestarterpro/stacks-attacks/blob/main/AGENTS.md) (local clone `C:\Templar Archives\Cybernetics Core\stacks-attacks\AGENTS.md`). Registry record: `index/sources/proj-metroplex-pals.md` in stacks-attacks. This file adds only what is specific to this repo.

## This repo
- Purpose: a free pixel pet for Wear OS watches and Android phones that lives between a Texas ranch and a Dallas the jungle has grown through. Made to be given away. A browser game in another, private repo shares its animals and city; never name that repo's address or copy its private notes here.
- This repo is public. No private code, keys, device addresses or personal details in files, pictures or commits, and no `INTERNET` permission. Commit with the GitHub no-reply address.
- Never use the word "Tamagotchi" (a Bandai trademark), StarCraft names or real transit logos in the app or its listing.
- It must stay fun sitting down. Steps are only ever a bonus.
- Plain Android views and Kotlin, no UI libraries. `core/` has no Android classes at all, so it is tested and previewed on the PC. `app/` (watch), `phone/` and `shared/` (sound, touch, link) may use them. New rules, games and drawing go in `core/`.
- The watch alone changes the watch's pals. The phone sends requests with an id, and the watch keeps the ids it has answered in the same save as the pal. Heart rate never leaves the watch.
- The app was called Metroplex Pals until 0.7.0 (2026-12-25). The signing key's folder and the registry record's id keep that name. `MP1-` at the start of a passport is its format, shared with the website, so it stays too.
- Both apps have the same application id and signing key, or the link does not work. Give both the same version, and raise it together.
- Facts about real animals come from the shared, checked list in `core/src/main/resources/wild/`. Do not write new ones from memory.
- One file per animal in `animals/`. New `Species` go at the end of the list, never in the middle. See "Add a pal" in the README.
- Try things on a watch with the debug build (Wild Ellum Demo), never by replacing the real app's data. Taps and swipes over ADB are approved (owner, 2026-12-25), but only while Wild Ellum Demo is in front: check before each batch. If the watch is locked, stop and ask the owner to unlock it. Never enter or guess the pattern. `tools/shots.sh` takes pictures without any touches.
- The signing key is outside the repo. Never commit it. Losing it means nobody can update their copy.
