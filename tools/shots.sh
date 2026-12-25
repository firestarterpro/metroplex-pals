#!/bin/bash
# Screenshots of the demo app (debug build, installed beside the real one). Usage: tools/shots.sh <watch serial> <home|games>
# Sends no taps or swipes: the app opens each screen itself. A picture is only taken while the demo app is in front.
A=/c/Android/Sdk/platform-tools/adb.exe; S="$1"; SET="${2:-home}"; O="preview/watch-$SET"; mkdir -p "$O"; P=com.firestarterpro.metroplexpals; D=/data/local/tmp/pals-$SET
export MSYS_NO_PATHCONV=1; G="grub=80;hype=70;rest=60;commute=45"; C="mkdir -p $D; rm -f $D/*.png; input keyevent KEYCODE_WAKEUP; "
show() { C+="am start -W -n $P.demo/$P.MainActivity --es demo '$2;$G' --ef hour $3 --ef act $5 --ez auto true --es open '$6' >/dev/null; sleep $4; if dumpsys window | grep mCurrentFocus | grep -q $P.demo; then screencap -p $D/$1.png; else echo 'SKIPPED $1: another screen is in front'; fi; "; }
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
else
  for g in ARMADILLO LONGHORN BAT ROADRUNNER SLIDER MUSTANG LIZARD LACY BUNTING BOBCAT; do z=RANCH; case $g in ROADRUNNER|LACY|LONGHORN) z=METRO;; esac; h=11; [ $g = BAT ] && h=20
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
