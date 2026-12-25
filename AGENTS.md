# Metroplex Pals agent rules

<!-- stack-sync: rules header v1 -->
Agent rules: follow [firestarterpro/stacks-attacks `AGENTS.md`](https://github.com/firestarterpro/stacks-attacks/blob/main/AGENTS.md) (local clone `C:\Templar Archives\Cybernetics Core\stacks-attacks\AGENTS.md`). Registry record: `index/sources/proj-metroplex-pals.md` in stacks-attacks. This file adds only what is specific to this repo.

## This repo
- Purpose: a free Wear OS pixel pet that lives between a Texas ranch and the Dallas metro. Made to be given away.
- This repo is public. No private code, keys, device addresses or personal details in files, pictures or commits, and no `INTERNET` permission. Commit with the GitHub no-reply address.
- Never use the word "Tamagotchi" (a Bandai trademark), StarCraft names or real transit logos in the app or its listing.
- It must stay fun sitting down. Steps are only ever a bonus.
- Plain Android views and Kotlin, no UI libraries. Only `GameView.kt` and `MainActivity.kt` may use Android classes; everything else is tested and previewed on the PC.
- One file per animal in `animals/`. New `Species` go at the end of the list, never in the middle. See "Add a pal" in the README.
- Try things on a watch with the debug build (Pals Demo), never by replacing the real app's data. Taps and swipes over ADB are approved (owner, 2026-12-25), but only while Pals Demo is in front: check before each batch. If the watch is locked, stop and ask the owner to unlock it. Never enter or guess the pattern. `tools/shots.sh` takes pictures without any touches.
- The signing key is outside the repo. Never commit it. Losing it means nobody can update their copy.
