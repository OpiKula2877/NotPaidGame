package cz.zviratkov.play

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Drawn
import cz.zviratkov.core.Game
import cz.zviratkov.core.Hint
import cz.zviratkov.core.Outfit
import cz.zviratkov.core.Pal
import cz.zviratkov.core.PARTY_COLORS
import cz.zviratkov.core.Scene
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Species
import cz.zviratkov.core.Spot
import cz.zviratkov.core.Touch
import cz.zviratkov.core.Wear
import cz.zviratkov.core.label
import cz.zviratkov.core.sprite
import cz.zviratkov.stories.Balloon
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Small thinking games with five levels each; [level] counts from 0. */
abstract class Puzzle(g: Game, protected val level: Int) : Scene(g) {
    protected fun <T> List<T>.some(n: Int) = shuffled(g.random).take(n)
    protected fun table(vararg values: Int) = values[level.coerceIn(values.indices)]

    /** The hero cheering in the corner. */
    protected fun fan(x: Float = 170f, y: Float = 985f, size: Float = 0.42f) = add(g.hero(Offset(x, y), size, 15f))

    /** Positions of [n] things in a grid centred at [center]. */
    protected fun grid(n: Int, columns: Int, center: Offset, dx: Float, dy: Float): List<Offset> {
        val rows = (n + columns - 1) / columns
        return List(n) { i ->
            val row = i / columns
            val inRow = if (row == rows - 1) n - row * columns else columns
            center + Offset((i % columns - (inRow - 1) / 2f) * dx, (row - (rows - 1) / 2f) * dy)
        }
    }

    protected fun DrawScope.card(at: Offset, w: Float, h: Float, color: Color = Color.White, edge: Color = Color(0xFFCBB9E6)) {
        drawRoundRect(Color(0x26301050), Offset(at.x - w / 2 + 4f, at.y - h / 2 + 10f), Size(w, h), CornerRadius(34f))
        drawRoundRect(color, Offset(at.x - w / 2, at.y - h / 2), Size(w, h), CornerRadius(34f))
        drawRoundRect(edge, Offset(at.x - w / 2, at.y - h / 2), Size(w, h), CornerRadius(34f), style = Stroke(7f))
    }

    companion object {
        /** Things a small child knows and tells apart by shape. */
        val THINGS = listOf(drawable.i_apple, drawable.i_car, drawable.i_duck, drawable.i_star, drawable.i_butterfly, drawable.i_tree, drawable.i_teapot,
            drawable.i_kite, drawable.i_fish, drawable.i_snail, drawable.i_guitar, drawable.i_rocket, drawable.i_sailboat, drawable.i_key, drawable.i_teddy,
            drawable.i_ice_cream, drawable.i_house, drawable.i_banana, drawable.i_toadstool, drawable.i_dino, drawable.i_crab, drawable.i_bell, drawable.i_scissors, drawable.i_heart)
        val ANIMALS = listOf(drawable.i_fox, drawable.i_panda, drawable.i_lion, drawable.i_monkey, drawable.i_rabbit, drawable.i_bear, drawable.i_cat, drawable.i_dog,
            drawable.i_frog, drawable.i_pig, drawable.i_cow, drawable.i_mouse, drawable.i_penguin, drawable.i_owl, drawable.i_chick, drawable.i_hedgehog)
    }
}

/** Sorting things from the floor to the right shelves. */
class TidyScene(g: Game, level: Int) : Puzzle(g, level) {
    private enum class Kind(val sign: Int, val things: List<Int>) {
        TOYS(drawable.i_teddy, listOf(drawable.i_car, drawable.i_soccer, drawable.i_kite, drawable.i_puzzle, drawable.i_yoyo, drawable.i_dino)),
        SCHOOL(drawable.i_backpack, listOf(drawable.i_books, drawable.i_pencil, drawable.i_ruler, drawable.i_scissors, drawable.i_crayon, drawable.i_notebook)),
        FOOD(drawable.i_basket, listOf(drawable.i_apple, drawable.i_banana, drawable.i_cheese, drawable.i_carrot, drawable.i_milk, drawable.i_cookie)),
        CLOTHES(drawable.i_tshirt, listOf(drawable.i_socks, drawable.i_jeans, drawable.i_shoe, drawable.i_dress, drawable.i_coat, drawable.i_gloves)),
    }

