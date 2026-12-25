"""Draws the launcher icons. Edit the shapes here, then run: python tools/icon/icon.py
Android cuts the middle 72 of 108 units out of each layer, so the picture fills the whole circle. Needs Chrome or Edge for the drawing."""
import pathlib, subprocess, sys, tempfile
from PIL import Image, ImageDraw

root = pathlib.Path(__file__).resolve().parents[2]
INK = "#1B0A3F"


def flip(s): return f'{s}<g transform="translate(1080 0) scale(-1 1)">{s}</g>'


CITY = "M0 1080V470H196V430H232V372L256 318L280 372V430H292V352H336V470H770V452H806L808 428A40 40 0 1 1 828 428L830 452H1080V1080Z"
LIT = "".join(f'<rect x="{x}" y="{y}" width="11" height="15" fill="#FFE45C"/>' for x, y in ((246, 392), (262, 420), (304, 376), (304, 410), (320, 392))) + "".join(f'<circle cx="{x}" cy="{y}" r="6" fill="#23E0D0"/>' for x, y in ((794, 396), (818, 384), (842, 396), (818, 408)))
SKY = f'''<defs><linearGradient id="s" x1="0" y1="0" x2="0" y2="1"><stop offset=".14" stop-color="#22105C"/><stop offset=".42" stop-color="#8A1E9C"/><stop offset=".62" stop-color="#FF3D81"/><stop offset=".78" stop-color="#FF9A3C"/></linearGradient>
<linearGradient id="u" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFE45C"/><stop offset=".55" stop-color="#FF8F3A"/><stop offset="1" stop-color="#FF2E7E"/></linearGradient></defs>
<rect width="1080" height="1080" fill="url(#s)"/><circle cx="540" cy="500" r="300" fill="#FF4F8B" opacity=".45"/><circle cx="540" cy="500" r="258" fill="url(#u)"/>
<path d="{CITY}" fill="#2A0F5E"/>{LIT}'''

WING = "M400 610C330 520 250 470 120 452C152 520 158 566 140 640C190 622 232 634 262 690C296 660 340 668 366 716C384 700 404 700 430 716Z"
EAR = "M372 520C322 440 306 350 330 262C404 304 458 372 486 452Z"
EARIN = "M392 494C354 432 342 376 350 316C398 350 432 396 452 446Z"
HEAD = "M540 428C672 428 762 506 762 622C762 738 668 806 540 806C412 806 318 738 318 622C318 506 412 428 540 428Z"
BRIM = "M318 420C300 402 322 380 350 392C400 414 456 424 540 424C624 424 680 414 730 392C758 380 780 402 762 420C716 474 632 494 540 494C448 494 364 474 318 420Z"
CROWN = "M420 440C424 370 434 306 462 280C486 260 512 284 540 284C568 284 594 260 618 280C646 306 656 370 660 440C584 458 496 458 420 440Z"
BAND = "M421 400C500 418 580 418 659 400L661 446C584 464 496 464 419 446Z"
MUZZLE = "M540 652C610 652 652 684 652 724C652 770 606 800 540 800C474 800 428 770 428 724C428 684 470 652 540 652Z"
NOSE = "M508 668C508 652 572 652 572 668C572 688 552 700 540 700C528 700 508 688 508 668Z"
SMILE = "M474 716C492 742 520 744 540 722C560 744 588 742 606 716"
FANG = "M492 736L518 737L506 768Z"

