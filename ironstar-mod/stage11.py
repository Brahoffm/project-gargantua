"""Stage 11 of gen.py: airtight doors, the ship that sails the Sundered Belt, and the hints at what lies beyond it. Run inside gen.py right after stage10.py."""
PAL.update(brass=[(70, 42, 20), (122, 78, 38), (176, 118, 60), (212, 154, 88), (244, 206, 142)], starstone=[(24, 22, 42), (44, 42, 72), (66, 64, 102), (92, 90, 134), (132, 130, 178)], oldgold=[(78, 56, 24), (132, 100, 48), (184, 144, 76), (214, 174, 104), (246, 218, 158)])
DOORS11 = {'bulkhead_door': (1, 2), 'star_door': (2, 2), 'great_star_door': (3, 3)}
s10_textures, s10_models, s10_recipes, s10_tags2, s10_world = textures, models, recipes, tags2, world

def textures():
    s10_textures(); e = np.minimum(np.minimum(X, 15 - X), np.minimum(Y, 15 - Y))
    v = .34 + grain('sdf', .07) + (X % 8 == 0) * .1 - (X % 8 == 7) * .1 + (Y % 8 == 0) * .07 - (Y % 8 == 7) * .07; btex('star_door_frame', solid('paint_steel', v))
    btex('star_door_edge', solid('brass', .55 + grain('sde', .08) + (Y % 4 == 0) * .12)); btex('star_door_lamp', solid('paint_white', np.full((16, 16), 1.)))
    btex('star_door_blade', solid('paint_steel', .78 + grain('sdb', .035) + (noise(16, 1, 'sdb1') - .5) * .06 - ((Y % 8) == 7) * .12 + ((Y % 8) == 0) * .06)); btex('star_door_rib', solid('paint_steel', .46 + grain('sdr', .05)))
    a = np.zeros((16, 16, 4)); w = .5 + .5 * np.sin((X + Y) * math.pi / 8) * np.cos((X - Y) * math.pi / 8); a[..., :3] = np.stack([70 + 90 * w, 165 + 60 * w, 235 + 20 * w], -1); a[..., 3] = 255; btex('star_door_film', a)
    a = solid('paint_steel', .62 + grain('bhp', .05) - (Y % 8 == 7) * .14 + (Y % 8 == 0) * .08); q = (Y % 8 == 3) & ((X == 3) | (X == 12)); a[q, :3] = ramp('paint_dark', .3); q = (Y % 16 >= 12) & (Y % 16 < 15); k = ((X + Y) % 6 < 3); a[q & k, :3] = ramp('orange', .62); a[q & ~k, :3] = ramp('paint_dark', .22); btex('bulkhead_panel', a)

def door_item(n, w, h):
    """the shut door, small enough for a slot"""
    s = 16 / max(w, h) / 16 * .94; ox, oy = 8 - w * 8 * s, 8 - h * 8 * s; P = lambda x, y, z: [round(ox + x * s, 3), round(oy + y * s, 3), round(8 + z * s, 3)]; out = []; W, H = w * 16, h * 16
    def b(t, x0, y0, z0, x1, y1, z1): a, c = P(x0, y0, z0), P(x1, y1, z1); uv = lambda p, q: [round(v, 2) for v in (p % 16, 0, min(16, p % 16 + min(16, q - p)), min(16, 16))]; out.append({'from': a, 'to': c, 'faces': {f: {'texture': '#' + t, 'uv': [0, 0, min(16, max(1, round((x1 - x0) if f in ('north', 'south', 'up', 'down') else (z1 - z0), 2))), min(16, max(1, round((y1 - y0) if f not in ('up', 'down') else (z1 - z0), 2)))]} for f in ('north', 'south', 'east', 'west', 'up', 'down')}})
    if n == 'bulkhead_door':
        b('F', 0, 0, -4, 1.5, H, 4); b('F', 14.5, 0, -4, 16, H, 4); b('F', 1.5, H - 2, -4, 14.5, H, 4); b('P', 1.5, 0, -2, 14.5, 16, 2); b('P', 1.5, 16, -2, 14.5, H - 2, 2); b('L', 6, H - 1.6, -4.6, 10, H - .4, 4.6)
    else:
        for x0, y0, x1, y1 in ((-2, 0, 2, H), (W - 2, 0, W + 2, H), (2, 0, W - 2, 2), (-2, H - 2, W + 2, H + 2)): b('F', x0, y0, -8, x1, y1, 8)
        for x0, y0, x1, y1 in ((1, 0, 2.2, H - 2), (W - 2.2, 0, W - 1, H - 2), (1, H - 2.2, W - 1, H - 1)): b('E', x0, y0, -8.8, x1, y1, 8.8)
        m = W / 2; b('B', 2, 2, -1.5, m, m, 1.5); b('B', m, 2, -1.5, W - 2, m, 1.5); b('B', 2, m, -1.5, m, H - 2, 1.5); b('B', m, m, -1.5, W - 2, H - 2, 1.5); b('R', m - .6, 2, -2, m + .6, H - 2, 2); b('R', 2, m - .6, -2.1, W - 2, m + .6, 2.1); b('E', m - 3, m - 3, -2.6, m + 3, m + 3, 2.6); b('L', m - 1.6, m - 1.6, -3, m + 1.6, m + 1.6, 3)
        for k in range(3, W - 4, 6): b('L', -1, k, -8.6, .6, k + 2, 8.6); b('L', W - .6, k, -8.6, W + 1, k + 2, 8.6)
    return {'parent': 'minecraft:block/block', 'textures': {'particle': rl('star_door_frame'), 'F': rl('star_door_frame'), 'E': rl('star_door_edge'), 'B': rl('star_door_blade'), 'R': rl('star_door_rib'), 'L': rl('scan_lamp' if 0 else 'star_door_lit'), 'P': rl('bulkhead_panel')}, 'elements': out,
            'display': {**SHOW, 'gui': {'rotation': [20, 215, 0], 'translation': [0, 0, 0], 'scale': [.82] * 3}, 'fixed': {'rotation': [0, 0, 0], 'scale': [.9] * 3}}}

