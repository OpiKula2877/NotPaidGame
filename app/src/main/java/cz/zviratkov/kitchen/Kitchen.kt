package cz.zviratkov.kitchen

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Drawn
import cz.zviratkov.core.Game
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Scene
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Spot
import cz.zviratkov.core.Wear
import cz.zviratkov.core.sprite
import kotlin.math.min
import kotlin.math.sin

/** Shared furniture of all cooking games: a table with the hero behind it. [level] counts from 0. */
abstract class Cooking(g: Game, protected val level: Int) : Scene(g) {
    protected lateinit var hero: Pal

    protected fun kitchen(tableTop: Float = 470f) {
        background = drawable.bg_kitchen
        add(Drawn(Offset.Zero, z = 20f) {
            sprite(drawable.kitchen_table, Offset(-400f, tableTop), 2400f, Offset.Zero)
            drawRect(Color(0xFFE79A52), Offset(-1200f, tableTop + 500f), Size(4000f, 900f))
        }).pokeable = false
        hero = add(cook(g.hero(Offset(250f, tableTop + 220f), 0.72f, 5f)))
    }

    /** Whoever cooks without a hat of their own gets a chef's hat. */
    protected fun cook(pal: Pal) = pal.apply { if (outfit.hat == null) outfit = outfit.with(Wear.CHEF) }

    /** A card with the ordered pictures; each gets a tick once it is done. */
    protected inner class Order(at: Offset, val images: List<Int>, private val tints: List<Color>? = null) {
        val ticked = BooleanArray(images.size)
        private val w = images.size * 112f + 50f
        val card = add(Drawn(at, w, 60f) {
            drawRoundRect(Color(0x33402050), Offset(-w / 2 + 6f, -72f), Size(w, 160f), CornerRadius(40f))
            drawRoundRect(Color.White, Offset(-w / 2, -80f), Size(w, 160f), CornerRadius(40f))
            drawRoundRect(Color(0xFFFFC93C), Offset(-w / 2, -80f), Size(w, 160f), CornerRadius(40f), style = Stroke(8f))
            images.forEachIndexed { i, id ->
                val x = (i - (images.size - 1) / 2f) * 112f
                val tint = tints?.get(i)
                sprite(id, Offset(x, 0f), 96f, alpha = if (ticked[i]) 0.35f else 1f,
                    filter = tint?.let { androidx.compose.ui.graphics.ColorFilter.tint(it, androidx.compose.ui.graphics.BlendMode.Modulate) })
                if (ticked[i]) tick(Offset(x, 6f))
            }
        }).apply { pokeable = false }

        fun wants(image: Int) = images.indices.any { !ticked[it] && images[it] == image }
        fun tick(image: Int) { images.indices.firstOrNull { !ticked[it] && images[it] == image }?.let { ticked[it] = true } }
        val done get() = ticked.all { it }
    }

    private fun androidx.compose.ui.graphics.drawscope.DrawScope.tick(at: Offset) {
        val p = Path().apply { moveTo(at.x - 28f, at.y); lineTo(at.x - 6f, at.y + 24f); lineTo(at.x + 34f, at.y - 28f) }
        drawPath(p, Color.White, style = Stroke(26f, cap = StrokeCap.Round))
        drawPath(p, Color(0xFF43B85C), style = Stroke(16f, cap = StrokeCap.Round))
    }

    protected fun <T> List<T>.some(n: Int) = shuffled(g.random).take(n)
}

/** Roll the dough, spread the sauce, add toppings (from level 2 by an order), bake and eat. */
class PizzaScene(g: Game, level: Int) : Cooking(g, level) {
    private class Topping(val image: Int, val at: Offset, val angle: Float)

