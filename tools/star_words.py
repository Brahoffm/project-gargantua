"""The data of Conjunction: list of stars, models, recipes, loot, tags, words and the guide. star_art.py runs it."""
from star_art import put, A, DA, R, K
import os
Q = lambda n: n if ":" in n else "conjunction:" + n; M = lambda n: "minecraft:" + n
put(DA + "/stars.json", [{"id": k["id"], "type": k["type"], "color": k["color"], "tier": k["tier"], "make": k["make"], "count": k["count"], "drops": [list(d) for d in k["drops"]]} for k in K])

# ---------- models
def el(a, b, tex, **over): return {"from": a, "to": b, "faces": {f: {"texture": "#" + over.get(f, tex)} for f in ("up", "down", "north", "south", "east", "west")}}
T = {"particle": Q("block/tile"), **{n: Q("block/" + n) for n in ("tile", "stone", "dark", "gold", "glow")}}
put(A + "/models/block/star_tile.json", {"parent": "block/cube_all", "textures": {"all": Q("block/tile")}})
put(A + "/models/block/galaxy_heart.json", {"parent": "block/block", "textures": T, "elements": [el([0, 0, 0], [16, 16, 16], "tile"), el([3, 16, 3], [13, 17, 13], "gold"), el([4, 17, 4], [12, 19, 12], "stone"), el([5, 19, 5], [11, 20, 11], "gold"), el([6, 20, 6], [10, 21, 10], "glow"),
    *[el([x, 17, z], [x + 2, 22, z + 2], "stone", up="gold") for x in (3, 11) for z in (3, 11)]]})
put(A + "/models/block/collider.json", {"parent": "block/block", "textures": T, "elements": [el([0, 0, 0], [16, 3, 16], "dark"), el([1, 3, 1], [15, 5, 15], "tile"), el([4, 5, 4], [12, 9, 12], "stone"), el([3, 9, 3], [13, 11, 13], "gold", up="stone"), el([6, 11, 6], [10, 11.5, 10], "glow"),
    *[e for x in (0, 13) for z in (0, 13) for e in (el([x, 3, z], [x + 3, 13, z + 3], "stone"), el([x + .5, 13, z + .5], [x + 2.5, 14, z + 2.5], "gold"), el([x + 1, 14, z + 1], [x + 2, 16, z + 2], "glow"))]]})
