# Watch-phone link speed: Step 1 results

Last updated: 2026-12-25 1:35 PM Central

Step 1 of [the companion prompt](../prompts/phone-companion.md), measured with a throwaway test app that is not in this repo. Its results are here because the shared games are built on them. Pixel Watch 3 and Pixel 10a, both on Android 17, `play-services-wearable` 20.0.1, `MessageClient`, 32-byte messages. Every number was recalculated from the raw files by a separate checker.

## Answer
**Over Bluetooth, yes: fast enough for live control** (under the 100 ms gate). With Bluetooth off, no: live play over the link does not work.

This is message travel time only. No game has been built or played.

## Speed, there and back
| Link | Rate | Median | Slowest 5% take at least | Worst | Lost |
| --- | --- | --- | --- | --- | --- |
| Bluetooth, on the wrist | 10 a second | 66 ms | 139 ms | 237 ms | 0 of 500 |
| Bluetooth, on the wrist | 20 a second | 64 ms | 138 ms | 180 ms | 0 of 500 |
| Bluetooth, on the wrist, 6.7 minutes of play | 20 a second | 68 ms | 155 ms | 230 ms | 0 of 8,066 |
| Bluetooth, on the charger, interrupted | 10 a second | 77 ms | 178 ms | 330 ms | 0 of 500 |
| Bluetooth, on the charger, interrupted | 20 a second | 71 ms | 173 ms | 237 ms | 0 of 500 |
| Bluetooth off, Wi-Fi on, on the charger | 10 a second | 7,353 ms | lost | 9,840 ms | 170 of 500 |
| Bluetooth off, Wi-Fi on, on the charger | 20 a second | 4,931 ms | 8,142 ms | 8,525 ms | 0 of 500 |

- "Lost" means no reply within 10 seconds. The 170 were the last 170 in a row, so they were probably late, not dropped.
- **Bluetooth off, the delay never settles.** The first message took 0.4 seconds. The delay then grew by about 0.27 seconds for every second of play, at both speeds. Sending half as often did not help. The run at 20 a second lost nothing only because it was over in 25 seconds.
- The phone recorded its own Bluetooth as off for every reply in the two Wi-Fi runs.
- **After a pause the link has to wake up.** First messages took 96 to 639 ms across seven Bluetooth runs. In the worst one it took about 0.7 seconds to settle. A pause of about 12 seconds was enough to cause it.
- A tap on the phone buzzed the watch and was confirmed in 85 ms (median of 271 taps, slowest 5% from 181 ms). That came from the phone's log, which was not kept.
- Crown turns reached the phone and set the dot's position. How smooth the dot looks was not measured.

## Watch battery
| 20 messages a second, screen on, tilt sensor on, a buzz every 3 seconds | Average draw | In 15 minutes | In an hour |
| --- | --- | --- | --- |
| With the link | 74 mA | 4.4% | 18% |
| Without the link | 45 mA | 2.7% | 11% |

**Scaled up, not a full 15 minutes:** 6.7 clean minutes with the link, then 4.2 without, one block of each, in that order. The gap is about 29 mA, give or take 10. Percentages use the watch's own gauge, where 1% is 4.15 mAh.

## What this means for the six games
These verdicts come from link speed only.

| Game | Bluetooth on | Bluetooth off |
| --- | --- | --- |
| Trail Drive | Fast enough, if the watch times its own buzzes | **Ruled out** |
| Night Echo | Fast enough, if the watch times its own buzzes | **Ruled out if the phone steers the buzzes.** Possible if the watch gets the moth map at the start; not tested |
| Shy Critter | Fast enough | Unknown |
| Big-Screen Workout | Fast enough, if the phone keeps the beat between pulse updates | Unknown |
| The Spread | Not a live game | Should work through `DataClient`; not tested |
| Postcards | Needs no link | Needs no link |

## Build rules these numbers suggest
1. Check `Node.isNearby` before and during a live game. If it turns false, pause and say "Turn on Bluetooth and keep the watch close". It can stay true for several seconds after Bluetooth goes off, so also pause when replies stop.
2. Let the watch time its own buzzes. The delay usually changes by 13 to 29 ms from one message to the next, and the biggest jump on the wrist was 180 ms.
3. Send the latest total, never the change, and skip old messages. Never let a queue build.
4. Wake the link about a second before the first move, and again after a pause in play.
5. For live control, use 10 to 20 messages a second, the only range tested. 20 was no slower than 10.
6. Only a reply proves the other app is listening. The phone is still found, and sends still succeed, when its app is closed.

## Spoiled runs, and why
- **Both charger runs:** the watch app left the screen (at messages 60 and 96, and at 197), and 116 buzzes from phone taps fired during the first. The wrist runs replaced them. Do not read them as the charger slowing the link.
- **First battery block (with the link):** a phone call took over the watch at message 8,066 of 9,000 and the phone just after. Only the part before that is used.
- **Second battery block (without):** the watch screen was left at message 5,002. Only the part before that is used.
- **Blocks three and four never ran.** The second one stalled while its screen was hidden.
- **First Bluetooth-off attempt:** blocked by that stalled block, so nothing was measured. Bluetooth was off for about 2 minutes, then again for 2 minutes for the real run.

## Not measured
- A full, unbroken 15 minutes of battery use.
- Heart rate, which would use more battery on top.
- Fewer than 10 messages a second, with Bluetooth on or off: whether it saves battery or makes each message slower.
- `DataClient`, which the prompt wants for the pal's state.
- How the crown's dot looks on the phone, distance, and other watches or phones.

## Permissions
Neither app's merged manifest has the internet permission, and the phone app has none at all. Google's docs say messages go through its servers when Bluetooth is off, so the privacy text has to say so.
