package cz.zviratkov.stories

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Drawn
import cz.zviratkov.core.Game
import cz.zviratkov.core.Music
import cz.zviratkov.core.Outfit
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Spot
import cz.zviratkov.core.Wear
import cz.zviratkov.core.sprite
import kotlin.math.sin

/** Dressing up, building a snowman, feeding birds and sledding. */
class WinterStory(g: Game) : Story(g) {
    private var flakes = false

    override fun DrawScope.front() {
        if (flakes) for (i in 0 until 46) {
            val fall = (time * (60f + i % 5 * 18f) + i * 137f).mod(1400f) - 200f
            val x = (i * 211f).mod(2400f) - 400f + 30f * sin(time + i)
            drawCircle(Color.White, 5f + i % 4 * 2f, Offset(x, fall), alpha = 0.85f)
        }
    }

    private fun warm(p: Pal) = p.apply { outfit = outfit.copy(hat = Wear.BEANIE, neck = Wear.SCARF) }

    override suspend fun script() {
        page(drawable.bg_room) {
            enter(800f, 940f, 0.9f)
            hero.outfit = hero.outfit.copy(hat = null, neck = null)
        }
        say("Venku mrzne. Oblékni se teple")
        thought(Offset(1240f, 210f), drawable.i_snowflake).popIn()
        val clothes = listOf(Triple(drawable.hat_beanie, 260f, 560f), Triple(drawable.neck_scarf, 1330f, 560f), Triple(drawable.i_gloves, 290f, 850f))
            .map { (id, x, y) -> pic(id, x, y, 230f, 50f) }.toMutableList<Actor>()
        clothes.forEach { launch { it.popIn() } }
        wait(0.4f)
        drag(clothes, listOf(Spot(hero.at - Offset(0f, 400f), 330f, capacity = 3)), snap = false) { a, _ ->
            when (a.image) {
                drawable.hat_beanie -> hero.outfit = hero.outfit.copy(hat = Wear.BEANIE)
                drawable.neck_scarf -> hero.outfit = hero.outfit.copy(neck = Wear.SCARF)
            }
            remove(a)
            hero.poke()
            hero.rejoice()
            fx.burst(a.at, drawable.i_sparkles, 5)
        }
        wait(1.2f)

        page(drawable.bg_winter) { warm(enter(260f)) }
        flakes = true
        say("Postav sněhuláka")
        val x = 800f
        val balls = listOf(Triple(300f, 800f, 0), Triple(220f, 580f, 1), Triple(160f, 415f, 2))
        val snow = balls.map { (w, _, i) -> pic(drawable.p_snowball, listOf(1150f, 1400f, 1270f)[i], listOf(850f, 900f, 640f)[i], w, 20f + i).apply { tag = i } }
        snow.forEach { launch { it.popIn() } }
        wait(0.4f)
        val spots = balls.map { (_, y, i) -> Spot(Offset(x, y), 260f, i) }
        for (ball in snow) drag(mutableListOf(ball), listOf(spots[ball.tag as Int])) { a, _ -> a.pokeable = false; a.poke(); hero.rejoice(0.6f) }
        val face = add(Drawn(Offset(x, 400f), 150f, 30f) {
            for (s in floatArrayOf(-1f, 1f)) drawCircle(Color(0xFF3B3458), 10f, Offset(s * 28f, -12f))
            for (i in -2..2) drawCircle(Color(0xFF3B3458), 5.5f, Offset(i * 13f, 38f - (i * i) * 3f))
            for (i in 0..2) drawCircle(Color(0xFF3B3458), 9f, Offset(0f, 130f + i * 45f))
        }).apply { pokeable = false }
        face.popIn()
        val bits = mutableListOf(pic(drawable.i_carrot, 1180f, 880f, 150f, 40f), pic(drawable.i_top_hat, 1390f, 860f, 200f, 41f), pic(drawable.p_stick_arm, 1290f, 640f, 190f, 40f))
        bits.forEach { launch { it.popIn() } }
        wait(0.4f)
        val goals = mapOf(drawable.i_carrot to Offset(x + 6f, 408f), drawable.i_top_hat to Offset(x, 305f), drawable.p_stick_arm to Offset(x + 165f, 540f))
        bits.forEach { it.tag = it.image }
        drag(bits, goals.map { Spot(it.value, 260f, it.key) }) { a, _ ->
            a.pokeable = false
            when (a.image) {
                drawable.i_carrot -> launch { tween(0.2f) { a.width = 150f - 80f * it } }
                drawable.p_stick_arm -> pic(drawable.p_stick_arm, x - 165f, 540f, 190f, 19f).flip = true
            }
            fx.burst(a.at, drawable.i_snowflake, 5)
        }
        hero.rejoice(2f)
        wait(1.4f)

        page(drawable.bg_winter) {
            warm(enter(330f))
            pic(drawable.p_feeder, 960f, 660f, 420f, 10f).pokeable = false
        }
        say("Nasyp ptáčkům zrníčka")
        val seeds = List(3) { pic(drawable.p_seeds, 560f + it * 25f, 900f - it * 6f, 170f, 40f + it) }.toMutableList<Actor>()
        val table = Offset(960f, 555f)
        var servings = 0
        val birds = listOf(Triple(drawable.i_bird, 790f, 540f), Triple(drawable.i_parrot, 960f, 520f), Triple(drawable.i_chick, 1130f, 545f))
        drag(seeds, listOf(Spot(table, 280f, capacity = 3)), snap = false) { a, _ ->
            val (id, bx, by) = birds[servings++]
            launch {
                together({ a.moveTo(table, 0.2f) }, { a.growTo(0.5f, 0.2f) })
                fx.crumbs(table, Color(0xFFE8B75A), 10)
                remove(a)
                val b = pic(id, 1900f, 100f + by * 0.2f, 140f, 20f)
                b.moveTo(Offset(bx, by), 1f, 90f)
                repeat(3) { b.turnTo(-18f, 0.12f); g.audio.play(Sound.TAP, 1.5f); b.turnTo(0f, 0.12f) }
                fx.rising(b.at, drawable.i_note, 2, 40f)
            }
        }
        wait(2.6f)
        hero.rejoice()
        wait(1f)

        page(drawable.bg_winter) { pic(drawable.p_hill, 620f, 720f, 1500f, 5f).pokeable = false }
        say("Vytáhni sáňky na kopec")
        val bottom = Offset(1330f, 880f)
        val top = Offset(440f, 405f)
        warm(enter(bottom.x, bottom.y - 25f, 0.36f, 31f))
        val sled = pic(drawable.i_sled, bottom.x, bottom.y - 30f, 230f, 30f).apply { flip = true }
        fun ride(p: Offset) { sled.at = p - Offset(0f, 30f); hero.at = p - Offset(0f, 38f) }
        repeat(2) { round ->
            slide(bottom, top, 300f) { p -> ride(bottom + (top - bottom) * p - Offset(0f, 60f * sin(p * 3.14f) * 0.3f)) }
            g.audio.play(Sound.GOOD)
            say("Jedeme!")
            hero.cheering = true
            g.audio.play(Sound.WHOOSH, 0.8f)
            tween(1.5f, { it * it }) { p ->
                ride(top + (bottom - top) * p - Offset(0f, 30f * sin(p * 3.14f)))
                if ((p * 12).toInt() != ((p - 0.02f) * 12).toInt()) fx.crumbs(sled.at + Offset(0f, 60f), Color.White, 4, 0.7f)
            }
            hero.cheering = false
            hero.rejoice()
            if (round == 0) { wait(0.7f); say("Ještě jednou!") }
        }
        wait(1f)

        flakes = false
        page(drawable.bg_kitchen) {
            add(Drawn(Offset.Zero, z = 20f) { sprite(drawable.kitchen_table, Offset(-400f, 690f), 2400f, Offset.Zero) }).pokeable = false
            enter(800f, 920f, 1f, 5f)
            add(cz.zviratkov.core.Arms(hero, 25f))
        }
        say("A teď horké kakao")
        val cups = MutableList<Actor>(1) { pic(drawable.i_cocoa, 400f, 830f, 210f, 40f) }
        launch { repeat(4) { fx.rising(Offset(400f, 730f), drawable.i_cloud, 1, 20f); wait(0.5f) } }
        feed(hero, cups, Color(0xFFB97A4A))
        wait(1f)
        celebrate()
    }
}

