# Leaving ATM10: what has to be ready first

Counted in pack version 8.8 on 2026-12-24: 506 mods, about 104,000 recipes. Nothing here has been switched yet.

## Tried for real, 2026-12-24

A separate copy of the pack ran without the eleven mods of section 2 and without their scripts and quests: 500 mod files, ours included. The other mods' settings were still those of today's pack.

- Server: starts, makes its worlds, stops. 99,156 recipes, none naming an ATM item. Metals in the ground come from Stellar Ores; yellorite and Oritech's uranium patches stay, as intended.
- Game: all 100 quest tabs can be finished and their rewards work; 170 checks of gear, machines and creative items; 403 of places to explore in a natural world. None failed.
- What it showed, and what we changed:
  - [x] Compact Machines had no rooms: they lie in a pack inside that mod which is off by itself. Star Links switches it on
  - [x] Bank tabs and the Hollow Merchant asked for ATM metals. Without those mods they ask for ours; with them nothing changes
  - [x] Painted planks, prismaglass, metro windows, menril resin, crushed coke and the Niter Bee: old names and spellings, put right in Star Links
  - [x] Seeds for Entro, Sky Steel and seven more were settings of theirs: now our own, in `next-pack/config/mysticalcustomization`
  - [x] Quests that asked for one mod's version of a shared part take any (`tools/merged_items.py`)
- Not tried: hours of play, several players at once, and the current world carried over

## Memory, 2026-12-25

All the Leaks can't come along, so Steady Star (`steady-mod/`) does that work with code of our own. Tried in the full pack on a laptop with 8 GB for the game, one world opened and left three times (`tools/steady_run.py`):

| In the menu | Without | With Steady Star |
| --- | --- | --- |
| Before the first world | 5.4 GB | 5.0 GB |
| After one | 7.1 GB, every closed world kept | 6.3 GB, none kept |
| After two | out of memory while opening the second | 6.1 GB, none kept |
| After three | | 6.6 GB, none kept |

- Where to let go is a list, `steady-mod/src/main/resources/steadystar/holders.txt`. JEI's old recipe lists, about 1.4 GB in all after three worlds, are emptied for every mod at once
- When mods change, take a snapshot of the memory with the tour and read it with `tools/HeldWorlds.java`: it names what still holds on
- Not tried: going from one server to another, `/reload` with a real game connected, and hours of play. It does not make the game load faster

**Tougher play test, 2026-12-26** (`tools/steady_run.py` with `-Dsteadystar.play=true`): up to three machines of every mod, books and bags, over 250 windows, recipe pages, 69 kinds of creatures, every dimension that is not an orbit, and three deaths, all in one session of about ten minutes.

| 8 GB for the game | Emptied only in the menu | Emptied while playing too |
| --- | --- | --- |
| First session | finished | finished, 7.5 GB at most measured |
| Second session | out of memory while travelling | finished, 7.7 GB at most measured |

- Old worlds and bodies are now also let go three seconds after changing dimension or dying, on the server's side as well
- What draws creatures and items is looked through for every mod at once (`Drawn.java`)
- While playing, one old world and up to three old bodies can still be held for a while. They did not add up in the second session, and in the menu nothing is held any more (6.1 GB after a session)
- 8 GB is tight for this pack: 10 GB or more is likely better, not measured

**On a server, 2026-12-26.** The pack starts on a normal NeoForge 21.1.268 server on the laptop, without the 18 mods that are only for the screen. Three made-up players (`ServerPlay.java`) open 342 machines, fight, travel, die twice and leave; then three `/reload`. Old players still held once all had left:

| | Without | With Steady Star |
| --- | --- | --- |
| Round 1 | 6 | 0 |
| Round 2 | 12 | 0 |

- On a server this is tidying up: the memory in use is about the same (3.0 GB after two rounds), an old player is about 1 MB. The large savings are in the game itself
- A real game joined that server three times, was shown around, died and left. In its menu nothing is held (5.5 GB). On the server up to five of its old bodies stay a while: Connectivity keeps the largest messages of the last minutes for its statistics, and they age out of there (read in its code, not waited for)
- Three `/reload` in a row leave nothing behind, but each stops the server for 10 to 70 seconds
- `gradlew runServer -PdwPack=<folder>` in `steady-mod` runs it (`-PdwRounds`, `-PdwKeep` without the cleanup, `-PdwDump`). A real game can't join that one, as mods add test blocks there: use an installed server with `-Dsteadystar.server=true -Dsteadystar.real=3`, and the tour with `-Dsteadystar.join=<host:port>`
- A sheep of Dyenamics without a colour has no drops, and the server goes down when it dies. Only seen with sheep made by our tests

