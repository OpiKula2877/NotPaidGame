package cz.zviratkov.stories

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Drawn
import cz.zviratkov.core.Game
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Species
import cz.zviratkov.core.Outfit
import cz.zviratkov.core.Spot
import cz.zviratkov.core.Wear
import cz.zviratkov.core.sprite
import kotlin.math.sin

/** The hero looks for a lost teddy bear: at home, in the forest, over a stream and in the dark. */
class LostTeddyStory(g: Game) : Story(g) {
    private var light: Actor? = null

    override fun DrawScope.front() { light?.let { darkness(it.at, 250f) } }

    override suspend fun script() {
        page(drawable.bg_bedroom) {
            pic(drawable.p_bedside, 330f, 700f, 560f, 5f).pokeable = false
            enter(800f).sad = true
        }
        val cloud = thought(Offset(1040f, 420f), drawable.i_teddy)
        say("Kde je můj medvídek?")
        cloud.popIn()
        val blanket = pic(drawable.p_blanket, 370f, 700f, 420f, 6f)
        val box = pic(drawable.p_crate, 1180f, 830f, 260f, 6f)
        val bag = pic(drawable.i_backpack, 1440f, 800f, 230f, 6f)
        listOf(blanket, box, bag).forEach { launch { it.popIn() } }
        wait(0.6f)
        val places = mutableListOf(blanket, box, bag)
        val finds = mapOf(blanket to drawable.i_socks, box to drawable.i_soccer, bag to drawable.i_apple)
        tap(places, done = { places.isEmpty() }) { a ->
            places -= a
            a.poke()
            g.audio.play(Sound.POP)
            hero.lookAt = a.at
            launch {
                val find = pic(finds.getValue(a), a.at.x, a.at.y - 40f, 120f, 7f)
                launch { find.popIn(0.2f) }
                find.moveTo(a.at + Offset(if (a.at.x < 800f) 260f else -170f, 130f), 0.6f, 120f)
            }
        }
        wait(1f)
        val steps = List(3) { pic(drawable.i_paw_prints, 950f + it * 210f, 950f - it * 12f, 110f, 4f).apply { rotation = 90f; alpha = 0f } }
        steps.forEach { g.audio.play(Sound.TAP); launch { it.fadeTo(1f, 0.3f) }; wait(0.3f) }
        cloud.popOut()
        hero.sad = false
        hero.rejoice()
        hero.walkTo(1850f, 950f, 560f)

        page(drawable.bg_forest) { enter(-150f, 940f) }
        say("Podívej se za keře")
        val bushes = listOf(430f, 830f, 1230f).map { pic(drawable.p_bush, it, 740f, 380f, 20f) }
        val hidden = listOf(drawable.i_hedgehog, drawable.i_squirrel, drawable.i_paw_prints).mapIndexed { i, id ->
            pic(id, bushes[i].at.x, 770f, 190f, 10f).apply { pokeable = false }
        }
        hero.walkTo(230f, 940f)
        sweep(bushes) { b ->
            val h = hidden[bushes.indexOf(b)]
            h.pokeable = true
            launch { wait(0.2f); h.poke(); g.audio.play(if (h === hidden[2]) Sound.STAR else Sound.GIGGLE); fx.rising(h.at, count = 3, spread = 90f) }
        }
        wait(1f)
        hero.rejoice()
        hero.walkTo(1850f, 940f, 620f)

        page(drawable.bg_meadow) {
            pic(drawable.p_stream, 800f, 905f, 620f, 2f).pokeable = false
            pic(drawable.i_frog, 1120f, 760f, 120f, 6f)
            enter(-150f, 830f)
        }
        say("Jak se dostat přes potok?")
        val log = pic(drawable.p_log, 330f, 940f, 560f, 40f)
        hero.walkTo(250f, 830f)
        hero.sad = true
        drag(mutableListOf(log), listOf(Spot(Offset(800f, 840f), 280f))) { a, _ ->
            a.z = 10f
            g.audio.play(Sound.CHOP)
            launch { val w = a.width; tween(0.25f) { a.width = w + (680f - w) * it } }
        }
        hero.sad = false
        hero.walkTo(480f, 830f)
        hero.walkTo(1120f, 822f, 330f)
        hero.rejoice()
        hero.walkTo(1850f, 830f, 620f)

        page(drawable.bg_forest) {
            pic(drawable.i_owl, 1330f, 330f, 150f, 5f).bob = 4f
            light = pic(drawable.i_lantern, 420f, 640f, 130f, 60f)
            enter(230f, 950f)
        }
        say("Posviť si lucerničkou")
        val tracks = mutableListOf<Actor>(
            pic(drawable.i_paw_prints, 640f, 860f, 110f, 6f), pic(drawable.i_paw_prints, 900f, 720f, 110f, 6f),
            pic(drawable.i_paw_prints, 1130f, 860f, 110f, 6f), pic(drawable.i_paw_prints, 1400f, 720f, 110f, 6f))
        tracks.forEach { it.alpha = 0.55f; it.pokeable = false }
        steer(light!!, tracks) { a -> g.audio.play(Sound.STAR); a.alpha = 1f; a.poke(); hero.rejoice(0.7f); fx.burst(a.at, count = 5, size = 45f) }
        wait(0.5f)
        light = null
        hero.walkTo(1850f, 940f, 620f)

        page(drawable.bg_meadow) {
            pic(drawable.p_apple_tree, 1050f, 480f, 800f, 4f).pokeable = false
            enter(-150f, 940f)
        }
        val teddy = pic(drawable.i_teddy, 980f, 330f, 190f, 20f).apply { rotation = -12f; bob = 5f; pokeable = false }
        val bird = pic(drawable.i_bird, 1170f, 300f, 110f, 20f)
        say("Tam je! Podej žebřík")
        hero.walkTo(420f)
        hero.rejoice()
        val ladder = pic(drawable.i_ladder, 200f, 640f, 400f, 25f).apply { rotation = -8f }
        ladder.popIn()
        drag(mutableListOf(ladder), listOf(Spot(Offset(930f, 640f), 300f))) { a, _ ->
            g.audio.play(Sound.CHOP)
            launch { val w = a.width; tween(0.2f) { a.width = w + (560f - w) * it; a.rotation = -8f * (1f - it) } }
        }
        hero.walkTo(700f)
        say("Klepni na medvídka")
        tapOn(teddy)
        g.audio.play(Sound.WHOOSH)
        hero.armPose = 0.9f
        launch { bird.moveTo(Offset(1700f, 60f), 1.6f, 120f) }
        together({ teddy.moveTo(hero.at + Offset(0f, -130f), 0.8f, 60f) }, { teddy.turnTo(0f, 0.8f) })
        carry(hero, teddy)
        g.audio.play(Sound.YUMMY)
        hero.rejoice(2f)
        fx.rising(hero.middle, count = 8)
        wait(2f)

        page(drawable.bg_bedroom) {
            pic(drawable.p_bedside, 330f, 700f, 560f, 5f).pokeable = false
            enter(800f)
        }
        carry(hero, pic(drawable.i_teddy, 800f, 800f, 170f))
        say("Doma je nejlíp")
        fx.rising(hero.middle, count = 8)
        celebrate()
    }
}