def models():
    s10_models(); btex('star_door_lit', solid('paint_green' if 'paint_green' in PAL else 'faultlight', np.full((16, 16), .85)))
    for n, t in (('bulkhead_door', 'Bulkhead Door'), ('star_door', 'Star Door'), ('great_star_door', 'Great Star Door')):
        NAME[n] = t; TOOL[n] = 'pickaxe'; model(n, {'textures': {'particle': rl('star_door_frame')}}); state(n, {'variants': {'': {'model': rl(n)}}}); imodel(n, door_item(n, *DOORS11[n]))

def recipes():
    s10_recipes(); W = WHAT; B = lambda n, *ins, c=1: rec(f'bench/{n}', {'type': f'{ID}:bench', 'time': 1, 'in': [{**(W.get(i) or I(i)), 'count': q} for i, q in ins], 'result': out(n, c)})
    B('bulkhead_door', ('Rigsteel Plate', 6), ('seal', 2), ('motor', 1)); B('star_door', ('Nightsteel Plate', 8), ('seal', 4), ('motor', 2), ('dusk_processor', 1), ('minecraft:obsidian', 4)); B('great_star_door', ('star_door', 1), ('Nightsteel Plate', 10), ('seal', 4), ('motor', 2), ('minecraft:obsidian', 5))

def tags2():
    s10_tags2(); tag('block', f'{ID}:torch_cuts', *DOORS11); tag('block', 'minecraft:needs_iron_tool', *DOORS11); [tag('block', 'c:relocation_not_supported', b) for b in DOORS11]; [tag('block', 'minecraft:wither_immune', b) for b in ('star_door', 'great_star_door')]

def world():
    s10_world(); WG = D + f'{ID}/worldgen/'; ground = json.load(open('ruins_ground.json'))
    js(D + f'{ID}/dimension_type/ship_cabins.json', {'ambient_light': .35, 'bed_works': True, 'coordinate_scale': 1.0, 'effects': f'{ID}:shattered_belt', 'fixed_time': 6000, 'has_ceiling': False, 'has_raids': False, 'has_skylight': True, 'height': 256, 'infiniburn': '#minecraft:infiniburn_overworld', 'logical_height': 256, 'min_y': 0, 'monster_spawn_block_light_limit': 0, 'monster_spawn_light_level': 0, 'natural': False, 'piglin_safe': True, 'respawn_anchor_works': False, 'ultrawarm': False})
    js(D + f'{ID}/dimension/ship_cabins.json', {'type': f'{ID}:ship_cabins', 'generator': {'type': 'minecraft:flat', 'settings': {'layers': [], 'biome': 'minecraft:the_void', 'structure_overrides': [], 'features': False, 'lakes': False}}})
    js(WG + 'structure/wreck.json', {'type': f'{ID}:ruin', 'biomes': f'#{ID}:belt', 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}}, 'step': 'top_layer_modification', 'terrain_adaptation': 'none', 'template': f'{ID}:ruins/wreck', 'spot': 'drift', 'ground': ground.get('wreck', 0)})
    f = WG + 'structure_set/belt_ruins.json'; o = json.load(open(f)); o['structures'].append({'structure': f'{ID}:wreck', 'weight': 1}); js(f, o)

# ---------------------------------------------------------------- the ship
import shipmesh, hashlib, tempfile
PART11 = ['moon_prow', 'lantern_prow', 'horned_prow', 'star_heart', 'three_moons', 'little_black_hole', 'sky_rings', 'sails_of_light', 'standing_stones', 'ship_storage', 'ship_oxygen', 'ship_workshop', 'ship_bunks', 'ship_battery']; KEYS11 = [f'dark_piece_{k}' for k in ('belt', 'fault', 'hollow', 'sereth', 'hole')]
SHIP11 = PART11 + ['ship_beacon', 'star_drive', 'bound_star', 'lightless_star'] + KEYS11
HUE11 = {1: (98, 95, 150), 2: (60, 57, 92), 3: (220, 176, 102), 4: (140, 230, 238), 6: (255, 240, 196), 7: (255, 212, 140), 8: (160, 180, 244), 9: (126, 120, 144), 10: (16, 12, 26), 11: (255, 182, 100), 12: (76, 74, 118), 13: (230, 226, 240), 14: (44, 42, 68)}
LOOT10['wreck'] = (4, 6, [('star_shard', 10, 2, 6), ('beltium_plate', 10, 3, 8), ('chimegold_plate', 8, 2, 6), ('motor', 8, 1, 3), ('coreglass', 5, 1, 3), ('dusk_processor', 4, 1, 1), ('minecraft:golden_carrot', 6, 3, 8)], [('dark_piece_belt', 1)])
LOOT10['bell'][3].append(('dark_piece_fault', 1)); LOOT10['archive_sealed'][3].append(('dark_piece_hollow', 1))