/** Diving to a sunken treasure. */
class SubmarineStory(g: Game) : Story(g) {
    private var lamp: Actor? = null

    /** The yellow submarine with the hero in the middle window. */
    private inner class Sub(at: Offset, width: Float, z: Float) : Actor(drawable.p_submarine, at, width, z) {
        var pilot: Pal? = null
        override fun update(dt: Float) { super.update(dt); pilot?.update(dt) }
        override fun DrawScope.draw() {
            picture()
            pilot?.let { p ->
                val x = width * (330f / 620f - 0.5f) * if (flip) -1f else 1f
                p.at = at + Offset(x, width * (236f - 210f) / 620f + 530f * p.size + shift)
                with(p) { draw() }
            }
        }
    }

    private fun sub(x: Float, y: Float, width: Float = 420f) = add(Sub(Offset(x, y), width, 40f)).apply {
        pilot = g.hero(Offset.Zero, width / 620f * 0.24f).apply { headOnly = true; outfit = outfit.copy(hat = null) }
        bob = 8f
    }

    override fun DrawScope.front() { lamp?.let { darkness(it.at + Offset(if (it.flip) -120f else 120f, 0f), 290f, 0.62f) } }

    private fun sea() = add(Drawn(Offset.Zero, z = 15f) { t ->
        for (row in 0..2) for (i in -3..14) drawCircle(listOf(Color(0xFF6CC5FF), Color(0xFF4DA8EE), Color(0xFF3A8FDB))[row], 110f,
            Offset(i * 165f + 30f * sin(t + row), 860f + row * 90f + 8f * sin(t * 2f + i)))
        drawRect(Color(0xFF3A8FDB), Offset(-1200f, 1020f), Size(4000f, 800f))
    }).apply { pokeable = false }

