"""Everything of the Drifter Packs that isn't code: models, pictures, windows, recipes and words, written into packs-mod.
  python tools/pack_art.py <minecraft resources jar> <folder with what ironstar-mod/design/packs.html?export and packs.html saved>
The windows come from the same drawing as the design (pack_screen_mock.py)."""
import json, os, sys
import numpy as np
sys.argv = sys.argv[:3] + ["."]; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pack_screen_mock import *
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "packs-mod", "src", "main", "resources"); A = os.path.join(RES, "assets", "drifterpacks"); D = os.path.join(RES, "data", "drifterpacks")
def put(p, o): os.makedirs(os.path.dirname(p), exist_ok=True); o.save(p, optimize=True) if isinstance(o, Image.Image) else open(p, "w", encoding="utf8", newline="\n").write(o if isinstance(o, str) else json.dumps(o, indent=1, ensure_ascii=False) + "\n")
IDS = "leather iron gold diamond netherite nightsteel tidesteel beltium faultsteel black_hole".split(); SIZE = [(9, 3), (9, 6), (12, 6), (12, 6), (12, 6)] + [(14, 6)] * 5

# ---------- models
for k, n in enumerate(IDS):
    m = json.load(open(os.path.join(SHOTS, "mesh_%d.json" % k))); put(A + "/gear/%s.json" % n, '{"texture":%s,"quads":[\n' % json.dumps(m["texture"]) + ",\n".join(json.dumps(r[:19] + r[21:], separators=(",", ":")) for r in m["parts"]["pack"]) + "]}\n")
    for g in ("", "_glow"): put(A + "/textures/gear/%s%s.png" % (n, g), Image.open(os.path.join(SHOTS, "mesh_%d%s.png" % (k, g))).convert("RGBA"))
    v = lambda r, t, s: dict(rotation=r, translation=t, scale=[s] * 3)
    put(A + "/models/item/%s_pack.json" % n, {"parent": "builtin/entity", "gui_light": "front", "textures": {"particle": "minecraft:block/" + ("brown_wool" if k == 0 else "netherite_block")}, "display": {"ground": v([0, 0, 0], [0, 3, 0], .5), "fixed": v([0, 180, 0], [0, 0, 0], 1), "head": v([0, 180, 0], [0, 13, 7], 1),
        "thirdperson_righthand": v([0, 0, 0], [0, 1, 1], .55), "thirdperson_lefthand": v([0, 0, 0], [0, 1, 1], .55), "firstperson_righthand": v([0, -20, 5], [1.1, 3.2, 1.1], .6), "firstperson_lefthand": v([0, 20, -5], [1.1, 3.2, 1.1], .6), "gui": v([12, 24, 0], [0, 0, 0], 1)}})