    override suspend fun script() {
        kitchen()
        val middle = Offset(810f, 735f)
        var baked = 0f
        val toppings = ArrayList<Topping>()
        say("Rozválej těsto")
        val ball = pic(drawable.p_dough_ball, middle.x, middle.y, 330f, 30f)
        val pizza = add(Drawn(middle, 480f, 31f) {
            drawOval(Color(0x33502030), Offset(-235f, -200f), Size(480f, 460f))
            val crust = androidx.compose.ui.graphics.lerp(Color(0xFFF8DDA8), Color(0xFFDD9A4C), baked)
            drawCircle(crust, 240f, Offset.Zero)
            drawCircle(androidx.compose.ui.graphics.lerp(Color(0xFFFFEBC2), Color(0xFFF2BC6E), baked), 218f, Offset(-4f, -6f))
            if (saucy > 0f) {
                drawCircle(Color(0xFFE5492F), 196f, Offset.Zero, alpha = saucy)
                for (i in 0 until 9) drawCircle(Color(0xFFFFD766), 46f, Offset(130f * sin(i * 2.1f), 130f * sin(i * 3.7f + 1f)), alpha = 0.75f * saucy)
            }
            toppings.forEach { sprite(it.image, it.at, 92f, rotation = it.angle) }
        })
        pizza.scale = 0f
        val pin = pic(drawable.p_rolling_pin, middle.x, 560f, 640f, 60f)
        ball.popIn()
        repeat(3) { i ->
            val a = Offset(middle.x, 560f)
            val b = Offset(middle.x, 900f)
            val from = if (i % 2 == 0) a else b
            val to = if (i % 2 == 0) b else a
            var sounded = 0f
            slide(from, to, 330f) { p ->
                pin.at = from + (to - from) * p
                val grown = (i + p) / 3f
                ball.stretch = Offset(1f + grown * 0.4f, 1f - grown * 0.4f)
                ball.alpha = 1f - grown
                pizza.scale = 0.4f + 0.6f * grown
                if (p - sounded > 0.3f) { sounded = p; g.audio.play(Sound.SCRUB, 0.8f) }
            }
        }
        g.audio.play(Sound.GOOD)
        remove(ball)
        launch { pin.moveTo(Offset(middle.x, -200f), 0.4f); remove(pin) }

        say("Natři omáčku")
        val ladle = pic(drawable.p_ladle, 1220f, 640f, 200f, 60f)
        val pale = add(Drawn(middle, 420f, 32f) { }).apply { reach = 250f }
        val spreading = launch { while (true) { saucy = 1f - pale.alpha; frame() } }
        scrub(ladle, listOf(pale), 1500f, onRub = { fx.crumbs(it, Color(0xFFE5492F), 3, 0.5f) })
        spreading.cancel()
        tween(0.2f) { saucy = saucy + (1f - saucy) * it }
        g.audio.play(Sound.GOOD)
        launch { ladle.moveTo(Offset(1220f, -250f), 0.4f); remove(ladle) }

        say("Přidej, co máš na pizze rád")
        val kinds = listOf(drawable.p_salami, drawable.p_mush_slice, drawable.p_olive_ring, drawable.p_pepper_ring, drawable.p_basil, drawable.p_cheese_bits)
            .some(4 + min(level, 2))
        val order = if (level == 0) null else {
            val wanted = kinds.some(level + 1)
            Order(Offset(870f, 235f), (wanted + wanted + wanted.take(if (level == 2) 0 else 1)).sorted()).also { launch { it.card.popIn() } }
        }
        val places = listOf(Offset(1200f, 620f), Offset(1430f, 620f), Offset(1200f, 850f), Offset(1430f, 850f), Offset(190f, 860f), Offset(420f, 860f))
        val bowls = kinds.mapIndexed { i, _ -> pic(drawable.p_bowl, places[i].x, places[i].y + 40f, 205f, 25f).apply { pokeable = false } }
        val items = kinds.mapIndexed { i, image -> pic(image, places[i].x, places[i].y, 125f, 26f).apply { rotation = i * 40f } }.toMutableList()
        (bowls + items).forEach { launch { it.popIn() } }
        wait(0.4f)
        drag(items, listOf(Spot(middle, 260f, capacity = 50)), snap = false,
            fits = { a, _ -> order == null || order.wants(a.image) },
            done = { order?.done ?: (toppings.size >= 6) }) { a, _ ->
            var rel = a.at - middle
            if (rel.getDistance() > 165f) rel = rel / rel.getDistance() * 165f
            toppings.filter { (it.at - rel).getDistance() < 50f }.forEach { _ -> rel += Offset(38f, -30f) }
            toppings += Topping(a.image, rel, a.rotation)
            order?.tick(a.image)
            remove(a)
            val fresh = pic(a.image, a.home.x, a.home.y, 125f, 26f).apply { rotation = a.rotation }
            items += fresh
            launch { fresh.popIn(0.3f) }
        }
        hero.rejoice()
        (bowls + items + listOfNotNull(order?.card)).forEach { a -> launch { a.popOut(); remove(a) } }

        say("Šup do trouby")
        var heat = 0f
        val oven = pic(drawable.p_oven, 1950f, 690f, 480f, 28f)
        val glow = add(Drawn(Offset(1310f, 760f), 300f, 29f) {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD25A), Color(0x00FFB030)), Offset.Zero, 190f), 190f, Offset.Zero, alpha = heat)
        }).apply { pokeable = false }
        together({ oven.moveTo(Offset(1310f, 690f), 0.6f) }, { pizza.moveTo(Offset(640f, middle.y), 0.6f) })
        drag(mutableListOf<Actor>(pizza), listOf(Spot(Offset(1310f, 730f), 260f)), snap = false) { _, _ -> }
        together({ pizza.moveTo(Offset(1310f, 740f), 0.3f) }, { pizza.growTo(0.55f, 0.3f) })
        pizza.visible = false
        hero.lookAt = oven.at
        launch { tween(2.4f) { heat = it } }
        repeat(3) { wait(0.7f); oven.poke(); g.audio.play(Sound.BEEP, 1f + it * 0.12f); fx.rising(Offset(1310f, 420f), drawable.i_cloud, 2, 80f) }
        baked = 1f
        tween(0.3f) { heat = 1f - it }
        remove(glow)
        pizza.visible = true
        g.audio.play(Sound.GOOD)
        together({ pizza.moveTo(middle, 0.6f, 60f) }, { pizza.growTo(1f, 0.6f) }, { oven.moveTo(Offset(1950f, 690f), 0.6f) })
        hero.lookAt = null

        say("Dobrou chuť!")
        wait(0.6f)
        g.audio.play(Sound.CHOP)
        val slices = MutableList<Actor>(3) { pic(drawable.i_pizza, 640f + it * 200f, 760f, 190f, 40f) }
        pizza.popOut(0.2f)
        slices.forEach { launch { it.popIn() } }
        wait(0.4f)
        feed(hero, slices)
        wait(1.6f)
        celebrate()
    }

    private var saucy = 0f
}

