"""Everything of Conjunction that isn't code: the list of stars, pictures, models, recipes, words and the guide, written into stars-mod.
  python tools/star_art.py [art] [data]"""
import json, math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
import star_draw as D
from star_draw import *
from star_data import K
from PIL import Image, ImageDraw
R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "stars-mod", "src", "main", "resources"); A = os.path.join(R, "assets", "conjunction"); DA = os.path.join(R, "data", "conjunction")
def put(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); o.save(p, optimize=True) if isinstance(o, Image.Image) else open(p, "w", encoding="utf8", newline="\n").write(o if isinstance(o, str) else json.dumps(o, indent=1, ensure_ascii=False) + "\n")
what = sys.argv[1:] or ["art", "data"]; N = 16; ONLY = what[1] if what[0] == "one" else ""; what = ["art"] if ONLY else what

class See(Cv):
    """a picture on nothing: drawn on black and on grey, and what differs is see-through"""
    PH = 0
    def __init__(s, w, h, bg):
        s.w, s.h = w, h; s.a = np.full((h, w, 3), bg, float); s.Y, s.X = np.mgrid[0:h, 0:w].astype(float)
    def sphere(s, cx, cy, r, c, t=0, crust=0, hot=0, front=None): Cv.sphere(s, cx, cy, r, c, t + See.PH, crust, hot)
    def flames(s, cx, cy, r, c, n, l, seed=0):
        a = np.arctan2(s.Y-cy, s.X-cx); d = np.hypot(s.X-cx, s.Y-cy); p = np.stack([np.cos(a)*2 + .45*math.cos(See.PH), np.sin(a)*2 + .45*math.sin(See.PH), d/r*1.2 + seed], -1)
        f = noise(p, n)**1.5*l*r*1.7; m = (d > r-1) & (d < r+f); q = (d-r)/np.maximum(f, .1); P = np.array(ramp(c)); i = np.clip((5-q*4 + B4[s.Y.astype(int) % 4, s.X.astype(int) % 4]), 1, 5).astype(int); s.a[m] = P[i][m]
def both(f):
    o = []
    for bg in (0, .25): cv = See(96, 96, bg); f(cv); o.append(cv.a)
    al = 1 - np.abs(o[1]-o[0]).max(-1)/.25; p = np.clip(o[0], 0, 1); al = np.clip(np.maximum(al, p.max(-1)), 0, 1); return p, al
def frames(f, n=N):
    o = []
    for k in range(n): See.PH = k/n*2*math.pi; o.append(f())
    See.PH = 0; return Image.fromarray(np.concatenate(o))
def rgba(rgb, al): return np.concatenate([np.clip(rgb, 0, 1)*255 + .5, np.clip(al, 0, 1)[..., None]*255 + .5], -1).astype("uint8")
def plain(f): p, al = both(f); return rgba(p/np.maximum(al, .004)[..., None], al)
MARK = np.array([1., 0, 0])
def parts(f):
    """a picture in MARK, taken apart into how much of the star's own colour and how much white: two layers, so one picture serves every star"""
    p, al = both(lambda cv: f(cv, MARK)); c = p/np.maximum(al, .004)[..., None]; w = np.clip(c[..., 1]*1.02 - .02, 0, 1); w = np.where(c[..., 0] > .97, w, 0); m = np.clip((c[..., 0]-w)/np.maximum(1-w, .02), 0, 1); m = np.where(w > .97, 1, m)
    return rgba(np.repeat(m[..., None], 3, -1), al), rgba(np.ones_like(c), w*al)
def strip(name, im, time=3):
    if ONLY and ONLY != name.replace("_shine", "") and not (ONLY == "rest" and im.height == im.width): return
    put(A + "/textures/item/star/%s.png" % name, im)
    if im.height > im.width: put(A + "/textures/item/star/%s.png.mcmeta" % name, {"animation": {"frametime": time}})
def two(name, f):
    if ONLY and ONLY != name: return
    a, b = [], []
    for k in range(N): See.PH = k/N*2*math.pi; x, y = parts(f); a.append(x); b.append(y)
    See.PH = 0; strip(name, Image.fromarray(np.concatenate(a))); strip(name + "_shine", Image.fromarray(np.concatenate(b)))

