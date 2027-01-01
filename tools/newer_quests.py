"""The chapters of our newer mods: the Nexus with its Assembly Hall, Conjunction, Drifter Packs, the building blocks, Hungry Mimics and Woodworker's Haven.
our_quests.py writes them; what each part of a quest means is explained there. A better pack or plug-in counts for every one before it,
and whatever stands or shines already is found by itself (Deeds.java in both mods), so nobody has to build anything twice."""

NEXUS = {
 'start': (0, 0, [], ['ironstar:guide'], 10, [('ironstar:pressteel_plate', 8)], '&bThe Nexus', 'One tower that all your storage is linked to, and a factory beside it. The &6Gargantua Guide&r explains it under the Nexus bookmark. You need Pressteel and circuits from IronStar Industries first.', 'gear', 'controller'),
 'controller': (2, 0, ['start'], ['controller'], 100, [('ironstar:pressteel_plate', 16)], None, 'Place it with room behind it: that is where the tower goes up.', 'big'),
 'one': (4, 0, ['controller'], 'adv:starnexus:nexus_1', 500, [('dock', 4)], '&bNexus I', 'Hand in the parts on the &6Grow&r page and raise the tower. It holds 100,000 things, and needs power to take orders. Feed it Pressteel Plates and Pressure Circuits for more room.', 'gear', 'controller'),
 'dock': (4, 2, ['one'], [('dock', 2)], 100, [('ironstar:pressure_circuit', 2)], None, 'Put one on any side of a chest, drum, silo or machine. It sees by itself what it sits on.'),
 'farm': (2, 2, ['dock'], 'adv:starnexus:farm', 250, [('minecraft:hopper', 4)], '&aHarvest', 'Set a dock to &6Farm&r, and carriers bring everything from there into your Nexus.', '', 'minecraft:wheat'),
 'supply': (4, 3.5, ['dock'], 'adv:starnexus:supply', 250, [('minecraft:coal_block', 8)], '&6Never empty', 'Set a dock on a machine to &6Supply&r. Choose what it should always have, and what it makes comes back.', '', 'minecraft:furnace'),
 'million': (6, 2, ['one'], 'adv:starnexus:million', 1000, [('minecraft:diamond_block', 2)], '&eA million things', 'Keep a million things in your Nexus at once.', '', 'minecraft:chest'),

 'two': (8, 0, ['one'], 'adv:starnexus:nexus_2', 1500, [('dock', 8)], '&5Nexus II', 'Made of Nightsteel and Dusk Processors. It holds 10 million things and liquids too, can use machine recipes, and wakes the scouts and builders.', 'gear', 'ironstar:nightsteel_plate'),
 'scout': (8, 2, ['two'], 'adv:starnexus:scout', 500, [('minecraft:ender_pearl', 8)], '&3Over there', 'Pick a building or a biome on the &6Scouts&r page. A scout finds the nearest one.', '', 'minecraft:filled_map'),
 'gate': (8, 3.5, ['scout'], 'adv:starnexus:gate', 1000, [('minecraft:obsidian', 16)], '&5A very small portal', 'Build a portal for the scouts on a corner of the tower, to the Nether or the End. You will not fit through.', '', 'minecraft:crying_obsidian'),
 'scanner': (10, 2, ['two'], ['scanner'], 250, [('minecraft:bricks', 64)], None, 'Click two corners of a building, then sneak and click to save it.'),
 'builder': (10, 3.5, ['scanner'], 'adv:starnexus:builder', 1000, [('minecraft:smooth_stone', 64)], '&aTwice as nice', 'Press &6Place&r, click where the building should stand, and let the builders finish it. They use the blocks in your Nexus.', 'big', 'minecraft:bricks'),
 'three': (14, 0, ['two'], 'adv:starnexus:nexus_3', 5000, [('starwrought:star_core', 4)], '&dNexus III', 'Void Alloy, Core Processors and one of all five singularities. It starts at a billion things, and every singularity you feed it makes more room.', 'gear', 'starwrought:void_alloy'),
 'billion': (16.5, 0, ['three'], 'adv:starnexus:billion', 10000, [('minecraft:nether_star', 4)], '&6A billion things', 'Keep a billion things in your Nexus at once. Nobody will count them.', 'big', 'minecraft:ender_chest'),

 'hall': (0, 7, ['one'], ['hall'], 250, [('ironstar:rigsteel_plate', 32)], '&6The Assembly Hall', 'The desk of a factory run by drones. Place it near your Nexus: a blue outline shows where the hall will stand.', 'gear'),
 'hall_one': (2, 7, ['hall'], 'adv:starnexus:hall_1', 750, [('pattern', 4)], '&6Hall I', 'Hand in the parts on the &6Build and grow&r page. Then choose something to build and watch it take shape on the pad.', 'big', 'hall'),
 'pattern': (4, 7, ['hall_one'], ['pattern'], 50, [], None, 'Click a machine or a finished multiblock of another mod with it, then put it into the hall.'),
 'chip': (6, 7, ['pattern'], 'adv:starnexus:chip', 1000, [('blank_chip', 2)], '&bIt learns', 'The drones turn a pattern into a machine chip, out of the real parts of that machine and a Blank Chip. Now the hall can do its recipes.', 'big', 'blank_chip'),
 'chips': (8, 7, ['chip'], 'adv:starnexus:chips', 2500, [('blank_chip', 4)], '&bA full rack', 'Eight different machine chips in one hall.', '', 'blank_chip'),
 'hall_two': (6, 5.5, ['hall_one', 'two'], 'adv:starnexus:hall_2', 2000, [('ironstar:nightsteel_plate', 16)], '&5Hall II', 'Three pads, each making 1,024 at a time. It needs Nexus II.', 'big', 'hall'),
 'hall_three': (12, 5.5, ['hall_two', 'three'], 'adv:starnexus:hall_3', 7500, [('starwrought:void_alloy', 8)], '&dHall III', 'Eight pads, each making 32,768 at a time. It needs Nexus III.', 'gear', 'hall'),

 'rune': (4, 9.5, ['hall_one'], ['blank_rune'], 100, [('minecraft:amethyst_shard', 16)], '&dRunes', 'The Rune Pod does the rituals of magic mods. It starts with Blank Runes.'),
 'pod': (6, 9.5, ['rune'], 'adv:starnexus:pod_1', 1000, [('blank_rune', 1)], '&dThe Rune Pod', 'Build it on the &6Rune Pod&r page of the hall. It joins the right side, and its drones dress for the job.', 'gear', 'minecraft:amethyst_cluster'),
 'circuit': (8, 9.5, ['pod'], [('any rune_source rune_blood rune_starlight rune_aura rune_spirit rune_alchemy', 1)], 500, [('minecraft:lapis_block', 4)], '&dA rune circuit', 'One for each kind of magic. Each is made from the things of its own mod. Any of the six will do.', '', 'rune_source'),
 'at_work': (10, 9.5, ['circuit'], 'adv:starnexus:rune', 1000, [('minecraft:experience_bottle', 16)], '&dNo power needed', 'Put a rune circuit into the pod. It fills up with its own magic out of your Nexus.', '', 'rune_starlight'),
 'pod_two': (10, 8, ['at_work', 'hall_two'], 'adv:starnexus:pod_2', 2500, [('blank_rune', 2)], '&5Rune Pod II', 'Room for four runes, and three rituals at once.', '', 'minecraft:amethyst_cluster'),
 'pod_three': (14, 8, ['pod_two', 'hall_three'], 'adv:starnexus:pod_3', 7500, [('minecraft:nether_star', 2)], '&dRune Pod III', 'Room for all six runes, and eight rituals at once.', 'big', 'minecraft:amethyst_cluster'),
 'all_runes': (16.5, 8, ['pod_three'], 'adv:starnexus:runes', 10000, [('minecraft:netherite_ingot', 4)], '&6Every magic there is', 'All six rune circuits at work in one pod.', 'gear', 'rune_alchemy'),
}

