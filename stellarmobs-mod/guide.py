"""The Stellar Mobs chapters of the Event Horizon Guide, the one book for all our mods (its window and item are in IronStar Industries). gen.py runs this.
On its own, "python guide.py" cuts the pictures out of screenshots in run/screenshots (not kept) into guide_pics (kept in git). In a text, *word* is shown in amber."""
import json, os, shutil
PICS = {'whale': ('900_whale', .52, .48, .5), 'breather': ('901_breather', .49, .43, .6), 'moth': ('902b_moth', .45, .42, .75), 'stalker': ('903_stalker', .51, .51, .62), 'mite': ('904_mite', .47, .48, .55)}
W, H = 448, 184
def cut():
    from PIL import Image
    for n, (s, x, y, w) in PICS.items():
        im = Image.open(f'run/screenshots/sm_{s}.png').convert('RGB'); a, b = im.size; cw = a * w; ch = cw * H / W; l = min(max(0, a * x - cw / 2), a - cw); t = min(max(0, b * y - ch / 2), b - ch)
        im.crop((int(l), int(t), int(l + cw), int(t + ch))).resize((W, H), Image.LANCZOS).quantize(112, method=2 if n in ('stalker', 'moth') else None, dither=Image.FLOYDSTEINBERG).save(f'guide_pics/{n}.png', optimize=True)
def build(A, L):
    S = 'stellarmobs:'; G = 'stellarmobs.guide.'; out = []; TABS = [('Friendly', 'drift_whale_spawn_egg'), ('Hostile', 'rift_stalker_spawn_egg')]; L[G + 'book'] = 'Stellar Mobs'
    for n, (t, _) in enumerate(TABS): L[f'{G}tab.{n}'] = t
    def ch(tab, id, title, icon, text, pic=None, items=()):
        L[G + id] = title; key = f'{G}{id}.1'; L[key] = text; assert text.count('*') % 2 == 0, id; p = {'text': key}
        if pic: assert pic in PICS; p['pic'] = S + pic
        if items: p['items'] = list(items)
        out.append(dict(id=S + id, name=G + id, tab=tab, icon=S + icon + '_spawn_egg', blocks=[], pages=[p], make=[]))
    ch(0, 'start', 'You are not alone', 'breather', 'The *Shattered Belt* of IronStar Industries is quiet, but not empty. Three kinds of creatures there mean you no harm, and each of them is worth knowing. Two others hunt.\n\nNothing hostile appears in light, within 48 blocks of a Return Pad, near a running *Air Maker* or near the *Worldeater*. A *Dusk Beacon* works there too.')
    ch(0, 'whale', 'Drift Whale', 'drift_whale', 'Shy and huge. Feed it *Shard Dust* three times and it is tame. Then use an empty hand to ride it. It holds three, and goes where the first one looks.', 'whale', ['ironstar:star_dust'])
    ch(0, 'breather', 'Breather', 'breather', 'A bell full of air. It comes when you run short. Stand under it and you can breathe, and your suit fills up: twenty seconds of oxygen each second, five minutes in all. Then it needs five minutes to fill itself.', 'breather')
    ch(0, 'moth', 'Lumen Moth', 'lumen_moth', 'They circle where *Star Shards* grow. Follow them.', 'moth', ['ironstar:star_shard'])
    ch(1, 'stalker', 'Rift Stalker', 'rift_stalker', 'Fast, and hits hard. It *freezes while your headlamp points at it*, and frozen it takes half the damage. Two at once are trouble. It drops Star Shards.', 'stalker', ['ironstar:star_shard', 'minecraft:ender_pearl'])
    ch(1, 'mite', 'Leech Mite', 'leech_mite', 'They come in packs. Each bite takes *40,000 FE* out of your suit. Kill the mite that did it and you get the power back.', 'mite', ['minecraft:redstone', 'ironstar:raw_beltium'])
    open(A + 'guide.json', 'w', encoding='utf-8', newline='\n').write(json.dumps({'name': G + 'book', 'icon': S + 'drift_whale_spawn_egg', 'tabs': [{'name': f'{G}tab.{n}', 'icon': S + i} for n, (_, i) in enumerate(TABS)], 'chapters': out}, indent=1) + '\n')
    os.makedirs(A + 'textures/gui/guide', exist_ok=True); [shutil.copy(f'guide_pics/{n}.png', A + 'textures/gui/guide/') for n in PICS]; print('guide:', len(out), 'chapters')
if __name__ == '__main__': cut()
