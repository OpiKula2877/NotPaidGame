package cz.zviratkov.core

import androidx.compose.ui.geometry.Offset
import kotlin.math.ceil

/** Plays by following the hints of a scene, as an ideal child would. Used by tests and for checks in the emulator. */
class Robot(private val speed: Float = 1800f, private val pause: Float = 0.25f) {
    private val steps = ArrayDeque<Offset>()
    private var last = Offset.Zero
    private var pressed = false
    private var rest = 0f
    var gestures = 0; private set

    fun update(scene: Scene, dt: Float) {
        if (pressed) {
            val next = steps.removeFirstOrNull()
            if (next == null) { scene.up(last); pressed = false; rest = pause } else { last = next; scene.move(next) }
            return
        }
        rest -= dt
        if (rest > 0f) return
        val points = when (val h = scene.wish ?: return) {
            is Hint.Tap -> listOf(h.at)
            is Hint.Drag -> listOf(h.from, h.to)
            is Hint.Trace -> h.points
        }
        steps.clear()
        points.zipWithNext { a, b ->
            val n = ceil((b - a).getDistance() / (speed * dt).coerceAtLeast(1f)).toInt().coerceAtLeast(1)
            for (i in 1..n) steps += lerp(a, b, i.toFloat() / n)
        }
        last = points.first()
        gestures++
        pressed = true
        scene.down(last)
    }
}
