"""The bosses' arena is built of blocks from Eternal Starlight and L_Ender's Cataclysm. This writes the same arena in Minecraft's own blocks, for worlds without those two mods.
usage: python tools/plain_arena.py     (after any change to mod/src/main/resources/data/dwrift/function)"""
import glob, os, re, shutil
SRC = 'mod/src/main/resources/data/dwrift/function/'; TO = 'mod/src/main/resources/packs/plain_arena/'
E, C = 'eternal_starlight:', 'cataclysm:'
SWAP = {E + 'voidstone': 'blackstone', E + 'cobbled_voidstone': 'cobbled_deepslate', E + 'glowing_voidstone': 'crying_obsidian', E + 'voidstone_bricks': 'polished_blackstone_bricks', E + 'polished_voidstone': 'polished_deepslate',
        E + 'voidstone_tiles': 'deepslate_tiles', C + 'void_stone': 'obsidian', C + 'obsidian_bricks': 'deepslate_bricks', C + 'polished_obsidian': 'polished_blackstone', C + 'chiseled_obsidian_bricks': 'chiseled_polished_blackstone',
        C + 'obsidian_pillar': 'polished_basalt', C + 'polished_obsidian_slab': 'polished_blackstone_slab', C + 'void_lantern_block': 'pearlescent_froglight'}
shutil.rmtree(TO, ignore_errors=True); os.makedirs(TO + 'data/dwrift/function'); n = 0
open(TO + 'pack.mcmeta', 'w', newline='\n').write('{ "pack": { "pack_format": 48, "description": "The arena of the Hollow in Minecraft\'s own blocks" } }\n')
for f in sorted(glob.glob(SRC + '*.mcfunction')):
    t = open(f, encoding='utf-8').read(); u = re.sub('(?:' + E + '|' + C + ')[a-z_]+', lambda m: 'minecraft:' + SWAP[m[0]], t)
    if u != t: open(TO + 'data/dwrift/function/' + os.path.basename(f), 'w', encoding='utf-8', newline='\n').write(u); n += 1
print(n, 'files')
