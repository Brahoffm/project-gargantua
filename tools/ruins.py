"""The ruins of our three worlds, written as structure templates into ironstar-mod (data/ironstar/structure/ruins). Run from the repo root: python tools/ruins.py
i: is ironstar, h: is starhewn, anything else is the game's own. world/Ruin.java sets them down; loot and letters are named here and filled in by stage10.py."""
import gzip, io, json, math, os, random, struct
OUT = 'ironstar-mod/src/main/resources/data/ironstar/structure/ruins/'

# ---------------------------------------------------------------- writing NBT
def tag(v):
    if isinstance(v, bool): return 1, struct.pack('>b', v)
    if isinstance(v, int): return 3, struct.pack('>i', v)
    if isinstance(v, float): return 5, struct.pack('>f', v)
    if isinstance(v, str): b = v.encode(); return 8, struct.pack('>H', len(b)) + b
    if isinstance(v, (list, tuple)): q = [tag(x) for x in v]; return 9, struct.pack('>bi', q[0][0] if q else 0, len(q)) + b''.join(x[1] for x in q)
    o = b''
    for k, x in v.items(): t, b = tag(x); n = k.encode(); o += struct.pack('>bH', t, len(n)) + n + b
    return 10, o + b'\0'
def name(t): a, _, b = t.partition(':'); return f"{ {'i': 'ironstar', 'h': 'starhewn'}[a]}:{b}" if b and len(a) == 1 else 'minecraft:' + t
def write(n, B, nbt={}, size=None, origin=None):
    """B: (x, y, z) -> block with [states]. The template is always an odd number of blocks wide, with 0, 0 in its middle"""
    r = max(max(abs(x), abs(z)) for x, _, z in B); low = min(y for _, y, _ in B) if origin is None else origin; high = max(y for _, y, _ in B); pal, blocks = {}, []
    for (x, y, z), t in sorted(B.items(), key=lambda q: (q[0][1], q[0][0], q[0][2])):
        k = pal.setdefault(t, len(pal)); b = {'pos': [x + r, y - low, z + r], 'state': k}
        if (x, y, z) in nbt: b['nbt'] = nbt[x, y, z]
        blocks.append(b)
    def state(t):
        a, _, p = t.partition('['); o = {'Name': name(a)}
        if p: o['Properties'] = dict(q.split('=') for q in p[:-1].split(','))
        return o
    o = {'DataVersion': 3955, 'size': [2 * r + 1, high - low + 1, 2 * r + 1], 'palette': [state(t) for t in pal], 'blocks': blocks, 'entities': []}
    os.makedirs(OUT, exist_ok=True); buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode='wb', mtime=0) as f: f.write(b'\x0a\0\0' + tag(o)[1])
    open(OUT + n + '.nbt', 'wb').write(buf.getvalue()); GROUND[n] = -low; print(f'{n:16} {2 * r + 1} wide, {high - low + 1} high, {len(blocks)} blocks, ground at {-low}')
GROUND = {}

# ---------------------------------------------------------------- what goes into them
def book(title, *pages): return {'id': 'minecraft:written_book', 'count': 1, 'components': {'minecraft:written_book_content': {'title': {'raw': title}, 'author': 'Unknown', 'pages': [{'raw': json.dumps(p)} for p in pages], 'resolved': True}}}
def lectern(B, N, p, side, b): B[p] = f'lectern[facing={side},has_book=true]'; N[p] = {'id': 'minecraft:lectern', 'Book': b, 'Page': 0}
def barrel(B, N, p, loot, side='up'): B[p] = f'barrel[facing={side}]'; N[p] = {'id': 'minecraft:barrel', 'LootTable': f'ironstar:chests/ruin_{loot}'}
def heart(B, N, p, g, wide, up, down, t='i:hollow_heart'): B[p] = t; N[p] = {'id': 'ironstar:gravity_core', 'weight': float(g), 'wide': wide, 'up': up, 'down': down}
def box(B, a, b, t, hollow=False, inside=None):
    for x in range(a[0], b[0] + 1):
        for y in range(a[1], b[1] + 1):
            for z in range(a[2], b[2] + 1):
                edge = x in (a[0], b[0]) or y in (a[1], b[1]) or z in (a[2], b[2])
                if not hollow or edge: B[x, y, z] = t
                elif inside: B[x, y, z] = inside
def slab(B, r, deep, top, rock, R, squash=1., ore=None, y0=0):
    """an island: flat above, torn off below"""
    for x in range(-r, r + 1):
        for z in range(-r, r + 1):
            d = math.hypot(x, z / squash) / r + (math.sin(x * .9) + math.cos(z * 1.1 + 1)) * .03
            if d > 1: continue
            for k in range(int((1 - d ** 2.2) * deep + R.random() * 1.6) + 1): B[x, y0 - k, z] = top if k == 0 else ore if ore and R.random() < .025 else 'dirt' if top == 'grass_block' and k < 3 else rock

