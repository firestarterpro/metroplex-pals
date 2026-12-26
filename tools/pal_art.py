"""Turns the owner's Meta AI pictures into the pals' sprites, at one pixel per game pixel, for every age.
  pal_art.py <folder with one folder of eight PNG poses per pal>   -> core/src/main/resources/pals/<pal>.png and .txt
Positions below are in art pixels inside a 100 x 70 cell: the picture is centred, its lowest pixel on row 66, facing left as Meta drew it.
"""
import pathlib, sys
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from PIL import Image, ImageDraw

root = pathlib.Path(__file__).resolve().parent.parent; out = root / "core/src/main/resources/pals"
AGES = {"BABY": .59, "KID": .73, "TEEN": .87, "ADULT": 1.0}
POSES = ["stand", "walk1", "walk2", "fast", "act", "trick", "rest", "asleep"]
INK = (27, 20, 32)
# folder, source pixels per art pixel, middle of the feet for each pose (None follows the eye), eyes when standing (x, y, rx, ry), lid colour or None,
# eye or head position for each later pose, hat (x, y, half width) with any pose that needs its own, and where a collar goes
PALS = {
 "armadillo": ("armadillo", 8.2, [51, 50, 50, 51, 51, 51], [(32, 46.3, 4.6, 4.2)], None, dict(fast=(25.5, 52.3), act=(29.3, 50), rest=(43.5, 32.5)), (31.5, 38.5, 6), dict(trick=0, asleep=(36, 45.5)), {}),
 "longhorn": ("texas_longhorn", 7.4, [55, 52, 56, 49, 48, 52], [(41.8, 32.4, 4.4, 4.2)], None, dict(fast=(30, 45.5), act=(41.3, 54.3), rest=(43.3, 31)), (40, 22, 7), dict(trick=(36.5, 25.5), asleep=(43, 43.5)), {}),
 "bat": ("bat", 8.0, [48.8, 50, 45, 49, 48.8, 50], [(43, 40, 4.2, 4.2), (54.6, 40, 4.2, 4.2)], None, dict(fast=(49.6, 47), act=(39.5, 37), rest=(43, 41.5)), (48.8, 29.5, 8), dict(trick=0, asleep=0), {}),
 "roadrunner": ("roadrunner", 8.2, [48, 46, 53, 47, 50, 50], [(32, 32.8, 2.6, 3.2)], (240, 112, 32), dict(fast=(24.5, 43.3), act=(29.3, 53.5), trick=(32.3, 33), rest=(41.5, 34)), (34.5, 28, 6), dict(act=(29, 46.5), asleep=0), {}),
 "slider": ("red_eared_slider_turtle", 7.8, [52, 50, 52, 51, 51, 50], [(26.6, 43.3, 3.8, 3.8)], None, dict(fast=(22.3, 48.7), act=(27, 30), trick=(27.3, 47), rest=(27, 45.5)), (27, 38.4, 6), dict(asleep=(28, 47.5)), {}),
 "mustang": ("mustang_horse", 7.6, [49, 48, 49, 52, 50, 50], [(32.8, 33.6, 4, 4)], None, dict(fast=(23.8, 45), rest=(40.5, 30)), (33.5, 22, 6), dict(act=(40, 21), trick=(43.5, 11.5), asleep=(33, 41)), dict(stand=(39.5, 42.5, 7), rest=(45, 40, 7), act=(38, 38, 7))),
 "lizard": ("texas_horned_lizard", 8.0, [51, 50, 50, 51, 50, 50], [(27.8, 46.6, 4.2, 4.2)], None, dict(fast=(22, 48.5), act=(25, 54.5), trick=(28.6, 39.3), rest=(33, 48.5)), (28.5, 39.8, 6), dict(asleep=(31, 48.5)), {}),
 "lacy": ("blue_lacy_dog", 7.6, [50, 49, 51, 48, 50, 50], [(31.9, 32, 4.3, 4.3)], None, dict(fast=(25.3, 44.4), act=(28.6, 34.3), rest=(42.5, 28)), (33.5, 22.4, 6.5), dict(trick=0, rest=(42.5, 21.6), asleep=(38, 46)), dict(stand=(37, 40, 6), act=(34.5, 42, 6), rest=(43.5, 37.5, 6.5))),
 "bunting": ("painted_bunting", 8.4, [46, 46, 44, 45, 48, 50], [(35.6, 32, 3.4, 3.4)], (204, 36, 52), dict(fast=(23, 49.5), act=(38.6, 29.2), trick=(33.6, 32), rest=(40, 38.6)), (37.5, 24, 7), dict(asleep=(36, 42)), {}),
 "bobcat": ("bobcat", 7.4, [52, 50, 50, 50, 50, 50], [(35.8, 34.3, 4, 4)], (222, 152, 80), dict(fast=(25, 44.3), act=(33.8, 44.7), rest=(39.5, 28.5)), (36.5, 25.5, 6.5), dict(trick=(33.5, 36), asleep=(37, 41.5)), dict(stand=(40.5, 45.3, 6.5), rest=(41.5, 37.5, 6.5))),
 "jackalope": ("jackalope", 7.2, [50, 48, 47, 50, 47, 48], [(35, 35.3, 3.3, 3.5)], (152, 152, 152), dict(fast=(23.5, 46), act=(45.7, 23.3), trick=(31.7, 21.8), rest=(39, 34)), (37, 29.3, 6), dict(asleep=(32, 47)), dict(stand=(38, 43.5, 6.5), act=(48.5, 32, 6), rest=(41, 41.5, 6.5))),
 "fox": ("fox", 7.2, [47, 44, 46, 46, 50, 50], [(31, 33.7, 4.2, 4)], (200, 66, 48), dict(fast=(21, 43.5), act=(28.8, 43.8), trick=(25.7, 45), rest=(40, 28.5)), (32, 24.5, 6.5), dict(trick=(23.5, 35.5), asleep=(37, 43)), dict(stand=(35, 43.5, 6.5), rest=(42, 38.5, 6.5))),
}
# Young longhorns get short horns. Everything left of L and right of R above these rows is horn, and shrinks towards the head: L, its row, R, its row, root row.
HORNS = {"stand": (31, 27, 47, 28.6, 25), "walk1": (29.6, 28, 45.4, 29.6, 26), "walk2": (29.6, 28, 44.6, 29.4, 26), "fast": (22, 37, 35.4, 40, 36), "rest": (34, 25.6, 50.5, 27.4, 24)}
GROWN = {"BABY": .34, "KID": .52, "TEEN": .76}
# Young jackalopes get small antlers. The poses that share one head are moved copies of the first. For each head: the far ear behind the antlers, the top of the head,
# the two roots, which way the antlers point, and what to clear before drawing them again. All in the source picture's own pixels.
ANTLERS = {
 "stand": dict(ear=[(202, 280), (194, 240), (195, 200), (205, 168), (222, 152), (238, 153), (247, 168), (246, 205), (240, 245), (234, 280)], brow=[(152, 288), (166, 279), (205, 274), (236, 276)], roots=[(181, 276), (213, 279)], up=(0, -1),
               clear=[(110, 130), (250, 130), (258, 160), (250, 200), (243, 240), (236, 276), (166, 276), (150, 285), (110, 268)]),
 "fast": dict(ear=[(142, 352), (168, 326), (212, 302), (250, 290), (280, 291), (283, 311), (260, 324), (215, 332), (176, 348)], brow=[(98, 358), (128, 350), (155, 348), (178, 344)], roots=[(127, 350), (149, 358)], up=(.7, -.72),
              clear=[(70, 240), (300, 240), (292, 314), (268, 318), (215, 328), (178, 340), (150, 350), (104, 350), (88, 340)]),
 "trick": dict(ear=[(200, 184), (222, 142), (252, 106), (285, 89), (314, 91), (320, 110), (302, 134), (264, 150), (232, 176)], brow=[(152, 192), (170, 181), (205, 177), (236, 176)], roots=[(187, 178), (212, 186)], up=(.55, -.83),
               clear=[(120, 50), (330, 50), (326, 128), (304, 137), (262, 148), (234, 172), (210, 180), (172, 180), (140, 184)]),
 "asleep": dict(ear=[(206, 414), (216, 386), (242, 365), (286, 350), (318, 350), (316, 366), (290, 386), (256, 401), (228, 414)], brow=[(158, 422), (176, 412), (205, 404), (216, 386)], roots=[(192, 408), (216, 424)], up=(.72, -.7), clear=None),
}
# Speed lines Meta drew behind the bat; the game draws its own.
WIPE = {("bat", "fast"): [[(24, 28), (36.6, 28), (36.6, 38), (31, 36.6), (24, 34)], [(11, 45), (31.5, 45.5), (31.5, 62), (11, 62)]]}