    override suspend fun script() {
        background = drawable.bg_room
        val shelves = table(2, 2, 3, 3, 4)
        val count = table(4, 6, 6, 9, 12)
        say("Ukliď věci do polic")
        val kinds = Kind.entries.toList().some(shelves)
        val w = if (shelves == 4) 330f else 370f
        val xs = List(shelves) { 800f + (it - (shelves - 1) / 2f) * (w + if (shelves == 2) 120f else 40f) }
        val h = w * 560f / 460f
        val top = 120f
        kinds.forEachIndexed { i, k ->
            pic(drawable.p_shelf, xs[i], top + h / 2, w, 5f).pokeable = false
            pic(k.sign, xs[i], top + h * 0.085f, w * 0.2f, 6f).apply { pokeable = false }
        }
        fan(110f, 990f, 0.36f)
        val per = count / shelves
        val things = kinds.flatMap { k -> k.things.some(per).map { it to k } }.shuffled(g.random)
        val floor = grid(count, table(4, 6, 6, 5, 6), Offset(860f, 830f), if (count > 6) 205f else 215f, 165f)
        val items = things.mapIndexed { i, (image, k) -> pic(image, floor[i].x, floor[i].y, if (count > 9) 140f else 155f, 30f + i).apply { tag = k; rotation = (i % 5 - 2) * 9f } }.toMutableList<Actor>()
        items.forEach { launch { it.popIn() } }
        wait(0.4f)
        val spots = kinds.flatMapIndexed { i, k ->
            List(per) { n ->
                val columns = if (per <= 2) per else (per + 1) / 2
                val row = if (per <= 2) 0 else n / columns
                Spot(Offset(xs[i] + (n % columns - (columns - 1) / 2f) * w * 0.38f, top + h * (0.415f + 0.4f * row)), w * 0.62f, k)
            }
        }
        drag(items, spots) { a, _ ->
            a.pokeable = false
            a.z = 8f
            launch { val from = a.width; val r = a.rotation; tween(0.2f) { a.width = from + (w * 0.33f - from) * it; a.rotation = r * (1f - it) }; a.poke() }
        }
        wait(0.4f)
        celebrate()
    }
}

/** Finding pairs of animals. */
class MemoryScene(g: Game, level: Int) : Puzzle(g, level) {
    private inner class Card(val face: Int, at: Offset, val side: Float) : Actor(0, at, side, 10f) {
        /** 0 shows the back, 1 the animal. */
        var open = 0f
        override fun DrawScope.draw() {
            val squeeze = abs(cos(open * 3.1416f)).coerceAtLeast(0.03f)
            val w = side * squeeze * scale
            val h = side * scale * (1f + jelly)
            if (open > 0.5f) {
                card(at, w, h, Color.White, Color(0xFFFFC93C))
                sprite(face, at, side * 0.76f, scaleX = squeeze * scale, scaleY = scale)
            } else {
                card(at, w, h, Color(0xFF8E7BF2), Color(0xFFFFFFFF))
                sprite(drawable.i_paw_prints, at, side * 0.55f, scaleX = squeeze * scale, scaleY = scale, filter = ColorFilter.tint(Color(0x99FFFFFF), BlendMode.SrcIn))
            }
        }
    }

    override suspend fun script() {
        background = drawable.bg_meadow
        val pairs = table(3, 4, 5, 6, 8)
        say("Najdi dvojice")
        val columns = table(3, 4, 5, 4, 4)
        val size = table(270, 270, 250, 235, 205).toFloat()
        val gap = size + 30f
        val spots = grid(pairs * 2, columns, Offset(860f, 545f), gap, gap)
        val cards = ANIMALS.some(pairs).flatMap { listOf(it, it) }.shuffled(g.random).mapIndexed { i, f -> add(Card(f, spots[i], size)) }
        val hero = fan(130f, 960f, 0.38f)
        cards.forEach { launch { it.popIn() }; wait(0.05f) }
        wait(0.4f)
        // A short look at all the cards first, so that the first pair is not pure luck.
        cards.forEach { c -> launch { tween(0.3f) { c.open = it } } }
        wait(1.4f + pairs * 0.15f)
        cards.forEach { c -> launch { tween(0.3f) { c.open = 1f - it } } }
        wait(0.4f)
        val left = cards.toMutableList()
        var misses = 0
        while (left.isNotEmpty()) {
            val first = pick(left) as Card
            tween(0.25f) { first.open = it }
            // After several misses the hand and a gentle wobble point at the right card.
            if (misses >= 3) left.first { it !== first && it.face == first.face }.poke()
            val rest = left.filter { it !== first }
            var second: Card? = null
            val hintFor = rest.first { it.face == first.face }
            custom(object : Touch() {
                init { mistakes = misses }
                override fun down(at: Offset): Boolean { second = second ?: near(rest, at) as Card?; return false }
                override fun hint() = Hint.Tap(hintFor.at)
            }) { second != null }
            val other = second!!
            g.audio.play(Sound.TAP)
            tween(0.25f) { other.open = it }
            if (other.face == first.face) {
                misses = 0
                left -= first; left -= other
                g.audio.play(Sound.GOOD)
                listOf(first, other).forEach { it.poke(); it.pokeable = false; fx.burst(it.at, count = 5, size = 45f) }
                hero.rejoice(0.9f)
                wait(0.25f)
            } else {
                misses++
                wait(0.75f)
                tween(0.25f) { first.open = 1f - it; other.open = 1f - it }
            }
        }
        celebrate()
    }
}

