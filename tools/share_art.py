"""Shares art between the watch, phone and website versions.
  share_art.py pals <website sprites folder>      pals drawn by ShareArtTest -> website sprite strips
  share_art.py wild <website playable folder>     website animals, frames and icons -> phone assets
"""
import json, pathlib, re, shutil, subprocess, sys
import numpy as np
from PIL import Image

root = pathlib.Path(__file__).resolve().parent.parent
def pals(out):
    for t in sorted((root / "preview/web").glob("pal-*.txt")):
        head, *rows = t.read_text().splitlines(); w, h, n, fx, fy = map(int, head.split()); im = Image.frombytes("RGBA", (w * n, h), t.with_suffix(".rgba").read_bytes())
        cells = [im.crop((i * w, 0, i * w + w, h)) for i in range(n)]; box = [c.getbbox() for c in cells]
        l = min(b[0] for b in box); r = max(b[2] for b in box); u = min(b[1] for b in box); d = max(max(b[3] for b in box), fy + 1)
        half = max(fx - l, r - fx); l, r = fx - half, fx + half                                 # keep the feet in the middle, because the website turns sprites round there
        o = Image.new("RGBA", ((r - l) * n, d - u))
        for i, c in enumerate(cells): o.paste(c.crop((l, u, r, d)), (i * (r - l), 0))
        o.save(out / f"{t.stem}.png", optimize=True)
        tags = {k: [int(x) for x in v] for k, *v in (row.split() for row in rows)}
        (out / f"{t.stem}.json").write_text(json.dumps({"id": t.stem, "cw": r - l, "ch": d - u, "n": n, "tags": tags, "feet": [fx - l, fy - u], "note": "drawn by Metroplex Pals tools/share_art.py"}))
        print(t.stem, r - l, d - u, n)

def line(m): return " ".join(map(str, [m["id"], m["cw"], m["ch"], *(m.get("feet") or [m["cw"] // 2, m["ch"] - 1])])) + " " + " ".join(f"{k}={','.join(map(str, v))}" for k, v in m["tags"].items() if k != "note")
def wild(src):
    """The animals go to the shared core, because the watch shows them too. Frames, icons, scenery and the pixel font are only for the phone."""
    core = root / "core/src/main/resources/wild"; phone = root / "phone/src/main/assets/art"; core.mkdir(parents=True, exist_ok=True); phone.mkdir(parents=True, exist_ok=True); sp = src / "art/sprites"
    subprocess.run(["node", str(root / "tools/share_wild.mjs"), str(src), str(core / "wild.tsv")], check=True)
    def copy(ids, to):
        rows = []
        for i in ids: shutil.copyfile(sp / f"{i}.png", to / f"{i}.png"); rows.append(line(json.loads((sp / f"{i}.json").read_text())))
        return rows
    rows = copy([r.split("\t")[0] for r in (core / "wild.tsv").read_text("utf8").splitlines() if not r.startswith("#")], core)
    sheet = Image.open(src / "art/animals.webp").convert("RGBA")                               # the owner's fox, deer, owl and rabbit, at one pixel per art pixel
    for r, (name, k) in enumerate((("fox", 83), ("deer", 94), ("owl", 66), ("rabbit", 58))):
        cells = []
        for c in range(8):
            a = np.array(sheet.crop((c * 326, r * 326, c * 326 + 326, r * 326 + 326)).resize((k, k), Image.BOX)); a[..., 3] = (a[..., 3] > 120) * 255; a[a[..., 3] == 0] = 0; cells.append(Image.fromarray(a))
        box = [c.getbbox() for c in cells]; l = min(b[0] for b in box); u = min(b[1] for b in box); d = max(b[3] for b in box); half = max(k // 2 - l, max(b[2] for b in box) - k // 2); w = half * 2
        o = Image.new("RGBA", (w * 8, d - u)); [o.paste(c.crop((k // 2 - half, u, k // 2 + half, d)), (i * w, 0)) for i, c in enumerate(cells)]; o.save(core / f"{name}.png", optimize=True)
        rows.append(line({"id": name, "cw": w, "ch": d - u, "tags": {"idle": [0, 0, 1, 2], "move": [4, 5, 6, 7]}, "feet": [half, d - u - 1]}))
    (core / "strips.txt").write_text("\n".join(rows) + "\n")
    ids = [f.stem for f in sorted(sp.glob("*.json")) if f.stem.startswith(("ui-", "bg-", "city-"))] + ["prop-den", "brazil-nut-tree", "strangler-fig", "walking-palm-myth", "ancient-cacao", "marble-berry", "titan-arum", "fox-cherry-eugenia", "foxfire-mushroom"]
    (phone / "strips.txt").write_text("\n".join(copy(ids, phone)) + "\n"); shutil.copyfile(src / "art/ui/fieldnote.ttf", phone / "fieldnote.ttf")
    names = re.search(r"ICONS = (\[.*?\])", (src / "src/icons.js").read_text("utf8")).group(1); (phone / "icons.txt").write_text(" ".join(json.loads(names)))
    print(len(rows), "animals,", len(ids), "frames and backdrops")

if __name__ == "__main__":
    {"pals": pals, "wild": wild}[sys.argv[1]](pathlib.Path(sys.argv[2]))