/** Building a rocket, flying among the stars and meeting an alien on the Moon. */
class MoonStory(g: Game) : Story(g) {
    override suspend fun script() {
        page(drawable.bg_meadow) { enter(270f) }
        say("Poletíme na Měsíc! Postav raketu")
        val c = Offset(800f, 520f)
        class Part(val image: Int, val offset: Offset, val width: Float, val from: Offset, val z: Float)
        val parts = listOf(
            Part(drawable.p_rocket_fins, Offset(0f, 190f), 485f, Offset(1290f, 840f), 20f),
            Part(drawable.p_rocket_body, Offset(0f, 38f), 300f, Offset(1390f, 500f), 21f),
            Part(drawable.p_rocket_nose, Offset(0f, -240f), 300f, Offset(500f, 330f), 22f))
        val shades = parts.map { pic(it.image, c.x + it.offset.x, c.y + it.offset.y, it.width, 10f).apply { tint = Color.Black; alpha = 0.22f; pokeable = false } }
        val pieces = parts.map { p -> pic(p.image, p.from.x, p.from.y, p.width * 0.8f, p.z).apply { tag = p } }.toMutableList<Actor>()
        val built = pieces.toList()
        pieces.forEach { launch { it.popIn() } }
        wait(0.4f)
        drag(pieces, parts.map { Spot(c + it.offset, 230f, it) }) { a, _ ->
            a.pokeable = false
            launch { val w = a.width; tween(0.2f) { a.width = w + ((a.tag as Part).width - w) * it }; a.poke() }
            fx.burst(a.at, drawable.i_sparkles, 5)
        }
        wait(0.4f)
        val rocket = add(Rocket(c, 1f))
        (built + shades).forEach { remove(it) }
        say("Nastupovat!")
        hero.reach = 200f
        hero.rejoice()
        drag(mutableListOf<Actor>(hero), listOf(Spot(c, 300f)), snap = false) { _, _ -> }
        together({ hero.moveTo(Offset(800f, 640f), 0.35f, 80f) }, { hero.growTo(0.3f, 0.35f) })
        remove(hero)
        rocket.pilot = Rocket.pilot(g)
        g.audio.play(Sound.POP)
        val button = add(Drawn(Offset(1330f, 770f), 260f, 50f) {
            drawCircle(Color(0xFF59618A), 130f, Offset(0f, 14f))
            drawCircle(Color(0xFFDDE4F2), 122f, Offset.Zero)
            drawCircle(Color(0xFFC92B4B), 92f, Offset(0f, 6f))
            drawCircle(Color(0xFFFF5F6D), 88f, Offset(0f, -4f))
            drawCircle(Color(0x66FFFFFF), 26f, Offset(-34f, -40f))
        }).apply { reach = 190f }
        button.popIn()
        say("3 … 2 … 1 …")
        tapOn(button, 3) { g.audio.play(Sound.BEEP, 1f + it * 0.2f); rocket.poke(); fx.rising(Offset(800f, 860f), drawable.i_cloud, 3, 160f) }
        say("Start!")
        g.audio.play(Sound.ROCKET)
        tween(0.7f) { rocket.flame = it; rocket.at = c + Offset(5f * sin(it * 90f), 0f) }
        fx.rising(Offset(800f, 900f), drawable.i_cloud, 14, 380f)
        tween(1.6f, { it * it }) { rocket.at = c - Offset(0f, 1300f * it) }

        page(drawable.bg_space) { }
        say("Posbírej hvězdičky")
        val ship = add(Rocket(Offset(300f, 780f), 0.42f, pilot = Rocket.pilot(g))).apply { rotation = 25f; flame = 0.7f }
        val stars = listOf(Offset(560f, 460f), Offset(830f, 250f), Offset(1080f, 560f), Offset(1330f, 300f), Offset(1400f, 800f), Offset(780f, 800f))
            .map { pic(drawable.i_glowing_star, it.x, it.y, 150f, 10f).apply { bob = 12f; reach = 130f; pokeable = false } }.toMutableList<Actor>()
        stars.forEach { launch { it.popIn() } }
        var n = 0
        steer(ship, stars) { a ->
            g.audio.play(Sound.XYLO[n++.coerceAtMost(7)])
            fx.burst(a.at, count = 7)
            launch { a.popOut() }
        }
        ship.flip = false
        wait(0.6f)

        say("Pozor, kameny!")
        val rocks = List(5) { i -> pic(drawable.i_rock, 1750f + i * 40f, 170f + i * 165f, 190f + (i % 2) * 40f, 20f).apply { bob = 16f; rotation = i * 50f } }
        val lanes = listOf(1150f, 760f, 1290f, 900f, 1180f)
        together({ ship.moveTo(Offset(260f, 520f), 1f) }, { ship.turnTo(90f, 1f) }, { rocks.forEachIndexed { i, r -> launch { r.moveTo(Offset(lanes[i], r.at.y), 1.4f) } }; wait(1.4f) })
        val left = rocks.toMutableList()
        tap(left, done = { left.isEmpty() }) { r ->
            left -= r
            g.audio.play(Sound.POP, 0.8f)
            fx.splat(r.at, Color(0xFFB9BFD6), 14)
            fx.burst(r.at, count = 4)
            launch { r.popOut(0.15f) }
        }
        wait(0.4f)
        g.audio.play(Sound.WHOOSH)
        ship.moveTo(Offset(1900f, 480f), 0.9f)

        page(drawable.bg_moon) { }
        val lander = add(Rocket(Offset(430f, -300f), 0.75f, 12f, Rocket.pilot(g))).apply { flame = 0.8f }
        g.audio.play(Sound.ROCKET, 1.2f)
        lander.moveTo(Offset(430f, 610f), 1.9f)
        lander.flame = 0f
        fx.rising(Offset(430f, 860f), drawable.i_cloud, 8, 220f)
        wait(0.4f)
        lander.pilot = null
        enter(430f, 800f, 0.3f)
        g.audio.play(Sound.POP)
        together({ hero.moveTo(Offset(700f, 930f), 0.6f, 120f) }, { tween(0.6f) { hero.size = 0.3f + 0.25f * it } })
        say("Zapíchni vlajku")
        val flag = pic(drawable.p_flag, 1430f, 840f, 230f, 40f)
        flag.popIn()
        drag(mutableListOf(flag), listOf(Spot(Offset(1010f, 700f), 260f))) { a, _ -> a.z = 14f; a.poke(); hero.rejoice(1.6f); fx.burst(a.at) }
        wait(1f)
        val alien = pic(drawable.i_alien, 1340f, 1150f, 260f, 13f)
        g.audio.play(Sound.GIGGLE)
        alien.moveTo(Offset(1340f, 800f), 0.6f, 60f)
        val wish = thought(Offset(1200f, 480f), drawable.i_cookie, left = true)
        wish.popIn()
        say("Mimozemšťánek má hlad")
        val cookie = pic(drawable.i_cookie, 800f, 830f, 140f, 60f)
        cookie.popIn()
        drag(mutableListOf(cookie), listOf(Spot(alien.at, 260f))) { a, _ -> launch { a.popOut(0.5f) }; repeat(3) { i -> launch { wait(i * 0.2f); g.audio.play(Sound.CHOMP) } } }
        wait(0.6f)
        wish.popOut()
        alien.poke()
        g.audio.play(Sound.YUMMY)
        fx.rising(alien.at, count = 8)
        hero.rejoice(1.6f)
        wait(1.6f)

        page(drawable.bg_meadow) {
            add(g.friend(1, Offset(330f, 930f), 0.5f))
            add(g.friend(5, Offset(1290f, 930f), 0.5f))
        }
        say("Klepni a otevři padák")
        val pilot = Rocket.pilot(g)
        val capsule = add(object : Actor(drawable.p_capsule, Offset(800f, -160f), 260f, 30f) {
            override fun update(dt: Float) { super.update(dt); pilot.update(dt) }
            override fun DrawScope.draw() {
                picture()
                pilot.at = at + Offset(0f, -10f + 530f * pilot.size)
                with(pilot) { draw() }
            }
        }).apply { reach = 260f }
        capsule.moveTo(Offset(800f, 330f), 1.2f)
        capsule.bob = 14f
        tapOn(capsule)
        val chute = pic(drawable.p_chute, 800f, 30f, 520f, 29f)
        g.audio.play(Sound.PUFF)
        chute.popIn(0.3f)
        capsule.bob = 0f
        tween(2.4f) { t ->
            capsule.at = Offset(800f + 40f * sin(t * 9f), 330f + 460f * t)
            chute.at = capsule.at - Offset(0f, 300f)
        }
        g.audio.play(Sound.GOOD)
        chute.popOut()
        enter(800f, 930f, 0.5f, 40f)
        hero.popIn()
        say("Hurá, zpátky doma!")
        celebrate(3f)
    }
}

