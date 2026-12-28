"""By Project Gargantua. Brings our own scripts and datapacks from server/ into next-pack/, so the new pack has the same features: skill trees and their perks, Voidrend,
the Void Mantle, the Hollow Gate and the villagers' houses. The metals in them become ours. Run by tools/next_pack.py; can be run alone.
The spawn hub and its lights stay out: they are built for one server's world."""
import glob, os, re, zipfile
OUT = 'next-pack/kubejs/'
SWAP = {'// Da World Inc. - ': '// Project Gargantua - ', 'the Da World Menu': 'the Gargantua Menu', 'every ATM10 player has KubeJS': 'every player of the pack has KubeJS', 'alltheores:steel_ingot': 'stellarores:steel_ingot', 'alltheores:bronze_ingot': 'stellarores:bronze_ingot', 'alltheores:electrum_ingot': 'stellarores:electrum_ingot',
        '#c:ores/allthemodium': 'ironstar:beltium_ore', '#c:ores/vibranium': '#c:ores/iridium', '#c:ores/unobtainium': 'ironstar:abyssite_cluster'}      # what the Mining tree pays the most for
OLD = re.compile(r'(allthe\w+|atm\w*|potionsmaster):[a-z_/]+|allthemodium|vibranium|unobtainium')
def put(f, b):
    if not f.endswith('.nbt'):
        t = b.decode('utf-8').replace('\r\n', '\n')
        for a, c in SWAP.items(): t = t.replace(a, c)
        if f.endswith('mining/experience.json'):
            for a, c in (('atm', 'beltium'), ('vib', 'iridium'), ('unob', 'abyssite')): t = re.sub(r'\b' + a + r'\b', c, t)
        assert not OLD.search(t), (f, OLD.search(t)[0]); b = t.encode('utf-8')
    if os.path.exists(OUT + f) and f in done: raise SystemExit(f'{f} comes from two places')
    os.makedirs(os.path.dirname(OUT + f), exist_ok=True); open(OUT + f, 'wb').write(b); done.add(f)
done = set()
for p in sorted(glob.glob('server/kubejs/server_scripts/*.js')): put(p.replace('\\', '/').split('server/kubejs/')[1], open(p, 'rb').read())
for z in ('SkillTrees', 'Voidrend', 'HollowMerchant', 'DWVillagers'):
    with zipfile.ZipFile(f'server/datapacks/{z}.zip') as f:
        for n in f.namelist():
            if n.startswith('data/') and not n.endswith('/'): put(n, f.read(n))
print('our scripts and data:', len(done), 'files')