def ring():
    R = random.Random(5); B, N = {}, {}; slab(B, 9, 10, 'i:beltrock', 'i:beltrock', R, ore='i:beltium_ore', y0=-2)
    for x in range(-22, 23):
        for z in range(-22, 23):
            r = math.hypot(x, z); a = math.degrees(math.atan2(z, x)) % 360; edge = min(abs(a - 15), abs(a - 65))
            if 15.5 <= r <= 21.5 and not 15 < a < 65:
                wall = r < 16.5 or r > 20.5
                for y in range(0, 6):
                    if edge < 8 and R.random() < .5: continue
                    lamp = int(a) % 30 < 4 and 18 < r < 19.3
                    if y == 0: t = 'i:deck_plating' if not lamp else 'i:deck_light'
                    elif y == 5: t = 'i:deck_light' if lamp else 'i:dark_hull'
                    elif not wall: t = 'air'
                    else: t = 'i:hull_window' if y in (2, 3) and int(a / 5) % 3 else 'i:dark_hull' if y in (1, 4) else 'i:deck_plating'
                    B[x, y, z] = t
            if r <= 5.6:
                for y in range(-1, 14):
                    if y in (-1, 7, 13): t = 'i:dark_hull'
                    elif r > 4.5: t = 'i:amberglass' if y in (9, 10) and (x + z) % 3 else 'i:bellsteel_panel' if y % 3 else 'i:dark_hull'
                    else: t = 'i:deck_plating' if y == 0 else 'air'
                    B[x, y, z] = t
    for k in range(5, 17):                                        # three arms from the hub to the ring; the fourth is gone
        for dx, dz in ((-1, 0), (0, -1), (0, 1)):
            for w in range(-2, 3):
                for y in range(0, 5):
                    p = (dx * k + (w if dx == 0 else 0), y, dz * k + (w if dz == 0 else 0)); t = 'i:deck_plating' if y == 0 else 'i:dark_hull' if y == 4 else 'air' if abs(w) < 2 else 'i:hull_window' if y == 2 and k % 3 and 6 < k < 15 else 'i:bellsteel_panel'
                    if dz == 1 and 8 < k < 13 and y and R.random() < .6: t = 'air'
                    B[p] = t
    for x, y, z in ((18, 2, 12), (20, 5, 15), (15, -1, 17), (22, 0, 10), (17, 6, 19), (12, -3, 20), (21, -4, 17)): B[x, y, z] = R.choice(('i:deck_plating', 'i:dark_hull')); B[x, y, z - 1] = 'i:dark_hull'
    for y in range(14, 19): B[0, y, 0] = 'i:bellsteel_beam[axis=y]'
    B[0, 19, 0] = 'i:deck_light'; B[0, 1, 0] = 'i:bellsteel_block'; heart(B, N, (0, 2, 0), 1, 23, 12, 6, 'i:gravity_core')
    for y in range(1, 9): B[3, y, -3] = 'ladder[facing=west]'
    for p in ((2, 7, 2), (-2, 7, 2)): B[p] = 'i:deck_light'
    barrel(B, N, (3, 8, 0), 'ring'); barrel(B, N, (-3, 8, 1), 'ring'); lectern(B, N, (0, 8, 3), 'north', book('Crew log', 'Day 3\n\nThe planet went in the night. Nobody felt it. The core kept our weight where it was, so the cups stayed on the tables.', 'Day 19\n\nWe have a ring, one good core and air for a year. Below us the pieces still turn round each other like a town that will not go home.', 'Day 211\n\nThe east side opened today. We shut the doors one after another. I can hear the last one from here.\n\nTake the core if you can use it. It was always too good for this place.', 'P.S.\n\nThere is a place in the sky now with no stars in it. We look along it in the evenings. It is not getting smaller.'))
    # the last room that still shuts: an old Air Maker with a little power left in it
    for x in range(-21, -15):
        for z in (-4, 4):
            for y in range(1, 5):
                if (x, y, z) in B: B[x, y, z] = 'i:dark_hull'
    for z in (-4, 4): B[-18, 1, z] = 'iron_door[facing=north,half=lower,hinge=left]'; B[-18, 2, z] = 'iron_door[facing=north,half=upper,hinge=left]'
    for z, d in ((-5, 'north'), (-3, 'south'), (3, 'north'), (5, 'south')): B[-19, 2, z] = f'stone_button[face=wall,facing={d}]'
    for y in range(1, 4): [B.__setitem__((-16, y, w), 'i:dark_hull') for w in (-1, 0, 1)]
    B[-19, 1, 0] = 'i:air_maker[lit=true]'; N[-19, 1, 0] = {'id': 'ironstar:air_maker', 'energy': 90000}; barrel(B, N, (-17, 1, 2), 'ring'); B[-19, 1, 2] = 'red_bed[facing=north,part=foot]'; B[-19, 1, 1] = 'red_bed[facing=north,part=head]'
    write('broken_ring', B, N)

