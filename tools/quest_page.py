"""Lays quests out so that everything flows from left to right: a quest always stands to the right of all that it needs.
flow() does it for one tab. one_page() puts the tabs of all the mods inside Project Gargantua on one page: a column for each stage of the game, a band for each mod.
Places only: ids, goals and rewards stay as they are, so nobody loses a finished quest."""
import os
STEP_X, STEP_Y = 1.75, 1.65
def huge(q): return len(q) > 8 and q[8] == 'huge'
def need_gap(Q, a, b): return 2 if huge(Q[a]) or huge(Q[b]) else 1
def order(Q):
    """the quests, each after all it needs"""
    done, out = set(), []
    def go(k, way=()):
        assert k not in way, ('a circle', k, way)
        if k in done: return
        for n in Q[k][2]: go(n, way + (k,))
        done.add(k); out.append(k)
    for k in Q: go(k)
    return out
def fans(Q):
    """many quests that hang on one and lead nowhere stand in several columns"""
    led = {n for q in Q.values() for n in q[2]}; by = {}; late = {}
    for k, q in Q.items():
        if k not in led and len(q[2]) == 1: by.setdefault(q[2][0], []).append(k)
    for l in by.values():
        if len(l) > 6:
            rows = max(4, round((len(l) * 1.3) ** .5))
            for i, k in enumerate(l): late[k] = i // rows
    return late
def columns(Q, least=None):
    late = fans(Q); col = {}
    for k in order(Q): col[k] = max([(least or {}).get(k, 0) + late.get(k, 0)] + [col[n] + need_gap(Q, n, k) + late.get(k, 0) for n in Q[k][2]])
    for k in reversed(order(Q)):      # what needs nothing moves up to what it leads to
        on = [col[n] - need_gap(Q, n, k) for n in Q if k in Q[n][2]]
        if not Q[k][2] and on and min(on) > col[k]: col[k] = min(on)
    return col
def rows(Q, col, moved=()):
    """the longest way on goes straight, the others below it; no quest stands on another, or in the way of a line to the next column"""
    main = {k: max(q[2], key=lambda n: (col[n], -q[2].index(n))) for k, q in Q.items() if q[2]}; kids = {}; deep = {}
    for k in Q:
        if k in main: kids.setdefault(main[k], []).append(k)
    def depth(k):
        if k not in deep: deep[k] = 1 + max(map(depth, kids.get(k, [])), default=0)
        return deep[k]
    sky, row = {}, {}
    def put(k, least, since):
        h = 1 if huge(Q[k]) else 0; span = range(since, col[k] + h + 1); r = max([least] + [sky.get(c, 0) + h for c in span]); row[k] = r
        for c in span: sky[c] = r + h + 1
        for m in sorted(kids.get(k, []), key=lambda m: (m in moved, (-depth(m), col[m]) if m not in moved else (col[m], 0), list(Q).index(m))): put(m, 0 if m in moved else r, col[m] - (1 if huge(Q[m]) else 0) if m in moved else col[k] + h + 1)
    for k in sorted((k for k in Q if k not in main), key=lambda k: list(Q).index(k)): put(k, 0, col[k] - (1 if huge(Q[k]) else 0))
    return row
def flow(Q):
    """One tab, as wide as it is high: where too much hangs on one quest, the later half of it moves on to the right. Gives the quests, and those whose line back would run across others"""
    col = {}; main, kids, moved = {}, {}, {}; heads = set(); room = max(7, round(1.8 * len(Q) ** .5))
    for k in order(Q): col[k] = max([col[n] + need_gap(Q, n, k) for n in Q[k][2]], default=0)
    for k, q in Q.items():
        if q[2]: main[k] = max(q[2], key=lambda n: (col[n], -q[2].index(n))); kids.setdefault(main[k], []).append(k)
    def size(k):
        """how many rows and columns hang on a quest, after what is too much has moved"""
        l = [(m, *size(m)) for m in kids.get(k, [])]; gap = 2 if huge(Q[k]) else 1
        if not l: return (3, 2) if huge(Q[k]) else (1, 1)
        groups = [[]]; free = room
        for m, h, w in l:
            if groups[-1] and h > free: groups.append([]); free = room
            groups[-1].append((m, h, w)); free -= h
        at = 0
        for n, g in enumerate(groups):
            heads.add(g[0][0])      # one line leads to each group, the rest would only run across others
            for m, _, _ in g:
                if n: moved[m] = at
            at += max(w for _, _, w in g)
        return max(sum(h for _, h, _ in g) for g in groups), gap + at
    for k in Q:
        if k not in main: size(k)
    col = {}
    for k in order(Q): col[k] = max([col[n] + need_gap(Q, n, k) for n in Q[k][2]] + ([col[main[k]] + need_gap(Q, main[k], k) + moved[k]] if k in moved else []), default=0)
    row = rows(Q, col, moved); return {k: (col[k] * STEP_X, row[k] * STEP_Y, *q[2:]) for k, q in Q.items()}, set(moved) - heads