def load(f):
    a = np.asarray(Image.open(f).convert("RGBA")).astype(int).copy(); r, g, b = a[..., 0], a[..., 1], a[..., 2]
    a[..., 3] = (a[..., 3] > 128) & ~((np.minimum(r, b) - g > 95) & (abs(r - b) < 70) & (np.minimum(r, b) > 150)); return a    # leftover magenta is background
def gold(a):
    """The antlers, but not the amber eyes: the biggest golden patches above the eye line."""
    r, g, b = a[..., 0], a[..., 1], a[..., 2]; m = (a[..., 3] > 0) & (r - b > 45) & (r >= g) & (g - b > 18) & (g < r * .82) & (r < 236)
    ys = np.where(a[..., 3] > 0)[0]; m[int(ys.min() + (137 if np.ptp(ys) > 380 else 105)):] = False; return m
def grow(m, n):
    for _ in range(n): q = np.pad(m, 1); m = q[1:-1, 1:-1] | q[:-2, 1:-1] | q[2:, 1:-1] | q[1:-1, :-2] | q[1:-1, 2:]
    return m
def antlers(a, q, age, b, dx, dy):
    """The same picture with the antlers of a baby (two nubs), a kid (one fork) or a teen (nearly full size). b is how many source pixels become one game pixel."""
    t = ANTLERS[q if q in ANTLERS else "stand"]; at = lambda pts: [(x + dx, y + dy) for x, y in pts]; m = gold(a); grey = (152, 152, 152); far = (112, 109, 126); ink = INK
    tooth = grow(m, 7) & (a[..., 3] > 0) & (m | (a[..., :3].sum(-1) < 150)); old = a.copy(); a = a.copy()
    im = Image.new("L", a.shape[1::-1]); d = ImageDraw.Draw(im); area = np.zeros(m.shape, bool)
    if t["clear"]: d.polygon(at(t["clear"]), fill=1); area = np.asarray(im) > 0; a[area] = 0
    left = grow(m, 6) & ~area
    if t["clear"] is None:                                                                              # asleep: the antlers lie over the back
        ys, xs = np.where(left); out_ = xs < 206 + dx; a[ys[out_], xs[out_]] = 0; a[ys[~out_], xs[~out_]] = (*grey, 255)
    else: a[left & (a[..., 3] > 0)] = (*grey, 255)
    im = Image.fromarray(a.astype(np.uint8), "RGBA"); d = ImageDraw.Draw(im); ear = at(t["ear"]); wide = int(round(b * 1.05))
    d.polygon(ear, fill=(*far, 255)); mid = len(ear) // 2; d.polygon(ear[mid - 2:mid + 2], fill=(46, 46, 68, 255)); d.line(ear, fill=(*ink, 255), width=wide, joint="curve")
    d.line(at(t["brow"]), fill=(*ink, 255), width=wide, joint="curve")
    if age == "TEEN":
        g = .8; rx, ry = np.mean(at(t["roots"]), 0) + (0, 8); yy, xx = np.mgrid[0:a.shape[0], 0:a.shape[1]]; sx = np.round(rx + (xx - rx) / g).astype(int); sy = np.round(ry + (yy - ry) / g).astype(int)
        ok = (sx >= 0) & (sx < a.shape[1]) & (sy >= 0) & (sy < a.shape[0]); pick = np.zeros(m.shape, bool); pick[ok] = tooth[sy[ok], sx[ok]]; a = np.asarray(im).astype(int).copy(); a[pick] = old[sy[pick], sx[pick]]; return a
    roots = np.array(at(t["roots"]), float); roots = roots.mean(0) + (roots - roots.mean(0)) * (1.35 if age == "BABY" else 1.25); ux, uy = t["up"]; tall = (2.6 if age == "BABY" else 5.6) * b
    lean = lambda n: (ux * np.cos(n) - uy * np.sin(n), ux * np.sin(n) + uy * np.cos(n))
    for wide, colors in ((3.3 * b, (ink, ink)), ((1.7 if age == "BABY" else 1.2) * b, ((146, 90, 26), (206, 146, 44)))):
        for (x, y), c, turn in zip(roots, colors, (-.5, .12) if age == "KID" else (0, 0)):
            line = lambda *v: d.line(v, fill=(*c, 255), width=int(round(wide))); o = 0 if c != ink else b * .9; vx, vy = lean(turn); line(x - vx * 3, y - vy * 3, x + vx * (tall + o), y + vy * (tall + o))
            if age == "KID": k = tall * .45; fx, fy = x + vx * k, y + vy * k; wx, wy = lean(turn - 1.15); line(fx, fy, fx + wx * (2.2 * b + o), fy + wy * (2.2 * b + o))
    return np.asarray(im).astype(int)