    override suspend fun script() {
        page(drawable.bg_sky) {
            sea()
            enter(300f, 780f, 0.55f, 12f)
        }
        val boat = add(Sub(Offset(980f, 690f), 640f, 14f)).apply { bob = 10f }
        say("Nastup do ponorky")
        hero.reach = 200f
        drag(mutableListOf<Actor>(hero), listOf(Spot(boat.at, 330f)), snap = false) { _, _ -> }
        together({ hero.moveTo(Offset(970f, 700f), 0.4f, 130f) }, { hero.growTo(0.25f, 0.4f) })
        remove(hero)
        boat.pilot = g.hero(Offset.Zero, 0.248f).apply { headOnly = true; outfit = outfit.copy(hat = null) }
        g.audio.play(Sound.POP)
        boat.poke()
        wait(0.7f)
        g.audio.play(Sound.SPLASH)
        together({ boat.moveTo(Offset(1000f, 1350f), 1.8f) }, { boat.turnTo(14f, 1.2f) })

        page(drawable.bg_underwater) { }
        say("Odhrň řasy z cesty")
        val s1 = sub(-300f, 480f)
        val weeds = listOf(620f, 900f, 1180f).map { pic(drawable.p_seaweed, it, 640f, 290f, 30f).apply { reach = 210f } }
        val shy = listOf(drawable.i_fish2, drawable.i_snail, drawable.i_blowfish).mapIndexed { i, id -> pic(id, weeds[i].at.x + 20f, 760f, 150f, 20f).apply { bob = 6f; pokeable = false } }
        s1.moveTo(Offset(260f, 480f), 1.2f)
        sweep(weeds) { w ->
            val f = shy[weeds.indexOf(w)]
            f.pokeable = true; f.poke()
            fx.rising(f.at, drawable.i_bubbles, 3, 60f)
        }
        shy.forEach { it.poke() }
        s1.moveTo(Offset(1950f, 480f), 1.9f)

        page(drawable.bg_underwater) { }
        say("Rybka se zamotala do sítě!")
        val s2 = sub(-300f, 420f, 380f)
        val fish = add(Faced(drawable.i_fish, Offset(930f, 520f), 300f, 20f, Offset(-0.24f, 0.02f), 0.001f))
        fish.bob = 4f
        val net = pic(drawable.p_net, 930f, 520f, 480f, 21f).apply { reach = 280f; pokeable = false }
        s2.moveTo(Offset(280f, 420f), 1f)
        val scissors = pic(drawable.i_scissors, 1330f, 760f, 200f, 60f)
        scissors.popIn()
        scrub(scissors, listOf(net), 1500f, Sound.CHOP, onRub = { fx.crumbs(it, Color(0xFFE3C78E), 4) })
        launch { scissors.popOut() }
        g.audio.play(Sound.MAGIC)
        fx.rising(fish.at, count = 8)
        tween(1.8f) { t ->
            fish.at = Offset(930f + 330f * sin(t * 6.28f), 520f - 170f * sin(t * 12.56f) * 0.8f)
            fish.flip = kotlin.math.cos(t * 6.28f) > 0f
        }
        wait(0.3f)
        together({ fish.moveTo(Offset(2100f, 420f), 1.6f) }, { s2.moveTo(Offset(1900f, 420f), 1.9f) })

        page(drawable.bg_underwater) { }
        val s3 = sub(260f, 330f, 330f)
        lamp = s3
        say("Posviť si a najdi klíč")
        val shells = listOf(Offset(560f, 760f), Offset(850f, 450f), Offset(1120f, 800f)).map { pic(drawable.i_shell, it.x, it.y, 140f, 20f).apply { pokeable = false } }
        val key = pic(drawable.i_key, 1390f, 430f, 150f, 20f).apply { bob = 10f; pokeable = false }
        val finds = (shells + key).toMutableList<Actor>()
        steer(s3, finds) { a ->
            a.poke()
            fx.rising(a.at, drawable.i_bubbles, 4, 60f)
            g.audio.play(if (a === key) Sound.STAR else Sound.POP)
            if (a !== key) launch { val pearl = add(Drawn(a.at, 60f, 22f) { drawCircle(Color(0xFFFFF3F8), 26f, Offset.Zero); drawCircle(Color.White, 9f, Offset(-8f, -9f)) }); pearl.moveTo(a.at - Offset(0f, 90f), 0.5f); pearl.fadeTo(0f, 0.6f); remove(pearl) }
        }
        lamp = null
        fx.burst(key.at)
        wait(1f)

        page(drawable.bg_underwater) { }
        say("Odemkni truhlu")
        val s4 = sub(-300f, 380f)
        val chest = pic(drawable.p_chest_closed, 1030f, 740f, 440f, 20f)
        s4.moveTo(Offset(330f, 380f), 1f)
        val key2 = pic(drawable.i_key, 420f, 720f, 170f, 50f)
        key2.popIn()
        drag(mutableListOf(key2), listOf(Spot(chest.at, 270f)), sound = Sound.BEEP) { _, _ -> }
        key2.turnTo(90f, 0.4f)
        g.audio.play(Sound.CHOP)
        remove(key2)
        chest.image = drawable.p_chest_open
        chest.at -= Offset(0f, 45f)
        chest.poke()
        g.audio.play(Sound.FANFARE)
        fx.burst(chest.at - Offset(0f, 100f), drawable.i_gem, 8, 80f)
        fx.burst(chest.at - Offset(0f, 100f), drawable.i_star, 10)
        say("Poklad!")
        listOf(drawable.i_dolphin to Offset(620f, 640f), drawable.i_octopus to Offset(1400f, 560f), drawable.i_fish to Offset(980f, 300f)).forEach { (id, to) ->
            launch { val f = pic(id, 1950f, 300f, 190f, 25f); f.moveTo(to, 1.2f, 60f); f.bob = 12f }
        }
        wait(1.3f)
        s4.pilot?.cheering = true
        celebrate(3f)
    }
}

