"""The Stellar Mobs chapters of the Gargantua Guide, the one book for all our mods (its window and item are in IronStar Industries). gen.py runs this.
On its own, "python guide.py" cuts the pictures out of screenshots in run/screenshots (not kept) into guide_pics (kept in git). In a text, *word* is shown in amber."""
import json, os, shutil, sys
PICS = {'whale': ('900_whale', .52, .48, .5), 'breather': ('901_breather', .49, .43, .6), 'moth': ('902b_moth', .45, .42, .75), 'stalker': ('903_stalker', .51, .51, .62), 'mite': ('904_mite', .47, .48, .55),
        'delver': ('930_delver', .47, .53, .46), 'dripfang': ('932_dripfang', .5, .42, .5), 'brute': ('931b_brute_back', .5, .53, .5), 'maw': ('934_fightc', .485, .3, .5)}
W, H = 448, 184
def cut():
    from PIL import Image
    for n, (s, x, y, w) in PICS.items():
        if sys.argv[1:] and n not in sys.argv[1:]: continue                            # with names behind it: only these
        im = Image.open(f'run/screenshots/sm_{s}.png').convert('RGB'); a, b = im.size; cw = a * w; ch = cw * H / W; l = min(max(0, a * x - cw / 2), a - cw); t = min(max(0, b * y - ch / 2), b - ch)
        im.crop((int(l), int(t), int(l + cw), int(t + ch))).resize((W, H), Image.LANCZOS).quantize(112, method=2 if n in ('stalker', 'moth', 'delver', 'dripfang') else None, dither=Image.FLOYDSTEINBERG).save(f'guide_pics/{n}.png', optimize=True)
def build(A, L):
    S = 'stellarmobs:'; G = 'stellarmobs.guide.'; out = []; TABS = [('Friendly', 'drift_whale_spawn_egg'), ('Hostile', 'rift_stalker_spawn_egg'), ('The Deep', 'delver_spawn_egg')]; L[G + 'book'] = 'Stellar Mobs'
    for n, (t, _) in enumerate(TABS): L[f'{G}tab.{n}'] = t
    def ch(tab, id, title, icon, text, pic=None, items=()):
        L[G + id] = title; key = f'{G}{id}.1'; L[key] = text; assert text.count('*') % 2 == 0, id; p = {'text': key}
        if pic: assert pic in PICS; p['pic'] = S + pic
        if items: p['items'] = list(items)
        out.append(dict(id=S + id, name=G + id, tab=tab, icon=S + icon + ('' if icon.startswith('undermaw_') else '_spawn_egg'), blocks=[], pages=[p], make=[]))
    ch(0, 'start', 'You are not alone', 'breather', 'The *Sundered Belt* of IronStar Industries is quiet, but not empty. Three kinds of creatures there mean you no harm, and each of them is worth knowing. Two others hunt. Four more live in the *Deep Fault*, and none of those is friendly.\n\nNothing hostile appears in light, within 48 blocks of a Return Pad, near a running *Air Maker* or near the *Worldeater*. A *Dusk Beacon* works there too.')
    ch(0, 'whale', 'Drift Whale', 'drift_whale', 'Shy and huge. Feed it *Shard Dust* three times and it is tame. Then use an empty hand to ride it. It holds three, and goes where the first one looks.', 'whale', ['ironstar:star_dust'])
    ch(0, 'breather', 'Breather', 'breather', 'A bell full of air. It comes when you run short. Stand under it and you can breathe, and your suit fills up: twenty seconds of oxygen each second, five minutes in all. Then it needs five minutes to fill itself.', 'breather')
    ch(0, 'moth', 'Lumen Moth', 'lumen_moth', 'They circle where *Star Shards* grow. Follow them.', 'moth', ['ironstar:star_shard'])
    ch(1, 'stalker', 'Rift Stalker', 'rift_stalker', 'Fast, and hits hard. It *freezes while your headlamp points at it*, and frozen it takes half the damage. Two at once are trouble. It drops Star Shards.', 'stalker', ['ironstar:star_shard', 'minecraft:ender_pearl'])
    ch(1, 'mite', 'Leech Mite', 'leech_mite', 'They come in packs. Each bite takes *40,000 FE* out of your suit. Kill the mite that did it and you get the power back.', 'mite', ['minecraft:redstone', 'ironstar:raw_beltium'])
    ch(2, 'delver', 'Delver', 'delver', 'Nearly blind, but it *hears your drill* from 48 blocks away. It digs straight through Faultrock to get to you, and through nothing else: what you build is safe.\n\nDrill long enough without a pause and more of them come out of the rock.', 'delver', ['ironstar:raw_umbrite'])
    ch(2, 'dripfang', 'Dripfang', 'dripfang', 'Hangs from the ceiling like a stone and *drops on whoever walks below*. Look up: it stays where it is while your headlamp is on it. On the ground it is slow.', 'dripfang', ['minecraft:pointed_dripstone', 'ironstar:fault_shard'])
    ch(2, 'brute', 'Rubble Brute', 'rubble_brute', 'A walking rockfall. From the front almost nothing gets through. Its *core is on its back*, and there every blow counts double. It turns slowly, so walk around it.', 'brute', ['ironstar:raw_umbrite'])
    ch(2, 'undermaw', 'The Undermaw', 'undermaw', 'It sleeps under the *Lake of Light*, and wakes about once an hour when somebody stays there.\n\nA *ring of sparks* shows where it will strike, so step out of it. While its *mouth is open*, every blow counts double. Then it goes under and comes up somewhere else.', 'maw', [S + 'undermaw_core', S + 'undermaw_tooth', 'ironstar:raw_umbrite'])
    ch(2, 'cleaver', 'What it leaves', 'undermaw_core', 'The *core* becomes the *Deep Upgrade* for the Faultbreaker: its surges last twice as long.\n\nFour *teeth* become the *Umbral Cleaver*, a heavy blade that hits half as hard again where it is dark.', None, ['ironstar:deep_upgrade', S + 'umbral_cleaver'])
    for c, m in (('cleaver', ['deep_upgrade', 'umbral_cleaver']),): next(o for o in out if o['id'] == S + c)['make'] = [S + r for r in m]
    open(A + 'guide.json', 'w', encoding='utf-8', newline='\n').write(json.dumps({'name': G + 'book', 'icon': S + 'drift_whale_spawn_egg', 'tabs': [{'name': f'{G}tab.{n}', 'icon': S + i} for n, (_, i) in enumerate(TABS)], 'chapters': out}, indent=1) + '\n')
    os.makedirs(A + 'textures/gui/guide', exist_ok=True); [shutil.copy(f'guide_pics/{n}.png', A + 'textures/gui/guide/') for n in PICS]; print('guide:', len(out), 'chapters')
if __name__ == '__main__': cut()