def palette(frames, n=30):
    px = np.concatenate([a[a[..., 3] > 0][:, :3][::37] for a in frames]).astype(np.uint8)
    im = Image.fromarray(px.reshape(1, -1, 3)).quantize(n, method=Image.MEDIANCUT, kmeans=4); used = max(im.getdata()) + 1
    return np.array(im.getpalette()[:used * 3]).reshape(-1, 3)
def index(a, p):
    i = np.stack([((a[..., :3] - c) ** 2).sum(-1) for c in p]).argmin(0); i[a[..., 3] == 0] = -1; return i
def shrink(i, p, b, x, y, w, h):
    """The commonest colour in each b x b block, with a little extra weight for dark lines."""
    n = len(p); ys, xs = np.where(i >= 0); u = np.floor((xs + .5 - x) / b).astype(int); v = np.floor((ys + .5 - y) / b).astype(int); ok = (u >= 0) & (u < w) & (v >= 0) & (v < h)
    many = np.bincount((v[ok] * w + u[ok]) * n + i[ys[ok], xs[ok]], minlength=w * h * n).reshape(h, w, n); arg = (many * np.where(p.sum(1) < 180, 1.15, 1)).argmax(-1)
    arg[many.sum(-1) < b * b * .5] = -1; return arg
def edge(g, p, ink):
    """Closes the dark outline wherever shrinking left a gap in it."""
    on = np.pad(g >= 0, 1); hit = (g >= 0) & ~(on[:-2, 1:-1] & on[2:, 1:-1] & on[1:-1, :-2] & on[1:-1, 2:]); g[hit & (p[g].sum(-1) > 200)] = ink; return g