def eater():
    R = random.Random(8); B, N = {}, {}; slab(B, 19, 12, 'i:beltrock', 'i:beltrock', R, .9, 'i:beltium_ore')
    for s in range(0, 33):                                         # the body, lying on its side and sunk in, head to the front
        r = 8.2 if s < 21 else max(.6, 8.2 - (s - 21) * .72); cy = 4.6 - s * .11; x = -16 + s
        for y in range(-9, 16):
            for z in range(-10, 11):
                q = math.hypot(y - cy, z)
                if q > r or (y <= 0 and (x, y, z) not in B): continue
                if s < 21:
                    rib = s % 5 == 0; gone = not rib and y > 0 and (R.random() < .3 and y > cy + 2 or 6 < s < 10 and z > 2)
                    if q > r - 1.2: B[x, y, z] = 'air' if gone else 'i:cindersteel_block' if rib else 'i:bellsteel_panel' if (s // 2) % 2 else 'i:dark_hull'
                    elif y > 1: B[x, y, z] = 'i:cindersteel_beam[axis=y]' if rib and abs(z) == 6 else 'air'
                    elif y == 1: B[x, y, z] = 'i:cindersteel_grate' if (x + z) % 4 else 'i:cindersteel_panel'
                elif q > r - 1.6: B[x, y, z] = 'i:cindersteel_block' if (math.atan2(y - cy, z) * 3 + s) % 2 < 1 else 'i:blackbrass_block'
                elif y > 0: B[x, y, z] = 'i:cindersteel_block' if s < 23 else 'i:blackbrass_block'
    for x in range(-14, 3):                                         # the shaft it turned on, still warm in places
        for y, z in ((7, 0), (8, 0), (7, 1), (8, 1)): B[x, y, z] = 'i:beltium_lamp' if x % 5 == 0 else 'i:blackbrass_block'
    for x in (-13, -7, 1):
        for y in range(2, 7): B[x, y, 0] = 'i:blackbrass_beam[axis=y]'
    for x, z in ((9, 12), (-3, 13), (4, -12), (-14, 9), (12, 8), (-6, -13)): B[x, 1, z] = R.choice(('i:bellsteel_panel', 'i:cindersteel_block')); B[x + 1, 1, z] = 'i:cindersteel_block'
    for p in ((-10, 2, 4), (-4, 2, -5), (2, 2, 4)): barrel(B, N, p, 'eater')
    for p in ((-12, 2, -4), (3, 2, -4), (-11, 2, -4)): B[p] = 'i:machine_casing'
    lectern(B, N, (-2, 2, 3), 'west', book('Driver\'s seat', 'It was built to eat dead worlds. Nobody told it when to stop.', 'We gave it a rock the size of a city. When that was gone it turned round and began on the ground it stood on.\n\nI pulled the pins. It went in up to its shoulders and was quiet.', 'If you build another one, put the switch on the OUTSIDE.'))
    write('first_eater', B, N)

def street():
    R = random.Random(12); B, N = {}, {}; slab(B, 17, 10, 'grass_block', 'stone', R, .9)
    on = lambda x, z: (x, 0, z) in B
    for x in range(-16, 17):
        for z in (-1, 0, 1):
            if on(x, z): B[x, 0, z] = R.choice(('cobblestone', 'mossy_cobblestone', 'gravel'))
    def house(x, z, w, d, high, wall, roof, cut, door):
        for i in range(w):
            for j in range(d):
                if not on(x + i, z + j): continue
                B[x + i, 0, z + j] = 'oak_planks'
                for y in range(1, high + 1):
                    edge = i in (0, w - 1) or j in (0, d - 1); post = i in (0, w - 1) and j in (0, d - 1)
                    if y > high - cut(i, j): continue
                    if not edge: B[x + i, y, z + j] = 'air'; continue
                    if j == door and i == w // 2 and y < 3: continue
                    B[x + i, y, z + j] = 'oak_log' if post else 'glass' if y == 2 and (i + j) % 3 == 1 else wall
        for i in range(-1, w + 1):
            for j in range(-1, d + 1):
                if cut(i, j) == 0 and R.random() > .14: B[x + i, high + 1 + max(0, min(i, w - 1 - i)), z + j] = roof
    house(-12, -10, 7, 7, 4, 'white_terracotta', 'dark_oak_planks', lambda i, j: 0 if i > 1 else 2, 6); house(1, -10, 8, 7, 4, 'bricks', 'spruce_planks', lambda i, j: max(0, i - 4), 6); house(-7, 4, 8, 7, 4, 'stone_bricks', 'spruce_planks', lambda i, j: max(0, 4 - i) if j > 3 else 0, 0)
    for x, z in ((-14, 3), (7, 3), (-3, -3), (11, -3)):
        if on(x, z):
            for y in (1, 2, 3): B[x, y, z] = 'oak_fence'
            B[x, 4, z] = 'glowstone'
    for y in range(1, 6): B[10, y, 6] = 'oak_log'
    for a in range(-3, 4):
        for b in range(-3, 4):
            for c in range(4):
                if abs(a) + abs(b) + c < 5: B.setdefault((10 + a, 5 + c, 6 + b), 'oak_leaves[persistent=true]')
    for _ in range(40):
        x, z = R.randrange(-15, 16), R.randrange(-14, 15)
        if B.get((x, 0, z)) == 'grass_block' and (x, 1, z) not in B: B[x, 1, z] = R.choice(('short_grass', 'short_grass', 'poppy', 'dandelion', 'cornflower'))
    for _ in range(14):
        x, z = R.randrange(-12, 13), R.randrange(-11, 12); ys = [y for a, y, b in B if a == x and b == z and y < 1]
        if ys: [B.__setitem__((x, min(ys) - 1 - k, z), 'hanging_roots' if k else 'rooted_dirt') for k in range(2)]
    barrel(B, N, (-11, 1, -8), 'street'); barrel(B, N, (2, 1, -8), 'street'); barrel(B, N, (-5, 1, 9), 'street'); B[-8, 1, -8] = 'crafting_table'; B[-10, 1, -8] = 'furnace[facing=south]'; B[4, 1, -8] = 'red_bed[facing=north,part=head]'; B[4, 1, -7] = 'red_bed[facing=north,part=foot]'; B[-3, 1, 9] = 'bookshelf'; B[-4, 1, 9] = 'bookshelf'; B[-3, 2, 9] = 'flower_pot'
    lectern(B, N, (-2, 1, 7), 'north', book('To whoever', 'We went with the others when the ground began to go. There was room for us but not for the garden.', 'The lamps are on a timer. I thought somebody might like to find a street with its lights on.\n\nPlease water the tree.')); write('last_street', B, N)

ROCK = 'i:faultrock'
def camp():
    R = random.Random(4); B, N = {}, {}
    for x in range(-15, 16):
        for z in range(-15, 16):
            d = math.hypot(x, z) + math.sin(x * .8 + z * .3) * .9
            if d > 14.5: continue
            for y in range(-5, 1): B[x, y, z] = ROCK if R.random() > .2 or y < 0 else 'i:cracked_faultrock'
            for y in range(1, 1 + int(max(3, 15 - d * .75))): B[x, y, z] = 'air'
    for y in range(1, 15):                                         # the winding tower, bent over by the weight
        o = int(max(0, y - 7) ** 1.35 * .28); s = max(0, 1 - y / 22)
        for a, b in ((-3, -3), (3, -3), (-3, 3), (3, 3)): B[int(a * s) + o, y, int(b * s)] = 'i:blackbrass_beam[axis=y]'
        if y % 4 == 0:
            for k in range(int(-3 * s), int(3 * s) + 1): B[k + o, y, int(3 * s)] = B[int(3 * s) + o, y, k] = B[k + o, y, int(-3 * s)] = 'oak_planks'
    for x in (-1, 0, 1):
        for z in (-1, 0, 1):
            for y in range(-4, 1): B[x, y, z] = 'air'
    barrel(B, N, (0, -4, 0), 'camp')
    for y in range(-4, 1): B[1, y, 0] = 'i:rig_ladder[facing=west]'
    for k, (x, z, w, d, high) in enumerate(((5, -9, 6, 6, 4), (-11, 3, 6, 6, 2), (5, 5, 6, 6, 0))):      # huts: one stands, one sags, one is flat
        for i in range(w):
            for j in range(d):
                for y in range(1, high + 1): B[x + i, y, z + j] = ('i:cindersteel_panel' if (i + j) % 3 else 'i:blackbrass_panel') if i in (0, w - 1) or j in (0, d - 1) else 'air'
                B[x + i, high + 1, z + j] = 'i:cindersteel_block' if R.random() > .2 else 'i:cindersteel_grate'
    for y in (1, 2): B[5, y, -6] = 'air'; B[-6, y, 6] = 'air'
    B[8, 4, -6] = 'i:chimegold_lamp'; B[9, 1, -8] = 'crafting_table'; barrel(B, N, (9, 1, -5), 'camp_core'); barrel(B, N, (-9, 1, 5), 'camp'); lectern(B, N, (7, 1, -8), 'south', book('Shift book', 'Shift 1\n\nDepth good. Hut three creaks. Told the others it is only settling.', 'Shift 4\n\nHut three is a floor now. Nobody was in it. We measured: it pushes with sixty down here and the walls were made for forty.', 'Shift 6\n\nThe smith has made a core that pushes back. One is in the box behind this desk. The other went down the stair with Ansa.\n\nFit it to a suit. A hut is not worth it.'))
    for z in range(5, 14): B[1, 1, z] = 'rail[shape=north_south]'
    for x, z in ((-5, -8), (-6, -8), (-5, -9), (3, 11), (-3, 12)): B[x, 1, z] = 'i:fault_rubble'
    write('crushed_camp', B, N)

TURN = 16
def stair():
    R = random.Random(9); r_out = 5.2
    def step(k):                                                    # one turn is 16 steps, each a block lower
        a = k * math.pi / 8; out = set()
        for i in range(-6, 7):
            for j in range(-6, 7):
                d = math.hypot(i, j); w = (math.atan2(j, i) - a + math.pi) % (2 * math.pi) - math.pi
                if 1.3 < d <= r_out and abs(w) <= math.pi / 15 + .12: out.add((i, j))
        return out
    def shaft(B, lo, hi, air=True):
        for x in range(-7, 8):
            for z in range(-7, 8):
                for y in range(lo, hi):
                    if air and math.hypot(x, z) <= 6 + .5 * math.sin(y * .9 + x): B[x, y, z] = 'air'
        for y in range(lo, hi):
            for x, z in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)): B[x, y, z] = 'i:bellsteel_lamp' if y % 8 == 4 and (x or z) else 'h:hushstone_pillar[axis=y]'
    def steps(B, y0, loose):
        for k in range(16):
            n = loose and k in (5, 11)
            for i, j in step(k): B[i, y0 + 15 - k, j] = 'i:loose_hushstone' if n else 'h:hushstone_tiles' if k % 4 else 'h:hushstone_bricks'
    B = {}; shaft(B, 0, 16); steps(B, 0, True); write('long_stair_turn', pad(B), {}, origin=0)
    B, N = {}, {}; shaft(B, 0, 7)                                    # the head: a landing with the anchors of the chains
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z)
            if d <= 7.3 and not (d < 5.4 and (x, z) in step(0) | step(1) | step(2) | step(3)): B[x, 0, z] = 'h:hushstone_bricks' if d < 6.4 else 'h:smooth_hushstone_bricks'
            if 6.4 < d <= 7.3 and (x + z) % 2 == 0: B[x, 1, z] = 'h:hushstone_brick_wall'
    for a, b in ((-4, -4), (4, -4), (-4, 4), (4, 4)):
        for y in range(1, 7): B[a + (a > 0) - (a < 0) if y > 3 else a, y, b] = 'i:blackbrass_beam[axis=y]'
    for x, z in ((-7, 0), (7, 0), (0, -7), (0, 7), (-7, -1), (-7, 1)): B.pop((x, 1, z), None)
    lectern(B, N, (-4, 1, 2), 'east', book('Ansa', 'The stair holds if the rock holds. When you hear it shift, stand on the big stones. The thin ones with the cracks are the ones that go.', 'It is a hundred and some steps to the light. I will ring when I am down.')); barrel(B, N, (-4, 1, -2), 'stair'); write('long_stair_top', B, N, origin=0)
    B, N = {}, {}                                                   # the foot: a landing over the lake, and a ladder down its pillar
    for y in range(-16, 16):
        for x in range(-2, 3):
            for z in range(-2, 3):
                if math.hypot(x, z) < 2.4 and (y < 0 or math.hypot(x, z) < 1.2): B[x, y + 0, z] = 'h:hushstone_pillar[axis=y]'
    steps(B, 0, False)
    for x in range(-7, 8):
        for z in range(-7, 8):
            d = math.hypot(x, z)
            if 1.2 < d <= 7.3: B[x, 0, z] = 'h:hushstone_bricks' if d < 6.4 else 'h:smooth_hushstone_bricks'
    for y in range(-16, 1): B[3, y, 0] = 'ladder[facing=east]'
    barrel(B, N, (-4, 1, 4), 'stair_foot'); barrel(B, N, (4, 1, -4), 'stair_foot'); B[-5, 1, -4] = 'i:bellsteel_lamp'
    write('long_stair_foot', {(x, y + 16, z): t for (x, y, z), t in B.items()}, {(x, y + 16, z): t for (x, y, z), t in N.items()}, origin=0)
