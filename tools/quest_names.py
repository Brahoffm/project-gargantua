"""Marks the names of things in the text of a quest, as {*:Seep Crucible}, so that a click opens the recipe window of IronStar (QuestWords.java there). The rules are those of Names.java:
ours count with a capital letter, the game's own where the name can't mean anything else, and those of other mods only in a tab about that mod, when no other mod has something of the same name.
quest_names.json holds the names the quests use. After new texts: python tools/quest_names.py <folder with the pack's mods>, then our_quests.py."""
import glob, json, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__)); FILE = os.path.join(HERE, 'quest_names.json')
OURS = set('ironstar stellarores stellarmobs starhold starwrought dwquests startouched stararmory drifterpacks conjunction starnexus starhewn hungrymimics woodworkershaven'.split())
NEVER = set('light|void|star|stars|black hole|black holes|end|air|map|soul|souls|leviathan|worldeater|faultbreaker|guide|belt|tops|ender io|compact machines|cooking for blockheads'.split('|'))
EVERYDAY = set('bite paint pipe board bucket sink plank oil plate jar silo'.split())      # words that mean nothing in particular when a sentence starts with them
SINGLE = set('coal charcoal bucket diamond emerald obsidian glowstone bookshelf gunpowder'.split())
NAMES = json.load(open(FILE, encoding='utf-8')) if os.path.exists(FILE) else {}; SEEN = {}; COUNT = [0, 0]
WORD = re.compile(r"[A-Za-z0-9'-]+")
def forms(q):
    yield q
    if q.endswith('ies'): yield q[:-3] + 'y'
    if q.endswith('es'): yield q[:-2]
    if q.endswith('s'): yield q[:-1]
def means(s, words, start, mods):
    """whether these words are the name of one thing here"""
    if s.lower() in NEVER or start and words == 1 and s.lower().removesuffix('s') in EVERYDAY: return False
    for f in forms(s.lower()):
        SEEN[f] = 1; who = set(NAMES.get(f, ())); big = s[0].isupper()
        if who & OURS and big: return True
        if 'minecraft' in who and (words > 1 or f in SINGLE): return True
        rest = who - OURS - {'minecraft'}
        if big and len(rest) == 1 and rest <= mods and (words > 1 or not start): return True
    return False
def mark(text, mods):
    """mods: whose things the tab is about. Each name once"""
    bare = re.sub(r'&[0-9a-fk-or]|\\+n', lambda m: '\0' * len(m[0]), text); w = [m.span() for m in WORD.finditer(bare)]; out, at, had, a = [], 0, set(), 0
    while a < len(w):
        for b in range(min(len(w), a + 6), a, -1):
            x, y = w[a][0], w[b - 1][1]; s = bare[x:y]
            if re.search(r"[^A-Za-z0-9' -]", s) or s.lower() in had: continue
            before = bare[:x].rstrip(' \0'); start = not before or before[-1] in '.!?:'
            if means(s, b - a, start, mods): out += [text[at:x], '{*:' + s + '}']; at = y; had.add(s.lower()); a = b; COUNT[0] += 1; break
        else: a += 1
    COUNT[1] += 1; return '\\n'.join(l.replace('{*:', '', 1).replace('}', '', 1) if l.startswith('{') and l.endswith('}') else l for l in (''.join(out) + text[at:]).split('\\n'))      # the book takes a line from { to } for something else
def learn(folder):
    """reads what everything in the pack is called"""
    import zipfile
    n = {}
    def take(d):
        for k, v in d.items():
            m = re.fullmatch(r'(item|block)\.([a-z_0-9]+)\.([a-z0-9_/]+)', k)
            if m and isinstance(v, str): n.setdefault(v.lower().strip(), set()).add(m[2])
    for f in glob.glob(folder + '/*.jar'):
        try: z = zipfile.ZipFile(f)
        except zipfile.BadZipFile: continue
        for e in z.namelist():
            if re.fullmatch(r'assets/[^/]+/lang/en_us\.json', e):
                try: take(json.loads(z.read(e).decode('utf-8-sig'), strict=False))
                except ValueError: print('cannot read', f, e)
    for f in glob.glob(HERE + '/../*/src/main/resources/assets/*/lang/en_us.json'): take(json.load(open(f, encoding='utf-8')))
    import io
    for f in glob.glob(HERE + '/../ironstar-mod/build/**/*client-extra*.jar', recursive=True) + glob.glob(os.environ.get('GAME_JAR', '')): take(json.loads(zipfile.ZipFile(f).read('assets/minecraft/lang/en_us.json')))
    assert any('minecraft' in v for v in n.values()), 'set GAME_JAR to a jar with the names of the game itself'; return {k: sorted(v) for k, v in n.items()}
if __name__ == '__main__':
    import quest_names as q, our_quests      # the one that our_quests uses
    q.NAMES.clear(); q.NAMES.update(learn(sys.argv[1])); q.SEEN.clear(); our_quests.main()
    used = {k: q.NAMES[k] for k in sorted(q.SEEN) if k in q.NAMES}; open(FILE, 'w', encoding='utf-8', newline='\n').write('{\n' + ',\n'.join(f' {json.dumps(k, ensure_ascii=False)}: {json.dumps(v)}' for k, v in used.items()) + '\n}\n'); print(len(used), 'names', q.COUNT, 'links, texts')
