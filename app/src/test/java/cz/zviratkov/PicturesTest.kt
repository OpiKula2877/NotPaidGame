package cz.zviratkov

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import cz.zviratkov.core.Activity
import cz.zviratkov.core.Art
import cz.zviratkov.core.Captions
import cz.zviratkov.core.Game
import cz.zviratkov.core.MemoryStore
import cz.zviratkov.core.Outfit
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Progress
import cz.zviratkov.core.Robot
import cz.zviratkov.core.Screen
import cz.zviratkov.core.Silence
import cz.zviratkov.core.Species
import cz.zviratkov.core.Wear
import cz.zviratkov.core.Zone
import cz.zviratkov.menu.Show
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/**
 * Draws every activity while the robot plays it, so a scene that cannot be drawn fails here and not in the tablet.
 * With -Ppictures=FOLDER;REGEX;WIDTHxHEIGHT;SECONDS it also saves the frames as contact sheets.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PicturesTest {
    private val wanted = System.getProperty("pictures").orEmpty().split(";").takeIf { it.size == 4 }
    private val screen = wanted?.get(2)?.split("x")?.map { it.toInt() } ?: listOf(480, 300)
    private val every = wanted?.get(3)?.toFloat() ?: 1.5f

    private fun prepare() {
        val context = RuntimeEnvironment.getApplication()
        Art.resources = context.resources
        Captions.measurer = TextMeasurer(createFontFamilyResolver(context), Density(1f), LayoutDirection.Ltr)
    }

    private fun picture(show: Show): Bitmap {
        val b = Bitmap.createBitmap(screen[0], screen[1], Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(b.asImageBitmap()), Size(b.width.toFloat(), b.height.toFloat())) { show.run { render() } }
        return b
    }

    private fun record(name: String, first: Screen, seconds: Float, progress: Progress, robot: Robot? = Robot(1100f, 0.5f), seed: Int = 3) {
        if (wanted != null && !Regex(wanted[1]).matches(name)) return
        val show = Show(Game(Silence, progress, Random(seed)), first, robot)
        val frames = ArrayList<Bitmap>()
        var t = 0f
        var next = 0.9f
        var after = 0f
        while (t < seconds && after < 3.5f) {
            show.update(DT)
            t += DT
            if (show.finale != null) after += DT
            if (t >= next) { frames += picture(show); next += every }
        }
        assertTrue(frames.isNotEmpty())
        if (wanted != null) save(name, frames)
        // A blank picture has the same colour everywhere.
        assertTrue("$name is blank", frames.any { f -> (0 until 400).map { f.getPixel(it % 20 * f.width / 20, it / 20 * f.height / 20) }.toSet().size > 8 })
    }

    private fun save(name: String, frames: List<Bitmap>) {
        checkNotNull(wanted)
        val columns = if (frames.size == 1) 1 else if (screen[0] > 700) 2 else if (screen[0] > 450) 4 else 6
        val gap = 6
        val sheet = Bitmap.createBitmap(columns * (frames[0].width + gap), ((frames.size + columns - 1) / columns) * (frames[0].height + gap), Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(sheet)
        frames.forEachIndexed { i, f -> canvas.drawBitmap(f, (i % columns * (frames[0].width + gap)).toFloat(), (i / columns * (screen[1] + gap)).toFloat(), null) }
        File(wanted[0]).mkdirs()
        File(wanted[0], "$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun zone(zone: Zone) {
        prepare()
        for (a in Activity.of(zone)) for (l in 0 until a.levels) {
            if (wanted == null && l != a.levels - 1) continue
            val progress = Progress(MemoryStore()).apply { hero = Species.HEROES[(a.ordinal + l) % 8] }
            record("${a.name}_$l", Screen.Play(a, l), 140f, progress)
        }
    }

    @Test fun kitchen() = zone(Zone.KITCHEN)
    @Test fun stories() = zone(Zone.STORIES)
    @Test fun play() = zone(Zone.PLAY)
    @Test fun create() = zone(Zone.CREATE)

    @Test fun menus() {
        prepare()
        fun progress(stars: Int) = Progress(MemoryStore()).apply {
            hero = Species.CAT
            repeat(stars) { i -> val a = Activity.entries[(i * 7) % 30]; finish(a, levels(a).coerceAtMost(a.levels - 1)) }
        }
        record("HEROES", Screen.Heroes, 5f, Progress(MemoryStore()), null)
        record("MAP", Screen.WorldMap, 5f, progress(3), null)
        record("MAP_GIFT", Screen.WorldMap, 5f, progress(12), null)
        for (z in Zone.entries) record("STREET_$z", Screen.Street(z), 5f, progress(20), null)
        record("LEVELS_3", Screen.Levels(Activity.PIZZA), 5f, progress(20), null)
        record("LEVELS_5", Screen.Levels(Activity.MEMORY), 5f, progress(60), null)
        record("ALBUM_NEW", Screen.Album, 5f, progress(0), null)
        record("ALBUM", Screen.Album, 6f, progress(22).apply { placeSticker(Activity.MOON, 0.3f, 0.3f); placeSticker(Activity.PIZZA, 0.6f, 0.7f) }, null)
        record("GIFT", Screen.Gift, 14f, progress(5))
        record("WARDROBE_OPEN", Screen.Play(Activity.WARDROBE, 0), 5f, progress(150).apply { while (giftWaiting) openGift() }, null)
        record("BREAK", Screen.Break, 5f, progress(5), null)
    }

    /** Every animal in every piece of clothing. */
    @Test fun clothes() {
        prepare()
        if (wanted != null && !Regex(wanted[1]).matches("CLOTHES")) return
        val w = 150; val h = 215
        val sheet = Bitmap.createBitmap(w * Wear.WARDROBE.size, h * Species.HEROES.size, Bitmap.Config.ARGB_8888)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(sheet.asImageBitmap()), Size(sheet.width.toFloat(), sheet.height.toFloat())) {
            drawRect(Color(0xFFBFE8FF))
            Species.HEROES.forEachIndexed { row, s -> Wear.WARDROBE.forEachIndexed { column, wear ->
                val pal = Pal(s, Offset(column * w + w / 2f, (row + 1) * h - 8f), 0.26f, Outfit(Wear.BLUE).with(wear))
                with(pal) { draw() }
            } }
        }
        if (wanted != null) save("CLOTHES", listOf(sheet))
    }

    private companion object { const val DT = 1f / 30f }
}