def pad(B): B.setdefault((7, 0, 7), 'i:hushstone'); return B if max(abs(x) for x, _, _ in B) == 7 else B

def bell():
    R = random.Random(6); B, N = {}, {}
    for k, r in ((-6, 9), (-5, 10), (-4, 11), (-3, 12), (-2, 12), (-1, 12.3), (0, 12), (1, 10.6), (2, 9.2)):
        for x in range(-13, 14):
            for z in range(-13, 14):
                if math.hypot(x, z) <= r: B[x, k, z] = 'i:faultrock' if k < -1 else 'h:faultrock_tiles' if k == 2 else 'h:smooth_faultrock_bricks'
    for x in range(-9, 10):
        for z in range(-9, 10):
            if math.hypot(x, z) < 9:
                for y in range(3, 20): B[x, y, z] = 'air'
    for n in range(8):
        a = n * math.pi / 4 + .39; x, z = round(8 * math.cos(a)), round(8 * math.sin(a)); high = (11, 11, 11, 4, 11, 11, 7, 11)[n]
        for y in range(3, 3 + high): B[x, y, z] = 'h:faultrock_pillar[axis=y]'
    for x in range(-10, 11):
        for z in range(-10, 11):
            r = math.hypot(x, z); a = math.atan2(z, x)
            if 6.6 < r < 9.4 and not .5 < a < 1.75: B[x, 14, z] = 'h:faultrock_bricks' if r < 8.6 else 'h:chiseled_faultrock'
            if r < 8.4 and not .1 < a < 2.1 or r < 2:
                y = 15 + round(math.sqrt(max(0, 70 - r * r)) * .5); B[x, y, z] = B[x, y - 1, z] = 'h:faultrock_bricks'
    for y, r in ((6, 4.6), (7, 3.8), (8, 3.4), (9, 3.2), (10, 2.9), (11, 2.3), (12, 1.3)):
        for x in range(-5, 6):
            for z in range(-5, 6):
                q = math.hypot(x, z)
                if q <= r and (q > r - 1.15 or y > 10): B[x, y, z] = 'i:chimegold_block' if y != 8 else 'i:chimegold_tile'
    for y in range(13, 19): B[0, y, 0] = 'i:blackbrass_beam[axis=y]'
    for y in range(7, 11): B[0, y, 0] = 'i:blackbrass_beam[axis=y]'
    B[0, 6, 0] = B[0, 5, 0] = 'i:bell_clapper'
    for x, z in ((8, 8), (-8, 8), (8, -8), (-8, -8)):
        for y in (1, 2, 3): B[x, y, z] = 'h:faultrock_pillar[axis=y]'
        B[x, 4, z] = 'i:chimegold_lamp'
    barrel(B, N, (5, 3, -5), 'bell'); barrel(B, N, (-5, 3, -5), 'bell'); lectern(B, N, (-5, 3, 4), 'east', book('The first page', 'Before the light there was something that ate it. We built the bell so that it would look up, and not along.', 'Strike it once and it wakes. Strike it again and it is only a bell.\n\nDo not do this alone. We were forty.')); write('bell_house', B, N)