/** Matching things with their shadows. */
class ShadowScene(g: Game, level: Int) : Puzzle(g, level) {
    override suspend fun script() {
        background = drawable.bg_party
        val n = table(3, 4, 5, 6, 8)
        say("Najdi stín")
        val things = THINGS.some(n)
        val size = if (n > 6) 165f else if (n > 4) 190f else 230f
        val gap = min(350f, 1400f / n)
        val spots = if (n <= 6) List(n) { Offset(800f + (it - (n - 1) / 2f) * gap, 310f) } else grid(n, 4, Offset(800f, 310f), 330f, 200f)
        val starts = if (n <= 6) List(n) { Offset(800f + (it - (n - 1) / 2f) * gap, 790f) } else grid(n, 8, Offset(800f, 800f), 188f, 0f)
        val order = things.shuffled(g.random)
        order.forEachIndexed { i, id ->
            add(Drawn(spots[i], size, 3f) { drawOval(Color(0x55FFFFFF), Offset(-size * 0.62f, -size * 0.62f), Size(size * 1.24f, size * 1.24f)) }).pokeable = false
            pic(id, spots[i].x, spots[i].y, size, 5f).apply { tint = Color(0xFF3B2A5C); alpha = 0.78f; pokeable = false }
        }
        val items = things.mapIndexed { i, id -> pic(id, starts[i].x, starts[i].y, size, 20f).apply { tag = id; bob = 4f; reach = min(reach, gap * 0.5f).coerceAtLeast(94f) } }.toMutableList<Actor>()
        items.forEach { launch { it.popIn() }; wait(0.06f) }
        wait(0.4f)
        drag(items, order.mapIndexed { i, id -> Spot(spots[i], if (n > 6) 120f else 165f, id) }) { a, _ ->
            a.pokeable = true
            a.z = 6f
            a.poke()
            fx.burst(a.at, drawable.i_sparkles, 5)
        }
        wait(0.4f)
        celebrate()
    }
}

/** Putting a picture together from big pieces with round tabs. */
class JigsawScene(g: Game, level: Int) : Puzzle(g, level) {
    override suspend fun script() {
        background = drawable.bg_room
        val columns = table(2, 2, 3, 3, 3)
        val rows = table(2, 2, 2, 2, 3)
        say("Slož obrázek")
        val side = 640f
        val cw = side / columns
        val ch = side / rows
        val origin = Offset(790f - side / 2, 530f - side / 2)
        val animal = listOf(drawable.i_lion, drawable.i_panda, drawable.i_fox, drawable.i_cat, drawable.i_dog, drawable.i_rabbit, drawable.i_dino, drawable.i_whale).random(g.random)
        val ground = if (animal == drawable.i_whale) drawable.bg_underwater else listOf(drawable.bg_meadow, drawable.bg_forest, drawable.bg_garden).random(g.random)
        val motif: DrawScope.() -> Unit = {
            sprite(ground, Offset(side / 2, side * 0.45f), 1400f, Offset(0.5f, 0.55f))
            sprite(animal, Offset(side / 2, side * 0.52f), side * 0.72f)
            sprite(drawable.i_butterfly, Offset(side * 0.14f, side * 0.16f), side * 0.17f)
            sprite(drawable.i_sun, Offset(side * 0.86f, side * 0.15f), side * 0.2f)
            sprite(drawable.i_tulip, Offset(side * 0.12f, side * 0.86f), side * 0.18f)
            sprite(drawable.i_toadstool, Offset(side * 0.88f, side * 0.86f), side * 0.18f)
        }
        // Tabs: +1 sticks out, -1 is a hole, seen from the left/upper piece.
        val right = List(rows) { List(columns - 1) { if (g.random.nextBoolean()) 1 else -1 } }
        val below = List(rows - 1) { List(columns) { if (g.random.nextBoolean()) 1 else -1 } }

        add(Drawn(origin, side, 2f) {
            drawRoundRect(Color(0xFFB87338), Offset(-22f, -22f), Size(side + 44f, side + 44f), CornerRadius(30f))
            drawRoundRect(Color(0xFFFFF7EA), Offset.Zero, Size(side, side), CornerRadius(8f))
        }).pokeable = false
        // The faint picture is a help; it fades away with higher levels.
        add(Drawn(origin, side, 3f) {
            clipPath(Path().apply { addRect(Rect(0f, 0f, side, side)) }) { motif() }
            drawRect(Color(0xFFFFF7EA), Offset.Zero, Size(side, side), alpha = 0.62f + 0.07f * level)
        }).pokeable = false

        fun shape(c: Int, r: Int): Path = Path().apply {
            val x = c * cw; val y = r * ch
            val t = min(cw, ch) * 0.17f
            moveTo(x, y)
            edge(Offset(x, y), Offset(x + cw, y), if (r == 0) 0 else -below[r - 1][c], t)
            edge(Offset(x + cw, y), Offset(x + cw, y + ch), if (c == columns - 1) 0 else right[r][c], t)
            edge(Offset(x + cw, y + ch), Offset(x, y + ch), if (r == rows - 1) 0 else below[r][c], t)
            edge(Offset(x, y + ch), Offset(x, y), if (c == 0) 0 else -right[r][c - 1], t)
            close()
        }

        val n = columns * rows
        val slots = List(n) { i -> if (i % 2 == 0) Offset(215f - (i / 2 % 2) * 60f, 0f) else Offset(1365f + (i / 2 % 2) * 60f, 0f) }
        val perSide = (n + 1) / 2
        val pieces = (0 until n).shuffled(g.random).mapIndexed { i, id ->
            val c = id % columns; val r = id / columns
            val half = Offset((c + 0.5f) * cw, (r + 0.5f) * ch)
            val path by lazy { shape(c, r) } // created when first drawn
            val y = 230f + (i / 2 + 0.5f) * (680f / perSide)
            add(Drawn(Offset(slots[i].x, y), min(cw, ch), 20f + i) {
                drawContext.canvas.save()
                drawContext.canvas.translate(-half.x, -half.y)
                clipPath(path) { motif() }
                drawPath(path, Color(0xCCFFFFFF), style = Stroke(6f, join = StrokeJoin.Round))
                drawPath(path, Color(0x55503070), style = Stroke(2f, join = StrokeJoin.Round))
                drawContext.canvas.restore()
            }).apply { tag = id; reach = min(cw, ch) * 0.55f }
        }.toMutableList<Actor>()
        val small = if (n > 6) 0.82f else 0.9f
        pieces.forEach { launch { it.popIn(size = small) } }
        wait(0.4f)
        val all = pieces.toList()
        drag(pieces, (0 until n).map { Spot(origin + Offset((it % columns + 0.5f) * cw, (it / columns + 0.5f) * ch), min(cw, ch) * 0.6f, it) }, sound = Sound.CHOP) { a, _ ->
            a.pokeable = false
            a.z = 5f
            launch { a.growTo(1f, 0.15f) }
            fx.burst(a.at, drawable.i_sparkles, 3, 40f)
        }
        wait(0.4f)
        g.audio.play(Sound.MAGIC)
        all.forEach { it.poke() }
        celebrate()
    }

