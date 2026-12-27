package cz.zviratkov.menu

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Activity
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Drawn
import cz.zviratkov.core.Game
import cz.zviratkov.core.Hint
import cz.zviratkov.core.Music
import cz.zviratkov.core.Outfit
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Progress
import cz.zviratkov.core.Reward
import cz.zviratkov.core.Scene
import cz.zviratkov.core.Screen
import cz.zviratkov.core.Slot
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Species
import cz.zviratkov.core.Touch
import cz.zviratkov.core.Wear
import cz.zviratkov.core.Zone
import cz.zviratkov.core.label
import cz.zviratkov.core.sprite
import kotlin.math.sin

/** Big round buttons with a drawn sign, so they need no reading. */
enum class Sign { NEXT, AGAIN, HOME, TICK }

fun DrawScope.roundButton(at: Offset, radius: Float, color: Color, sign: Sign) {
    drawCircle(Color(0x33203010), radius, at + Offset(3f, 9f))
    drawCircle(Color.White, radius, at)
    drawCircle(color, radius * 0.88f, at)
    drawCircle(Color(0x33FFFFFF), radius * 0.62f, at - Offset(radius * 0.12f, radius * 0.2f))
    val u = radius / 100f
    val line = Stroke(20f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = at + Offset(x, y) * u
    fun path(a: Offset, b: Offset, c: Offset, close: Boolean = false) = Path().apply { moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(c.x, c.y); if (close) close() }
    when (sign) {
        Sign.NEXT -> path(p(-22f, -40f), p(44f, 0f), p(-22f, 40f), close = true).let { drawPath(it, Color.White); drawPath(it, Color.White, style = line) }
        Sign.TICK -> drawPath(path(p(-40f, 4f), p(-10f, 34f), p(44f, -30f)), Color.White, style = line)
        Sign.HOME -> {
            path(p(-46f, -2f), p(0f, -42f), p(46f, -2f), close = true).let { drawPath(it, Color.White); drawPath(it, Color.White, style = Stroke(12f * u, join = StrokeJoin.Round)) }
            drawRoundRect(Color.White, p(-32f, -4f), Size(64f, 50f) * u, CornerRadius(8f * u))
            drawRoundRect(color, p(-11f, 14f), Size(22f, 32f) * u, CornerRadius(6f * u))
        }
        Sign.AGAIN -> {
            drawArc(Color.White, -50f, 285f, false, p(-38f, -38f), Size(76f, 76f) * u, style = Stroke(17f * u, cap = StrokeCap.Round))
            path(p(8f, -58f), p(50f, -40f), p(16f, -8f), close = true).let { drawPath(it, Color.White); drawPath(it, Color.White, style = Stroke(6f * u, join = StrokeJoin.Round)) }
        }
    }
}

abstract class Menu(g: Game) : Scene(g) {
    override val music get() = Music.MENU
    override val hintAfter get() = 9f

    protected fun button(at: Offset, radius: Float, color: Long, sign: Sign, z: Float = 50f) =
        add(Drawn(at, radius * 2, z) { roundButton(Offset.Zero, radius, Color(color), sign) }).apply { reach = radius * 1.3f; tag = sign }

    protected fun DrawScope.plate(w: Float, h: Float, color: Color = Color.White, radius: Float = 44f) {
        drawRoundRect(Color(0x30301050), Offset(-w / 2 + 3f, -h / 2 + 11f), Size(w, h), CornerRadius(radius))
        drawRoundRect(color, Offset(-w / 2, -h / 2), Size(w, h), CornerRadius(radius))
    }

    /** Menus never end by themselves, they lead elsewhere. */
    protected suspend fun forever(): Nothing { while (true) frame() }
}

/** Choosing the animal to play with. */
class HeroesScene(g: Game) : Menu(g) {
    override val homeButton get() = g.progress.hero != null

    override suspend fun script() {
        background = drawable.bg_meadow
        say("S kým si budeš hrát?")
        val pals = Species.HEROES.mapIndexed { i, s ->
            val at = Offset(320f + (i % 4) * 320f, if (i < 4) 480f else 925f)
            add(Drawn(at, 0f, 4f) { drawOval(Color(0x55205020), Offset(-120f, -22f), Size(240f, 40f)) }).pokeable = false
            add(Drawn(at + Offset(0f, 34f), 0f, 20f) {
                drawRoundRect(Color(0xE6FFFFFF), Offset(-95f, -23f), Size(190f, 48f), CornerRadius(24f))
                label(s.czech, Offset(0f, 0f), 32)
            }).pokeable = false
            add(Pal(s, at, 0.47f, g.progress.outfit(s), 10f)).apply { reach = 190f }
        }
        pals.forEachIndexed { i, p -> launch { wait(i * 0.07f); p.popIn() } }
        wait(0.5f)
        val chosen = pick(pals) as Pal
        g.progress.hero = chosen.species
        chosen.cheering = true
        g.audio.play(Sound.STAR)
        fx.burst(chosen.middle, count = 10)
        wait(1f)
        g.go(Screen.WorldMap)
        forever()
    }
}

/** The world map: the hero walks to one of four places. */
class MapScene(g: Game) : Menu(g) {
    override val homeButton get() = false

    private class Place(val zone: Zone, val at: Offset, val picture: Int, val badge: Int)
    private var hold = 0f

    override fun DrawScope.front() {
        if (hold > 0f) drawArc(Color(0xFFFFC93C), -90f, 360f * hold / HOLD, false, LOCK - Offset(56f, 56f), Size(112f, 112f), style = Stroke(12f, cap = StrokeCap.Round))
    }

    override suspend fun script() {
        background = drawable.bg_map
        val places = listOf(
            Place(Zone.KITCHEN, Offset(330f, 370f), drawable.i_house, drawable.i_pot), Place(Zone.STORIES, Offset(1270f, 360f), drawable.i_castle, drawable.i_open_book),
            Place(Zone.PLAY, Offset(340f, 790f), drawable.i_circus, drawable.i_puzzle), Place(Zone.CREATE, Offset(1260f, 790f), drawable.i_tent, drawable.i_palette))
        val houses = places.map { p ->
            add(Drawn(p.at, 340f, 10f) { t ->
                drawOval(Color(0x44205020), Offset(-150f, 96f), Size(300f, 50f))
                sprite(p.picture, Offset(0f, -10f), 300f)
                drawCircle(Color.White, 56f, Offset(118f, -92f + 4f * sin(t * 2f)))
                sprite(p.badge, Offset(118f, -92f + 4f * sin(t * 2f)), 84f)
                drawRoundRect(Color(p.zone.color), Offset(-115f, 112f), Size(230f, 62f), CornerRadius(31f))
                label(p.zone.title, Offset(0f, 143f), 38, Color.White)
            }).apply { tag = p; reach = 215f }
        }
        val hero = add(g.hero(Offset(800f, 700f), 0.34f, 20f))
        val portrait = g.hero(Offset(95f, 95f + 530f * 0.2f), 0.2f, 41f).apply { headOnly = true }
        val change = add(Drawn(Offset(95f, 95f), 160f, 40f) { drawCircle(Color(0x33203010), 76f, Offset(3f, 9f)); drawCircle(Color.White, 76f, Offset.Zero); drawCircle(Color(0xFFBFE8FF), 66f, Offset.Zero) }).apply { reach = 105f }
        add(portrait).pokeable = false
        add(Drawn(Offset(1300f, 80f), 230f, 40f) {
            plate(210f, 92f, radius = 46f)
            sprite(drawable.i_star, Offset(-58f, -1f), 74f)
            label("${g.progress.stars}", Offset(30f, 0f), 50, Color(0xFFE38A00))
        }).pokeable = false
        val album = add(Drawn(Offset(1505f, 95f), 160f, 40f) { drawCircle(Color(0x33203010), 76f, Offset(3f, 9f)); drawCircle(Color.White, 76f, Offset.Zero); sprite(drawable.i_picture, Offset.Zero, 104f) }).apply { reach = 105f }
        val gift = if (!g.progress.giftWaiting) null else pic(drawable.i_gift, 800f, 372f, 150f, 30f).apply { bob = 14f; reach = 130f }
        gift?.let { launch { while (true) { it.poke(); fx.rising(it.at, drawable.i_sparkles, 1, 60f); wait(2f) } } }
        add(Drawn(LOCK, 100f, 40f) { drawCircle(Color(0xB3FFFFFF), 46f, Offset.Zero); sprite(drawable.i_locked, Offset.Zero, 56f) }).pokeable = false

        var chosen: Any? = null
        custom(object : Touch() {
            var holding = false
            override fun down(at: Offset): Boolean {
                if ((at - LOCK).getDistance() < 75f) { holding = true; return true }
                if (chosen != null) return false
                if (gift != null && near(listOf(gift), at) != null) { chosen = Screen.Gift; return false }
                if (near(listOf(change), at) != null) { chosen = Screen.Heroes; change.poke(); return false }
                if (near(listOf(album), at) != null) { chosen = Screen.Album; album.poke(); return false }
                near(houses, at)?.let { chosen = it.tag; it.poke() }
                return false
            }
            override fun move(at: Offset) { if ((at - LOCK).getDistance() > 130f) { holding = false; hold = 0f } }
            override fun up(at: Offset) { holding = false; hold = 0f }
            override fun update(dt: Float) {
                if (!holding) return
                hold += dt
                if (hold >= HOLD) { holding = false; hold = 0f; g.openParents() }
            }
            override fun hint() = Hint.Tap(gift?.at ?: houses[(time / 9f).toInt() % houses.size].at)
        }) { chosen != null }
        g.audio.play(Sound.GOOD)
        when (val to = chosen) {
            is Place -> {
                val goal = to.at + Offset(if (to.at.x < 800f) 150f else -150f, 130f)
                hero.walkTo(goal.x, goal.y, 760f)
                g.go(Screen.Street(to.zone))
            }
            is Screen -> g.go(to)
        }
        forever()
    }

    private companion object {
        val LOCK = Offset(80f, 925f)
        const val HOLD = 3f
    }
}

/** Cards with the activities of one zone. */
class StreetScene(g: Game, private val zone: Zone) : Menu(g) {
    override suspend fun script() {
        background = when (zone) { Zone.KITCHEN -> drawable.bg_kitchen; Zone.STORIES -> drawable.bg_forest; Zone.PLAY -> drawable.bg_room; Zone.CREATE -> drawable.bg_party }
        say(zone.title)
        val list = Activity.of(zone)
        val columns = when { list.size <= 5 -> 3; list.size <= 8 -> 4; else -> 5 }
        val w = if (columns == 5) 262f else 300f
        val h = 350f
        val dx = w + if (columns == 5) 32f else 44f
        val cards = list.mapIndexed { i, a ->
            val row = i / columns
            val inRow = if (row == list.size / columns) list.size % columns else columns
            val done = g.progress.levels(a)
            add(Drawn(Offset(800f + (i % columns - (inRow - 1) / 2f) * dx, 340f + row * (h + 50f)), w, 10f) {
                plate(w, h)
                drawRoundRect(Color(zone.color).copy(alpha = 0.2f), Offset(-w / 2 + 14f, -h / 2 + 14f), Size(w - 28f, h - 104f), CornerRadius(34f))
                sprite(a.icon, Offset(0f, -44f), 188f)
                val size = when { a.title.length > 14 -> 27; a.title.length > 9 -> 32; else -> 36 }
                label(a.title, Offset(0f, h / 2 - if (a.levels > 1) 62f else 45f), size)
                if (a.levels > 1) for (l in 0 until a.levels) drawCircle(if (l < done) Color(0xFFFFB92E) else Color(0xFFE2D9F0), 9f, Offset((l - (a.levels - 1) / 2f) * 30f, h / 2 - 25f))
                if (done >= a.levels) sprite(drawable.i_star, Offset(w / 2 - 22f, -h / 2 + 20f), 84f)
            }).apply { tag = a; reach = 178f }
        }
        cards.forEachIndexed { i, c -> launch { wait(i * 0.05f); c.popIn() } }
        add(Drawn(Offset(1510f, 90f), 160f, 19f) { drawCircle(Color(0x33203010), 76f, Offset(3f, 9f)); drawCircle(Color.White, 76f, Offset.Zero); drawCircle(Color(0xFFBFE8FF), 66f, Offset.Zero) }).pokeable = false
        val hero = add(g.hero(Offset(1510f, 90f + 530f * 0.2f), 0.2f, 20f).apply { headOnly = true })
        wait(0.4f)
        val a = pick(cards, right = { true }).tag as Activity
        hero.rejoice()
        wait(0.25f)
        g.go(if (a.levels > 1) Screen.Levels(a) else Screen.Play(a, 0))
        forever()
    }
}

/** A path with one picture per level; finished ones carry a star. */
class LevelsScene(g: Game, private val a: Activity) : Menu(g) {
    override suspend fun script() {
        background = drawable.bg_meadow
        say(a.title)
        val done = g.progress.levels(a)
        val n = a.levels
        val spots = List(n) { i -> Offset(800f + (i - (n - 1) / 2f) * (if (n == 3) 420f else 290f), 600f + if (i % 2 == 0) 110f else -60f) }
        add(Drawn(Offset.Zero, 0f, 2f) {
            val p = Path().apply { moveTo(-420f, 760f); quadraticTo(-100f, 850f, spots[0].x, spots[0].y); spots.zipWithNext { s, t -> cubicTo((s.x + t.x) / 2, s.y, (s.x + t.x) / 2, t.y, t.x, t.y) }; quadraticTo(1700f, 700f, 2020f, 620f) }
            drawPath(p, Color(0xFFD9AE6C), style = Stroke(104f, cap = StrokeCap.Round))
            drawPath(p, Color(0xFFFBE3B0), style = Stroke(84f, cap = StrokeCap.Round))
            drawPath(p, Color.White, style = Stroke(9f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 40f))))
        }).pokeable = false
        val next = done.coerceAtMost(n - 1)
        val stones = spots.mapIndexed { i, at ->
            val open = g.progress.isOpen(a, i)
            add(Drawn(at, 230f, 10f) { t ->
                val glow = if (i == next && done < n) 8f * sin(t * 4f) else 0f
                drawOval(Color(0x44205020), Offset(-112f, 66f), Size(224f, 66f))
                drawCircle(if (open) Color(0xFFFFC93C) else Color(0xFFC9C6D6), 112f + glow, Offset.Zero)
                drawCircle(if (open) Color.White else Color(0xFFEDEBF3), 98f, Offset.Zero)
                sprite(a.icon, Offset(0f, -8f), 130f, alpha = if (open) 1f else 0.25f)
                for (d in 0..i) drawCircle(if (open) Color(a.zone.color) else Color(0xFFB9B4CC), 8f, Offset((d - i / 2f) * 23f, 72f))
                if (i < done) sprite(drawable.i_star, Offset(72f, -78f), 92f)
                if (!open) sprite(drawable.i_locked, Offset(70f, -70f), 72f)
            }).apply { tag = i; reach = 145f }
        }
        stones.forEachIndexed { i, s -> launch { wait(i * 0.08f); s.popIn() } }
        val hero = add(g.hero(Offset(-120f, 440f), 0.36f, 20f))
        launch { hero.walkTo(spots[next].x, spots[next].y - 92f, 700f) }
        wait(0.4f)
        // Hint and finger order: the newest open level first.
        val level = pick(stones.sortedByDescending { it.tag == next }) { g.progress.isOpen(a, it.tag as Int) }.tag as Int
        hero.rejoice()
        wait(0.25f)
        g.go(Screen.Play(a, level))
        forever()
    }
}