/** Stacking a burger; from level 2 in the order shown on the picture. */
class BurgerScene(g: Game, level: Int) : Cooking(g, level) {
    /** [rise] is how much the burger grows, [height] the height of the picture, both at width 400. */
    private enum class Layer(val image: Int, val rise: Float, val height: Float) {
        PATTY(drawable.p_patty, 80f, 100f), CHEESE(drawable.p_cheese_slice, 20f, 95f), LETTUCE(drawable.p_lettuce, 42f, 90f),
        TOMATO(drawable.p_tomato_slice, 58f, 78f), ONION(drawable.p_onion_slice, 50f, 67f), PICKLE(drawable.p_pickle, 48f, 67f),
        TOP(drawable.p_bun_top, 165f, 189f)
    }

    override suspend fun script() {
        kitchen()
        val cx = 760f
        val floor = 920f
        val filling = when (level) {
            0 -> listOf(Layer.PATTY, Layer.CHEESE, Layer.LETTUCE)
            1 -> (listOf(Layer.PATTY, Layer.CHEESE) + listOf(Layer.LETTUCE, Layer.TOMATO, Layer.ONION).some(2)).shuffled(g.random)
            else -> listOf(Layer.PATTY, Layer.CHEESE, Layer.LETTUCE, Layer.TOMATO, Layer.ONION, Layer.PICKLE).shuffled(g.random)
        }
        val order = filling + Layer.TOP
        say(if (level == 0) "Postav hamburger" else "Postav hamburger podle obrázku")
        if (level > 0) add(Drawn(Offset(1330f, 260f), 300f, 60f) {
            drawRoundRect(Color.White, Offset(-170f, -190f), Size(340f, 380f), CornerRadius(44f))
            drawRoundRect(Color(0xFFFFC93C), Offset(-170f, -190f), Size(340f, 380f), CornerRadius(44f), style = Stroke(8f))
            var top = 150f
            val k = 0.56f
            sprite(drawable.p_bun_bottom, Offset(0f, top), 400f * k, Offset(0.5f, 1f)); top -= 96f * k
            order.forEach { sprite(it.image, Offset(0f, top - it.rise * k), 400f * k, Offset(0.5f, 0f)); top -= it.rise * k }
        }).also { launch { it.popIn() } }

        val plate = pic(drawable.plate, cx, floor + 6f, 560f, 24f).apply { pokeable = false }
        val bottom = pic(drawable.p_bun_bottom, cx, floor - 55f, 400f, 30f)
        launch { bottom.popIn() }
        val stack = arrayListOf(drawable.p_bun_bottom to Offset(0f, -55f))
        var top = floor - 96f
        val places = listOf(Offset(1190f, 620f), Offset(1430f, 660f), Offset(1190f, 760f), Offset(1430f, 800f), Offset(1190f, 900f), Offset(230f, 790f), Offset(230f, 920f), Offset(1430f, 930f))
        val items = order.shuffled(g.random).mapIndexed { i, l -> pic(l.image, places[i].x, places[i].y, 230f, 26f).apply { tag = l } }.toMutableList<Actor>()
        items.forEach { launch { it.popIn() } }
        wait(0.4f)
        var n = 0
        val spot = Spot(Offset(cx, top - 40f), 250f, capacity = 20)
        drag(items, listOf(spot), snap = false, fits = { a, _ ->
            if (level == 0) a.tag != Layer.TOP || n == order.size - 1 else a.tag == order[n]
        }) { a, _ ->
            val l = a.tag as Layer
            top -= l.rise
            n++
            a.z = 31f + n
            val to = Offset(cx, top + l.height / 2)
            stack += l.image to to - Offset(cx, floor)
            spot.at = Offset(cx, top - 40f)
            launch {
                val from = a.at
                tween(0.2f) { a.at = from + (to - from) * it; a.width = 230f + 170f * it }
                a.poke()
            }
            if (l == Layer.TOP) hero.rejoice()
        }
        wait(0.7f)
        say("Mňam!")
        val whole = add(Drawn(Offset(cx, floor), 420f, 80f) {
            stack.forEach { (image, at) -> sprite(image, at, 400f) }
        }).apply { reach = 330f }
        actors.removeAll { it.z in 29f..45f }
        fx.burst(Offset(cx, top))
        whole.growTo(0.6f, 0.4f)
        whole.at = Offset(cx, floor)
        feed(hero, mutableListOf(whole))
        remove(plate)
        wait(1.6f)
        celebrate()
    }
}

