"""Lays quests out like star systems: a quest stands in the middle of what hangs on it. Loose ends go round it on an orbit, and between them the ways out lead to its branches, on all sides.
one() does it for one tab. one_page() puts the tabs of all the mods inside Project Gargantua on one page, each as a system of its own round the black hole.
Places only: ids, goals and rewards stay as they are, so nobody loses a finished quest. What was worked out is kept in quest_places.json, so that only tabs that changed are laid out again (needs numpy, and PIL for the pictures)."""
import hashlib, json, math, os
GATHER = 5     # a quest that needs so many others stands by itself: its lines only show while the mouse is on it, or they would run across everything
GAP = .38      # the least room between two quests
SIZE = dict(gear=1.6, huge=3.0)
def size(q): look = q[8] if len(q) > 8 else ''; return SIZE.get(look, 1.3) if look else 1.

# ---- what hangs on what
def tree(Q):
    """the one quest that each hangs on (the latest of all it needs), and what hangs on each"""
    depth = {}
    def dep(k, way=()):
        assert k not in way, ('a circle', k, way)
        if k not in depth: depth[k] = 1 + max([dep(d, way + (k,)) for d in Q[k][2]], default=-1)
        return depth[k]
    for k in Q: dep(k)
    main = {k: max(q[2], key=lambda d: depth[d]) for k, q in Q.items() if q[2]}; kids = {k: [] for k in Q}
    for k, p in main.items(): kids[p].append(k)
    return main, kids
def weight(kids, k): return 1 + sum(weight(kids, c) for c in kids[k])
def long(kids, k): return 1 + max([long(kids, c) for c in kids[k]], default=0)

# ---- one system
def turned(A, a):
    import numpy as np
    c, s = math.cos(a), math.sin(a); return A @ np.array([[c, s], [-s, c]])
def off(P, a, b):
    """lines x points: how far each point is from each line"""
    import numpy as np
    v = b - a; w = P[None] - a[:, None]; u = np.clip((w * v[:, None]).sum(-1) / np.maximum((v * v).sum(-1), 1e-9)[:, None], 0, 1); return np.hypot(*(w - u[..., None] * v[:, None]).transpose(2, 0, 1))
class Piece:
    """quests with their places round the first, and the lines between them"""
    def __init__(s, k, r):
        import numpy as np
        s.k = [k]; s.X = np.zeros((1, 2)); s.r = np.array([r]); s.E = []
    def fits(s, X, r, E):
        """whether quests X and lines E (from, to, the quest of this piece that it starts at) can be added: nothing touches, no line runs over a quest or another line"""
        import numpy as np
        D = ((s.X[:, None] - X[None]) ** 2).sum(-1); lim = s.r[:, None] + r[None] + GAP
        if (D < lim * lim).any(): return False
        if s.E:
            e = np.array(s.E); p, q = s.X[e[:, 0]], s.X[e[:, 1]]
            if (off(X, p, q) < r[None] + .16).any(): return False
        if E:
            a = np.array([x[0] for x in E]); c = np.array([x[1] for x in E]); h = off(s.X, a, c) < s.r[None] + .16
            for n, x in enumerate(E):
                if x[2] is not None: h[n, x[2]] = False
            if h.any(): return False
            if s.E:
                o = lambda u, v, w: (v[..., 0] - u[..., 0]) * (w[..., 1] - u[..., 1]) - (v[..., 1] - u[..., 1]) * (w[..., 0] - u[..., 0])
                A, B, P, Q = a[:, None], c[:, None], p[None], q[None]; z = (o(A, B, P) * o(A, B, Q) < -1e-9) & (o(P, Q, A) * o(P, Q, B) < -1e-9)
                for n, x in enumerate(E):
                    if x[2] is not None: z[n, (e == x[2]).any(1)] = False
                if z.any(): return False
        return True
    def add(s, q, X, at=0):
        import numpy as np
        n = len(s.k); s.k += q.k; s.X = np.vstack([s.X, X]); s.r = np.concatenate([s.r, q.r]); s.E += [(i + n, j + n) for i, j in q.E] + [(at, n)]
def piece(Q, kids, k, root, curl, wide, memo):
    """what hangs on a quest, as one piece. Every branch is laid out by itself and then pushed out along its way as little as it takes"""
    import numpy as np
    if (k, root, curl) not in memo:      # every way out as wide as the next, or wider for what is larger: whichever comes out smaller
        both = [laid(Q, kids, k, root, curl, wide, memo, fair) for fair in ((True, False) if len({weight(kids, c) for c in kids[k]}) > 1 else (True,))]
        def room(p): al = np.ptp(p.X, axis=0); return max(al[0] / wide, al[1]) if root else np.hypot(*p.X.T).max()
        memo[k, root, curl] = min(both, key=room)
    return memo[k, root, curl]