def face(g, eyes, kind, lid, ink):
    """Paints closed, glad or sad eyes over the open ones."""
    im = Image.fromarray(g.astype(np.int32)); d = ImageDraw.Draw(im)
    for n, (x, y, rx, ry) in enumerate(eyes):
        side = -1 if len(eyes) == 2 and n == 0 else 1                                                 # a sad brow is high on the nose side
        yy, xx = np.mgrid[0:g.shape[0], 0:g.shape[1]]; inside = ((xx + .5 - x) / (rx + .35)) ** 2 + ((yy + .5 - y) / (ry + .35)) ** 2 <= 1
        if kind == "sad": inside &= yy + .5 < y - ry * .15
        for j, i in zip(*np.where(inside & (g >= 0))): im.putpixel((int(i), int(j)), int(lid))
        w = max(1.6, rx * .7); cx, cy = x - .5, y - .5; q = lambda *v: [int(round(k)) for k in v]
        if kind == "blink": d.line(q(cx - w, cy, cx - w * .4, cy + 1, cx + w * .4, cy + 1, cx + w, cy), fill=int(ink))
        if kind == "glad": d.line(q(cx - w, cy + 1, cx - w * .3, cy - .6, cx + w * .3, cy - .6, cx + w, cy + 1), fill=int(ink))
        if kind == "sad": d.line(q(cx - side * w * 1.2, cy - ry * .35 - .6, cx + side * w * 1.2, cy + .3), fill=int(ink))
    return np.asarray(im).astype(int)