EYE = f'''<ellipse cx="440" cy="608" rx="62" ry="70" fill="{INK}"/><ellipse cx="440" cy="612" rx="47" ry="54" fill="#23E0D0"/><ellipse cx="446" cy="614" rx="32" ry="42" fill="{INK}"/>'''
SHINE = '<circle cx="{}" cy="592" r="16" fill="#fff"/><circle cx="{}" cy="636" r="8" fill="#fff"/>'
BAT = f'''<defs><linearGradient id="f" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#A56BFF"/><stop offset="1" stop-color="#6A35D6"/></linearGradient>
<linearGradient id="h" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFDF4"/><stop offset="1" stop-color="#FFD9A0"/></linearGradient></defs>
<g stroke="{INK}" stroke-width="20" stroke-linejoin="round" stroke-linecap="round">{flip(f'<path d="{WING}" fill="#8450F2"/><path d="M394 612C330 560 270 540 200 530M330 580L262 684M366 604L366 700" fill="none" stroke-width="11"/><path d="{EAR}" fill="#8A4DF0"/><path d="{EARIN}" fill="#FF6FA8" stroke="none"/>')}
<path d="{HEAD}" fill="url(#f)"/></g>
<path d="{MUZZLE}" fill="#E9D3FF"/>{flip(EYE)}{SHINE.format(428, 462)}{SHINE.format(622, 656)}{flip('<ellipse cx="374" cy="700" rx="30" ry="18" fill="#FF6FA8" opacity=".75"/>')}
<path d="{SMILE}" fill="none" stroke="{INK}" stroke-width="13" stroke-linecap="round" stroke-linejoin="round"/>{flip(f'<path d="{FANG}" fill="#fff" stroke="{INK}" stroke-width="7" stroke-linejoin="round"/>')}<path d="{NOSE}" fill="{INK}"/>
<g stroke="{INK}" stroke-width="20" stroke-linejoin="round"><path d="{CROWN}" fill="url(#h)"/><path d="{BRIM}" fill="url(#h)"/></g><path d="{BAND}" fill="#12C9BC" stroke="{INK}" stroke-width="10" stroke-linejoin="round"/><path d="M540 404L556 430L540 456L524 430Z" fill="#FFE45C"/>'''

# The demo is the same bat as a builder's drawing, so the two can never be mixed up.
GRID = "".join(f'<path d="M{i} 0V1080M0 {i}H1080" stroke="#fff" stroke-opacity="{.28 if i % 180 == 0 else .12}" stroke-width="5"/>' for i in range(0, 1081, 60))
PLAN = f'<rect width="1080" height="1080" fill="#0B63D8"/>{GRID}'


def lines(w, fill): return f'''<g stroke="#fff" stroke-width="{w}" stroke-linejoin="round" stroke-linecap="round" fill="{fill}">{flip(f'<path d="{WING}"/><path d="{EAR}"/>')}<path d="{HEAD}"/>{flip('<ellipse cx="440" cy="600" rx="50" ry="58"/>')}<path d="{CROWN}"/><path d="{BRIM}"/></g>{flip('<ellipse cx="446" cy="602" rx="24" ry="32" fill="#fff"/>')}'''


DEMO = lines(18, "#0B63D8") + f'''<g transform="rotate(-8 540 740)"><rect x="60" y="676" width="960" height="128" fill="#FFD21F" stroke="{INK}" stroke-width="16"/>
<text x="540" y="780" font-family="Arial Black, Arial" font-weight="900" font-size="112" letter-spacing="8" text-anchor="middle" fill="{INK}">DEMO</text></g>'''
# One color for phones that tint every icon to match the wallpaper.
MONO = f'''<defs><mask id="m"><rect width="1080" height="1080" fill="#fff"/>{flip('<ellipse cx="440" cy="608" rx="50" ry="58" fill="#000"/>')}<path d="{SMILE}" fill="none" stroke="#000" stroke-width="18" stroke-linecap="round"/><path d="{NOSE}" fill="#000"/><path d="M318 420C364 474 448 494 540 494C632 494 716 474 762 420" fill="none" stroke="#000" stroke-width="22"/><path d="{CROWN}" fill="#fff" stroke="#000" stroke-width="22"/><path d="M400 432H680V470H400Z" fill="#fff"/></mask></defs>
<g mask="url(#m)" fill="#fff">{flip(f'<path d="{WING}"/><path d="{EAR}"/>')}<path d="{HEAD}"/><path d="{CROWN}"/><path d="{BRIM}"/></g>'''