def court():
    R = random.Random(3); A, N = {}, {}; H = 32                      # the floor of the upper court, which is its ceiling
    slab(A, 12, 8, 'h:meteorite_tiles', 'i:hushstone', R)
    for n in range(8):
        a = n * math.pi / 4 + .39; x, z = round(7 * math.cos(a)), round(7 * math.sin(a))
        for y in range(1, 9 if n not in (1, 2) else 4): A[x, y, z] = 'h:meteorite_pillar[axis=y]'
    for n in range(48):
        a = n * math.pi / 24
        if not .6 < a < 2: A[round(7 * math.cos(a)), 9, round(7 * math.sin(a))] = 'h:meteorite_bricks'
    for x in (-1, 0, 1):
        for z in (-1, 0, 1): A[x, 0, z] = 'h:starlit_meteorite_bricks' if x and z else 'h:polished_meteorite'
    B = dict(A)
    for (x, y, z), t in A.items(): B[x, H - y, z] = t
    for k in range(0, 60):                                          # one stair through both; it stops where the weight turns over
        a = k * .245 + .9; y = 1 + k // 2
        if 15 <= y <= 17: continue
        for r in (9.4, 10.4, 11.2): B[round(r * math.cos(a)), y, round(r * math.sin(a))] = 'h:smooth_meteorite_bricks' if k % 7 else 'purple_stained_glass'
    for n in range(10): a = n * 1.9; B[round(5 * math.cos(a)), 13 + n % 6, round(5 * math.sin(a))] = R.choice(('h:meteorite_bricks', 'crying_obsidian', 'purple_stained_glass'))
    heart(B, N, (0, H, 0), -.5, 13, 0, 16); B[0, 1, 5] = 'i:hollow_door[facing=north,onward=false]'; B[0, H - 1, 0] = 'i:hollow_door[facing=north,onward=true]'
    for p in ((4, H - 1, 2), (-4, H - 1, 2), (0, H - 1, -5)): barrel(B, N, p, 'court', 'down')
    lectern(B, N, (3, 1, 4), 'north', book('A question', 'Two courts, and both say theirs is the floor.', 'Climb until the stair stops, then step off on the side where you would not.\n\nThe door to the next place is up there. Down there. You will see.')); write('mirrored_court', B, N)

