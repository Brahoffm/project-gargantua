"""The ship, drawn in voxels (5 to a block) and written out as flat sides for client/ShipArt.java. Run by stage11.py; can be run alone. Every part is a mesh of its own, so that parts can be swapped and turned."""
import math, random, json, sys
import numpy as np
HULL, DEEP, GOLD, RUNE, GLASS, STAR, WARM, SAIL, STONE, VOID, DISC, SEAM, PALE, SEAT, DARKGLASS = range(1, 16)
NX, NY, NZ = 140, 100, 110; CY, CZ = 42, 55
X, Y, Z = np.meshgrid(np.arange(NX), np.arange(NY), np.arange(NZ), indexing='ij'); zz = Z - CZ; az = np.abs(zz)
def lerp(x, pts): return np.interp(x, [p[0] for p in pts], [p[1] for p in pts])
def sweep(x): return np.where(x > 60, ((x - 60) / 46.) ** 2 * 13, ((x - 60) / 46.) ** 2 * 5)
new = lambda: np.zeros((NX, NY, NZ), np.int8)
HX, HY = 17, CY + 4; SEATS = [(78, -4), (78, 4), (71, -4), (71, 4), (64, -4), (64, 4)]

def hull():
    V = new(); x = X; yy = Y - CY - sweep(x); hw = lerp(x, [(30, 7), (42, 11), (62, 13.5), (82, 10), (98, 5), (108, 2)]); up = lerp(x, [(30, 6), (62, 7.5), (90, 5), (108, 2)]); dn = lerp(x, [(30, 6), (50, 12), (66, 13), (88, 7), (108, 2)])
    h = np.where(yy < 0, dn, up); q = (az / hw) ** 2 + np.abs(yy / h) ** 2; body = (q <= 1) & (x >= 30) & (x <= 108); V[body] = HULL; V[body & ((x - 30) % 13 == 0)] = SEAM; V[body & (yy < -dn * .45)] = DEEP
    V[body & (np.abs(yy) < 1)] = GOLD; V[body & (az < 1.5) & (yy > 0)] = GOLD; V[body & (az < 1.5) & (yy < 0)] = GOLD
    rng = random.Random(7); marks = np.zeros((NX, 7), bool)
    for a in range(34, 100, 6):
        for i in range(4):
            for j in range(5): marks[a + i, j] = rng.random() < .46
    V[body & (yy <= -3) & (yy > -8) & marks[x, np.clip((-yy - 3).astype(int), 0, 6)]] = RUNE
    for a in range(42, 76, 9): c = np.hypot(x - a, yy - 3.4); V[body & (c < 2.9) & (az > 6)] = GOLD; V[body & (c < 1.9) & (az > 6)] = WARM
    # the bridge: a hollow dome of star glass over a pit with six seats, and a small spire on top
    dy = Y - CY - 7 - sweep(x); out = ((x - 71) / 14.) ** 2 + (zz / 9.5) ** 2 + (dy / 11.) ** 2; inn = ((x - 71) / 13.) ** 2 + (zz / 8.5) ** 2 + (dy / 10.) ** 2
    dome = (out <= 1) & ~body & (dy >= 0); V[dome] = GLASS; V[dome & ((az < 1) | (np.abs(x - 71) < 1) | (dy < np.where(x > 76, .5, 1.5)))] = GOLD; V[(inn <= 1) & (dy >= 0)] = 0
    pit = (((x - 71) / 12.) ** 2 + (zz / 7.6) ** 2 <= 1) & (dy < 0) & (Y > CY + 2); V[pit] = 0; V[(((x - 71) / 12.) ** 2 + (zz / 7.6) ** 2 <= 1) & (Y == CY + 2)] = SEAM
    for sx, sz in SEATS: s = (np.abs(zz - sz) <= 2) & pit; V[s & (x >= sx - 2) & (x <= sx + 2) & (Y <= CY + 7)] = SEAT; V[s & (x == sx - 3) & (Y <= CY + 11)] = SEAT; V[s & (x == sx - 3) & (Y == CY + 11)] = GOLD
    w = pit & (x >= 81) & (x <= 82) & (Y <= CY + 7); V[w] = GOLD; V[w & (Y == CY + 7)] = RUNE
    V[(az < 1) & (np.abs(x - 71) < 1) & (dy >= 11) & (dy < 17)] = GOLD; V[(np.abs(x - 71) + az + np.abs(dy - 18)) <= 2.5] = STAR
    # the cage for the heart, at the stern
    a = np.arctan2(Y - HY, zz); cage = (np.abs(np.sqrt(((x - HX) / 17.) ** 2 + ((Y - HY) / 13.) ** 2 + (zz / 13.) ** 2) - 1) < .075); V[cage & (((a + math.pi / 8) % (math.pi / 4)) < .10) & (x < 34)] = GOLD; V[cage & (np.abs(x - HX) < 1.5)] = GOLD; V[cage & (x < 1.5)] = GOLD
    return V
