package cz.zviratkov.core

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/** Anything standing on the stage: a picture that can move, grow, turn, fade and wobble. */
open class Actor(var image: Int, var at: Offset, var width: Float = 200f, var z: Float = 0f) {
    var home = at
    var rotation = 0f
    var scale = 1f
    /** Horizontal and vertical stretch, on top of [scale]. */
    var stretch = Offset(1f, 1f)
    var alpha = 1f
    var flip = false
    var anchor = CENTER_ANCHOR
    var tint: Color? = null
    /** Strength of the slow idle bobbing in stage units. */
    var bob = 0f
    /** How far a small finger may miss. */
    var reach = max(105f, width * 0.55f)
    var tag: Any? = null
    var visible = true
    /** Set while a finger carries the actor. */
    var held = false
    /** Tapping an actor that has nothing else to do makes it wobble. */
    var pokeable = true
    protected var time = (at.x * 0.013f + at.y * 0.007f)
    private var wobble = 0f

    fun poke() { wobble = 1f }

    /** Middle of the visible thing, where fingers and the helping hand aim. */
    open val middle: Offset get() = at

    open fun update(dt: Float) {
        time += dt
        wobble *= exp(-4.5f * dt)
    }

    protected val shift get() = if (held) 0f else bob * sin(time * 2.2f)
    protected val jelly get() = 0.16f * wobble * sin(time * 26f)

    open fun DrawScope.draw() = picture()

    protected fun DrawScope.picture() {
        if (image == 0) return
        val lift = if (held) 1.12f else 1f
        val tilt = if (held) 4f * sin(time * 6f) else 0f
        if (held) drawOval(Color(0x2E3B2050), at + Offset(-width * 0.38f, width * 0.46f), Size(width * 0.76f, width * 0.16f))
        sprite(
            image, at + Offset(0f, shift), width, anchor, rotation + tilt + jelly * 30f,
            scale * stretch.x * lift * (if (flip) -1f else 1f) * (1f + jelly), scale * stretch.y * lift * (1f - jelly), alpha,
            tint?.let { ColorFilter.tint(it, BlendMode.Modulate) },
        )
    }
}

/** An actor drawn by code; the block works around (0, 0) and gets the actor's age in seconds. */
class Drawn(at: Offset, width: Float = 200f, z: Float = 0f, private val block: DrawScope.(Float) -> Unit) : Actor(0, at, width, z) {
    override fun DrawScope.draw() {
        if (alpha <= 0f) return
        val s = scale * if (held) 1.12f else 1f
        withTransform({
            translate(at.x, at.y + shift)
            rotate(rotation + jelly * 30f, Offset.Zero)
            scale(s * stretch.x * (if (flip) -1f else 1f) * (1f + jelly), s * stretch.y * (1f - jelly), Offset.Zero)
        }) { block(time) }
    }
}
