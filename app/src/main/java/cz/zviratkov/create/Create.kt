package cz.zviratkov.create

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Drawn
import cz.zviratkov.core.Game
import cz.zviratkov.core.Hint
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Scene
import cz.zviratkov.core.Slot
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Spot
import cz.zviratkov.core.Touch
import cz.zviratkov.core.Wear
import cz.zviratkov.core.sprite
import kotlin.math.cos
import kotlin.math.sin

/** Free play without levels. A green tick ends it whenever the child is happy with the result. */
abstract class Creative(g: Game) : Scene(g) {
    protected fun tickButton(at: Offset) = add(Drawn(at, 170f, 80f) {
        drawCircle(Color(0x33203010), 84f, Offset(4f, 10f))
        drawCircle(Color.White, 84f, Offset.Zero)
        drawCircle(Color(0xFF43B85C), 72f, Offset.Zero)
        drawPath(Path().apply { moveTo(-34f, 2f); lineTo(-8f, 28f); lineTo(38f, -26f) }, Color.White, style = Stroke(18f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }).apply { reach = 120f; visible = false }
}

/** One area of a colouring page; the outline also decides which area a finger hit. */
class Area(val outline: List<Offset>) {
    fun contains(p: Offset): Boolean {
        var inside = false
        var j = outline.lastIndex
        for (i in outline.indices) {
            val a = outline[i]; val b = outline[j]
            if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) inside = !inside
            j = i
        }
        return inside
    }
    val path by lazy { Path().apply { outline.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() } }
}

/** Line drawings on a 1000x800 sheet, made of simple closed shapes; later areas lie on top. */
object Pages {
    private fun oval(x: Float, y: Float, rx: Float, ry: Float = rx, turn: Float = 0f) = Area(List(48) {
        val a = 6.2832f * it / 48
        val p = Offset(cos(a) * rx, sin(a) * ry)
        val r = turn * 0.017453f
        Offset(x + p.x * cos(r) - p.y * sin(r), y + p.x * sin(r) + p.y * cos(r))
    })
    private fun poly(vararg v: Int) = Area(List(v.size / 2) { Offset(v[it * 2].toFloat(), v[it * 2 + 1].toFloat()) })

    /** A smooth closed curve through the points. */
    private fun blob(vararg v: Int): Area {
        val p = poly(*v).outline
        val n = p.size
        return Area(List(n * 10) { k ->
            val i = k / 10; val t = k % 10 / 10f
            val a = p[(i + n - 1) % n]; val b = p[i]; val c = p[(i + 1) % n]; val d = p[(i + 2) % n]
            (b * 2f + (c - a) * t + (a * 2f - b * 5f + c * 4f - d) * (t * t) + (b * 3f - a - c * 3f + d) * (t * t * t)) * 0.5f
        })
    }
    private fun star(x: Float, y: Float, r: Float) = Area(List(10) { val a = 0.6283f * it - 1.5708f; val q = if (it % 2 == 0) r else r * 0.48f; Offset(x + cos(a) * q, y + sin(a) * q) })