def shine(kind, rank, twin=''): return f'conjunction:star {{"conjunction:star": {{ kind: "{kind}", rank: {rank}{chr(44) + " twin: " + chr(34) + twin + chr(34) if twin else ""} }}}}'      # a star as a picture: it has to say which
CATALYST = 'any ' + ' '.join(f'catalyst_{n}' for n in range(1, 7))
STARS = {
 'start': (0, 0, [], ['ironstar:guide'], 10, [('minecraft:amethyst_shard', 8)], '&dConjunction', 'Grow what you need out of tiny stars. No power, no water, no replanting. The &6Gargantua Guide&r has its chapters.', 'gear', 'galaxy_heart'),
 'collider': (2, 0, ['start'], ['collider'], 100, [('minecraft:coal', 16)], None, 'The material goes in one side and a catalyst in the other. They circle, they meet, and a star falls out.', 'big'),
 'catalyst': (2, 1.5, ['start'], [(CATALYST, 1)], 50, [('minecraft:raw_iron', 16)], 'Ember Catalyst', 'Good for 8 collisions. It makes stars of coal, copper, iron and most of the World Stars. Any better catalyst will do too.', '', 'catalyst_1'),
 'first': (4, 0, ['collider', 'catalyst'], ['star'], 250, [('minecraft:iron_block', 4)], '&6Your first star', 'Try 32 iron ingots and an Ember Catalyst. Any star will do.', 'big', shine('iron', 1)),
 'tiles': (4, 1.5, ['start'], [('star_tile', 24)], 50, [('star_tile', 8)], None, 'The floor of a galaxy takes 24 of them.'),
 'heart': (6, 1.5, ['tiles'], ['galaxy_heart'], 250, [('star_tile', 8)], None, 'Place it and use the tiles on it: they lay themselves, 5 by 5. Keep the 4 blocks above them free.'),
 'galaxy': (6, 0, ['first', 'heart'], 'adv:conjunction:galaxy', 500, [('minecraft:gold_block', 2)], '&dA small galaxy', 'Use a star on the finished heart. It grows, flares, and what it sheds waits inside. Pipes can take it out.', 'gear', 'galaxy_heart'),

 'sun': (8.5, -1.5, ['galaxy'], 'adv:conjunction:sun', 250, [('catalyst_1', 1)], '&eSun', 'Throw two of the same star at each other. The next rank gives twice as much.', '', shine('iron', 2)),
 'giant': (10.5, -1.5, ['sun'], 'adv:conjunction:giant', 1000, [('catalyst_2', 1)], '&6Giant', 'The fourth rank gives eight times as much. That is eight Dwarfs in one.', '', shine('iron', 4)),
 'quasar': (12.5, -1.5, ['giant'], 'adv:conjunction:quasar', 5000, [('catalyst_4', 1)], '&5Quasar', 'The sixth and last rank, a black hole that gives 32 times as much.', 'gear', shine('iron', 6)),
 'nova': (14.5, -1.5, ['quasar'], 'adv:conjunction:nova', 2500, [('minecraft:firework_rocket', 64)], '&cSupernova', 'Blow up a Quasar in the window of the heart. It gives up to four hours of its work at once, and then it is gone. Let it shine there first.', 'big', 'minecraft:fire_charge'),

 'orbit_two': (8, 1.5, ['galaxy'], [('any orbit_2 orbit_3', 1)], 500, [('minecraft:diamond_block', 1)], 'Second Orbit', 'Use it on the heart. Now 14 stars fit, and the whole thing stays as small as it was.', '', 'orbit_2'),
 'orbit_three': (10, 1.5, ['orbit_two'], ['orbit_3'], 2000, [('ironstar:star_shard', 8)], None, 'The last orbit, for 32 stars. It takes Tidesteel, Beltium and Star Shards.', 'big'),
 'full': (12, 1.5, ['orbit_three'], 'adv:conjunction:full', 10000, [('minecraft:nether_star', 4)], '&dEvery place taken', 'One galaxy with 32 stars.', 'gear', 'galaxy_heart'),

 'two': (4, 4, ['catalyst'], [('any catalyst_2 catalyst_3 catalyst_4 catalyst_5 catalyst_6', 1)], 100, [('minecraft:redstone_block', 4)], 'Lunar Catalyst', 'For redstone, lapis, quartz, gold and most metals.', '', 'catalyst_2'),
 'three': (6, 4, ['two'], [('any catalyst_3 catalyst_4 catalyst_5 catalyst_6', 1)], 250, [('minecraft:diamond', 8)], 'Solar Catalyst', 'For gems, platinum and uranium.', '', 'catalyst_3'),
 'four': (8, 4, ['three'], [('any catalyst_4 catalyst_5 catalyst_6', 1)], 500, [('minecraft:netherite_scrap', 2)], 'Comet Catalyst', 'For netherite, enderium and iridium.', '', 'catalyst_4'),
 'five': (10, 4, ['four'], [('any catalyst_5 catalyst_6', 1)], 1000, [('ironstar:star_shard', 4)], 'Nebula Catalyst', 'For Tidesteel, Beltium and Star Shards.', '', 'catalyst_5'),
 'six': (12, 4, ['five'], ['catalyst_6'], 2500, [('starwrought:void_matter', 8)], None, 'For Faultsteel and Stardust. The best one does everything.', 'big'),

 'world': (4.5, -2, ['galaxy'], 'adv:conjunction:world', 250, [('minecraft:bone_block', 8)], '&aA World Star', 'For wood, stone, water, crops, dyes and more. Right-click it in the heart and choose what it gives.', '', 'minecraft:grass_block'),
 'binary': (6, -2.25, ['galaxy'], 'adv:conjunction:binary', 500, [('minecraft:emerald_block', 2)], '&bTwo in one', 'Throw two different ore stars of the same rank at each other. One place, both things.', '', shine('diamond', 1, 'gold')),
 'wonder': (7.5, -2.75, ['galaxy'], 'adv:conjunction:wonder', 1000, [('minecraft:experience_bottle', 16)], '&dA Wonder Star', 'Some stars break the rules. The Wanderer makes the others faster, the Echo copies its neighbour, and nobody knows what the Wishing Star will give.', 'big', 'minecraft:nether_star'),
}

