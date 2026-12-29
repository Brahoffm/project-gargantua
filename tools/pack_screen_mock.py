"""Design mock for the Drifter Pack's own screen, drawn in GUI pixels and shown at GUI scale 3.

The screen is the pack: its round window on the left with the power as a ring of lights round it, the frame made of the tier's own material.
  python pack_screen_mock.py <minecraft resources jar> <folder with pack_0.png .. pack_9.png from ironstar-mod/design/packs.html> <out folder>
"""
import colorsys, io, math, os, random, sys, zipfile
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

JAR, SHOTS, OUT = zipfile.ZipFile(sys.argv[1]), sys.argv[2], sys.argv[3]
OURS = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "ironstar-mod", "src", "main", "resources", "assets", "ironstar", "textures", "item")
S = 3; WHITE, GRAY = (255, 255, 255), (150, 150, 178)
tex = lambda p: Image.open(io.BytesIO(JAR.read("assets/minecraft/textures/" + p))).convert("RGBA")
FONT = tex("font/ascii.png"); GW = {}
for c in range(256):
    g = np.asarray(FONT.crop((c % 16 * 8, c // 16 * 8, c % 16 * 8 + 8, c // 16 * 8 + 8)))[..., 3].any(0); GW[c] = int(np.nonzero(g)[0].max()) + 2 if g.any() else 4
tw = lambda s: sum(GW[ord(c)] for c in s) - 1
mix = lambda a, b, k: tuple(int(p + (q - p) * max(0, min(1, k))) for p, q in zip(a, b))
hx = lambda s: tuple(int(s[i:i + 2], 16) for i in (1, 3, 5))
rain = lambda a: tuple(int(255 * v) for v in colorsys.hsv_to_rgb(a % 1, .62, 1))
NAMES = "Leather Iron Gold Diamond Netherite Nightsteel Tidesteel Beltium Faultsteel Black_Hole".split()
DOTS = [hx(c) for c in "#d99a5b #dfe3e8 #ffd84a #5ff0e0 #b89aa0 #ffa23e #59e8ff #c9a4ff #6effa8 #ffffff".split()]
TH = {0: dict(bg="#1d120b", panel="#2c1b10", edge="#6b4526", trim="#b98352", trimd="#5d3a1f", acc="#e8b06a", glow="#8f7bff", neb="#4a2a12"),
      7: dict(bg="#120d20", panel="#1e1734", edge="#5a4a86", trim="#9d8fc4", trimd="#463a6c", acc="#ff9a4a", glow="#ff9a4a", neb="#5a2f86"),
      9: dict(bg="#05040b", panel="#0d0b18", edge="#3c3760", trim="#ffffff", trimd="#262240", acc="#d9ccff", glow="#ffffff", neb="#2a1a5a")}
TH.update({1: dict(bg="#15120f", panel="#241e19", edge="#5d5650", trim="#c9ced6", trimd="#5f6570", acc="#e6ebf2", glow="#8fb4ff", neb="#3a2a1c"),
           2: dict(bg="#1a0d1e", panel="#2a1530", edge="#6d4a2a", trim="#f2c33a", trimd="#8a5b12", acc="#ffd84a", glow="#ffc23a", neb="#5a2a62"),
           3: dict(bg="#071a1e", panel="#0d282d", edge="#1f6a6c", trim="#5ff0e0", trimd="#1c6a6a", acc="#7ffbee", glow="#5ff0e0", neb="#14595c"),
           4: dict(bg="#120e10", panel="#1e181b", edge="#50444a", trim="#8a7780", trimd="#2f282c", acc="#ff8a4a", glow="#ff7a3a", neb="#4a1c0c"),
           5: dict(bg="#0b0f1c", panel="#151b2e", edge="#3d4866", trim="#e4e7ee", trimd="#4a5270", acc="#ffa23e", glow="#ffa23e", neb="#24345e"),
           6: dict(bg="#04141f", panel="#0a2230", edge="#1f5a74", trim="#c3d3dc", trimd="#2c5468", acc="#59e8ff", glow="#4fe0ff", neb="#0c5a80"),
           8: dict(bg="#06140f", panel="#0d231a", edge="#27614a", trim="#7fb79c", trimd="#1f4636", acc="#6effa8", glow="#6effa8", neb="#0f5a3a")})
for t in TH.values(): t.update({k: hx(v) for k, v in t.items()})


def text(im, x, y, s, col, at="l"):
    x -= {"l": 0, "c": tw(s) // 2, "r": tw(s)}[at]
    for off, cc in ((1, tuple(v // 4 for v in col)), (0, col)):
        cx = int(x)
        for ch in s:
            c = ord(ch); g = FONT.crop((c % 16 * 8, c // 16 * 8, c % 16 * 8 + 8, c // 16 * 8 + 8))
            if ch != " ": im.paste(Image.new("RGBA", (8, 8), cc + (255,)), (cx + off, int(y) + off), g)
            cx += GW[c]


COUNTS = []
def count(x, y, v): COUNTS.append((x, y, str(v)))


def item(n): return (Image.open(os.path.join(OURS, n[1:] + ".png")).convert("RGBA") if n[0] == "@" else tex("item/" + n + ".png")).crop((0, 0, 16, 16))


def back(im, k, th, X, Y, W, H):
    """space inside the pack: mist and stars"""
    d = ImageDraw.Draw(im); d.rounded_rectangle([X, Y, X + W - 1, Y + H - 1], 10, fill=th["bg"]); r = np.random.default_rng(k + 2)
    n = Image.fromarray((r.random((9, 15)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC); a = np.zeros((H, W, 4), np.uint8); a[..., :3] = th["neb"]; a[..., 3] = np.clip((np.asarray(n, float) - 105) * 1.05, 0, 125)
    m = Image.new("L", (W, H)); ImageDraw.Draw(m).rounded_rectangle([0, 0, W - 1, H - 1], 10, fill=255); a[..., 3] = np.minimum(a[..., 3], np.asarray(m)); im.alpha_composite(Image.fromarray(a, "RGBA"), (X, Y)); rr = random.Random(5)
    for _ in range(W * H // 420): d.point((X + 5 + rr.random() * (W - 10), Y + 5 + rr.random() * (H - 10)), fill=mix(th["bg"], WHITE if rr.random() < .3 else th["glow"], .2 + .6 * rr.random()))


# our black hole, the same drawing as in make_brand.py (the Cosmic Black Hole item and the logo)
def rainbow(a):
    h = (a / (2 * math.pi)) % 1.0; return np.stack([np.clip(np.abs((h * 6 + o) % 6 - 3) - 1, 0, 1) for o in (0, 4, 2)], -1)
def hole(n, r, t=0.0, dust=1.0):
    """n: size of the square, r: radius of the dark middle, t: 0..1, one turn of the dust (a sixth of a turn looks the same for the petals)"""
    y, x = np.mgrid[0:n, 0:n].astype(float); x -= n / 2 - .5; y -= n / 2 - .5; d = np.hypot(x, y); a = np.arctan2(y, x); q = d / r
    rgb = np.zeros((n, n, 3)); al = np.zeros((n, n))
    def lay(m, c):
        m = np.clip(m, 0, 1); rgb[:] = rgb * (1 - m[..., None]) + c * m[..., None]; al[:] = al + m * (1 - al)
    arm = .5 + .5 * np.cos(2 * (a + 2 * math.pi * t) - 3.4 * np.log(q + 1e-3)); fade = np.clip((2.95 - q) / 1.0, 0, 1) * (q > 1)
    lay(np.round(arm ** 3 * fade * 6) / 6 * .9 * dust, rainbow(a + 2 * math.pi * t) * 95 + np.array([120, 40, 130]))
    for k in range(6):                                      # a petal is the rim of a long ellipse that starts behind the ring
        b = math.pi / 6 + k * math.pi / 3 + 2 * math.pi * t / 6; u = x * math.cos(b) + y * math.sin(b); v = -x * math.sin(b) + y * math.cos(b)
        e = np.hypot((u - 1.2 * r) / (.82 * r), v / (.25 * r)); w = np.abs(e - 1) * .25 * r
        lay(((w < max(.7, r * .085)) & (q > 1)) * 1.0, rainbow(a + .5) * 215 + 40); lay(((w < max(.36, r * .035)) & (q > 1)) * 1.0, np.array([255, 250, 240.]))
    lay((q < 1.16) * 1.0, rainbow(a + 2 * math.pi * t) * 90 + 165); lay((q < 1.07) * 1.0, np.array([255, 255, 255.])); lay((q < .97) * 1.0, np.array([2, 1, 6.]))
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), al * 255]).round().astype('uint8'), 'RGBA')


def sky(im, X, Y, W, H, hole, t, z=1.0, round_=True, near_=190):
    """last tier: a night sky whose stars are drawn into the black hole in the window; t runs 0..1 and loops without a seam"""
    hx0, hy0 = hole[0] - X, hole[1] - Y; yy, xx = np.mgrid[0:H, 0:W].astype(float); dx, dy = xx - hx0, yy - hy0; R = np.hypot(dx, dy) + 1e-6; A = np.arctan2(dy, dx)
    r = np.random.default_rng(12); cloud = np.asarray(Image.fromarray((r.random((8, 14)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), float) / 255; v = yy / H
    c = np.stack([6 + 20 * v, 8 + 9 * v, 26 + 30 * v], -1); band = np.exp(-(((yy - H * .62 + (xx - W * .5) * .42) / 46) ** 2)) * (.35 + .9 * cloud); c += band[..., None] * np.array([58, 40, 96])
    arm = np.clip(np.sin(3 * A - 7 * np.log(R / 20 + 1) - t * 2 * np.pi * 1), 0, 1) ** 3 * np.exp(-R / 120); hue = (A / 6.2832 + R / 300) % 1; c += (arm * 105)[..., None] * np.stack([np.clip(np.abs((hue + q) % 1 * 6 - 3) - 1, .15, 1) for q in (0, 2 / 3, 1 / 3)], -1)
    c *= (1 - .75 * np.exp(-(R / 34) ** 2))[..., None]; a = Image.fromarray(np.clip(c // 6 * 6, 0, 255).astype(np.uint8)).convert("RGBA"); d = ImageDraw.Draw(a); rr = random.Random(9)
    for i in range(230):                                           # far stars stay put and twinkle
        x, y, p, q = rr.random() * W, rr.random() * H, rr.random(), rr.choice((1, 1, 2)); w = .3 + .7 * abs(math.sin(math.pi * (t * q + p))); w *= min(1, math.hypot(x - hx0, y - hy0) / 70); col = mix((30, 30, 70), rr.choice(((255, 255, 255), (190, 215, 255), (255, 225, 190))), w); d.point((x, y), fill=col)
        if i % 23 == 0: [d.point((x + u, y + e), fill=mix((20, 20, 50), col, .55)) for u, e in ((1, 0), (-1, 0), (0, 1), (0, -1))]
    def at(a0, p): q = R0 * (1 - p) ** .55; g = a0 + 1.5 * math.log(R0 / (q + 9)); return hx0 + math.cos(g) * q, hy0 + math.sin(g) * q, q
    R0 = 400.0 * z; LAPS = 4
    for i in range(near_):                                           # near stars fall in: slow far out, then faster, stretching into a streak
        a0, p0, tint, big = rr.random() * 6.2832, rr.random(), rr.random(), rr.random() < .3
        for lap in range(LAPS):
            p = (p0 + lap + t) / LAPS % 1; x, y, q = at(a0, p)
            if q < 17 * z: continue
            near = max(0, 1 - q / 190); n = 2 + int(near * 26); col = mix((235, 240, 255), rain(tint), .15 + .7 * near)
            pts = [at(a0, max(0, p - j * (.0022 + .0016 * near)))[:2] for j in range(n)]
            for j in range(n - 1, 0, -1): d.line([pts[j], pts[j - 1]], fill=mix(col, (16, 14, 44), j / n))
            d.point((x, y), fill=WHITE); big and near < .7 and d.rectangle([x, y, x + 1, y + 1], fill=mix(col, WHITE, .6))
    m = Image.new("L", (W, H)); ImageDraw.Draw(m).rounded_rectangle([0, 0, W - 1, H - 1], 10, fill=255); im.paste(a, (X, Y), m if round_ else None)


def frame(im, k, th, X, Y, W, H, t=0):
    d = ImageDraw.Draw(im); x1, y1 = X + W - 1, Y + H - 1
    if k == 0:                                                     # hide, sewn round the edge, two buckled straps over the top
        for i, c in enumerate(("#3f2712", "#8a5a33", "#a06c3f", "#8a5a33", "#5d3a1f", "#2a180c")): d.rounded_rectangle([X - 3 + i, Y - 3 + i, x1 + 3 - i, y1 + 3 - i], 12 - i, outline=c)
        for x in range(X + 12, x1 - 10, 6): [d.line([x, y, x + 2, y], fill="#e2c48e") for y in (Y - 1, y1 + 1)]
        for y in range(Y + 12, y1 - 10, 6): [d.line([x, y, x, y + 2], fill="#e2c48e") for x in (X - 1, x1 + 1)]
        for x in (X + W // 2 - 62, X + W // 2 + 44):
            d.rectangle([x, Y - 12, x + 17, Y + 7], fill="#64401f", outline="#2a180c"); d.line([x + 2, Y - 11, x + 2, Y + 5], fill="#e2c48e"); d.line([x + 15, Y - 11, x + 15, Y + 5], fill="#e2c48e")
            d.rectangle([x + 4, Y - 5, x + 13, Y + 3], outline="#f2c33a"); d.rectangle([x + 5, Y - 4, x + 12, Y + 2], outline="#a87a1c"); d.line([x + 8, Y - 1, x + 13, Y - 1], fill="#fff0a0")
        for x, y in ((X, Y), (x1, Y), (X, y1), (x1, y1)): d.ellipse([x - 5, y - 5, x + 5, y + 5], fill="#7a2f33", outline="#3a1518"); d.line([x - 2, y, x + 2, y], fill="#e2c48e"); d.line([x, y - 2, x, y + 2], fill="#e2c48e")
    elif k in NEWF: NEWF[k](d, im, X, Y, W, H, x1, y1, th)
    elif k == 7:                                                   # hull plates with seams, a rocket at each lower corner, stones drifting along the top
        for i, c in enumerate(("#241a42", "#9d8fc4", "#7d6fa8", "#5a4a86", "#30254f", "#0d0918")): d.rounded_rectangle([X - 4 + i, Y - 4 + i, x1 + 4 - i, y1 + 4 - i], 13 - i, outline=c)
        for x in range(X + 30, x1 - 20, 46): [(d.rectangle([x, y, x + 1, y + 3], fill="#241a42"), d.rectangle([x + 6, y + 1, x + 16, y + 2], fill=th["acc"])) for y in (Y - 4, y1)]
        for x, s in ((X, 1), (x1, -1)):
            for y in (Y + 60, Y + H - 78): d.rectangle([x - 3, y, x + 3, y + 22], fill="#5a4a86", outline="#241a42"); d.rectangle([x - 1, y + 4, x + 1, y + 18], fill=th["acc"])
            for y in (Y, y1): d.polygon([(x - s * 6, y + (3 if y == y1 else -3) * 2), (x + s * 18, y + (3 if y == y1 else -3) * 2), (x - s * 6, y + (-18 if y == y1 else 18))], fill="#5a4a86", outline="#9d8fc4"); d.rectangle([x - 1, y - 1, x + 1, y + 1], fill="#ffd9b0")
            q = x + s * 26; d.rectangle([q - 7, y1 + 5, q + 7, y1 + 8], fill="#a4a9ba", outline="#5b6072"); d.rectangle([q - 5, y1 + 9, q + 5, y1 + 11], fill="#fff6d8"); d.rectangle([q - 3, y1 + 12, q + 3, y1 + 14], fill=th["acc"]); d.point((q, y1 + 16), fill=th["acc"])
        rr = random.Random(8)
        for i in range(34): x = X + 30 + i * (W - 60) / 33 + rr.random() * 4; y = Y - 10 - 5 * math.sin(i / 33 * math.pi) + rr.random() * 5; s = rr.choice((1, 1, 2, 3)); d.rectangle([x, y, x + s, y + s * .8], fill=mix((90, 74, 134), (190, 180, 220), rr.random()) if i % 8 else th["acc"])
    else:                                                          # the frame has come apart: shards of night with light running along them
        for q, (a, b) in enumerate(((0, .2), (.23, .52), (.55, .71), (.74, 1))):
            for y, s in ((Y, -1), (y1, 1)):
                o = (q * 5 + (s > 0) * 3) % 4 - 1; xa, xb = X + 8 + a * (W - 16), X + 8 + b * (W - 16); d.rectangle([xa, y + o * s - 3, xb, y + o * s + 3], fill="#0d0c1c", outline="#3c3760")
                for x in range(int(xa) + 2, int(xb) - 1): d.point((x, y + o * s), fill=rain((x - X) / W * .9 + (.5 if s > 0 else 0) - t))
        for q, (a, b) in enumerate(((0, .3), (.34, .6), (.65, 1))):
            for x, s in ((X, -1), (x1, 1)):
                o = (q * 3 + (s > 0)) % 3; ya, yb = Y + 8 + a * (H - 16), Y + 8 + b * (H - 16); d.rectangle([x + o * s - 3, ya, x + o * s + 3, yb], fill="#0d0c1c", outline="#3c3760")
                for y in range(int(ya) + 2, int(yb) - 1): d.point((x + o * s, y), fill=rain((y - Y) / H * .5 + (.9 if s > 0 else 0) - t))
        rr = random.Random(4)
        for i in range(60): a = rr.random() * 6.283; x = X + W / 2 + math.cos(a) * (W / 2 + 6 + rr.random() * 7); y = Y + H / 2 + math.sin(a) * (H / 2 + 5 + rr.random() * 7); x = min(max(x, X - 12), x1 + 12); y = min(max(y, Y - 12), y1 + 12); s = rr.choice((1, 1, 2)); (x < X - 3 or x > x1 + 3 or y < Y - 3 or y > y1 + 3) and d.rectangle([x, y, x + s, y + s], fill=rain(a / 6.283))


def bars(d, X, Y, x1, y1, cols, r, out=3):
    for i, c in enumerate(cols): d.rounded_rectangle([X - out + i, Y - out + i, x1 + out - i, y1 + out - i], max(1, r - i), outline=c)
def crystal(d, x, y, a, L, w, c, lit):
    """one crystal: a long body with a point, its left half in the light"""
    ux, uy = math.cos(a), math.sin(a); vx, vy = -uy, ux; P = lambda l, o: (x + ux * l + vx * o, y + uy * l + vy * o); d.polygon([P(0, -w), P(L * .72, -w), P(L, 0), P(L * .72, w), P(0, w)], fill=c, outline=mix(c, (0, 0, 0), .5)); d.polygon([P(1, -w + 1), P(L * .7, -w + 1), P(L - 2, 0), P(1, 0)], fill=lit)


def f_iron(d, im, X, Y, W, H, x1, y1, th):                         # two flat bands and rivets
    bars(d, X, Y, x1, y1, ("#2b2e34", "#dfe3e8", "#c9ced6", "#a9afb9", "#8b919c", "#4b5058", "#17191d"), 4)
    for x in range(X + 22, x1 - 14, 24): [(d.rectangle([x, y, x + 2, y + 2], fill="#5f6570"), d.point((x, y), fill="#ffffff")) for y in (Y - 1, y1 - 1)]
    for y in range(Y + 24, y1 - 16, 24): [(d.rectangle([x, y, x + 2, y + 2], fill="#5f6570"), d.point((x, y), fill="#ffffff")) for x in (X - 1, x1 - 1)]
    for x, s in ((X, 1), (x1, -1)):
        for y, t in ((Y, 1), (y1, -1)):
            d.polygon([(x - s * 5, y - t * 5), (x + s * 20, y - t * 5), (x + s * 20, y + t * 3), (x + s * 3, y + t * 3), (x + s * 3, y + t * 20), (x - s * 5, y + t * 20)], fill="#b4bac4", outline="#3a3e46")
            for a, b in ((-1, -1), (14, -1), (-1, 14)): d.rectangle([x + s * a - 1, y + t * b - 1, x + s * a + 1, y + t * b + 1], fill="#6b717c"); d.point((x + s * a - 1, y + t * b - 1), fill="#ffffff")
    m = X + W // 2; d.rounded_rectangle([m - 17, Y - 11, m + 17, Y + 1], 4, outline="#c9ced6", width=3); d.rounded_rectangle([m - 18, Y - 12, m + 18, Y + 2], 5, outline="#2b2e34")
def f_gold(d, im, X, Y, W, H, x1, y1, th):                         # a gilded case: scrolls in the corners, two hanging lanterns
    bars(d, X, Y, x1, y1, ("#4a300a", "#fff0a0", "#f2c33a", "#b9841f", "#6d4610", "#1a0d1e", "#8a5b12"), 7)
    for x, s in ((X, 1), (x1, -1)):
        for y, t in ((Y, 1), (y1, -1)):
            for r, a, b in ((9, 4, 4), (5, 17, 2), (5, 2, 17)): cx, cy = x + s * a, y + t * b; d.ellipse([cx - r, cy - r, cx + r, cy + r], outline="#f2c33a", width=2); d.ellipse([cx - 1, cy - 1, cx + 1, cy + 1], fill="#fff0a0")
            d.rectangle([x + s * 4 - 3, y + t * 4 - 3, x + s * 4 + 3, y + t * 4 + 3], fill="#7a2f8a", outline="#fff0a0")
    for x in range(X + 38, x1 - 34, 12): [d.polygon([(x, y - 2), (x + 2, y), (x, y + 2), (x - 2, y)], fill="#fff0a0") for y in (Y, y1)]
    m = X + W // 2; d.polygon([(m - 26, Y - 2), (m - 12, Y - 8), (m, Y - 15), (m + 12, Y - 8), (m + 26, Y - 2)], fill="#b9841f", outline="#fff0a0"); d.ellipse([m - 4, Y - 10, m + 4, Y - 2], fill="#ffd873", outline="#6d4610")
    for x in (X - 11, x1 + 11): y = Y + 150; d.line([x, y - 12, x, y], fill="#f2c33a"); d.line([x, y - 12, X if x < X else x1, y - 12], fill="#f2c33a"); d.rectangle([x - 5, y, x + 5, y + 2], fill="#f2c33a"); d.rectangle([x - 4, y + 3, x + 4, y + 17], fill="#ffd873", outline="#b9841f"); d.rectangle([x - 1, y + 6, x + 1, y + 14], fill="#fffbe0"); d.rectangle([x - 5, y + 18, x + 5, y + 20], fill="#f2c33a")
def f_diamond(d, im, X, Y, W, H, x1, y1, th):                      # cut plates, and crystals out of every corner
    for x, y, b in ((X, Y, math.pi * 1.25), (x1, Y, -math.pi * .25), (X, y1, math.pi * .75), (x1, y1, math.pi * .25)):
        for o, L, w in ((-.75, 15, 3), (.75, 15, 3), (0, 21, 5)): crystal(d, x, y, b + o, L, w, hx("#2aa7a6"), hx("#a8fff4"))
    bars(d, X, Y, x1, y1, ("#0b3a40", "#c9fff8", "#49dfd2", "#2aa7a6", "#114e52", "#04161a"), 3)
    for x in range(X + 28, x1 - 24, 30): [d.polygon([(x, y - 4), (x + 5, y), (x, y + 4), (x - 5, y)], fill="#49dfd2", outline="#0b3a40") or d.line([x - 3, y, x, y - 3], fill="#ffffff") for y in (Y, y1)]
    for x, y in ((X, Y), (x1, Y), (X, y1), (x1, y1)): d.polygon([(x, y - 10), (x + 10, y), (x, y + 10), (x - 10, y)], fill="#1c7f80", outline="#c9fff8"); d.polygon([(x, y - 5), (x + 5, y), (x, y + 5), (x - 5, y)], fill="#8ff5ea")
def f_nether(d, im, X, Y, W, H, x1, y1, th):                       # thick plates, embers in the seams, horns on top
    bars(d, X, Y, x1, y1, ("#171315", "#6a5a60", "#443c42", "#3a3338", "#2b2529", "#ff7a3a", "#7a2c10", "#120e10"), 5, 5); rr = random.Random(3)
    for x in range(X + 34, x1 - 26, 38): [(d.rectangle([x, y - 4, x + 2, y + 3], fill="#7a2c10"), d.line([x + 1, y - 3, x + 1, y + 2], fill="#ffb066")) for y in (Y, y1)]
    for x, s in ((X, 1), (x1, -1)):
        for y, t in ((Y, 1), (y1, -1)):
            p = lambda a, b: (x + s * a, y + t * b); d.polygon([p(-8, -8), p(24, -8), p(28, -2), p(10, 10), p(-2, 28), p(-8, 24)], fill="#443c42", outline="#a08c92"); d.polygon([p(-4, -4), p(14, -4), p(-4, 14)], fill="#2b2529"); d.line([p(0, 9), p(9, 0)], fill="#ff7a3a", width=2)
        for i, (a, b, w) in enumerate(((30, -8, 5), (27, -13, 4), (22, -17, 3), (16, -20, 2))): d.rectangle([x + s * a - w, Y + b - 3, x + s * a + w, Y + b + 3], fill=("#443c42", "#544a50", "#6b5d63", "#a08c92")[i], outline="#171315")
    for i in range(38): x, y = X + 8 + rr.random() * (W - 16), y1 - 8 - rr.random() ** 2 * 90; d.point((x, y), fill=mix((255, 90, 30), (255, 210, 120), rr.random()))
def f_night(d, im, X, Y, W, H, x1, y1, th):                        # a white hull with orange lights and an aerial
    bars(d, X, Y, x1, y1, ("#3a4058", "#ffffff", "#e4e7ee", "#d3d7e0", "#a9afc0", "#4a5270", "#0b0f1c"), 13, 4)
    for x in range(X + 34, x1 - 30, 44): [(d.line([x - 8, y - 3, x - 8, y + 1], fill="#7d849c"), d.rectangle([x, y - 1, x + 14, y], fill="#ffa23e")) for y in (Y - 1, y1 + 1)]
    for x, s in ((X, 1), (x1, -1)):
        for y in (Y + 52, Y + H - 78): d.rounded_rectangle([x - 5, y, x + 5, y + 26], 2, fill="#2a3150", outline="#e4e7ee"); d.rectangle([x - 1, y + 5, x + 1, y + 21], fill="#ffa23e")
        for y, t in ((Y, 1), (y1, -1)): d.rounded_rectangle([min(x - s * 6, x + s * 16), min(y - t * 6, y + t * 12), max(x - s * 6, x + s * 16), max(y - t * 6, y + t * 12)], 5, fill="#e4e7ee", outline="#3a4058"); d.rectangle([x + s * 5 - 6, y + t * 3 - 2, x + s * 5 + 6, y + t * 3 + 2], fill="#2a3150"); d.rectangle([x + s * 5 - 4, y + t * 3, x + s * 5 + 4, y + t * 3], fill="#ffa23e")
    q = x1 - 34; d.rectangle([q - 5, Y - 7, q + 5, Y - 4], fill="#4a5270"); d.line([q, Y - 17, q, Y - 7], fill="#e4e7ee"); d.rectangle([q - 2, Y - 20, q + 2, Y - 16], fill="#ffa23e"); d.point((q, Y - 18), fill="#fff6d8")
def f_tide(d, im, X, Y, W, H, x1, y1, th):                         # pipes with water in them, flanges, bubbles inside
    rr = random.Random(6); bars(d, X, Y, x1, y1, ("#16323f", "#e8f6fb", "#c3d3dc", "#1d7fa8", "#59e8ff", "#1d7fa8", "#8fa6b2", "#04141f"), 14, 5)
    for x in range(X + 46, x1 - 40, 58): [(d.rectangle([x, y - 6, x + 8, y + 4], fill="#c3d3dc", outline="#16323f"), d.line([x + 2, y - 4, x + 2, y + 2], fill="#ffffff")) for y in (Y, y1 + 1)]
    for x in (X, x1):
        for y in (Y + 72, Y + H - 72): d.rectangle([x - 6, y, x + 5, y + 8], fill="#c3d3dc", outline="#16323f"); d.line([x - 4, y + 2, x + 3, y + 2], fill="#ffffff")
        for y in (Y, y1): d.ellipse([x - 10, y - 10, x + 10, y + 10], fill="#8fa6b2", outline="#16323f"); d.ellipse([x - 7, y - 7, x + 7, y + 7], fill="#0c3a52", outline="#e8f6fb"); d.arc([x - 5, y - 5, x + 5, y + 5], 0, 360, fill="#59e8ff"); a = rr.random() * 6; d.line([x, y, x + math.cos(a) * 5, y + math.sin(a) * 5], fill="#ffffff")
    m = X + W // 2; d.rectangle([m - 2, Y - 11, m + 2, Y - 5], fill="#8fa6b2"); d.ellipse([m - 11, Y - 17, m + 11, Y - 9], outline="#59e8ff", width=2); d.line([m - 9, Y - 13, m + 9, Y - 13], fill="#59e8ff")
    for i in range(46): x, y, r = X + 9 + rr.random() * (W - 20), Y + 9 + rr.random() * (H - 20), rr.choice((0, 0, 1, 2)); d.ellipse([x - r, y - r, x + r, y + r], outline=mix(th["bg"], th["acc"], .3 + .3 * rr.random()))
def f_fault(d, im, X, Y, W, H, x1, y1, th):                        # split plates with light in the cracks, crystals growing over the top
    rr = random.Random(11); G, GL = hx("#3fd987"), hx("#d8ffe8")
    for x, a, L, w in ((X + 26, -1.9, 16, 4), (X + 38, -1.5, 21, 5), (X + 50, -1.15, 14, 3), (x1 - 58, -1.85, 13, 3), (x1 - 44, -1.55, 20, 5), (x1 - 30, -1.2, 17, 4)): crystal(d, x, Y + 2, a, L, w, G, GL)
    for x, y, a, L, w in ((X, y1 - 26, math.pi * .95, 15, 4), (X, y1 - 12, math.pi * .82, 18, 4), (x1, y1 - 26, .1, 15, 4), (x1, y1 - 12, .5, 18, 4)): crystal(d, x, y, a, L, w, G, GL)
    bars(d, X, Y, x1, y1, ("#0a1f17", "#7fb79c", "#4f8a70", "#3a6a55", "#27614a", "#0a1f17"), 6, 4)
    for q in range(9):
        side = q % 2; x = X + 24 + q * (W - 50) / 8; y = y1 if side else Y; pts = [(x, y + (-6 if not side else 6))]
        for i in range(4): pts.append((pts[-1][0] + rr.choice((-4, 3, 5, -3)), pts[-1][1] + (4 if not side else -4)))
        d.line(pts, fill="#1b7a4c", width=3); d.line(pts, fill="#b8ffd6")
    for x in (X, x1):
        for y0 in (Y + 40, Y + H // 2, Y + H - 60): pts = [(x + rr.choice((-3, -1, 1, 3)), y0 + i * 5) for i in range(6)]; d.line(pts, fill="#1b7a4c", width=3); d.line(pts, fill="#b8ffd6")
NEWF = {1: f_iron, 2: f_gold, 3: f_diamond, 4: f_nether, 5: f_night, 6: f_tide, 8: f_fault}


def window(im, k, th, cx, cy, R, power, t=0):
    """the pack's own round window; its rivets are the power gauge"""
    d = ImageDraw.Draw(im)
    if k == 9:                                                     # no wall round it any more, only a wheel of lights
        g = hole(110, 20, t); im.alpha_composite(g, (int(cx) - g.width // 2, int(cy) - g.height // 2))
        for i in range(48): a = i / 48 * 2 * math.pi; x, y = cx + math.cos(a) * 52, cy + math.sin(a) * 52; w = max(0, math.cos(2 * math.pi * (i / 48 - t) * 1)) ** 6; d.rectangle([x - 1, y - 1, x + (w > .3), y + (w > .3)], fill=mix(mix(rain(i / 48), (20, 18, 40), .45), WHITE, w))
        return
    E = lambda r, **q: d.ellipse([cx - r, cy - r, cx + r, cy + r], **q)
    E(R + 11, fill=th["trimd"], outline=mix(th["trimd"], (0, 0, 0), .5)); E(R + 10, outline=th["trim"] if k != 9 else (90, 84, 130)); E(R + 3, fill=mix(th["bg"], (0, 0, 0), .5), outline=th["trim"] if k != 9 else (150, 140, 200)); rr = random.Random(2)
    for _ in range(90): a, r = rr.random() * 6.283, R * rr.random() ** .5; d.point((cx + math.cos(a) * r, cy + math.sin(a) * r), fill=mix(th["bg"], th["glow"], .3 + .5 * rr.random()))
    n = 40
    for i in range(n):
        a = -math.pi / 2 + i / n * 2 * math.pi; x, y = cx + math.cos(a) * (R + 6.5), cy + math.sin(a) * (R + 6.5); on = i / n < power; c = rain(i / n) if k == 9 else th["acc"]
        if k == 0: d.point((x, y), fill="#e2c48e"); i % 2 and d.point((x + 1, y), fill="#e2c48e")
        else: d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=mix(c, WHITE, .25) if on else mix(th["trimd"], (0, 0, 0), .45))


def slot(im, th, x, y, k, dim=False, hot=False):
    """a dark glass cell: soft edge, lit corners, so the stars still show through"""
    c = rain((x + y) / 460) if k == 9 else th["edge"]; e = mix(c, (30, 28, 66), .72) if k == 9 else mix(c, th["bg"], .5); o = Image.new("RGBA", (18, 18), mix(th["panel"], (0, 0, 0), .45 if dim else .15) + (205 if k != 9 else 105 if dim else 84,)); d = ImageDraw.Draw(o)
    if hot: o.paste(mix(th["panel"], th["acc"], .35) + (235,), (0, 0, 18, 18))
    d.rectangle([0, 0, 17, 17], outline=(th["acc"] if hot else mix(e, th["bg"], .35 if dim else 0)) + (255,)); d.line([1, 1, 16, 1], fill=mix(th["bg"], (0, 0, 0), .5) + (255,)) if not hot and k != 9 else 0
    if not dim and not hot:
        for a, b, s, t in ((0, 0, 1, 1), (17, 0, -1, 1), (0, 17, 1, -1), (17, 17, -1, -1)): d.line([a, b, a + 2 * s, b], fill=mix(c, WHITE, .15) + (255,)); d.line([a, b, a, b + 2 * t], fill=mix(c, WHITE, .15) + (255,))
    im.alpha_composite(o, (x, y))


def rule(im, k, th, x0, x1, y):
    """a thin line that fades out from a small gem in the middle"""
    d = ImageDraw.Draw(im); m = (x0 + x1) // 2
    for x in range(x0, x1): d.point((x, y), fill=mix(rain((x - x0) / (x1 - x0)) if k == 9 else th["trim"], th["bg"], .15 + .8 * (abs(x - m) / (m - x0)) ** 1.5))
    d.polygon([(m - 4, y), (m, y - 4), (m + 4, y), (m, y + 4)], fill=th["trimd"], outline=th["trim"]); d.rectangle([m - 1, y - 1, m + 1, y + 1], fill=th["acc"])


def glyph(d, n, x, y, c):
    if n == "Pull": d.arc([x, y, x + 8, y + 9], 0, 180, fill=c, width=2); d.rectangle([x, y, x + 1, y + 4], fill=c); d.rectangle([x + 7, y, x + 8, y + 4], fill=c); d.line([x, y, x + 1, y], fill=WHITE); d.line([x + 7, y, x + 8, y], fill=WHITE)
    if n == "Beam": d.line([x, y + 8, x + 7, y + 1], fill=c, width=2); d.polygon([(x + 3, y), (x + 9, y), (x + 9, y + 6)], fill=c)
    if n == "Bound": d.ellipse([x, y, x + 5, y + 5], outline=c); d.ellipse([x + 3, y + 3, x + 8, y + 8], outline=c)
    if n == "Sort": [d.rectangle([x, y + i * 3, x + 8 - i * 3, y + 1 + i * 3], fill=c) for i in range(3)]


HOT = {0: (4, 1), 7: (1, 1), 9: (2, 1)}
TIP = {0: [], 7: ["Beltium Ingot", "8 stacks fit in one slot"], 9: ["Faultsteel Ingot", "64 stacks fit in one slot"]}
ST = ["raw_iron", "raw_copper", "raw_gold", "coal", "redstone", "lapis_lazuli", "diamond", "emerald", "quartz", "@abyssite", "@star_shard", "@fault_shard", "@coreglass", "@nightsteel_ingot", "@tidesteel_ingot", "@beltium_ingot", "@faultsteel_ingot", "@beltium_dust", "@tidesteel_dust", "bread", "cooked_beef", "golden_apple", "arrow", "ender_pearl", "blaze_rod", "bone", "string", "gunpowder", "leather", "@fault_processor", "@dense_cell", "nether_star", "netherite_ingot", "amethyst_shard", "slime_ball", "book"]
MID = "bread coal raw_iron raw_copper raw_gold redstone lapis_lazuli diamond emerald quartz iron_ingot gold_ingot copper_ingot stick apple string leather arrow bone flint wheat gunpowder blaze_rod ender_pearl amethyst_shard slime_ball book paper".split()
LOW = ["bread", "coal", "raw_iron", "raw_copper", "stick", "apple", "string", "leather", "arrow", "bone", "flint", "wheat"]


SING = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "machines-mod", "src", "main", "resources", "assets", "starwrought", "textures", "item")
def sing(n, z): a = Image.open(os.path.join(SING, n + ".png")).convert("RGBA"); return a.crop((0, 0, a.width, a.width)).resize((z, z), Image.LANCZOS if z < a.width else Image.NEAREST)


def module(n, lv=1):
    """a 16 by 16 plug-in: a small cartridge with its sign on it, and a light for each level"""
    im = Image.new("RGBA", (16, 16)); d = ImageDraw.Draw(im); c = {"tank": "#59b8ff", "xp": "#9dff4a", "feed": "#ff9f5a", "refill": "#ffe06a", "trash": "#ff6b7a"}[n]
    d.rectangle([1, 0, 14, 15], fill="#4a4366", outline="#1a1430"); d.rectangle([2, 1, 13, 1], fill="#8f86b8"); d.rectangle([3, 2, 12, 11], fill="#140f26", outline="#2c2450"); [d.rectangle([(3 if n == "tank" else 4) + i * 3, 13, (4 if n == "tank" else 5) + i * 3 - (n == "tank"), 13], fill=c if i < lv else "#241d40") for i in range(4 if n == "tank" else 3)]
    if n == "tank": d.rectangle([5, 4, 10, 10], outline="#d8e6f4"); d.rectangle([6, 6, 9, 9], fill=c); d.rectangle([6, 6, 9, 6], fill="#c8f0ff"); d.rectangle([7, 3, 8, 3], fill="#d8e6f4")
    if n == "xp": d.ellipse([5, 4, 10, 9], fill="#4fc21e", outline="#d8ff6a"); d.rectangle([7, 5, 8, 6], fill="#ffffff"); d.point((5, 10), fill=c); d.point((11, 4), fill=c)
    if n == "feed": d.polygon([(5, 6), (8, 3), (11, 6), (8, 9)], fill="#b5622d"); d.line([6, 6, 8, 4], fill="#f0a060"); d.line([6, 8, 4, 10], fill="#f4ead8")
    if n == "refill": d.rectangle([6, 6, 9, 10], fill=c, outline="#a87a1c"); d.line([7, 3, 7, 5], fill="#ffffff"); d.line([5, 5, 9, 5], fill="#ffffff")
    if n == "trash": d.rectangle([5, 5, 10, 10], fill="#5a2a3a", outline=c); d.line([4, 4, 11, 4], fill=c); d.line([7, 7, 7, 9], fill="#ffd0d6"); d.point((8, 3), fill=c)
    return im


def screen(k, cols, rows, slots, stack, power, unlocked, t=0, mods=None, core=None):
    COUNTS.clear(); th = TH[k]; xp = any(m and m[0] == 'xp' for m in mods or ()); W, H = 118 + cols * 18 + 20, 244 if rows > 4 else 190; X, Y, CW, CH = 22, 22, W + 44 + (22 if mods else 0), H + 44; im = Image.new("RGBA", (CW, CH)); d = ImageDraw.Draw(im); cx, cy, R = X + 57, Y + 68, 40; gx, gy = X + 118, Y + 31
    sky(im, X, Y, W, H, (cx, cy), t) if k == 9 else back(im, k, th, X, Y, W, H); frame(im, k, th, X, Y, W, H, t); window(im, k, {**th, 'acc': core[1], 'glow': core[1]} if core else th, cx, cy, R, power, t)
    name = NAMES[k].replace("_", " "); text(im, gx, Y + 13, name + " Drifter Pack", th["acc"]); q = X + W - 14; d.rectangle([q - 92, Y + 10, q - 1, Y + 23], fill=mix(th["bg"], (0, 0, 0), .4), outline=th["edge"]) if cols > 9 else 0; cols > 9 and text(im, q - 87, Y + 13, "Search...", mix(GRAY, th["bg"], .25))
    late = {"@tidesteel": 6, "@beltium": 7, "@fault": 8, "@star": 7, "@coreg": 8, "@dense": 8}; L = [n for n in ST if all(k >= v or not n.startswith(p) for p, v in late.items())][:28] if k > 4 else MID[:12 + k * 4] if k else LOW;
    want = {7: "@beltium_ingot", 9: "@faultsteel_ingot"}.get(k); HOT[k] = (L.index(want) % cols, L.index(want) // cols) if want else HOT.get(k)
    for r in range(rows):
        for c in range(cols): slot(im, th, gx + c * 18, gy + r * 18, k, hot=(c, r) == HOT.get(k))
    rr = random.Random(k + 1)
    for i, n in enumerate(L):
        c, r = i % cols, i // cols; x, y = gx + c * 18 + 1, gy + r * 18 + 1; im.alpha_composite(item(n), (x, y)); full = (16 if n == "ender_pearl" else 64) * stack; v = full if rr.random() < .3 else rr.randint(3 if full > 9 else 1, full - 1); count(x, y, v)
    if slots > cols * rows: sx = gx + cols * 18 + 3; d.rectangle([sx, gy, sx + 4, gy + rows * 18 - 2], fill=mix(th["bg"], (0, 0, 0), .5), outline=th["edge"]); h = rows * 18 * cols * rows / slots; d.rectangle([sx + 1, gy + 1, sx + 3, gy + h], fill=th["acc"])
    iy = Y + H - 85; rule(im, k, th, gx, gx + cols * 18, iy - 9) if not xp else None; ix = gx + (cols * 18 - 162) // 2
    for r in range(4):
        for c in range(9): slot(im, th, ix + c * 18, iy + r * 18 + (4 if r == 3 else 0), k, True)
    for c, n, v in ((0, "diamond_sword", 1), (1, "diamond_pickaxe", 1), (8, "cooked_beef", 28)): im.alpha_composite(item(n), (ix + c * 18 + 1, iy + 59)); v > 1 and count(ix + c * 18 + 1, iy + 59, v)
    if mods:
        n = len(mods); py = Y + 36; px = x1 = X + W; d.rounded_rectangle([px - 2, py - 8, px + 25, py + n * 22 + 5], 5, fill=mix(th["bg"], (0, 0, 0), .2), outline=th["trimd"]); d.rounded_rectangle([px - 1, py - 7, px + 24, py + n * 22 + 4], 4, outline=th["trim"])      # the rack of plug-ins hangs on the side of the hull
        for i, m in enumerate(mods): slot(im, th, px + 3, py + i * 22, k, hot=bool(m)); m and im.alpha_composite(module(*m), (px + 4, py + i * 22 + 1))
    if xp:
        bx, bw, by = gx + 34, cols * 18 - 96, iy - 12; text(im, gx, by - 1, "XP 47", (157, 255, 74)); d.rounded_rectangle([bx, by, bx + bw, by + 6], 3, fill=(10, 18, 6), outline=(70, 110, 40)); d.rectangle([bx + 2, by + 2, bx + bw * .62, by + 4], fill=(110, 220, 50)); d.line([bx + 2, by + 2, bx + bw * .62, by + 2], fill=(215, 255, 130)); [d.line([bx + i * bw / 10, by + 1, bx + i * bw / 10, by + 5], fill=(30, 50, 18)) for i in range(1, 10)]
        for i, (q, c) in enumerate((("take", (157, 255, 74)), ("save", (157, 255, 74)))): X0 = bx + bw + 4 + i * 29; d.rounded_rectangle([X0, by - 3, X0 + 27, by + 9], 2, fill=th["panel"], outline=(70, 110, 40)); text(im, X0 + 14, by - 1, q, c, "c")
    if core:                                                       # the singularity sits in its own cradle on the rim of the window
        ox, oy = cx + 37, cy + 37; d.ellipse([ox - 14, oy - 14, ox + 14, oy + 14], fill=th["trimd"], outline=th["trim"]); d.ellipse([ox - 11, oy - 11, ox + 11, oy + 11], fill=(5, 4, 12), outline=core[1])
        for a in range(4): q = a * math.pi / 2 + math.pi / 4; d.rectangle([ox + math.cos(q) * 12.5 - 1, oy + math.sin(q) * 12.5 - 1, ox + math.cos(q) * 12.5 + 1, oy + math.sin(q) * 12.5 + 1], fill=core[1])
    if unlocked > 1:                                               # the tanks stand beside your own things; a Tidal Singularity makes water endless and gives lava and one other liquid a big tank each
        tide = core and core[0].startswith(("tidal", "black", "cosmic")); rim = th["trim"] if k != 9 else (150, 140, 200)
        T = [(gx + 8, 22, (47, 131, 224), .8, "Water")] + ([(gx + cols * 18 - 43, 19, (240, 110, 30), .85, "Lava"), (gx + cols * 18 - 20, 19, (150, 96, 255), .6, "Any")] if tide else [(gx + cols * 18 - 31, 22, (240, 110, 30), .45, "Lava")])
        for tx, w, col, fill, nm in T:
            y0, y1 = iy + 4, iy + 60; p = 3 if w > 9 else 2; d.rounded_rectangle([tx, y0, tx + w, y1], 5 if w > 9 else 2, fill=mix(th["bg"], (0, 0, 0), .5), outline=rim); f = y0 + p if tide and nm == "Water" else int(y1 - p - (y1 - y0 - 2 * p) * fill); d.rectangle([tx + p, f, tx + w - p, y1 - p], fill=col); d.line([tx + p, f, tx + w - p, f], fill=mix(col, WHITE, .5)); [d.point((tx + p + 1 + i * 5 % max(1, w - 2 * p - 1), f + 5 + i * 7 % max(6, y1 - f - 9)), fill=mix(col, WHITE, .4)) for i in range(6 if w > 9 else 2)]
            if w > 9: d.line([tx + 5, y0 + 5, tx + 5, y1 - 7], fill=mix(col, WHITE, .65))
            d.rectangle([tx + w // 2 - w // 4, y0 - (4 if w > 9 else 3), tx + w // 2 + w // 4 + (w < 9), y0], fill=th["trimd"], outline=rim)
            if nm: text(im, tx + w // 2, y1 + 5, "endless" if tide and nm == "Water" else nm, mix(col, WHITE, .45), "c")
            if nm == "Water" and tide: [d.ellipse([tx + 6 + q, y0 + 24, tx + 11 + q, y0 + 29], outline=WHITE) for q in (0, 5)]
    y = cy + R + 15; text(im, cx, y, "%d slots" % slots, WHITE, "c")
    for i in range(10): x = cx - 41 + i * 9; a = i <= k; c = DOTS[i] if a else mix(th["trimd"], (0, 0, 0), .3); d.polygon([(x, y + 15), (x + 3, y + 12), (x + 6, y + 15), (x + 3, y + 18)], fill=c, outline=WHITE if i == k else None)
    y += 23; P = [("Sort", "tidy", 0), ("Pull", "on", 1), ("Beam", "chest", 3), ("Bound", "always", 4)] if k > 4 else [("Sort", "tidy", 0)]
    for i, (n, st, need) in enumerate(P):
        ok = unlocked >= need; yy = y + i * 17; d.rounded_rectangle([X + 11, yy, X + 103, yy + 14], 3, fill=th["panel"] if ok else mix(th["panel"], th["bg"], .6), outline=th["trim"] if ok and k != 9 else rain(i / 4) if ok else mix(th["edge"], th["bg"], .5)); col = th["acc"] if ok else mix(GRAY, th["bg"], .5)
        glyph(d, n, X + 16, yy + 3, col); text(im, X + 30, yy + 4, n, WHITE if ok else col); text(im, X + 99, yy + 4, st if ok else "tier %d" % {1: 6, 3: 8, 4: 9}[need], col, "r")
    if TIP.get(k):
        w = max(tw(q) for q in TIP[k]) + 9; tx, ty = min(gx + HOT[k][0] * 18 + 20, X + W - w - 12), gy + max(1, HOT[k][1]) * 18 + 25; d.rounded_rectangle([tx, ty, tx + w, ty + 25], 3, fill=mix(th["bg"], (0, 0, 0), .45), outline=th["acc"]); text(im, tx + 5, ty + 4, TIP[k][0], th["acc"]); text(im, tx + 5, ty + 14, TIP[k][1], GRAY)
    big = im.resize((CW * S, CH * S), Image.NEAREST)
    for x, y, v in COUNTS: t = Image.new("RGBA", (tw(v) + 2, 10)); text(t, 0, 0, v, WHITE); t = t.resize((t.width * 2, 20), Image.NEAREST); big.alpha_composite(t, ((x + 16) * S - t.width + 3, (y + 16) * S - 16))
    if k != 9:
        p = Image.open(os.path.join(SHOTS, "pack_%d.png" % k)).convert("RGBA"); m = Image.new("L", p.size); w = (R + 2) * S; ImageDraw.Draw(m).ellipse([p.width / 2 - w, p.height / 2 - w, p.width / 2 + w, p.height / 2 + w], fill=255); a = np.asarray(p).copy(); a[..., 3] = np.minimum(a[..., 3], np.asarray(m)); big.alpha_composite(Image.fromarray(a, "RGBA"), (cx * S - p.width // 2 + 1, cy * S - p.height // 2 + 1))
    if core: q = sing(core[0], 63); big.alpha_composite(q, (ox * S - 30, oy * S - 30))
    a = np.asarray(big, float).copy(); br = np.where(((a[..., :3].max(-1) > 205) & (a[..., :3].max(-1) - a[..., :3].min(-1) > 70) & (a[..., 3] > 0))[..., None], a[..., :3], 0); a[..., :3] = np.clip(a[..., :3] + np.asarray(Image.fromarray(br.astype(np.uint8)).filter(ImageFilter.GaussianBlur(6)), float) * .5, 0, 255); return Image.fromarray(a.astype(np.uint8), "RGBA")


def night(name, t, big=1):
    """the last pack: a black cut-out you look through into the night, and the night is falling into its window"""
    b = Image.open(os.path.join(SHOTS, "night_%s_body.png" % name)).convert("RGBA"); q = np.asarray(Image.open(os.path.join(SHOTS, "night_%s_mark.png" % name)).convert("RGBA"))[..., 3] > 128
    ys, xs = np.nonzero(q); cx, cy = xs.mean(), ys.mean(); r = (ys.max() - ys.min() + 1) / 2 * .5; sq = min(1, (xs.max() - xs.min() + 1) / (ys.max() - ys.min() + 1)); a = np.asarray(b).astype(float); al = a[..., 3] / 255; H, W = al.shape
    lum = a[..., :3].mean(-1); trim = (lum > 222) & (al > .5); body = (al > .5) & ~trim; yy, xx = np.mgrid[0:H, 0:W]; A = np.arctan2(yy - cy, (xx - cx) / sq)
    k = {"big": 1, "tile": .7}.get(name, .5); s = Image.new("RGBA", (W, H)); sky(s, 0, 0, W, H, (cx, cy), t, .55 * k, False, 34); c = np.asarray(s).astype(float)[..., :3]
    bright = c.max(-1, keepdims=True) > 135; c = np.where(bright, c, c * np.array([.3, .27, .42])); st = random.Random(21)
    for i in range(300 if name == "big" else 170 if name == "tile" else 90):                  # bold stars, the ones you know it by
        x, y, w = int(st.random() * W), int(st.random() * H), .55 + .45 * math.sin(2 * math.pi * (t + st.random())); v = np.array([225, 232, 255]) * (.6 + .4 * w); z = st.random() < (.34 if name == "big" else .12); c[y:y + 1 + z, x:x + 1 + z] = v
        if z and w > .8 and 1 < x < W - 3 and 1 < y < H - 3: c[y - 1, x:x + 2] = c[y + 2, x:x + 2] = v * .5; c[y:y + 2, x - 1] = c[y:y + 2, x + 2] = v * .5
    bright = c.max(-1, keepdims=True) > 90; lum = np.asarray(Image.fromarray(np.clip(lum, 0, 255).astype(np.uint8)).filter(ImageFilter.MedianFilter(3)), float); gx = np.abs(np.diff(lum, axis=1, prepend=lum[:, :1])) + np.abs(np.diff(lum, axis=0, prepend=lum[:1])); inner = np.roll(body, 1, 0) & np.roll(body, -1, 0) & np.roll(body, 1, 1) & np.roll(body, -1, 1)
    c += np.where(inner & body & ~bright[..., 0], np.where(gx > 24, np.clip(16 + gx * .7, 0, 52), np.clip(lum - 60, 0, 90) * .1), 0)[..., None] * np.array([.62, .62, 1.0])      # creases, so that it still reads as a bag
    edge = body & ~inner; c[edge] = np.array([176, 184, 236]); rb = rainbow(A + 2 * math.pi * t) * 120 + 135; c[trim] = rb[trim]
    o = Image.fromarray(np.dstack([np.clip(c, 0, 255), np.where(al > .5, 255, 0)]).astype(np.uint8), "RGBA"); full = Image.new("RGBA", (W, H)); d = ImageDraw.Draw(full); rr = random.Random(6)
    for i in range(46):                                            # loose stars from outside get caught too
        a0, p = rr.random() * 6.2832, (rr.random() + t) % 1; R = min(W, H) * .56; f = lambda p: (cx + math.cos(a0 + 1.6 * p * p) * (R * (1 - p) ** .6 + 2) * sq, cy + math.sin(a0 + 1.6 * p * p) * (R * (1 - p) ** .6 + 2)); w = min(1, p * 5); n = int(2 + p * 7) if name != "steve" else int(1 + p * 4)
        for j in range(n, 0, -1): d.line([f(max(0, p - j * .012)), f(max(0, p - (j - 1) * .012))], fill=mix((225, 230, 255), rain(a0 / 6.28), .2 + .5 * p) + (int(255 * w * (1 - j / (n + 1))),))
        d.point(f(p), fill=(255, 255, 255, int(255 * w)))
    o.alpha_composite(full); n = int(r * 5.6) // 2 * 2; h = hole(n, r, t); h = h.resize((max(1, round(n * sq)), n), Image.NEAREST); L = Image.new("RGBA", (W, H)); L.paste(h, (round(cx - h.width / 2), round(cy - n / 2))); o.alpha_composite(L)
    return o.resize((W * big, H * big), Image.NEAREST)


def bloom(im, r=6, k=.5):
    a = np.asarray(im, float); br = np.where(((a.max(-1) > 205) & (a.max(-1) - a.min(-1) > 60))[..., None], a, 0); return Image.fromarray(np.clip(a + np.asarray(Image.fromarray(br.astype(np.uint8)).filter(ImageFilter.GaussianBlur(r)), float) * k, 0, 255).astype(np.uint8))


def gif(fr, name):
    pal = Image.new("RGB", (fr[0].width, fr[0].height * 3)); [pal.paste(fr[i * len(fr) // 3], (0, i * fr[0].height)) for i in range(3)]; n = pal.convert('HSV').split()[1].point(lambda v: 255 if v > 90 else 0); z = np.asarray(pal)[np.asarray(n) > 0]; z = np.unique(z // 6 * 6, axis=0); z = z[:len(z) // 64 * 64].reshape(-1, 64, 3); pal = pal.resize((pal.width // 2, pal.height // 2), Image.NEAREST); both = Image.new('RGB', (max(pal.width, 64 * 9), pal.height + len(z))); both.paste(pal, (0, 0)); [both.paste(Image.fromarray(z.astype(np.uint8)), (64 * i, pal.height)) for i in range(9)]; pal = both.quantize(255, Image.MEDIANCUT)
    fr = [q.quantize(palette=pal, dither=0) for q in fr]; fr[0].save(os.path.join(OUT, name), save_all=True, append_images=fr[1:], duration=50, loop=0)


def upgrades():
    from PIL import ImageFont
    F = lambda n, b=True: ImageFont.truetype("segoeuib.ttf" if b else "segoeui.ttf", n)
    m = sheet(screen(7, 14, 6, 216, 8, 1, 3, .1, [("xp", 2), ("feed", 2), ("refill", 1), None], ("tidal_singularity_5", hx("#59c8ff")))); W = 1440; A = Image.new("RGB", (W, 1690), (13, 12, 22)); d = ImageDraw.Draw(A)
    d.text((W // 2, 44), "Upgrades for the Drifter Packs", (255, 255, 255), F(38), anchor="mm"); d.text((W // 2, 82), "plug-ins on the right side, a singularity in the socket by the window", (154, 162, 184), F(20, False), anchor="mm"); A.paste(m, ((W - m.width) // 2, 104)); y = 104 + m.height + 26
    def card(x, y, w, h, art, name, c, lines):
        d.rounded_rectangle([x, y, x + w, y + h], 8, fill=(24, 20, 42), outline=mix(c, (24, 20, 42), .5), width=2); A.paste(art, (x + w // 2 - art.width // 2, y + 14), art); d.text((x + w // 2, y + 116), name, c, F(22), anchor="mm"); [d.text((x + w // 2, y + 146 + i * 23), q, (200, 200, 218), F(16, False), anchor="mm") for i, q in enumerate(lines)]
    d.text((30, y), "Plug-ins", (255, 255, 255), F(26)); y += 44; w = (W - 60 - 4 * 14) // 5
    for i, (n, nm, c, L) in enumerate((("tank", "Bigger Tanks", "#59b8ff", ("from 32 up to 64, 128, 256", "and 512 buckets a tank")), ("xp", "XP Tank", "#9dff4a", ("saves your levels in the pack,", "take them out any time")), ("feed", "Auto Feed", "#ff9f5a", ("eats from the pack for you", "when you get hungry")), ("refill", "Refill (idea)", "#ffe06a", ("tops up the stack in your", "hand while you build")), ("trash", "Trash Filter (idea)", "#ff6b7a", ("throws away the items", "you choose")))): card(30 + i * (w + 14), y, w, 206, module(n, 4).resize((80, 80), Image.NEAREST), nm, hx(c), L)
    y += 232; d.text((30, y), "Singularities", (255, 255, 255), F(26)); y += 44; w = (W - 60 - 6 * 12) // 7
    for i, (n, nm, c, L) in enumerate((("matter_singularity_5", "Matter", "#d8aa82", ("more slots,", "+27 for each level")), ("tidal_singularity_5", "Tidal", "#5ab4ff", ("endless water, 2048 lava,", "2048 of any other liquid")), ("light_singularity_5", "Light", "#ffd75a", ("makes its own power,", "charges your tools")), ("living_singularity_5", "Living", "#6edc5a", ("food fills you more,", "slowly heals you")), ("soul_singularity_5", "Soul", "#ff5a6e", ("more XP from mobs,", "straight to the tank")), ("black_hole_singularity", "Black Hole", "#ffe6c0", ("all five boosts", "at once")), ("cosmic_black_hole", "Cosmic", "#d9b8ff", ("all five boosts,", "twice as strong")))): card(30 + i * (w + 12), y, w, 206, sing(n, 84), nm, hx(c), L)
    A = A.crop((0, 0, W, y + 236)); A.save(os.path.join(OUT, "upgrades.png"))


def sheet(im): b = Image.new("RGBA", im.size, (24, 26, 34, 255)); b.alpha_composite(im); return b.convert("RGB")
if __name__ == "__main__":
    save = lambda im, n: sheet(im).save(os.path.join(OUT, n)); last = lambda t: screen(9, 14, 6, 270, 64, 1, 5, t); N = 60
    SIZE = [(9, 3), (9, 6), (12, 6), (12, 6), (12, 6), (14, 6), (14, 6), (14, 6), (14, 6), (14, 6)]; menus = [sheet(screen(k, *SIZE[k], 27 * (k + 1), [1, 1, 1, 1, 1, 2, 4, 8, 16, 64][k], [0, 1, 1, 1, 1, .5, .8, .7, .9, 1][k], max(0, k - 4), .1)) for k in range(10)]
    for k, m in enumerate(menus): m.save(os.path.join(OUT, "screen_%02d_%s.png" % (k + 1, NAMES[k].lower())))
    G = 24; small = [m.resize((m.width * 2 // 3, m.height * 2 // 3), Image.LANCZOS) for m in menus]; cw = max(m.width for m in small); pairs = [small[i:i + 2] for i in range(0, 10, 2)]; hs = [max(m.height for m in p) for p in pairs]; A = Image.new("RGB", (cw * 2 + G * 3, sum(hs) + G * 6), (24, 26, 34)); y = G
    for p, h in zip(pairs, hs): [A.paste(m, (G + i * (cw + G) + (cw - m.width) // 2, y + (h - m.height) // 2)) for i, m in enumerate(p)]; y += h + G
    A.save(os.path.join(OUT, "all_menus.png"))
    if "full" in sys.argv:                                         # every menu with its rack of plug-ins, and from the sixth on a singularity in the socket
        X1, FD, RF, TR, TK = ("xp", 1), ("feed", 1), ("refill", 1), ("trash", 1), ("tank", 2); X3, FD3 = ("xp", 3), ("feed", 3)
        RACK = [[FD], [X1], [X1, FD], [X1, None], [X1, FD, RF], [X1, FD, None], [X3, FD, RF, None], [TK, X3, FD, RF], [("tank", 4), X3, FD3, RF, None], [X3, FD3, RF, TR, None]]
        CORE = [None] * 5 + [("light_singularity_2", hx("#ffd75a")), ("tidal_singularity_5", hx("#59c8ff")), ("living_singularity_4", hx("#6edc5a")), ("soul_singularity_5", hx("#ff5a6e")), ("cosmic_black_hole", hx("#e6d4ff"))]
        EX = [0] * 10; full = lambda k, t=.1: sheet(screen(k, *SIZE[k], 27 * (k + 1) + (270 if k == 9 else 0), [1, 1, 1, 1, 1, 2, 4, 8, 16, 64][k], [0, 1, 1, 1, 1, 1, .8, .7, .9, 1][k], max(0, k - 4), t, RACK[k], CORE[k])); ms = [full(k) for k in range(10)]
        for nm, part in (("menus_1_vanilla.png", ms[:5]), ("menus_2_ours.png", ms[5:])):
            cw = max(m.width for m in part); rows = [part[:2], part[2:4], part[4:]]; hs = [max(m.height for m in r) for r in rows]; B = Image.new("RGB", (cw * 2 + G * 3, sum(hs) + G * 4), (24, 26, 34)); y = G
            for r, h in zip(rows, hs):
                x = (B.width - sum(m.width for m in r) - G * (len(r) - 1)) // 2
                for m in r: B.paste(m, (x, y + (h - m.height) // 2)); x += m.width + G
                y += h + G
            B.save(os.path.join(OUT, nm))
        if "gif" in sys.argv: gif([(lambda q: q.resize((q.width * 2 // 3, q.height * 2 // 3), Image.LANCZOS))(full(9, i / 60)) for i in range(60)], "menu_black_hole.gif")
        sys.exit()
    if "upgrades" in sys.argv: upgrades(); sys.exit()
    p1, p2 = (Image.open(os.path.join(SHOTS, n)).convert("RGBA") for n in ("packs_1_all_tiers.png", "packs_2_worn.png"))
    def put(p, box, name, t): q = p.crop(box); q.alpha_composite(night(name, t, 2)); return bloom(q.convert("RGB"))
    T1, T2, T3 = (1288, 644, 1592, 994), (1280, 105, 1600, 505), (1280, 545, 1600, 965)
    a = p1.copy(); a.paste(put(p1, T1, "tile", .1), T1[:2]); a.convert("RGB").save(os.path.join(OUT, "sheet_1_all_tiers.png")); a = p2.copy(); a.paste(put(p2, T2, "steve", .1), T2[:2]); a.paste(put(p2, T3, "suit", .1), T3[:2]); a.convert("RGB").save(os.path.join(OUT, "sheet_2_worn.png"))
    def trio(t):
        c = Image.new("RGBA", (1140, 520), (9, 8, 18, 255)); d = ImageDraw.Draw(c); rr = random.Random(1); [d.point((rr.random() * 1140, rr.random() * 520), fill=(120, 124, 160)) for _ in range(160)]; c.alpha_composite(night("big", t, 2), (15, 10))
        for b, n, x in ((T2, "steve", 490), (T3, "suit", 815)): c.paste(put(p2, b, n, t), (x, 55 if n == "suit" else 65))
        return bloom(c.convert("RGB"))
    trio(.1).save(os.path.join(OUT, "bag_black_hole.png"))
    if "gif" in sys.argv: gif([trio(i / N) for i in range(N)], "bag_black_hole.gif"); gif([(lambda q: q.resize((q.width * 2 // 3, q.height * 2 // 3), Image.LANCZOS))(sheet(last(i / N))) for i in range(N)], "screen_black_hole.gif")