    val ALL: List<List<Area>> = listOf(
        // house
        listOf(poly(0, 620, 1000, 600, 1000, 800, 0, 800), oval(140f, 140f, 80f), blob(620, 130, 690, 80, 780, 95, 850, 70, 910, 130, 860, 175, 700, 175),
            poly(800, 420, 850, 420, 860, 680, 790, 680), blob(700, 330, 740, 220, 830, 190, 920, 230, 960, 340, 910, 440, 820, 465, 730, 430),
            poly(220, 370, 640, 370, 640, 690, 220, 690), poly(160, 380, 430, 160, 700, 380), poly(380, 500, 480, 500, 480, 690, 380, 690),
            poly(260, 430, 350, 430, 350, 520, 260, 520), poly(510, 430, 600, 430, 600, 520, 510, 520), oval(430f, 290f, 42f)),
        // fish
        listOf(blob(70, 790, 60, 600, 110, 480, 130, 620, 120, 790), blob(900, 790, 880, 640, 930, 520, 960, 660, 960, 790),
            blob(700, 400, 830, 250, 900, 230, 870, 400, 900, 570, 830, 550), blob(400, 220, 500, 90, 620, 130, 640, 260), blob(420, 580, 480, 700, 580, 680, 600, 570),
            oval(470f, 400f, 300f, 200f), blob(400, 215, 460, 205, 500, 400, 460, 595, 400, 585, 440, 400), blob(570, 220, 630, 250, 660, 400, 620, 560, 560, 582, 600, 400),
            oval(290f, 340f, 48f), blob(450, 430, 540, 380, 570, 450, 540, 510), oval(120f, 250f, 40f), oval(180f, 140f, 28f), oval(90f, 110f, 48f)),
        // butterfly
        listOf(blob(480, 390, 360, 130, 180, 60, 60, 160, 90, 330, 250, 430), blob(520, 390, 640, 130, 820, 60, 940, 160, 910, 330, 750, 430),
            blob(480, 420, 300, 440, 170, 540, 190, 690, 330, 740, 450, 600), blob(520, 420, 700, 440, 830, 540, 810, 690, 670, 740, 550, 600),
            oval(220f, 230f, 78f), oval(780f, 230f, 78f), oval(300f, 590f, 62f), oval(700f, 590f, 62f), oval(360f, 320f, 38f), oval(640f, 320f, 38f),
            oval(500f, 470f, 44f, 200f), oval(500f, 240f, 66f)),
        // car
        listOf(poly(0, 640, 1000, 640, 1000, 800, 0, 800), oval(860f, 130f, 78f), blob(120, 190, 180, 120, 270, 130, 340, 110, 400, 180, 340, 225, 180, 225),
            blob(270, 420, 330, 260, 420, 225, 600, 225, 690, 270, 770, 420), blob(80, 470, 130, 400, 300, 395, 700, 395, 870, 415, 930, 500, 920, 620, 820, 640, 170, 640, 85, 600),
            poly(355, 395, 395, 285, 500, 270, 500, 395), poly(535, 395, 535, 270, 620, 280, 695, 395), oval(260f, 640f, 100f), oval(740f, 640f, 100f), oval(260f, 640f, 48f), oval(740f, 640f, 48f), oval(890f, 490f, 32f, 40f)),
        // flower
        (0..5).map { val a = 1.0472f * it; oval(500f + 145f * cos(a), 260f + 145f * sin(a), 112f, 78f, it * 60f) }.let { petals ->
            listOf(poly(486, 300, 514, 300, 514, 620, 486, 620), blob(500, 540, 390, 520, 300, 420, 420, 410, 490, 480), blob(500, 570, 610, 550, 700, 450, 580, 440, 510, 510)) + petals +
                listOf(oval(500f, 260f, 84f), poly(360, 640, 640, 640, 600, 790, 400, 790), poly(330, 590, 670, 590, 670, 650, 330, 650), oval(130f, 150f, 80f), blob(780, 180, 830, 110, 880, 180, 940, 230, 870, 270, 830, 240, 780, 280, 730, 220))
        },
        // rocket
        listOf(oval(850f, 170f, 110f), oval(820f, 140f, 26f), oval(890f, 210f, 32f), star(150f, 160f, 74f), star(200f, 560f, 58f), star(840f, 560f, 66f),
            blob(430, 640, 420, 720, 500, 795, 580, 720, 570, 640), poly(390, 440, 270, 600, 280, 700, 400, 620), poly(610, 440, 730, 600, 720, 700, 600, 620),
            blob(500, 60, 600, 180, 640, 360, 615, 560, 580, 650, 420, 650, 385, 560, 360, 360, 400, 180), blob(500, 58, 575, 130, 612, 225, 500, 240, 388, 225, 425, 130), oval(500f, 370f, 76f), oval(500f, 370f, 50f), poly(388, 560, 612, 560, 600, 610, 400, 610)),
    )