def follow(a, b, x, y, unit):
    """How far the head around (x, y) in picture a has moved in picture b, in source pixels."""
    r = int(9 * unit); s = 3; pad = 200; A = np.pad(a[..., :3] * a[..., 3:], ((pad, pad), (pad, pad), (0, 0)))[::s, ::s]; B = np.pad(b[..., :3] * b[..., 3:], ((pad, pad), (pad, pad), (0, 0)))[::s, ::s]
    cx, cy, k = int((x + pad) / s), int((y + pad) / s), r // s; T = A[cy - k:cy + k, cx - k:cx + k]
    return min((abs(B[cy + v - k:cy + v + k, cx + u - k:cx + u + k] - T).mean(), u * s, v * s) for u in range(-20, 21) for v in range(-20, 21))[1:]

def make(name, src):
    folder, unit, feet, eyes, lid, heads, hat, hats, collars = PALS[name]; frames = [load(f) for f in sorted((src / folder).glob("*.png"))]; assert len(frames) == 8, name
    if name == "jackalope":                                                                            # its pictures have a thin purple fringe
        for a in frames: a[..., 3] &= ~((np.minimum(a[..., 0], a[..., 2]) - a[..., 1] > 40) & (abs(a[..., 0] - a[..., 2]) < 40) & (np.minimum(a[..., 0], a[..., 2]) > 60) & grow(a[..., 3] == 0, 4))
        spot = [np.where(gold(a)) for a in frames]; shift = [(x.min() - spot[0][1].min(), y.min() - spot[0][0].min()) for y, x in spot]
    p = palette(frames); idx = [index(a, p) for a in frames]; ink = int(p.sum(1).argmin()); p[ink] = INK
    org = []                                                                                           # source position of each cell's corner
    for i in idx: ys, xs = np.where(i >= 0); w = int((xs.max() - xs.min()) / unit) + 3; org.append((xs.min() - unit - (100 - w) // 2 * unit, ys.max() + 1 - 67 * unit))
    e0 = np.mean([e[:2] for e in eyes], 0); src0 = (org[0][0] + e0[0] * unit, org[0][1] + e0[1] * unit); move = {"stand": (0., 0.)}
    for n, q in ((1, "walk1"), (2, "walk2")): u, v = follow(frames[0], frames[n], *src0, unit); move[q] = ((src0[0] + u - org[n][0]) / unit - e0[0], (src0[1] + v - org[n][1]) / unit - e0[1])
    for q, (x, y) in heads.items(): move[q] = (x - eyes[0][0], y - eyes[0][1])
    foot = {"stand": feet[0], "walk1": feet[0] + move["walk1"][0], "walk2": feet[0] + move["walk2"][0], **dict(zip(POSES[3:], feet[1:]))}
    if lid is None:                                                                                    # the coat colour just around the eye
        x, y, rx, ry = eyes[0]; yy, xx = np.mgrid[0:idx[0].shape[0], 0:idx[0].shape[1]]; d = (((xx - org[0][0]) / unit - x) / rx) ** 2 + (((yy - org[0][1]) / unit - y) / ry) ** 2
        near = idx[0][(d > 1.5) & (d < 3) & (idx[0] >= 0)]; near = near[p[near].sum(-1) > 200]; lid = np.bincount(near).argmax()
    else: lid = ((p - np.array(lid)) ** 2).sum(1).argmin()
    cells = []; rows = []; mirror = name != "bat"
    for age, k in AGES.items():
        b = unit / k; W = int(130 * k); H = int(80 * k)
        for n, q in enumerate(POSES):
            i = idx[n]; ox, oy = org[n]
            if name == "jackalope" and age != "ADULT": i = index(antlers(frames[n], q, age, b, *((0, 0) if q in ("fast", "trick", "asleep") else shift[n])), p)
            for poly in WIPE.get((name, q), []):
                m = Image.new("1", i.shape[::-1]); ImageDraw.Draw(m).polygon([(ox + x * unit, oy + y * unit) for x, y in poly], fill=1); i = np.where(np.asarray(m), -1, i)
            if name == "longhorn" and age in GROWN and q in HORNS:
                l, ly, r, ry, base = HORNS[q]; g = GROWN[age]; yy, xx = np.mgrid[0:idx[0].shape[0], 0:idx[0].shape[1]]; cx = (xx - ox) / unit; cy = (yy - oy) / unit; j = i.copy()
                for side in (0, 1):
                    zone = (cx < l) & (cy < ly) if side == 0 else (cx > r) & (cy < ry); at = l if side == 0 else r; f = g ** .5
                    sx = np.round(ox + (at + (cx - at) / g) * unit).astype(int); sy = np.round(oy + (base + (cy - base) / f) * unit).astype(int)
                    ok = zone & (sx >= 0) & (sx < i.shape[1]) & (sy >= 0) & (sy < i.shape[0]) & ((sy - oy) / unit < (ly if side == 0 else ry)); j[zone] = -1; j[ok] = i[sy[ok], sx[ok]]
                i = j
            fx = foot[q]; x0 = ox + fx * unit - (W // 2) * b; y0 = oy + 67 * unit - H * b                # the feet end up on column W/2 and just under the last row
            g = edge(shrink(i, p, b, x0, y0, W, H), p, ink); at = lambda x, y: ((x - fx) * k, (y - 67) * k)
            def put(tag, g):
                ys, xs = np.where(g >= 0); l, r, u, d = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1; c = g[u:d, l:r]; left = l - W // 2; top = u - H
                if mirror: c = c[:, ::-1]; left = -(left + r - l)
                spots = []
                for s in (own(hats.get(q), hat), own(collars.get(q), collars.get("stand") if q in ("walk1", "walk2") else None)):
                    if not s: spots.append("-"); continue
                    x, y = at(s[0], s[1]); spots.append(f"{-x if mirror else x:.1f},{y:.1f},{s[2]}")
                m = move.get(q); ey = "-"
                if m: x, y = at(eyes[0][0] + m[0], eyes[0][1] + m[1]); ey = f"{-x if mirror else x:.1f},{y:.1f}"
                cells.append(c); rows.append([age, tag, left, top, *spots, ey])
            def own(special, usual):
                if special == 0 or special is None and (usual is None or q not in move): return None
                if special: return (*special[:2], special[2] if len(special) > 2 else hat[2])
                return (usual[0] + move[q][0], usual[1] + move[q][1], usual[2])
            put(q, g)
            if q == "stand":
                seen = [(W // 2 + (x - fx) * k, H + (y - 67) * k, rx * k, ry * k) for x, y, rx, ry in eyes]
                for tag in ("blink", "glad", "sad"): put(tag, face(g, seen, tag, lid, ink))
    x = y = tall = 0; spot = []                                                                        # pack them in rows
    for c in cells:
        h, w = c.shape
        if x + w > 512: x = 0; y += tall; tall = 0
        spot.append((x, y)); x += w; tall = max(tall, h)
    sheet = np.full((y + tall, 512), 0, np.uint8)
    for c, (x, y) in zip(cells, spot): sheet[y:y + c.shape[0], x:x + c.shape[1]] = c + 1
    im = Image.fromarray(sheet, "P"); im.putpalette([255, 0, 255, *p.astype(int).flatten().tolist()]); im.save(out / f"{name}.png", bits=8, transparency=0)
    (out / f"{name}.txt").write_text("\n".join(" ".join(map(str, [r[0], r[1], sx, sy, c.shape[1], c.shape[0], *r[2:]])) for r, c, (sx, sy) in zip(rows, cells, spot)) + "\n", newline="\n")
    return name, len(cells), im.size, (out / f"{name}.png").stat().st_size, {k: tuple(np.round(v, 1)) for k, v in move.items() if "walk" in k}

if __name__ == "__main__":
    out.mkdir(parents=True, exist_ok=True); names = sys.argv[2:] or list(PALS)
    with ProcessPoolExecutor(5) as pool:
        for r in pool.map(make, names, [pathlib.Path(sys.argv[1])] * len(names)): print(*r)
