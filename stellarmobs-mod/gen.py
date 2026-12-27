"""Writes the data, texts and guide pages of Stellar Mobs into src/main/resources. Run in this folder: python gen.py
The models and pictures of the creatures are drawn in design/belt_mobs.js and design/deep_mobs.js and saved into assets/stellarmobs/creature by design/serve.py; this script leaves those alone."""
import json, os, shutil
import numpy as np
from PIL import Image
import guide
ID = 'stellarmobs'; R = 'src/main/resources/'; A = R + f'assets/{ID}/'; D = R + 'data/'; L = {}
for d in (A + 'models', A + 'lang', A + 'textures', D): shutil.rmtree(d, ignore_errors=True)
def js(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w', encoding='utf-8', newline='\n').write(json.dumps(o, indent=1) + '\n')
MOBS = {'drift_whale': 'Drift Whale', 'breather': 'Breather', 'lumen_moth': 'Lumen Moth', 'rift_stalker': 'Rift Stalker', 'leech_mite': 'Leech Mite', 'delver': 'Delver', 'dripfang': 'Dripfang', 'rubble_brute': 'Rubble Brute', 'undermaw': 'The Undermaw'}
for m, n in MOBS.items(): js(A + f'models/item/{m}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'}); L[f'item.{ID}.{m}_spawn_egg'] = f'{n} Spawn Egg'; L[f'entity.{ID}.{m}'] = n

# ---- who lives where: the same in all five lands of the Belt. How many and how often is up to mob/Spawns.java
S = lambda m, w, a, z: {'type': f'{ID}:{m}', 'weight': w, 'minCount': a, 'maxCount': z}
js(D + f'{ID}/tags/worldgen/biome/belt.json', {'values': ['ironstar:' + b for b in ('shattered_belt', 'lost_meadow', 'lost_depths', 'lost_nether', 'lost_end')]})
js(D + f'{ID}/neoforge/biome_modifier/belt.json', {'type': 'neoforge:add_spawns', 'biomes': f'#{ID}:belt', 'spawners': [S('drift_whale', 4, 1, 1), S('breather', 8, 1, 1), S('lumen_moth', 14, 3, 5), S('rift_stalker', 5, 1, 1), S('leech_mite', 8, 3, 4)]})
# the Deep Fault: each layer has its own mix. The Undermaw comes by itself, see mob/Undermaw.java
for b, l in {'broken_halls': [S('delver', 10, 1, 2), S('dripfang', 10, 1, 2), S('rubble_brute', 4, 1, 1)], 'narrows': [S('delver', 12, 1, 3), S('dripfang', 16, 1, 3)], 'lake_of_light': [S('delver', 10, 1, 2), S('dripfang', 6, 1, 1), S('rubble_brute', 2, 1, 1)]}.items():
    js(D + f'{ID}/neoforge/biome_modifier/{b}.json', {'type': 'neoforge:add_spawns', 'biomes': f'ironstar:{b}', 'spawners': l})
js(D + f'{ID}/tags/item/whale_food.json', {'values': ['ironstar:star_dust', {'id': 'starwrought:stardust', 'required': False}]})
js(D + 'minecraft/tags/entity_type/fall_damage_immune.json', {'values': [f'{ID}:{m}' for m in ('drift_whale', 'breather', 'lumen_moth', 'dripfang', 'undermaw')]})