    private fun Path.edge(a: Offset, b: Offset, tab: Int, t: Float) {
        if (tab == 0) { lineTo(b.x, b.y); return }
        val d = (b - a) / (b - a).getDistance()
        val out = Offset(d.y, -d.x) * tab.toFloat() // away from the piece, which is walked clockwise
        val m = (a + b) / 2f
        fun p(along: Float, away: Float) = m + d * (along * t) + out * (away * t)
        val s = p(-0.55f, 0f); lineTo(s.x, s.y)
        fun c(p1: Offset, p2: Offset, e: Offset) = cubicTo(p1.x, p1.y, p2.x, p2.y, e.x, e.y)
        c(p(-0.35f, 0.35f), p(-1.05f, 0.45f), p(-0.9f, 1.0f))
        c(p(-0.75f, 1.65f), p(0.75f, 1.65f), p(0.9f, 1.0f))
        c(p(1.05f, 0.45f), p(0.35f, 0.35f), p(0.55f, 0f))
        lineTo(b.x, b.y)
    }
}

/** Popping balloons of the shown colour. */
class BalloonScene(g: Game, level: Int) : Puzzle(g, level) {
    private val palette = listOf("červené" to 0xFFF0475F, "modré" to 0xFF4DA3FF, "žluté" to 0xFFFFCB2E, "zelené" to 0xFF4FC06B, "fialové" to 0xFFA97BFF, "oranžové" to 0xFFFF9336)

    override suspend fun script() {
        background = drawable.bg_sky
        val hero = fan(150f, 1010f, 0.46f)
        val colors = palette.some(table(2, 3, 4, 5, 6))
        val balloons = ArrayList<Balloon>()
        val lanes = 7
        fun spawn(color: Color, lane: Int, y: Float) = add(Balloon(Offset(330f + lane * 185f, y), color, 185f + g.random.nextInt(30), 20f + lane)).also {
            it.bob = 6f; it.reach = 120f; it.pokeable = false; balloons += it
        }
        val speed = 55f + level * 12f
        val drift = launch {
            while (true) {
                val dt = frame()
                balloons.toList().forEach { b ->
                    b.at -= Offset(0f, speed * dt)
                    // Nothing gets lost: balloons that fly away come back from below.
                    if (b.at.y < -190f) b.at = Offset(330f + g.random.nextInt(lanes) * 185f, 1230f)
                }
            }
        }
        val rounds = table(2, 2, 3, 3, 3)
        val order = List(rounds) { colors[it % colors.size] }
        for ((name, value) in order) {
            val color = Color(value)
            val goal = 3 + min(level, 2)
            say("Praskni $name balonky")
            val sign = add(Drawn(Offset(180f, 380f), 220f, 60f) {
                card(Offset.Zero, 220f, 300f)
                drawOval(color, Offset(-60f, -115f), Size(120f, 152f))
                drawOval(Color(0x88FFFFFF), Offset(-38f, -96f), Size(28f, 44f))
                for (i in 0 until goal) drawCircle(if (i < popped) color else Color(0xFFE4DDF2), 13f, Offset((i - (goal - 1) / 2f) * 38f, 95f))
            }).apply { pokeable = false }
            popped = 0
            launch { sign.popIn() }
            val missing = goal - balloons.count { it.color == color }
            val others = colors.filter { it.second != value }.map { Color(it.second) }
            // One of the right colour is on the stage from the start, the rest comes mixed.
            val fresh = listOf(color) + (List((missing - 1).coerceAtLeast(0)) { color } + List(3 + min(level, 3)) { others[it % others.size] }).shuffled(g.random)
            fresh.forEachIndexed { i, c -> spawn(c, (i * 3 + 1) % lanes, 640f + i * 85f) }
            tap(balloons, { (it as Balloon).color == color && it.at.y in 40f..950f }, { popped >= goal }) { b ->
                balloons.remove(b); remove(b)
                popped++
                g.audio.play(Sound.POP, 0.9f + g.random.nextFloat() * 0.3f)
                fx.splat(b.at, color)
                hero.rejoice(0.6f)
            }
            g.audio.play(Sound.GOOD)
            fx.burst(sign.at)
            wait(0.8f)
            launch { sign.popOut(); remove(sign) }
        }
        drift.cancel()
        balloons.forEach { b -> launch { b.moveTo(b.at - Offset(0f, 1300f), 2f) } }
        celebrate()
    }