/** Cutting vegetables along dashed lines and cooking a soup from them. */
class ChoppingScene(g: Game, level: Int) : Cooking(g, level) {
    override suspend fun script() {
        kitchen()
        say("Nakrájej zeleninu na polévku")
        pic(drawable.p_board, 760f, 770f, 860f, 24f).pokeable = false
        val pot = pic(drawable.p_pot_big, 1390f, 740f, 380f, 26f)
        val cuts = level + 2
        val veg = listOf(drawable.i_carrot, drawable.i_cucumber, drawable.i_eggplant, drawable.i_tomato, drawable.i_bell_pepper, drawable.i_corn,
            drawable.i_mushroom, drawable.i_broccoli, drawable.i_onion, drawable.i_potato).some(level + 2)
        val knife = pic(drawable.i_knife, 1060f, 560f, 210f, 70f).apply { rotation = 45f; pokeable = false }
        val knifeHome = knife.at
        for (image in veg) {
            val w = 390f
            val open = FloatArray(cuts)
            var next = 0
            val piece = w / (cuts + 1)
            val item = add(Drawn(Offset(760f, 750f), w, 30f) {
                for (c in 0..cuts) {
                    val shift = (0 until cuts).sumOf { ((if (it < c) open[it] else -open[it]) * 11f).toDouble() }.toFloat()
                    translate(shift, 0f) {
                        clipRect(-w / 2 + c * piece, -w / 2, -w / 2 + (c + 1) * piece, w / 2) { sprite(image, Offset.Zero, w) }
                    }
                }
                if (next < cuts) {
                    val x = -w / 2 + (next + 1) * piece
                    val dash = PathEffect.dashPathEffect(floatArrayOf(26f, 24f))
                    drawLine(Color(0x99FFFFFF), Offset(x, -190f), Offset(x, 190f), 17f, StrokeCap.Round, dash)
                    drawLine(Color(0xFFF0475F), Offset(x, -190f), Offset(x, 190f), 9f, StrokeCap.Round, dash)
                }
            }).apply { reach = 260f; pokeable = false }
            item.popIn()
            repeat(cuts) { i ->
                val x = item.at.x - w / 2 + (i + 1) * piece
                val from = Offset(x, 550f)
                val to = Offset(x, 940f)
                slide(from, to, 190f) { p -> knife.at = from + (to - from) * p + Offset(20f, -60f) }
                next = i + 1
                g.audio.play(Sound.CHOP)
                fx.crumbs(Offset(x, 760f), Color(0xFFFFE9A8), 6)
                launch { tween(0.2f) { open[i] = it } }
                launch { knife.moveTo(knifeHome, 0.25f) }
                wait(0.12f)
            }
            hero.rejoice(0.8f)
            drag(mutableListOf<Actor>(item), listOf(Spot(Offset(1390f, 640f), 270f)), snap = false, sound = null) { a, _ ->
                launch {
                    together({ a.moveTo(Offset(1390f, 660f), 0.3f, 60f) }, { a.growTo(0.3f, 0.3f) })
                    remove(a)
                    g.audio.play(Sound.SPLASH)
                    pot.poke()
                    fx.crumbs(Offset(1390f, 610f), Color(0xFFFF9A3E), 10)
                }
            }
            wait(0.4f)
        }
        knife.popOut()
        say("Zamíchej")
        val spoon = pic(drawable.i_spoon, 1390f, 520f, 240f, 60f).apply { rotation = 180f }
        val stir = add(Drawn(Offset(1390f, 620f), 300f, 27f) { }).apply { reach = 210f }
        scrub(spoon, listOf(stir), 1300f, Sound.SPLASH, onRub = { fx.rising(Offset(1390f, 560f), drawable.i_bubbles, 1, 80f) })
        spoon.popOut()
        say("Dobrou chuť!")
        val soup = pic(drawable.i_pot, 1390f, 600f, 260f, 60f)
        soup.popIn()
        soup.moveTo(Offset(760f, 740f), 0.5f, 80f)
        feed(hero, mutableListOf(soup))
        wait(1.6f)
        celebrate()
    }
}