def seen(V, axis):
    """a part of the ship as a picture for a slot, seen along one axis"""
    V = V if axis == 2 else V.transpose(2, 1, 0); q = V > 0; hit = q.any(2); first = np.take_along_axis(V, q.argmax(2)[..., None], 2)[..., 0]; xs, ys = np.where(hit.any(1))[0], np.where(hit.any(0))[0]; x0, x1, y0, y1 = xs[0], xs[-1] + 1, ys[0], ys[-1] + 1; n = max(x1 - x0, y1 - y0) / 15.; cx, cy = (x0 + x1) / 2, (y0 + y1) / 2; a = np.zeros((16, 16, 4))
    for i in range(16):
        for j in range(16):
            l, t = cx + (i - 8) * n, cy + (7 - j) * n; w = first[max(0, int(l)):max(0, int(math.ceil(l + n))), max(0, int(t)):max(0, int(math.ceil(t + n)))]
            if w.size and (w > 0).mean() > .3: c = np.bincount(w[w > 0].ravel()); c[[k for k in (4, 6, 7, 11) if k < len(c)]] *= 2; a[j, i] = (*HUE11.get(int(c.argmax()), (200, 200, 200)), 255)
    m = np.pad(a[..., 3] > 0, 1); up = (a[..., 3] > 0) & ~m[:-2, 1:-1]; dn = (a[..., 3] > 0) & ~m[2:, 1:-1]; a[up, :3] = np.minimum(255, a[up, :3] * 1.15); a[dn, :3] *= .7; return a