def archive():
    B, N = {}, {}; W, E, T, C = 'h:meteorite_tiles', 'h:polished_meteorite', 'chiseled_bookshelf', 'h:chiseled_meteorite'
    def room(cx, y0, cz, h, high, open_):
        """walls h away from the middle; the sides named in open_ are open"""
        for x in range(-h, h + 1):
            for z in range(-h, h + 1):
                for y in range(high + 1):
                    e = (abs(x) == h) + (abs(z) == h) + (y in (0, high)); p = (cx + x, y0 + y, cz + z)
                    if e == 0: B[p] = 'air'; continue
                    gap = e == 1 and ((x == h and 'e' in open_) or (x == -h and 'w' in open_) or (z == h and 's' in open_) or (z == -h and 'n' in open_)) and (len(open_) == 1 or min(abs(x), abs(z)) < 2 and y < 5)
                    B[p] = 'air' if gap else C if e == 3 else E if e == 2 else W if y in (0, high) or (x + z + y) % 4 == 0 else 'bookshelf' if y % 3 else E
    room(0, -7, 0, 4, 7, ''); room(0, 0, 0, 6, 9, 'nesw')
    for x in (-1, 0, 1):
        for z in (-1, 0, 1): B[x, 0, z] = 'i:archive_seal'
    for y in range(-6, 0): B[1, y, 1] = E; B[0, y, 1] = 'i:rig_ladder[facing=west]'
    for p in ((-2, -6, -2), (2, -6, -2), (-2, -6, 2)): barrel(B, N, p, 'archive_sealed')
    B[2, -6, 2] = 'i:bellsteel_lamp'
    for mark, (dx, dz, up, g, side) in enumerate(((1, 0, -5, 1.6, 'w'), (0, 1, 0, 1, 'n'), (-1, 0, 5, .25, 'e'), (0, -1, 2, -.5, 's')), 1):
        cx, cz = dx * 19, dz * 19; room(cx, up, cz, 4, 8, side); heart(B, N, (cx, up + 4, cz), g, 3, 3, 3)
        for k in range(7, 15):                                       # a bridge from the hall, wide where it meets the room
            y = round(up * min(1, (k - 6) / 6)); w = 2 if k > 11 else 1
            for a in range(-w, w + 1): B[dx * k + (a if dx == 0 else 0), y, dz * k + (a if dz == 0 else 0)] = 'h:smooth_meteorite_bricks' if (k + a) % 5 else 'purple_stained_glass'
        high = up + (3 if mark < 4 else 5); far = (cx + dx * 4, high, cz + dz * 4); B[far] = f'i:archive_shelf[mark={mark},lit=false]'; top = up + (1 if mark < 4 else 7); barrel(B, N, (cx + (0 if dx else 2) + dx * 2, top, cz + (0 if dz else 2) + dz * 2), 'archive', 'up' if mark < 4 else 'down')
    B[-4, 1, -4] = 'i:hollow_door[facing=east,onward=false]'; B[4, 1, 4] = 'i:hollow_door[facing=west,onward=true]'
    for x, z in ((5, 5), (-5, -5), (5, -5), (-5, 5)): B[x, 9, z] = 'i:bellsteel_lamp'
    lectern(B, N, (-3, 1, 3), 'east', book('To the reader', 'Everything here is shelved by what it weighs.\n\nRead the shelves from the heaviest room to the one that weighs less than nothing, and the floor will let you in.', 'Read them in any other order and they forget you.', 'One book is missing. It weighed so much that it had no shelf, only a direction.\n\n"Along where?" the readers ask. Along the way the compass leans, in the broken belt, when it has nothing else to point to.')); write('archive', B, N)