/** Shown over a finished activity: a star, maybe a sticker, and where to go next. */
class FinaleScene(g: Game, private val a: Activity, private val level: Int, private val reward: Reward, private val calm: Boolean) : Menu(g) {
    private var dim = 0f
    override val music get() = if (calm) Music.CALM else Music.PLAY
    override fun DrawScope.behind() = drawRect(Color(0xFF2B1B55), Offset(-1200f, -1200f), Size(4000f, 3400f), alpha = 0.55f * dim)

    override suspend fun script() {
        launch { tween(0.4f) { dim = it } }
        val progressInFive = (reward.stars - 1) % Progress.STARS_PER_GIFT + 1
        val row = List(Progress.STARS_PER_GIFT) { i ->
            add(Drawn(Offset(560f + i * 120f, 175f), 100f, 5f) {
                drawCircle(Color(0x44FFFFFF), 50f, Offset.Zero)
                if (i < progressInFive - 1) sprite(drawable.i_star, Offset.Zero, 86f)
            }).apply { pokeable = false }
        }
        row.forEach { launch { it.popIn() } }
        if (g.progress.nextGift != null) pic(drawable.i_gift, 1170f, 170f, 120f, 5f).apply { pokeable = false; launch { popIn() } }
        val star = pic(drawable.i_star, 800f, 470f, 380f, 20f)
        if (!calm) g.audio.play(Sound.FANFARE) else g.audio.play(Sound.STAR, 0.8f)
        launch { star.rotation = -120f; star.turnTo(0f, 0.6f) }
        star.popIn(0.6f)
        fx.burst(star.at, drawable.i_sparkles, 10, 80f)
        wait(0.5f)
        val from = star.at
        val to = row[progressInFive - 1].at
        launch { tween(0.5f) { star.width = 380f - 294f * it } }
        tween(0.5f) { star.at = from + (to - from) * it - Offset(0f, 0f) }
        g.audio.play(Sound.STAR)
        fx.burst(to, count = 6, size = 40f)
        if (reward.sticker) {
            say("Nová samolepka do alba!")
            val sticker = add(Drawn(Offset(800f, 500f), 300f, 15f) { t ->
                for (i in 0 until 12) drawLine(Color(0x55FFE9A8), Offset.Zero, Offset(sin(t * 0.4f + i * 0.5236f), sin(t * 0.4f + i * 0.5236f + 1.5708f)) * 330f, 40f, StrokeCap.Round)
                sprite(a.icon, Offset.Zero, 262f, scaleX = 1.13f, scaleY = 1.13f, filter = ColorFilter.tint(Color.White, BlendMode.SrcIn))
                sprite(a.icon, Offset.Zero, 262f)
            })
            g.audio.play(Sound.MAGIC)
            sticker.popIn(0.5f)
            wait(0.9f)
        } else {
            val hero = add(g.hero(Offset(800f, 720f), 0.56f, 15f))
            hero.popIn()
            hero.cheering = !calm
        }
        val y = 860f
        val home = button(Offset(480f, y), 88f, 0xFF4DA3FF, Sign.HOME)
        val again = button(Offset(700f, y), 88f, 0xFFFF9336, Sign.AGAIN)
        val next = if (reward.gift) pic(drawable.i_gift, 1040f, y - 25f, 260f, 50f).apply { bob = 9f; tag = Screen.Gift; reach = 170f }
            else if (calm) null
            else button(Offset(1040f, y - 15f), 125f, 0xFF43B85C, Sign.NEXT)
        val buttons = listOfNotNull(next, again, home)
        buttons.forEach { launch { it.popIn() } }
        wait(0.35f)
        val to2 = pick(buttons).tag
        wait(0.15f)
        g.go(when (to2) {
            Sign.HOME -> Screen.WorldMap
            Sign.AGAIN -> Screen.Play(a, level)
            Screen.Gift -> Screen.Gift
            else -> following()
        })
        forever()
    }