s11_textures = textures
def textures():
    s11_textures(); M = shipmesh; d = np.hypot(X - 7.5, Y - 7.5); e = np.minimum(np.minimum(X, 15 - X), np.minimum(Y, 15 - Y))
    # the ship: one sheet of sixteen grey tiles; the color comes from the mesh
    a = np.full((64, 64, 4), 255.); soft = {1: .10, 2: .10, 3: .09, 4: .03, 5: .02, 6: .05, 7: .04, 8: .05, 9: .2, 10: .05, 11: .08, 12: .08, 13: .08, 14: .1}
    for k, s in soft.items(): v = 1 - s * 1.2 + (rng('ship', k).rand(16, 16) - .5) * s * 1.3 + (noise(16, 4, 'ship', k) - .5) * s * 2; a[k // 4 * 16:k // 4 * 16 + 16, k % 4 * 16:k % 4 * 16 + 16, :3] = np.clip(v, 0, 1)[..., None] * 255
    save(A + 'textures/entity/ship.png', a)
    f = os.path.join(tempfile.gettempdir(), 'ironstar_ship_' + hashlib.md5(open('shipmesh.py', 'rb').read()).hexdigest()[:12] + '.json')
    if not os.path.exists(f): json.dump(M.build(), open(f, 'w'), separators=(',', ':'))
    os.makedirs(A + 'gear', exist_ok=True); shutil.copyfile(f, A + 'gear/ship.json')
    for n, V, ax in (('moon_prow', M.prow(0), 2), ('lantern_prow', M.prow(1), 2), ('horned_prow', M.prow(2), 0), ('star_heart', M.heart(0), 2), ('three_moons', M.heart(1), 0), ('little_black_hole', M.heart(2), 2), ('sky_rings', M.ring(0), 0), ('sails_of_light', M.sails(), 0), ('standing_stones', M.stones(), 0)): itex(n, seen(V, ax))
    itex('standing_stones', Pic().add(art(['', '.......XX', '.......XX', '..XX...XX...XX', '..XX...XX...XX', '..XX..XXXX..XX', '..XX..XXXX..XX', '.XXXX.XXXX.XXXX', '.XXXX.XXXX.XXXX', '.XXXX.XXXX.XXXX', '.XXXX..XX..XXXX', '..XX...XX...XX', '..XX........XX']), 'starstone', .72).px([(7, 6), (8, 6), (2, 8), (3, 8), (12, 8), (13, 8)], PAL['oldgold'][3]).a)
    d2 = np.hypot(X - 8, Y - 8); a = Pic().add((np.abs(d2 - 6.3) < 1.1), 'oldgold', .62).add(d2 < 3.1, 'void', .1).px([(8, 1), (2, 6), (14, 6), (4, 13), (12, 13)], PAL['starstone'][0]).a; itex('sky_rings', Pic().add(np.abs(np.hypot((X - 8) / 1., (Y - 8) / 1.) - 6.6) < .9, 'oldgold', .7).add(np.abs(np.hypot((X - 8) / .5, (Y - 8) / 1.) - 6.4) < .9, 'oldgold', .45).px([(8, 1), (8, 15), (1, 8), (15, 8), (5, 8), (11, 8)], HUE11[4]).a); itex('star_drive', a)
    itex('lantern_prow', Pic().add((X > 3) & (X < 12) & (Y > 3) & (Y < 15), 'oldgold', .6).add((X > 4) & (X < 11) & (Y > 5) & (Y < 13), 'amber', .95 - np.hypot(X - 7.5, Y - 9) * .06, edge=.05).px([(7, y) for y in range(6, 13)] + [(8, y) for y in range(6, 13)], (255, 244, 208)).add((X > 5) & (X < 10) & (Y > 1) & (Y < 4), 'oldgold', .7).px([(7, 0), (8, 0), (6, 1), (9, 1)], PAL['oldgold'][2]).a)
    b = Pic()
    for s in (-1, 1): u = (X - 7.5) * s; m = (u > .4) & (u < 7.6) & (Y > 12.5 - u * 1.6) & (Y < 13 - u * .35); b.add(m, 'grav', .62 - u * .02 + (np.abs((Y - 12.5) + u * 1.0) < .6) * -.2, edge=.1); q = m & (Y < 14.2 - u * 1.6); b.a[q, :3] = ramp('oldgold', .68)
    itex('sails_of_light', b.px([(7, 13), (8, 13), (7, 12), (8, 12)], PAL['oldgold'][3]).a)
    # the extras
    itex('ship_storage', Pic().add((X > 1) & (X < 14) & (Y > 3) & (Y < 14), 'starstone', .6).px([(x, 7) for x in range(2, 14)] + [(x, y) for x in (4, 11) for y in range(4, 14)], PAL['oldgold'][2]).px([(7, 7), (8, 7), (7, 8), (8, 8)], PAL['oldgold'][4]).a)
    itex('ship_oxygen', Pic().add((X > 4) & (X < 11) & (Y > 3) & (Y < 15), 'paint_white', .75).add((X > 5) & (X < 10) & (Y > 0) & (Y < 4), 'oldgold', .6).px([(x, y) for x in range(5, 11) for y in (6, 7)], (96, 190, 226)).px([(11, 2), (12, 2), (12, 3), (12, 4), (13, 5)], PAL['starstone'][3]).a)
    itex('ship_workshop', Pic().add((X > 0) & (X < 15) & (Y > 7) & (Y < 11), 'starstone', .7).add(((X == 2) | (X == 3) | (X == 12) | (X == 13)) & (Y > 10) & (Y < 15), 'starstone', .45).add((X > 3) & (X < 10) & (Y > 1) & (Y < 5), 'paint_steel', .7).add((X > 5) & (X < 8) & (Y > 4) & (Y < 8), 'oldgold', .5).px([(11, 6), (12, 6), (12, 7), (11, 7)], PAL['oldgold'][3]).a)
    itex('ship_bunks', Pic().add((X > 0) & (X < 15) & (Y > 10) & (Y < 13), 'starstone', .6).add((X > 0) & (X < 15) & (Y > 3) & (Y < 6), 'starstone', .6).add(((X == 1) | (X == 14)) & (Y > 1) & (Y < 15), 'oldgold', .55).px([(x, y) for x in range(6, 14) for y in (2, 3, 9, 10)], (92, 130, 190)).px([(x, y) for x in range(2, 6) for y in (2, 3, 9, 10)], (226, 222, 236)).a)
    itex('ship_battery', Pic().add((X > 3) & (X < 12) & (Y > 2) & (Y < 15), 'starstone', .5).add((X > 5) & (X < 10) & (Y > 0) & (Y < 3), 'oldgold', .6).px([(x, y) for x in range(5, 11) for y in (5, 6, 8, 9, 11, 12)], HUE11[4]).a)
    itex('ship_beacon', Pic().add((X > 4) & (X < 11) & (Y > 10) & (Y < 14), 'starstone', .6).add((d2 < 6.3) & (np.hypot(X - 10.5, Y - 5) > 4.6) & (Y < 11), 'oldgold', .7).px([(10, 5), (9, 5), (11, 5), (10, 4), (10, 6)], HUE11[6]).px([(7, 12), (8, 12)], HUE11[4]).a)
    q = np.abs(X - 7.5) ** .62 + np.abs(Y - 7.5) ** .62; itex('bound_star', Pic().add(q < 3.3, 'amber', .95 - d * .04).add((np.abs(np.hypot((X - 7.5) / 1., (Y - 7.5) / .45) - 6.5) < .9), 'oldgold', .55).a)
    def dark(mask): p = Pic().add(mask, 'void', .1, edge=.05); rim = mask & ~(np.pad(mask, 1)[:-2, 1:-1] & np.pad(mask, 1)[2:, 1:-1] & np.pad(mask, 1)[1:-1, :-2] & np.pad(mask, 1)[1:-1, 2:]); p.a[rim, :3] = ramp('void', .62 - Y * .02)[rim]; return p
    star = q < 3.75; itex('lightless_star', dark(star).px([(7, 7), (8, 8), (7, 8), (8, 7)], (255, 186, 110)).a)
    for k, n in enumerate(KEYS11):
        r = rng('dark', k); t = k * 1.257 + .5; h = np.hypot((X - 7.5) * math.cos(t) + (Y - 7.5) * math.sin(t), ((Y - 7.5) * math.cos(t) - (X - 7.5) * math.sin(t)) * (2.3 - .25 * k)); m = (h + r.rand(16, 16) * .5 < 6.4) & ((X - 7.5) * math.cos(t + .9) + (Y - 7.5) * math.sin(t + .9) < 3.6 - k * .4); itex(n, dark(m).px([(7, 7), (8, 8)], (255, 186, 110)).a)
    # the dock, the wreck, the cabin
    for on in ('', '_on'):
        g = HUE11[4] if on else (70, 96, 110); a = solid('starstone', .5 + grain('dk', .07) + (Y < 2) * .15); q = (Y == 3) | (Y == 12); a[q, :3] = ramp('oldgold', .62 + grain('dk2', .1))[q]; q = (Y > 5) & (Y < 10) & ((X + (Y > 7)) % 4 == 1); a[q, :3] = g; btex('ship_dock_side' + on, a)
        a = solid('starstone', .45 + grain('dt', .07)); q = e == 0; a[q, :3] = ramp('oldgold', .6)[q if 0 else ...]; q = np.abs(d - 5.4) < .7; a[q, :3] = ramp('oldgold', .7); q = (d < 4.4) & (np.hypot(X - 9.3, Y - 7) > 3.6); a[q, :3] = g; btex('ship_dock_top' + on, a)
    tile = lambda s, n=8, m=8: (Y % m == m - 1) * -.14 + (Y % m == 0) * .07 + ((X + (Y // m % 2) * (n // 2)) % n == n - 1) * -.14
    btex('wreck_hull', solid('starstone', .5 + grain('wh', .1) + (noise(16, 4, 'wh1') - .5) * .3 + tile('wh'))); btex('wreck_gold', solid('oldgold', .44 + grain('wg', .12) + (noise(16, 4, 'wg1') - .5) * .35)); a = solid('starstone', .4 + grain('wl', .08)); q = (d < 4.6) & (d > 3.2) | (np.abs(X - 7.5) < 1) & (d < 3.4); a[q, :3] = (112, 176, 190); btex('wreck_lamp', a)
    a = solid('amber', 1 - d * .035 + (noise(16, 4, 'wr') - .5) * .35); btex('wreck_heart', a)
    btex('cabin_wall', solid('starstone', .5 + grain('cw', .05) + (X % 8 == 7) * -.12 + (X % 8 == 0) * .07)); a = solid('starstone', .34 + grain('ct', .05)); q = (Y == 7) | (Y == 8); a[q, :3] = ramp('oldgold', .66 + grain('ct2', .08))[q]; btex('cabin_trim', a)
    btex('cabin_floor', solid('leather', .42 + grain('cf', .07) + (noise(16, 2, 'cf1') - .5) * .1 + (Y % 4 == 3) * -.16 + ((X + Y // 4 * 5) % 16 == 0) * -.14)); a = solid('starstone', .36 + grain('cl', .05)); q = e >= 3; a[q, :3] = np.stack([255 - d * 3, 222 - d * 5, 160 - d * 6], -1)[q]; q = e == 2; a[q, :3] = ramp('oldgold', .7); btex('cabin_light', a)
    a = np.zeros((16, 16, 4)); a[..., :3] = (168, 214, 232); a[..., 3] = 26; q = (X + Y) % 13 == 5; a[q & (e > 1), 3] = 70; q = e == 0; a[q, :3] = ramp('oldgold', .6)[q if 0 else ...]; a[q, 3] = 255; btex('cabin_glass', a)
    a = solid('starstone', .42 + grain('ch', .06)); q = e == 0; a[q, :3] = ramp('oldgold', .62); q = d < 4.5; a[q, :3] = ramp('oldgold', .4 + grain('ch2', .1))[q]; q = d < 3; a[q, :3] = HUE11[4]; btex('cabin_hatch', a)
    # the light around the dark disc: nothing inside it, sharp at its edge, then fading; stronger on one side
    N = 256; yy, xx = np.mgrid[0:N, 0:N]; r = np.hypot(xx - 127.5, yy - 127.5) / 64; t = np.arctan2(yy - 127.5, xx - 127.5); w = .62 + .38 * np.cos(t - 2.5); v = np.where(r < .985, 0, np.exp(-np.maximum(0, r - 1) * 26) * .95 + np.exp(-np.maximum(0, r - 1) * 5) * .42 * w) * np.clip((1.95 - r) * 3, 0, 1); a = np.zeros((N, N, 4)); k = np.exp(-np.maximum(0, r - 1) * 9); a[..., 0] = 255; a[..., 1] = 150 + 95 * k; a[..., 2] = 84 + 140 * k; a[..., 3] = np.clip(v * (.55 + .45 * w), 0, 1) * 255; save(A + 'textures/environment/dark_ring.png', a)

s11_models = models
def models():
    s11_models(); from string import capwords
    for n in SHIP11: imodel(n, {'parent': 'minecraft:item/generated', 'textures': {'layer0': rl(n, 'item')}}); NAME[n] = capwords(n.replace('_', ' ')).replace(' Of ', ' of ')
    NAME.update(dict(zip(KEYS11, ('Dark Piece of the Belt', 'Dark Piece of the Fault', 'Dark Piece of the Hollow', 'Dark Piece of the Sereth', 'Dark Piece of a Black Hole'))))
    NAME['ship_dock'] = 'Ship Dock'; TOOL['ship_dock'] = 'pickaxe'
    for on in ('', '_on'): model('ship_dock' + on, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': rl('ship_dock_top' + on), 'side': rl('ship_dock_side' + on), 'bottom': rl('dark_hull')}})
    state('ship_dock', {'variants': {f'lit={l}': {'model': rl('ship_dock' + ('_on' if l == 'true' else ''))} for l in ('true', 'false')}}); imodel('ship_dock', {'parent': rl('ship_dock_on')})
    for n, t in (('wreck_hull', 'Wrecked Hull'), ('wreck_gold', 'Wrecked Trim'), ('wreck_lamp', 'Dim Rune'), ('cabin_wall', 'Cabin Wall'), ('cabin_trim', 'Cabin Trim'), ('cabin_floor', 'Cabin Floor'), ('cabin_light', 'Cabin Light'), ('cabin_glass', 'Cabin Window')): cube(n); NAME[n] = t; DROP[n] = None
    model('cabin_glass', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': rl('cabin_glass')}})
    model('cabin_hatch', {'parent': 'minecraft:block/orientable', 'textures': {'top': rl('cabin_trim'), 'side': rl('cabin_wall'), 'front': rl('cabin_hatch')}}); state('cabin_hatch', {'variants': {f'facing={f}': {'model': rl('cabin_hatch'), **({'y': y} if y else {})} for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270))}}); imodel('cabin_hatch', {'parent': rl('cabin_hatch')}); NAME['cabin_hatch'] = 'Cabin Hatch'; DROP['cabin_hatch'] = None
    boxes('wreck_heart', [el([2, 2, 2], [14, 14, 14], 'H'), el([4, 0, 4], [12, 16, 12], 'H'), el([0, 4, 4], [16, 12, 12], 'H'), el([4, 4, 0], [12, 12, 16], 'H')], tex={'H': rl('wreck_heart')}); state('wreck_heart', {'variants': {'': {'model': rl('wreck_heart')}}}); imodel('wreck_heart', {'parent': rl('wreck_heart')}); NAME['wreck_heart'] = 'Sleeping Heart'; DROP['wreck_heart'] = None

s11_recipes = recipes
def recipes():
    s11_recipes(); W = WHAT; B = lambda n, *ins, c=1: rec(f'bench/{n}', {'type': f'{ID}:bench', 'time': 1, 'in': [{**(W.get(i) or I(i)), 'count': q} for i, q in ins], 'result': out(n, c)}); G, P, S = 'Chimegold Plate', 'Beltium Plate', 'star_shard'
    B('ship_dock', (P, 8), (G, 4), ('motor', 4), (S, 4), ('dusk_processor', 1)); B('ship_beacon', (G, 4), (S, 4), ('dusk_processor', 1))
    B('moon_prow', (G, 12), (P, 6), ('minecraft:glowstone', 4)); B('lantern_prow', (G, 12), (P, 6), ('chimegold_lamp', 4)); B('horned_prow', (G, 12), ('beltium_gear', 4), ('Umbrite Plate', 2))
    B('star_heart', (G, 8), (S, 16), ('coreglass', 4)); B('three_moons', (G, 8), (S, 16), ('minecraft:end_stone', 24)); B('little_black_hole', (G, 8), (S, 16), ('minecraft:crying_obsidian', 8), ('abyssal_processor', 1))
    B('sky_rings', (G, 24), (P, 8), ('motor', 4)); B('sails_of_light', (S, 24), ('coreglass', 6), ('beltium_rod', 8)); B('standing_stones', ('hushstone', 32), (G, 8), (S, 8))
    B('ship_storage', (P, 6), ('minecraft:chest', 4)); B('ship_oxygen', (P, 6), ('air_maker', 1), ('filter', 4)); B('ship_workshop', (P, 6), ('parts_bench', 1), ('minecraft:crafting_table', 1)); B('ship_bunks', (P, 6), ('Wool', 12)); B('ship_battery', (P, 6), ('lithium_cell', 4))
    B('star_drive', ('Umbrite Plate', 8), ('Nightsteel Plate', 12), ('coreglass', 16), ('motor', 6), ('abyssal_processor', 2)); B('bound_star', (S, 24), (G, 6), ('coreglass', 4), ('Umbrite Plate', 1)); B('lightless_star', *((k, 1) for k in KEYS11))

s11_tags2 = tags2
STAY11 = ['wreck_hull', 'wreck_gold', 'wreck_lamp', 'wreck_heart', 'cabin_wall', 'cabin_trim', 'cabin_floor', 'cabin_light', 'cabin_glass', 'cabin_hatch']
def tags2():
    s11_tags2(); tag('block', f'{ID}:torch_cuts', 'ship_dock'); tag('block', 'minecraft:needs_iron_tool', 'ship_dock')
    for b in STAY11: tag('block', 'minecraft:dragon_immune', b); tag('block', 'minecraft:wither_immune', b); tag('block', f'{ID}:melt_lance_spares', b); tag('block', 'c:relocation_not_supported', b)

ADV2 += [('airtight', 'pump', 'bulkhead_door', 'Shut the Door', 'Make a Bulkhead Door or a Star Door, so that the air stays in', ['bulkhead_door', 'star_door']), ('airlock', 'airtight', 'star_door', 'One at a Time', 'Link two airtight doors into an airlock with a Rig Hammer', [])]
BYCODE |= {'airlock'}
DOORTIP = 'Click it with a Rig Hammer, then another one, and they are an airlock. Sneak and click: who it opens for'
TIP2.update({'bulkhead_door': 'Airtight, two blocks high. Click to open; it shuts by itself and lets a little air out. Two side by side move as one. ' + DOORTIP, 'star_door': 'Airtight, for a hole of 2x2 blocks. Opens when you walk up, and a film keeps the air in while you walk through. Nothing hostile gets past. ' + DOORTIP, 'great_star_door': 'The Star Door for a hole of 3x3 blocks. ' + DOORTIP})
TEXT2.update({'ironstar.door.not_yours': 'This door belongs to somebody else', 'ironstar.door.locked': 'Locked. It opens for the team of whoever set it', 'ironstar.door.signal': 'It only listens to redstone. Sneak and click to change that', 'ironstar.door.mode.0': 'Opens for everybody', 'ironstar.door.mode.1': 'Opens for you and your team', 'ironstar.door.mode.2': 'Opens by redstone only',
 'ironstar.door.first': 'Now click the other door of the airlock, within 32 blocks', 'ironstar.door.linked': 'Linked. Only one of the two is ever open', 'ironstar.door.parted': 'No longer linked', 'ironstar.door.other': 'The other door has to shut first'})

# ---------------------------------------------------------------- the ship: goals and words
ADV2 += [('ship', 'belt', 'star_heart', 'It Was Only Sleeping', 'Find the wreck on a drifting island in the Sundered Belt and bring it what it lacks', []), ('aboard', 'ship', 'moon_prow', 'All Aboard', 'Board the ship', []), ('cabin', 'aboard', 'cabin_floor' if 0 else 'ship_bunks', 'Home Away From Home', 'Go down into the cabin of the ship', []),
 ('ship_dock', 'aboard', 'ship_dock', 'Dry Dock', 'Make a Ship Dock. It charges the ship and changes its parts and colors', ['ship_dock']), ('ship_part', 'ship_dock', 'sky_rings', 'Made to Measure', 'Fit another part to your ship at a Ship Dock', []), ('ship_beacon', 'aboard', 'ship_beacon', 'Come Here', 'Make a Ship Beacon. It calls your ship to you from anywhere in the Belt', ['ship_beacon']),
 ('star_drive', 'ship_part', 'star_drive', 'Four of Five', 'Fit a Star Drive and fill the sockets that can be filled', []), ('leap', 'star_drive', 'bound_star', 'There and There', 'Jump to a place you have been to', []),
 ('radio', 'aboard', 'motor', 'Somebody Is Listening', 'Hear something on the radio of the ship. It says one line on each flight', []), ('radio_all', 'radio', 'motor', 'We Are the Rest', 'Hear all that the radio has to say', []), ('edge', 'radio', 'seam_finder', 'Not With This Drive', 'Fly towards the place in the sky where no stars are, until the ship will not', []),
 ('dark_piece', 'ship', 'dark_piece_belt', 'It Drinks the Light', 'Find a Dark Piece. There are five, and each lies in another place', KEYS11), ('lightless_star', 'dark_piece', 'lightless_star', 'The Fifth', 'Put the five Dark Pieces together', ['lightless_star'])]
GOALS |= {'ship', 'star_drive', 'radio_all', 'lightless_star'}; BYCODE |= {'ship', 'aboard', 'cabin', 'ship_part', 'star_drive', 'leap', 'radio', 'radio_all', 'edge'}
AT11 = ' Fit it at a Ship Dock'
TIP2.update({'moon_prow': 'Prow. The ship flies a quarter faster.' + AT11, 'lantern_prow': 'Prow. Lights the way ahead and shows the ores around it.' + AT11, 'horned_prow': 'Prow. Catches loose rocks and ores in flight and puts them in the hold.' + AT11, 'star_heart': 'Heart. Steady, and it uses the least power.' + AT11, 'three_moons': 'Heart. A little slower, but it turns on the spot and answers at once.' + AT11, 'little_black_hole': 'Heart. A third faster, for three times the power.' + AT11,
 'sky_rings': 'Around the ship. A quarter faster.' + AT11, 'sails_of_light': 'Around the ship. They draw power from the sky of the Belt.' + AT11, 'standing_stones': 'Around the ship. A little slower, steady as a rock, and 54 more slots in the hold.' + AT11, 'ship_storage': 'Extra. 54 more slots in the hold. A ship takes two extras.' + AT11, 'ship_oxygen': 'Extra. Fills the tanks of every Goliath Suit aboard. A ship takes two extras.' + AT11, 'ship_workshop': 'Extra. A crafting table and a Parts Bench aboard. A ship takes two extras.' + AT11, 'ship_bunks': 'Extra. Everybody aboard heals and is fed. A ship takes two extras.' + AT11, 'ship_battery': 'Extra. Holds three times the power. A ship takes two extras.' + AT11,
 'ship_dock': 'Place it in the Sundered Belt and bring your ship within 28 blocks. It charges the ship from your cables, and here you change its parts, its colors and its name', 'ship_beacon': 'Click your ship with it once. Then use it anywhere in the Belt, and the ship comes to you', 'star_drive': 'Jumps to any place you have been to in the Belt. It has five sockets, and four of them take a Bound Star.' + AT11, 'bound_star': 'For the sockets of a Star Drive. Four are needed', 'lightless_star': 'It weighs nothing and takes the light out of the room. There is a socket it would fit. Not yet',
 'dark_piece_belt': 'One of five. It was in the wreck', 'dark_piece_fault': 'One of five. It was in the Bell House', 'dark_piece_hollow': 'One of five. It was in the sealed room of an Archive', 'dark_piece_sereth': 'One of five. Oru kept it', 'dark_piece_hole': 'One of five. It fell out of a Cosmic Black Hole'})
SAY11 = dict(not_yours='This ship belongs to somebody else', full='Every seat is taken', hello='Look where you want to go. Jump rises, Sneak sinks', only_belt='The ship flies only in the Sundered Belt', caught='Caught: %s %s', bound='This beacon now calls %s', no_ship='Click your ship with it first', taken='Somebody is flying it', away='The ship is not there', here='It is right here', comes='It hears you',
 open='Everybody may board now', team='Only you and your team may board now', kept='The ship remembers this place', not_kept='The ship remembers this place already, or it remembers too many', leaping='Hold on...', leaps='It is about to jump', no_drive='It needs a Star Drive with four Bound Stars. Fit both at a Ship Dock', no_power='Not enough power to jump', risen='It was never broken. It was asleep. Click it to board; your inventory key opens its window', log='Ship\'s log: ', edge='Not with this drive. It can be reached, but it will not let itself be flown to. One socket is still dark.', hold='Hold %s',
 window='Your ship', power='%s / %s kFE', places='Places you have been to', place='Name this place', keep='Keep', forget='Forget this place', leap='Jump here, for %s FE', no_places='None yet. The ship writes down every ruin you come near.', needs_drive='Needs a Star Drive, from a Ship Dock', needs_stars='The Star Drive needs four Bound Stars', needs_power='Not enough power', needs_pilot='Only whoever flies can jump')
TEXT2.update({f'ironstar.ship.{k}': t for k, t in SAY11.items()}); TEXT2.update({f'ironstar.ship.{k}': t for k, t in {'keep.tip': 'Writes down where the ship is now', 'b.hold': 'Hold%s', 'b.cabin': 'Go to the cabin', 'b.craft': 'Crafting', 'b.bench': 'Parts Bench', 'b.open': 'Open to everybody', 'b.team': 'Your team only', 'b.out': 'Get out', 't.cabin': 'A room of your own inside the ship. Furnish it as you like; the hatch leads back', 't.open': 'Click: only you and your team may board', 't.team': 'Click: everybody may board',
 'dock.none': 'No ship within 28 blocks. Fly yours here, or call it with a Ship Beacon', 'dock.spill': 'Empty the last page of the hold first', 'dock.missing': 'You need: %s', 'dock.both': 'It takes two extras. Click one to take it off', 'dock.fifth': 'This one stays dark. No star of yours fits', 'dock.fifth_star': 'It fits. Nothing happens. It is waiting for something that is not here yet'}.items()})
TEXT2.update({f'ironstar.dock.{k}': t for k, t in {'none': 'No ship within 28 blocks. Fly yours here, or call it with a Ship Beacon', 'name': 'Name of the ship', 'prow': 'Prow', 'heart': 'Heart', 'around': 'Around', 'extras': 'Extras', 'hull': 'Hull', 'metal': 'Metal', 'glow': 'Glow', 'plain': 'As it was', 'drive_on': 'Fit Star Drive', 'drive_off': 'Take out drive', 'socket': 'Stars: %s of 5', 'socket.tip': 'Click to set in a Bound Star', 'socket.full': 'Four burn. The fifth socket stays dark', 'stock': 'Parts and dyes', 'charge': 'Ship: %s%% power'}.items()})
TEXT2.update({'ironstar.helm.speed': '%s m/s', 'ironstar.helm.empty': 'No power', 'ironstar.helm.help': 'Jump rises, Sneak sinks. %s: the ship, %s: get out', 'key.ironstar.ship_out': 'Get out of the ship', 'entity.ironstar.ship': 'Farwake', 'ironstar.place.found': 'The ship remembers: %s', 'ironstar.wreck.window': 'A sleeping ship', 'ironstar.wreck.text': 'It is not broken, only empty. It can wake if it gets:', 'ironstar.wreck.hand': 'Give it what you have', 'structure.ironstar.wreck': 'The Sleeping Ship', 'ironstar.hint.hole': 'The Cosmic Black Hole lets something go. It is as dark as it is, and it was never part of it.',
 'ironstar.found.ship_dock': 'Make it at a Parts Bench. It works only in the Sundered Belt.', 'ironstar.found.dark_piece_belt': 'In the box beside the sleeping ship, on a drifting island in the Sundered Belt.', 'ironstar.found.dark_piece_fault': 'In a box of the Bell House, in the Lake of Light of the Deep Fault.', 'ironstar.found.dark_piece_hollow': 'In the sealed room of an Archive Without a Floor, in the Hollow.', 'ironstar.found.dark_piece_sereth': 'Ask Oru about it once the Undermaw is dead.', 'ironstar.found.dark_piece_hole': 'Carry a Cosmic Black Hole. It lets one go.',
 'ironstar.radio': '[Radio] ', **{f'ironstar.radio.{k + 1}': t for k, t in enumerate(('...is anyone still on this band...', '...we count the lamps every hour. There were more yesterday...', '...no, leave it on. Leave all of them on...', '...keep the lights on, keep the lights on, keep the...', '...there is a place in the sky where no stars are. Do not use it to steer by...', '...we turned the ship away from it. In the morning it was ahead of us again...', '...it does not come to you. You come to it...', '...they rang the bell and it looked up. That bought us a year...', '...forty went to the bell. We are the rest...', '...the drive has five sockets. Somebody knew what the fifth is for, and took it to pieces, and hid them...', '...if you have all five, think about it for a long time...', '...turning off the last lamp now. If you hear this, you have light. Do not let it follow you home.'))}})