def islets():
    for n, seed, r, deep in (('islet_one', 31, 7, 7), ('islet_two', 32, 10, 9), ('islet_three', 33, 5, 11)):
        R = random.Random(seed); B, N = {}, {}; slab(B, r, deep, 'h:smooth_meteorite_bricks' if n == 'islet_two' else 'i:hushstone', 'i:hushstone', R)
        for x in range(-r, r + 1):
            for z in range(-r, r + 1):
                if B.get((x, 0, z)) and R.random() < .25: B[x, 0, z] = R.choice(('h:meteorite_bricks', 'crying_obsidian', 'h:smooth_meteorite_bricks'))
        for _ in range(3):
            x, z = R.randrange(-r // 2, r // 2 + 1), R.randrange(-r // 2, r // 2 + 1)
            for y in range(1, R.randrange(3, 7)): B[x, y, z] = 'h:meteorite_pillar[axis=y]'
        if n == 'islet_two': barrel(B, N, (1, 1, 5), 'court')
        write(n, B, N)

def wreck():
    """the ship, asleep: five voxels of shipmesh.py to a block, tilted and half sunk into the island it hit"""
    import sys; sys.path.insert(0, 'ironstar-mod'); import numpy as np, shipmesh as S
    R = random.Random(77); B, N = {}, {}; slab(B, 19, 15, 'i:beltrock', 'i:hushstone', R, ore='i:beltium_ore')
    V = np.where(S.hull() > 0, S.hull(), S.prow(0)); r = S.ring(0); r = np.where((S.Y - S.CY - 2 < 9) & ~((S.zz > 12) & (S.Y > S.CY - 12)), r, 0); V = np.where(V > 0, V, r); V[V == S.GLASS] = 0
    roll, pitch = math.radians(17), math.radians(9); cr, sr, cp, sp = math.cos(roll), math.sin(roll), math.cos(pitch), math.sin(pitch); q = (np.arange(4) + .5) / 4; ox, oy, oz = (g.ravel() for g in np.meshgrid(q, q, q, indexing='ij'))
    def at(x, y, z):                                                # a block of the world -> voxels: bow to +x, rolled to one side, nose down
        fx, fy, fz = x + ox - .5, y + oy - 4.9, z + oz - .5; fx, fy = fx * cp - fy * sp, fx * sp + fy * cp; fy, fz = fy * cr - fz * sr, fy * sr + fz * cr; i, j, k = (np.floor(fx * 5 + 62).astype(int), np.floor(fy * 5 + S.CY).astype(int), np.floor(fz * 5 + S.CZ + .5).astype(int)); ok = (i >= 0) & (i < S.NX) & (j >= 0) & (j < S.NY) & (k >= 0) & (k < S.NZ); o = np.zeros(64, int); o[ok] = V[i[ok], j[ok], k[ok]]; return o
    ship = set()
    for x in range(-16, 17):
        for y in range(-7, 16):
            for z in range(-9, 10):
                c = at(x, y, z); n = (c > 0).sum(); gold = (c == S.GOLD).sum()
                if n < 20 and gold < 9: continue
                B[x, y, z] = 'i:wreck_lamp' if np.isin(c, (S.RUNE, S.STAR, S.WARM)).sum() > 11 else 'i:wreck_gold' if gold > n * .4 else 'i:wreck_hull'; ship.add((x, y, z))
    for x in range(-18, 19):                                        # the ground it pushed up, and what it lost
        for z in range(-18, 19):
            if (x, 0, z) not in B or (x, 1, z) in ship: continue
            d = min((abs(x - a) + abs(z - c) for a, b, c in ship if b == 1), default=99)
            if d <= 2 and R.random() < .75 or R.random() < .03: B[x, 1, z] = 'i:beltrock'
            if d == 1 and R.random() < .4 and (x, 2, z) not in ship: B[x, 2, z] = 'i:hushstone'
            elif 3 <= d <= 7 and R.random() < .035: B[x, 1, z] = R.choice(('i:wreck_hull', 'i:wreck_gold'))
    # the heart sits in its cage at the stern; the way to it is kept free
    best = min(((x, y, z) for x in range(-14, -4) for y in range(0, 14) for z in range(-6, 7)), key=lambda p: abs((p[0] * cp - (p[1] - 4.4) * sp) * 5 + 62 - S.HX) + abs(((p[0] * sp + (p[1] - 4.4) * cp) * cr - p[2] * sr) * 5 + S.CY - S.HY) + abs(((p[0] * sp + (p[1] - 4.4) * cp) * sr + p[2] * cr) * 5)); hx, hy, hz = best
    for x in range(hx - 1, hx + 2):
        for y in range(hy - 1, hy + 2):
            for z in range(hz - 1, hz + 2): B[x, y, z] = 'air'; ship.discard((x, y, z))
    B[best] = 'i:wreck_heart'; N[best] = {'id': 'ironstar:wreck_heart'}
    for k in range(1, 9):                                           # a ramp of rubble up to the heart, from the side it leans to
        z = hz - k
        for w in (-1, 0, 1):
            for y in range(1, 16):
                p = (hx + w, y, z); want = hy - 1 - max(0, k - 2)
                if y <= want: B[p] = R.choice(('i:hushstone', 'i:beltrock'))
                elif y <= max(want + 3, hy + 2): B[p] = 'air'
    top = lambda x, z: max((y for (a, y, b), t in B.items() if a == x and b == z and t != 'air'), default=0)
    bx, bz = 4, -9; barrel(B, N, (bx, top(bx, bz) + 1, bz), 'wreck'); lectern(B, N, (bx + 2, top(bx + 2, bz) + 1, bz), 'north', book('Farwake', 'She was not made to be quick. She was made to come home.\n\nSix seats. We were eleven when we left.', 'Day 40\n\nThe compass has found something to point at. None of us gave it anything.', 'Day 52\n\nWe turned back four times. Each time the dark place was ahead.\n\nSo we put her to sleep here and took out what makes her go.', 'I took one piece of the key with me this far and no farther. It is in the box.\n\nThe others went to the bell, to the archive, to the old ones in the long ship, and into something that lets nothing out.\n\nGood.'))
    for dx in range(-1, 4):
        for h in range(0, 4): B.setdefault((bx + dx, top(bx, bz) if h < 0 else 1 + h, bz + 2), 'air') if 0 else None
    for x, z in ((1, -12), (8, -11), (-3, -13)): B[x, top(x, z) + 1, z] = 'i:chimegold_lamp'
    write('wreck', B, N)

if __name__ == '__main__':
    for f in (ring, eater, street, camp, stair, bell, court, archive, islets, wreck): f()
    json.dump(GROUND, open('ironstar-mod/ruins_ground.json', 'w', newline='\n'), indent=1)
