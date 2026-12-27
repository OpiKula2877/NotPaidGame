package cz.zviratkov.core

import kotlin.random.Random

/** Simple storage inside the tablet, replaced by a map in tests. */
interface Store {
    operator fun get(key: String): String?
    operator fun set(key: String, value: String)
    fun clear()
}

class MemoryStore : Store {
    private val data = HashMap<String, String>()
    override fun get(key: String) = data[key]
    override fun set(key: String, value: String) { data[key] = value }
    override fun clear() = data.clear()
}

/** What finishing an activity brought. */
class Reward(val stars: Int, val sticker: Boolean, val nextLevel: Boolean, val gift: Boolean)

/** Everything the child has achieved. Nothing here can be lost, spent or expire. */
class Progress(private val store: Store) {
    private fun int(key: String) = store[key]?.toIntOrNull() ?: 0
    private inline fun <reified E : Enum<E>> enum(key: String) = store[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } }

    val stars get() = int("stars")
    /** Number of levels finished so far; the next one is open. */
    fun levels(a: Activity) = int("done.${a.name}")
    fun isOpen(a: Activity, level: Int) = level <= levels(a)
    fun hasSticker(a: Activity) = levels(a) > 0

    fun finish(a: Activity, level: Int): Reward {
        val first = !hasSticker(a)
        val opened = level + 1 > levels(a)
        if (opened) store["done.${a.name}"] = "${level + 1}"
        store["stars"] = "${stars + 1}"
        return Reward(stars, first, opened && level + 1 < a.levels, giftWaiting)
    }

    // Gifts: one for every five stars, always something new.
    private val opened get() = int("gifts")
    val nextGift get() = Wear.GIFTS.getOrNull(opened)
    val giftWaiting get() = nextGift != null && stars / STARS_PER_GIFT > opened
    fun openGift(): Wear? = nextGift?.takeIf { giftWaiting }?.also { store["gifts"] = "${opened + 1}" }
    val wardrobe get() = Wear.WARDROBE.filter { it.starter || Wear.GIFTS.indexOf(it) < opened }

    var hero: Species?
        get() = enum<Species>("hero")
        set(value) { store["hero"] = value!!.name }

    fun outfit(s: Species): Outfit {
        val default = Outfit(DEFAULT_SHIRTS.getValue(s))
        val saved = store["outfit.${s.name}"]?.split(",") ?: return default
        return saved.mapNotNull { name -> Wear.entries.firstOrNull { it.name == name } }.fold(default) { o, w -> o.with(w) }
    }
    fun dress(s: Species, o: Outfit) { store["outfit.${s.name}"] = Slot.entries.mapNotNull { o[it]?.name }.joinToString(",") }

    /** Stickers placed in the album as fractions of the page. */
    fun stickerPlace(a: Activity): Pair<Float, Float>? = store["sticker.${a.name}"]?.split(",")?.mapNotNull { it.toFloatOrNull() }?.takeIf { it.size == 2 }?.let { it[0] to it[1] }
    fun placeSticker(a: Activity, x: Float, y: Float) { store["sticker.${a.name}"] = "$x,$y" }

    /** Colours of a finished colouring page, one index per area. */
    fun painting(page: Int): List<Int>? = store["painting.$page"]?.split(",")?.mapNotNull { it.toIntOrNull() }
    fun savePainting(page: Int, colors: List<Int>) { store["painting.$page"] = colors.joinToString(",") }

    var volume: Float
        get() = store["volume"]?.toFloatOrNull() ?: 0.7f
        set(value) { store["volume"] = "$value" }
    var music: Boolean
        get() = store["music"] != "off"
        set(value) { store["music"] = if (value) "on" else "off" }
    /** Minutes after which the animal gets sleepy; 0 means never. */
    var playMinutes: Int
        get() = int("minutes")
        set(value) { store["minutes"] = "$value" }

    /** Forgets the achievements but keeps the settings of the parents. */
    fun reset() {
        val keep = Triple(volume, music, playMinutes)
        store.clear()
        volume = keep.first; music = keep.second; playMinutes = keep.third
    }

    companion object {
        const val STARS_PER_GIFT = 5
        val DEFAULT_SHIRTS = mapOf(
            Species.FOX to Wear.BLUE, Species.PANDA to Wear.RED, Species.LION to Wear.GREEN, Species.MONKEY to Wear.YELLOW,
            Species.RABBIT to Wear.RED, Species.BEAR to Wear.BLUE, Species.CAT to Wear.STRIPES, Species.DOG to Wear.GREEN, Species.DRAGON to Wear.DRAGON_SKIN,
        )
    }
}

/** Where the game can go. */
sealed interface Screen {
    data object Heroes : Screen
    data object WorldMap : Screen
    data class Street(val zone: Zone) : Screen
    data class Levels(val activity: Activity) : Screen
    data class Play(val activity: Activity, val level: Int) : Screen
    data object Album : Screen
    data object Gift : Screen
    data object Break : Screen
}

/** Services shared by all scenes. */
class Game(val audio: Audio, val progress: Progress, val random: Random = Random.Default) {
    var go: (Screen) -> Unit = {}
    /** Set by the parent lock on the map. */
    var openParents: () -> Unit = {}

    val species get() = progress.hero ?: Species.FOX
    fun hero(at: androidx.compose.ui.geometry.Offset, size: Float = 0.6f, z: Float = 10f) = Pal(species, at, size, progress.outfit(species), z)
    /** A friend of another species than the hero, always dressed the same. */
    fun friend(index: Int, at: androidx.compose.ui.geometry.Offset, size: Float = 0.55f, z: Float = 5f): Pal {
        val s = Species.HEROES.filter { it != species }.let { it[index.mod(it.size)] }
        return Pal(s, at, size, Outfit(Progress.DEFAULT_SHIRTS.getValue(s)), z)
    }
}
