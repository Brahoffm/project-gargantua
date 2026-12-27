# Stellar Mobs

**An original mod of the Project Gargantua pack.** All rights reserved.

What lives in the Sundered Belt and in the Deep Fault. The creatures, their looks, their movement and what they do were made for this mod. None of it is taken from another mod.

| | | |
|---|---|---|
| Drift Whale | friendly | Feed it Shard Dust three times, then ride it. Seats three |
| Breather | friendly | Gives you air and fills the oxygen of a Goliath Suit |
| Lumen Moth | friendly | Circles where Star Shards grow |
| Rift Stalker | hostile | Freezes while your headlamp points at it |
| Leech Mite | hostile | Bites power out of your suit; kill it to get that back |
| Delver | hostile, Deep Fault | Hears your drill and digs through Faultrock to get to you |
| Dripfang | hostile, Deep Fault | Drops from the ceiling; a headlamp holds it up there |
| Rubble Brute | hostile, Deep Fault | Armored in front, with its core on its back |
| The Undermaw | boss, Lake of Light | Open to double damage while its mouth is open. Its core makes the Deep Upgrade, its teeth the Umbral Cleaver |

## Working with our own mods
- **IronStar Industries (needed):** the Belt and the Deep Fault they live in, the Goliath Suit, the Star Shards and the window of the Gargantua Guide. IronStar runs fine without this mod.
- **Starwrought (optional):** whales eat Stardust as well.

## Where things are
| | |
|---|---|
| `src/main/java/.../mob/` | one file for each creature, and `Spawns.java`: where and how often they appear |
| `src/main/java/.../client/MobArt.java` | draws and moves them |
| `design/belt_mobs.js`, `design/deep_mobs.js` | their drawings; `design/serve.py` shows them in a browser and saves them |
| `gen.py` | writes the tags, drops, advancements and texts |
| `guide.py` | the chapters in the Gargantua Guide |

## Building
Build `ironstar-mod` first: this mod compiles against its jar. `-PdwIronstar=<jar>` points at one somewhere else.