def rank(r):
    def f(cv, c):
        if r < 6: return D.star(cv, 48, 48, c, r, .6)
        cx = cy = 48; P = ramp(c); cv.glow(cx, cy, 46, c, .7); q = See.PH
        for sg in (-1, 1):
            for k in range(14, 47):
                w = 1.5 + k*.04
                for o in np.arange(-w, w+.5, .5): cv.px(cx+o+sg*k*.12, cy-sg*k, P[6] if abs(o) < w*.35 else P[4], (1-k/50)*(1-abs(o)/w*.5))
        d = np.hypot(cv.X-cx, cv.Y-cy); a = np.arctan2(cv.Y-cy, cv.X-cx); bay = B4[cv.Y.astype(int) % 4, cv.X.astype(int) % 4]; Q = np.array(P)
        def disc(v, sw, m, lo): i = np.clip(v*4.2 + sw*3.2 + bay-.6, lo, 6).astype(int); m = m & (i > 0); cv.a[m] = Q[i][m]
        sw = noise(np.stack([np.cos(a+d*.09-q)*2.2, np.sin(a+d*.09-q)*2.2, d*.07], -1), 2.4); disc(1-(d-17)/8, sw, (d > 17) & (d < 25), 0)
        dd = np.hypot(cv.X-cx, (cv.Y-cy)/.24); b = np.arctan2((cv.Y-cy)/.24, cv.X-cx); s2 = noise(np.stack([np.cos(b+dd*.05-q)*2.2, np.sin(b+dd*.05-q)*2.2, dd*.05], -1), 2.4); cv.a[d < 16.5] = 0
        disc(1-(dd-14)/32, s2, (dd > 14) & (dd < 45) & ((cv.Y > cy-1.5) | (d > 24)), 0)
    return f

if what == ["art"] and not ONLY or what == ["art", "data"]:
    import subprocess; J = ["rank%d" % r for r in range(1, 7)] + "dust ember heart tide frost inferno terra verdant harvest spore prism geode deep relic ender wishing eclipse wanderer echo rest".split()
    P = []
    for n in J:
        while sum(p.poll() is None for p in P) >= 6: P[0].poll(); __import__("time").sleep(.05)
        P.append(subprocess.Popen([sys.executable, __file__, "one", n]))
    assert all(p.wait() == 0 for p in P); what = ["data"] if "data" in what else []
