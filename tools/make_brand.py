"""The Project Gargantua look: logo, title screen and loading screen, all drawn here.
usage: python tools/make_brand.py    (from the repo root; then DW_LOOK=next tools/make_loading.py puts the characters into the loading screen)
Writes the logo for the mod and the next pack (the current server keeps its own), and the pictures and layouts of next-pack/config/fancymenu."""
import math, os, re, shutil
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
OLD = 'player-pack/installer/config/fancymenu/'; NEW = 'next-pack/config/fancymenu/'; A = NEW + 'assets/gargantua/'; O = OLD + 'assets/daworld/'
os.makedirs(A, exist_ok=True); os.makedirs(NEW + 'customization', exist_ok=True)

# ---------- our black hole, the one the Cosmic Black Hole item shows: seen from above, a white ring, six petals of light and a wheel of dust ----------
def rainbow(a):
    h = (a / (2 * math.pi)) % 1.0; return np.stack([np.clip(np.abs((h * 6 + o) % 6 - 3) - 1, 0, 1) for o in (0, 4, 2)], -1)
def hole(n, r, t=0.0, dust=1.0):
    """n: size of the square, r: radius of the dark middle, t: 0..1, one turn of the dust (a sixth of a turn looks the same for the petals)"""
    y, x = np.mgrid[0:n, 0:n].astype(float); x -= n / 2 - .5; y -= n / 2 - .5; d = np.hypot(x, y); a = np.arctan2(y, x); q = d / r
    rgb = np.zeros((n, n, 3)); al = np.zeros((n, n))
    def lay(m, c):
        m = np.clip(m, 0, 1); rgb[:] = rgb * (1 - m[..., None]) + c * m[..., None]; al[:] = al + m * (1 - al)
    arm = .5 + .5 * np.cos(2 * (a + 2 * math.pi * t) - 3.4 * np.log(q + 1e-3)); fade = np.clip((2.95 - q) / 1.0, 0, 1) * (q > 1)
    lay(np.round(arm ** 3 * fade * 6) / 6 * .9 * dust, rainbow(a + 2 * math.pi * t) * 95 + np.array([120, 40, 130]))
    for k in range(6):                                      # a petal is the rim of a long ellipse that starts behind the ring
        b = math.pi / 6 + k * math.pi / 3 + 2 * math.pi * t / 6; u = x * math.cos(b) + y * math.sin(b); v = -x * math.sin(b) + y * math.cos(b)
        e = np.hypot((u - 1.2 * r) / (.82 * r), v / (.25 * r)); w = np.abs(e - 1) * .25 * r
        lay(((w < max(.7, r * .085)) & (q > 1)) * 1.0, rainbow(a + .5) * 215 + 40); lay(((w < max(.36, r * .035)) & (q > 1)) * 1.0, np.array([255, 250, 240.]))
    lay((q < 1.16) * 1.0, rainbow(a + 2 * math.pi * t) * 90 + 165); lay((q < 1.07) * 1.0, np.array([255, 255, 255.])); lay((q < .97) * 1.0, np.array([2, 1, 6.]))
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), al * 255]).round().astype('uint8'), 'RGBA')
N = 24
def wide(i):
    im = Image.new('RGBA', (164, 100), (0, 0, 0, 0)); im.alpha_composite(hole(100, 20, i / N), (32, 0)); return im.resize((492, 300), Image.NEAREST).crop((0, 0, 492, 299))
frames = [wide(i) for i in range(N)]
frames[0].save(A + 'domes.apng', format='PNG', save_all=True, append_images=frames[1:], duration=100, loop=0)
g = Image.new('RGBA', (540, 337), (0, 0, 0, 0)); d = ImageDraw.Draw(g)
d.ellipse([60, 70, 480, 267], fill=(150, 70, 190, 90)); d.ellipse([130, 105, 410, 232], fill=(240, 140, 90, 100)); g.filter(ImageFilter.GaussianBlur(26)).save(A + 'domes_glow.png')

