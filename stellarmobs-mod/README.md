# Stellar Mobs

**An original mod of the Event Horizon pack.** All rights reserved.

What lives in the Shattered Belt. The creatures, their looks, their movement and what they do were made for this mod. None of it is taken from another mod.

| | | |
|---|---|---|
| Drift Whale | friendly | Feed it Shard Dust three times, then ride it. Seats three |
| Breather | friendly | Gives you air and fills the oxygen of a Goliath Suit |
| Lumen Moth | friendly | Circles where Star Shards grow |
| Rift Stalker | hostile | Freezes while your headlamp points at it |
| Leech Mite | hostile | Bites power out of your suit; kill it to get that back |

## Working with our own mods
- **IronStar Industries (needed):** the Belt they live in, the Goliath Suit, the Star Shards and the window of the Event Horizon Guide. IronStar runs fine without this mod.
- **Starwrought (optional):** whales eat Stardust as well.

## Where things are
| | |
|---|---|
| `src/main/java/.../mob/` | one file for each creature, and `Spawns.java`: where and how often they appear |
| `src/main/java/.../client/MobArt.java` | draws and moves them |
| `design/belt_mobs.js` | their drawings; `design/serve.py` shows them in a browser and saves them |
| `gen.py` | writes the tags, drops, advancements and texts |
| `guide.py` | the chapters in the Event Horizon Guide |

## Building
Build `ironstar-mod` first: this mod compiles against its jar. `-PdwIronstar=<jar>` points at one somewhere else.
