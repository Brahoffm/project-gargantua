"""By Project Gargantua. Puts the modpack together as a zip that the CurseForge app can import, from next-pack/ and the list in next-pack/page/mods.md.
usage: python tools/build_modpack.py <version> <CurseForge file number of our mod> <NeoForge version> <out.zip>   (from the repo root)
Only for making the profile: the file that goes to CurseForge is exported by the app from that profile."""
import json, os, re, sys, zipfile
version, ours, neo, out = sys.argv[1:5]; US = 1910049
rows = re.findall(r'^\| \[.+\]\(https://www\.curseforge\.com/minecraft/mc-mods/[\w-]+\) \| (\d+) \| (\d+) \|$', open('next-pack/page/mods.md', encoding='utf-8').read(), re.M)
mods = {int(p): int(f) for p, f in rows}; assert len(mods) == len(rows) and US not in mods; mods[US] = int(ours)
manifest = {'minecraft': {'version': '1.21.1', 'modLoaders': [{'id': f'neoforge-{neo}', 'primary': True}]}, 'manifestType': 'minecraftModpack', 'manifestVersion': 1,
            'name': 'Project Gargantua', 'version': version, 'author': 'Project Gargantua', 'files': [{'projectID': p, 'fileID': f, 'required': True} for p, f in mods.items()], 'overrides': 'overrides'}
with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('manifest.json', json.dumps(manifest, indent=2)); n = 0
    for top in ('config', 'kubejs'):
        for r, ds, fs in os.walk('next-pack/' + top):
            ds.sort()
            for f in sorted(fs): p = os.path.join(r, f).replace('\\', '/'); assert not p.endswith('.jar'), p; z.write(p, 'overrides/' + p[len('next-pack/'):]); n += 1
print(len(mods), 'mods,', n, 'files of ours,', os.path.getsize(out) >> 10, 'KB')