/** The journey of a water drop from a cloud to the sea and back. */
class DropStory(g: Game) : Story(g) {
    private fun drop(x: Float, y: Float, width: Float = 170f, z: Float = 30f) = add(Faced(drawable.i_droplet, Offset(x, y), width, z, Offset(0f, 0.13f), 0.95f))
    private fun cloudy(x: Float, y: Float, width: Float) = add(Faced(drawable.i_cloud, Offset(x, y), width, 20f, Offset(0f, 0.08f), 0.7f)).apply { bob = 8f }

    override suspend fun script() {
        page(drawable.bg_sky) { }
        val cloud = cloudy(800f, 320f, 620f).apply { reach = 330f }
        cloud.popIn()
        say("Klepni na mráček")
        tapOn(cloud, 3) {
            g.audio.play(Sound.SPLASH, 1.1f)
            repeat(4) { i -> launch {
                val d = pic(drawable.i_droplet, 620f + i * 120f, 440f, 60f, 10f)
                d.moveTo(d.at + Offset(0f, 750f), 0.9f); remove(d)
            } }
        }
        val first = drop(800f, 430f, 190f, 25f)
        first.popIn()
        wait(0.5f)
        g.audio.play(Sound.WHOOSH)
        first.moveTo(Offset(800f, 1250f), 1.2f)

        page(drawable.bg_meadow) { enter(1390f, 930f, 0.5f).sad = true }
        say("Kytičky mají žízeň")
        val flowers = listOf(330f, 680f, 1030f).map { pic(drawable.i_wilted, it, 830f, 230f, 10f) }
        val fresh = listOf(drawable.i_tulip, drawable.i_sunflower, drawable.i_rose)
        val drops = listOf(330f, 680f, 1030f).map { drop(it, 300f).apply { bob = 8f } }.toMutableList<Actor>()
        drops.forEach { launch { it.popIn() } }
        wait(0.4f)
        drag(drops, flowers.map { Spot(it.at - Offset(0f, 30f), 230f, null) }, sound = Sound.SPLASH) { a, s ->
            val f = flowers.first { it.at.x == s.at.x }
            launch {
                a.popOut()
                f.image = fresh[flowers.indexOf(f)]
                f.poke()
                g.audio.play(Sound.MAGIC)
                fx.burst(f.at, drawable.i_sparkles, 6)
                hero.sad = false
                hero.rejoice()
            }
        }
        wait(1.2f)

        page(drawable.bg_meadow) {
            add(Drawn(Offset(0f, 0f), z = 2f) { t ->
                // A brook running across the whole meadow, bank first, water over it.
                fun band(top: Float, bottom: Float) = Path().apply {
                    moveTo(-400f, top)
                    for (i in 0 until 6) quadraticTo(-200f + i * 400f, top + if (i % 2 == 0) -44f else 44f, i * 400f, top)
                    lineTo(2000f, bottom)
                    for (i in 5 downTo 0) quadraticTo(-200f + i * 400f, bottom + if (i % 2 == 0) -44f else 44f, -400f + i * 400f, bottom)
                    close()
                }
                drawPath(band(638f, 962f), Color(0xFFD7B07A))
                drawPath(band(662f, 938f), Color(0xFF5CB6F4))
                drawPath(band(690f, 850f), Color(0xFF79C9FA))
                for (row in 0..2) for (i in -2..7) {
                    val x = i * 300f + row * 130f + (t * 60f) % 300f
                    val y = 725f + row * 80f
                    drawPath(Path().apply { moveTo(x - 50f, y); quadraticTo(x - 25f, y - 14f, x, y); quadraticTo(x + 25f, y + 14f, x + 50f, y) }, Color(0xA6FFFFFF), style = Stroke(9f, cap = StrokeCap.Round))
                }
            }).pokeable = false
        }
        say("Odsuň kameny z potoka")
        val boat = add(Faced(drawable.i_droplet, Offset(230f, 750f), 130f, 31f, Offset(0f, 0.13f), 0.95f))
        val leaf = pic(drawable.i_maple_leaf, 230f, 810f, 190f, 30f)
        val rocks = listOf(Offset(560f, 800f), Offset(900f, 770f), Offset(1240f, 815f)).map { pic(drawable.i_rock, it.x, it.y, 190f, 20f) }
        wait(0.4f)
        for (r in rocks) {
            sweep(listOf(r), Sound.SPLASH, Offset(0f, -270f))
            val to = Offset(r.home.x - 20f, 800f)
            val from = leaf.at
            tween(0.9f) {
                val at = from + (to - from) * it
                leaf.at = at + Offset(0f, 10f * sin(it * 6.28f))
                boat.at = leaf.at - Offset(6f * sin(it * 12f), 62f)
            }
            boat.happy = true
            g.audio.play(Sound.GOOD)
        }
        together({ leaf.moveTo(Offset(1900f, 800f), 0.9f) }, { boat.moveTo(Offset(1900f, 738f), 0.9f) })

        page(drawable.bg_underwater) { }
        say("Pozdrav zvířátka v moři")
        val swimmer = drop(250f, 300f, 160f, 40f).apply { bob = 6f }
        val friends = listOf(Triple(drawable.i_fish, 600f, 350f), Triple(drawable.i_turtle, 980f, 260f), Triple(drawable.i_octopus, 1340f, 480f),
            Triple(drawable.i_crab, 1080f, 820f), Triple(drawable.i_dolphin, 520f, 720f))
            .map { (id, x, y) -> pic(id, x, y, 220f, 20f).apply { bob = 12f; pokeable = false } }.toMutableList<Actor>()
        steer(swimmer, friends) { a -> a.poke(); a.pokeable = true; g.audio.play(Sound.GIGGLE); fx.rising(a.at, count = 4, spread = 100f); swimmer.happy = true }
        wait(1.2f)

        page(drawable.bg_sky) {
            add(Drawn(Offset(0f, 0f), z = 15f) { t ->
                for (row in 0..2) for (i in -3..14) drawCircle(listOf(Color(0xFF6CC5FF), Color(0xFF4DA8EE), Color(0xFF3A8FDB))[row], 110f,
                    Offset(i * 165f + 30f * sin(t + row), 830f + row * 95f + 8f * sin(t * 2f + i)))
                drawRect(Color(0xFF3A8FDB), Offset(-1200f, 1010f), Size(4000f, 800f))
            }).pokeable = false
        }
        say("Přitáhni sluníčko blíž")
        val swim = drop(800f, 760f, 180f, 14f).apply { bob = 14f }
        val sun = add(Faced(drawable.i_sun, Offset(230f, 230f), 260f, 30f, Offset.Zero, 0.6f))
        drag(mutableListOf<Actor>(sun), listOf(Spot(Offset(800f, 270f), 260f))) { a, _ -> (a as Faced).happy = true }
        swim.happy = true
        repeat(4) { g.audio.play(Sound.PUFF, 1.1f); fx.rising(Offset(800f, 700f), drawable.i_cloud, 2, 80f); wait(0.3f) }
        g.audio.play(Sound.MAGIC)
        val mist = cloudy(800f, 720f, 260f).apply { happy = true }
        launch { swim.popOut() }
        mist.popIn()
        mist.moveTo(Offset(800f, -250f), 1.8f)

        page(drawable.bg_sky) { }
        say("A zase od začátku!")
        val rainbow = pic(drawable.i_rainbow, 800f, 480f, 900f, 5f).apply { pokeable = false }
        rainbow.popIn(0.7f)
        g.audio.play(Sound.MAGIC)
        val home = listOf(cloudy(330f, 360f, 420f), cloudy(1270f, 360f, 420f), cloudy(800f, 760f, 480f))
        home.forEach { it.happy = true; launch { it.popIn() } }
        wait(0.6f)
        celebrate()
    }
}