/** Icing, fruit and candles; at the end the candles are blown out with a finger. */
class CakeScene(g: Game, level: Int) : Cooking(g, level) {
    override suspend fun script() {
        kitchen()
        val friend = add(g.friend(2, Offset(1350f, 690f), 0.72f))
        val cake = pic(drawable.p_cake_base, 800f, 700f, 620f, 30f).apply { pokeable = false }
        cake.popIn()
        val colors = listOf(Color(0xFFFF9CC0), Color(0xFF9A6244), Color(0xFF9BE3C4), Color(0xFFFFE17A))
        val wantedColor = colors.random(g.random)
        val fruitKinds = listOf(drawable.i_strawberry, drawable.i_cherries, drawable.i_blueberries, drawable.i_kiwi).some(3)
        val fruitOrder = when (level) {
            0 -> null
            1 -> fruitKinds.take(2).let { it + it }
            else -> fruitKinds + fruitKinds
        }?.sorted()
        val candleCount = 3 + level

        say("Vyber polevu a natři dort")
        val order = fruitOrder?.let { Order(Offset(800f, 225f), listOf(drawable.p_icing_bag) + it, listOf(wantedColor) + List(it.size) { Color.White }) }
        val bags = colors.mapIndexed { i, c ->
            pic(drawable.p_icing_bag, listOf(120f, 330f, 1270f, 1480f)[i], 850f, 130f, 60f).apply { tint = c; tag = c }
        }
        bags.forEach { launch { it.popIn() } }
        wait(0.4f)
        val bag = pick(bags) { order == null || it.tag == wantedColor }
        order?.tick(drawable.p_icing_bag)
        bags.filter { it !== bag }.forEach { launch { it.popOut() } }
        val icing = pic(drawable.p_cake_icing, 800f, 700f, 620f, 31f).apply { tint = bag.tint; alpha = 0f; pokeable = false }
        val bare = add(Drawn(Offset(800f, 640f), 600f, 32f) { }).apply { reach = 300f }
        val link = launch { while (true) { icing.alpha = 1f - bare.alpha; frame() } }
        bag.moveTo(Offset(1130f, 560f), 0.3f)
        scrub(bag, listOf(bare), 1700f)
        link.cancel()
        icing.alpha = 1f
        icing.poke()
        g.audio.play(Sound.GOOD)
        bag.popOut()

        say("Ozdob dort ovocem")
        val count = fruitOrder?.size ?: 4
        val supply = (fruitOrder ?: (fruitKinds + fruitKinds)).let { it + if (level == 0) emptyList() else fruitKinds.take(2) }.shuffled(g.random)
        val trays = listOf(Offset(110f, 780f), Offset(280f, 780f), Offset(110f, 920f), Offset(280f, 920f), Offset(1320f, 780f), Offset(1490f, 780f), Offset(1320f, 920f), Offset(1490f, 920f))
        val fruit = supply.take(8).mapIndexed { i, image -> pic(image, trays[i].x, trays[i].y, 130f, 40f) }.toMutableList<Actor>()
        fruit.forEach { launch { it.popIn() } }
        val rim = List(count) { Spot(Offset(585f + 430f * it / (count - 1), 712f), 230f) }
        var placed = 0
        drag(fruit, rim, fits = { a, _ -> order == null || order.wants(a.image) }, done = { placed >= count }) { a, _ ->
            placed++
            order?.tick(a.image)
            launch { val w = a.width; tween(0.2f) { a.width = w + (88f - w) * it }; a.poke() }
        }
        fruit.forEach { launch { it.popOut() } }
        order?.let { launch { it.card.popOut() } }

        say("Zapíchni svíčky")
        val candles = MutableList<Actor>(candleCount) { pic(drawable.p_candle, 1240f + it * 66f, 850f, 52f, 40f).apply { reach = 110f } }
        candles.forEach { launch { it.popIn() } }
        val tops = List(candleCount) { Spot(Offset(800f + (it - (candleCount - 1) / 2f) * 64f, 480f), 230f) }
        drag(candles, tops) { a, _ -> a.poke() }
        wait(0.4f)
        val flames = tops.map { s -> pic(drawable.p_flame, s.at.x, s.at.y - 88f, 44f, 45f).apply { bob = 3f; reach = 80f; pokeable = false } }
        flames.forEach { g.audio.play(Sound.FIRE, 1.4f); launch { it.popIn() }; wait(0.18f) }
        launch { tween(0.6f) { veil = Color(0f, 0f, 0.15f, 0.38f * it) } }

        say("Sfoukni svíčky")
        scrub(null, flames, 130f, Sound.PUFF) { f -> fx.rising(f.at - Offset(0f, 30f), drawable.i_cloud, 1, 10f) }
        tween(0.4f) { veil = Color(0f, 0f, 0.15f, 0.38f * (1f - it)) }
        say("Mňam!")
        val slice = pic(drawable.i_shortcake, 620f, 880f, 190f, 60f)
        val slice2 = pic(drawable.i_shortcake, 980f, 880f, 190f, 60f)
        together({ slice.popIn() }, { slice2.popIn() })
        feed(hero, mutableListOf(slice))
        feed(friend, mutableListOf(slice2))
        wait(1.6f)
        celebrate()
    }
}

