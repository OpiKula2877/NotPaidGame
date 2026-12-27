package cz.zviratkov

import androidx.compose.ui.geometry.Offset
import cz.zviratkov.core.Activity
import cz.zviratkov.core.Audio
import cz.zviratkov.core.Game
import cz.zviratkov.core.Hint
import cz.zviratkov.core.MemoryStore
import cz.zviratkov.core.Music
import cz.zviratkov.core.Outfit
import cz.zviratkov.core.Progress
import cz.zviratkov.core.Robot
import cz.zviratkov.core.Screen
import cz.zviratkov.core.Silence
import cz.zviratkov.core.Slot
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Species
import cz.zviratkov.core.Wear
import cz.zviratkov.core.Zone
import cz.zviratkov.create.Pages
import cz.zviratkov.menu.Show
import cz.zviratkov.menu.parent
import cz.zviratkov.play.Maze
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RulesTest {
    private val store = MemoryStore()
    private val progress = Progress(store)

    @Test fun thirtyActivitiesInFourZones() {
        assertEquals(30, Activity.entries.size)
        assertEquals(listOf(7, 8, 10, 5), Zone.entries.map { Activity.of(it).size })
    }

    @Test fun levelsOpenOneByOneAndStayOpen() {
        assertTrue(progress.isOpen(Activity.MEMORY, 0))
        assertFalse(progress.isOpen(Activity.MEMORY, 1))
        progress.finish(Activity.MEMORY, 0)
        assertTrue(progress.isOpen(Activity.MEMORY, 1))
        progress.finish(Activity.MEMORY, 1)
        progress.finish(Activity.MEMORY, 0) // repeating an old level closes nothing
        assertTrue(progress.isOpen(Activity.MEMORY, 2))
        assertEquals(3, progress.stars)
    }

    @Test fun stickerComesOnlyForTheFirstTime() {
        assertTrue(progress.finish(Activity.MOON, 0).sticker)
        assertFalse(progress.finish(Activity.MOON, 0).sticker)
        assertTrue(progress.finish(Activity.PIZZA, 0).sticker)
    }

    @Test fun everyGiftIsNewAndNoneIsEmpty() {
        val got = ArrayList<Wear>()
        repeat(Wear.GIFTS.size * Progress.STARS_PER_GIFT + 20) {
            progress.finish(Activity.APPLES, 0)
            while (progress.giftWaiting) got += progress.openGift()!!
            assertEquals(minOf(progress.stars / 5, Wear.GIFTS.size), got.size)
        }
        assertEquals(Wear.GIFTS, got)
        assertFalse(progress.giftWaiting)
        assertNull(progress.openGift())
        assertEquals(Wear.WARDROBE.toSet(), progress.wardrobe.toSet())
    }

    @Test fun unopenedGiftsWait() {
        repeat(11) { progress.finish(Activity.APPLES, 0) }
        assertNotNull(progress.openGift())
        assertNotNull(progress.openGift())
        assertNull(progress.openGift())
    }

    @Test fun clothesStickersAndPaintingsAreRemembered() {
        val o = Outfit(Wear.DOTS, Wear.CROWN, null, Wear.BOW)
        progress.dress(Species.CAT, o)
        progress.placeSticker(Activity.BAND, 0.25f, 0.5f)
        progress.savePainting(2, listOf(1, -1, 3))
        val again = Progress(store)
        assertEquals(o, again.outfit(Species.CAT))
        assertEquals(Wear.BLUE, again.outfit(Species.FOX).shirt)
        assertEquals(0.25f to 0.5f, again.stickerPlace(Activity.BAND))
        assertEquals(listOf(1, -1, 3), again.painting(2))
        assertNull(o.without(Slot.HAT).hat)
    }

    @Test fun damagedSavesDoNotCrash() {
        store["stars"] = "x"; store["hero"] = "UNICORN"; store["outfit.FOX"] = "BLUE,NONSENSE"; store["sticker.BAND"] = "1"; store["painting.0"] = "a,b"
        assertEquals(0, progress.stars)
        assertNull(progress.hero)
        assertEquals(Wear.BLUE, progress.outfit(Species.FOX).shirt)
        assertNull(progress.stickerPlace(Activity.BAND))
        assertEquals(emptyList<Int>(), progress.painting(0))
    }

    @Test fun resetKeepsParentSettings() {
        progress.volume = 0.3f; progress.music = false; progress.playMinutes = 30
        progress.finish(Activity.VET, 0)
        progress.reset()
        assertEquals(0, progress.stars)
        assertFalse(progress.hasSticker(Activity.VET))
        assertEquals(0.3f, progress.volume)
        assertFalse(progress.music)
        assertEquals(30, progress.playMinutes)
    }

    @Test fun everyMazeConnectsAllCells() = repeat(200) { seed ->
        val m = Maze(9, 6, Random(seed))
        for (c in 0 until 54) {
            val p = m.path(0, c)
            assertEquals(0, p.first()); assertEquals(c, p.last())
            p.zipWithNext { a, b -> assertTrue(m.open(a, b)) }
        }
    }

    @Test fun everyColouringAreaCanBeTouched() = Pages.ALL.forEachIndexed { n, page ->
        page.indices.forEach { i ->
            val p = Pages.visiblePoint(page, i)
            assertEquals("page $n area $i", i, page.indexOfLast { it.contains(p) })
        }
    }

    // --- the whole show with menus, rewards and navigation ---

    private class Log : Audio {
        val music = ArrayList<Music>()
        override fun play(sound: Sound, rate: Float) = Unit
        override fun music(music: Music) { this.music += music }
    }

    private fun Show.run(seconds: Float, until: () -> Boolean = { false }): Boolean {
        var t = 0f
        while (t < seconds) { if (until()) return true; update(DT); t += DT }
        return until()
    }

    @Test fun robotWalksFromTheFirstScreenThroughGamesAndGifts() {
        val g = Game(Log(), progress, Random(5))
        val show = Show(g, Screen.Heroes, Robot())
        val seen = LinkedHashSet<String>()
        // The robot follows only hints, so this proves that every menu shows a way on.
        assertTrue(show.run(3000f) { seen += show.screen::class.simpleName!!; progress.stars >= 11 && !progress.giftWaiting })
        assertTrue("$seen", seen.containsAll(listOf("Heroes", "WorldMap", "Street", "Levels", "Play", "Gift")))
    }

    @Test fun finaleOffersGiftAfterFiveStars() {
        progress.hero = Species.FOX
        repeat(4) { progress.finish(Activity.APPLES, 0) }
        val show = Show(Game(Silence, progress, Random(1)), Screen.Play(Activity.SIZES, 0), Robot())
        assertTrue(show.run(200f) { show.screen == Screen.Gift })
        assertTrue(show.run(60f) { show.screen == Screen.WorldMap })
        assertEquals(Wear.CROWN, progress.outfit(Species.FOX).hat)
    }

    @Test fun sleepComesOnlyAfterTheGameIsFinished() {
        progress.hero = Species.DOG
        progress.playMinutes = 15
        val g = Game(Silence, progress, Random(1))
        val show = Show(g, Screen.Play(Activity.SIZES, 0))
        show.run(16 * 60f)
        assertEquals(Screen.Play(Activity.SIZES, 0), show.screen)
        show.go(Screen.WorldMap)
        show.run(2f)
        assertEquals(Screen.Break, show.screen)
        show.down(Offset(80f, 925f))
        assertTrue(show.run(5f) { show.screen == Screen.WorldMap })
    }

    @Test fun parentLockNeedsThreeSeconds() {
        progress.hero = Species.DOG
        val g = Game(Silence, progress, Random(1))
        var opened = false
        val show = Show(g, Screen.WorldMap)
        g.openParents = { opened = true }
        show.run(1.5f)
        show.down(Offset(80f, 925f)); show.run(2.5f); show.up(Offset(80f, 925f)); show.run(1f)
        assertFalse(opened)
        show.down(Offset(80f, 925f)); show.run(3.2f)
        assertTrue(opened)
    }

    @Test fun everyScreenLeadsBackToTheMap() {
        val all = Activity.entries.flatMap { listOf(Screen.Play(it, 0), Screen.Levels(it)) } + Zone.entries.map { Screen.Street(it) } + listOf(Screen.Album, Screen.Gift, Screen.Heroes)
        for (s in all) assertEquals(Screen.WorldMap, generateSequence(s as Screen) { it.parent() }.last())
    }

    /** Random poking and dragging must never crash a scene or make it impossible to finish. */
    @Test fun wildFingersBreakNothing() {
        val problems = Activity.entries.flatMap { a -> (0 until a.levels step 2).map { a to it } }.parallelStream().map { (a, level) ->
            try {
                val r = Random(a.ordinal * 10 + level)
                val p = Progress(MemoryStore()).apply { hero = Species.PANDA }
                val scene = a.scene(Game(Silence, p, Random(3)), level).also { it.start() }
                val robot = Robot()
                var t = 0f
                var at = Offset.Zero
                while (!scene.finished && t < 900f) {
                    if (t.toInt() / 6 % 2 == 0) { // six seconds of chaos, six seconds of sense
                        repeat(2) {
                            at = Offset(r.nextFloat() * 1600f, r.nextFloat() * 1000f)
                            (scene.wish as? Hint.Drag)?.let { h -> if (r.nextBoolean()) at = h.from }
                            scene.down(at)
                            repeat(3) { at = Offset(r.nextFloat() * 1600f, r.nextFloat() * 1000f); scene.move(at); scene.update(DT); t += DT }
                            scene.up(at)
                            scene.update(DT); t += DT
                        }
                    } else { robot.update(scene, DT); scene.update(DT); t += DT }
                }
                if (scene.finished) "" else "$a $level not finished, '${scene.caption}' ${scene.wish}"
            } catch (e: Throwable) { "$a $level: $e ${e.stackTrace.firstOrNull { it.className.startsWith("cz.") }}" }
        }.toList().filter { it.isNotEmpty() }
        assertTrue(problems.joinToString("\n", "\n"), problems.isEmpty())
    }

    private companion object { const val DT = 1f / 30f }
}
