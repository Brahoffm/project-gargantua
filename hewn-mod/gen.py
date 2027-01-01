"""Starhewn, an original part of Project Gargantua: our stones, metals and gems as blocks to build with.
Draws every texture (looks.py, from nothing but the colours of our own blocks) and writes every model, name, recipe, loot table and tag into src/main/resources.
usage: python gen.py   (from hewn-mod; needs Pillow and numpy). The list of blocks is read from Hewn.java."""
import json, os, re, shutil, sys
import numpy as np
from PIL import Image
sys.path.insert(0, '.'); from looks import Stone
ID = 'starhewn'; R = 'src/main/resources/'; A = R + f'assets/{ID}/'; D = R + 'data/'; J = open('src/main/java/com/daworld/starhewn/Hewn.java', encoding='utf-8').read()
for d in (A, D): shutil.rmtree(d, ignore_errors=True)
os.makedirs(D + ID + '/structure'); shutil.copy('../nexus-mod/src/main/resources/data/starnexus/structure/arena.nbt', D + ID + '/structure/')          # the empty place our tests run in; not in the jar for players
def js(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'w', encoding='utf-8', newline='\n').write(json.dumps(o, indent=1, ensure_ascii=False) + '\n')
def tex(n, a, alpha=None):
    a = np.rint(np.clip(a, 0, 255)).astype('uint8'); p = A + f'textures/block/{n}.png'; os.makedirs(os.path.dirname(p), exist_ok=True)
    (Image.fromarray(a) if alpha is None else Image.fromarray(np.dstack([a, np.where(alpha, 255, 0).astype('uint8')]), 'RGBA')).save(p, optimize=True)
def words(k): return re.findall(r'"(\w+)"', re.search(k + r' = \{(.*?)\};', J, re.S)[1])
STONES, METALS, GEMS = words('STONES'), words('METALS'), words('GEMS')
GLOW = dict(meteorite=(255, 170, 84), beltrock=(255, 150, 70), hushstone=(120, 214, 220), faultrock=(230, 96, 70), corestone=(255, 128, 60), twinstone=(255, 206, 104), tarstone=(226, 166, 70), tarcrete=(226, 166, 70), husk_concrete=(150, 220, 170), husk=(150, 220, 170), bog=(150, 210, 96), cinder=(255, 120, 60))
CALM = dict(corestone=70, twinstone=60); BRICK = ('husk', 'bog', 'cinder')          # these three are bricks from the start
b = lambda n: f'{ID}:block/{n}'; me = lambda n: f'{ID}:{n}'; mc = lambda n: 'minecraft:' + n
L = {'itemGroup.starhewn': 'Starhewn'}; ALL = []; TAG = {}
def tag(n, *v): TAG.setdefault(n, []).extend(v)
def cap(s): return s.replace('_', ' ').title()
def state(n, v, item=None): js(A + f'blockstates/{n}.json', v); js(A + f'models/item/{n}.json', item or {'parent': b(n)})
def model(n, parent, **t): js(A + f'models/block/{n}.json', {'parent': mc('block/' + parent), 'textures': t})
def reg(n, name, slab=False):
    ALL.append(n); L[f'block.{ID}.{n}'] = name; tag('minecraft/tags/block/mineable/pickaxe', me(n)); e = {'type': 'minecraft:item', 'name': me(n)}
    if slab: e['functions'] = [{'function': 'minecraft:set_count', 'count': 2, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': me(n), 'properties': {'type': 'double'}}]}, {'function': 'minecraft:explosion_decay'}]
    js(D + f'{ID}/loot_table/blocks/{n}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [e], **({} if slab else {'conditions': [{'condition': 'minecraft:survives_explosion'}]})}]})
def cube(n, name): reg(n, name); model(n, 'cube_all', all=b(n)); state(n, {'variants': {'': {'model': b(n)}}})
def shapes(n, name, full, t):
    """stairs, slab and wall of a block; t is its picture"""
    s, l, w = n + '_stairs', n + '_slab', n + '_wall'; reg(s, name + ' Stairs'); reg(l, name + ' Slab', True); reg(w, name + ' Wall')
    for k, p in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')): model(s + k, p, bottom=t, top=t, side=t)
    v = {}
    for f, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
        for h in ('bottom', 'top'):
            for q in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                r = y; r += 0 if q == 'straight' else (-90 if q.endswith('left') else 0) if h == 'bottom' else (0 if q.endswith('left') else 90)
                m = {'model': b(s + ('' if q == 'straight' else '_' + q.split('_')[0]))}
                if h == 'top': m['x'] = 180
                if r % 360: m['y'] = r % 360
                if len(m) > 1: m['uvlock'] = True
                v[f'facing={f},half={h},shape={q}'] = m
    state(s, {'variants': v}); model(l, 'slab', bottom=t, top=t, side=t); model(l + '_top', 'slab_top', bottom=t, top=t, side=t)
    state(l, {'variants': {'type=bottom': {'model': b(l)}, 'type=top': {'model': b(l + '_top')}, 'type=double': {'model': full.replace(':', ':block/')}}})
    for k, p in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'), ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')): model(w + k, p, wall=t)
    parts = [{'when': {'up': 'true'}, 'apply': {'model': b(w + '_post')}}]
    for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for h, k in (('low', '_side'), ('tall', '_side_tall')): parts.append({'when': {f: h}, 'apply': {'model': b(w + k), 'uvlock': True, **({'y': y} if y else {})}})
    state(w, {'multipart': parts}, {'parent': b(w + '_inventory')})
    tag('minecraft/tags/block/stairs', me(s)); tag('minecraft/tags/block/slabs', me(l)); tag('minecraft/tags/block/walls', me(w)); tag('minecraft/tags/item/stairs', me(s)); tag('minecraft/tags/item/slabs', me(l)); tag('minecraft/tags/item/walls', me(w))
    for o, rows, c in ((s, ['#  ', '## ', '###'], 4), (l, ['###'], 6), (w, ['###', '###'], 6)): js(D + f'{ID}/recipe/{o}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': rows, 'key': {'#': {'item': full}}, 'result': {'id': me(o), 'count': c}})
    return {'slab': me(l), 'stairs': me(s), 'wall': me(w)}