/** Preparing a birthday party for a friend. */
class BirthdayStory(g: Game) : Story(g) {
    override suspend fun script() {
        page(drawable.bg_party) { enter(300f) }
        val friend = g.friend(1, Offset.Zero)
        say("Kamarád má narozeniny!")
        thought(Offset(640f, 330f), drawable.i_cake, drawable.i_calendar, left = true).popIn()
        wait(1.4f)
        actors.removeAll { it.z == 300f }
        say("Nafoukni balonky")
        val pump = pic(drawable.p_pump, 800f, 790f, 270f, 20f).apply { reach = 240f }
        pump.popIn()
        val colors = listOf(Color(0xFFFF6F87), Color(0xFFFFC93C), Color(0xFF5BB8FF))
        colors.forEachIndexed { n, c ->
            val balloon = add(Balloon(Offset(800f, 560f), c, 230f)).apply { scale = 0.2f; pokeable = false }
            tapOn(pump, 3) { i ->
                g.audio.play(Sound.PUFF, 0.9f + i * 0.15f)
                launch { pump.stretch = Offset(1.06f, 0.88f); wait(0.12f); pump.stretch = Offset(1f, 1f) }
                launch { balloon.growTo(0.2f + 0.27f * (i + 1), 0.25f) }
            }
            wait(0.3f)
            g.audio.play(Sound.GOOD)
            launch { balloon.moveTo(Offset(1150f + n * 150f, 330f + (n % 2) * 90f), 0.8f, 60f); balloon.bob = 12f }
        }
        hero.rejoice()
        launch { pump.popOut() }
        wait(0.8f)
        say("Pověs girlandu")
        val chain = pic(drawable.p_garland, 800f, 830f, 700f, 40f).apply { reach = 260f }
        chain.popIn()
        drag(mutableListOf(chain), listOf(Spot(Offset(620f, 150f), 280f))) { a, _ -> a.z = 4f; a.poke(); launch { val w = a.width; tween(0.2f) { a.width = w + 300f * it } } }
        hero.rejoice()
        wait(1.1f)

        page(drawable.bg_party) { enter(260f) }
        say("Zabal dárek")
        val box = pic(drawable.p_box_open, 830f, 780f, 420f, 20f).apply { pokeable = false }
        val teddy = pic(drawable.i_teddy, 1280f, 800f, 220f, 40f)
        teddy.popIn()
        drag(mutableListOf(teddy), listOf(Spot(Offset(830f, 640f), 280f)), snap = false) { a, _ ->
            launch { a.moveTo(Offset(830f, 560f), 0.2f); a.z = 19f; a.moveTo(Offset(830f, 740f), 0.35f); remove(a); box.poke() }
        }
        wait(0.6f)
        val lid = pic(drawable.p_box_lid, 1270f, 800f, 460f, 40f)
        lid.popIn()
        drag(mutableListOf(lid), listOf(Spot(Offset(830f, 640f), 280f)), sound = Sound.CHOP) { _, _ -> }
        val bow = pic(drawable.p_box_bow, 1270f, 800f, 260f, 41f)
        bow.popIn()
        drag(mutableListOf(bow), listOf(Spot(Offset(830f, 530f), 280f))) { a, _ -> a.poke() }
        g.audio.play(Sound.MAGIC)
        fx.burst(Offset(830f, 650f), drawable.i_sparkles, 9)
        hero.rejoice(1.6f)
        wait(1.3f)

        page(drawable.bg_meadow) { }
        say("Pozvi kamarády")
        val houses = listOf(300f, 800f, 1300f).mapIndexed { i, x -> pic(listOf(drawable.i_house, drawable.i_hut, drawable.i_house)[i], x, 560f, 340f, 5f).apply { pokeable = false } }
        val letters = houses.mapIndexed { i, _ -> pic(drawable.i_envelope, 600f + i * 200f, 890f, 150f, 40f) }.toMutableList<Actor>()
        letters.forEach { launch { it.popIn() } }
        wait(0.4f)
        val guests = ArrayList<Pal>()
        drag(letters, houses.map { Spot(it.at, 240f) }, snap = false) { a, s ->
            launch {
                a.popOut()
                val p = add(g.friend(2 + guests.size, s.at + Offset(130f, 200f), 0.36f, 20f))
                guests += p
                g.audio.play(Sound.GIGGLE)
                p.popIn()
                p.rejoice(1.5f)
            }
        }
        wait(1.8f)

        page(drawable.bg_party) {
            pic(drawable.p_garland, 800f, 110f, 1100f, 4f).pokeable = false
            enter(250f, 900f, 0.5f)
            guests.forEachIndexed { i, _ -> add(g.friend(2 + i, Offset(listOf(520f, 1110f, 1380f)[i], 880f), 0.48f)) }
            pic(drawable.p_cake_base, 815f, 830f, 470f, 50f).pokeable = false
            pic(drawable.p_cake_icing, 815f, 830f, 470f, 51f).apply { pokeable = false; tint = Color(0xFFFFB3CF) }
        }
        veil = Color(0f, 0f, 0.15f, 0.3f)
        add(friend).apply { at = Offset(1800f, 790f); size = 0.52f; z = 20f; outfit = outfit.copy(hat = Wear.PARTY) }
        val flames = List(4) { i ->
            val cx = 815f + (i - 1.5f) * 52f
            pic(drawable.p_candle, cx, 665f, 36f, 52f).pokeable = false
            pic(drawable.p_flame, cx, 603f, 34f, 53f).apply { bob = 3f; reach = 75f; pokeable = false }
        }
        friend.walkTo(815f, 790f, 700f)
        friend.rejoice(2f)
        say("Sfouknete spolu svíčky!")
        scrub(null, flames, 130f, Sound.PUFF) { f -> fx.rising(f.at - Offset(0f, 30f), drawable.i_cloud, 1, 10f) }
        tween(0.3f) { veil = Color(0f, 0f, 0.15f, 0.3f * (1f - it)) }
        fx.confetti()
        g.audio.play(Sound.CELEBRATE)
        actors.filterIsInstance<Pal>().forEach { it.rejoice(2f) }
        wait(1.6f)
        say("Klepni na dárek")
        val gift = pic(drawable.i_gift, 815f, 900f, 260f, 60f)
        gift.popIn()
        tapOn(gift, 2) { g.audio.play(Sound.UNWRAP) }
        launch { gift.popOut() }
        fx.burst(gift.at)
        val toy = pic(drawable.i_teddy, 815f, 880f, 230f, 61f)
        toy.popIn()
        together({ toy.moveTo(Offset(1000f, 560f), 0.6f, 60f) }, { toy.growTo(0.8f, 0.6f) })
        say("Všechno nejlepší!")
        celebrate(3f)
    }
}

