"""Stage 9 of gen.py, the Deep Fault: the world under a well that went too deep, the way down, Umbrite and what is made of it. Run inside gen.py right after stage8.py."""
METALS += ['umbrite']; STONES3 += [('faultrock', 'faultrock', 'Faultrock')]
PAL.update(faultrock=[(10, 13, 17), (24, 30, 36), (43, 51, 58), (66, 77, 84), (102, 116, 122)], umbrite=[(10, 5, 22), (32, 16, 62), (70, 38, 124), (134, 88, 206), (216, 188, 255)])
FLAT9 = ['raw_umbrite', 'deep_upgrade']; OURS9 = ['well_hatch', 'descent_capsule', 'deep_dock', 'fault_vein', 'fault_rubble', 'umbrite_ore', 'lake_light']
s8_textures, s8_models, s8_recipes, s8_tags2, s8_world = textures, models, recipes, tags2, world

def textures():
    s8_textures(); d = np.hypot(X - 7.5, Y - 7.5); e = np.minimum(np.minimum(X, 15 - X), np.minimum(Y, 15 - Y))
    v = .32 + (noise(16, 3, 'fr1') - .5) * .34 + (noise(16, 7, 'fr2') - .5) * .22 + grain('fr', .09); f = np.abs(noise(16, 3, 'fr3') - .5) < .04; v[f] -= .22; v[np.roll(f, 1, 0) & ~f] += .12; rock = v; stones('faultrock', 'faultrock', 'faultrock', v, smooth(v))
    # a crack with Faultlight in it, bright in the middle and dim at its rim
    a = solid('faultrock', rock); c = np.abs(noise(16, 3, 'fv1') - .5) + .35 * np.abs(noise(16, 6, 'fv2') - .5); q = c < .15; a[q, :3] = a[q, :3] * .45 + np.array(PAL['faultlight'][0]) * .55; q = c < .1; a[q, :3] = ramp('faultlight', .95 - c * 5)[q]; btex('fault_vein', a)
    v = rock.copy(); r = rng('rub')
    for _ in range(9):
        x, y, s = r.randint(16), r.randint(16), r.randint(2, 4)
        for i in range(-s, s + 1):
            for j in range(-s, s + 1):
                if i * i + j * j <= s * s: v[(y + j) % 16, (x + i) % 16] = .34 + r.rand() * .05 + (.2 if j < -s * .4 else -.2 if j > s * .5 else 0)
    btex('fault_rubble', solid('faultrock', v + grain('rub2', .08)))
    a = solid('faultrock', rock); r = rng('ore9')
    for x, y in ((3, 3), (11, 2), (7, 8), (2, 12), (12, 11), (14, 6)):
        for i, j, w in ((0, 0, .95), (1, 0, .7), (0, 1, .65), (-1, 0, .55), (0, -1, .75), (1, 1, .4), (-1, 1, .35)): a[(y + j) % 16, (x + i) % 16, :3] = ramp('umbrite', np.clip(w + r.rand() * .1, 0, 1))
    btex('umbrite_ore', a)
    a = solid('paint_dark', pl5('', 'wh', .5)); q = (e == 0) | (e == 1); a[q, :3] = np.where((((X + Y) // 3) % 2)[..., None] > 0, ramp('paint_yellow', .7), ramp('paint_dark', .2))[q]; q = (d < 5.4) & (d > 3.9); a[q, :3] = ramp('paint_steel', .75 - Y * .02)[q]; q = d <= 3.9; a[q, :3] = ramp('faultlight', 1 - d * .12)[q]; q = ((np.abs(X - 7.5) < 1) | (np.abs(Y - 7.5) < 1)) & (d < 5.4); a[q, :3] = ramp('paint_steel', .5); btex('well_hatch', a)
    a = np.zeros((16, 16, 4)); a[..., 3] = 255; a[..., :3] = ramp('faultlight', .9 - np.abs(X - 7.5) * .07 - Y * .015); a[:, (0, 15), :3] = ramp('paint_dark', .3); a[(0, 15), :, :3] = ramp('paint_dark', .3); btex('capsule_window', a)
    P, n = Pic, (lambda k: (noise(16, 4, k) - .5) * .25)
    itex('raw_umbrite', P().add(poly((2, 9), (5, 3), (10, 2), (14, 6), (13, 12), (7, 14), (3, 13)), 'faultrock', .45 + n('ru')).add(disc(6, 7, 2.6), 'umbrite', .75, .1).add(disc(10.5, 10, 2.1), 'umbrite', .6, .1).px([(5, 6), (6, 6), (10, 9), (11, 5)], PAL['umbrite'][4]).a)
    itex('deep_upgrade', P().add(poly((2, 1), (14, 1), (14, 15), (2, 15)), 'faultrock', .75 + n('dup')).add(poly((4, 4), (12, 4), (12, 12), (4, 12)), 'tar', .25).add(poly((5, 5), (11, 5), (8, 11.5)), 'faultlight', .85, .1).px([(7, 5), (8, 6), (7, 7)], PAL['faultlight'][4]).px([(3, 2), (12, 2), (3, 13), (12, 13)], PAL['umbrite'][3]).a)

def models():
    s8_models(); title = lambda i: i.replace('_', ' ').title()
    for i in FLAT9: imodel(i, {'parent': 'minecraft:item/generated', 'textures': {'layer0': rl(i, 'item')}}); NAME[i] = title(i)
    for b in OURS9: NAME[b] = title(b); TOOL[b] = 'pickaxe'
    TOOL['fault_rubble'] = 'shovel'; NAME['lake_light'] = 'Lake of Light'; NAME['deep_dock'] = 'Descent Capsule'; [TOOL.pop(k) for k in ('well_hatch', 'deep_dock', 'lake_light')]
    for b in ('well_hatch', 'deep_dock', 'lake_light'): DROP[b] = None
    for b in ('fault_vein', 'fault_rubble', 'umbrite_ore'): cube(b)
    state('umbrite_ore', {'variants': {'seen=true': {'model': rl('umbrite_ore')}, 'seen=false': {'model': rl('faultrock')}}})
    model('lake_light', {'parent': 'minecraft:block/cube_all', 'textures': {'all': rl('faultlight_still')}}); state('lake_light', {'variants': {'': {'model': rl('lake_light')}}})
    model('well_hatch', {'parent': 'minecraft:block/cube_top', 'textures': {'top': rl('well_hatch'), 'side': rl('pad_concrete')}}); state('well_hatch', {'variants': {'': {'model': rl('well_hatch')}}})
    T9 = {'h': rl('white_hull'), 'q': rl('dark_hull'), 'O': rl('orange_hull'), 'W': rl('capsule_window'), 'r': rl('red_truss')}
    hull = [el([1, 0, 1], [15, 3, 15], 'q'), el([1.5, 3, 1.5], [14.5, 4, 14.5], 'O'), el([2, 4, 2], [14, 20, 14], 'h'), *(el([x, 4, z], [x + 2, 20, z + 2], 'O') for x in (1.5, 12.5) for z in (1.5, 12.5)), el([4, 7, 1.7], [12, 17, 2], 'W', 'north'), el([4, 7, 14], [12, 17, 14.3], 'W', 'south'), el([1.7, 7, 4], [2, 17, 12], 'W', 'west'), el([14, 7, 4], [14.3, 17, 12], 'W', 'east'), el([1.5, 20, 1.5], [14.5, 21, 14.5], 'O'), el([3, 21, 3], [13, 23, 13], 'h'), el([5.5, 23, 5.5], [10.5, 25, 10.5], 'q'), el([7, 25, 7], [9, 32, 9], 'q')]
    show = {**SHOW, 'gui': {'rotation': [30, 225, 0], 'translation': [0, -3, 0], 'scale': [.45] * 3}}
    for b in ('descent_capsule', 'deep_dock'): boxes(b, hull, tex=T9, display=show); state(b, {'variants': {k: {'model': rl(b)} for k in (('lit=true', 'lit=false') if b == 'deep_dock' else ('',))}})
    imodel('descent_capsule', {'parent': rl('descent_capsule')})
OUT3['Umbrite'] = 'umbrite_ingot'

def recipes():
    s8_recipes(); W = {**WHAT, 'Umbrite': {'tag': 'c:ingots/umbrite'}}; B = lambda n, *ins, name=None, more=None, cond=None: rec(f'bench/{name or n}', {**({'neoforge:conditions': cond} if cond else {}), 'type': f'{ID}:bench', 'time': 1, 'in': [{**(W.get(i) or I(i)), 'count': q} for i, q in ins], 'result': {**out(n), **(more or {})}})
    B('descent_capsule', ('Faultsteel', 8), ('fault_processor', 1), ('nebula_glass', 4), ('lithium_cell', 2))
    rec('crusher/raw_umbrite_dust', {'type': f'{ID}:crusher', 'time': 16, 'in': [{**Tg('c:raw_materials/umbrite'), 'count': 1}], 'result': out('umbrite_dust', 2)})
    for t, cook in (('smelting', 200), ('blasting', 100)): rec(f'{t}/umbrite_ingot_raw', {'type': f'minecraft:{t}', 'category': 'misc', 'ingredient': Tg('c:raw_materials/umbrite'), 'result': {'id': f'{ID}:umbrite_ingot'}, 'experience': 1, 'cookingtime': cook})
    # the same piece again, with everything that was in it, covered in Umbrite
    for t in ('goliath_fault', 'goliath_omni'):
        for p, c in zip(PART8, (3, 6, 5, 3)): B(f'{t}_{p}', (f'{t}_{p}', 1), ('umbrite_plate', c), name=f'plated_{t}_{p}', more={'components': {f'{ID}:suit_umbrite': True}})
    # the heart of the Undermaw is the way to it; without Stellar Mobs there is no Undermaw
    B('deep_upgrade', ('Umbrite', 8), ('fault_shard', 8), ('fault_processor', 1), ('minecraft:nether_star', 1), name='deep_upgrade_alone', cond=[{'type': 'neoforge:not', 'value': {'type': 'neoforge:mod_loaded', 'modid': 'stellarmobs'}}])

def tags2():
    s8_tags2(); t = 'faultrock'; both('minecraft:stairs', t + '_stairs'); both('minecraft:slabs', t + '_slab'); both('minecraft:walls', t + '_wall'); tag('item', 'c:raw_materials/umbrite', 'raw_umbrite'); tag('item', 'c:raw_materials', '#c:raw_materials/umbrite'); both('c:ores/umbrite', 'umbrite_ore'); both('c:ores', '#c:ores/umbrite')
    tag('block', 'minecraft:needs_diamond_tool', 'umbrite_ore'); tag('block', f'{ID}:deep_ground', 'faultrock', 'fault_vein', 'fault_rubble', 'umbrite_ore', 'lake_light', 'minecraft:bedrock'); tag('block', f'{ID}:torch_cuts', 'descent_capsule')
    for b in ('well_hatch', 'deep_dock', 'descent_capsule', 'lake_light'): tag('block', 'minecraft:dragon_immune', b); tag('block', 'minecraft:wither_immune', b); tag('block', f'{ID}:melt_lance_spares', b); tag('block', 'c:relocation_not_supported', b)

HALLS, NARROWS, LAKE = 'broken_halls', 'narrows', 'lake_of_light'
def world():
    s8_world(); WG = D + f'{ID}/worldgen/'; bl = lambda n: {'Name': n if ':' in n else f'{ID}:{n}'}
    js(D + f'{ID}/damage_type/deep_weight.json', {'message_id': 'ironstar.deep_weight', 'exhaustion': .1, 'scaling': 'never'}); f = D + 'minecraft/tags/damage_type/bypasses_armor.json'; o = json.load(open(f)); o['values'].append(f'{ID}:deep_weight'); js(f, o)
    def nz(n, o, am): js(WG + f'noise/{n}.json', {'firstOctave': o, 'amplitudes': am})
    for n, o, am in (('deep_hall', -8, [1, .7, .5]), ('deep_floor', -6, [1, .7, .4]), ('deep_roof', -5, [1, .6, .4]), ('deep_pillar', -5, [1, .5]), ('deep_crack', -8, [1, .6, .3]), ('deep_crack_two', -7, [1, .5, .3]), ('deep_depth', -7, [1, .4]), ('deep_shaft', -6, [1, .3]), ('deep_rough', -5, [1, .7, .5]), ('deep_shelf', -5, [1, .5]), ('deep_lake', -8, [1, .6]), ('deep_seam', -6, [1, .5, .3])): nz(n, o, am)
    op = lambda t: lambda a, b: {'type': 'minecraft:' + t, 'argument1': a, 'argument2': b}; add, mul, low, high = map(op, ('add', 'mul', 'min', 'max')); ab = lambda a: {'type': 'minecraft:abs', 'argument': a}
    N = lambda n, s=1: {'type': 'minecraft:flat_cache', 'argument': {'type': 'minecraft:noise', 'noise': f'{ID}:{n}', 'xz_scale': s, 'y_scale': 0}}; N3 = lambda n, a, b: {'type': 'minecraft:noise', 'noise': f'{ID}:{n}', 'xz_scale': a, 'y_scale': b}
    y = {'type': 'minecraft:y_clamped_gradient', 'from_y': 0, 'to_y': 256, 'from_value': 0, 'to_value': 256}; under = lambda t: add(t, mul(-1, y)); over = lambda b: add(y, mul(-1, b))
    def all_(*a):
        r = a[0]
        for q in a[1:]: r = low(r, q)
        return r
    # how open each place is, in blocks: three layers that lie on top of each other, joined by cracks and shafts
    halls = all_(under(add(213, mul(15, N('deep_roof')))), over(add(153, mul(9, N('deep_floor')))), mul(70, add(N('deep_hall'), .12)), mul(34, add(.42, mul(-1, N('deep_pillar')))), mul(26, add(.5, mul(-1, N3('deep_shelf', 1, 2.6)))))
    ledge = mul(4, N3('deep_rough', 1, 1.6)); crack = lambda n, w, k: mul(k, add(w, mul(-1, ab(N(n)))))
    cracks = all_(add(high(crack('deep_crack', .055, 90), crack('deep_crack_two', .06, 60)), ledge), under(166), over(add(58, mul(46, N('deep_depth'))))); shafts = all_(add(mul(26, add(N('deep_shaft'), -.45)), ledge), under(168), over(36))
    lake = all_(under(add(50, mul(8, N('deep_roof', .7)))), over(add(15, mul(13, N('deep_floor', .8)))), mul(60, add(N('deep_lake'), .75)), mul(30, add(.75, mul(-1, N('deep_pillar', .7)))))
    air = high(high(halls, cracks), high(shafts, lake)); rock = mul(-.05, add(air, mul(1.6, N3('deep_rough', 2.4, 2.4)))); rock = high(rock, high(mul(.05, add(8, mul(-1, y))), mul(.05, add(y, -244)))); final = {'type': 'minecraft:interpolated', 'argument': {'type': 'minecraft:clamp', 'input': rock, 'min': -1, 'max': 1}}
    zero = {k: 0 for k in 'barrier continents erosion fluid_level_floodedness fluid_level_spread lava ridges temperature vegetation vein_gap vein_ridged vein_toggle'.split()}
    seam = lambda w: {'type': 'minecraft:noise_threshold', 'noise': f'{ID}:deep_seam', 'min_threshold': -w, 'max_threshold': w}; block = lambda n: {'type': 'minecraft:block', 'result_state': bl(n)}; when = lambda c, t: {'type': 'minecraft:condition', 'if_true': c, 'then_run': t}; near = lambda s: {'type': 'minecraft:stone_depth', 'offset': 0, 'surface_type': s, 'add_surface_depth': False, 'secondary_depth_range': 0}
    bed = lambda n, a, z: {'type': 'minecraft:vertical_gradient', 'random_name': f'{ID}:{n}', 'true_at_and_below': a, 'false_at_and_above': z}
    js(WG + 'noise_settings/deep_fault.json', {'aquifers_enabled': False, 'default_block': bl('faultrock'), 'default_fluid': bl('lake_light'), 'disable_mob_generation': True, 'legacy_random_source': False, 'ore_veins_enabled': False, 'sea_level': 26, 'spawn_target': [], 'noise': {'height': 256, 'min_y': 0, 'size_horizontal': 1, 'size_vertical': 1},
        'noise_router': {**zero, 'depth': {'type': 'minecraft:y_clamped_gradient', 'from_y': 0, 'to_y': 256, 'from_value': -1, 'to_value': 1}, 'initial_density_without_jaggedness': rock, 'final_density': final},
        'surface_rule': {'type': 'minecraft:sequence', 'sequence': [when(bed('deep_bottom', {'above_bottom': 0}, {'above_bottom': 4}), block('minecraft:bedrock')), when({'type': 'minecraft:not', 'invert': bed('deep_top', {'below_top': 4}, {'below_top': 0})}, block('minecraft:bedrock')), when(near('floor'), when(seam(.022), block('fault_vein'))), when(near('ceiling'), when(seam(.014), block('fault_vein')))]}})
    js(D + f'{ID}/dimension_type/deep_fault.json', {'ambient_light': 0.11, 'bed_works': False, 'coordinate_scale': 1.0, 'effects': f'{ID}:deep_fault', 'fixed_time': 18000, 'has_ceiling': True, 'has_raids': False, 'has_skylight': False, 'height': 256, 'infiniburn': '#minecraft:infiniburn_overworld', 'logical_height': 256, 'min_y': 0, 'monster_spawn_block_light_limit': 0, 'monster_spawn_light_level': 0, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'ultrawarm': False})
    at = lambda a, z: {**{k: 0 for k in 'temperature humidity continentalness erosion weirdness offset'.split()}, 'depth': [round(a / 128 - 1, 3), round(z / 128 - 1, 3)]}
    js(D + f'{ID}/dimension/deep_fault.json', {'type': f'{ID}:deep_fault', 'generator': {'type': 'minecraft:noise', 'settings': f'{ID}:deep_fault', 'biome_source': {'type': 'minecraft:multi_noise', 'biomes': [{'biome': f'{ID}:{b}', 'parameters': at(a, z)} for b, a, z in ((LAKE, 0, 62), (NARROWS, 62, 140), (HALLS, 140, 256))]}}})
    TEST = {'predicate_type': 'minecraft:block_match', 'block': f'{ID}:faultrock'}
    def ore(n, b, size, count, a, z, bare=0): js(WG + f'configured_feature/{n}.json', {'type': 'minecraft:ore', 'config': {'size': size, 'discard_chance_on_air_exposure': bare, 'targets': [{'target': TEST, 'state': bl(b)}]}}); js(WG + f'placed_feature/{n}.json', {'feature': f'{ID}:{n}', 'placement': [{'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'}, {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': a}, 'max_inclusive': {'absolute': z}}}, {'type': 'minecraft:biome'}]}); return f'{ID}:{n}'
    vein = ore('fault_veins', 'fault_vein', 12, 26, 10, 236); poor = ore('umbrite_halls', 'umbrite_ore', 5, 10, 140, 228); rich = ore('umbrite_narrows', 'umbrite_ore', 9, 22, 62, 140); some = ore('umbrite_lake', 'umbrite_ore', 9, 10, 8, 62)
    for b, ores, fog, ash in ((HALLS, [vein, poor], 0x0B1613, .006), (NARROWS, [vein, rich], 0x060B0C, .002), (LAKE, [vein, some], 0x1E5A3E, .012)):
        steps = [[] for _ in range(11)]; steps[6] = ores; js(WG + f'biome/{b}.json', {'carvers': {}, 'downfall': 0, 'temperature': .5, 'has_precipitation': False, 'features': steps, 'spawn_costs': {}, 'spawners': {}, 'effects': {'fog_color': fog, 'sky_color': 0, 'water_color': 0x2C7A5A, 'water_fog_color': fog, 'particle': {'options': {'type': 'minecraft:ash' if b != LAKE else 'minecraft:glow'}, 'probability': ash}, 'ambient_sound': 'minecraft:ambient.basalt_deltas.loop' if b == HALLS else 'minecraft:ambient.soul_sand_valley.loop' if b == NARROWS else 'minecraft:ambient.warped_forest.loop', 'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 3000, 'block_search_extent': 8, 'offset': 2}}})
    js(D + f'{ID}/tags/worldgen/biome/deep_fault.json', {'values': [f'{ID}:{b}' for b in (HALLS, NARROWS, LAKE)]})
    js(D + f'{ID}/loot_table/blocks/umbrite_ore.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:alternatives', 'children': [{'type': 'minecraft:item', 'name': f'{ID}:umbrite_ore', 'conditions': [SILK]}, {'type': 'minecraft:item', 'name': f'{ID}:raw_umbrite', 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 2}}, {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'}, {'function': 'minecraft:explosion_decay'}]}]}]}], 'random_sequence': f'{ID}:blocks/umbrite_ore'})

ADV2 += [('too_deep', 'surge', 'perforator', 'We Dug Too Deep', 'Tell a Faultbreaker to dig deeper, and live with what comes up', []), ('capsule', 'too_deep', 'descent_capsule', 'The Way Down', 'Make a Descent Capsule', ['descent_capsule']), ('deep_fault', 'capsule', 'faultrock', 'Under Everything', 'Ride a Descent Capsule into the Deep Fault', []), ('umbrite', 'deep_fault', 'raw_umbrite', 'Only in the Light', 'Find Umbrite in the Deep Fault', ['raw_umbrite']),
 ('lake_of_light', 'umbrite', 'faultlight_bucket', 'Lake of Light', 'Reach the bottom of the Deep Fault', []), ('deep_upgrade', 'lake_of_light', 'deep_upgrade', 'Pressure from Below', 'Make a Deep Upgrade for the Faultbreaker', ['deep_upgrade'])]
GOALS |= {'too_deep', 'deep_fault', 'lake_of_light'}; BYCODE |= {'too_deep', 'deep_fault', 'lake_of_light'}
TIP2.update({'raw_umbrite': 'Ore of the Deep Fault. It drinks light', 'umbrite_ore': 'Looks like plain Faultrock until a headlamp shines on it', 'umbrite_plate': 'On the Parts Bench it covers a Faultsteel or Black Hole piece of the Goliath Suit: 5% less damage each, and with all four monsters see you only from half as far', 'descent_capsule': 'Goes on a Well Hatch and takes everyone beside it down to the Deep Fault. 1,000 mB of Fault Fuel each time, the way up is free. Needs the whole Goliath Suit, Beltium or better', 'deep_upgrade': 'Only for a Faultbreaker. Its surges last twice as long. One is enough', 'fault_vein': 'A crack full of light', 'fault_rubble': 'What the rock of the Narrows closes its cracks with. Easy to dig'})
L9 = {'ironstar.faultbreaker.no.hatch': 'The way down to the Deep Fault is here. Build it beside the hatch, not on top'}
D9 = lambda **k: {f'ironstar.deep.{a.replace("__", ".")}': t for a, t in k.items()}
TEXT2.update({**L9, **D9(dig='Dig deeper', dig__tip='Three surges have cracked the rock. One push more and the well breaks through to whatever is below. Only once, only if you want it, and the Faultbreaker works on as before. Something may come up', sure='Sure?', sure__tip='Click again to break through. Have your suit on and your weapon ready', quake='The rock is breaking', start='The rock under the well is giving way. We are digging too deep',
  open='Something down there is awake. The well now leads to the Deep Fault. When the Faultbreaker is taken apart, a hatch stays here and the machine can stand somewhere else', hatch__left='A hatch stays where the well was. A Descent Capsule goes on top of it', hatch='It leads to the Deep Fault. A Descent Capsule goes on top of it', fuel='Fault Fuel for %s trips', no_fuel='The capsule needs 1,000 mB of Fault Fuel for a trip', suit='The weight down there crushes anyone without a whole, charged Goliath Suit, Beltium or better',
  hello='The Deep Fault. No air and no light down here. Use the capsule to go back up', shift='The rock is shifting', heavy='The weight crushes you! You need a whole Goliath Suit, Beltium or better', heavy__low='Too deep for this suit! Below the Broken Halls you need Faultsteel or better', no_air='No air down here'),
 'ironstar.suit.plated': 'Umbrite plating: 5% less damage', 'death.attack.ironstar.deep_weight': '%1$s was crushed by the weight of the Deep Fault', 'death.attack.ironstar.deep_weight.player': '%1$s was crushed by the weight of the Deep Fault while fighting %2$s', 'biome.ironstar.broken_halls': 'Broken Halls', 'biome.ironstar.narrows': 'The Narrows', 'biome.ironstar.lake_of_light': 'Lake of Light',
 'ironstar.found.raw_umbrite': 'From Umbrite Ore in the Deep Fault. It looks like plain rock until your headlamp shines on it. There is more of it the deeper you go.', 'ironstar.found.umbrite_ore': 'In the walls of the Deep Fault, most of all in the Narrows. Only a headlamp shows it.', 'ironstar.found.faultrock': 'What all of the Deep Fault is made of.', 'ironstar.found.fault_vein': 'Glowing seams in the rock of the Deep Fault.', 'ironstar.found.fault_rubble': 'Fills cracks in the Narrows whenever the rock shifts.'})