def heart(k):
    V = new(); x = X; r = np.sqrt((x - HX) ** 2 + (Y - HY) ** 2 + zz ** 2)
    if k == 0: V[r <= 8] = STAR; V[(r <= 8) & (np.sin(x * .9 + Y * .5) + np.sin(Y * .8 - zz * .7) + np.sin(zz * .9 + x * .4) > .9)] = DISC
    elif k == 1:
        for i in range(3): t = i * 2 * math.pi / 3 + .5; c = np.sqrt((x - HX) ** 2 + (Y - HY - 6.5 * math.sin(t)) ** 2 + (zz - 6.5 * math.cos(t)) ** 2); V[c <= 3.9] = PALE if i else STAR
        V[r < 2] = RUNE
    else: V[r <= 5.5] = VOID; fl = np.hypot(x - HX, zz); V[(np.abs(Y - HY) < .6) & (fl > 6.3) & (fl < 10.6)] = DISC
    return V
def prow(k):
    V = new(); x = X
    if k == 0: cx, cy = 116, CY + 26; c = np.hypot(x - cx, Y - cy); moon = (c <= 14) & (np.hypot(x - cx - 5, Y - cy - 3) > 11) & (az <= 2); V[moon] = GOLD; V[moon & (np.abs(c - 12.3) < .7) & (az > 1)] = RUNE; V[(np.abs(x - cx - 4) + np.abs(Y - cy - 2) + az) <= 5] = STAR
    elif k == 1:
        V[(x >= 104) & (x <= 124) & (np.abs(Y - CY - 13 - ((x - 104) / 5.) ** 2 * .9) <= 1.5) & (az <= 1.5)] = GOLD; cx, cy = 124, CY + 15; V[(np.abs(x - cx) <= .5) & (az < 1) & (Y >= cy) & (Y <= CY + 28)] = GOLD; b = np.abs(x - cx) + az
        V[(b <= 7) & (np.abs(Y - cy) <= 6)] = GOLD; V[(b <= 7) & (np.abs(Y - cy) <= 4) & ((np.abs(x - cx) > 1) & (az > 1) | (b < 6))] = STAR
    else:
        t = (x - 98) / 26.; c = np.clip(t, 0, 1)
        for s in (-1, 1): p = (x >= 98) & (x <= 124) & (np.hypot(zz - s * (3 + 13 * np.sin(c * 2.5)), Y - CY - 10 - c * 13) <= 3.2 - 2.2 * t); V[p] = GOLD; V[p & (x >= 121)] = RUNE
    return V
def ring(k):
    V = new(); cx, R0, tl, w = ((48, 31, 0, 2.2), (64, 25, 0, 1.5))[k]; u = X - cx; rr = np.hypot(Y - CY - 2, zz); g = (np.abs(rr - R0) <= w) & (np.abs(u) <= w); V[g] = GOLD; an = np.arctan2(Y - CY - 2, zz); V[g & (rr > R0 + w - 1.6) & (((an * 14 / math.pi) % 1) < .32) & (np.abs(u) < 1)] = RUNE; return V
def sails():
    V = new()
    for s in (-1, 1):
        for base, tall, tip, x0 in ((11, 40, .55, 40), (12, 24, -.25, 52)):
            t = (s * zz - base) / 30.; c = np.clip(t, 0, 1); lift = c ** 1.5 * tall * (1 if tip > 0 else -.55); ln = 34 * (1 - c ** 1.8) + 2; f = X - x0 + t * 16; p = (t >= 0) & (t <= 1) & (np.abs(Y - CY - 2 - lift) <= .9 + c * 1.1) & (f >= -ln * .45) & (f <= ln * .55); V[p] = SAIL; V[p & ((f > ln * .55 - 2.2) | (np.abs(f) < 1))] = GOLD
    return V