    private var popped = 0
}

/** Picking the shown number of apples; the basket shows the count as dots. */
class ApplesScene(g: Game, level: Int) : Puzzle(g, level) {
    override suspend fun script() {
        background = drawable.bg_garden
        pic(drawable.p_apple_tree, 930f, 440f, 900f, 2f).pokeable = false
        val friend = add(g.friend(level, Offset(190f, 950f), 0.5f, 12f))
        val basket = pic(drawable.p_basket_big, 560f, 880f, 330f, 30f).apply { pokeable = false }
        val numbers = when (level) { 0 -> listOf(1, 2); 1 -> listOf(2, 3); 2 -> listOf(3, 2, 4); 3 -> listOf(4, 3, 5); else -> listOf(5, 4, 5) }
        val places = listOf(Offset(690f, 250f), Offset(850f, 140f), Offset(1030f, 230f), Offset(1210f, 180f), Offset(780f, 410f), Offset(980f, 400f), Offset(1180f, 380f))
        for (n in numbers) {
            var picked = 0
            val card = add(Drawn(Offset(230f, 300f), 300f, 60f) {
                card(Offset.Zero, 300f, 250f)
                label("$n", Offset(-85f, -4f), 120, Color(0xFFF0475F))
                for (i in 0 until n) {
                    val at = Offset(15f + (i % 3) * 55f, (i / 3 - (n - 1) / 3 / 2f) * 62f)
                    sprite(drawable.i_apple, at, 54f, alpha = if (i < picked) 1f else 0.28f)
                }
            }).apply { pokeable = false }
            card.popIn()
            say(when (n) { 1 -> "Natrhej jedno jablíčko"; 2, 3, 4 -> "Natrhej $n jablíčka"; else -> "Natrhej $n jablíček" })
            val apples = places.map { pic(drawable.i_apple, it.x, it.y, 130f, 20f).apply { bob = 3f } }.toMutableList<Actor>()
            apples.forEach { launch { it.popIn() } }
            wait(0.4f)
            drag(apples, listOf(Spot(Offset(560f, 800f), 280f, capacity = n)), snap = false, sound = null, done = { picked >= n }) { a, _ ->
                val i = picked++
                g.audio.play(Sound.XYLO[i])
                launch {
                    a.moveTo(Offset(560f + (i - 2) * 52f, 760f), 0.2f)
                    a.z = 29f
                    together({ a.moveTo(Offset(560f + (i - 2) * 52f, 795f - (i % 2) * 14f), 0.15f) }, { a.growTo(0.8f, 0.15f) })
                    basket.poke()
                    label = "${i + 1}"; labelAge = 0f
                }
            }
            wait(0.9f)
            friend.rejoice(1.4f)
            g.audio.play(Sound.YUMMY)
            fx.rising(friend.middle, count = 5, spread = 120f)
            wait(1.1f)
            val load = actors.filter { it.image == drawable.i_apple }
            load.forEach { launch { it.popOut(); remove(it) } }
            launch { card.popOut(); remove(card) }
            wait(0.4f)
        }
        celebrate()
    }

    private var label = ""
    private var labelAge = 9f
    override fun DrawScope.front() {
        labelAge += 1f / 60f
        if (labelAge < 1f) label(label, Offset(560f, 640f - 60f * labelAge), 130, Color(0xFFFF7A2E), alpha = min(1f, 2f - 2f * labelAge))
    }
}

