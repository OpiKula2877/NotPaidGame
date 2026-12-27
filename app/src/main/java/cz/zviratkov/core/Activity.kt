package cz.zviratkov.core

import cz.zviratkov.R.drawable
import cz.zviratkov.create.BandScene
import cz.zviratkov.create.ColoringScene
import cz.zviratkov.create.GardenScene
import cz.zviratkov.create.VetScene
import cz.zviratkov.create.WardrobeScene
import cz.zviratkov.kitchen.BurgerScene
import cz.zviratkov.kitchen.CakeScene
import cz.zviratkov.kitchen.ChoppingScene
import cz.zviratkov.kitchen.DishesScene
import cz.zviratkov.kitchen.IceCreamScene
import cz.zviratkov.kitchen.PizzaScene
import cz.zviratkov.kitchen.SmoothieScene
import cz.zviratkov.play.ApplesScene
import cz.zviratkov.play.BalloonScene
import cz.zviratkov.play.HomesScene
import cz.zviratkov.play.JigsawScene
import cz.zviratkov.play.MazeScene
import cz.zviratkov.play.MemoryScene
import cz.zviratkov.play.ShadowScene
import cz.zviratkov.play.SizesScene
import cz.zviratkov.play.TidyScene
import cz.zviratkov.play.TrainScene
import cz.zviratkov.stories.BirthdayStory
import cz.zviratkov.stories.DragonStory
import cz.zviratkov.stories.DropStory
import cz.zviratkov.stories.GoodNightStory
import cz.zviratkov.stories.LostTeddyStory
import cz.zviratkov.stories.MoonStory
import cz.zviratkov.stories.SubmarineStory
import cz.zviratkov.stories.WinterStory

enum class Zone(val title: String, val color: Long) {
    KITCHEN("Kuchyně", 0xFFFF8A5C), STORIES("Příběhy", 0xFF8E7BF2), PLAY("Hrátky", 0xFF3FB6E8), CREATE("Tvoření", 0xFFFF7FB0)
}

/** All thirty activities. The icon is also the sticker for the album. */
enum class Activity(val zone: Zone, val title: String, val icon: Int, val levels: Int, val scene: (Game, Int) -> Scene) {
    PIZZA(Zone.KITCHEN, "Pizza", drawable.i_pizza, 3, ::PizzaScene),
    BURGER(Zone.KITCHEN, "Hamburger", drawable.i_hamburger, 3, ::BurgerScene),
    CHOPPING(Zone.KITCHEN, "Polévka", drawable.i_carrot, 3, ::ChoppingScene),
    CAKE(Zone.KITCHEN, "Dort", drawable.i_cake, 3, ::CakeScene),
    SMOOTHIE(Zone.KITCHEN, "Koktejl", drawable.i_drink, 3, ::SmoothieScene),
    ICE_CREAM(Zone.KITCHEN, "Zmrzlina", drawable.i_ice_cream, 3, ::IceCreamScene),
    DISHES(Zone.KITCHEN, "Nádobí", drawable.i_sponge, 3, ::DishesScene),

    LOST_TEDDY(Zone.STORIES, "Ztracený medvídek", drawable.i_teddy, 1, { g, _ -> LostTeddyStory(g) }),
    MOON(Zone.STORIES, "Cesta na Měsíc", drawable.i_rocket, 1, { g, _ -> MoonStory(g) }),
    DROP(Zone.STORIES, "Kapička vody", drawable.i_droplet, 1, { g, _ -> DropStory(g) }),
    DRAGON(Zone.STORIES, "Dráček a oheň", drawable.head_dragon, 1, { g, _ -> DragonStory(g) }),
    WINTER(Zone.STORIES, "Zima v lese", drawable.i_snowflake, 1, { g, _ -> WinterStory(g) }),
    SUBMARINE(Zone.STORIES, "Ponorka", drawable.p_submarine, 1, { g, _ -> SubmarineStory(g) }),
    BIRTHDAY(Zone.STORIES, "Narozeniny", drawable.i_gift, 1, { g, _ -> BirthdayStory(g) }),
    GOOD_NIGHT(Zone.STORIES, "Dobrou noc", drawable.i_moon_face, 1, { g, _ -> GoodNightStory(g) }),

    TIDY(Zone.PLAY, "Uklízení", drawable.i_backpack, 5, ::TidyScene),
    MEMORY(Zone.PLAY, "Pexeso", drawable.i_paw_prints, 5, ::MemoryScene),
    SHADOWS(Zone.PLAY, "Stíny", drawable.i_flashlight, 5, ::ShadowScene),
    JIGSAW(Zone.PLAY, "Puzzle", drawable.i_puzzle, 5, ::JigsawScene),
    BALLOONS(Zone.PLAY, "Balonky", drawable.i_balloon, 5, ::BalloonScene),
    APPLES(Zone.PLAY, "Jablíčka", drawable.i_apple, 5, ::ApplesScene),
    SIZES(Zone.PLAY, "Malý a velký", drawable.i_matryoshka, 5, ::SizesScene),
    HOMES(Zone.PLAY, "Kdo bydlí kde", drawable.p_doghouse, 5, ::HomesScene),
    MAZE(Zone.PLAY, "Bludiště", drawable.i_map, 5, ::MazeScene),
    TRAIN(Zone.PLAY, "Vláček", drawable.i_train, 5, ::TrainScene),

    COLORING(Zone.CREATE, "Omalovánky", drawable.i_palette, 1, { g, _ -> ColoringScene(g) }),
    WARDROBE(Zone.CREATE, "Oblékárna", drawable.i_dress, 1, { g, _ -> WardrobeScene(g) }),
    BAND(Zone.CREATE, "Kapela", drawable.i_drum, 1, { g, _ -> BandScene(g) }),
    VET(Zone.CREATE, "Veterinář", drawable.i_stethoscope, 1, { g, _ -> VetScene(g) }),
    GARDEN(Zone.CREATE, "Zahrádka", drawable.i_sunflower, 1, { g, _ -> GardenScene(g) });

    companion object { fun of(zone: Zone) = entries.filter { it.zone == zone } }
}