    /** A point where [index] is the topmost area, for the helping hand. */
    fun visiblePoint(page: List<Area>, index: Int): Offset {
        val o = page[index].outline
        val left = o.minOf { it.x }; val right = o.maxOf { it.x }; val top = o.minOf { it.y }; val bottom = o.maxOf { it.y }
        fun free(p: Offset) = p.x in 0f..1000f && p.y in 0f..800f && page.indexOfLast { it.contains(p) } == index
        val step = 12f
        val found = buildList {
            var y = top + 4f
            while (y < bottom) { var x = left + 4f; while (x < right) { Offset(x, y).let { if (free(it)) add(it) }; x += step }; y += step }
        }
        // The point with the most free space around it.
        return found.maxBy { p -> (1..5).takeWhile { r -> (0..7).all { a -> free(p + Offset(cos(a * 0.785f), sin(a * 0.785f)) * (r * 10f)) } }.size }
    }
}

/** Tapping areas fills them with the chosen colour; finished pictures stay in the gallery. */
class ColoringScene(g: Game) : Creative(g) {
    private val paints = listOf(0xFFF0475F, 0xFFFF9336, 0xFFFFD23F, 0xFF5BC97A, 0xFF4DA3FF, 0xFF9A6BF2, 0xFFFF9CC4, 0xFFA5694A, 0xFF8FE3E8, 0xFFFFFFFF).map { Color(it) }
    private fun blank(page: Int) = MutableList(Pages.ALL[page].size) { -1 }