    /** The next level, or the next activity of the zone after the last one. */
    private fun following(): Screen {
        if (level + 1 < a.levels) return Screen.Play(a, level + 1)
        val list = Activity.of(a.zone).filter { it != Activity.GOOD_NIGHT }
        val b = list[(list.indexOf(a) + 1) % list.size]
        return Screen.Play(b, g.progress.levels(b).coerceAtMost(b.levels - 1))
    }
}

/** Unwrapping a gift with new clothes; the hero puts them on right away. */
class GiftScene(g: Game) : Menu(g) {
    override suspend fun script() {
        background = drawable.bg_party
        val hero = add(g.hero(Offset(330f, 930f), 0.72f, 10f))
        say("Dárek pro tebe!")
        val box = pic(drawable.p_box_open, 900f, 730f, 460f, 20f).apply { reach = 330f }
        val lid = pic(drawable.p_box_lid, 900f, 575f, 505f, 21f).apply { pokeable = false }
        val bow = pic(drawable.p_box_bow, 900f, 470f, 300f, 22f).apply { pokeable = false }
        launch { while (lid.visible) { wait(1.6f); box.poke(); lid.poke(); bow.poke() } }
        tapOn(box) { g.audio.play(Sound.UNWRAP) }
        launch { together({ bow.moveTo(Offset(1300f, -200f), 0.6f, 60f) }, { bow.turnTo(200f, 0.6f) }) }
        wait(0.35f)
        tapOn(box) { g.audio.play(Sound.UNWRAP, 0.9f) }
        launch { together({ lid.moveTo(Offset(1750f, 200f), 0.6f, 160f) }, { lid.turnTo(140f, 0.6f) }); lid.visible = false }
        val item = g.progress.openGift() ?: run { g.go(Screen.WorldMap); forever() }
        val prize = add(Drawn(Offset(900f, 700f), 300f, 19f) { t ->
            for (i in 0 until 12) drawLine(Color(0x66FFD25A), Offset.Zero, Offset(sin(t * 0.4f + i * 0.5236f), sin(t * 0.4f + i * 0.5236f + 1.5708f)) * 300f, 34f, StrokeCap.Round)
            sprite(item.art, Offset.Zero, if (item == Wear.CAPE) 210f else 270f)
        })
        prize.scale = 0.3f
        g.audio.play(Sound.MAGIC)
        together({ prize.moveTo(Offset(900f, 360f), 0.7f) }, { prize.growTo(1f, 0.7f) })
        prize.z = 60f
        g.audio.play(Sound.FANFARE)
        fx.confetti()
        hero.cheering = true
        wait(1.4f)
        hero.cheering = false
        say("Klepni a obleč si to")
        tapOn(prize)
        together({ prize.moveTo(hero.middle, 0.45f, 80f) }, { prize.growTo(0.5f, 0.45f) })
        remove(prize)
        hero.outfit = hero.outfit.with(item)
        g.progress.dress(hero.species, hero.outfit)
        g.audio.play(Sound.YUMMY)
        hero.poke()
        fx.burst(hero.middle, count = 10)
        hero.rejoice(2f)
        wait(1f)
        val ok = button(Offset(1300f, 800f), 120f, 0xFF43B85C, Sign.TICK)
        ok.popIn()
        tapOn(ok) { g.audio.play(Sound.TAP) }
        g.go(Screen.WorldMap)
        forever()
    }
}