To do it again: a copy of the pack without those mods, `next-pack/` laid over it, only our own `dw_*` scripts; then `gradlew runServer -PdwPack=<folder>` in `stellarores-mod` (leave out Stellar Ores itself and the mods that only draw), and the tours of Starwrought in the game.

## 1. Not ours to give away

ATM10 is All Rights Reserved for two folders, by its own LICENSE and readme files: the quests (`config/ftbquests/quests`) and the scripts (`kubejs`). A pack of our own can't contain them, so each part needs a new version of our own or gets dropped.

- [x] Main questline: Chapters 1 to 4 written (`tools/main_quests.py`)
- [x] A tab for each content mod: 70 of them, about 3,600 quests, each hanging on what it is really made from (`tools/mod_quests.py`, `tools/crafts_*.py`, `tools/quest_flow.py`)
- [x] Tabs across all mods: armor (131 quests), tools (110), weapons (127), bounties (160), building tips (93) (`tools/crafts_lists.py`)
- [x] All of it in a mod of its own, Star Charts (`charts-mod`), which puts the quests into the quest book by itself
- [x] Crafting clashes, the main job of their scripts: without them about 1,800 pairs of recipes would want the same grid. Star Links (`links-mod/`) settles all of them with 263 small files of our own, and stays off until All the Tweaks is gone. Checked against every mod's files, not yet in the game
- [x] Their about 1,700 extra recipes: none is needed. About 690 are for ATM's own things. For the handy ones Star Links has about 2,400 of our own, made by rules. Not yet in the game
- [x] One shared version of dusts, wires, silicon and the obsidian plate, ours, and merge settings of our own in `next-pack/config/almostunified`. Not yet in the game
- [ ] Extra files in `kubejs/data` (loot, ore placement, tags) and the pictures in `kubejs/assets/atm`
- [ ] Title screen, loading screen and backgrounds (`config/fancymenu`, `config/drippyloadingscreen`)
- [ ] Settings of the 500 mods: start from each mod's defaults and set what we want ourselves

### Quests: what theirs still has and ours hasn't

Compared tab by tab on 2026-12-24: theirs 4,892 quests in 67 tabs, ours 4,821 in 84.

- [x] Exploring: six tabs, 410 quests, in a section of their own (`tools/crafts_places.py`): lands, finds, the Nether, the End, other worlds, space. Only places this pack can really generate (`tools/places.json`). Never found in the test world: Small Nether Dungeon, Engineer's Tower, Arcane Library
- [x] Rewards by chance or choice (`tools/rewards.py`): 76 tables of our own (theirs 61), given 1,780 times (theirs 1,400): 1,067 random, 597 pick-one, 116 crates of three. Star Charts installs them. Installer run on a copy of the quest folder; not yet opened in the game
- [x] Thin tabs filled (`tools/crafts_more.py`), ours now and theirs: Productive Bees 217, 251; Productive Trees 180, 167; Mystical Agriculture 205 with Agradditions, 189; Draconic Evolution 133, 140; Just Dire Things 122, 154; Trinkets 91 with Relics, 50; Eternal Starlight 87, 193; Undergarden 68, 82; Apotheosis 64 with Apothic Enchanting; Bumblezone 54, 114. Not yet opened in the game. No source found for the Bay Leaf sapling, so it has no quest
- [x] First steps (`tools/crafts_first.py`): a section at the top of the book with Welcome 31, Tips and tricks 51, Backpacks 58, Furnaces 28, The kitchen 25, Graves 39, Rooms in a box 19, Pylons 13. Power (46), pipes (51), storage (29) and food (76) grew. Not yet opened in the game
- [x] Trash cans, Dimensional Storage, Dyson Cube, Compact Machines, Corail Tombstone, Ranged Pumps and the shrinking device have quests now
- [ ] Other languages: theirs is translated, ours is English only

## 2. Mods made by the ATM team

No other mod needs any of these to start.