def pillar(n, name):
    reg(n, name); model(n, 'cube_column', end=b(n + '_top'), side=b(n)); model(n + '_horizontal', 'cube_column_horizontal', end=b(n + '_top'), side=b(n))
    state(n, {'variants': {'axis=x': {'model': b(n + '_horizontal'), 'x': 90, 'y': 90}, 'axis=y': {'model': b(n)}, 'axis=z': {'model': b(n + '_horizontal'), 'x': 90}}})
def lit(n, name, s):
    """smooth bricks with a second layer on top that is only the joints, and shines"""
    a = s.lit(); v, j = s.blocks(8, 16, 8, 0, 0, 0); tex(n, a); tex(n + '_glow', a, j); reg(n, name)
    F = lambda t: {f: {'texture': t, 'cullface': f} for f in 'north south east west up down'.split()}; box = {'from': [0, 0, 0], 'to': [16, 16, 16]}
    js(A + f'models/block/{n}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': {'particle': b(n), 'a': b(n), 'g': b(n + '_glow')}, 'elements': [{**box, 'faces': F('#a')}, {**box, 'neoforge_data': {'block_light': 12, 'sky_light': 12}, 'faces': F('#g')}]}); state(n, {'variants': {'': {'model': b(n)}}})
def group(key, entries):
    """any full look can be cut into any other, back to the plain block too; stairs, slabs and walls come from all of them. entries: (full block, its shapes, already cut from the plain block elsewhere)"""
    full = [e[0] for e in entries]
    for f, sh, old in entries:
        src = [x for x in full if x != f and not (old and x == full[0])]
        js(D + f'{ID}/recipe/cutting/{f.split(":")[1]}.json', {'type': 'minecraft:stonecutting', 'ingredient': [{'item': x} for x in src], 'result': {'id': f, 'count': 1}})
        for k, o in sh.items():
            if o.startswith(ID): js(D + f'{ID}/recipe/cutting/{o.split(":")[1]}.json', {'type': 'minecraft:stonecutting', 'ingredient': [{'item': x} for x in full], 'result': {'id': o, 'count': 2 if k == 'slab' else 1}})
    # Rechiseled's chisel, when that mod is there, takes them as well
    js(D + f'{ID}/chiseling_recipes/{key}.json', {'type': 'rechiseled:chiseling', 'overwrite': False, 'entries': [{'block': f, **({'slab': sh['slab'], 'slab_worth': .5, 'stairs': sh['stairs']} if sh else {})} for f, sh, _ in entries]})