/** Small, bigger, biggest: bowls for bears of matching sizes, or a row by size. */
class SizesScene(g: Game, level: Int) : Puzzle(g, level) {
    override suspend fun script() {
        background = drawable.bg_meadow
        val n = table(2, 3, 3, 4, 5)
        say("Každému správně velkou misku")
        val sizes = List(n) { 0.36f + it * (if (n <= 3) 0.17f else 0.36f / (n - 1)) }
        val ranks = (0 until n).toList().let { if (level < 2) it else it.shuffled(g.random) }
        val gap = 1380f / n
        val xs = List(n) { 800f + (it - (n - 1) / 2f) * gap }
        val species = if (level % 2 == 0) Species.BEAR else Species.PANDA
        val bears = ranks.mapIndexed { i, r -> add(Pal(species, Offset(xs[i], 660f), sizes[r], Outfit(Wear.entries[r % 5]), 5f)) }
        val widths = List(n) { 90f + it * (if (n <= 3) 85f else 190f / (n - 1)) }
        val starts = (0 until n).shuffled(g.random)
        val bowls = List(n) { r -> pic(drawable.p_bowl_food, xs[starts[r]], 900f, widths[r], 30f).apply { tag = r; reach = min(150f, gap * 0.48f) } }.toMutableList<Actor>()
        bowls.forEach { launch { it.popIn() } }
        wait(0.4f)
        val spots = ranks.mapIndexed { i, r -> Spot(Offset(xs[i], 715f), min(170f, gap * 0.6f), r) }
        drag(bowls, spots, onHover = { a, s -> bears.forEach { it.lookAt = a?.at }; bears.forEachIndexed { i, b -> b.wantsFood = s != null && s.at.x == xs[i] } },
            onMiss = { _, s -> bears[spots.indexOf(s)].let { b -> launch { b.sad = true; wait(1f); b.sad = false } } }) { a, s ->
            val bear = bears[xs.indexOf(s.at.x)]
            a.pokeable = false
            launch {
                bear.wantsFood = false
                wait(0.25f)
                bear.lookAt = a.at
                bear.chewing = true
                repeat(3) { g.audio.play(Sound.CHOMP, 1.25f - bear.size * 0.6f); fx.crumbs(a.at - Offset(0f, 30f), Color(0xFFFFD27A), 5, 0.6f); wait(0.28f) }
                bear.chewing = false
                bear.lookAt = null
                bear.rejoice(1.5f)
                fx.rising(bear.middle, count = 3, spread = 80f)
            }
        }
        wait(1.4f)
        celebrate()
    }
}

/** Leading animals to their homes. */
class HomesScene(g: Game, level: Int) : Puzzle(g, level) {
    private enum class Home(val animal: Int, val home: Int) {
        DOG(drawable.i_dog, drawable.p_doghouse), BEE(drawable.i_bee, drawable.p_hive), RABBIT(drawable.i_rabbit, drawable.p_burrow),
        PENGUIN(drawable.i_penguin, drawable.p_igloo), HORSE(drawable.i_horse, drawable.p_stable), FISH(drawable.i_fish, drawable.p_aquarium),
        DUCK(drawable.i_duck, drawable.p_pond), BIRD(drawable.i_bird, drawable.i_nest), SPIDER(drawable.i_spider, drawable.i_spider_web),
    }

    override suspend fun script() {
        background = drawable.bg_meadow
        val n = table(3, 3, 4, 4, 5)
        val rounds = table(1, 2, 2, 2, 2)
        // Nine homes; a longer game may meet an old friend again.
        val pool = Home.entries.toList().some(Home.entries.size)
        val homes = List(n * rounds) { pool[it % pool.size] }
        val hero = fan(120f, 985f, 0.4f)
        homes.chunked(n).forEachIndexed { round, set ->
            say("Kdo bydlí kde?")
            val gap = 1420f / n
            val size = min(300f, gap - 24f)
            val spotsAt = set.shuffled(g.random)
            val xs = List(n) { 800f + (it - (n - 1) / 2f) * gap }
            val houses = spotsAt.mapIndexed { i, h -> pic(h.home, xs[i], 360f, size, 5f).apply { pokeable = false } }
            val animals = set.mapIndexed { i, h -> pic(h.animal, 330f + (i + 0.5f) * (1190f / n), 820f, 190f, 20f).apply { tag = h; bob = 5f } }.toMutableList<Actor>()
            val all = animals.toList()
            (houses + animals).forEach { launch { it.popIn() } }
            wait(0.5f)
            drag(animals, spotsAt.mapIndexed { i, h -> Spot(Offset(xs[i], 400f), gap * 0.52f, h) }) { a, s ->
                a.bob = 0f
                a.z = 8f
                hero.rejoice(0.8f)
                houses[xs.indexOf(s.at.x)].poke()
                launch { val w = a.width; tween(0.25f) { a.width = w + (size * 0.44f - w) * it } }
                fx.rising(s.at, count = 4, spread = 90f)
            }
            wait(1f)
            if (round < rounds - 1) {
                (houses + all).forEach { a -> launch { a.popOut(); remove(a) } }
                wait(0.4f)
            }
        }
        celebrate()
    }
}

