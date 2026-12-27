package cz.zviratkov.core

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import cz.zviratkov.R
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Short-lived decoration: crumbs, hearts, stars, drops and confetti. */
class Particles(private val random: Random = Random.Default) {
    private class P(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        val gravity: Float, val size: Float, val color: Color, val image: Int,
        val life: Float, var angle: Float, val spin: Float,
    ) { var age = 0f }

    private val items = ArrayList<P>()

    fun update(dt: Float) {
        items.forEach {
            it.age += dt
            it.vy += it.gravity * dt
            it.x += it.vx * dt
            it.y += it.vy * dt
            it.angle += it.spin * dt
        }
        items.removeAll { it.age >= it.life }
    }

    fun clear() = items.clear()

    /** Little pieces flying away and falling down. */
    fun crumbs(at: Offset, color: Color, count: Int = 9, power: Float = 1f) = repeat(count) {
        add(P(at.x + between(-35f, 35f), at.y, between(-190f, 190f) * power, between(-260f, -40f) * power,
            1100f, between(9f, 19f), color, 0, between(0.5f, 0.8f), 0f, between(-300f, 300f)))
    }

    /** Pictures floating up, for example hearts or bubbles. */
    fun rising(at: Offset, image: Int = R.drawable.i_heart, count: Int = 6, spread: Float = 210f) = repeat(count) {
        add(P(at.x + between(-spread, spread), at.y + between(-60f, 60f), between(-40f, 40f), between(-240f, -140f),
            0f, between(48f, 84f), Color.White, image, between(1f, 1.7f), between(-20f, 20f), between(-30f, 30f)))
    }

    /** Pictures shooting out in all directions. */
    fun burst(at: Offset, image: Int = R.drawable.i_star, count: Int = 8, size: Float = 60f) = repeat(count) {
        val a = 6.283f * (it + random.nextFloat() * 0.6f) / count
        val v = between(260f, 480f)
        add(P(at.x, at.y, cos(a) * v, sin(a) * v, 300f, between(size * 0.7f, size * 1.2f), Color.White, image, between(0.6f, 0.9f), 0f, between(-200f, 200f)))
    }

    /** Coloured dots shooting out, used when something pops. */
    fun splat(at: Offset, color: Color, count: Int = 12) = repeat(count) {
        val a = 6.283f * it / count
        val v = between(300f, 560f)
        add(P(at.x, at.y, cos(a) * v, sin(a) * v, 500f, between(14f, 28f), color, 0, between(0.35f, 0.6f), 0f, 0f))
    }

    fun confetti() = repeat(110) { i ->
        val fromLeft = i % 2 == 0
        val a = Math.toRadians(between(48f, 82f).toDouble())
        val v = between(900f, 1650f)
        add(P(if (fromLeft) -40f else Stage.WIDTH + 40f, 900f,
            (cos(a) * v).toFloat() * if (fromLeft) 1f else -1f, -(sin(a) * v).toFloat(),
            1150f, between(18f, 34f), PARTY_COLORS[random.nextInt(PARTY_COLORS.size)], if (i % 6 == 0) R.drawable.i_star else 0,
            between(2.2f, 3.2f), between(0f, 360f), between(-420f, 420f)))
    }

    private fun add(p: P) { if (items.size < 400) items += p }

    fun DrawScope.draw() = items.forEach { p ->
        val fade = ((p.life - p.age) / 0.35f).coerceIn(0f, 1f)
        val pop = (p.age / 0.12f).coerceIn(0.2f, 1f)
        if (p.image != 0) {
            sprite(p.image, Offset(p.x, p.y), p.size.coerceAtLeast(34f), rotation = p.angle, scaleX = pop, scaleY = pop, alpha = fade)
        } else {
            withTransform({ translate(p.x, p.y); rotate(p.angle, Offset.Zero) }) {
                drawRoundRect(p.color, Offset(-p.size / 2, -p.size / 3), Size(p.size, p.size * 0.66f),
                    CornerRadius(p.size * 0.2f), alpha = fade)
            }
        }
    }

    private fun between(a: Float, b: Float) = a + random.nextFloat() * (b - a)
}

val PARTY_COLORS = listOf(0xFFFF6F87, 0xFFFFC93C, 0xFF5BC97A, 0xFF4DA3FF, 0xFFA97BFF, 0xFFFF9D3F).map { Color(it) }