if "art" in what:
    for r in range(1, 7): two("rank%d" % r, rank(r))
    def dust(cv, c):
        r = np.random.RandomState(4); cv.glow(48, 48, 34, c, .35)
        for i in range(620): q = r.rand()**.7; a = r.randint(3)*2.094 + q*4.6 + r.normal(0, .22) + See.PH; d = q*36; cv.px(48+math.cos(a)*d, 48+math.sin(a)*d*.55 + r.normal(0, 1), ramp(c)[r.choice([2, 3, 4, 5]) if q < .6 else r.choice([1, 2, 3])])
        cv.sphere(48, 48, 3, c, hot=.4)
    two("dust", dust)
    def ember(cv, c): cv.glow(48, 48, 30, c, .4); cv.ring(48, 48, 25, 8, c, "back", -.2, 2, .5); cv.sphere(48, 48, 9, c, .4, crust=.4); cv.ring(48, 48, 25, 8, c, "front", -.2, 2, .5)
    two("ember", ember)
    def heart(cv): c = C["star"]; cv.glow(48, 48, 46, c, .8); cv.flames(48, 48, 20, c, 2.6, .5); cv.sphere(48, 48, 20, c, .4, hot=.15)
    if not ONLY or ONLY == "heart": strip("heart", frames(lambda: plain(heart)))
    for n, f in dict(tide=D.tide, frost=D.frost, inferno=D.inferno, terra=D.terra, verdant=D.verdant, harvest=D.harvest, spore=D.spore, prism=D.prism, geode=D.geode, deep=D.deep, relic=D.relic, ender=D.ender2, wishing=D.wish, eclipse=D.eclipse).items():
        if not ONLY or ONLY == n: strip(n, frames(lambda: plain(f)))
    def wander(cv):
        c = hexc("#7fd8ff")
        for k in range(46, 0, -1):
            q = k/46
            for o in np.arange(-7*(1-q*.5), 7*(1-q*.5) + .5):
                if noise(np.array([[k*.2 - See.PH*0, o*.5 + math.cos(See.PH), 1. + math.sin(See.PH)]]), 1.)[0] > q*.72: cv.px(48-8+k*1.0, 48+o, ramp(c)[5 if q < .2 else 4 if q < .45 else 3 if q < .7 else 2])
        cv.glow(40, 48, 30, c, .7); cv.sphere(40, 48, 12, c, .3, hot=.25)
    if not ONLY or ONLY == "wanderer": strip("wanderer", frames(lambda: plain(wander)))
    def echo(cv):
        g = hexc("#8f7bff"); cv.glow(48, 48, 44, g, .55); cv.sphere(48, 48, 12, g, hot=.1)
        for j, r0 in enumerate((18, 24, 30, 36, 42)):
            for k in range(230):
                q = k/230*6.283
                if int((k/230*24 + j + See.PH/6.283*(2 if j % 2 else -2)) % 2) == 0: cv.px(48+math.cos(q)*r0, 48+math.sin(q)*r0, ramp(g)[4 if j < 2 else 3], .95-.12*j)
    if not ONLY or ONLY == "echo": strip("echo", frames(lambda: plain(echo)))
    if ONLY and ONLY != "rest": sys.exit()
    strip("moon", Image.fromarray(plain(lambda cv: cv.sphere(48, 48, 40, np.array([.6, .55, .75]), 1))).resize((32, 32), 0))
    def nova(cv, c): [D.nova(cv)]
    strip("nova", Image.fromarray(plain(D.nova)))
    # comet head and tail of what is collided, in the item's own colour
    def comet(cv, c): cv.glow(30, 48, 26, c, .7); cv.comet(30, 48, 1, 0, 60, c, 0); cv.sphere(30, 48, 9, c, hot=.3)
    two("comet", comet) if not ONLY else [strip(q, Image.fromarray(z)) for q, z in zip(("comet", "comet_shine"), parts(comet))]
    def bang(cv, c):
        cv.glow(48, 48, 48, c, 1.)
        for k in range(24):
            q = k*math.pi/12 + .13; l = (46, 20, 32, 16)[k % 4]
            for r in np.arange(2, l, .5): cv.px(48+math.cos(q)*r, 48+math.sin(q)*r, one if r < l*.6 else ramp(c)[4], 1-r/l*.5)
        cv.sphere(48, 48, 9, c, hot=.8)
    x, y = parts(bang); strip("bang", Image.fromarray(x)); strip("bang_shine", Image.fromarray(y))
    def shock(cv, c):
        a = np.arctan2(cv.Y-48, cv.X-48); d = np.hypot(cv.X-48, cv.Y-48); m = (np.abs(d-44) < 1.6) & (noise(np.stack([np.cos(a)*3, np.sin(a)*3, a*0], -1), 2) > .36); cv.a[m] = ramp(c)[5]
    x, y = parts(shock); strip("shock", Image.fromarray(x)); strip("shock_shine", Image.fromarray(y))
    # an orbit: a dashed line of gold, 256 across
    o = np.zeros((256, 256, 4), "uint8")
    for k in range(3000):
        q = k/3000*2*math.pi
        if k % 75 < 48:
            for r in (125, 126): o[int(round(127.5+math.sin(q)*r)), int(round(127.5+math.cos(q)*r))] = (240, 190, 90, 210)
    put(A + "/textures/block/orbit.png", Image.fromarray(o))
    # the floor: rings of gold on the tiles, laid over all 25 when the galaxy stands
    g = np.zeros((160, 160, 4), "uint8"); yy, xx = np.mgrid[0:160, 0:160]; d = np.hypot(xx-79.5, yy-79.5); a = np.arctan2(yy-79.5, xx-79.5)
    for r in (22, 46, 71): m = np.abs(d-r) < 1.1; g[m] = (255, 205, 100, 255); m = np.abs(d-r-1.6) < .6; g[m] = (150, 98, 40, 255)
    rn = np.random.RandomState(3)
    for r, n in ((34, 12), (58.5, 20)):
        for k in range(n):
            q = k/n*2*math.pi; bits = rn.rand(5, 3) > .45
            for v in range(5):
                for u in range(3):
                    if bits[v, u]: X, Y = 79.5+math.cos(q)*(r+v-2)-math.sin(q)*(u-1), 79.5+math.sin(q)*(r+v-2)+math.cos(q)*(u-1); g[int(round(Y)), int(round(X))] = (176, 140, 255, 235)
    put(A + "/textures/block/rings.png", Image.fromarray(g))
    # block faces
    r = np.random.RandomState(11)
    def face(base, edge, f=None):
        im = np.zeros((16, 16, 3)); n = r.rand(16, 16)*.12 + .94; im[:] = np.array(base); im *= n[..., None]
        im[0, :] = im[:, 0] = np.array(edge)*1.12; im[15, :] = im[:, 15] = np.array(edge)*.62
        if f: f(im)
        return Image.fromarray((np.clip(im, 0, 1)*255).astype("uint8"))
    def speck(im):
        for x, y, c in ((3, 4, "#b58cff"), (11, 6, "#e9e6ff"), (6, 11, "#8fd0ff"), (13, 12, "#ffcf7a"), (9, 2, "#6f6aa8")): im[y, x] = hexc(c)
    put(A + "/textures/block/tile.png", face((.27, .23, .39), (.40, .35, .54), speck))
    put(A + "/textures/block/stone.png", face((.33, .29, .45), (.44, .40, .58))); put(A + "/textures/block/dark.png", face((.15, .12, .24), (.24, .20, .36)))
    def gold(im): im[4:12, 4:12] *= .86; im[4, 4:12] = im[4:12, 4] = np.array((.62, .42, .16)); im[11, 5:12] = im[5:12, 11] = np.array((1, .86, .5))
    put(A + "/textures/block/gold.png", face((.92, .68, .28), (1, .83, .45), gold))
    put(A + "/textures/block/glow.png", face((1, .80, .42), (1, .93, .70)))
    # catalysts: a stone of six kinds in a ring of gold; the orbits: rings within rings
    CAT = ["#ff8a3a", "#cfe0ff", "#ffd84a", "#7fd8ff", "#c07bff", "#7a4dff"]
    for k, col in enumerate(CAT):
        im = np.zeros((32, 32, 4)); y, x = np.mgrid[0:32, 0:32]; d = np.hypot(x-15.5, y-15.5); a = np.arctan2(y-15.5, x-15.5); c = hexc(col); P = np.array(ramp(c)); b = B4[y % 4, x % 4]
        m = (d < 14.6) & (d > 11.6); G = np.array(ramp(hexc("#e9ae4a"))); i = np.clip((3.4 - np.sin(a+.8)*1.7 + b), 1, 5).astype(int); im[m, :3] = G[i][m]; im[m, 3] = 1
        for q in range(6): X, Y = 15.5+math.cos(q*math.pi/3+.52)*13.1, 15.5+math.sin(q*math.pi/3+.52)*13.1; m = np.hypot(x-X, y-Y) < 1.7; im[m, :3] = P[4]; im[m, 3] = 1
        core = d < 10.4 if k in (0, 2) else (np.hypot(x-15.5, y-15.5) < 10) & ~(np.hypot(x-20.5, y-12) < 8) if k == 1 else (np.abs(x-15.5)/7 + np.abs(y-15.5)/10.5 < 1) if k == 3 else d < 9.8
        n = noise(np.stack([x/5., y/5., x*0+k*3.3], -1), 1.6); L = 3.1 - (x-15.5)*.09 - (y-15.5)*.12 + (n-.5)*4 + b
        if k == 4: L = 2.2 + 3.4*noise(np.stack([np.cos(a+d*.35)*2, np.sin(a+d*.35)*2, d*.1], -1), 1.9) + b
        if k == 5: L = np.where(d < 5.6, 0, 6.2-(d-5.6)*1.25 + b)
        i = np.clip(L, 0, 6).astype(int); im[core, :3] = P[i][core]; im[core, 3] = 1
        if k == 5: im[d < 5, :3] = 0
        put(A + "/textures/item/catalyst_%d.png" % (k+1), Image.fromarray((np.clip(im, 0, 1)*255).astype("uint8")))
    for k in (2, 3):
        im = np.zeros((32, 32, 4)); G = ramp(hexc("#e9ae4a"))
        for j in range(k):
            t = (.55, -.55, 1.57)[j]
            for q in np.arange(0, 6.283, .02):
                for r0 in (13, 13.8): X, Y = math.cos(q)*r0, math.sin(q)*r0*.42; X, Y = X*math.cos(t)-Y*math.sin(t), X*math.sin(t)+Y*math.cos(t); u, v = int(round(15.5+X)), int(round(15.5+Y)); im[v, u] = (*(G[4] if r0 > 13.5 else G[3] if math.sin(q) > 0 else G[2]), 1)
            q = .9 + j*2; X, Y = math.cos(q)*13, math.sin(q)*13*.42; X, Y = X*math.cos(t)-Y*math.sin(t), X*math.sin(t)+Y*math.cos(t); c = ramp(hexc(("#4fe3e0", "#ff5a6e", "#b58cff")[j]))
            for u in range(-2, 3):
                for v in range(-2, 3):
                    if u*u+v*v < 6: im[int(15.5+Y)+v, int(15.5+X)+u] = (*c[5 if u+v < -1 else 4 if u+v < 1 else 3], 1)
        put(A + "/textures/item/orbit_%d.png" % k, Image.fromarray((np.clip(im, 0, 1)*255).astype("uint8")))

