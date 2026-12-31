package com.daworld.hungrymimics;

/** What there is to eat and to cook. */
final class Lists {
    /** name | v: vanilla has it, c: a crop and the age it goes back to when picked, t: a little tree, m: made or caught | how the pot eats it | color | hunger when eaten raw */
    static final String INGREDIENTS = """
            pasta|m|pasta|ffd050|0
            rice|c0|rice|fff6dc|0
            meatball|m|meat|ab4d26|0
            chicken|v|chick|e2782a|0
            egg|v|egg|ffa000|0
            tomato|c4|tomato|fd1f13|2
            onion|c0|onion|e570b2|2
            bell_pepper|c4|pepper|fa1b15|2
            garlic|c0|garlic|f3e8da|1
            basil|c4|basil|4ecd42|1
            cheese|m|cheese|ffce28|3
            strawberry|c4|straw|d92328|3
            potato|v|pepper|eaac5f|0
            sweet_potato|c0|pepper|e2553c|2
            carrot|v|pepper|bf5300|2
            corn|c0|star|e9b91c|2
            mushroom|v|straw|cc895c|0
            spinach|c0|basil|269128|2
            lettuce|c0|pepper|a2f658|2
            cucumber|c4|pepper|49aa43|2
            avocado|t|honey|b7b552|3
            black_beans|c4|rice|372641|0
            beef|v|meat|c03a30|0
            bacon|m|straw|b32d2a|1
            fish|v|chick|78aac8|0
            shrimp|m|straw|e3654c|1
            tofu|m|cocoa|fff6dc|0
            flour|m|cloudc|fffaf0|0
            bread|v|basil|f39d4a|0
            butter|m|cocoa|ffe668|0
            sugar|v|plum|cbc7ca|0
            vanilla|c4|plum|f4d99b|0
            soy_sauce|m|garlic|843c32|0
            ginger|c0|garlic|fac776|0
            lemon|t|tomato|ffda26|1
            apple|v|pepper|ff2724|0
            banana|t|straw|ffd029|3
            blueberry|c4|tomato|4256cb|3
            coconut|t|star|7b5640|3
            peanut|c0|star|f3b668|2
            chili_pepper|c4|ember|ec0508|1
            broccoli|c0|pepper|4cb540|2
            peas|c4|pepper|6ed239|2
            pumpkin|v|pepper|ff8e17|0
            leek|c0|onion|4b903f|1
            celery|c0|pepper|78c34a|2
            cabbage|c0|pepper|91e492|2
            zucchini|c4|pepper|4f9635|2
            eggplant|c4|pepper|703492|1
            black_pepper|c4|rice|463732|0
            pork|v|meat|ff9e9b|0
            sausage|m|meat|cb4e2d|0
            cream|m|cloudc|a2b4c3|0
            oats|c0|rice|f1c27c|0
            tortilla|m|cheese|ffe1a8|1
            chocolate|m|cocoa|7a4024|3
            cinnamon|t|basil|ca682f|0
            orange|t|tomato|ff8508|3
            grapes|c4|tomato|8a3db6|3
            peach|t|tomato|ff8c54|3
            mango|t|plum|ff851d|3
            pineapple|c0|plum|e7a21c|3
            raspberry|c4|tomato|ec1b5f|3
            coffee_beans|c4|plum|673218|0
            tea_leaves|c4|basil|4a9a3f|0
            ember_pepper|c4|ember|ff7205|1
            frostmint|c4|mint|4fb9d1|1
            moonmelon|c4|moon|584ed3|1
            honeybell|c4|honey|ffb713|1
            cloudcap|c0|cloudc|bbcde6|1
            soybean|c4|rice|ffed8a|0
            """;
    /** name | hunger | base | dish | ingredients */
    static final String FOODS = """
            pasta_with_sauce_and_meatballs|10|tomato_sauce|plate|3 pasta,3 meatball,1 garlic,1 cheese,1 basil
            creamy_mushroom_pasta|10|milk|plate|3 pasta,3 mushroom,1 garlic,1 cream,1 cheese
            bacon_carbonara|10|water|plate|3 pasta,2 bacon,2 egg,1 cheese,1 black_pepper
            garlic_shrimp_pasta|10|water|plate|3 pasta,3 shrimp,2 garlic,1 butter
            fiery_ember_pasta|10|tomato_sauce|plate|3 pasta,2 ember_pepper,2 tomato,1 garlic,1 cheese
            mac_and_cheese|10|milk|bowl|4 pasta,4 cheese,1 butter
            chicken_noodle_soup|10|broth|bowl|3 pasta,2 chicken,1 carrot,1 celery,1 onion
            peanut_noodles|10|water|bowl|3 pasta,2 peanut,1 soy_sauce,1 cucumber,1 ginger
            beef_lasagna|10|tomato_sauce|plate|3 pasta,2 beef,2 cheese,1 spinach,1 basil
            pork_ramen|10|broth|bowl|3 pasta,2 pork,1 egg,1 leek,1 soy_sauce
            cloudcap_risotto|10|broth|plate|3 rice,3 cloudcap,1 onion,2 cheese
            egg_fried_rice|10|oil|bowl|3 rice,2 egg,1 peas,1 carrot,1 soy_sauce
            chicken_burrito_bowl|10|broth|bowl|3 rice,2 chicken,2 black_beans,1 corn,1 avocado
            shrimp_fried_rice|10|oil|plate|3 rice,3 shrimp,1 egg,1 garlic,1 soy_sauce
            coconut_curry_rice|10|milk|bowl|3 rice,2 coconut,2 sweet_potato,1 ginger,1 chili_pepper
            seafood_paella|10|broth|plate|3 rice,2 shrimp,1 fish,1 bell_pepper,1 peas,1 lemon
            stuffed_bell_peppers|10|tomato_sauce|plate|2 rice,3 bell_pepper,2 beef,1 cheese
            sushi_bowl|10|water|bowl|3 rice,3 fish,1 cucumber,1 avocado,1 soy_sauce
            rice_pudding|10|milk|bowl|4 rice,2 sugar,1 vanilla,1 cinnamon
            chili_con_carne|10|tomato_sauce|bowl|3 black_beans,2 beef,1 onion,2 chili_pepper,1 cheese
            tomato_basil_soup|9|broth|bowl|4 tomato,2 basil,1 garlic,1 butter
            pumpkin_soup|9|broth|bowl|4 pumpkin,1 onion,1 ginger,1 cream
            beef_stew|9|broth|bowl|3 beef,2 potato,2 carrot,1 onion,1 garlic
            potato_leek_soup|9|broth|bowl|3 leek,3 potato,1 butter,1 cream
            corn_chowder|9|milk|bowl|4 corn,2 potato,2 bacon,1 onion
            broccoli_cheese_soup|9|milk|bowl|4 broccoli,2 cheese,1 onion,1 butter
            seafood_soup|9|broth|bowl|3 fish,2 shrimp,1 tomato,1 celery,1 lemon
            black_bean_soup|9|broth|bowl|4 black_beans,1 onion,1 garlic,1 bell_pepper
            ember_stew|9|broth|bowl|2 ember_pepper,3 beef,1 potato,1 onion,1 garlic
            sausage_cabbage_soup|9|broth|bowl|3 sausage,3 cabbage,1 carrot,1 black_pepper
            steak_and_potatoes|11|oil|plate|3 beef,3 potato,1 butter,1 garlic
            honeybell_glazed_chicken|11|oil|plate|3 chicken,2 honeybell,1 soy_sauce,1 garlic
            lemon_butter_fish|11|oil|plate|3 fish,2 lemon,2 butter,1 basil
            fish_tacos|11|oil|plate|3 fish,2 tortilla,1 cabbage,1 avocado,1 lemon
            bacon_cheeseburger|11|oil|plate|2 beef,2 bread,1 bacon,1 cheese,1 lettuce,1 tomato
            crispy_fried_chicken|11|oil|plate|4 chicken,2 flour,1 egg
            coconut_shrimp|11|oil|plate|4 shrimp,2 coconut,1 egg,1 flour
            meatball_sub|11|tomato_sauce|plate|3 meatball,2 bread,2 cheese,1 basil
            pork_pineapple_skewers|11|dry|plate|3 pork,2 pineapple,2 bell_pepper,1 onion
            orange_chicken|11|oil|plate|3 chicken,3 orange,1 ginger,1 soy_sauce
            avocado_toast|7|dry|plate|2 bread,3 avocado,1 egg,1 lemon
            garden_salad|7|cold|bowl|3 lettuce,2 tomato,2 cucumber,1 carrot,1 lemon
            chicken_caesar_salad|7|cold|bowl|3 lettuce,2 chicken,1 bread,2 cheese,1 lemon
            loaded_baked_potato|7|dry|plate|3 potato,2 bacon,2 cheese,1 butter
            sweet_potato_fries|7|oil|plate|6 sweet_potato,1 garlic
            tofu_stir_fry|7|oil|plate|3 tofu,2 broccoli,1 bell_pepper,1 ginger,1 soy_sauce
            ratatouille|7|tomato_sauce|bowl|2 eggplant,2 zucchini,2 tomato,1 onion,1 basil
            spinach_cheese_pie|7|dry|plate|3 spinach,2 cheese,2 flour,1 egg,1 butter
            garlic_bread|7|dry|plate|4 bread,2 garlic,2 butter,1 basil
            guacamole|7|cold|bowl|4 avocado,1 tomato,1 onion,1 lemon
            blueberry_pancakes|8|milk|plate|3 flour,2 egg,3 blueberry,1 butter
            strawberry_french_toast|8|milk|plate|3 bread,2 egg,2 strawberry,1 vanilla
            bacon_and_eggs|8|oil|plate|4 bacon,3 egg,1 butter
            mango_smoothie_bowl|8|milk|bowl|3 mango,1 banana,2 raspberry,1 oats
            apple_cinnamon_oatmeal|8|milk|bowl|4 oats,2 apple,1 cinnamon,1 sugar
            honeybell_waffles|8|milk|plate|3 flour,2 egg,2 honeybell,1 butter
            breakfast_burrito|8|oil|plate|2 tortilla,2 egg,2 sausage,1 cheese,1 bell_pepper
            banana_peanut_toast|8|dry|plate|2 bread,3 banana,2 peanut
            strawberry_jam|6|dry|jar|5 strawberry,3 sugar,1 lemon
            strawberry_shortcake|6|milk|plate|3 strawberry,2 flour,1 sugar,1 vanilla,1 butter
            chocolate_brownies|6|dry|plate|3 chocolate,2 flour,1 sugar,1 egg,1 butter
            apple_crumble|6|dry|bowl|4 apple,2 flour,1 sugar,1 butter
            lemon_cheesecake|6|milk|plate|2 lemon,3 cheese,1 sugar,1 egg,1 flour
            moonmelon_sorbet|6|cold|bowl|4 moonmelon,2 frostmint,1 sugar
            buttered_popcorn|6|oil|bowl|6 corn,2 butter
            banana_split|6|cold|bowl|3 banana,2 cream,1 strawberry,1 chocolate,1 peanut
            peach_cobbler|6|dry|bowl|4 peach,2 flour,1 sugar,1 butter,1 cinnamon
            hot_chocolate|5|milk|mug|4 chocolate,1 sugar,1 cream
            iced_frostmint_tea|5|water|mug|2 frostmint,3 tea_leaves,1 lemon
            vanilla_latte|5|milk|mug|4 coffee_beans,1 sugar,1 vanilla
            strawberry_lemonade|5|cold|mug|3 strawberry,3 lemon,2 sugar
            honeybell_tea|5|water|mug|3 tea_leaves,2 honeybell,1 lemon
            fruit_punch|5|cold|jar|2 orange,2 pineapple,2 raspberry,1 peach
            grape_juice|5|cold|jar|5 grapes,1 lemon,1 sugar
            chocolate_milkshake|5|milk|mug|3 chocolate,3 cream,1 banana,1 vanilla
            """;
}