def laid(Q, kids, k, root, curl, wide, memo, fair):
    import numpy as np
    me = Piece(k, size(Q[k]) * .5); cs = kids[k]; r0 = me.r[0]; leaves = [c for c in cs if not kids[c]]; branches = sorted((c for c in cs if kids[c]), key=lambda c: -weight(kids, c))
    if not cs: return me
    sub = lambda c, cu: piece(Q, kids, c, False, cu, wide, memo)
    lines = lambda q, Y: [(me.X[0], Y[0], 0)] + [(Y[p], Y[z], None) for p, z in q.E]
    if len(cs) == 1 and not root:      # a chain bends a little, so that long ones curl up
        q = sub(cs[0], curl); a = curl if long(kids, k) > 4 else 0; u = np.array([math.cos(a), math.sin(a)]); X = turned(q.X, a)
        for d in np.arange(r0 + q.r[0] + .55, 60, .25):
            if me.fits(X + u * d, q.r, lines(q, X + u * d)): break
        me.add(q, X + u * d); return me
    big = max([size(Q[c]) for c in leaves], default=1); turn = 2 * math.pi if root else 2 * math.pi * 130 / 180; rings = 1 if len(leaves) <= 14 else 2 if len(leaves) <= 34 else 3; slots = math.ceil(len(leaves) / rings) + len(branches)
    ring = max(r0 + big / 2 + .6, slots * (big + GAP + .05) / turn if leaves else 0); at = [-turn / 2 + turn * (i + (0 if root else .5)) / slots for i in range(slots)]
    if fair: widths = None
    else: widths = [max(big + GAP + .05, float(min(np.ptp(q.X, axis=0))) + 1.6) for q in (sub(c, curl) for c in branches)]
    # the branches take ways out that lie apart from each other, the biggest straight ahead
    ways, free = [], list(range(slots)); n = len(branches)
    if n: pick = sorted((round((i + .5) * slots / n - .5) for i in range(n)), key=lambda i: abs(at[i])); ways = [at[i] for i in pick]; free = [i for i in free if i not in pick]
    if n and widths:
        need = [big + GAP + .05] * slots
        for i, v in zip(pick, widths): need[i] = v
        all = sum(need); ring = max(ring, all / turn * 1.02 if leaves else 0); go = -turn / 2
        for i, v in enumerate(need): at[i] = go + turn * v / all / 2; go += turn * v / all
        ways = [at[i] for i in pick]
    left = list(leaves)
    for g in range(rings):
        far = ring + g * (big + GAP + .12); take = left[:len(free)] if g < rings - 1 else left; left = left[len(take):]
        use = free if len(take) == len(free) else [free[round(i * (len(free) - 1) / max(1, len(take) - 1))] if len(take) > 1 else free[len(free) // 2] for i in range(len(take))]
        for i, c in zip(use, take): me.add(Piece(c, size(Q[c]) * .5), np.array([[math.cos(at[i]) * far, math.sin(at[i]) * far]]))
    for i, (c, w) in enumerate(zip(branches, ways)):
        u = np.array([math.cos(w), math.sin(w)]); rest = ways[i + 1:]; best = None
        for cu in (curl, -curl):
            q = sub(c, cu)
            for tilt in (0, 20, -20, 40, -40, 65, -65, 90, -90):
                X = turned(q.X, w + math.radians(tilt))
                for d in np.arange(r0 + q.r[0] + .55, 60, .5):
                    if best and d * 2 > best[0]: break
                    Y = X + u * d
                    if not me.fits(Y, q.r, lines(q, Y)): continue
                    if rest:      # the ways of the others stay open
                        B = np.array([[math.cos(x), math.sin(x)] for x in rest]) * 400
                        if (off(Y, np.zeros((len(rest), 2)), B) < q.r[None] + .35).any(): continue
                    al = np.ptp(np.vstack([me.X, Y]), axis=0); cost = d * 2 + (max(al[0] / wide, al[1]) * .6 if root else np.hypot(*Y.T).max() * .5) + abs(tilt) * .01
                    if best is None or cost < best[0]: best = (cost, Y, q)
                    break
        if best is None:
            q = sub(c, curl)      # no room straight out: any other way, and if there is none, over a line
            for strict in (True, False):
                for a in range(0, 360, 12):
                    v = w + math.radians(a); z = np.array([math.cos(v), math.sin(v)])
                    for tilt in (0, 45, -45, 90, -90):
                        X = turned(q.X, v + math.radians(tilt))
                        for d in np.arange(r0 + q.r[0] + .55, 60, .5):
                            if best and d >= best[0]: break
                            if me.fits(X + z * d, q.r, lines(q, X + z * d) if strict else []): best = (d, X + z * d, q); break
                if best: break
        me.add(best[2], best[1])
    return me

PLACES = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'quest_places.json'); KEPT = json.load(open(PLACES, encoding='utf-8')) if os.path.exists(PLACES) else {}; USED = {}
def one(Q, wide=1.25):
    """the places of a tab's quests. What needs nothing and leads on is a system; the biggest is in the middle, the others stand round it"""
    key = hashlib.sha1(json.dumps([5, wide, [[k, q[2], size(q)] for k, q in Q.items()]]).encode()).hexdigest()[:16]
    if key not in KEPT:
        import numpy as np
        main, kids = tree(Q); all = None; memo = {}
        for r in sorted((k for k in Q if k not in main), key=lambda k: -weight(kids, k)):
            m = piece(Q, kids, r, True, math.radians(13), wide, memo)
            if all is None: all = m; continue
            c = (all.X.max(0) + all.X.min(0)) / 2; mid = (m.X.max(0) + m.X.min(0)) / 2; best = None
            for a in range(0, 360, 15):
                u = np.array([math.cos(math.radians(a)), math.sin(math.radians(a))])
                for d in np.arange(0, 120, .7):
                    Y = m.X - mid + c + u * d
                    if np.hypot(*(all.X[:, None] - Y[None]).transpose(2, 0, 1)).min() > 2.3:
                        w = np.ptp(np.vstack([all.X, Y]), axis=0); cost = max(w[0] / wide, w[1]) + d * .2
                        if best is None or cost < best[0]: best = (cost, Y)
                        break
            all.k += m.k; all.X = np.vstack([all.X, best[1]]); all.r = np.concatenate([all.r, m.r])
        KEPT[key] = {k: [round(float(x), 2), round(float(y), 2)] for k, (x, y) in zip(all.k, all.X)}
    USED[key] = KEPT[key]; P = KEPT[key]
    for a in Q:      # nothing may touch
        for b in Q:
            if a < b: assert math.dist(P[a], P[b]) > (size(Q[a]) + size(Q[b])) / 2 + .05, ('two quests touch', a, b)
    return {k: tuple(P[k]) for k in Q}
def save(): open(PLACES, 'w', encoding='utf-8', newline='\n').write('{\n' + ',\n'.join(f'"{k}": {json.dumps(v, ensure_ascii=False, separators=(",", ":"))}' for k, v in sorted(USED.items())) + '\n}\n')
def system(Q):
    """one tab: its quests in their new places, and the orbits behind them"""
    P = one(Q); return {k: (*P[k], *q[2:]) for k, q in Q.items()}, orbits(Q, P)

# ---- pictures
PICTURES = 'charts-mod/src/main/resources/assets/starcharts/textures/quests/'
BOOK = 7 / 6      # the book measures places with the gap between two quests, and sizes without it
def kept(name, draw):
    os.makedirs(PICTURES, exist_ok=True); im = draw(); im.save(PICTURES + name + '.png', optimize=True); return f'starcharts:textures/quests/{name}.png'
def orbits(Q, P):
    """a faint circle wherever at least four loose ends go round a quest"""
    from PIL import Image, ImageDraw
    main, kids = tree(Q); rings = {}; out = []
    for k, p in main.items():
        if not kids[k]: r = round(math.dist(P[k], P[p]), 1); rings[p, r] = rings.get((p, r), 0) + 1
    for (p, r), n in rings.items():
        if n < 4: continue
        px = next((z for z in (64, 96, 128, 192, 256, 384) if z >= r * 32), 512)      # so that the line is about as thick on all of them
        def draw():
            im = Image.new('RGBA', (px, px), (120, 150, 215, 0)); d = ImageDraw.Draw(im); d.ellipse([0, 0, px - 1, px - 1], outline=(120, 150, 215, 84), width=2 if px > 64 else 1); return im
        out.append((kept(f'orbit{px}', draw), *P[p], 2 * r * BOOK, 2 * r * BOOK))
    return out
def label(name, text, colour, scale=3):
    """a line of text as a picture, since the quest book has no headings of its own"""
    from PIL import Image, ImageDraw, ImageFont
    f = ImageFont.load_default_imagefont(); l, t, r, b = f.getbbox(text); a = Image.new('L', (r, b)); ImageDraw.Draw(a).text((0, 0), text, 255, f); a = a.point(lambda v: 255 if v > 99 else 0); a = a.crop(a.getbbox()); im = Image.new('RGBA', (a.width + 1, a.height + 1))
    im.paste((0, 0, 0, 255), (1, 1), a); im.paste((*colour, 255), (0, 0), a); kept(name, lambda: im.resize((im.width * scale, im.height * scale), Image.NEAREST)); return im.width / im.height
def black_hole():
    """Gargantua, in large pixels: the dark disc, the ring of light round it, and the glowing plate before and behind it"""
    import numpy as np
    from PIL import Image
    w, h = 224, 128; y, x = np.mgrid[0:h, 0:w]; x = (x - w / 2 + .5) / 32; y = (y - h / 2 + .5) / 32; r = np.hypot(x, y); hole = .98; light = np.zeros((h, w)); rng = np.random.default_rng(7)
    light += np.exp(-((r - hole - .06) / .045) ** 2) * 1.1 + np.clip(1 - (r - hole) / .75, 0, 1) ** 2.2 * .55 * (r > hole)      # the ring and its glow, the far side of the plate bent over the top
    e = np.hypot(x / 3.2, y / .52); streaks = .8 + .2 * np.sin(e * 34 + rng.random() * 6); near = np.clip(1 - np.abs(e - .68) / .34, 0, 1) ** 1.3 * streaks; before = (y > 0) | (r > hole); plate = near * before; plate[(r < hole) & (y < .18)] = 0; light = np.maximum(light * (r > hole), plate * 1.15)
    light *= 1 + .28 * -x / 3.2; light = np.floor(np.clip(light, 0, 1.15) * 9) / 9; im = np.zeros((h, w, 4)); im[..., 0] = np.clip(255 * (.55 + light), 0, 255); im[..., 1] = np.clip(40 + 205 * light, 0, 255); im[..., 2] = np.clip(20 + 190 * light ** 2.2, 0, 255); im[..., 3] = np.clip(light * 300, 0, 255)
    dark = (r < hole) & (plate <= .05); im[dark] = (0, 0, 0, 255); return Image.fromarray(im.astype('uint8')).resize((w * 2, h * 2), Image.NEAREST)

def one_page(tabs):
    """tabs: [(mod, title, colour, quests)] -> the quests as 'mod/quest', and the pictures behind them"""
    import numpy as np
    ring = lambda r: [[math.cos(t) * r, math.sin(t) * r * .75] for t in np.linspace(0, 2 * math.pi, 40, endpoint=False)]; taken = np.array([p for r in (0, 2, 4, 6, 8) for p in ring(r)]); out, pics = {}, [(kept('black_hole', black_hole), 0, 0, 14 * BOOK, 8 * BOOK)]
    for mod, title, colour, Q in sorted(tabs, key=lambda t: -len(t[3])):      # the biggest first, each as close to the middle as it gets
        P = one(Q); X = np.array(list(P.values())); wide = label('mod_' + mod, title, colour); high = 1.5; mid = X[:, 0].mean(); over = X[:, 1].min() - 2.1; half = wide * high / 2; X = np.vstack([X, [[mid + v, over] for v in np.linspace(-half, half, 7)]]); c = (X.max(0) + X.min(0)) / 2; best = None
        for a in range(0, 360, 10):
            u = np.array([math.cos(math.radians(a)), math.sin(math.radians(a))])
            for d in np.arange(4, 200, 1.5):
                Y = X - c + u * d
                if ((taken[:, None] - Y[None]) ** 2).sum(-1).min() > 3.6 ** 2:
                    far = np.abs(np.vstack([taken, Y])).max(0); cost = max(far[0] / 1.66, far[1]) * 2 + d * .5
                    if best is None or cost < best[0]: best = (cost, Y, u * d - c)
                    break
        taken = np.vstack([taken, best[1]]); mx, my = best[2]; P = {k: (round(x + mx, 2), round(y + my, 2)) for k, (x, y) in P.items()}; pics.append((f'starcharts:textures/quests/mod_{mod}.png', round(mid + mx, 2), round(over + my, 2), wide * high * BOOK, high * BOOK)); pics += orbits(Q, P)
        out |= {f'{mod}/{k}': (*P[k], [f'{mod}/{m}' for m in q[2]], *q[3:]) for k, q in Q.items()}
    return {f'{mod}/{k}': out[f'{mod}/{k}'] for mod, _, _, Q in tabs for k in Q}, pics