/** Stickers earned so far can be placed anywhere on the picture and moved later. */
class AlbumScene(g: Game) : Menu(g) {
    override suspend fun script() {
        background = drawable.bg_room
        say("Moje album")
        val page = Offset(150f, 130f) to Size(960f, 800f)
        add(Drawn(page.first, 0f, 1f) {
            drawRoundRect(Color(0x33301050), Offset(-16f, -8f), Size(page.second.width + 42f, page.second.height + 42f), CornerRadius(40f))
            drawRoundRect(Color.White, Offset(-22f, -22f), Size(page.second.width + 44f, page.second.height + 44f), CornerRadius(40f))
            drawContext.canvas.save()
            drawContext.canvas.clipRect(0f, 0f, page.second.width, page.second.height)
            sprite(drawable.bg_meadow, page.second.let { Offset(it.width / 2, it.height / 2) }, 1640f)
            drawContext.canvas.restore()
        }).pokeable = false
        add(Drawn(Offset(1365f, 530f), 0f, 1f) { plate(400f, 860f, Color(0xF2FFFFFF)) }).pokeable = false

        fun tray(i: Int) = Offset(1365f + (i % 4 - 1.5f) * 94f, 152f + (i / 4) * 107f)
        fun DrawScope.sticker(id: Int, w: Float) {
            sprite(id, Offset.Zero, w, scaleX = 1.13f, scaleY = 1.13f, filter = ColorFilter.tint(Color.White, BlendMode.SrcIn))
            sprite(id, Offset.Zero, w)
        }
        val big = 150f
        val stickers = ArrayList<Actor>()
        Activity.entries.forEachIndexed { i, a ->
            if (!g.progress.hasSticker(a)) {
                add(Drawn(tray(i), 80f, 2f) { sprite(a.icon, Offset.Zero, 72f, alpha = 0.13f, filter = ColorFilter.tint(Color(0xFF4A3560), BlendMode.SrcIn)) }).pokeable = false
            } else {
                val place = g.progress.stickerPlace(a)
                val at = place?.let { page.first + Offset(it.first * page.second.width, it.second * page.second.height) } ?: tray(i)
                stickers += add(Drawn(at, big, 5f + i) { sticker(a.icon, big) }).apply { tag = a; home = tray(i); scale = if (place == null) 0.5f else 1f; reach = if (place == null) 60f else 95f }
            }
        }
        custom(object : Touch() {
            var held: Actor? = null
            var top = 100f
            override fun down(at: Offset): Boolean {
                if (held != null) return false
                val s = stickers.filter { (it.at - at).getDistance() < it.reach }.maxByOrNull { it.z } ?: return false
                held = s
                s.held = true
                s.z = ++top
                s.scale = 1f
                s.at = at
                g.audio.play(Sound.GRAB)
                return true
            }
            override fun move(at: Offset) { held?.at = at }
            override fun up(at: Offset) {
                val s = held ?: return
                held = null
                s.held = false
                val rel = s.at - page.first
                if (rel.x < page.second.width + 40f) {
                    val x = (rel.x / page.second.width).coerceIn(0.07f, 0.93f); val y = (rel.y / page.second.height).coerceIn(0.08f, 0.92f)
                    s.at = page.first + Offset(x * page.second.width, y * page.second.height)
                    s.reach = 95f
                    g.progress.placeSticker(s.tag as Activity, x, y)
                    s.poke()
                    g.audio.play(Sound.POP)
                    fx.burst(s.at, drawable.i_sparkles, 5, 40f)
                } else { launch { s.moveTo(s.home, 0.2f); s.scale = 0.5f; s.reach = 60f } }
            }
            override fun hint() = stickers.firstOrNull { it.scale < 0.9f }?.let { Hint.Drag(it.at, page.first + Offset(page.second.width / 2, page.second.height * 0.7f)) }
        }) { false }
    }
}

