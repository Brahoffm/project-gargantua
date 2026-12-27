# IronStar Industries

**An original mod of the Project Gargantua pack.** All rights reserved.

Resource generation from the first scan to three giant machines, with its own metals, fuels, reactors and dimension.

## The Sundered Belt, our own mining world
The land, the lost islands, the ore placement and the way the Worldeater digs them were made for this mod. None of it is taken from another mod.

- **Working with other mods:** their ores are only named in our list. Each one appears when its own mod is installed, and stays that mod's work.
- **Working with our own mods:** Stellar Ores fills the islands with its metals and gems, and the ships of Star Touched hang above them. The creatures there are a mod of their own, Stellar Mobs. All three are optional.
- The islands are built from Minecraft's own blocks, next to our Belt rock.

## The Deep Fault
After three surges somebody can press *Dig deeper* on the Faultbreaker. That breaks through to a dark world in three layers, with an ore that only a headlamp shows. The machine stays movable, and when it is taken apart a hatch stays in the ground. A Descent Capsule on it, filled with Fault Fuel, is the way down. The creatures there are in Stellar Mobs; without it Cave Spiders come up the well.

## Where things are
| | |
|---|---|
| `lost.py` | the islands, their ores and what the Worldeater digs up on each |
| `src/main/java/.../world/LostOres.java` | places the ores and skips mods that aren't there |
| `src/main/java/.../world/Belt.java` | air, weight, and the way there and back |
| `src/main/java/.../world/Deep.java` | the breach, the hatch, the capsule and the rules of the Deep Fault |
| `gen.py`, `stage2.py` to `stage9.py` | write every texture, model, recipe, tag and world file |
| `guide.py` | the chapters in the Gargantua Guide |