# ---------- the sky: deep space, a band of dust, no clouds ----------
def sky(w, h, seed):
    r = np.random.default_rng(seed); k = 6; H, W = h // k, w // k; y, x = np.mgrid[0:H, 0:W].astype(float); f = np.zeros((H, W))
    def noise(c):
        n = Image.fromarray((r.random((max(2, H // c + 2), max(2, W // c + 2))) * 255).astype('uint8')); return np.asarray(n.resize((W, H), Image.BICUBIC)).astype(float) / 255
    for c, a in ((90, .5), (40, .28), (18, .15), (8, .07)): f += noise(c) * a
    band = np.exp(-(((y / H - .62) + (x / W - .5) * .35) / .26) ** 2); v = np.clip(band * (f * 1.9 - .45), 0, 1); v = np.round(v * 12) / 12
    base = np.stack([8 + 10 * y / H, 7 + 5 * y / H, 22 + 22 * y / H], -1); rgb = base + v[..., None] * np.array([120, 46, 130]) + (np.clip(v - .5, 0, 1))[..., None] * np.array([190, 110, 40])
    im = Image.fromarray(np.clip(rgb, 0, 255).astype('uint8')).resize((w, h), Image.NEAREST).convert('RGBA'); d = ImageDraw.Draw(im, 'RGBA')
    for _ in range(w * h // 3600):
        a, b, s = int(r.integers(w)) // 2 * 2, int(r.integers(h)) // 2 * 2, int(r.choice([2, 2, 2, 4])); c = [(255, 255, 255), (190, 215, 255), (255, 214, 170)][int(r.integers(3))]; d.rectangle([a, b, a + s - 1, b + s - 1], fill=c + (int(r.integers(70, 235)),))
    return im
sky(2880, 1080, 5).convert('RGB').save(A + 'sky.png'); sky(1920, 1080, 9).convert('RGB').save(A + 'space.png')

# ---------- the logo: letters of our own, and the black hole for the O ----------
L = {'P': '11110 10001 10001 11110 10000 10000 10000', 'J': '00111 00010 00010 00010 00010 10010 01100', 'C': '01110 10001 10000 10000 10000 10001 01110', 'G': '01110 10001 10000 10111 10001 10001 01110', 'A': '01110 10001 10001 11111 10001 10001 10001', 'U': '10001 10001 10001 10001 10001 10001 01110',
     'E': '11111 10000 10000 11110 10000 10000 11111', 'V': '10001 10001 10001 10001 01010 01010 00100', 'N': '10001 11001 11001 10101 10011 10011 10001', 'T': '11111 00100 00100 00100 00100 00100 00100', 'H': '10001 10001 10001 11111 10001 10001 10001',
     'O': '01110 10001 10001 10001 10001 10001 01110', 'R': '11110 10001 10001 11110 10100 10010 10001', 'I': '111 010 010 010 010 010 111', 'Z': '11111 00001 00010 00100 01000 10000 11111'}
def word(im, s, y, k, top, low, dark, gap=1, swap=None):
    L[' '] = ' '.join(['0'] * 7); w = sum(len(L[c].split()[0]) + gap for c in s) - gap; x = (im.width // k - w) // 2; d = ImageDraw.Draw(im); at = None
    for i, c in enumerate(s):
        rows = L[c].split()
        if i == swap: at = x
        else:
            for o in (1, 0):
                for j, row in enumerate(rows):
                    for n, b in enumerate(row):
                        if b == '1':
                            col = dark if o else tuple(round(top[q] + (low[q] - top[q]) * j / 6) for q in range(3)); X, Y = (x + n) * k + o * k * 2 // 3, (y + j) * k + o * k * 2 // 3; d.rectangle([X, Y, X + k - 1, Y + k - 1], fill=col + (255,))
        x += len(rows[0]) + gap
    return at
def logo(k):
    """k: a pixel of the lower word; the upper one is half as tall again smaller"""
    im = Image.new('RGBA', (552 * k // 10, 222 * k // 10), (0, 0, 0, 0)); u = round(k * .8); x = word(im, 'PR O JECT', 3, u, (255, 246, 222), (255, 176, 88), (74, 30, 60), 2, 3)
    w = Image.new('RGBA', (im.width, 9 * k), (0, 0, 0, 0)); word(w, 'GARGANTUA', 0, k, (255, 255, 255), (178, 128, 240), (40, 20, 84)); im.alpha_composite(w, (0, im.height - 9 * k))
    h = hole(39, 7.6, .08).resize((round(14.5 * u), round(14.5 * u)), Image.NEAREST); im.alpha_composite(h, (round((x + 2.5) * u - h.width / 2), max(0, round(6.7 * u - h.height / 2)))); return im
big = logo(10); small = big.resize((184, 74), Image.BOX)
big.save(A + 'logo.png'); small.save(A + 'logo_small.png')
big.save('mod/src/main/resources/assets/dwquests/textures/gui/dw_logo.png')
for f in ('bar.png', 'bar_frame.png', 'btn.png', 'btn_gold.png', 'btn_gold_hover.png', 'btn_hover.png', 'clear.png', 'tip.png', 'visitors.apng'): shutil.copyfile(O + f, A + f)

# ---------- the cards: the third one is about the menu ----------
os.environ.setdefault('DW_TEXT_ONLY', '1')
def cards(server):
    import importlib.util; s = importlib.util.spec_from_file_location('mock', 'tools/dw_menus_mock.py'); src = open(s.origin, encoding='utf-8').read(); src = src[:src.index('\nBACK = ')]; ns = {'__name__': 'mock', '__file__': os.path.abspath(s.origin)}; exec(compile(src, s.origin, 'exec'), ns)
    im = Image.open(O + 'cards.png').convert('RGBA'); fill = im.getpixel((560, 200)); d = ImageDraw.Draw(im)
    def words(x, y, s, col): t = Image.new('RGBA', (170, 12), (0, 0, 0, 0)); ns['text'](t, 0, 1, s, col); im.alpha_composite(t.resize((510, 36), Image.NEAREST), (x, y))
    d.rectangle([1231, 18, 1790, 244], fill=fill); words(1361, 24, 'Gargantua Menu', (255, 207, 92))
    for i, s in enumerate(('Press ; in the game for', 'everything the pack has', 'in one place.')): words(1361, 81 + 48 * i, s, (214, 214, 226))
    l = small.resize((110, 44), Image.NEAREST); im.alpha_composite(l, (1241, 92))
    if not server: d.rectangle([170, 170, 570, 244], fill=fill)
    im.save((O if server else A) + 'cards.png')
cards(False)

# ---------- the layouts: the server's, without what belongs to the server ----------
def blocks(t): return re.split(r'\n(?=\w[\w_-]* \{)', t)
for n in ('title_screen', 'loading', 'pause_screen'):
    out = []
    for b in blocks(open(OLD + f'customization/daworld_{n}.txt', encoding='utf-8').read()):
        if re.search(r'\d+\.\d+\.\d+\.\d+:\d+', b) or 'joinserver' in b or 'openlink' in b: continue          # the server's address, and links to its pages
        if 'mc_titlescreen_quit_button' in b: b = re.sub(r'(?m)^(\s*x = ).*$', r'\g<1>-405', b); b = re.sub(r'(?m)^(\s*width = ).*$', r'\g<1>260', b)
        if n == 'title_screen' and 'element_type = vanilla_button' in b and 'anchor_point = mid-centered' in b: b = re.sub(r'(?m)^(\s*y = )(-?\d+)', lambda m: f'{m[1]}{int(m[2]) - 40}', b)
        out.append(b.replace('assets/daworld/', 'assets/gargantua/').replace('Event Horizon Menu', 'Gargantua Menu').replace('Event Horizon', 'Project Gargantua'))
    t = '\n'.join(out); assert 'aworld' not in t and not re.search(r'\d+\.\d+\.\d+\.\d+:\d', t), n; open(NEW + f'customization/gargantua_{n}.txt', 'w', encoding='utf-8', newline='\n').write(t)
print('done')