/** Leading the hero through a maze to a friend. */
class MazeScene(g: Game, level: Int) : Puzzle(g, level) {
    override suspend fun script() {
        background = drawable.bg_garden
        val columns = table(5, 6, 7, 8, 9)
        val rows = table(3, 3, 4, 5, 6)
        say("Doveď zvířátko ke kamarádovi")
        val maze = Maze(columns, rows, g.random)
        val cell = min(1360f / columns, 800f / rows)
        val origin = Offset(800f - columns * cell / 2, 550f - rows * cell / 2)
        fun center(c: Int) = origin + Offset((c % columns + 0.5f) * cell, (c / columns + 0.5f) * cell)
        add(Drawn(Offset.Zero, 0f, 2f) {
            val area = Size(columns * cell, rows * cell)
            drawRoundRect(Color(0x33203010), origin + Offset(-20f, -10f), Size(area.width + 40f, area.height + 44f), CornerRadius(50f))
            drawRoundRect(Color(0xFFFBE3B0), origin - Offset(22f, 22f), Size(area.width + 44f, area.height + 44f), CornerRadius(50f))
            for (line in 0..1) {
                val color = if (line == 0) Color(0xFF3E9A4E) else Color(0xFF69C865)
                val lift = if (line == 0) 5f else -3f
                val w = cell * if (line == 0) 0.2f else 0.15f
                fun wall(a: Offset, b: Offset) = drawLine(color, a + Offset(0f, lift), b + Offset(0f, lift), w, StrokeCap.Round)
                for (c in 0 until columns * rows) {
                    val p = origin + Offset(c % columns * cell, c / columns * cell)
                    if (c % columns == columns - 1 || !maze.open(c, c + 1)) wall(p + Offset(cell, 0f), p + Offset(cell, cell))
                    if (c / columns == rows - 1 || !maze.open(c, c + columns)) wall(p + Offset(0f, cell), p + Offset(cell, cell))
                    if (c % columns == 0) wall(p, p + Offset(0f, cell))
                    if (c / columns == 0) wall(p, p + Offset(cell, 0f))
                }
            }
        }).pokeable = false
        val goal = columns * rows - 1
        val feet = Offset(0f, cell * 0.36f)
        val size = cell * 0.76f / 760f
        val friend = add(g.friend(level + 1, center(goal) + feet, size, 10f))
        val hero = add(g.hero(center(0) + feet, size, 12f))
        hero.reach = cell
        // Strawberries lie along the way and invite the child forward.
        val way = maze.path(0, goal)
        val treats = way.drop(1).dropLast(1).filterIndexed { i, _ -> i % 3 == 1 }.associateWith { pic(drawable.i_strawberry, center(it).x, center(it).y, cell * 0.42f, 6f).apply { pokeable = false } }.toMutableMap()

        var here = 0
        val queue = ArrayDeque<Int>()
        fun cellAt(p: Offset): Int? {
            val x = ((p.x - origin.x) / cell).toInt(); val y = ((p.y - origin.y) / cell).toInt()
            return if (p.x < origin.x || p.y < origin.y || x >= columns || y >= rows) null else y * columns + x
        }
        launch {
            while (here != goal || queue.isNotEmpty()) {
                val next = queue.removeFirstOrNull()
                if (next == null) { hero.walking = false; frame(); continue }
                hero.walking = true
                val from = hero.at
                val to = center(next) + feet
                tween(0.17f, { it }) { hero.at = from + (to - from) * it }
                here = next
                treats.remove(next)?.let { t -> g.audio.play(Sound.CHOMP); fx.crumbs(t.at, Color(0xFFF23B5F)); remove(t); hero.rejoice(0.5f) }
            }
            hero.walking = false
        }
        custom(object : Touch() {
            var on = false
            override fun down(at: Offset): Boolean { on = true; lead(at); return true }
            override fun move(at: Offset) { if (on) lead(at) }
            override fun up(at: Offset) { on = false }
            /** The hero follows the finger only through open passages; a finger that jumps over a wall is led around it when near. */
            private fun lead(at: Offset) {
                val target = cellAt(at) ?: return
                val last = queue.lastOrNull() ?: here
                if (target == last) return
                val steps = maze.path(last, target).drop(1)
                if (steps.size <= 2) { queue += steps } else if (steps.size <= 4 && queue.isEmpty()) { queue += steps.first() }
            }
            override fun hint() = maze.path(here, goal).takeIf { it.size > 1 }?.let { p -> Hint.Trace(p.map { center(it) }) }
        }) { here == goal }
        hero.walking = false
        friend.rejoice(2f)
        hero.rejoice(2f)
        fx.rising(center(goal), count = 7, spread = 90f)
        wait(0.5f)
        celebrate()
    }
}

/** A perfect maze: exactly one way between any two cells. */
class Maze(private val columns: Int, private val rows: Int, random: kotlin.random.Random) {
    private val passages = HashSet<Pair<Int, Int>>()

    init {
        val seen = hashSetOf(0)
        val stack = ArrayDeque(listOf(0))
        while (stack.isNotEmpty()) {
            val c = stack.last()
            val next = around(c).filter { it !in seen }.randomOrNull(random)
            if (next == null) { stack.removeLast(); continue }
            passages += minOf(c, next) to maxOf(c, next)
            seen += next
            stack += next
        }
    }

    private fun around(c: Int) = buildList {
        if (c % columns > 0) add(c - 1)
        if (c % columns < columns - 1) add(c + 1)
        if (c >= columns) add(c - columns)
        if (c < columns * (rows - 1)) add(c + columns)
    }

    fun open(a: Int, b: Int) = (minOf(a, b) to maxOf(a, b)) in passages

    /** The only way from [a] to [b], including both ends. */
    fun path(a: Int, b: Int): List<Int> {
        val from = HashMap<Int, Int>()
        val queue = ArrayDeque(listOf(a))
        while (queue.isNotEmpty() && b !in from) {
            val c = queue.removeFirst()
            for (n in around(c)) if (n != a && n !in from && open(c, n)) { from[n] = c; queue += n }
        }
        return generateSequence(b) { if (it == a) null else from[it] }.toList().reversed()
    }
}