ORDER = 'leather iron gold diamond netherite nightsteel tidesteel beltium faultsteel black_hole'.split()
def pack(n): return f'{ORDER[n]}_pack' if n == 9 else ('any ' + ' '.join(f'{m}_pack' for m in ORDER[n:]), 1)
def plug(k, n, top): return f'{k}_plug_{n}' if n == top else ('any ' + ' '.join(f'{k}_plug_{m}' for m in range(n, top + 1)), 1)
PACKS = {
 'start': (0, 0, [], [pack(0)], 50, [('minecraft:leather', 8)], '&6Leather Drifter Pack', 'Your first bag of its own space, with 27 slots. Sneak and use it in the air to put it on your back. &6Shift + B&r opens it there. Sneak and use it on a block to put it down like a chest.', 'gear', 'leather_pack'),
 'iron': (2, 0, ['start'], [pack(1)], 50, [('minecraft:iron_ingot', 8)], 'Iron Drifter Pack', 'Each pack is made from the one before, and everything inside stays inside. Every step adds 27 slots.', '', 'iron_pack'),
 'gold': (4, 0, ['iron'], [pack(2)], 100, [('minecraft:gold_ingot', 8)], 'Gold Drifter Pack', 'From here on you can search it.', '', 'gold_pack'),
 'diamond': (6, 0, ['gold'], [pack(3)], 250, [('minecraft:diamond', 4)], 'Diamond Drifter Pack', '108 slots, and nowhere near the end.', '', 'diamond_pack'),
 'netherite': (8, 0, ['diamond'], [pack(4)], 500, [('minecraft:netherite_scrap', 2)], 'Netherite Drifter Pack', 'Fire and lava can no longer hurt it.', 'big', 'netherite_pack'),
 'nightsteel': (10, 0, ['netherite'], [pack(5)], 750, [('minecraft:ender_pearl', 16)], '&5Nightsteel Drifter Pack', 'The first star pack. It runs on power, each slot holds 2 stacks, and loose items within 8 blocks fly in.', 'gear', 'nightsteel_pack'),
 'tidesteel': (12, 0, ['nightsteel'], [pack(6)], 1000, [('minecraft:sponge', 2)], '&bTidesteel Drifter Pack', '4 stacks to a slot, and two tanks for liquids. Click one with a bucket.', '', 'tidesteel_pack'),
 'beltium': (14, 0, ['tidesteel'], [pack(7)], 2000, [('minecraft:ender_chest', 1)], '&6Beltium Drifter Pack', '8 stacks to a slot. Sneak and use it on a chest to link them: one press sends your load there, from anywhere.', '', 'beltium_pack'),
 'faultsteel': (16, 0, ['beltium'], [pack(8)], 3000, [('minecraft:totem_of_undying', 1)], '&aFaultsteel Drifter Pack', '16 stacks to a slot, and it stays with you when you die, with everything in it.', 'big', 'faultsteel_pack'),
 'black_hole': (18.5, 0, ['faultsteel'], [pack(9)], 10000, [('minecraft:nether_star', 4)], '&dBlack Hole Drifter Pack', '270 slots of 64 stacks. It does everything the others do, and never needs power.', 'gear'),

 'plugs': (2, 2, ['start'], [('any ' + ' '.join([f'tank_plug_{n}' for n in range(1, 5)] + [f'{k}_plug_{n}' for k in ('xp', 'feed') for n in range(1, 4)] + ['refill_plug', 'trash_plug']), 1)], 50, [('minecraft:redstone', 16)], '&6Plug-ins', 'They go into the rack on the right side of the window. The first packs have one socket, the last ones five. Any plug-in will do.', 'big', 'refill_plug'),
 'feed': (4, 3, ['plugs'], [plug('feed', 1, 3)], 50, [('minecraft:golden_carrot', 8)], 'Auto Feed I', 'Eats from the pack when you are hungry. It leaves your golden apples alone.', '', 'feed_plug_1'),
 'feed_top': (6, 3, ['feed'], [plug('feed', 3, 3)], 500, [('minecraft:golden_carrot', 32)], None, 'The best of its kind.'),
 'xp': (4, 4.5, ['plugs'], [plug('xp', 1, 3)], 50, [('minecraft:experience_bottle', 8)], 'XP Tank I', 'Save your levels before a dangerous trip, and take them back later.', '', 'xp_plug_1'),
 'xp_top': (6, 4.5, ['xp'], [plug('xp', 3, 3)], 500, [('minecraft:experience_bottle', 32)], None, 'The biggest XP tank there is.'),
 'tank': (4, 6, ['plugs'], [plug('tank', 1, 4)], 50, [('minecraft:bucket', 4)], 'Bigger Tanks I', 'For packs with tanks. Each one now holds 64 buckets.', '', 'tank_plug_1'),
 'tank_top': (6, 6, ['tank'], [plug('tank', 4, 4)], 1000, [('minecraft:sponge', 2)], None, 'Each tank now holds 512 buckets.'),
 'refill': (2, 4, ['plugs'], ['refill_plug'], 100, [('minecraft:torch', 64)], None, 'Tops up the stack in your hand while you build.'),
 'trash': (0.25, 3.5, ['plugs'], ['trash_plug'], 100, [('minecraft:cactus', 4)], None, 'Destroys what you don\'t want as you pick it up. Hold an item and right-click the filter to put it on the list.'),
 'core': (12, 2, ['nightsteel'], 'check', 0, [], '&dA star in your bag', 'The round socket of a star pack takes a singularity from Starwrought. Matter adds slots, Light makes power, Tidal brings water that never runs out, Living heals, and Soul gives more experience. Tick this once you have put one in.', 'big', 'starwrought:matter_singularity'),
}