/** Fruit goes into the blender, the drink takes the mixed colour. */
class SmoothieScene(g: Game, level: Int) : Cooking(g, level) {
    private enum class Fruit(val image: Int, val color: Long) {
        STRAWBERRY(drawable.i_strawberry, 0xFFF2506B), BANANA(drawable.i_banana, 0xFFFFE27A), BLUEBERRY(drawable.i_blueberries, 0xFF6A6BE0),
        KIWI(drawable.i_kiwi, 0xFF9ED453), ORANGE(drawable.i_tangerine, 0xFFFF9E3D), PEACH(drawable.i_peach, 0xFFFFB08A),
        GRAPES(drawable.i_grapes, 0xFF9B5BD0), PINEAPPLE(drawable.i_pineapple, 0xFFFFD84A), APPLE(drawable.i_apple, 0xFFE94B55), MELON(drawable.i_watermelon, 0xFFFF6F7E)
    }

    override suspend fun script() {
        kitchen()
        val guest = add(g.friend(4, Offset(1360f, 690f), 0.72f))
        val drinkers = if (level == 2) listOf(hero, guest) else listOf(hero)
        for ((round, drinker) in drinkers.withIndex()) {
            val need = if (level == 0) 3 else level + 2
            say("Naházej ovoce do mixéru")
            var level01 = 0f
            var tone = Color.White
            val x = 800f
            val base = pic(drawable.p_blender_base, x, 880f, 330f, 45f)
            val pile = ArrayList<Actor>()
            val liquid = add(Drawn(Offset(x, 540f), 300f, 43f) {
                if (level01 > 0f) {
                    val top = 205f - 330f * level01
                    val half = 100f + (205f - top) * 0.075f
                    val p = Path().apply { moveTo(-half, top); lineTo(half, top); lineTo(98f, 205f); lineTo(-98f, 205f); close() }
                    drawPath(p, tone)
                    drawOval(androidx.compose.ui.graphics.lerp(tone, Color.White, 0.35f), Offset(-half, top - 14f), Size(half * 2, 28f))
                }
            }).apply { pokeable = false }
            val jar = pic(drawable.p_blender_jar, x + 14f, 575f, 330f, 46f).apply { pokeable = false }
            val kinds = Fruit.entries.toList().some(6)
            val order = if (level == 0) null else Order(Offset(if (drinker === hero) 520f else 1080f, 200f), kinds.take(need).map { it.image })
            val places = listOf(Offset(330f, 760f), Offset(520f, 880f), Offset(170f, 900f), Offset(1130f, 760f), Offset(1290f, 900f), Offset(1470f, 780f))
            val fruit = kinds.shuffled(g.random).mapIndexed { i, f -> pic(f.image, places[i].x, places[i].y, 165f, 60f).apply { tag = f } }.toMutableList<Actor>()
            (fruit + base + jar).forEach { launch { it.popIn() } }
            wait(0.4f)
            drag(fruit, listOf(Spot(Offset(x, 480f), 290f, capacity = need)), snap = false, fits = { a, _ -> order == null || order.wants(a.image) }, done = { pile.size >= need }) { a, _ ->
                order?.tick(a.image)
                val i = pile.size
                pile += a
                a.z = 42f
                launch {
                    together({ a.moveTo(Offset(x + if (i % 2 == 0) -45f else 45f, 690f - (i / 2) * 95f), 0.35f, 40f) }, { a.growTo(0.72f, 0.35f) })
                    jar.poke()
                }
            }
            fruit.forEach { launch { it.popOut() } }
            order?.let { launch { it.card.popOut() } }
            say("Zapni mixér")
            wait(0.4f)
            tapOn(base)
            tone = pile.map { Color((it.tag as Fruit).color) }.let { c -> Color(c.map { it.red }.average().toFloat(), c.map { it.green }.average().toFloat(), c.map { it.blue }.average().toFloat()) }
            val parts = listOf(jar, base, liquid)
            val rest = parts.map { it.at }
            tween(1.8f, { it }) { t ->
                val shake = Offset(6f * sin(t * 140f), 4f * sin(t * 170f))
                parts.forEachIndexed { i, a -> a.at = rest[i] + shake }
                pile.forEach { it.rotation = t * 900f; it.alpha = 1f - t; it.at = Offset(x + 60f * sin(t * 40f + pile.indexOf(it)), it.at.y) }
                level01 = t * (0.55f + 0.09f * need)
                if ((t * 9).toInt() != ((t - 0.02f) * 9).toInt()) g.audio.play(Sound.SCRUB, 0.7f)
            }
            parts.forEachIndexed { i, a -> a.at = rest[i] }
            pile.forEach { remove(it) }
            g.audio.play(Sound.GOOD)

            say("Nalij koktejl")
            var filled = 0f
            val glass = add(Drawn(Offset(1130f, 800f), 210f, 61f) {
                if (filled > 0f) {
                    val top = 128f - 215f * filled
                    val half = 62f + (128f - top) * 0.075f
                    drawPath(Path().apply { moveTo(-half, top); lineTo(half, top); lineTo(60f, 134f); lineTo(-60f, 134f); close() }, tone)
                }
                if (filled >= 1f) sprite(drawable.p_straw, Offset(24f, -70f), 85f)
                sprite(drawable.p_glass_tall, Offset.Zero, 200f)
            }).apply { reach = 190f }
            glass.popIn()
            tapOn(glass)
            g.audio.play(Sound.SPLASH)
            val start = level01
            tween(0.9f) { filled = it; level01 = start * (1f - it) }
            glass.poke()
            wait(0.3f)
            say("Na zdraví!")
            val juice = tone
            feed(drinker, mutableListOf(glass), juice)
            wait(1.2f)
            if (round < drinkers.lastIndex) { listOf(jar, base, liquid).forEach { launch { it.popOut(); remove(it) } }; wait(0.4f) }
        }
        celebrate()
    }
}