/** A little dragon who cannot breathe fire yet, until he tastes a hot pepper. */
class DragonStory(g: Game) : Story(g) {
    private lateinit var dragon: Pal
    private fun dragon(x: Float, y: Float = 930f, size: Float = 0.68f) = add(Pal(Species.DRAGON, Offset(x, y), size, Outfit(Wear.DRAGON_SKIN), 32f)).also { dragon = it }

    private suspend fun puff() {
        dragon.wantsFood = true
        wait(0.35f)
        g.audio.play(Sound.PUFF)
        fx.rising(dragon.mouthAt, drawable.i_cloud, 3, 40f)
        wait(0.4f)
        dragon.wantsFood = false
    }

    private suspend fun flames(towards: Float = 1f, length: Float = 300f) {
        dragon.wantsFood = true
        wait(0.2f)
        g.audio.play(Sound.FIRE)
        val fire = pic(drawable.p_flame, dragon.mouthAt.x, dragon.mouthAt.y + 14f, length * 0.62f, 60f).apply { anchor = Offset(0.5f, 0.96f); rotation = 95f * towards }
        fire.popIn(0.2f)
        repeat(4) { fire.stretch = Offset(1f + 0.12f * (it % 2), 1.1f - 0.12f * (it % 2)); wait(0.12f) }
        fire.popOut(0.2f)
        remove(fire)
        dragon.wantsFood = false
    }