/** A balloon with a string, coloured by code. */
class Balloon(at: Offset, val color: Color, width: Float, z: Float = 30f) : Actor(0, at, width, z) {
    override fun DrawScope.draw() {
        val k = width * scale / 200f
        val c = at + Offset(0f, shift)
        val sway = 8f * sin(time * 1.7f)
        for (i in 0..5) drawLine(Color(0xAAFFFFFF), c + Offset(sway * sin(i * 0.9f), 118f + i * 20f) * k, c + Offset(sway * sin((i + 1) * 0.9f), 138f + i * 20f) * k, 4f * k, StrokeCap.Round)
        drawOval(color, c + Offset(-82f, -112f) * k, Size(164f, 212f) * k)
        drawOval(Color(0x22301050), c + Offset(-70f, 10f) * k, Size(140f, 88f) * k)
        drawOval(Color(0x88FFFFFF), c + Offset(-52f, -86f) * k, Size(38f, 62f) * k)
        drawRoundRect(color, c + Offset(-15f, 94f) * k, Size(30f, 20f) * k, CornerRadius(8f * k))
    }
}

/** The calm end of the day; it finishes quietly. */
class GoodNightStory(g: Game) : Story(g) {
    override val music get() = Music.CALM
    override val quiet get() = true

    override suspend fun script() {
        page(drawable.bg_bathroom) {
            enter(800f, 1130f, 1.05f)
            hero.outfit = Outfit(Wear.PAJAMA)
        }
        say("Vyčisti zoubky")
        val brush = pic(drawable.i_toothbrush, 1240f, 760f, 260f, 60f).apply { pokeable = false }
        val teeth = add(Drawn(hero.mouthAt, 150f, 40f) { }).apply { reach = 150f; pokeable = false }
        hero.lookAt = Offset(800f, 420f)
        val brushing = launch { while (true) { hero.wantsFood = true; frame() } }
        scrub(brush, listOf(teeth), 1700f, onRub = { fx.rising(it, drawable.i_bubbles, 1, 40f) })
        brushing.cancel()
        hero.wantsFood = false
        hero.lookAt = null
        brush.popOut()
        fx.burst(hero.mouthAt, drawable.i_sparkles, 7, 80f)
        g.audio.play(Sound.STAR)
        hero.rejoice(1.6f)
        wait(1.6f)

        page(drawable.bg_bathroom) {
            enter(800f, 900f, 0.75f, 10f)
            hero.outfit = Outfit(hero.outfit.shirt)
            pic(drawable.i_bathtub, 800f, 760f, 640f, 20f).pokeable = false
        }
        say("A teď do vany")
        val duck = pic(drawable.i_duck, 1290f, 880f, 160f, 40f)
        val mud = listOf(Offset(-90f, -430f), Offset(100f, -400f), Offset(-20f, -520f)).map { pic(drawable.p_mud, 800f + it.x, 900f + it.y, 110f, 15f).apply { reach = 90f; pokeable = false } }
        val sponge = pic(drawable.i_sponge, 330f, 820f, 190f, 60f).apply { pokeable = false }
        scrub(sponge, mud, 420f, onRub = { fx.rising(it, drawable.i_bubbles, 2, 60f) }) { g.audio.play(Sound.GOOD) }
        sponge.popOut()
        duck.moveTo(Offset(960f, 640f), 0.7f, 120f)
        g.audio.play(Sound.SPLASH)
        hero.rejoice(1.6f)
        wait(1.6f)

        page(drawable.bg_bedroom) { enter(300f, 930f, 0.5f); hero.outfit = Outfit(Wear.PAJAMA) }
        say("Ukliď hračky")
        val box = pic(drawable.p_crate, 1230f, 790f, 380f, 10f).apply { pokeable = false }
        val toys = listOf(Triple(drawable.i_soccer, 560f, 900f), Triple(drawable.i_car, 800f, 930f), Triple(drawable.i_puzzle, 700f, 760f))
            .map { (id, x, y) -> pic(id, x, y, 150f, 40f) }.toMutableList<Actor>()
        drag(toys, listOf(Spot(Offset(1230f, 700f), 280f, capacity = 3)), snap = false) { a, _ ->
            launch { a.moveTo(Offset(1230f, 610f), 0.2f); a.z = 9f; a.moveTo(Offset(1230f, 760f), 0.3f); remove(a); box.poke() }
        }
        wait(1f)
        hero.rejoice()

        lateinit var lampPic: Actor
        page(drawable.bg_bedroom) {
            pic(drawable.p_bedside, 780f, 700f, 1000f, 5f).pokeable = false
            enter(610f, 830f, 0.52f, 10f)
            hero.outfit = Outfit(Wear.PAJAMA)
            lampPic = pic(drawable.i_lantern, 1430f, 620f, 190f, 8f)
        }
        hero.rotation = -78f
        hero.at = Offset(585f, 850f)
        val bear = pic(drawable.i_teddy, 640f, 720f, 130f, 11f)
        say("Přikryj kamaráda")
        val blanket = pic(drawable.p_blanket, 800f, 910f, 520f, 40f)
        blanket.popIn()
        drag(mutableListOf(blanket), listOf(Spot(Offset(900f, 690f), 300f)), sound = Sound.PUFF) { a, _ -> a.z = 12f; launch { val w = a.width; tween(0.25f) { a.width = w + 130f * it } } }
        hero.sleeping = true
        bear.poke()
        wait(0.8f)
        say("Zhasni lampičku")
        tapOn(lampPic)
        g.audio.play(Sound.TAP)
        tween(1f) { veil = Color(0.06f, 0.05f, 0.25f, 0.62f * it) }
        fx.rising(Offset(480f, 520f), drawable.i_zzz, 2, 30f)
        wait(1.2f)

        page(drawable.bg_space) { }
        say("Rozsviť hvězdičky")
        val moon = add(Faced(drawable.i_moon_face, Offset(1230f, 260f), 330f, 10f, Offset.Zero, 0.001f)).apply { bob = 6f; pokeable = false }
        val stars = listOf(Offset(260f, 330f), Offset(500f, 640f), Offset(740f, 300f), Offset(960f, 620f), Offset(1330f, 720f))
            .map { pic(drawable.i_star, it.x, it.y, 150f, 20f).apply { alpha = 0.6f; tint = Color(0xFF8F8AC8); bob = 5f; pokeable = false } }
        val dark = stars.toMutableList()
        tap(dark, done = { dark.isEmpty() }) { a ->
            g.audio.play(Sound.XYLO[(4 - (dark.size - 1)).coerceIn(0, 4)], 0.75f)
            dark -= a
            a.tint = null; a.alpha = 1f; a.image = drawable.i_glowing_star
            a.poke()
        }
        moon.poke()
        say("Dobrou noc")
        fx.rising(Offset(1230f, 260f), drawable.i_zzz, 3, 90f)
        wait(1.5f)
        tween(1.6f) { veil = Color(0.05f, 0.04f, 0.2f, 0.45f * it) }
        wait(0.8f)
    }
}
