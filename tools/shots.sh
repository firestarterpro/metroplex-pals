#!/bin/bash
# Screenshots of the demo app (debug build, installed beside the real one). Usage: tools/shots.sh <watch serial> <home|games|choices|dash|along|bonus>
# Sends no taps or swipes: the app opens each screen itself. A picture is only taken while the demo app is in front.
A=/c/Android/Sdk/platform-tools/adb.exe; S="$1"; SET="${2:-home}"; O="preview/watch-$SET"; mkdir -p "$O"; P=com.firestarterpro.wildellum; D=/data/local/tmp/pals-$SET
export MSYS_NO_PATHCONV=1; G="grub=80;hype=70;rest=60;commute=45"; C="mkdir -p $D; rm -f $D/*.png; input keyevent KEYCODE_WAKEUP; "
show() { C+="am start -W -n $P.demo/$P.MainActivity --es demo '$2;$G' --ef hour $3 --ef act $5 --ez auto true --es open '$6' $7 >/dev/null; sleep $4; if dumpsys window | grep mCurrentFocus | grep -q $P.demo; then screencap -p $D/$1.png; else echo 'SKIPPED $1: another screen is in front'; fi; "; }
if [ "$SET" = home ]; then
  show 01-swap "species=LACY;stage=TEEN" 10 0.9 -1 swap
  show 02-roadrunner "species=ROADRUNNER;stage=ADULT;path=RANCH_HAND" 10 0.8 0.5
  show 03-slider "species=SLIDER;stage=ADULT;path=STREETWISE;zone=METRO" 13 0.8 0.5
  show 04-mustang "species=MUSTANG;stage=ADULT;path=NONE" 18.6 0.3 -1 tap
  show 05-lizard "species=LIZARD;stage=ADULT;path=HYBRID" 15 0.3 -1 tap
  show 06-lacy "species=LACY;stage=ADULT;path=RANCH_HAND" 8 0.8 0.5
  show 07-bunting "species=BUNTING;stage=TEEN" 9 0.8 0.5
  show 08-bobcat "species=BOBCAT;stage=ADULT;path=HYBRID;zone=METRO" 21 0.8 -1
  show 09-kinfolk "species=LONGHORN;stage=ADULT" 12 0.6 -1 brisket
  show 10-favorite "species=LACY;stage=TEEN" 12 0.9 -1 love
elif [ "$SET" = choices ]; then
  A1="species=LACY;stage=ADULT;path=RANCH_HAND"; Z="zone=METRO"
  show 01-start-egg "$A1" 10 0.8 -1 start "--ei pick 0"
  show 02-start-adult "$A1" 10 0.8 -1 start "--ei pick 5"
  show 03-look "species=LONGHORN;stage=KID" 10 0.8 -1 look "--ei pick 6"
  show 04-hat "species=BAT;stage=ADULT;path=HYBRID" 10 0.8 -1 hats "--ei pick 9"
  show 05-scenery "$A1;$Z" 20 0.8 -1 scenery "--ei pick 9"
  show 06-scenery-off "$A1;$Z" 20 0.8 -1 scenery "--ei pick 2"
  show 07-style "$A1;hat=WITCH" 10 0.8 -1 style "--ei pick 2"
  show 08-weather "$A1" 10 0.8 -1 style "--ei pick 4"
  show 09-games "$A1" 10 0.8 -1 games "--ei pick 1"
  show 10-settings "$A1" 10 0.8 -1 settings "--ei pick 2"
  show 11-evening "$A1;$Z;hat=SEASON" 20 0.8 -1 none "--ei md 1031"
  show 12-daytime "$A1;$Z;hat=SEASON" 12 0.8 -1 none "--ei md 1031"
  show 13-off "$A1;$Z" 20 0.8 -1 none "--ei md 1031 --es scenery OFF"
  show 14-always "$A1;hat=SEASON" 12 0.8 -1 none "--ei md 805 --es scenery ALWAYS:WINTER"
  show 15-workout "$A1" 10 4.6 -1 workout "--ei bpm 128"
  show 16-workout-city "species=MUSTANG;stage=ADULT;path=STREETWISE;$Z" 20 4.6 -1 workout "--ei bpm 164 --ei md 805"
  show 17-no-pulse "species=ROADRUNNER;stage=TEEN" 10 4.6 -1 workout
  show 18-menu "$A1" 10 0.8 -1 menu "--ei pick 3"
  show 19-stats "$A1;workouts=3;workoutMin=71" 10 0.8 -1 stats
  show 20-night-light "$A1" 12 0.8 -1 none "--es light NIGHT"