# ---------- the windows
GOLD, EDGE = (233, 174, 74), (92, 78, 148)
def sky(W, H, seed, cx, cy):
    y, x = np.mgrid[0:H, 0:W].astype(float); n = noise(np.stack([x/60, y/60, x*0+seed], -1), 1.3)*.6 + noise(np.stack([x/60, y/60, x*0+seed+7], -1), 3.1)*.4; b = B4[y.astype(int) % 4, x.astype(int) % 4]; d = np.hypot(x-cx, y-cy)
    v = np.clip((n-.42)*3.2, 0, 1)*.8 + np.clip(1-d/95, 0, 1)*.5; v = np.floor(np.clip(v, 0, 1.2)*6 + b)/6; h = noise(np.stack([x/90, y/90, x*0+seed+3], -1), 1.); a = np.zeros((H, W, 3)) + np.array([.035, .028, .066]); a += v[..., None]*(np.array([.20, .09, .34])*h[..., None] + np.array([.05, .12, .30])*(1-h[..., None])); r = np.random.RandomState(seed)
    for _ in range(W*H//260): a[r.randint(H), r.randint(W)] = np.array([.8, .85, 1])*r.choice([.3, .5, .9], p=[.6, .3, .1])
    return a
def panel(a, x0, y0, x1, y1, edge=EDGE, fill=(10, 8, 20), k=.72):
    a[y0:y1, x0:x1] = a[y0:y1, x0:x1]*(1-k) + np.array(fill)/255*k; e = np.array(edge)/255; a[y0, x0+1:x1-1] = a[y1-1, x0+1:x1-1] = e; a[y0+1:y1-1, x0] = a[y0+1:y1-1, x1-1] = e*.8
def slotat(a, x, y, edge=(74, 64, 118)): a[y-1:y+17, x-1:x+17] = np.array(edge)/255; a[y:y+16, x:x+16] = np.array((17, 13, 33))/255; a[y, x:x+16] = np.array((9, 7, 18))/255
def frame(a):
    H, W, _ = a.shape; g = np.array(GOLD)/255
    for i, c in enumerate((g*.35, g, g*.6, np.array([.10, .07, .18]))): a[i, i:W-i] = a[H-1-i, i:W-i] = c; a[i:H-i, i] = a[i:H-i, W-1-i] = c
    for X in (0, W-9):
        for Y in (0, H-9):
            for u in range(9):
                for v in range(9):
                    q = abs(u-4)+abs(v-4)
                    if q < 5: a[Y+v, X+u] = g*.35 if q == 4 else g if q > 1 else np.array(hexc("#b58cff")) if q else one
def out(a, W, H, name): im = Image.new("RGBA", (512, 256)); im.paste(Image.fromarray((np.clip(a, 0, 1)*255).astype("uint8")), (0, 0)); put(A + "/textures/gui/%s.png" % name, im)
RAD = [(4, 21), (10, 43), (18, 67)]
def place(i):   # the same numbers are in HeartMenu
    for n, r in RAD:
        if i < n: q = i/n*2*math.pi - math.pi/2; return int(round(81+math.cos(q)*r)) - 8, int(round(86+math.sin(q)*r)) - 8
        i -= n
if "art" in what:
    W, H = 356, 246; a = sky(W, H, 5, 81, 86)
    for n, r in RAD:
        for k in range(900):
            q = k/900*2*math.pi
            if k % 30 < 20: a[int(round(86+math.sin(q)*r)), int(round(81+math.cos(q)*r))] = np.array(GOLD)/255*.75
    for i in range(32):
        x, y = place(i); d = np.hypot(np.mgrid[0:18, 0:18][1]-8.5, np.mgrid[0:18, 0:18][0]-8.5); s = a[y-1:y+17, x-1:x+17]; s[d < 9.2] = np.array((120, 98, 180))/255; s[d < 8.2] = np.array((14, 11, 28))/255
    panel(a, 163, 18, 349, 98); panel(a, 178, 102, 349, 239)
    for r_ in range(4): [slotat(a, 8+c*18, 164+r_*18+(4 if r_ == 3 else 0)) for c in range(9)]
    frame(a); out(a, W, H, "heart")
    W, H = 176, 174; a = sky(W, H, 9, 88, 44); [slotat(a, x, 37, GOLD) for x in (26, 134)]; slotat(a, 80, 60, (160, 130, 230))
    for r_ in range(4): [slotat(a, 8+c*18, 92+r_*18+(4 if r_ == 3 else 0)) for c in range(9)]
    frame(a); out(a, W, H, "collider")
    im = sky(170, 40, 4, 85, 20); out(im, 170, 40, "jei")

if __name__ == "__main__" and "data" in what: import star_words