    override suspend fun script() {
        page(drawable.bg_forest) { dragon(820f); enter(330f) }
        say("Dráček neumí chrlit oheň")
        dragon.lookAt = Offset(820f, 1500f)
        dragon.sad = true
        wait(0.8f)
        tapOn(dragon, 3) { launch { dragon.lookAt = null; puff() } }
        wait(0.9f)
        val idea = thought(Offset(1180f, 300f), drawable.i_fire, drawable.i_hot_pepper)
        dragon.sad = true
        idea.popIn()
        g.audio.play(Sound.GOOD)
        wait(1.6f)

        page(drawable.bg_forest) { dragon(800f); enter(270f) }
        say("Co mu pomůže?")
        dragon.sad = true
        val foods = listOf(Triple(drawable.i_ice_cream, 560f, 900f), Triple(drawable.i_lemon, 1060f, 900f), Triple(drawable.i_hot_pepper, 1300f, 870f))
            .map { (id, x, y) -> pic(id, x, y, 165f, 50f) }.toMutableList<Actor>()
        foods.forEach { launch { it.popIn() } }
        wait(0.4f)
        var hot = false
        while (!hot) {
            var taken: Actor? = null
            drag(foods, listOf(Spot(dragon.mouthAt, 260f)), snap = false, sound = null, done = { taken != null },
                onHover = { _, s -> dragon.wantsFood = s != null }) { a, _ -> taken = a }
            val food = taken!!
            hot = food.image == drawable.i_hot_pepper
            eat(dragon, food, if (hot) Color(0xFFF0475F) else Color(0xFFFFF0B0))
            when (food.image) {
                drawable.i_ice_cream -> { dragon.shivering = true; fx.rising(dragon.middle, drawable.i_snowflake, 7); wait(1.1f); dragon.shivering = false }
                drawable.i_lemon -> { fx.rising(dragon.middle, drawable.i_bubbles, 6); dragon.poke(); wait(0.9f) }
                else -> {
                    dragon.sad = false
                    dragon.shivering = true
                    wait(0.7f)
                    dragon.shivering = false
                    flames(1f, 420f)
                    dragon.rejoice(2f); hero.rejoice(2f)
                }
            }
        }
        wait(1.2f)

        page(drawable.bg_forest) {
            pic(drawable.p_stones, 800f, 850f, 420f, 10f).pokeable = false
            add(g.friend(0, Offset(330f, 900f), 0.5f)).shivering = true
            add(g.friend(3, Offset(1290f, 900f), 0.5f)).shivering = true
        }
        veil = Color(0x66141040)
        say("Kamarádům je zima. Dones dřevo")
        val wood = listOf(Offset(560f, 960f), Offset(1040f, 960f), Offset(130f, 960f)).map { pic(drawable.i_wood, it.x, it.y, 180f, 40f) }.toMutableList<Actor>()
        val piles = listOf(Offset(740f, 820f), Offset(860f, 820f), Offset(800f, 770f)).map { Spot(it, 260f) }
        drag(wood, piles, sound = Sound.CHOP) { a, _ -> a.pokeable = false; a.z = 12f }
        wait(0.5f)
        dragon(1850f, 940f, 0.62f)
        dragon.walkTo(1110f, 940f)
        say("Klepni na dráčka")
        tapOn(dragon)
        flames(-1f, 380f)
        val fire = pic(drawable.i_fire, 800f, 700f, 330f, 20f).apply { bob = 6f; anchor = Offset(0.5f, 0.6f) }
        launch { fire.popIn(0.4f) }
        g.audio.play(Sound.FIRE, 0.8f)
        launch { tween(0.6f) { veil = Color(0x66141040).copy(alpha = 0.4f - 0.28f * it) } }
        actors.filterIsInstance<Pal>().forEach { it.shivering = false; it.rejoice(2f) }
        wait(1.6f)

        say("Opečeme si něco dobrého")
        val eaters = actors.filterIsInstance<Pal>().filter { it.species != Species.DRAGON }
        for (pal in eaters) {
            val stick = pic(drawable.p_marshmallow, 800f, 960f, 190f, 60f)
            stick.popIn()
            drag(mutableListOf(stick), listOf(Spot(Offset(760f, 720f), 220f)), snap = false) { a, _ -> g.audio.play(Sound.FIRE, 1.5f); launch { a.moveTo(Offset(760f, 760f), 0.2f) } }
            tween(0.9f) { stick.tint = androidx.compose.ui.graphics.lerp(Color.White, Color(0xFFE8B070), it) }
            feed(pal, mutableListOf(stick), Color.White)
            wait(0.5f)
        }
        say("Dráčku, ty jsi šikula!")
        launch { flames(1f, 300f) }
        celebrate(3f)
    }
}