def backwards(Q): return sum(Q[n][0] >= q[0] for q in Q.values() for n in q[2])

STAGE_NAMES = ['1  By hand', '2  Drilling', '3  The works', '4  Cold power', '5  The Leviathan', '6  The Worldeater', '7  The Faultbreaker', '8  The Deep Fault', '9  Without end']
PICTURES = 'charts-mod/src/main/resources/assets/starcharts/textures/quests/'
def label(name, text, colour, scale=3):
    """a line of text as a picture, since the quest book has no headings of its own"""
    from PIL import Image, ImageDraw, ImageFont
    f = ImageFont.load_default_imagefont(); l, t, r, b = f.getbbox(text); a = Image.new('L', (r, b)); ImageDraw.Draw(a).text((0, 0), text, 255, f); a = a.point(lambda v: 255 if v > 99 else 0); a = a.crop(a.getbbox()); im = Image.new('RGBA', (a.width + 1, a.height + 1))
    im.paste((0, 0, 0, 255), (1, 1), a); im.paste((*colour, 255), (0, 0), a); os.makedirs(PICTURES, exist_ok=True); im.resize((im.width * scale, im.height * scale), Image.NEAREST).save(PICTURES + name + '.png', optimize=True); return im.width / im.height
def plain_picture(name, colour):
    from PIL import Image
    os.makedirs(PICTURES, exist_ok=True); Image.new('RGBA', (4, 4), colour).save(PICTURES + name + '.png')
def one_page(tabs):
    """tabs: [(mod, title, colour, quests, {quest: its stage, from 1})] -> the quests as 'mod/quest', and the pictures behind them"""
    parts = []; wide = [6] * len(STAGE_NAMES)      # room for the headings
    for mod, title, colour, Q, at in tabs:
        assert set(at) <= set(Q), (mod, set(at) - set(Q)); stage, loc, late = {}, {}, fans(Q)
        for k in order(Q): stage[k] = max([at.get(k, 1)] + [stage[n] for n in Q[k][2]])
        for k in reversed(order(Q)):
            on = [stage[n] for n in Q if k in Q[n][2]]
            if not Q[k][2] and k not in at and on: stage[k] = min(on)
        for k in order(Q): loc[k] = late.get(k, 0) + max([loc[n] + need_gap(Q, n, k) for n in Q[k][2] if stage[n] == stage[k]], default=0)
        for k in Q: wide[stage[k] - 1] = max(wide[stage[k] - 1], loc[k] + 1)
        parts.append((mod, title, colour, Q, stage, loc))
    start = [sum(wide[:n]) + n for n in range(len(wide))]; end = start[-1] + wide[-1]; out, pics, y = {}, [], 0
    heads = [label(f'stage{n + 1}', name, (255, 196, 84)) for n, name in enumerate(STAGE_NAMES)]; plain_picture('band', (150, 180, 255, 44)); plain_picture('dark', (0, 0, 0, 60)); plain_picture('line', (255, 196, 84, 110))
    def head(n, y, h): pics.append((f'starcharts:textures/quests/stage{n + 1}.png', start[n] * STEP_X - .5 + heads[n] * h / 2, y, heads[n] * h, h))
    for n in range(len(STAGE_NAMES)): head(n, -1.9, .9)
    for n, (mod, title, colour, Q, stage, loc) in enumerate(parts):
        col = {k: start[stage[k] - 1] + loc[k] for k in Q}; row = rows(Q, col); high = (max(row.values()) + 1) * STEP_Y; first = min(col.values()) * STEP_X
        w = label('mod_' + mod, title, colour); pics.append((f'starcharts:textures/quests/mod_{mod}.png', first - .75 + w * .5, y, w, 1))
        for s in range(len(start)):      # in pieces: the book draws no picture of that size in the right place
            left = (start[s] - 1) * STEP_X + .1 if s else -1.65; right = (start[s + 1] - 1) * STEP_X + .1 if s + 1 < len(start) else end * STEP_X; pics.append((f'starcharts:textures/quests/{"dark" if n % 2 else "band"}.png', (left + right) / 2, y + high / 2 + .2, right - left, high + 2.1))
            if s: pics.append(('starcharts:textures/quests/line.png', left, y + high / 2 + .2, .08, high + 2.1))
            if n and start[s] * STEP_X > first + w: head(s, y + .05, .6)      # the stages again, so that nobody has to scroll up
        out |= {f'{mod}/{k}': (col[k] * STEP_X, y + 1.6 + row[k] * STEP_Y, [f'{mod}/{m}' for m in q[2]], *q[3:]) for k, q in Q.items()}; y += high + 2.1
    return out, [(t, x, y, w * 7 / 6, h * 7 / 6) for t, x, y, w, h in pics]      # the book measures places with the gap between two quests, and sizes without it