/** Customers show what they want, the child builds the cone. */
class IceCreamScene(g: Game, level: Int) : Cooking(g, level) {
    private val flavours = listOf(0xFFFF9CC0, 0xFFFFF0C2, 0xFF9A6244, 0xFFA5E8B8, 0xFF9CC4FF).map { Color(it) }

    override suspend fun script() {
        background = drawable.bg_meadow
        pic(drawable.p_stand, 800f, 520f, 1500f, 20f).pokeable = false
        val tubs = flavours.take(3 + level)
        tubs.forEachIndexed { i, c ->
            add(Drawn(tubAt(i, tubs.size), 200f, 25f) {
                drawOval(Color(0x33203050), Offset(-104f, 40f), Size(208f, 60f))
                drawRoundRect(Color(0xFFEFF4FF), Offset(-100f, 0f), Size(200f, 84f), CornerRadius(30f))
                drawOval(Color.White, Offset(-100f, -34f), Size(200f, 72f))
                drawOval(c, Offset(-86f, -28f), Size(172f, 58f))
            }).pokeable = false
        }
        repeat(3) { round ->
            val guest = add(g.friend(round * 2 + level, Offset(-200f, 800f), 0.62f, 8f))
            val wish = List(level + 1) { tubs.random(g.random) }
            val cherry = level == 2
            guest.walkTo(470f)
            val bubble = add(Drawn(Offset(800f, 420f), 260f, 60f) {
                drawCircle(Color.White, 22f, Offset(-150f, 60f)); drawCircle(Color.White, 13f, Offset(-186f, 78f))
                drawOval(Color.White, Offset(-125f, -165f), Size(250f, 330f))
                cone(wish, cherry, Offset(0f, 45f), 0.5f)
            })
            bubble.popIn()
            say("Jakou zmrzlinu si přeje?")
            val built = ArrayList<Color>()
            var topped = false
            val foot = Offset(1130f, 560f)
            val cone = add(Drawn(foot, 230f, 40f) { cone(built, topped, Offset.Zero, 1f) }).apply { pokeable = false }
            cone.popIn()
            val spot = Spot(foot - Offset(0f, 90f), 260f, capacity = 9)
            val scoops = tubs.mapIndexed { i, c -> scoop(i, tubs.size, c) }.toMutableList<Actor>()
            drag(scoops, listOf(spot), snap = false, fits = { a, _ -> a.tag == wish.getOrNull(built.size) }, done = { built.size == wish.size }) { a, _ ->
                built += a.tag as Color
                remove(a)
                cone.poke()
                val i = tubs.indexOf(a.tag)
                scoops += scoop(i, tubs.size, tubs[i])
            }
            scoops.forEach { launch { it.popOut(); remove(it) } }
            if (cherry) {
                val c = pic(drawable.i_cherries, 1380f, 500f, 130f, 60f)
                c.popIn()
                drag(mutableListOf<Actor>(c), listOf(Spot(foot - Offset(0f, 330f), 260f)), snap = false) { a, _ -> topped = true; remove(a); cone.poke() }
            }
            say("Podej zmrzlinu")
            cone.reach = 260f
            bubble.popOut()
            feed(guest, mutableListOf(cone), wish.last())
            wait(1f)
            launch { guest.walkTo(-250f); remove(guest) }
            wait(0.8f)
        }
        hero = add(g.hero(Offset(800f, 800f), 0.62f, 8f))
        hero.popIn()
        celebrate()
    }