# ---------- the windows: a picture for each, 22 pixels larger on every side than the window itself
X = Y = 22
for k, n in enumerate(IDS):
    cols, rows = SIZE[k]; th = TH[k]; W, H = 118 + cols * 18 + 20, 244 if rows > 4 else 190; im = Image.new("RGBA", (W + 44, H + 44)); cx, cy, R = X + 57, Y + 68, 40; gx, gy = X + 118, Y + 31; iy = Y + H - 85; ix = gx + (cols * 18 - 162) // 2
    if k < 9: back(im, k, th, X, Y, W, H)
    frame(im, k, th, X, Y, W, H, 0)
    if k < 9: window(im, k, th, cx, cy, R, 0)
    for r in range(rows): [slot(im, th, gx + c * 18, gy + r * 18, k) for c in range(cols)]
    for r in range(4): [slot(im, th, ix + c * 18, iy + r * 18 + (4 if r == 3 else 0), k, True) for c in range(9)]
    put(A + "/textures/gui/%s.png" % n, im)
    if k == 9: continue
    p = Image.open(os.path.join(SHOTS, "pack_%d.png" % k)).convert("RGBA"); z = 126; q = Image.new("RGBA", (252, 252)); q.alpha_composite(p.crop((p.width // 2 - z, p.height // 2 - z, p.width // 2 + z, p.height // 2 + z))); m = Image.new("L", (252, 252)); ImageDraw.Draw(m).ellipse([1, 1, 251, 251], fill=255); a = np.asarray(q).copy(); a[..., 3] = np.minimum(a[..., 3], np.asarray(m)); put(A + "/textures/gui/window_%s.png" % n, Image.fromarray(a, "RGBA"))
# the night: mist, band and dark place round the hole; its arms and the hole itself turn in the game
W, H, hx0, hy0 = 390, 244, 57, 68; yy, xx = np.mgrid[0:H, 0:W].astype(float); Rr = np.hypot(xx - hx0, yy - hy0) + 1e-6; r = np.random.default_rng(12); cloud = np.asarray(Image.fromarray((r.random((8, 14)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), float) / 255; v = yy / H
c = np.stack([6 + 20 * v, 8 + 9 * v, 26 + 30 * v], -1); band = np.exp(-(((yy - H * .62 + (xx - W * .5) * .42) / 46) ** 2)) * (.35 + .9 * cloud); c += band[..., None] * np.array([58, 40, 96]); c *= (1 - .75 * np.exp(-(Rr / 34) ** 2))[..., None]
m = Image.new("L", (W, H)); ImageDraw.Draw(m).rounded_rectangle([0, 0, W - 1, H - 1], 10, fill=255); put(A + "/textures/gui/night.png", Image.fromarray(np.dstack([np.clip(c // 6 * 6, 0, 255), np.asarray(m)]).astype(np.uint8), "RGBA"))
N = 512; yy, xx = np.mgrid[0:N, 0:N].astype(float); xx = (xx - N / 2 + .5) * 400 / (N / 2); yy = (yy - N / 2 + .5) * 400 / (N / 2); Rr = np.hypot(xx, yy) + 1e-6; An = np.arctan2(yy, xx); arm = np.clip(np.sin(3 * An - 7 * np.log(Rr / 20 + 1)), 0, 1) ** 3 * np.exp(-Rr / 120) * np.clip(1 - Rr / 398, 0, 1); hue = (An / 6.2832 + Rr / 300) % 1
put(A + "/textures/gui/arms.png", Image.fromarray(np.dstack([np.stack([np.clip(np.abs((hue + q) % 1 * 6 - 3) - 1, .15, 1) for q in (0, 2 / 3, 1 / 3)], -1) * 255, arm * 105]).astype(np.uint8), "RGBA"))
f = Image.new("RGBA", (880, 440)); [f.paste(hole(110, 20, i / 32), (i % 8 * 110, i // 8 * 110)) for i in range(32)]; put(A + "/textures/gear/hole.png", f)

# ---------- plug-ins
PL = [("tank", 4), ("xp", 3), ("feed", 3), ("refill", 1), ("trash", 1)]; ids = lambda n, l, of: n + "_plug" + ("_%d" % l if of > 1 else "")
for n, of in PL:
    for l in range(1, of + 1): put(A + "/textures/item/%s.png" % ids(n, l, of), module(n, l)); put(A + "/models/item/%s.json" % ids(n, l, of), {"parent": "item/generated", "textures": {"layer0": "drifterpacks:item/" + ids(n, l, of)}})

# ---------- recipes
def rec(out, rows, key, up=False): put(D + "/recipe/%s.json" % out, {"type": "drifterpacks:upgrade" if up else "minecraft:crafting_shaped", "category": "equipment", "pattern": rows, "key": {a: ({"tag": b[1:]} if b[0] == "#" else {"item": b if ":" in b else "minecraft:" + b}) for a, b in key.items()}, "result": {"id": "drifterpacks:" + out, "count": 1}})
P = lambda k: "drifterpacks:%s_pack" % IDS[k]; I = lambda n: "#c:ingots/" + n
rec("leather_pack", ["SLS", "LCL", "LLL"], dict(S="string", L="leather", C="#c:chests/wooden")); rec("iron_pack", ["III", "IPI", "ICI"], dict(I=I("iron"), P=P(0), C="#c:chests/wooden"), 1); rec("gold_pack", ["GGG", "GPG", "GLG"], dict(G=I("gold"), P=P(1), L="lantern"), 1); rec("diamond_pack", ["DDD", "GPG", "DGD"], dict(D="#c:gems/diamond", G="glass", P=P(2)), 1)
rec("netherite_pack", ["ONO", "BPB", "ONO"], dict(O="obsidian", N=I("netherite"), B="blaze_rod", P=P(3)), 1); rec("nightsteel_pack", ["NEN", "NPN", "NCN"], dict(N=I("nightsteel"), E="ender_pearl", C="ironstar:core_processor", P=P(4)), 1); rec("tidesteel_pack", ["TBT", "TPT", "TBT"], dict(T=I("tidesteel"), B="bucket", P=P(5)), 1)
rec("beltium_pack", ["BSB", "BPB", "BEB"], dict(B=I("beltium"), S="ironstar:star_shard", E="ender_eye", P=P(6)), 1); rec("faultsteel_pack", ["FRF", "FPF", "FCF"], dict(F=I("faultsteel"), R="recovery_compass", C="ironstar:fault_processor", P=P(7)), 1); rec("black_hole_pack", ["VHV", "APA", "VAV"], dict(V="starwrought:void_alloy", H="starwrought:black_hole_singularity", A="starwrought:stellar_alloy", P=P(8)), 1)
Q = lambda n: "drifterpacks:" + n
rec("tank_plug_1", ["IGI", "GBG", "IRI"], dict(I=I("iron"), G="glass", B="bucket", R="#c:dusts/redstone")); rec("tank_plug_2", ["IGI", "GBG", "IGI"], dict(I=I("gold"), G="glass", B=Q("tank_plug_1"))); rec("tank_plug_3", ["IGI", "GBG", "IGI"], dict(I="#c:gems/diamond", G="glass", B=Q("tank_plug_2"))); rec("tank_plug_4", ["IGI", "GBG", "IGI"], dict(I=I("tidesteel"), G="glass", B=Q("tank_plug_3")))
rec("xp_plug_1", ["ILI", "LBL", "IRI"], dict(I=I("iron"), L="#c:gems/lapis", B="glass_bottle", R="#c:dusts/redstone")); rec("xp_plug_2", ["IEI", "EBE", "IEI"], dict(I=I("gold"), E="#c:gems/emerald", B=Q("xp_plug_1"))); rec("xp_plug_3", ["IEI", "EBE", "IEI"], dict(I=I("beltium"), E="echo_shard", B=Q("xp_plug_2")))
rec("feed_plug_1", ["ICI", "CHC", "IRI"], dict(I=I("iron"), C="golden_carrot", H="hopper", R="#c:dusts/redstone")); rec("feed_plug_2", ["ICI", "CHC", "ICI"], dict(I=I("gold"), C="golden_carrot", H=Q("feed_plug_1"))); rec("feed_plug_3", ["ICI", "CHC", "ICI"], dict(I="#c:gems/diamond", C="golden_apple", H=Q("feed_plug_2")))
rec("refill_plug", ["IRI", "HDH", "IRI"], dict(I=I("iron"), R="#c:dusts/redstone", H="hopper", D="dispenser")); rec("trash_plug", ["IRI", "CLC", "IRI"], dict(I=I("iron"), R="#c:dusts/redstone", C="cactus", L="lava_bucket"))
put(RES + "/data/curios/tags/item/back.json", {"values": [P(k) for k in range(10)]}); put(D + "/curios/entities/player.json", {"entities": ["minecraft:player"], "slots": ["back"]})

# ---------- words
L = {"itemGroup.drifterpacks": "Drifter Packs", "key.categories.drifterpacks": "Drifter Packs", "key.drifterpacks.open": "Open your pack"}
for k, n in enumerate(IDS): L["item.drifterpacks.%s_pack" % n] = NAMES[k].replace("_", " ") + " Drifter Pack"
for n, of, t in (("tank", 4, "Bigger Tanks"), ("xp", 3, "XP Tank"), ("feed", 3, "Auto Feed"), ("refill", 1, "Refill"), ("trash", 1, "Trash Filter")):
    for l in range(1, of + 1): L["item.drifterpacks." + ids(n, l, of)] = t + (" " + "I II III IV".split()[l - 1] if of > 1 else "") 
T = {"tip.slots": "%s slots", "tip.used": "%s of %s slots in use", "tip.stacks": "%s stacks fit in one slot", "tip.power": "Power: %s of %s", "tip.netherite": "Lava and fire can't burn it", "tip.nightsteel": "Loose items fly in, and it has a socket for a singularity", "tip.tidesteel": "Two tanks for liquids", "tip.beltium": "Sends its load to a linked chest: sneak and click one to link it", "tip.faultsteel": "Stays with you when you die", "tip.black_hole": "Never needs power", "tip.wear": "Sneak and use it to wear it, or on a block to put it down",
     "plug.tank": "Every tank holds %s buckets", "plug.xp": "Keeps up to %s levels of experience in the pack", "plug.feed.1": "Eats from the pack for you when you get really hungry", "plug.feed.2": "Eats whatever fills you best, without waste", "plug.feed.3": "Eats the best food at once, and keeps you full while you are hurt", "plug.refill": "Tops up the stack in your hand while you use it", "plug.trash": "Throws away the items on its list when you pick them up", "plug.trash.how": "Right-click it in the rack with an item to add it, and again to take it off", "plug.where": "Goes into the rack on the side of a Drifter Pack",
     "say.back_full": "Your back is taken", "say.linked": "Linked to %s", "say.no_link": "Sneak and click a chest with the pack to link it first", "say.link_gone": "The linked chest is gone", "say.link_full": "The chest is full", "say.no_power": "The pack is out of power", "say.sent": "Sent to the chest", "say.nothing": "There is nothing to send", "say.xp_full": "The XP Tank is full", "say.xp_none": "There is no experience to move", "say.tank_no": "That doesn't go in there",
     "ui.search": "Search...", "ui.slots": "%s slots", "ui.sort": "Sort", "ui.sort.on": "tidy", "ui.pull": "Pull", "ui.beam": "Beam", "ui.bound": "Bound", "ui.on": "on", "ui.off": "off", "ui.chest": "chest", "ui.unlinked": "link", "ui.always": "always", "ui.tier": "tier %s", "ui.xp": "XP %s", "ui.take": "take", "ui.save": "save", "ui.endless": "endless", "ui.empty": "Empty", "ui.any": "Any", "ui.lava": "Lava",
     "ui.sort.tip": "Stacks and sorts everything", "ui.pull.tip": "Loose items within 8 blocks fly into the pack", "ui.beam.tip": "Sends everything to the linked chest, from anywhere", "ui.beam.tip2": "Sneak and click a chest with the pack to link it", "ui.bound.tip": "The pack stays with you when you die", "ui.take.tip": "Takes out 5 levels", "ui.save.tip": "Puts in 5 levels", "ui.all": "Shift-click: all of it", "ui.tank": "%s: %s of %s buckets", "ui.tank.none": "Empty: room for %s buckets", "ui.tank.endless": "Water without end", "ui.tank.how": "Click with a bucket to fill or empty it", "ui.power": "Power: %s of %s", "ui.nopower": "Runs without power", "ui.stacks": "%s in this slot", "ui.rack": "Rack: a plug-in goes here", "ui.socket": "Socket: a singularity goes here",
     "core.matter": "+%s slots", "core.tidal": "Endless water, %s buckets of lava and of one other liquid", "core.light": "Charges the pack and your tools: %s power a second", "core.living": "Meals fill %s%% more, and you heal slowly", "core.soul": "%s%% more experience from what you kill"}
T.update(json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "pack_guide.json"), encoding="utf-8"))); L.update({"drifterpacks." + a: b for a, b in T.items()}); put(A + "/lang/en_us.json", L)
print("done", len(L), "words")