ROCKS = 'meteorite beltrock corestone faultrock hushstone husk_concrete tarcrete tarstone twinstone'.split()
LIT = ROCKS + ['bog', 'cinder', 'husk']
METALS = 'aluminum brass bronze constantan electrum enderium invar iridium lead lumium nickel osmium platinum signalum silver steel tin uranium zinc'.split()
GEMS = 'charcoal cinnabar fluorite peridot ruby salt sapphire silicon sulfur'.split()
some = lambda names, form, count: ('any ' + ' '.join(form % n for n in names), count)
BLOCKS = {
 'start': (0, 0, [], 'check', 0, [], '&6Built from the stars', '312 building blocks, made of our own stones, metals and gems. Cut them in a &6Stonecutter&r or with Rechiseled\'s chisel, and change them back whenever you like. Tick this to begin.', 'gear', 'chiseled_meteorite'),
 'bricks': (2, 0, ['start'], [some(ROCKS, '%s_bricks', 64)], 100, [('minecraft:stonecutter', 1)], 'Brick by brick', 'A stack of bricks from any of our stones. Meteorite, Beltrock and Faultrock are good ones to start with.', '', 'meteorite_bricks'),
 'smooth': (4, -1.5, ['bricks'], [some(LIT, 'smooth_%s_bricks', 64)], 100, [('minecraft:scaffolding', 32)], 'Smooth bricks', 'The same bricks with a finer finish. They have stairs, slabs and walls too.', '', 'smooth_meteorite_bricks'),
 'pillar': (4, 0, ['bricks'], [some(LIT, '%s_pillar', 16)], 100, [('minecraft:scaffolding', 32)], 'Pillars', 'They stand up or lie down, the way you place them.', '', 'meteorite_pillar'),
 'chiseled': (4, 1.5, ['bricks'], [some(ROCKS, 'chiseled_%s', 8)], 100, [('minecraft:scaffolding', 32)], 'Chiseled', 'Every stone has a picture of its own.', '', 'chiseled_corestone'),
 'lit': (6, 0, ['bricks'], [some(LIT, 'starlit_%s_bricks', 16)], 250, [('minecraft:glowstone', 16)], '&eStar-lit', 'Bricks with a little star inside. They light up a room without a lamp in sight.', 'big', 'starlit_meteorite_bricks'),
 'metal': (2, 2.5, ['start'], [some(METALS, '%s_tiles', 32)], 250, [('minecraft:iron_block', 4)], '&bMetal tiles', 'Any metal you have too much of makes a fine floor.', '', 'steel_tiles'),
 'gem': (4, 3, ['metal'], [some(GEMS, '%s_bricks', 32)], 250, [('minecraft:amethyst_block', 8)], '&dGem bricks', 'Ruby, sapphire, peridot, or plain charcoal.', '', 'ruby_bricks'),
 'rich': (6, 3, ['metal'], [some(['iridium', 'enderium', 'platinum'], 'chiseled_%s', 16)], 1000, [('minecraft:diamond_block', 2)], '&6Showing off', 'Sixteen chiseled blocks of iridium, enderium or platinum.', 'big', 'chiseled_iridium'),
}

