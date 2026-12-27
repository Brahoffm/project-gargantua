"""Stage 9 of gen.py, what lives in the Shattered Belt, run inside it right after stage8.py. The models and pictures come out of design/belt_mobs.js into gear/."""
s8_models, s8_tags2, s8_world = models, tags2, world
MOBS9 = {'drift_whale': 'Drift Whale', 'breather': 'Breather', 'lumen_moth': 'Lumen Moth', 'rift_stalker': 'Rift Stalker', 'leech_mite': 'Leech Mite'}
def models():
    s8_models()
    for m, n in MOBS9.items(): imodel(f'{m}_spawn_egg', {'parent': 'minecraft:item/template_spawn_egg'}); NAME[f'{m}_spawn_egg'] = f'{n} Spawn Egg'
def world():
    s8_world()
    # who lives where: the same in all five lands of the Belt. How many and how often is up to mob/Spawns.java
    S = lambda m, w, a, z: {'type': f'{ID}:{m}', 'weight': w, 'minCount': a, 'maxCount': z}
    for b in ('shattered_belt', 'lost_meadow', 'lost_depths', 'lost_nether', 'lost_end'):
        p = D + f'{ID}/worldgen/biome/{b}.json'; o = json.load(open(p, encoding='utf-8')); assert not o['spawners'], b
        o['spawners'] = {'ambient': [S('drift_whale', 4, 1, 1), S('breather', 8, 1, 1), S('lumen_moth', 14, 3, 5)], 'monster': [S('rift_stalker', 5, 1, 1), S('leech_mite', 8, 3, 4)]}; js(p, o)
def tags2():
    s8_tags2()
    tag('item', f'{ID}:whale_food', 'star_dust'); js(D + f'{ID}/tags/item/whale_food.json', {'values': [f'{ID}:star_dust', {'id': 'starwrought:stardust', 'required': False}]})
    js(D + 'minecraft/tags/entity_type/fall_damage_immune.json', {'values': [f'{ID}:{m}' for m in ('drift_whale', 'breather', 'lumen_moth')]})
    def pool(i, a, z, chance=None, killed=False):
        f = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': a, 'max': z}}, {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]
        c = ([{'condition': 'minecraft:killed_by_player'}] if killed else []) + ([{'condition': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting', 'unenchanted_chance': chance, 'enchanted_chance': {'type': 'minecraft:linear', 'base': chance + .03, 'per_level_above_first': .03}}] if chance else [])
        return {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': i if ':' in i else f'{ID}:{i}', 'functions': f}], **({'conditions': c} if c else {})}
    for m, pools in {'drift_whale': [pool('star_shard', 1, 3)], 'breather': [pool('minecraft:prismarine_crystals', 0, 2)], 'lumen_moth': [pool('minecraft:glowstone_dust', 0, 1)], 'rift_stalker': [pool('star_shard', 1, 2, killed=True), pool('minecraft:ender_pearl', 1, 1, .4, True)], 'leech_mite': [pool('minecraft:redstone', 0, 2), pool('raw_beltium', 1, 1, .2, True)]}.items():
        js(D + f'{ID}/loot_table/entities/{m}.json', {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'{ID}:entities/{m}'})
ADV2 += [('whale', 'star', 'star_dust', 'Slow Boat', 'Feed a Drift Whale Shard Dust three times and ride it', []), ('breather', 'belt', 'breather_spawn_egg', 'Borrowed Breath', 'Let a Breather fill the oxygen of your suit', []), ('stalker', 'belt', 'rift_stalker_spawn_egg', 'Eyes Front', 'Kill a Rift Stalker', [])]
BYCODE |= {'whale', 'breather', 'stalker'}; GOALS |= {'whale'}
TEXT2.update({**{f'entity.{ID}.{m}': n for m, n in MOBS9.items()}, 'ironstar.whale.wild': 'It is shy. Feed it Shard Dust', 'ironstar.whale.more': 'It likes that. %s more', 'ironstar.whale.tame': 'It trusts you. Use an empty hand to ride: it goes where you look'})