/** Finishing the repeating pattern of train wagons. */
class TrainScene(g: Game, level: Int) : Puzzle(g, level) {
    override suspend fun script() {
        background = drawable.bg_meadow
        add(Drawn(Offset(0f, 610f), 0f, 3f) {
            for (i in -8..34) drawRoundRect(Color(0xFF9A6A44), Offset(i * 62f - 300f, 0f), Size(34f, 40f), CornerRadius(8f))
            drawRect(Color(0xFF7B84A3), Offset(-1200f, 4f), Size(4000f, 11f))
            drawRect(Color(0xFF7B84A3), Offset(-1200f, 25f), Size(4000f, 11f))
        }).pokeable = false
        val hero = fan(130f, 990f, 0.4f)
        val rounds = 2
        val patterns = listOf(listOf(0, 1), listOf(0, 0, 1), listOf(0, 1, 2), listOf(0, 1, 1), listOf(0, 1, 2, 1))
        val loads = listOf(drawable.i_teddy, drawable.i_apple, drawable.i_gift, drawable.i_tulip, drawable.i_soccer, drawable.i_chick, drawable.i_pineapple)
        repeat(rounds) { round ->
            say("Doplň vláček")
            val pattern = patterns[(level + if (round == 0) 0 else level.coerceAtMost(1) * -1).coerceIn(patterns.indices)]
            val colors = PARTY_COLORS.some(3)
            val cargo = loads.some(3)
            val n = table(5, 6, 6, 7, 7) // at least one whole pattern stays visible
            val missing = if (level == 0) listOf(n - 1) else listOf(n - 2, n - 1)
            val kinds = List(n) { pattern[it % pattern.size] }
            val w = when (n) { 5 -> 226f; 6 -> 188f; else -> 162f }
            val y = 612f - w * 0.5f
            fun wagon(kind: Int, at: Offset, z: Float) = add(Drawn(at, w, z) {
                sprite(cargo[kind], Offset(0f, -w * 0.33f), w * 0.5f)
                sprite(drawable.p_wagon, Offset(0f, w * 0.17f), w, filter = ColorFilter.tint(colors[kind], BlendMode.Modulate))
            }).apply { tag = kind }
            val start = 445f
            val train = ArrayList<Actor>()
            // The engine picture faces left, so the train leaves to the left.
            val engine = pic(drawable.i_train, 210f, y - 36f, 330f, 12f)
            train += engine
            val xs = List(n) { start + it * (w + 2f) }
            kinds.forEachIndexed { i, k -> if (i !in missing) train += wagon(k, Offset(xs[i], y), 10f) }
            val holes = missing.map { i -> add(Drawn(Offset(xs[i], y), w, 9f) {
                drawRoundRect(Color(0x55FFFFFF), Offset(-w * 0.45f, -w * 0.35f), Size(w * 0.9f, w * 0.75f), CornerRadius(26f))
                drawRoundRect(Color.White, Offset(-w * 0.45f, -w * 0.35f), Size(w * 0.9f, w * 0.75f), CornerRadius(26f),
                    style = Stroke(7f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(24f, 18f))))
                label("?", Offset(0f, 0f), 90, Color.White)
            }).apply { pokeable = false } }
            train.forEach { it.at += Offset(1700f, 0f) }
            g.audio.play(Sound.TRAIN)
            train.forEach { a -> launch { a.moveTo(a.at - Offset(1700f, 0f), 1.4f) } }
            holes.forEach { it.visible = false }
            wait(1.5f)
            holes.forEach { launch { it.popIn() } }
            val need = missing.map { kinds[it] }
            val extra = (0..2).filter { it !in need || level > 0 }.take(if (level == 0) 1 else 2)
            val offer = (need + extra).shuffled(g.random)
            val items = offer.mapIndexed { i, k -> wagon(k, Offset(860f + (i - (offer.size - 1) / 2f) * (w + 36f), 865f), 30f) }.toMutableList<Actor>()
            items.forEach { launch { it.popIn() } }
            wait(0.4f)
            var placed = 0
            drag(items, missing.map { Spot(Offset(xs[it], y), w * 0.8f, kinds[it]) }, sound = Sound.CHOP, done = { placed == missing.size }) { a, s ->
                placed++
                a.z = 10f
                a.pokeable = false
                train += a
                holes.first { it.at.x == s.at.x }.visible = false
                fx.burst(a.at, drawable.i_sparkles, 4)
                hero.rejoice(0.7f)
            }
            wait(0.5f)
            items.forEach { launch { it.popOut() } }
            g.audio.play(Sound.TRAIN)
            val smoke = launch { while (true) { fx.rising(engine.at + Offset(-60f, -120f), drawable.i_cloud, 1, 15f); wait(0.25f) } }
            train.forEach { a -> launch { val from = a.at; tween(2.2f, { it * it }) { a.at = from - Offset(2000f * it, 0f) } } }
            wait(2.3f)
            smoke.cancel()
            (train + items + holes).forEach { remove(it) }
        }
        celebrate()
    }
}