POTS = 'copper ember frost moon honey cloud'.split()
MIMICS = {
 'start': (0, 0, [], ['copper_pot'], 50, [('kitchen_knife', 1)], '&6Hungry Mimics', 'It has fangs, a long tongue, and it wants to be fed. Place it on a heat source such as a campfire. The &6Book&r button in its window shows every recipe.', 'gear'),
 'pouch': (2, 1.5, ['start'], ['garden_pouch'], 50, [('minecraft:bone_meal', 16)], None, 'Break grass until you find one. Inside is something to plant.'),
 'dishes': (2, -1.5, ['start'], ['plate', 'mug', 'jar'], 50, [('minecraft:bowl', 8)], 'Setting the table', 'Each meal wants its own dish: a plate, a bowl, a mug or a jar.', '', 'plate'),
 'bases': (4, -1.5, ['dishes'], ['broth', 'tomato_sauce', 'oil'], 100, [('minecraft:milk_bucket', 1)], 'What it swims in', 'A meal also wants a base, such as water, milk, broth, tomato sauce or oil.', '', 'broth'),
 'stew': (4, 0, ['start'], ['beef_stew'], 100, [('minecraft:beef', 16)], None, 'Three beef, two potatoes, two carrots, an onion and garlic, in broth and a bowl. Every wrong or missing bite costs quality.', 'big'),
 'slop': (4, 1.5, ['start'], ['mystery_slop'], 50, [], None, 'Get a recipe very wrong. Everyone does it once.'),
 'perfect': (6, 0, ['stew', 'bases'], ['with beef_stew {"hungrymimics:quality": 4}'], 500, [('minecraft:golden_carrot', 16)], '&6Perfect!', 'A Perfect Beef Stew. Beef is the favorite of the Copper Pot, and its favorite makes a meal one quality better.', 'gear', 'beef_stew'),
 'pots': (8, 0, ['perfect'], [f'{p}_pot' for p in POTS[1:]], 500, [('ember_pepper', 2), ('frostmint', 2), ('moonmelon', 2), ('honeybell', 2), ('cloudcap', 2)], 'The whole family', 'Ember, Frost, Moon, Honey and Cloud. Each loves something else.', 'big', 'ember_pot'),
 'special': (8, 1.5, ['pots'], ['fiery_ember_pasta', 'iced_frostmint_tea', 'moonmelon_sorbet', 'honeybell_glazed_chicken', 'cloudcap_risotto'], 1000, [('minecraft:golden_apple', 8)], '&dFood with an effect', 'One meal from each of the five special plants.', '', 'moonmelon_sorbet'),
 'feast': (10, 0, ['pots'], ['pasta_with_sauce_and_meatballs', 'seafood_paella', 'bacon_cheeseburger', 'garden_salad', 'blueberry_pancakes', 'strawberry_shortcake', 'hot_chocolate'], 2000, [('minecraft:enchanted_golden_apple', 1)], '&6A feast', 'Invite everyone.', 'gear', 'strawberry_shortcake'),

 'brewer': (0, 5, ['start'], ['blaze_brewer'], 100, [('minecraft:glass_bottle', 16)], '&cThe Blaze Brewer', 'Feed him 3 to 5 ingredients and he spits out a potion. Press &6Push!&r while he grunts to grow his fire.', 'gear'),
 'flask': (2, 5, ['brewer'], ['big_flask'], 100, [('minecraft:honey_bottle', 4)], None, 'Holds eight drinks of one potion.'),
 'miner': (4, 4.25, ['brewer'], ['with minecraft:potion {"hungrymimics:brew": "miners_brew"}'], 1000, [('minecraft:diamond', 8)], '&bMiner\'s Brew', 'Mix a Perfect Haste with a Perfect Night Vision: ores nearby glow through the walls. There are eight of these special mixtures.', 'big', 'minecraft:diamond_ore'),
 'wind': (4, 5.75, ['brewer'], ['with minecraft:potion {"hungrymimics:brew": "second_wind"}'], 1000, [('minecraft:golden_apple', 4)], '&eSecond Wind', 'Mix a Perfect Golden Heart with a Perfect Healing. It saves you from death once.', 'big', 'minecraft:totem_of_undying'),

 'book': (0, 8, ['start'], ['spellbook'], 250, [('minecraft:lapis_block', 2)], '&5The Spellbook', 'It eats enchanted gear and books, and keeps the enchantments as pages. Keep it fed: a hungry book gives weaker ones.', 'gear'),
 'fuse': (2, 8, ['book'], 'check', 0, [], '&5Two become one', 'Click two equal pages, and they fuse into one that is a level higher. Tick this once you have done it.', '', 'minecraft:enchanted_book'),
 'odd': (4, 7.25, ['fuse'], 'check', 0, [], '&dOdd couples', 'Three unlikely pairs make an enchantment that nothing else gives. Tick this once you have found one.', '', 'minecraft:enchanted_book'),
 'living': (4, 8.75, ['fuse'], 'check', 0, [], '&4It bites', 'Gear with a level XII enchantment comes alive, and grows fangs. Going that far only works while the book is Stuffed. Tick this once yours is alive.', 'big', 'minecraft:netherite_sword'),
}