IRON = '../ironstar-mod/src/main/resources/assets/ironstar/textures/block/'; ORES = '../stellarores-mod/src/main/resources/assets/stellarores/textures/block/'; LINKS = '../links-mod/src/main/resources/assets/starlinks/textures/block/'
for r in STONES:
    brick = r in BRICK; N = cap(r); own = r == 'meteorite'; ns = 'stellarores' if own else 'ironstar'; base = f'{ns}:{r}_bricks' if brick else f'{ns}:{r}'; root = r + '_brick' if brick else r
    s = Stone((ORES if own else IRON) + base.split(':')[1] + '.png', GLOW[r], N, calm=CALM.get(r, 999)); e = []
    e.append((base, shapes(r, N, base, base.replace(':', ':block/')) if own else {'slab': f'{ns}:{root}_slab', 'stairs': f'{ns}:{root}_stairs'}, False))
    if own: tex('polished_' + r, s.polished()); cube('polished_' + r, 'Polished ' + N); p = me('polished_' + r)
    else: p = f'ironstar:polished_{root}'
    e.append((p, shapes('polished_' + root, 'Polished ' + cap(root), p, p.replace(':', ':block/')), not own))
    if not brick: n = r + '_bricks'; tex(n, s.bricks()); cube(n, N + ' Bricks'); e.append((me(n), shapes(r + '_brick', N + ' Brick', me(n), b(n)), False)); js(D + f'{ID}/recipe/{n}.json', {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': ['##', '##'], 'key': {'#': {'item': p}}, 'result': {'id': me(n), 'count': 4}})
    n = f'smooth_{r}_bricks'; tex(n, s.smooth_bricks()); cube(n, f'Smooth {N} Bricks'); e.append((me(n), shapes(f'smooth_{r}_brick', f'Smooth {N} Brick', me(n), b(n)), False))
    tex(r + '_tiles', s.tiles()); cube(r + '_tiles', N + ' Tiles'); tex(r + '_pillar', s.pillar()); tex(r + '_pillar_top', s.pillar_top()); pillar(r + '_pillar', N + ' Pillar')
    c = f'chiseled_{root}s' if brick else 'chiseled_' + r; tex(c, s.chiseled()); cube(c, 'Chiseled ' + N + ' Bricks' * brick); n = f'starlit_{r}_bricks'; lit(n, f'Star-lit {N} Bricks', s)
    if not own: e.append((f'ironstar:cracked_{root}', {}, False))
    group(r, e + [(me(x), {}, False) for x in (r + '_tiles', r + '_pillar', c, n)])
for m in METALS + GEMS:
    N = cap(m); link = m in ('charcoal', 'silicon'); s = Stone((LINKS if link else ORES) + m + '_block.png', (255, 255, 255), N); o = [m + '_bricks', f'smooth_{m}_bricks', m + '_tiles', m + '_pillar', 'chiseled_' + m]
    for n, k, w in zip(o, ('bricks', 'smooth_bricks', 'tiles', 'pillar', 'chiseled'), (N + ' Bricks', f'Smooth {N} Bricks', N + ' Tiles', N + ' Pillar', 'Chiseled ' + N)): tex(n, getattr(s, k)()); (pillar if k == 'pillar' else cube)(n, w)
    tex(m + '_pillar_top', s.pillar_top()); group(m, [(f'{"starlinks" if link else "stellarores"}:{m}_block', {}, False)] + [(me(n), {}, False) for n in o])
    if m in METALS and not link: tag('minecraft/tags/block/needs_stone_tool', *map(me, o))
hush = [me(n) for n in ALL if 'hushstone' in n]; tag('minecraft/tags/block/dampens_vibrations', *hush); tag('minecraft/tags/block/occludes_vibration_signals', *hush)
for n, v in TAG.items(): js(D + n + '.json', {'values': v})
# the page in the Gargantua Guide
G = 'starhewn.guide.'; ch = lambda i, icon, *pages: {'id': f'{ID}:{i}', 'name': G + i, 'tab': 0, 'icon': me(icon), 'blocks': [], 'pages': [{'text': f'{G}{i}.{k + 1}', 'items': [x if ':' in x else me(x) for x in p]} for k, p in enumerate(pages)], 'make': []}
js(A + 'guide.json', {'name': G + 'book', 'icon': me('chiseled_meteorite'), 'tabs': [{'name': G + 'tab.0', 'icon': me('smooth_meteorite_bricks')}], 'chapters': [
    ch('stone', 'smooth_meteorite_bricks', ['stellarores:meteorite', 'polished_meteorite', 'meteorite_bricks', 'smooth_meteorite_bricks'], ['meteorite_tiles', 'meteorite_pillar', 'chiseled_meteorite', 'starlit_meteorite_bricks'], ['smooth_beltrock_bricks', 'smooth_hushstone_bricks', 'smooth_corestone_bricks', 'smooth_twinstone_bricks']),
    ch('metal', 'steel_tiles', ['steel_bricks', 'smooth_brass_bricks', 'silver_tiles', 'electrum_pillar', 'chiseled_ruby'])]})
L.update({G + 'book': 'Starhewn', G + 'tab.0': 'Building', G + 'stone': 'Stone to build with', G + 'metal': 'Metal and gems',
 G + 'stone.1': 'Every stone we have can be built with, *Meteorite* too. Put it in a *Stonecutter*: one block in, one block out.\n\n*Bricks* are small and rough, *Smooth Bricks* large and even. Both also come as stairs, slabs and walls, and so does the polished stone.',
 G + 'stone.2': '*Tiles* are for floors and roofs. A *Pillar* turns like a log. *Chiseled* stone carries our star.\n\nThe joints of *Star-lit Bricks* glow softly, each stone in its own color.',
 G + 'stone.3': "Changed your mind? The Stonecutter turns any of these blocks into another, and back into the plain stone.\n\nWith Rechiseled, its chisel does the same.",
 G + 'metal.1': 'Blocks of metal and gems have bricks, smooth bricks, tiles, a pillar and a chiseled block as well.\n\nNothing is lost: cut one back into its plain block whenever you need the metal.'})
js(A + 'lang/en_us.json', L); json.dumps(ALL); print(len(ALL), 'blocks')
