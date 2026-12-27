"""Writes the data, texts and guide pages of Stellar Mobs into src/main/resources. Run in this folder: python gen.py
The models and pictures of the creatures are drawn in design/belt_mobs.js and saved into assets/stellarmobs/creature by design/serve.py; this script leaves those alone."""
import json, os, shutil
import guide
ID = 'stellarmobs'; R = 'src/main/resources/'; A = R + f'assets/{ID}/'; D = R + 'data/'; L = {}
for d in (A + 'models', A + 'lang', A + 'textures', D): shutil.rmtree(d, ignore_errors=True)
def js(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w', encoding='utf-8', newline='\n').write(json.dumps(o, indent=1) + '\n')
MOBS = {'drift_whale': 'Drift Whale', 'breather': 'Breather', 'lumen_moth': 'Lumen Moth', 'rift_stalker': 'Rift Stalker', 'leech_mite': 'Leech Mite'}
for m, n in MOBS.items(): js(A + f'models/item/{m}_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'}); L[f'item.{ID}.{m}_spawn_egg'] = f'{n} Spawn Egg'; L[f'entity.{ID}.{m}'] = n

# ---- who lives where: the same in all five lands of the Belt. How many and how often is up to mob/Spawns.java
S = lambda m, w, a, z: {'type': f'{ID}:{m}', 'weight': w, 'minCount': a, 'maxCount': z}
js(D + f'{ID}/tags/worldgen/biome/belt.json', {'values': ['ironstar:' + b for b in ('shattered_belt', 'lost_meadow', 'lost_depths', 'lost_nether', 'lost_end')]})
js(D + f'{ID}/neoforge/biome_modifier/belt.json', {'type': 'neoforge:add_spawns', 'biomes': f'#{ID}:belt', 'spawners': [S('drift_whale', 4, 1, 1), S('breather', 8, 1, 1), S('lumen_moth', 14, 3, 5), S('rift_stalker', 5, 1, 1), S('leech_mite', 8, 3, 4)]})
js(D + f'{ID}/tags/item/whale_food.json', {'values': ['ironstar:star_dust', {'id': 'starwrought:stardust', 'required': False}]})
js(D + 'minecraft/tags/entity_type/fall_damage_immune.json', {'values': [f'{ID}:{m}' for m in ('drift_whale', 'breather', 'lumen_moth')]})

# ---- what they drop
def pool(i, a, z, chance=None, killed=False):
    f = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': z}}, {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]
    c = ([{'condition': 'minecraft:killed_by_player'}] if killed else []) + ([{'condition': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': chance, 'enchanted_chance': {'type': 'minecraft:linear', 'base': chance + .03, 'per_level_above_first': .03}}] if chance else [])
    return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': i, 'functions': f}], **({'conditions': c} if c else {})}
SHARD = 'ironstar:star_shard'
for m, pools in {'drift_whale': [pool(SHARD, 1, 3)], 'breather': [pool('minecraft:prismarine_crystals', 0, 2)], 'lumen_moth': [pool('minecraft:glowstone_dust', 0, 1)], 'rift_stalker': [pool(SHARD, 1, 2, killed=True), pool('minecraft:ender_pearl', 1, 1, .4, True)], 'leech_mite': [pool('minecraft:redstone', 0, 2), pool('ironstar:raw_beltium', 1, 1, .2, True)]}.items():
    js(D + f'{ID}/loot_table/entities/{m}.json', {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'{ID}:entities/{m}'})

# ---- advancements, in the tree of IronStar. The code gives them, see StellarMobs.award
for n, up, icon, title, text, frame in [('whale', 'star', 'ironstar:star_dust', 'Slow Boat', 'Feed a Drift Whale Shard Dust three times and ride it', 'goal'), ('breather', 'belt', f'{ID}:breather_spawn_egg', 'Borrowed Breath', 'Let a Breather fill the oxygen of your suit', 'task'), ('stalker', 'belt', f'{ID}:rift_stalker_spawn_egg', 'Eyes Front', 'Kill a Rift Stalker', 'task')]:
    k = f'advancement.{ID}.{n}'; L[k] = title; L[k + '.text'] = text; js(D + f'{ID}/advancement/{n}.json', {'display': {'icon': {'id': icon}, 'title': {'translate': k}, 'description': {'translate': k + '.text'}, 'frame': frame}, 'criteria': {'opened': {'trigger': 'minecraft:impossible'}}, 'parent': f'ironstar:{up}'})
L.update({f'itemGroup.{ID}': 'Stellar Mobs', f'{ID}.whale.wild': 'It is shy. Feed it Shard Dust', f'{ID}.whale.more': 'It likes that. %s more', f'{ID}.whale.tame': 'It trusts you. Use an empty hand to ride: it goes where you look'})
os.makedirs(D + f'{ID}/structure', exist_ok=True); shutil.copy('dev/arena.nbt', D + f'{ID}/structure/arena.nbt')
guide.build(A, L); js(A + 'lang/en_us.json', dict(sorted(L.items())))
for m in ('whale', 'breather', 'moth', 'stalker', 'mite'): assert all(os.path.exists(A + f'creature/{m}{e}') for e in ('.json', '.png', '_glow.png')), m
print(len(MOBS), 'creatures,', len(L), 'texts')