MONODEMO = f'''<defs><mask id="d"><rect width="1080" height="1080" fill="#fff"/><g transform="rotate(-8 540 740)"><rect x="60" y="656" width="960" height="168" fill="#000"/><rect x="60" y="676" width="960" height="128" fill="#fff"/><text x="540" y="780" font-family="Arial Black, Arial" font-weight="900" font-size="112" letter-spacing="8" text-anchor="middle" fill="#000">DEMO</text></g></mask></defs>
<g mask="url(#d)">{MONO}<g transform="rotate(-8 540 740)"><rect x="60" y="676" width="960" height="128" fill="#fff"/></g></g>'''


def low(s): return f'<g transform="translate(-10.8 18) scale(1.02)">{s}</g>'  # sits a little lower and larger


def draw(svg, size, box="0 0 1080 1080"):
    exe = next(p for p in (r"C:\Program Files\Google\Chrome\Application\chrome.exe", r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe", r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe") if pathlib.Path(p).exists())
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as t:
        t = pathlib.Path(t); (t / "i.html").write_text(f'<body style="margin:0"><svg xmlns="http://www.w3.org/2000/svg" style="display:block" width="{size}" height="{size}" viewBox="{box}">{svg}</svg>', "utf8")
        subprocess.run([exe, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--user-data-dir={t / 'u'}", "--default-background-color=00000000", f"--window-size={size},{size + 200}", f"--screenshot={t / 'i.png'}", (t / "i.html").as_uri()], check=True, capture_output=True, timeout=40)
        return Image.open(t / "i.png").convert("RGBA").crop((0, 0, size, size))


def circle(*layers):
    im = Image.new("RGBA", layers[0].size)
    for l in layers: im.alpha_composite(l)
    k = im.width // 6; im = im.crop((k, k, im.width - k, im.width - k)); m = Image.new("L", (im.width * 4,) * 2); ImageDraw.Draw(m).ellipse((0, 0, im.width * 4 - 1, im.width * 4 - 1), fill=255); im.putalpha(m.resize(im.size, Image.LANCZOS)); return im


if __name__ == "__main__":
    from concurrent.futures import ThreadPoolExecutor
    with ThreadPoolExecutor(3) as pool: sky, bat, plan, demo, mono, monodemo = pool.map(lambda s: draw(s, 864), (SKY, low(BAT), PLAN, DEMO, low(MONO), MONODEMO))
    if len(sys.argv) > 1:  # python tools/icon/icon.py <folder>: only look at them
        out = pathlib.Path(sys.argv[1]); sheet = Image.new("RGB", (1240, 760), (236, 236, 240)); x = 20
        for c in (circle(sky, bat), circle(plan, demo)):
            sheet.paste(c, (x, 20), c); y = x
            for s in (144, 84, 48): i = c.resize((s, s), Image.LANCZOS); sheet.paste(i, (y, 610), i); y += s + 20
            x += 610
        for m, x in ((mono, 360), (monodemo, 980)): c = circle(Image.new("RGBA", m.size, (40, 60, 110, 255)), m).resize((144, 144), Image.LANCZOS); sheet.paste(c, (x, 610), c)
        sheet.save(out / "icons.png"); sys.exit()
    res = root / "app/src/main/res/drawable-nodpi"; dbg = root / "app/src/debug/res/drawable-nodpi"; dbg.mkdir(parents=True, exist_ok=True)
    for im, p in ((sky, res / "launcher_back.png"), (bat, res / "launcher_front.png"), (mono, res / "launcher_mono.png"), (plan, dbg / "launcher_back.png"), (demo, dbg / "launcher_front.png"), (monodemo, dbg / "launcher_mono.png")): im.resize((432, 432), Image.LANCZOS).save(p, optimize=True)