for b in ("star_tile", "galaxy_heart", "collider"): put(A + "/blockstates/%s.json" % b, {"variants": {"": {"model": Q("block/" + b)}}}); put(A + "/models/item/%s.json" % b, {"parent": Q("block/" + b)})
for n in ["catalyst_%d" % t for t in range(1, 7)] + ["orbit_2", "orbit_3"]: put(A + "/models/item/%s.json" % n, {"parent": "item/generated", "textures": {"layer0": Q("item/" + n)}})
flat = {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [.55, .55, .55]}
put(A + "/models/item/star.json", {"parent": "builtin/entity", "gui_light": "front", "textures": {"particle": Q("item/star/bang")}, "display": {"ground": {"translation": [0, 2, 0], "scale": [.6, .6, .6]}, "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]}, "head": {"translation": [0, 13, 0], "scale": [1, 1, 1]}, "thirdperson_righthand": flat, "thirdperson_lefthand": flat, "firstperson_righthand": {"translation": [-1.5, 4.2, 0], "scale": [.2, .2, .2]}, "firstperson_lefthand": {"translation": [-1.5, 4.2, 0], "scale": [.2, .2, .2]}}})

# ---------- recipes, loot, tags
def rec(out, rows, key, n=1): put(DA + "/recipe/%s.json" % out, {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": rows, "key": {a: {"tag": b[1:]} if b[0] == "#" else {"item": b if ":" in b else M(b)} for a, b in key.items()}, "result": {"id": Q(out), "count": n}})
I = lambda n: "#c:ingots/" + n
rec("collider", ["G G", "DAD", "SSS"], dict(G=I("gold"), D="#c:gems/diamond", A="amethyst_block", S="polished_deepslate"))
rec("galaxy_heart", ["GEG", "DAD", "TBT"], dict(G=I("gold"), E="ender_pearl", D="#c:gems/diamond", A="amethyst_block", T=Q("star_tile"), B="#c:storage_blocks/gold"))
rec("star_tile", ["PPP", "PAP", "PPP"], dict(P="polished_deepslate", A="amethyst_shard"), 8)
rec("orbit_2", ["NGN", "GPG", "NGN"], dict(N="#c:gems/diamond", G="#c:storage_blocks/gold", P="ender_eye"))
rec("orbit_3", ["BTB", "TOT", "BSB"], dict(B=I("beltium"), T=I("tidesteel"), O=Q("orbit_2"), S="ironstar:star_shard"))
g = dict(G="#c:nuggets/gold")
rec("catalyst_1", [" G ", "RCR", " G "], dict(g, R="#c:dusts/redstone", C="coal")); rec("catalyst_2", ["GQG", "LAL", "GQG"], dict(g, Q="#c:gems/quartz", L="#c:gems/lapis", A="amethyst_shard")); rec("catalyst_3", ["GBG", "BSB", "GBG"], dict(G=I("gold"), B="blaze_powder", S="#c:gems/diamond"))
rec("catalyst_4", ["GPG", "SES", "GPG"], dict(G=I("gold"), P="ender_pearl", S=I("nightsteel"), E="ender_eye")); rec("catalyst_5", ["GTG", "SDS", "GTG"], dict(G=I("gold"), T=I("tidesteel"), S="ironstar:star_shard", D="dragon_breath")); rec("catalyst_6", ["GFG", "VBV", "GFG"], dict(G=I("gold"), F="ironstar:fault_shard", V="starwrought:void_matter", B=I("beltium")))
for b in ("star_tile", "collider"): put(DA + "/loot_table/blocks/%s.json" % b, {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": Q(b)}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
put(os.path.join(R, "data", "minecraft", "tags", "block", "mineable", "pickaxe.json"), {"values": [Q("star_tile"), Q("galaxy_heart"), Q("collider")]})

# ---------- words
CAT = ["Ember", "Lunar", "Solar", "Comet", "Nebula", "Void"]
L = {"itemGroup.conjunction": "Conjunction", "block.conjunction.star_tile": "Star Tile", "block.conjunction.galaxy_heart": "Galaxy Heart", "block.conjunction.collider": "Star Collider", "item.conjunction.star": "Star", "item.conjunction.orbit_2": "Second Orbit", "item.conjunction.orbit_3": "Third Orbit"}
FOR = ["Makes stars of simple things", "Makes stars of redstone, gold and the like", "Makes stars of gems and good metals", "Makes stars of netherite and strong metals", "Makes stars of the best metals", "Makes stars of anything"]
for t in range(6): L["item.conjunction.catalyst_%d" % (t + 1)] = CAT[t] + " Catalyst"; L["conjunction.catalyst.for.%d" % (t + 1)] = FOR[t]
for k in K: L["conjunction.star." + k["id"]] = k["name"]
for r, n in enumerate("Dwarf Sun Ringed_Star Giant Pulsar Quasar".split()): L["conjunction.rank.%d" % (r + 1)] = n.replace("_", " ")
W = {"star": "%s Star", "star.binary": "Binary Star of %s and %s", "catalyst.tip": "%s collisions left", "tip.rank": "%s, rank %s of 6", "tip.gives": "%s an hour: %s", "tip.pick": "Can give %s things: pick one in the Galaxy Heart", "tip.heart": "Stands in a floor of 24 Star Tiles, with 4 blocks of air above", "tip.holds": "Holds %s stars on %s orbits, and all they have shed",
     "does.wanderer": "Makes all other stars %s%% faster", "does.echo": "Copies the star before it on its orbit, at half its speed, up to rank %s", "does.wishing": "Gives %s rare gifts every day", "does.eclipse": "Shines only at night, and gives dark things",
     "say.orbit.has": "The galaxy has this orbit already", "say.orbit.first": "The second orbit comes first", "say.orbit.2": "Room for 14 stars", "say.orbit.3": "Room for 32 stars", "say.full": "Every place is taken", "say.dry": "Not a bucket's worth yet", "say.tiles": "%s tiles still missing", "say.blocked": "Something stands in the 4 blocks above the floor", "say.formed": "The galaxy stands. Use a star on it",
     "ui.shed": "Harvest", "ui.empty": "Nothing yet", "ui.hour": "%s/h", "ui.all": "The whole galaxy, an hour", "ui.none": "Put a star on an orbit", "ui.how": "Right-click a star to see it", "ui.missing": "%s Star Tiles missing", "ui.missing.how": "Use Star Tiles on the heart to lay them", "ui.blocked": "%s blocks in the way", "ui.blocked.how": "The 4 blocks above the floor must be free", "ui.locked.2": "Needs the Second Orbit", "ui.locked.3": "Needs the Third Orbit", "ui.place": "A place for a star", "ui.first": "The first orbit: stars grow twice as fast here",
     "ui.gives": "It gives", "ui.nova": "Supernova", "ui.nova.sure": "Really?", "ui.nova.tip": "Blows the star up for %s hours of its work at once: as many as it has shone here, up to %s. The star is gone, your base is safe", "ui.nova.young": "Too young: it has to shine here for an hour first. The longer it shines, the more it gives, up to %2$s hours of work", "ui.grown": "Grown %s%%", "ui.waits": "Full: it waits", "ui.day": "Waits for the night", "ui.nothing": "Has nothing to copy", "ui.left": "%s in the heart", "ui.take": "Click: a stack. Shift: to your bag", "ui.water": "Water: %s of %s buckets", "ui.lava": "Lava: %s of %s buckets", "ui.bucket": "Click with a bucket", "ui.back": "Back",
     "jei.collide": "Star Collider", "jei.gives": "What stars give", "jei.each": "%s an hour as a Dwarf", "jei.catalyst": "Uses the catalyst once"}
L.update({"conjunction." + a: b for a, b in W.items()})
G = [("start", "Your first star", 0, Q("collider"), ["collider", "galaxy_heart", "star_tile", "catalyst_1"], [
        ("Conjunction grows what you need out of *stars*. Throw 32 iron ingots at a catalyst, and what is left is a tiny Iron Star. It sheds iron forever.\n\nIt needs no power, no water and no replanting.", ["collider", "galaxy_heart"]),
        ("Put the material in one side of the *Star Collider* and a catalyst in the other. They circle, they meet, and the star falls out below.\n\nPipes can fill it: catalysts go to their own side.", ["collider", "catalyst_1"]),
        ("Place a *Galaxy Heart* and use *Star Tiles* on it: they lay themselves, 24 in all, 5 by 5 with the heart. Keep the 4 blocks above them free.\n\nThen use your star on the heart.", ["galaxy_heart", "star_tile"])]),
     ("grow", "Growing and ranks", 0, Q("catalyst_3"), [], [
        ("A star starts as *dust*, becomes an *ember*, grows *full*, and then *flares*: what it sheds flies into the heart. Then it begins again.\n\nOpen the heart to take things out. Pipes can take them too, at the heart or at any tile."),
        ("Throw two of the same star at each other for the next rank. Each gives *twice as much* as the one before.\n\nDwarf, Sun, Ringed Star, Giant, Pulsar and at last the *Quasar*, a black hole that gives 32 times as much."),
        ("Right-click a star in the heart to see what it gives and how far it has grown.\n\nThe heart keeps up to 16,384 of each thing. When there is no more room, that star waits. If you break the heart, everything stays inside.")]),
     ("orbits", "More orbits", 0, Q("orbit_2"), ["orbit_2", "orbit_3"], [
        ("A galaxy always fits in *5 by 5 by 5* blocks. It grows by orbits: 4 stars, then 14, then 32.\n\nUse the *Second Orbit* and the *Third Orbit* on the heart.", ["orbit_2", "orbit_3"]),
        ("The four stars of the *first orbit* grow twice as fast. Put your best ones there.")]),
     ("catalysts", "Catalysts", 0, Q("catalyst_6"), ["catalyst_%d" % t for t in range(1, 7)], [
        ("The better the material, the better the catalyst it needs. There are six, and a better one does all that a lesser one can.\n\nEach is good for *8 collisions*. Two stars need none.", ["catalyst_%d" % t for t in range(1, 7)]),
        ("*Ember*: coal, copper, iron, tin, zinc, aluminum and most World Stars.\n*Lunar*: redstone, lapis, quartz, gold and most metals.\n*Solar*: gems, platinum, uranium.\n*Comet*: netherite, enderium, iridium.\n*Nebula*: Tidesteel, Beltium, Star Shards.\n*Void*: Faultsteel, Stardust.")]),
     ("world", "World Stars", 1, M("grass_block"), [], [
        ("There are 12 *World Stars*, for everything that isn't ore. Each can give many things: right-click it in the heart and pick one.\n\n*Tide*: water, clay, mud, kelp, coral.\n*Frost*: every kind of ice and snow.\n*Inferno*: lava, netherrack, basalt, soul sand."),
        ("*Terra*: dirt, sand, gravel and stones.\n*Verdant*: wood, leaves, flowers, moss.\n*Harvest*: crops, fruit, sugar, honey.\n*Spore*: mushrooms and what grows in the Nether.\n*Prism*: dyes, glass, concrete."),
        ("*Geode*: amethyst, quartz, obsidian.\n*Deep*: deepslate and sculk.\n*Relic*: sherds and armor trims, slowly.\n*Ender*: end stone, chorus, purpur.\n\nWater and lava stay in the heart's tanks: click those with a bucket, or use a pipe.")]),
     ("wonder", "Wonder Stars", 1, M("nether_star"), [], [
        ("Some stars break the rules.\n\n*Binary*: throw two different ore stars of the same rank at each other. One place, both things.\n\n*Wanderer*: a comet that makes all other stars faster. Only the best one counts."),
        ("*Echo*: copies the star before it on its orbit, at half its speed.\n\n*Wishing*: rare gifts every day. Nobody knows which.\n\n*Eclipse*: shines only at night, and gives void matter and dark metals."),
        ("*Supernova*: any Quasar that sheds things can be blown up in the heart's window. You get up to *4 hours* of its work at once, as many as it has shone there, and lose the star. It breaks no blocks.")])]
book = {"name": "conjunction.guide.book", "icon": Q("galaxy_heart"), "tabs": [{"name": "conjunction.guide.tab.0", "icon": Q("galaxy_heart")}, {"name": "conjunction.guide.tab.1", "icon": M("nether_star")}], "chapters": []}
L.update({"conjunction.guide.book": "Conjunction", "conjunction.guide.tab.0": "Your galaxy", "conjunction.guide.tab.1": "Special stars"})
for i, name, tab, icon, make, pages in G:
    L["conjunction.guide." + i] = name; ps = []
    for n, p in enumerate(pages):
        p = (p, []) if isinstance(p, str) else p; key = "conjunction.guide.%s.%d" % (i, n + 1); L[key] = p[0]; ps.append({"text": key, **({"items": [Q(x) for x in p[1]]} if p[1] else {})})
    book["chapters"].append({"id": Q(i), "name": "conjunction.guide." + i, "tab": tab, "icon": icon, "blocks": [Q(x) for x in ("collider", "galaxy_heart", "star_tile")] if i == "start" else [], "pages": ps, "make": [Q(x) for x in make]})
# what has been reached; Deeds.java gives them. id: (after, icon, frame, name, text)
V = {"galaxy": (None, Q("galaxy_heart"), "goal", "A Small Galaxy", "Put a star into a finished Galaxy Heart"), "sun": ("galaxy", M("sunflower"), "task", "Sun", "Own a star of the second rank"), "giant": ("sun", M("glowstone"), "goal", "Giant", "Own a star of the fourth rank"),
     "quasar": ("giant", M("respawn_anchor"), "challenge", "Quasar", "Own a star of the sixth and last rank"), "nova": ("quasar", M("fire_charge"), "goal", "Supernova", "Blow up a Quasar"), "full": ("galaxy", Q("orbit_3"), "challenge", "Every Place Taken", "Have 32 stars in one galaxy"),
     "world": ("galaxy", M("grass_block"), "task", "A World Star", "Own a World Star"), "binary": ("galaxy", M("amethyst_cluster"), "goal", "Two in One", "Own a Binary Star"), "wonder": ("galaxy", M("nether_star"), "goal", "A Wonder Star", "Own a Wonder Star")}
for k, (up, icon, frame, name, text) in V.items():
    L["advancement.conjunction." + k] = name; L["advancement.conjunction." + k + ".text"] = text
    put(DA + "/advancement/%s.json" % k, {**({"parent": Q(up)} if up else {}), "display": {"icon": {"id": icon}, "title": {"translate": "advancement.conjunction." + k}, "description": {"translate": "advancement.conjunction." + k + ".text"}, "frame": frame, **({} if up else {"background": "minecraft:textures/block/deepslate_tiles.png"})}, "criteria": {"opened": {"trigger": "minecraft:impossible"}}})
put(A + "/guide.json", book); put(A + "/lang/en_us.json", L); print(len(K), "stars,", sum(len(k["drops"]) for k in K), "things,", len(L), "words")
