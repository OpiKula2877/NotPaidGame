package cz.zviratkov.stories

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import cz.zviratkov.R.drawable
import cz.zviratkov.core.Actor
import cz.zviratkov.core.Game
import cz.zviratkov.core.Hint
import cz.zviratkov.core.Pal
import cz.zviratkov.core.Scene
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Touch
import cz.zviratkov.core.sprite
import kotlin.math.sin

/** Shared helpers of the picture-book stories. */
abstract class Story(g: Game) : Scene(g) {
    protected lateinit var hero: Pal

    protected fun enter(x: Float, y: Float = 930f, size: Float = 0.55f, z: Float = 30f): Pal =
        add(g.hero(Offset(x, y), size, z)).also { hero = it }

    /** Pushing [items] out of the way in any direction. */
    protected suspend fun sweep(items: List<Actor>, sound: Sound = Sound.WHOOSH, way: Offset? = null, onGone: (Actor) -> Unit = {}) {
        val left = items.toMutableList()
        items.forEach { it.home = it.at }
        custom(object : Touch() {
            var held: Actor? = null
            var grip = Offset.Zero
            override fun down(at: Offset): Boolean {
                if (held != null) return false
                held = near(left, at) ?: return false
                grip = held!!.at - at
                g.audio.play(Sound.GRAB)
                return true
            }
            override fun move(at: Offset) {
                val a = held ?: return
                a.at = at + grip
                if ((a.at - a.home).getDistance() > 200f) {
                    held = null
                    left -= a
                    g.audio.play(sound)
                    onGone(a)
                    launch {
                        val d = a.at - a.home
                        together({ a.moveTo(a.at + d / d.getDistance() * 420f, 0.5f) }, { a.fadeTo(0f, 0.5f) })
                        remove(a)
                    }
                }
            }
            override fun up(at: Offset) { held?.let { a -> launch { a.moveTo(a.home, 0.2f) } }; held = null }
            override fun hint() = left.firstOrNull()?.let { a ->
                Hint.Drag(a.home, a.home + (way ?: Offset(if (a.home.x < 800f) -270f else 270f, 0f)))
            }
        }) { left.isEmpty() }
    }

    /** Puts [toy] into the arms of [pal]. */
    protected fun carry(pal: Pal, toy: Actor) {
        toy.z = pal.z + 1f
        pal.armPose = 0.28f
        launch { while (toy in actors) { toy.at = pal.at + Offset(0f, -215f * pal.size); frame() } }
    }

    /** Darkness with a round hole of light. */
    protected fun DrawScope.darkness(light: Offset, radius: Float, strength: Float = 0.72f) {
        for ((r, a) in listOf(radius * 1.18f to 0.45f, radius to 1f)) {
            val p = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(-1200f, -1200f, 2800f, 2200f))
                addOval(Rect(light, r))
            }
            drawPath(p, Color(0xFF14103A), alpha = strength * a * 0.75f)
        }
    }
}

/** A thing that came alive: a picture with eyes and a smile. [face] is relative to the width. */
class Faced(image: Int, at: Offset, width: Float, z: Float = 0f, private val face: Offset = Offset.Zero, private val faceSize: Float = 1f) : Actor(image, at, width, z) {
    var happy = false
    var sleepy = false

    override fun DrawScope.draw() {
        picture()
        val k = width * faceSize * scale / 200f
        val c = at + Offset(face.x * width, face.y * width) * scale + Offset(0f, shift)
        withTransform({ translate(c.x, c.y); rotate(rotation, Offset.Zero); scale(k * stretch.x, k * stretch.y, Offset.Zero) }) {
            val line = Stroke(5f, cap = StrokeCap.Round)
            for (side in floatArrayOf(-1f, 1f)) {
                val e = Offset(side * 22f, 0f)
                if (happy || sleepy) drawArc(INK, if (happy) 200f else 20f, 140f, false, e - Offset(10f, 8f), Size(20f, 18f), alpha, line)
                else {
                    val open = if ((time + 1f).mod(3.1f) < 0.14f) 0.15f else 1f
                    drawOval(INK, e - Offset(8.5f, 12f * open), Size(17f, 24f * open), alpha)
                    if (open == 1f) drawCircle(Color.White, 4f, e + Offset(-2.5f, -5f), alpha)
                }
                drawCircle(Color(0x66FF5C7A), 9f, Offset(side * 38f, 17f), alpha)
            }
            drawArc(INK, 15f, 150f, false, Offset(-11f, 8f), Size(22f, 18f), alpha, line)
        }
    }

    private companion object { val INK = Color(0xFF3B2450) }
}

/** The space rocket with somebody behind its window. Its middle is the window. */
class Rocket(at: Offset, var size: Float, z: Float = 40f, var pilot: Pal? = null) : Actor(0, at, 380f * size, z) {
    var flame = 0f
    init { reach = 230f * size }

    override fun update(dt: Float) { super.update(dt); pilot?.update(dt) }

    override fun DrawScope.draw() = withTransform({
        translate(at.x, at.y + shift)
        rotate(rotation, Offset.Zero)
        val s = this@Rocket.size * scale * if (held) 1.08f else 1f
        scale(s, s, Offset.Zero)
    }) {
        if (flame > 0f) {
            val f = flame * (1f + 0.15f * sin(time * 40f))
            sprite(drawable.p_flame, Offset(0f, 270f), 150f, Offset(0.5f, 0.95f), 180f, scaleY = f)
        }
        sprite(drawable.p_rocket_fins, Offset(0f, 190f), 485f)
        sprite(drawable.p_rocket_body, Offset(0f, 38f), 300f)
        sprite(drawable.p_rocket_nose, Offset(0f, -240f), 300f)
        pilot?.let { with(it) { draw() } }
    }

    companion object {
        /** The hero's face small enough for a window around (0, 0). */
        fun pilot(g: Game, size: Float = 0.235f) = g.hero(Offset(0f, 530f * size), size).apply { headOnly = true; outfit = outfit.copy(hat = null) }
    }
}