# ---- what they drop
def pool(i, a, z, chance=None, killed=False):
    f = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': z}}, {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]
    c = ([{'condition': 'minecraft:killed_by_player'}] if killed else []) + ([{'condition': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': chance, 'enchanted_chance': {'type': 'minecraft:linear', 'base': chance + .03, 'per_level_above_first': .03}}] if chance else [])
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': i, 'functions': f}], **({'conditions': c} if c else {})}
SHARD = 'ironstar:star_shard'
for m, pools in {'drift_whale': [pool(SHARD, 1, 3)], 'breather': [pool('minecraft:prismarine_crystals', 0, 2)], 'lumen_moth': [pool('minecraft:glowstone_dust', 0, 1)], 'rift_stalker': [pool(SHARD, 1, 2, killed=True), pool('minecraft:ender_pearl', 1, 1, .4, True)], 'leech_mite': [pool('minecraft:redstone', 0, 2), pool('ironstar:raw_beltium', 1, 1, .2, True)],
 'delver': [pool('minecraft:bone', 0, 2), pool('ironstar:raw_umbrite', 1, 1, .15, True)], 'dripfang': [pool('minecraft:pointed_dripstone', 1, 3), pool('ironstar:fault_shard', 1, 1, .12, True)], 'rubble_brute': [pool('ironstar:raw_umbrite', 3, 6, killed=True), pool('ironstar:fault_shard', 1, 2, .5, True)],
 'undermaw': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{ID}:undermaw_core'}]}, pool(f'{ID}:undermaw_tooth', 4, 6), pool('ironstar:raw_umbrite', 8, 14)]}.items():
    js(D + f'{ID}/loot_table/entities/{m}.json', {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'{ID}:entities/{m}'})

# ---- advancements, in the tree of IronStar. The code gives them, see StellarMobs.award
for n, up, icon, title, text, frame in [('whale', 'star', 'ironstar:star_dust', 'Slow Boat', 'Feed a Drift Whale Shard Dust three times and ride it', 'goal'), ('breather', 'belt', f'{ID}:breather_spawn_egg', 'Borrowed Breath', 'Let a Breather fill the oxygen of your suit', 'task'), ('stalker', 'belt', f'{ID}:rift_stalker_spawn_egg', 'Eyes Front', 'Kill a Rift Stalker', 'task'),
 ('dripfang', 'ironstar:deep_fault', f'{ID}:dripfang_spawn_egg', 'Look Up', 'Kill a Dripfang', 'task'), ('brute', 'ironstar:deep_fault', f'{ID}:rubble_brute_spawn_egg', 'Behind You', 'Kill a Rubble Brute. Its core is on its back', 'task'), ('undermaw', 'ironstar:lake_of_light', f'{ID}:undermaw_core', 'Back to Sleep', 'Kill the Undermaw', 'challenge')]:
    k = f'advancement.{ID}.{n}'; L[k] = title; L[k + '.text'] = text; js(D + f'{ID}/advancement/{n}.json', {'display': {'icon': {'id': icon}, 'title': {'translate': k}, 'description': {'translate': k + '.text'}, 'frame': frame}, 'criteria': {'opened': {'trigger': 'minecraft:impossible'}}, 'parent': up if ':' in up else f'ironstar:{up}'})
L.update({f'itemGroup.{ID}': 'Stellar Mobs', f'{ID}.whale.wild': 'It is shy. Feed it Shard Dust', f'{ID}.whale.more': 'It likes that. %s more', f'{ID}.whale.tame': 'It trusts you. Use an empty hand to ride: it goes where you look'})
k = f'advancement.{ID}.cleaver'; L.update({k: 'Made of Teeth', k + '.text': 'Make the Umbral Cleaver'}); js(D + f'{ID}/advancement/cleaver.json', {'display': {'icon': {'id': f'{ID}:umbral_cleaver'}, 'title': {'translate': k}, 'description': {'translate': k + '.text'}, 'frame': 'goal'}, 'criteria': {'has': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': f'{ID}:umbral_cleaver'}]}}}, 'parent': f'{ID}:undermaw'})

# ---- what is made of the Undermaw
ING = lambda i, n: {'item' if ':' in i and not i.startswith('#') else 'tag': i.lstrip('#'), 'count': n}
bench = lambda n, out, *ins: js(D + f'{ID}/recipe/{n}.json', {'type': 'ironstar:bench', 'time': 1, 'in': [ING(i, c) for i, c in ins], 'result': {'id': out, 'count': 1}})
bench('deep_upgrade', 'ironstar:deep_upgrade', (f'{ID}:undermaw_core', 1), ('#c:ingots/umbrite', 8), ('ironstar:fault_processor', 1)); bench('umbral_cleaver', f'{ID}:umbral_cleaver', (f'{ID}:undermaw_tooth', 4), ('#c:ingots/umbrite', 12), ('#c:rods/faultsteel', 2))
KEY = {'u': '#201038', 'v': '#46267c', 'w': '#8658ce', 'x': '#d8bcff', 'k': '#14101a', 's': '#3e9470', 'S': '#84d4a4', 't': '#cfc5a6', 'T': '#f3ecd4', 'd': '#8f866c', 'g': '#28ac64', 'G': '#68ec96', 'L': '#d8ffe2', 'r': '#5a2428', 'R': '#8c3a3f'}
def pic(n, rows, held=False):
    a = np.zeros((16, 16, 4), np.uint8); assert len(rows) == 16, n
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c in KEY: a[y, x] = (*bytes.fromhex(KEY[c][1:]), 255)
    p = A + f'textures/item/{n}.png'; os.makedirs(os.path.dirname(p), exist_ok=True); Image.fromarray(a).save(p); js(A + f'models/item/{n}.json', {'parent': 'minecraft:item/handheld' if held else 'minecraft:item/generated', 'textures': {'layer0': f'{ID}:item/{n}'}})
pic('undermaw_tooth', ['................', '...........TT...', '..........TTt...', '.........TTtt...', '........TTtt....', '.......TTttd....', '......TTttd.....', '.....TTtttd.....', '....TTtttd......', '...TTttttd......', '..rTttttd.......', '..rRttttd.......', '..RRRttd........', '...rRRr.........', '....rr..........', '................'])
pic('undermaw_core', ['................', '.....rRRRr......', '...rRRkkRRRr....', '..rRkgggGkRRr...', '..RkgGGGGGkRR...', '.rRgGGLLLGGkRr..', '.RkgGLLLLLGgRR..', '.RkgGLLLLLGgkR..', '.RkgGLLLLLGgkR..', '.RRgGGLLLGGgRR..', '.rRkgGGGGGgkRr..', '..RRkgGGGgkRR...', '..rRRkkgkkRRr...', '...rRRRRRRRr....', '.....rrRrr......', '................'])
pic('umbral_cleaver', ['..........TwwT..', '........Twwxxw..', '.......twwxxwvT.', '......TwwxxwvvT.', '.....twwxxwvvu..', '....TwwxxwvvuT..', '....twxxwvvut...', '....vwxwvvuT....', '....uvwvvut.....', '.....uvvuT......', '....sSuu........', '...sSs..........', '..kSs...........', '.kSs............', '.Sk.............', '................'], True)
L.update({f'item.{ID}.undermaw_core': 'Undermaw Core', f'item.{ID}.undermaw_tooth': 'Undermaw Tooth', f'item.{ID}.umbral_cleaver': 'Umbral Cleaver', f'item.{ID}.umbral_cleaver.tip': 'Hits half as hard again where it is dark', f'{ID}.maw.wakes': 'Something moves under the light'})
os.makedirs(D + f'{ID}/structure', exist_ok=True); shutil.copy('dev/arena.nbt', D + f'{ID}/structure/arena.nbt')
guide.build(A, L); js(A + 'lang/en_us.json', dict(sorted(L.items())))
for m in ('whale', 'breather', 'moth', 'stalker', 'mite', 'delver', 'dripfang', 'brute', 'maw'): assert all(os.path.exists(A + f'creature/{m}{e}') for e in ('.json', '.png', '_glow.png')), m
print(len(MOBS), 'creatures,', len(L), 'texts')