def stones():
    V = new(); R = random.Random(3)
    for k in range(14):
        t = k * 2 * math.pi / 14; rad = 29 + R.uniform(-2, 3); cx = 52 + R.uniform(-12, 12); cy = CY + 2 + rad * math.sin(t) * .95; cz = rad * math.cos(t); s1 = R.uniform(3.6, 6); p = (np.abs(X - cx) / 1.5 + np.abs(Y - cy) * .85 + np.abs(zz - cz)) <= s1; V[p] = STONE; V[p & (np.abs(Y - cy) < .8)] = GOLD if k % 2 else RUNE
    return V
def drive():
    V = new(); rr = np.hypot(Y - CY - 4, zz); g = (np.abs(rr - 38) <= 2) & (np.abs(X - 20) <= 2); V[g] = PALE; V[g & (rr < 37)] = SAIL
    for k in range(5): t = k * 2 * math.pi / 5 + math.pi / 2; c = np.abs(Y - CY - 4 - 38 * math.sin(t)) + np.abs(zz - 38 * math.cos(t)) + np.abs(X - 20); V[c <= 8] = GOLD; V[(c <= 8) & (X < 18)] = VOID
    return V
def socket(k):
    """one filled socket of the drive; 0 is the one on top"""
    V = new(); t = k * 2 * math.pi / 5 + math.pi / 2; c = np.abs(Y - CY - 4 - 38 * math.sin(t)) + np.abs(zz - 38 * math.cos(t)) + np.abs(X - 20); V[(c <= 9) & (X < 18) & (c > 2)] = STAR; return V

PARTS = {'hull': hull, **{f'heart_{k}': (lambda k=k: heart(k)) for k in range(3)}, **{f'prow_{k}': (lambda k=k: prow(k)) for k in range(3)}, 'ring_0': lambda: ring(0), 'ring_1': lambda: ring(1), 'sails': sails, 'stones': stones, 'drive': drive, **{f'socket_{k}': (lambda k=k: socket(k)) for k in range(1, 5)}}
CLEAR = (GLASS,)
def mesh(V):
    """every side that can be seen, joined into rectangles of one material and one shade that stay within a tile of 16; as rows of axis*2+far, layer, a0, a1, b0, b1, material, shade"""
    S = (V > 0) & (V != GLASS); P = np.pad(S, 5); n = V.shape; rows = []
    from numpy.lib.stride_tricks import sliding_window_view as win
    for ax in range(3):
        for far in (0, 1):
            d = [0, 0, 0]; d[ax] = 1 if far else -1; sh = tuple(slice(5 + d[i], 5 + d[i] + n[i]) for i in range(3)); gl = np.pad(V == GLASS, 5)[sh]; show = (V > 0) & ~P[sh] & ~((V == GLASS) & gl)
            # how much stands around the open cell before this side: three shades of shadow
            d2 = [2 * q for q in d]; sh2 = tuple(5 + d2[i] for i in range(3)); tot = np.zeros(n, np.int16); others = [i for i in range(3) if i != ax]
            for i in range(-2, 3):
                for j in range(-2, 3): o = [d[0], d[1], d[2]]; o[others[0]] += i; o[others[1]] += j; tot += P[tuple(slice(5 + o[k], 5 + o[k] + n[k]) for k in range(3))]
            shade = np.digitize(tot, (4, 11)); shade[np.isin(V, (RUNE, STAR, WARM, DISC, GLASS, VOID))] = 0; key = np.where(show, V.astype(np.int16) * 4 + shade, 0); key = np.moveaxis(key, ax, 0)
            for L in range(key.shape[0]):
                K = key[L].copy()
                if not K.any(): continue
                for a in range(K.shape[0]):
                    b = 0
                    while b < K.shape[1]:
                        m = K[a, b]
                        if not m: b += 1; continue
                        e = b + 1
                        while e < K.shape[1] and K[a, e] == m and e % 16: e += 1
                        f = a + 1
                        while f < K.shape[0] and f % 16 and (K[f, b:e] == m).all(): f += 1
                        K[a:f, b:e] = 0; rows.append((ax * 2 + far, L + far, a, f, b, e, int(m) // 4, int(m) % 4)); b = e
    return rows
def build():
    return {k: [v for r in mesh(f()) for v in r] for k, f in PARTS.items()}
if __name__ == '__main__':
    o = build(); print({k: len(v) // 8 for k, v in o.items()}); json.dump(o, open(sys.argv[1], 'w'), separators=(',', ':')) if len(sys.argv) > 1 else None
