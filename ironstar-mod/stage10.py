"""Stage 10 of gen.py: weight and pressure, and the ruins of the Sundered Belt, the Deep Fault and the Hollow. Run inside gen.py right after stage9.py.
The ruins themselves are drawn by tools/ruins.py; here are their blocks, their loot, and where they stand."""
PAL.update(void=[(14, 8, 26), (34, 20, 56), (66, 42, 98), (122, 84, 170), (206, 176, 246)], grav=[(16, 24, 48), (40, 66, 120), (88, 134, 204), (156, 200, 255), (232, 246, 255)])
OURS10 = ['gravity_core', 'gravity_anchor', 'pressure_pump', 'loose_hushstone', 'hollow_heart', 'bell_clapper', 'archive_shelf', 'archive_seal', 'hollow_door']; STAY10 = OURS10[4:]
s9_textures, s9_models, s9_recipes, s9_tags2, s9_world = textures, models, recipes, tags2, world

def textures():
    s9_textures(); d = np.hypot(X - 7.5, Y - 7.5); e = np.minimum(np.minimum(X, 15 - X), np.minimum(Y, 15 - Y)); ang = np.arctan2(Y - 7.5, X - 7.5)
    swirl = lambda p, k, seed: solid(p, .5 + .36 * np.sin(d * 1.15 - ang * k) * (d / 9 + .25) + grain(seed, .1) + np.clip(.5 - d * .1, 0, 1))
    a = swirl('grav', 2, 'gc'); q = e == 0; a[q, :3] = ramp('paint_steel', .55 - Y * .02)[q]; q = (e == 1) & ((X < 3) | (X > 12)) & ((Y < 3) | (Y > 12)); a[q, :3] = ramp('paint_steel', .75); btex('gravity_core', a); btex('gravity_core_eye', swirl('grav', 2, 'ge'))
    a = swirl('void', 3, 'hh'); q = d < 2.2; a[q, :3] = ramp('void', 1 - d * .08)[q]; btex('hollow_heart', a)
    for on in (0, 1):
        x = '_on' if on else ''; glow = 'grav' if on else 'paint_dark'
        a = solid('paint_steel', pl5('', 'an', .42)); q = (e >= 3); a[q, :3] = ramp('paint_dark', .3 + grain('an2', .08))[q]; q = (np.abs(X - 7.5) < 1.2) & (Y > 3) & (Y < 13) | (np.abs(Y - 7.5 - np.abs(X - 7.5) * -1 + 3) < 1) & (Y > 3) & (Y < 9); a[q, :3] = ramp(glow, .9 if on else .55)[q if 0 else ...]; btex('gravity_anchor_side' + x, a)
        a = solid('paint_steel', pl5('', 'at', .5)); q = (d < 6.2) & (d > 4.8); a[q, :3] = ramp('paint_dark', .25); q = d <= 4.8; a[q, :3] = (swirl('grav', 2, 'at2')[..., :3] if on else solid('paint_dark', .3 + .1 * np.sin(d * 1.6))[..., :3])[q]; btex('gravity_anchor_top' + x, a)
        a = solid('paint_white', pl5('', 'pp', .5)); q = (d < 5.6); a[q, :3] = ramp('paint_dark', .25); q = (d < 5.6) & (d > 4.4); a[q, :3] = ramp('paint_steel', .7 - Y * .025)[q]; q = (d < 4.2) & (np.abs(np.sin(ang * 2.5 + d * .35)) > .45); a[q, :3] = ramp('grav' if on else 'paint_steel', (.75 if on else .45) - d * .05)[q]; q = d < 1.3; a[q, :3] = ramp('orange', .6); btex('pressure_pump_side' + x, a)
        a = solid('paint_white', pl5('', 'pt', .55)); q = (e >= 3) & (Y % 3 != 0); a[q, :3] = ramp('grav' if on else 'paint_dark', .6 if on else .35)[q if 0 else ...]; btex('pressure_pump_top' + x, a)
    # thin stones with cracks, so that whoever looks can tell them from the rest of the stair
    v = .5 + grain('lh', .1) + (noise(16, 4, 'lh1') - .5) * .2; v[(Y % 8 == 7) | ((X + (Y // 8) * 8) % 16 == 15)] -= .28; f = np.abs(noise(16, 4, 'lh2') - .5) < .05; v[f] = .08; v[np.roll(f, 1, 0) & ~f] += .16; btex('loose_hushstone', solid('hush', v))
    a = solid('chimegold', .5 + grain('bc', .08) + (X < 4) * .16 - (X > 11) * .16); btex('bell_clapper', a)
    a = solid('void', .34 + grain('se', .08) + (noise(16, 4, 'se1') - .5) * .2); q = e == 0; a[q, :3] = ramp('void', .12); q = ((np.abs(d - 5) < .6) | (np.abs(X - Y) < 1) & (d < 5) | (np.abs(X + Y - 15) < 1) & (d < 5)); a[q, :3] = ramp('void', .92 - d * .03)[q]; btex('archive_seal', a)
    WEIGH = ['XXXXXXXX|XXXXXXXX|XXXXXXXX|XXXXXXXX', '|XXXXXXXX|XXXXXXXX|', '|..XXXX..||', '...XX...|..XXXX..|.XXXXXX.|XXXXXXXX']     # four marks: heavy, even, light, and one that points up
    for m in range(4):
        for on in (0, 1):
            a = solid('void', .28 + grain('sh', .06)); q = (Y < 2) | (Y > 13) | (X == 0) | (X == 15); a[q, :3] = ramp('void', .48 + grain('sh2', .08))[q]; r = rng('books', m); x = 1
            while x < 15:
                w = 1 + r.randint(2); high = r.randint(6, 9); c = ramp(['leather', 'void', 'hush', 'orange'][r.randint(4)], .3 + r.rand() * .3); a[14 - high:14, x:min(15, x + w), :3] = c; a[14 - high, x:min(15, x + w), :3] = np.minimum(c * 1.5, 255); x += w
            a[3:10, 3:13, :3] = ramp('void', .1)
            for y, row in enumerate(WEIGH[m].split('|')):
                for k, ch in enumerate(row):
                    if ch == 'X': a[4 + y, 4 + k, :3] = ramp('void' if on else 'hush', .95 if on else .5)
            btex(f'archive_shelf_{m + 1}' + ('_on' if on else ''), a)
    a = solid('void', .2 + grain('hd', .08)); q = e <= 1; a[q, :3] = ramp('hush', .42 + grain('hd2', .1))[q]; btex('hollow_door_side', a)
    for n, p, k in (('onward', 'void', 3), ('back', 'grav', -3)): a = swirl(p, k, 'hd' + n); q = e <= 0; a[q, :3] = ramp('hush', .4); btex('hollow_door_' + n, a)
    itex('pressure_core', Pic().add(disc(8, 8, 6.3), 'paint_steel', .6 - (X + Y - 16) * .025).add(disc(8, 8, 4.6), 'paint_dark', .25).add(disc(8, 8, 3.7), 'faultlight', .9 - d * .13).px([(8, 1), (8, 14), (1, 8), (14, 8), (3, 3), (12, 3), (3, 12), (12, 12)], PAL['paint_steel'][4]).px([(6, 6), (7, 6), (6, 7)], PAL['faultlight'][4]).a)
    # the gauge, and three sheets of cracks that lie over each other in the visor
    Q = 72; yy, xx = np.mgrid[0:Q, 0:Q]; r = np.hypot(xx - 35.5, yy - 35.5); a = np.zeros((Q, Q, 4)); a[r <= 35] = (42, 49, 60, 255); ring = (r <= 35) & (r > 33); a[ring, :3] = (89, 101, 110); a[(r <= 33) & (r > 31)] = (26, 31, 38, 255); a[r <= 30] = (14, 18, 23, 255); save(A + 'textures/gui/pressure_gauge.png', a)
    from PIL import ImageDraw
    for n in (1, 2, 3):
        im = Image.new('RGBA', (960, 540)); dr = ImageDraw.Draw(im); r = rng('crack', n)
        for cx, cy in [((40, 60), (930, 500)), ((920, 40), (60, 480), (500, 0)), ((0, 260), (960, 250), (380, 540), (700, 20))][n - 1]:
            for ray in range(9 + n * 2):
                t = r.rand() * 2 * math.pi; x, y = cx, cy; long = 90 + r.rand() * (150 + 60 * n); s = 0
                while s < long:
                    st = 10 + r.rand() * 22; t += (r.rand() - .5) * .7; x2, y2 = x + math.cos(t) * st, y + math.sin(t) * st; f = 1 - s / long; al = int(60 + 170 * f); dr.line((x + 1.5, y + 1.5, x2 + 1.5, y2 + 1.5), fill=(10, 16, 22, al // 2), width=2); dr.line((x, y, x2, y2), fill=(214, 236, 246, al), width=2 if f > .5 else 1)
                    if r.rand() < .35: u = t + (1 if r.rand() < .5 else -1) * (.6 + r.rand() * .5); k = 14 + r.rand() * 40; dr.line((x2, y2, x2 + math.cos(u) * k, y2 + math.sin(u) * k), fill=(200, 226, 240, al // 2), width=1)
                    x, y, s = x2, y2, s + st
        im.resize((480, 270), Image.LANCZOS).save(A + f'textures/gui/visor_cracks_{n}.png', optimize=True)

def models():
    s9_models(); title = lambda i: i.replace('_', ' ').title(); imodel('pressure_core', {'parent': 'minecraft:item/generated', 'textures': {'layer0': rl('pressure_core', 'item')}}); NAME['pressure_core'] = 'Pressure Core'
    for b in OURS10: NAME[b] = title(b); TOOL[b] = 'pickaxe'
    for b in STAY10: DROP[b] = None; TOOL.pop(b)
    cube('loose_hushstone'); cube('hollow_heart'); cube('archive_seal')
    boxes('gravity_core', [el([0, 0, 0], [16, 2, 16], 'F'), el([0, 14, 0], [16, 16, 16], 'F'), *(el([x, 2, z], [x + 2, 14, z + 2], 'F') for x in (0, 14) for z in (0, 14)), el([3, 3, 3], [13, 13, 13], 'E')], tex={'F': rl('m_steel'), 'E': rl('gravity_core_eye')}); state('gravity_core', {'variants': {'': {'model': rl('gravity_core')}}}); imodel('gravity_core', {'parent': rl('gravity_core')})
    for n in ('gravity_anchor', 'pressure_pump'):
        for on in ('', '_on'): model(n + on, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': rl(f'{n}_top{on}'), 'side': rl(f'{n}_side{on}'), 'bottom': rl('white_hull' if n == 'pressure_pump' else 'dark_hull')}})
        state(n, {'variants': {f'facing={f},lit={l}': {'model': rl(n + ('_on' if l == 'true' else ''))} for f in ('north', 'south', 'east', 'west') for l in ('true', 'false')}}); imodel(n, {'parent': rl(n + '_on')})
    boxes('bell_clapper', [el([6, 4, 6], [10, 16, 10], 'C'), el([3, 0, 3], [13, 8, 13], 'C')], tex={'C': rl('bell_clapper')}); state('bell_clapper', {'variants': {'': {'model': rl('bell_clapper')}}})
    for m in range(1, 5):
        for on in ('', '_on'): model(f'archive_shelf_{m}{on}', {'parent': 'minecraft:block/cube_column', 'textures': {'side': rl(f'archive_shelf_{m}{on}'), 'end': rl('hollow_door_side')}})
    state('archive_shelf', {'variants': {f'mark={m},lit={l}': {'model': rl(f'archive_shelf_{m}' + ('_on' if l == 'true' else ''))} for m in range(1, 5) for l in ('true', 'false')}})
    for n in ('onward', 'back'): boxes(f'hollow_door_{n}', [el([1, 0, 1], [15, 3, 15], 'S'), el([3, 3, 3], [13, 13, 13], 'P'), el([1, 13, 1], [15, 16, 15], 'S'), *(el([x, 3, z], [x + 2, 13, z + 2], 'S') for x in (1, 13) for z in (1, 13))], tex={'S': rl('hollow_door_side'), 'P': rl(f'hollow_door_{n}')})
    state('hollow_door', {'variants': {f'facing={f},onward={o}': {'model': rl('hollow_door_' + ('onward' if o == 'true' else 'back'))} for f in ('north', 'south', 'east', 'west') for o in ('true', 'false')}})

def recipes():
    s9_recipes(); W = WHAT; B = lambda n, *ins: rec(f'bench/{n}', {'type': f'{ID}:bench', 'time': 1, 'in': [{**(W.get(i) or I(i)), 'count': q} for i, q in ins], 'result': out(n)})
    B('gravity_anchor', ('gravity_core', 1), ('Beltium', 8), ('star_shard', 4), ('dusk_processor', 2)); B('pressure_pump', ('air_maker', 1), ('Nightsteel', 8), ('pump_core', 2), ('dusk_processor', 1))

def tags2():
    s9_tags2(); tag('block', f'{ID}:torch_cuts', 'gravity_anchor', 'pressure_pump', 'gravity_core'); tag('block', 'minecraft:needs_iron_tool', 'gravity_core', 'gravity_anchor', 'pressure_pump')
    for b in STAY10: tag('block', 'minecraft:dragon_immune', b); tag('block', 'minecraft:wither_immune', b); tag('block', f'{ID}:melt_lance_spares', b); tag('block', 'c:relocation_not_supported', b)

# name: how often, what each barrel holds: (item, weight, least, most). Every barrel gets "sure" as well
LOOT10 = {
 'ring': (4, 6, [('beltium_ingot', 10, 2, 6), ('beltium_plate', 6, 2, 5), ('star_shard', 6, 1, 3), ('motor', 6, 1, 3), ('filter', 6, 2, 4), ('dusk_processor', 3, 1, 1), ('minecraft:golden_carrot', 8, 3, 9), ('minecraft:glow_ink_sac', 4, 2, 5)], []),
 'eater': (5, 8, [('beltium_ingot', 14, 4, 12), ('beltium_gear', 8, 1, 3), ('beltium_rod', 6, 2, 6), ('bearing', 8, 2, 5), ('motor', 8, 1, 4), ('blackbrass_gear', 6, 1, 4), ('star_shard', 5, 1, 4), ('abyssal_processor', 2, 1, 1)], []),
 'street': (4, 7, [('minecraft:bread', 10, 2, 6), ('minecraft:apple', 8, 2, 6), ('minecraft:cookie', 6, 4, 12), ('minecraft:wheat_seeds', 6, 3, 9), ('minecraft:beetroot_seeds', 5, 3, 7), ('minecraft:melon_seeds', 5, 2, 5), ('minecraft:cherry_sapling', 4, 1, 3), ('minecraft:honey_bottle', 4, 1, 3), ('minecraft:golden_apple', 3, 1, 2), ('minecraft:music_disc_far', 2, 1, 1), ('minecraft:music_disc_wait', 2, 1, 1), ('minecraft:candle', 4, 2, 6)], []),
 'camp': (4, 7, [('fault_shard', 12, 1, 4), ('raw_umbrite', 10, 2, 6), ('blackbrass_ingot', 8, 3, 9), ('lithium_cell', 3, 1, 1), ('minecraft:golden_carrot', 6, 3, 8), ('minecraft:glowstone_dust', 5, 4, 12)], []),
 'camp_core': (2, 4, [('fault_shard', 10, 1, 3), ('raw_umbrite', 8, 2, 5), ('minecraft:golden_carrot', 6, 3, 8)], [('pressure_core', 1)]),
 'stair': (3, 5, [('raw_umbrite', 12, 3, 8), ('fault_shard', 8, 1, 3), ('minecraft:lantern', 6, 1, 3), ('singing_quartz', 5, 2, 5)], []),
 'stair_foot': (4, 7, [('raw_umbrite', 12, 4, 12), ('umbrite_ingot', 8, 2, 6), ('fault_shard', 8, 2, 5), ('umbrite_plate', 3, 1, 3), ('pressure_core', 3, 1, 1)], []),
 'bell': (4, 7, [('chimegold_ingot', 14, 6, 18), ('chimegold_gear', 6, 1, 4), ('fault_shard', 8, 2, 6), ('umbrite_ingot', 6, 2, 6), ('minecraft:golden_apple', 5, 1, 3), ('minecraft:totem_of_undying', 1, 1, 1)], []),
 'court': (3, 5, [('minecraft:amethyst_shard', 10, 4, 12), ('minecraft:ender_pearl', 8, 2, 6), ('minecraft:crying_obsidian', 6, 2, 8), ('star_shard', 6, 1, 4), ('dwquests:hollow_mark', 7, 1, 2), ('minecraft:experience_bottle', 8, 4, 12)], []),
 'archive': (3, 5, [('BOOK', 10, 1, 1), ('minecraft:experience_bottle', 8, 4, 12), ('minecraft:lapis_lazuli', 8, 6, 20), ('dwquests:hollow_mark', 5, 1, 1)], []),
 'archive_sealed': (3, 5, [('BEST', 10, 1, 1), ('star_shard', 8, 3, 8), ('minecraft:experience_bottle', 8, 8, 24), ('dwquests:hollow_mark', 6, 1, 3), ('minecraft:nether_star', 1, 1, 1)], [('BEST', 1)])}
def world():
    s9_world(); WG = D + f'{ID}/worldgen/'; ground = json.load(open('ruins_ground.json')); n2 = lambda a, b: a if a == b else {'type': 'minecraft:uniform', 'min': a, 'max': b}
    def entry(i, w=None, a=1, b=1):
        o = {'type': 'minecraft:item', 'name': 'minecraft:book' if i in ('BOOK', 'BEST') else i if ':' in i else f'{ID}:{i}', 'functions': [{'function': 'minecraft:set_count', 'count': n2(a, b)}] if i not in ('BOOK', 'BEST') else [{'function': 'minecraft:enchant_with_levels', 'levels': 30 if i == 'BOOK' else 50, 'options': '#minecraft:on_random_loot'}]}
        if w: o['weight'] = w
        return o
    for n, (a, b, items, sure) in LOOT10.items(): js(D + f'{ID}/loot_table/chests/ruin_{n}.json', {'type': 'minecraft:chest', 'pools': [{'rolls': n2(a, b), 'entries': [entry(*i) for i in items]}] + [{'rolls': 1, 'entries': [entry(i, None, c, c)]} for i, c in sure], 'random_sequence': f'{ID}:chests/ruin_{n}'})
    BELT, DEEP, VOID = f'#{ID}:belt', f'#{ID}:deep_fault', 'minecraft:the_void'; js(D + f'{ID}/tags/worldgen/biome/belt.json', {'values': [f'{ID}:{b}' for b in ('shattered_belt', 'lost_meadow', 'lost_depths', 'lost_nether', 'lost_end')]})
    def ruin(n, spot, biomes, quiet=False): js(WG + f'structure/{n}.json', {'type': f'{ID}:ruin', 'biomes': biomes, 'spawn_overrides': {'monster': {'bounding_box': 'full', 'spawns': []}} if quiet else {}, 'step': 'top_layer_modification', 'terrain_adaptation': 'none', 'template': f'{ID}:ruins/{n}', 'spot': spot, 'ground': ground.get(n, 0)})
    for n in ('broken_ring', 'first_eater', 'last_street'): ruin(n, 'drift', BELT, n == 'last_street')
    ruin('crushed_camp', 'hall', DEEP); ruin('long_stair', 'shaft', DEEP); ruin('bell_house', 'lake', DEEP)
    for n in ('mirrored_court', 'archive', 'islet_one', 'islet_two', 'islet_three'): ruin(n, 'hollow', VOID)
    def set_(n, spacing, apart, salt, *who, **more): js(WG + f'structure_set/{n}.json', {'structures': [{'structure': f'{ID}:{w}', 'weight': 1} for w in who], 'placement': {'type': 'minecraft:random_spread', 'spacing': spacing, 'separation': apart, 'salt': salt, **more}})
    set_('belt_ruins', 14, 6, 714025513, 'broken_ring', 'first_eater', 'last_street'); set_('fault_ruins', 14, 6, 380551927, 'crushed_camp', 'long_stair', 'bell_house'); set_('hollow_ruins', 16, 7, 255810633, 'mirrored_court', 'archive')
    set_('hollow_islets', 5, 2, 90241177, 'islet_one', 'islet_two', 'islet_three', exclusion_zone={'other_set': f'{ID}:hollow_ruins', 'chunk_count': 4})

ADV2 += [('belt_ruin', 'belt', 'gravity_core', 'Somebody Lived Here', 'Take the Gravity Core out of a Broken Ring in the Sundered Belt', ['gravity_core']), ('anchor', 'belt_ruin', 'gravity_anchor', 'Hold On', 'Make a Gravity Anchor and set the weight yourself', ['gravity_anchor']), ('pump', 'oxygen', 'pressure_pump', 'Take Off Your Helmet', 'Make a Pressure Pump, for a room nothing presses on', ['pressure_pump']),
 ('pressure_core', 'deep_fault', 'pressure_core', 'It Pushes Back', 'Find a Pressure Core in a ruin of the Deep Fault', ['pressure_core']), ('braced', 'pressure_core', 'pressure_core', 'Braced', 'Fit a Pressure Core to your Goliath Suit', []), ('bell', 'lake_of_light', 'chimegold_ingot', 'It Tolls', 'Ring the bell in the Lake of Light', []),
 ('hollow_ruin', 'belt', 'star_shard', 'Further In', 'Take a door of the Hollow to one of its ruins', []), ('archive', 'hollow_ruin', 'star_shard', 'In Order of Weight', 'Open the sealed room of an Archive', [])]
GOALS |= {'bell', 'archive', 'braced'}; BYCODE |= {'braced', 'bell', 'hollow_ruin', 'archive'}
TIP2.update({'gravity_core': 'From a Broken Ring in the Sundered Belt. Placed, it makes everything within 6 blocks weigh what it should. Needed for a Gravity Anchor', 'gravity_anchor': 'Sets the weight around it, in any world: normal, floating, light or heavy. Click to change it, Sneak and click for how far it reaches', 'pressure_pump': 'Fills a closed room with air, up to 4,096 blocks. Inside you need no suit, even in the Deep Fault. Doors and hatches must be shut',
 'pressure_core': 'Wear the Goliath Suit and right-click: it bears 20 more pressure from then on. Works once for each suit, and stays when you upgrade it'})
TEXT2.update({'ironstar.press.name': 'Press', 'ironstar.press.weight': '%s g', 'ironstar.press.bears': 'Bears pressure up to %s', 'ironstar.press.braced': 'Bears pressure up to %s (Pressure Core)', 'ironstar.press.endless': 'Bears any pressure', 'ironstar.press.no_suit': 'Wear the core of a Goliath Suit first', 'ironstar.press.enough': 'This suit already bears all it can', 'ironstar.press.fitted': 'Your suit now bears %s more pressure',
 'ironstar.anchor.set': '%s, %s blocks around, %s FE a tick', 'ironstar.anchor.off': '%s, %s blocks around. It needs %s FE a tick to work', **{f'ironstar.anchor.weight.{k}': t for k, t in enumerate(('Normal weight', 'Floating', 'Light, as in the Belt', 'Heavy', 'Twice as heavy'))},
 'ironstar.pump.on': 'The room is closed: %s blocks of air', 'ironstar.pump.open': 'The room is not closed, or it is bigger than %s blocks. Look for an open door or a gap', 'ironstar.pump.off': 'No power. It needs %s FE a tick', 'ironstar.pump.leak': 'Air is getting out! Shut the door',
 'ironstar.deep.groans': 'Your suit groans. It is too deep for it here', 'ironstar.deep.cracks': 'Your visor cracks! Go up', 'ironstar.bell.quiet': 'It is only a bell now. Give it some time', 'ironstar.bell.nothing': 'The sound goes out over the lake. Nothing answers',
 'ironstar.archive.shelf.1': '"On what lies at the bottom." The book is too heavy to lift, so you read it where it lies.', 'ironstar.archive.shelf.2': '"On things as they are." An ordinary book, of ordinary weight.', 'ironstar.archive.shelf.3': '"On dust, and what it wants." The pages turn when you breathe.', 'ironstar.archive.shelf.4': '"On falling the other way." You read it upside down, or it reads you.',
 'ironstar.archive.right': 'The shelf lights up', 'ironstar.archive.wrong': 'The shelves go dark. That was not the next one', 'ironstar.archive.open': 'Somewhere below, a floor lets go', 'ironstar.hollow.hello': 'A ruin of the Hollow. The blue door leads back to the arena, the purple one onward', 'ironstar.hollow.caught': 'The Hollow sets you down where you came in', 'ironstar.hollow.nowhere': 'This door leads nowhere yet',
 **{f'structure.ironstar.{n}': t for n, t in dict(broken_ring='The Broken Ring', first_eater='The First Eater', last_street='The Last Street', crushed_camp='The Crushed Camp', long_stair='The Long Stair', bell_house='The Bell House', mirrored_court='The Mirrored Court', archive='The Archive Without a Floor').items()},
 'ironstar.found.gravity_core': 'On the floor of the hub in a Broken Ring, a ruined station adrift in the Sundered Belt.', 'ironstar.found.pressure_core': 'In the box of the one hut that still stands in a Crushed Camp, in the Broken Halls of the Deep Fault.', 'ironstar.found.loose_hushstone': 'The thin, cracked steps of the Long Stair in the Deep Fault.'})
