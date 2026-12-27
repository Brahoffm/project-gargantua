"""The drawing pages (design/ of armory-mod and ironstar-mod) save models as packed numbers. This writes them as plain JSON, which the mods load, and takes the packed file away: nothing in our jars is packed or encoded.
usage: python tools/open_models.py     (after export.html or goliath.html saved something)
A row is one square of a model: 4 corners as x y z in 256ths of a pixel, the way it faces in 127ths, its place on the texture (u v u v), the limb, the armor slot, and flags (1 shines, 2 rainbow, 4 black hole, 8 under)."""
import glob, json, os, struct
for f in glob.glob('*-mod/src/main/resources/assets/*/gear/*.bin'):
    d = open(f, 'rb').read(); at = 0
    def take(form):
        global at; v = struct.unpack_from('<' + form, d, at); at += struct.calcsize('<' + form); return v
    size = take('2h'); rows = []
    for _ in range(take('b')[0]):
        name = take(f"{take('b')[0]}s")[0].decode(); rows.append(json.dumps(name) + ':[\n' + ',\n'.join(json.dumps(take('12h3b4h3b'), separators=(',', ':')) for _ in range(take('h')[0])) + ']')
    assert at == len(d), f; open(f[:-3] + 'json', 'w', newline='\n').write('{"texture":[%d,%d],"parts":{\n' % size + ',\n'.join(rows) + '}}\n'); os.remove(f); print(f[:-3] + 'json')