    private fun tubAt(i: Int, n: Int) = Offset(800f + (i - (n - 1) / 2f) * 235f, 820f)
    private fun scoop(i: Int, n: Int, c: Color) = add(Actor(drawable.p_scoop, tubAt(i, n) - Offset(0f, 40f), 135f, 30f)).apply { tint = c; tag = c }

    private fun androidx.compose.ui.graphics.drawscope.DrawScope.cone(scoops: List<Color>, cherry: Boolean, at: Offset, k: Float) {
        sprite(drawable.p_cone, at, 150f * k, Offset(0.5f, 0.05f))
        scoops.forEachIndexed { i, c ->
            val y = at.y - (32f + i * 82f) * k
            sprite(drawable.p_scoop, Offset(at.x, y), 172f * k, filter = androidx.compose.ui.graphics.ColorFilter.tint(c, androidx.compose.ui.graphics.BlendMode.Modulate))
            sprite(drawable.p_scoop_shine, Offset(at.x, y), 172f * k)
        }
        if (cherry) sprite(drawable.i_cherries, Offset(at.x, at.y - (60f + scoops.size * 82f) * k), 88f * k)
    }
}

/** Scrubbing dishes with a sponge until they shine. */
class DishesScene(g: Game, level: Int) : Cooking(g, level) {
    override suspend fun script() {
        background = drawable.bg_sink
        hero = add(g.hero(Offset(1470f, 1010f), 0.62f, 60f))
        val tap = pic(drawable.p_tap, 420f, 330f, 270f, 50f).apply { flip = true }
        val dishes = listOf(drawable.p_dish_plate, drawable.p_dish_bowl, drawable.p_dish_mug, drawable.p_dish_pan).some(level + 2)
        val sponge = pic(drawable.i_sponge, 1150f, 420f, 190f, 90f).apply { pokeable = false }
        for ((n, image) in dishes.withIndex()) {
            say("Vydrhni nádobí")
            val width = if (image == drawable.p_dish_pan) 740f else 540f
            val center = Offset(if (image == drawable.p_dish_pan) 860f else 800f, 700f)
            val hub = Offset(if (image == drawable.p_dish_pan) center.x - 111f else if (image == drawable.p_dish_mug) center.x - 32f else center.x, center.y)
            val dish = pic(image, center.x, 1500f, width, 20f).apply { pokeable = false }
            dish.moveTo(center, 0.5f)
            val spots = 4 + level * 2
            val stains = List(spots) { i ->
                val a = 6.283f * i / spots + g.random.nextFloat() * 0.5f
                val r = if (i % 3 == 0) 60f else 150f
                pic(if (i % 2 == 0) drawable.p_stain else drawable.p_stain2, hub.x + r * sin(a), hub.y + r * sin(a + 1.57f), 120f, 21f)
                    .apply { rotation = i * 70f; reach = 75f; pokeable = false }
            }
            stains.forEach { launch { it.popIn() } }
            wait(0.4f)
            val foam = ArrayList<Actor>()
            scrub(sponge, stains, 420f, onRub = { at ->
                if (foam.size < 14) foam += pic(drawable.p_foam, at.x, at.y, 150f, 30f).apply { bob = 3f; pokeable = false }
                fx.rising(at, drawable.i_bubbles, 1, 40f)
            }) { g.audio.play(Sound.GOOD) }
            say("Pusť vodu")
            tapOn(tap)
            g.audio.play(Sound.SPLASH)
            val water = add(Drawn(Offset(540f, 330f), 60f, 45f) { t ->
                drawRoundRect(Color(0xCC8FDCFF), Offset(-26f + 3f * sin(t * 30f), 0f), Size(52f, 700f), CornerRadius(26f))
                drawRoundRect(Color(0x99FFFFFF), Offset(-10f, 0f), Size(12f, 700f), CornerRadius(6f))
            })
            foam.forEach { f -> launch { together({ f.moveTo(f.at + Offset(0f, 260f), 0.9f) }, { f.fadeTo(0f, 0.9f) }); remove(f) } }
            repeat(3) { fx.crumbs(Offset(540f, 700f), Color(0xFFBEEBFF), 8); g.audio.play(Sound.SPLASH, 1f + it * 0.1f); wait(0.3f) }
            remove(water)
            dish.poke()
            g.audio.play(Sound.STAR)
            fx.burst(hub, drawable.i_sparkles, 7, 90f)
            hero.rejoice()
            wait(0.8f)
            together({ dish.moveTo(Offset(720f + n * 165f, 205f), 0.6f, 40f) }, { dish.growTo(170f / width, 0.6f) })
            dish.z = 10f + n
        }
        sponge.popOut()
        celebrate()
    }
}