| Mod | What goes with it | What to do |
| --- | --- | --- |
| All the Modium | Three metals, the Mining Dimension, the Other, the Beyond, teleport pads | Covered: the Shattered Belt is our mining world, with lost islands that carry the ores of the Overworld, the deep, the Nether and the End, and other mods' ores too. Our late metals replace the three. No match for the Other and the Beyond |
| All the Ores | Common ores, plates, gears, rods, hammers | Covered by our Stellar Ores (`stellarores-mod/`): every ore and ingot of theirs, ruby, peridot and cinnabar included |
| All the Compressed | Compressed blocks | Starwrought compresses cobblestone, iron, copper, gold and Stardust; others would go |
| All the Tweaks | The ATM Star and its parts | Replaced by the Cosmic Black Hole |
| Wizard Gear, Arcanist Gear | Armour for two magic mods | Goes, or we make our own |
| Potions Master | Potions that show ores | The scanners of IronStar Industries |
| ATM Compat, KubeJS Tweaks, All the Leaks | Glue, and fixes for memory leaks | All the Leaks: replaced by our Steady Star. The rest goes |
| Quests Lang Splitter | Joins our quest texts | Our own quest mod, or write the texts into one file |

KubeJS Tweaks, All the Leaks and the Lang Splitter are open (MIT), but we do without them.

## 3. Ores and metals

Other mods in the pack also have tin, lead, nickel, silver, osmium, uranium, zinc, aluminium, platinum and iridium. Their ore placement still has to be checked in a fresh world.

- [ ] Choose which mod's version of each metal everything turns into (Almost Unified)
- [x] Ruby, peridot and cinnabar ore: Stellar Ores has them. Chromium in Modern Industrialization has a recipe from ruby
- [x] Three or five dust from one ore: Mekanism has it for its own metals only, and theirs added nickel, zinc, platinum and iridium. Our Star Orrery (`machines-mod/`) does it for 22 metals of the pack: each that has raw ore and a dust of use (tried in the whole pack, 2026-12-26)
- [x] Osmium plates, needed for three Mekanism modules: Stellar Ores has them
- [x] Lumium, signalum and enderium: Stellar Ores has them

## 4. Things that would have no recipe

Worked out again on 2026-12-24 with `tools/recipe_audit.py`, which reads all 511 jars and the recipes the pack loads now. The old number (500 items) was too high: once the scripts are gone, the other mods' own recipes come back, the MekaSuit, Digital Miner, Building Gadget and RFTools Builder included.

Left without a recipe, and fine that way:
- 75 pieces of BiblioCraft furniture in ATM's woods, 6 Iron Furnaces items made of ATM's metals, 3 Theurgy sulfurs of them
- plants, crops and corals, which grow
- 13 creative items of other mods: our Chapter 4 replaces them
- Dry rubber, Withering Soul and Enderman Head: their own mods still give them (machine, wither, sword), and so do nine Forbidden Arcanus items (its forge rituals)

- [x] Gear between netherite and cosmic, for fighters and for casters: Star Armory (`armory-mod/`, built and tried in the whole pack 2026-12-24)

## 5. Our own mods still use ATM

Done 2026-12-25. The Vault, the merchant and the void metal were built and tested by themselves; their new materials are not yet tried by hand in the game.

- [x] The Vault: tab prices (`Banks.java`): Beltium, Shadesteel, Faultsteel, Cosmic Black Holes
- [x] Hollow Merchant: two gifts he seeks (`MerchantData.java`): Shadesteel and Faultsteel
- [x] Void Ingot recipe with 4x compressed obsidian: taken out. Void metal has a tool tier of its own
- [x] Skill trees: the Mining tree pays for Beltium ore, Iridium ore and Abyssite clusters. With the old names the game refused all five trees
- [x] Spawn hub: four display blocks (`make_spawnhub.py`). `server/datapacks/SpawnHub.zip` is still the live server's, with the old ones
- [ ] Our server scripts run on KubeJS itself, which may stay

## 6. The world on the server

This is the one that can't be undone. When a mod is taken out, its blocks and items disappear from the world, chests and backpacks the next time it loads.

- [ ] Decide: start a new world, or trade everyone's ATM items for ours first
- [ ] Empty the three ATM dimensions of anything players built
- [ ] Test on a copy of the world before the real one
- [ ] Full backup

## 7. The pack itself

- [ ] Name, logo, version number, and a CurseForge or Modrinth page
- [ ] Each mod's licence allows it in a pack; mods from outside the site need a look
- [ ] The installer now builds on ATM10 and has to become a full pack

## An order that works

1. Our remaining quests, and part 5, while still on ATM10
2. A test pack on one PC: the same mods without ATM's, no scripts, default settings
3. Fix what is missing there (parts 3 and 4), and test the four chapters again
4. The world, then the release