/** The animal is asleep: time for a break set by the parents. Only the parent lock leads on. */
class BreakScene(g: Game) : Menu(g) {
    override val music get() = Music.CALM
    override val homeButton get() = false
    private var hold = 0f

    override fun DrawScope.front() {
        drawCircle(Color(0x66FFFFFF), 46f, LOCK)
        sprite(drawable.i_locked, LOCK, 56f)
        if (hold > 0f) drawArc(Color(0xFFFFC93C), -90f, 120f * hold, false, LOCK - Offset(56f, 56f), Size(112f, 112f), style = Stroke(12f, cap = StrokeCap.Round))
    }

    override suspend fun script() {
        background = drawable.bg_bedroom
        veil = Color(0.06f, 0.05f, 0.25f, 0.5f)
        pic(drawable.p_bedside, 780f, 700f, 1000f, 5f).pokeable = false
        val hero = add(g.hero(Offset(585f, 850f), 0.52f, 10f)).apply { outfit = Outfit(Wear.PAJAMA); rotation = -78f; sleeping = true; pokeable = false }
        pic(drawable.p_blanket, 900f, 690f, 650f, 12f).pokeable = false
        say("Zvířátko spinká. Pojď si hrát ven!")
        launch { while (hero in actors) { fx.rising(Offset(480f, 520f), drawable.i_zzz, 1, 20f); wait(1.6f) } }
        custom(object : Touch() {
            var holding = false
            override fun down(at: Offset): Boolean { holding = (at - LOCK).getDistance() < 75f; return holding }
            override fun up(at: Offset) { holding = false; hold = 0f }
            override fun update(dt: Float) { if (holding) hold += dt }
            override fun hint(): Hint? = null
        }) { hold >= 3f }
        g.go(Screen.WorldMap)
        forever()
    }

    private companion object { val LOCK = Offset(80f, 925f) }
}