HAVEN = {
 'start': (0, 0, [], ['hand_saw', 'sawhorse'], 50, [('minecraft:oak_log', 16)], '&6Woodworker\'s Haven', '142 pieces of furniture, all built by hand. It begins with a Hand Saw and a Sawhorse.', 'gear', 'hand_saw'),
 'plank': (2, 0, ['start'], [('plank', 8)], 50, [('minecraft:oak_log', 16)], 'Sawing', 'Put a log on the Sawhorse and use the saw. One log gives 8 planks, in the look of that wood.', '', 'plank'),
 'bench': (2, 1.5, ['start'], ['carpenters_bench'], 50, [('minecraft:birch_log', 16)], None, 'This is where planks become parts.'),
 'tools': (4, 1.5, ['bench'], ['hand_plane', 'chisel', 'mallet'], 100, [('minecraft:iron_ingot', 8)], 'A full toolbox', 'The plane makes boards, the chisel turns legs, and the mallet joins boards into fronts.', '', 'mallet'),
 'parts': (6, 0, ['plank', 'tools'], [('board', 4), ('leg', 4), ('front', 2)], 100, [('minecraft:white_wool', 16)], 'Good parts', 'Boards, turned legs and joined fronts, from any wood you like.', '', 'leg'),
 'book': (6, 1.5, ['bench'], ['pattern_book'], 50, [('minecraft:paper', 16)], None, 'Choose a piece, then use the book on the ground. A see-through outline shows where it will stand.'),
 'build': (8, 0, ['parts', 'book'], 'check', 0, [], '&6Three taps', 'Fit the parts into the outline, then tap it three times with the mallet. Your first piece of furniture stands. Tick this once it does.', 'gear', 'dining_chair'),
 'fabric': (10, -1.5, ['build'], [('cloth', 4)], 50, [('minecraft:string', 16)], None, 'For cushions and covers, in 16 colors. Use it on finished furniture to change the color.'),
 'fittings': (10, 0, ['build'], [('fitting', 4)], 50, [('minecraft:gold_ingot', 8)], None, 'Handles, feet and frames, in five metals.'),
 'top': (10, 1.5, ['build'], ['top'], 100, [('minecraft:quartz_block', 8)], None, 'Marble or stone, for counters and tables.'),
 'light': (12, -1.5, ['fabric'], ['bulb'], 100, [('minecraft:glowstone_dust', 16)], None, 'For lamps, mirrors and chandeliers.'),
 'works': (12, 1.5, ['top'], ['works', 'enamel'], 100, [('minecraft:redstone', 32)], 'For the kitchen', 'Clockworks and enamel go into stoves, fridges and tubs.', '', 'works'),
 'rooms': (14, 0, ['fittings', 'light', 'works'], 'check', 0, [], '&dHome, sweet home', 'Furnish a bedroom, a living room, a kitchen and a bathroom. Then invite someone over. Tick this when you are happy with it.', 'gear', 'king_bed'),
}

# tab: (title, icon, quests), in the order of the book
ALL = {'starnexus': ('The Nexus', 'controller', NEXUS), 'conjunction': ('Conjunction', 'galaxy_heart', STARS), 'drifterpacks': ('Drifter Packs', 'black_hole_pack', PACKS),
       'starhewn': ('Building Blocks', 'chiseled_meteorite', BLOCKS), 'hungrymimics': ('Hungry Mimics', 'copper_pot', MIMICS), 'woodworkershaven': ("Woodworker's Haven", 'mallet', HAVEN)}
FOLDERS = {'starnexus': 'nexus-mod', 'conjunction': 'stars-mod', 'drifterpacks': 'packs-mod', 'starhewn': 'hewn-mod', 'hungrymimics': 'hungrymimics-mod', 'woodworkershaven': 'woodworkershaven-mod'}