    private fun DrawScope.sheet(page: Int, colors: List<Int>, line: Float) {
        drawRoundRect(Color(0x33301050), Offset(-6f, 8f), Size(1024f, 824f), CornerRadius(30f))
        drawRoundRect(Color(0xFFFFFEFA), Offset(-12f, -12f), Size(1024f, 824f), CornerRadius(30f))
        Pages.ALL[page].forEachIndexed { i, a ->
            drawPath(a.path, colors.getOrNull(i)?.let { paints.getOrNull(it) } ?: Color(0xFFFFFEFA))
            drawPath(a.path, Color(0xFF4A3560), style = Stroke(line, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    override suspend fun script() {
        background = drawable.bg_party
        say("Vyber obrázek")
        val cards = Pages.ALL.indices.map { i ->
            val saved = g.progress.painting(i) ?: blank(i)
            add(Drawn(Offset(340f + (i % 3) * 460f, 330f + (i / 3) * 400f), 400f, 10f) {
                withTransform({ scale(0.4f, 0.4f, Offset.Zero); translate(-500f, -400f) }) { sheet(i, saved, 9f) }
            }).apply { tag = i; reach = 215f }
        }
        cards.forEach { launch { it.popIn() }; wait(0.05f) }
        wait(0.3f)
        val page = pick(cards).tag as Int
        cards.forEach { launch { it.popOut(); remove(it) } }
        wait(0.3f)

        say("Vyber barvu a vybarvi obrázek")
        val areas = Pages.ALL[page]
        val points = areas.indices.map { Pages.visiblePoint(areas, it) }
        val colors = blank(page)
        val origin = Offset(200f, 150f)
        val k = 0.97f
        val sheet = add(Drawn(origin, 1000f, 5f) { withTransform({ scale(k, k, Offset.Zero) }) { sheet(page, colors, 7f) } }).apply { pokeable = false }
        sheet.popIn()
        var paint = 0
        val pots = paints.mapIndexed { i, c ->
            add(Drawn(Offset(1310f + (i % 2) * 165f, 190f + (i / 2) * 135f), 130f, 20f) {
                val r = if (paint == i) 66f else 54f
                drawCircle(Color(0x33301050), r + 6f, Offset(3f, 8f))
                drawCircle(if (paint == i) Color(0xFF6B4A7E) else Color.White, r + 8f, Offset.Zero)
                drawCircle(Color.White, r, Offset.Zero)
                drawCircle(c, r - 4f, Offset.Zero)
                drawCircle(Color(0x66FFFFFF), r * 0.25f, Offset(-r * 0.35f, -r * 0.4f))
            }).apply { tag = i; reach = 84f }
        }
        pots.forEach { launch { it.popIn() } }
        val done = tickButton(Offset(1392f, 895f))
        var happy = false
        custom(object : Touch() {
            override fun down(at: Offset): Boolean {
                near(pots, at)?.let { paint = it.tag as Int; it.poke(); g.audio.play(Sound.TAP); return false }
                if (done.visible && (at - done.at).getDistance() < done.reach) { happy = true; return false }
                val p = (at - origin) / k
                val i = areas.indexOfLast { it.contains(p) }
                if (i >= 0 && colors[i] != paint) {
                    colors[i] = paint
                    g.audio.play(Sound.XYLO[paint % 8])
                    fx.splat(at, paints[paint], 7)
                    if (!done.visible && colors.count { it >= 0 } >= areas.size / 2) launch { done.popIn() }
                }
                return false
            }
            override fun hint(): Hint {
                val i = colors.indexOf(-1)
                return Hint.Tap(if (i < 0) done.at else origin + points[i] * k)
            }
        }) { happy }
        g.progress.savePainting(page, colors)
        (pots + done).forEach { launch { it.popOut() } }
        say("To je nádhera!")
        val hero = add(g.hero(Offset(1400f, 960f), 0.62f, 30f))
        hero.popIn()
        celebrate()
    }
}

/** Trying on clothes; the animal then wears them everywhere. */
class WardrobeScene(g: Game) : Creative(g) {
    override suspend fun script() {
        background = drawable.bg_dressing
        say("Co si dnes oblékneme?")
        val hero = add(g.hero(Offset(380f, 880f), 0.98f))
        val owned = g.progress.wardrobe
        var slot = Slot.HAT
        val signs = mapOf(Slot.HAT to drawable.hat_beanie, Slot.GLASSES to drawable.eyes_round, Slot.NECK to drawable.neck_bow, Slot.SHIRT to drawable.i_tshirt)
        val tabs = Slot.entries.mapIndexed { i, s ->
            add(Drawn(Offset(850f + i * 185f, 185f), 160f, 20f) {
                drawRoundRect(Color(0x26301050), Offset(-76f, -66f), Size(160f, 152f), CornerRadius(40f))
                drawRoundRect(if (slot == s) Color(0xFFFFC93C) else Color.White, Offset(-80f, -76f), Size(160f, 152f), CornerRadius(40f))
                sprite(signs.getValue(s), Offset.Zero, 110f)
            }).apply { tag = s; reach = 95f }
        }
        val board = add(Drawn(Offset(1128f, 565f), 840f, 10f) {
            drawRoundRect(Color(0x26301050), Offset(-416f, -276f), Size(840f, 570f), CornerRadius(50f))
            drawRoundRect(Color(0xF2FFFFFF), Offset(-420f, -285f), Size(840f, 570f), CornerRadius(50f))
        }).apply { pokeable = false }
        val items = ArrayList<Actor>()
        fun show(s: Slot) {
            slot = s
            remove(*items.toTypedArray())
            items.clear()
            owned.filter { it.slot == s }.forEachIndexed { i, w ->
                val at = board.at + Offset((i % 5 - 2) * 160f, (i / 5 - 1) * 175f)
                items += add(Drawn(at, 150f, 21f) {
                    if (hero.outfit[s] == w) drawRoundRect(Color(0xFFFFE9A8), Offset(-76f, -80f), Size(152f, 160f), CornerRadius(34f))
                    sprite(w.art, Offset.Zero, if (w == Wear.CAPE) 110f else 132f)
                }).apply { tag = w; reach = 88f }
            }
            items.forEach { launch { it.popIn(0.25f) } }
        }
        show(slot)
        val done = tickButton(Offset(800f, 905f))
        var changes = 0
        var happy = false
        custom(object : Touch() {
            override fun down(at: Offset): Boolean {
                if (done.visible && (at - done.at).getDistance() < done.reach) { happy = true; return false }
                near(tabs, at)?.let { g.audio.play(Sound.TAP); it.poke(); show(it.tag as Slot); return false }
                val item = near(items, at) ?: return false
                val w = item.tag as Wear
                hero.outfit = if (hero.outfit[w.slot] == w) hero.outfit.without(w.slot) else hero.outfit.with(w)
                g.progress.dress(hero.species, hero.outfit)
                hero.poke()
                hero.rejoice(0.8f)
                g.audio.play(Sound.MAGIC, 1.1f)
                fx.burst(hero.middle, drawable.i_sparkles, 6)
                if (++changes == 1) launch { done.popIn() }
                return false
            }
            override fun hint() = Hint.Tap(if (done.visible) done.at else items.first().at)
        }) { happy }
        (items + tabs + done).forEach { launch { it.popOut() } }
        say("To ti sluší!")
        celebrate()
    }
}

/** A xylophone with a guiding light, a drum, a cymbal and a trumpet; the animals dance along. */
class BandScene(g: Game) : Creative(g) {
    override suspend fun script() {
        background = drawable.bg_stage
        val hero = add(g.hero(Offset(800f, 720f), 0.52f, 5f))
        val pals = listOf(hero, add(g.friend(1, Offset(520f, 700f), 0.46f, 4f)), add(g.friend(4, Offset(1080f, 700f), 0.46f, 4f)))
        val tones = listOf(0xFFF0475F, 0xFFFF9336, 0xFFFFD23F, 0xFF5BC97A, 0xFF3CC4C0, 0xFF4DA3FF, 0xFF8E7BF2, 0xFFFF7FB4).map { Color(it) }
        var lit = -1
        add(Drawn(Offset(800f, 845f), 0f, 19f) {
            for (y in listOf(-62f, 62f)) drawRoundRect(Color(0xFF9A5E36), Offset(-470f, y - 13f), Size(940f, 26f), CornerRadius(13f))
        }).pokeable = false
        val bars = tones.mapIndexed { i, c ->
            val h = 300f - i * 20f
            add(Drawn(Offset(800f + (i - 3.5f) * 116f, 845f), 104f, 20f) { t ->
                if (lit == i) drawRoundRect(Color.White, Offset(-62f - 5f * sin(t * 8f), -h / 2 - 12f), Size(124f + 10f * sin(t * 8f), h + 24f), CornerRadius(36f))
                drawRoundRect(c, Offset(-50f, -h / 2), Size(100f, h), CornerRadius(28f))
                drawRoundRect(Color(0x66FFFFFF), Offset(-36f, -h / 2 + 16f), Size(18f, h - 60f), CornerRadius(9f))
                for (s in listOf(-1f, 1f)) drawCircle(Color(0x88502030), 9f, Offset(0f, s * (h / 2 - 26f)))
                if (lit == i) sprite(drawable.i_star, Offset(0f, -h / 2 - 50f + 8f * sin(t * 6f)), 70f)
            }).apply { tag = i }
        }
        val drum = pic(drawable.p_drum_kit, 165f, 800f, 280f, 20f).apply { reach = 150f }
        val cymbal = pic(drawable.p_cymbal, 170f, 480f, 240f, 18f).apply { reach = 130f }
        val trumpet = pic(drawable.i_trumpet, 1440f, 800f, 280f, 20f).apply { reach = 160f }
        val maracas = pic(drawable.i_maracas, 1430f, 500f, 210f, 18f).apply { reach = 130f }
        var beats = 0f
        launch { while (true) { beats = (beats - frame()).coerceAtLeast(0f); pals.forEach { it.cheering = beats > 0f } } }
        val done = tickButton(Offset(1480f, 170f))
        // The Czech nursery song "Skákal pes přes oves", two lines.
        val song = listOf(listOf(4, 4, 2, 4, 4, 2, 4, 4, 5, 4, 3, 3), listOf(3, 3, 1, 3, 3, 1, 3, 3, 4, 3, 2, 2))
        var happy = false
        for ((n, line) in song.withIndex()) {
            say(if (n == 0) "Hraj podle hvězdičky" else "Ještě kousek písničky")
            var step = 0
            custom(object : Touch() {
                init { lit = line[0] }
                override fun down(at: Offset): Boolean {
                    if (done.visible && (at - done.at).getDistance() < done.reach) { happy = true; return false }
                    val bar = bars.firstOrNull { kotlin.math.abs(at.x - it.at.x) < 58f && kotlin.math.abs(at.y - it.at.y) < 165f }
                    val other = if (bar == null) near(listOf(drum, cymbal, trumpet, maracas), at) else null
                    val hit = bar ?: other ?: return false
                    hit.poke()
                    beats = 0.9f
                    when (hit) {
                        drum -> g.audio.play(Sound.DRUM)
                        cymbal -> g.audio.play(Sound.CYMBAL)
                        trumpet -> g.audio.play(Sound.TRUMPET.random(g.random))
                        maracas -> g.audio.play(Sound.SCRUB, 1.5f)
                        else -> {
                            val i = hit.tag as Int
                            g.audio.play(Sound.XYLO[i])
                            fx.rising(Offset(hit.at.x, 660f), drawable.i_note, 1, 15f)
                            if (i == lit) { step++; lit = line.getOrElse(step) { -1 } }
                        }
                    }
                    return false
                }
                override fun hint() = if (lit >= 0) Hint.Tap(bars[lit].at) else null
            }) { happy || step >= line.size }
            lit = -1
            if (happy) break
            wait(0.4f)
            g.audio.play(Sound.FANFARE)
            fx.burst(hero.middle, count = 10)
            beats = 1.6f
            wait(1.5f)
            if (n == 0) launch { done.popIn() }
        }
        celebrate()
    }
}

/** Caring for two patients: washing, a plaster, the thermometer, syrup and a treat. */
class VetScene(g: Game) : Creative(g) {
    override suspend fun script() {
        background = drawable.bg_clinic
        val doctor = add(g.hero(Offset(210f, 990f), 0.62f, 40f))
        repeat(2) { round ->
            val pal = add(g.friend(round * 3 + g.random.nextInt(3), Offset(1900f, 790f), 0.72f, 10f))
            pal.sad = true
            pal.walkTo(800f, speed = 760f)
            pal.sad = true
            val body = pal.at
            if (round == 0) {
                say("Umyj bláto")
                val mud = listOf(Offset(-105f, -400f), Offset(110f, -330f), Offset(20f, -160f)).map { pic(drawable.p_mud, body.x + it.x, body.y + it.y, 120f, 12f).apply { reach = 95f; pokeable = false } }
                val sponge = pic(drawable.i_sponge, 1290f, 820f, 200f, 60f).apply { pokeable = false }
                (mud + sponge).forEach { launch { it.popIn() } }
                wait(0.4f)
                scrub(sponge, mud, 450f, onRub = { fx.rising(it, drawable.i_bubbles, 2, 50f) }) { g.audio.play(Sound.GOOD) }
                launch { sponge.popOut() }
                say("Nalep náplast")
                val ouch = pic(drawable.p_ouch, body.x + 75f, body.y - 175f, 100f, 12f).apply { pokeable = false }
                val plaster = pic(drawable.i_bandage, 1290f, 820f, 190f, 60f)
                launch { ouch.popIn() }
                plaster.popIn()
                drag(mutableListOf(plaster), listOf(Spot(ouch.at, 230f))) { a, _ -> a.z = 13f; a.pokeable = false; launch { tween(0.2f) { a.width = 190f - 60f * it } }; remove(ouch) }
                wait(0.6f)
            } else {
                say("Změř teplotu")
                pal.shivering = true
                val meter = pic(drawable.i_thermometer, 1290f, 800f, 200f, 60f)
                meter.popIn()
                drag(mutableListOf(meter), listOf(Spot(body + Offset(0f, -300f), 260f)), snap = false) { a, _ -> launch { a.moveTo(body + Offset(150f, -230f), 0.2f) } }
                repeat(3) { g.audio.play(Sound.BEEP, 0.9f + it * 0.15f); meter.poke(); wait(0.4f) }
                launch { meter.popOut() }
                say("Dej sirup")
                val syrup = pic(drawable.p_syrup, 1360f, 780f, 170f, 50f)
                val spoon = pic(drawable.i_spoon, 1160f, 830f, 200f, 60f)
                launch { syrup.popIn() }
                spoon.popIn()
                feed(pal, mutableListOf(spoon), Color(0xFFFF9E5E))
                pal.shivering = false
                launch { syrup.popOut() }
            }
            pal.sad = false
            pal.rejoice(1.6f)
            g.audio.play(Sound.STAR)
            wait(1f)
            say("A něco dobrého za statečnost")
            val treats = listOf(drawable.i_carrot, drawable.i_banana, drawable.i_honey).mapIndexed { i, id -> pic(id, 1140f + i * 170f, 860f, 150f, 50f) }.toMutableList<Actor>()
            treats.forEach { launch { it.popIn() } }
            wait(0.3f)
            feed(pal, treats, count = 1)
            treats.forEach { launch { it.popOut() } }
            doctor.rejoice(1.5f)
            wait(1.4f)
            if (round == 0) {
                val plasters = actors.filter { it.image == drawable.i_bandage }
                plasters.forEach { p -> launch { while (pal in actors) { p.at = pal.at + Offset(75f, -175f); frame() }; remove(p) } }
                pal.walkTo(1950f, speed = 800f)
                remove(pal)
            }
        }
        celebrate()
    }
}

/** From seeds to a harvest. */
class GardenScene(g: Game) : Creative(g) {
    private class Bed(val pot: Actor) { var plant: Actor? = null }

    override suspend fun script() {
        background = drawable.bg_garden
        val hero = add(g.hero(Offset(170f, 930f), 0.55f, 8f))
        val beds = listOf(520f, 840f, 1160f).map { Bed(pic(drawable.p_flowerpot, it, 850f, 260f, 20f).apply { pokeable = false }) }
        say("Zasaď semínka")
        val crops = listOf(drawable.i_sunflower, drawable.i_tomato, drawable.i_strawberry, drawable.i_tulip, drawable.i_carrot, drawable.i_blueberries).shuffled(g.random).take(3)
        val seeds = MutableList<Actor>(3) { pic(drawable.p_seed, 1400f + (it % 2) * 90f, 700f + it * 90f, 85f, 40f) }
        seeds.forEach { launch { it.popIn() } }
        wait(0.4f)
        drag(seeds, beds.map { Spot(it.pot.at - Offset(0f, 90f), 190f) }, sound = Sound.POP) { a, s ->
            launch { a.moveTo(s.at + Offset(0f, 30f), 0.2f); a.popOut(); remove(a) }
        }
        wait(0.6f)

        suspend fun water(stage: (Bed) -> Unit) {
            say("Zalij je")
            val can = pic(drawable.p_watering_can, 1400f, 420f, 300f, 60f).apply { pokeable = false; flip = true }
            can.popIn()
            val dry = beds.map { b -> add(Drawn(b.pot.at - Offset(0f, 130f), 240f, 19f) { }).apply { tag = b; reach = 145f } }
            scrub(can, dry, 520f, Sound.SPLASH, onRub = { at -> fx.crumbs(at + Offset(-90f, 40f), Color(0xFF7CC8FF), 6, 0.5f) }) { d ->
                @Suppress("UNCHECKED_CAST") stage(d.tag as Bed)
                g.audio.play(Sound.MAGIC)
            }
            launch { can.popOut(); remove(can) }
            wait(0.6f)
        }

        water { b -> b.plant = pic(drawable.p_sprout, b.pot.at.x, b.pot.at.y - 70f, 130f, 18f).apply { anchor = Offset(0.5f, 1f); pokeable = false; launch { popIn() } } }
        say("Posviť sluníčkem")
        val sun = pic(drawable.i_sun, 190f, 210f, 230f, 50f)
        sun.popIn()
        drag(mutableListOf(sun), listOf(Spot(Offset(840f, 220f), 280f))) { a, _ -> a.pokeable = true }
        repeat(8) { i -> val a = 0.785f * i; fx.rising(sun.at + Offset(cos(a), sin(a)) * 60f, drawable.i_sparkles, 1, 30f) }
        beds.forEach { b ->
            b.plant!!.let { p -> p.image = drawable.p_stem_leaves; p.width = 170f; launch { p.scale = 0.4f; p.growTo(1f, 0.8f) } }
            g.audio.play(Sound.XYLO[beds.indexOf(b) * 2])
            wait(0.25f)
        }
        wait(0.9f)
        val fruit = ArrayList<Actor>()
        water { b ->
            fruit += pic(crops[beds.indexOf(b)], b.pot.at.x, b.pot.at.y - 330f, 180f, 22f).apply { launch { popIn() }; bob = 4f }
        }
        launch { val bee = pic(drawable.i_bee, -80f, 300f, 100f, 45f); for (b in beds) { bee.moveTo(b.pot.at - Offset(60f, 420f), 0.8f, 40f); wait(0.3f) }; bee.moveTo(Offset(1750f, 200f), 1f) }
        hero.rejoice(1.5f)
        wait(0.8f)
        say("Skliď úrodu do košíku")
        val basket = pic(drawable.p_basket_big, 1430f, 860f, 300f, 30f).apply { pokeable = false }
        basket.popIn()
        var n = 0
        drag(fruit, listOf(Spot(Offset(1430f, 790f), 260f, capacity = 3)), snap = false) { a, _ ->
            val x = 1360f + 70f * n++
            launch { a.moveTo(Offset(x, 720f), 0.2f); a.z = 29f; a.bob = 0f; together({ a.moveTo(Offset(x, 770f), 0.2f) }, { a.growTo(0.75f, 0.2f) }); basket.poke() }
            hero.rejoice()
        }
        wait(0.7f)
        celebrate()
    }
}