elif [ "$SET" = bonus ]; then
  show menu "species=LACY;stage=ADULT" 10 0.8 -1 bonuses
  for i in 0 2 4 7 10 11 13 14 19 21 22 24 25 26 28; do show "$(printf %02d $i)" "species=FOX;stage=ADULT" 13 2 -1 bonus "--ei pick $i"; done
elif [ "$SET" = along ]; then # What the watch shows while a game is open on the phone. Nothing has to be sent.
  for i in 0 12 30 47 66 80; do show "woods-$i" "species=LACY;stage=ADULT;path=RANCH_HAND" 20 2.5 -1 along "--ei pick $i"; done
  show trail "species=LONGHORN;stage=ADULT;path=RANCH_HAND" 20 2.5 -1 alongtrail
elif [ "$SET" = dash ]; then
  A1="species=LACY;stage=ADULT;path=RANCH_HAND"; Z="zone=METRO"
  show 01-calm "$A1" 10 4 -1 workout "--ei bpm 82"
  show 02-pulse-104 "$A1" 10 5 -1 workout "--ei bpm 104"
  show 03-steps-only "species=ROADRUNNER;stage=ADULT;path=RANCH_HAND" 10 6 -1 workout "--ef pace 2.5"
  show 04-turbo "species=MUSTANG;stage=ADULT;path=STREETWISE;$Z" 20 5 -1 workout "--ei bpm 124 --ei md 805"
  show 05-on-fire "species=BUNTING;stage=ADULT;path=HYBRID" 10 5 -1 workout "--ei bpm 150"
  show 06-near "$A1" 10 4.1 -1 workout "--ei bpm 130 --ef pace 11"
  show 07-wind-up "species=BOBCAT;stage=TEEN" 10 4.9 -1 workout "--ei bpm 130 --ef pace 11"
  show 08-launch "species=ARMADILLO;stage=ADULT;path=RANCH_HAND" 10 6.1 -1 workout "--ei bpm 130 --ef pace 11"
  show 09-after "species=BAT;stage=ADULT;path=HYBRID;$Z" 20 9.5 -1 workout "--ei bpm 118 --ef pace 11 --ei md 805"
  show 10-longhorn "species=LONGHORN;stage=ADULT;path=RANCH_HAND" 18.6 5 -1 workout "--ei bpm 140"
else
  for g in ARMADILLO LONGHORN BAT ROADRUNNER SLIDER MUSTANG LIZARD LACY BUNTING BOBCAT FOX JACKALOPE; do z=RANCH; case $g in ROADRUNNER|LACY|LONGHORN) z=METRO;; esac; h=11; [ $g = BAT ] && h=20
    show "$g" "species=$g;stage=TEEN;zone=$z" $h 3.4 -1 game; done
fi
timeout 100 $A -s "$S" shell "$C"; rm -f "$O"/*.png; $A -s "$S" exec-out "cd $D && tar cf - *.png" | tar xf - -C "$O"
python - "$O" <<'PY'
import glob, sys
from PIL import Image, ImageDraw
fs = sorted(glob.glob(sys.argv[1] + "/*.png")); C = 300; W = 5
im = Image.new("RGB", (W * C, -(-len(fs) // W) * (C + 18)), (60, 60, 70)); d = ImageDraw.Draw(im)
for i, f in enumerate(fs):
    x, y = i % W * C, i // W * (C + 18); im.paste(Image.open(f).convert("RGB").resize((C - 6, C - 6)), (x + 3, y + 16)); d.text((x + 4, y + 2), f.replace("\\", "/").split("/")[-1], fill="white")
im.save(sys.argv[1] + "-sheet.png"); print(len(fs), "screens")
PY
