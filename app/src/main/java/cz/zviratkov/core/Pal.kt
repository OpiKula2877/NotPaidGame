package cz.zviratkov.core

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import cz.zviratkov.R
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/** Face positions are in the 32x32 units of the original head drawings. */
enum class Species(
    val czech: String, val head: Int, val forearm: Int, val leg: Int, val tail: Int,
    val eyeLeft: Float, val eyeRight: Float, val eyeY: Float, val mouthY: Float, val hatY: Float, val brow: Long,
    val whites: Boolean = false, val mouthX: Float = 16f,
) {
    FOX("Liška", R.drawable.head_fox, R.drawable.forearm_fox, R.drawable.leg_fox, R.drawable.tail_fox, 11.6f, 20.4f, 17.4f, 24.1f, 8.2f, 0xFFA8401E),
    PANDA("Panda", R.drawable.head_panda, R.drawable.forearm_panda, R.drawable.leg_panda, 0, 11.6f, 20.4f, 16.2f, 22.6f, 7.6f, 0xFF3A2F5C, whites = true),
    LION("Lev", R.drawable.head_lion, R.drawable.forearm_lion, R.drawable.leg_lion, R.drawable.tail_lion, 11.8f, 20.2f, 14.2f, 21.6f, 4.8f, 0xFF9A5A1E),
    MONKEY("Opička", R.drawable.head_monkey, R.drawable.forearm_monkey, R.drawable.leg_monkey, R.drawable.tail_monkey, 12.6f, 19.4f, 13.9f, 20.6f, 7.3f, 0xFF6B3A2E),
    RABBIT("Králík", R.drawable.head_rabbit, R.drawable.forearm_rabbit, R.drawable.leg_rabbit, R.drawable.tail_rabbit, 12.4f, 20.1f, 17.6f, 23.4f, 11.8f, 0xFF9A90B0, mouthX = 16.25f),
    BEAR("Medvěd", R.drawable.head_bear, R.drawable.forearm_bear, R.drawable.leg_bear, 0, 11.4f, 20.6f, 15.4f, 22.3f, 7.4f, 0xFF4A2A26, whites = true),
    CAT("Kočička", R.drawable.head_cat, R.drawable.forearm_cat, R.drawable.leg_cat, R.drawable.tail_cat, 11.6f, 20.4f, 17.4f, 23f, 9.4f, 0xFFB26A00),
    DOG("Pejsek", R.drawable.head_dog, R.drawable.forearm_dog, R.drawable.leg_dog, R.drawable.tail_dog, 12.2f, 19.8f, 13.2f, 20.9f, 7f, 0xFF8A4B36),
    DRAGON("Dráček", R.drawable.head_dragon, R.drawable.forearm_dragon, R.drawable.leg_dragon, R.drawable.tail_dragon, 11.2f, 20.8f, 13.4f, 23.4f, 6.4f, 0xFF1F6B42, whites = true);

    companion object { val HEROES = entries - DRAGON }
}

enum class Slot { HAT, GLASSES, NECK, SHIRT }

/**
 * Clothes. [width] and [anchorY] seat hats on any head.
 * Starters are in the wardrobe from the beginning, the rest comes in gifts, in this order.
 */
enum class Wear(val slot: Slot, val art: Int, val width: Float = 0f, val anchorY: Float = 0f, val sleeve: Int = 0, val starter: Boolean = false) {
    BLUE(Slot.SHIRT, R.drawable.shirt_blue, sleeve = R.drawable.sleeve_blue, starter = true),
    RED(Slot.SHIRT, R.drawable.shirt_red, sleeve = R.drawable.sleeve_red, starter = true),
    GREEN(Slot.SHIRT, R.drawable.shirt_green, sleeve = R.drawable.sleeve_green, starter = true),
    YELLOW(Slot.SHIRT, R.drawable.shirt_yellow, sleeve = R.drawable.sleeve_yellow, starter = true),
    STRIPES(Slot.SHIRT, R.drawable.shirt_stripes, sleeve = R.drawable.sleeve_stripes, starter = true),
    PARTY(Slot.HAT, R.drawable.hat_party, 205f, 0.9f, starter = true),
    BEANIE(Slot.HAT, R.drawable.hat_beanie, 268f, 0.8f, starter = true),
    CAP(Slot.HAT, R.drawable.i_billed_cap, 330f, 0.62f, starter = true),
    ROUND(Slot.GLASSES, R.drawable.eyes_round, 1.86f, starter = true),
    BOW(Slot.NECK, R.drawable.neck_bow, 170f, 0.42f, starter = true),

    CROWN(Slot.HAT, R.drawable.i_crown, 240f, 0.86f),
    SUNGLASSES(Slot.GLASSES, R.drawable.i_sunglasses, 2.2f),
    RAINBOW(Slot.SHIRT, R.drawable.shirt_rainbow, sleeve = R.drawable.sleeve_rainbow),
    CAPE(Slot.NECK, R.drawable.neck_cape, 430f, 0.05f),
    PIRATE(Slot.HAT, R.drawable.hat_pirate, 300f, 0.8f),
    DOTS(Slot.SHIRT, R.drawable.shirt_dots, sleeve = R.drawable.sleeve_dots),
    BUNNY(Slot.HAT, R.drawable.hat_bunny, 260f, 0.76f),
    MEDAL(Slot.NECK, R.drawable.neck_medal, 200f, 0.12f),
    WIZARD(Slot.HAT, R.drawable.hat_wizard, 300f, 0.8f),
    SPACE(Slot.SHIRT, R.drawable.shirt_space, sleeve = R.drawable.sleeve_space),
    HEARTS(Slot.GLASSES, R.drawable.eyes_heart, 1.86f),
    FLOWERS(Slot.HAT, R.drawable.hat_flowers, 290f, 0.68f),
    SCARF(Slot.NECK, R.drawable.neck_scarf, 262f, 0.24f),
    SAILOR(Slot.SHIRT, R.drawable.shirt_sailor, sleeve = R.drawable.sleeve_sailor),
    CHEF(Slot.HAT, R.drawable.hat_chef, 218f, 0.96f),
    STAR(Slot.SHIRT, R.drawable.shirt_star, sleeve = R.drawable.sleeve_star),
    TOP_HAT(Slot.HAT, R.drawable.i_top_hat, 260f, 0.84f),
    STARS(Slot.GLASSES, R.drawable.eyes_star, 1.86f),
    HEART(Slot.SHIRT, R.drawable.shirt_heart, sleeve = R.drawable.sleeve_heart),
    KERCHIEF(Slot.NECK, R.drawable.neck_kerchief, 240f, 0.24f),
    SUNHAT(Slot.HAT, R.drawable.i_womans_hat, 330f, 0.72f),
    KNIT(Slot.SHIRT, R.drawable.shirt_knit, sleeve = R.drawable.sleeve_knit),
    SCHOLAR(Slot.HAT, R.drawable.i_graduation_cap, 310f, 0.56f),
    PAJAMA(Slot.SHIRT, R.drawable.shirt_pajama, sleeve = R.drawable.sleeve_pajama),
    DRAGON_SKIN(Slot.SHIRT, R.drawable.shirt_dragon, sleeve = R.drawable.sleeve_dragon, starter = true);

    companion object {
        /** Everything the child can wear; the dragon keeps its own skin. */
        val WARDROBE = entries - DRAGON_SKIN
        val GIFTS = WARDROBE.filterNot { it.starter }
    }
}

data class Outfit(val shirt: Wear = Wear.BLUE, val hat: Wear? = null, val glasses: Wear? = null, val neck: Wear? = null) {
    operator fun get(slot: Slot) = when (slot) { Slot.SHIRT -> shirt; Slot.HAT -> hat; Slot.GLASSES -> glasses; Slot.NECK -> neck }

    fun with(item: Wear) = when (item.slot) {
        Slot.SHIRT -> copy(shirt = item); Slot.HAT -> copy(hat = item)
        Slot.GLASSES -> copy(glasses = item); Slot.NECK -> copy(neck = item)
    }

    fun without(slot: Slot) = when (slot) {
        Slot.SHIRT -> this; Slot.HAT -> copy(hat = null); Slot.GLASSES -> copy(glasses = null); Slot.NECK -> copy(neck = null)
    }
}

/**
 * An animated animal. [at] is the point between its feet; at [size] 1 it is 760 units tall.
 * The scene only says what it wants (look there, open the mouth, cheer), the pose follows smoothly.
 */
class Pal(val species: Species, at: Offset, var size: Float = 0.6f, var outfit: Outfit = Outfit(), z: Float = 0f) : Actor(0, at, 460f * size, z) {
    var lookAt: Offset? = null
    /** Where the child's finger is; followed when there is nothing more interesting. */
    var glance: Offset? = null
    var wantsFood = false
    var chewing = false
    var cheering = false
    var sleeping = false
    var sad = false
    var walking = false
    var shivering = false
    /** 0 hangs down, 1 is raised. Null lets the mood decide. */
    var armPose: Float? = null
    /** False while a table covers the lower body and [Arms] draws the arms above it. */
    var ownArms = true
    /** Only the head, used for portraits and in windows. */
    var headOnly = false

    private var joy = 0f
    private var nextBlink = 2f + at.x.mod(17f) / 10f
    private var blink = 1f
    private var mouth = 0f
    private var gaze = Offset.Zero
    private var arms = 0f
    private var smile = 0f
    private var lean = 0f
    private var sorrow = 0f

    override val middle get() = at + Offset(0f, -520f * size)
    val mouthAt get() = at + Offset((species.mouthX - 16f) * UNIT, (species.mouthY + 1f) * UNIT - HEIGHT) * (size * scale)
    val headTop get() = at + Offset(0f, species.hatY * UNIT - HEIGHT - 60f) * (size * scale)

    init { reach = 250f * size }

    fun rejoice(seconds: Float = 1.2f) { joy = max(joy, seconds) }

    override fun update(dt: Float) {
        super.update(dt)
        joy = max(0f, joy - dt)
        nextBlink -= dt
        if (nextBlink <= 0f) nextBlink = 1.8f + (sin(time * 91f) + 1f) * 1.4f
        blink = if (sleeping || nextBlink < 0.16f) 0.1f else 1f

        val happy = joy > 0f || cheering
        val mouthGoal = when {
            chewing -> 0.22f + 0.2f * sin(time * 24f)
            wantsFood -> 1f
            happy -> 0.62f
            else -> 0f
        }
        mouth = approach(mouth, mouthGoal, 16f, dt)
        smile = approach(smile, if (happy && !wantsFood && !chewing) 1f else 0f, 14f, dt)
        sorrow = approach(sorrow, if (sad && !happy) 1f else 0f, 8f, dt)
        arms = approach(arms, armPose ?: if (cheering) 1f else if (joy > 0f) 0.45f else 0f, 9f, dt)
        val eyes = at + Offset(0f, (species.eyeY * UNIT - HEIGHT)) * size
        val target = if (sleeping) Offset.Zero
            else (lookAt ?: glance)?.let { (it - eyes) / 420f } ?: Offset(sin(time * 0.7f) * 0.35f, if (sad) 0.5f else 0f)
        gaze += (target / max(1f, target.getDistance()) - gaze) * (1f - exp(-10f * dt))
        lean = approach(lean, gaze.x * 4f, 6f, dt)
    }

    private val hop get() = when {
        cheering -> -26f * abs(sin(time * 7f))
        walking -> -16f * abs(sin(time * 9f))
        else -> 0f
    }

    override fun DrawScope.draw() {
        if (alpha <= 0f) return
        inBody {
            val lively = cheering || joy > 0f
            val step = if (walking) sin(time * 9f) else 0f
            if (!headOnly) {
                outfit.neck?.takeIf { it == Wear.CAPE }?.let {
                    sprite(it.art, Offset(0f, 408f + hop), it.width, Offset(0.5f, it.anchorY), 3f * sin(time * 2f), alpha = alpha)
                }
                if (species == Species.DRAGON) sprite(R.drawable.dragon_wings, Offset(0f, 480f + hop), 560f, Offset(0.5f, 0.7f),
                    scaleY = 1f + 0.12f * sin(time * if (lively) 14f else 3f), alpha = alpha)
                val wag = sin(time * if (lively) 13f else 3f) * if (lively) 13f else 6f
                if (species.tail != 0) sprite(species.tail, Offset(95f, 585f + hop), 205f, Offset(0.05f, 0.88f), wag, alpha = alpha)
                for (side in SIDES) {
                    val lift = max(0f, step * side) * 22f
                    sprite(species.leg, Offset(side * 62f, 762f - lift + min0(hop)), 112f, Offset(0.5f, 1f), scaleX = side, alpha = alpha)
                }
                sprite(outfit.shirt.art, Offset(0f, 672f + hop), 300f, Offset(0.5f, 1f), scaleY = 1.02f + 0.012f * sin(time * 2.4f), alpha = alpha)
                outfit.neck?.takeIf { it != Wear.CAPE }?.let {
                    sprite(it.art, Offset(0f, 442f + hop), it.width, Offset(0.5f, it.anchorY), alpha = alpha)
                }
            }
            withTransform({
                translate(0f, hop + 3f * sin(time * 2.4f))
                rotate(lean + step * 3f + (if (cheering) 5f * sin(time * 9f) else 0f) + (if (sleeping) 5f + 1.5f * sin(time * 1.4f) else 0f), Offset(0f, 430f))
            }) {
                sprite(species.head, Offset(0f, HEAD / 2), HEAD, alpha = alpha)
                withTransform({ translate(-HEAD / 2, 0f); scale(UNIT, UNIT, Offset.Zero) }) { face() }
                val eyeGap = (species.eyeRight - species.eyeLeft) * UNIT
                outfit.glasses?.let {
                    sprite(it.art, Offset(((species.eyeLeft + species.eyeRight) / 2 - 16f) * UNIT, species.eyeY * UNIT + 4f), eyeGap * it.width, alpha = alpha)
                }
                outfit.hat?.let {
                    val y = species.hatY * UNIT + 4f
                    sprite(it.art, Offset((species.mouthX - 16f) * UNIT, y), it.width, Offset(0.5f, it.anchorY),
                        rotation = -lean * 0.8f + 2f * sin(time * 2.4f - 0.8f), alpha = alpha)
                }
            }
            if (ownArms && !headOnly) arms()
        }
    }

    internal fun DrawScope.drawArms() = inBody { arms() }

    private fun min0(v: Float) = if (cheering) v else 0f

    private inline fun DrawScope.inBody(crossinline block: DrawScope.() -> Unit) {
        val s = this@Pal.size * scale * if (held) 1.08f else 1f
        val shake = if (shivering) 5f * sin(time * 55f) else 0f
        withTransform({
            translate(at.x + shake, at.y + shift)
            rotate(rotation + if (held) 4f * sin(time * 6f) else 0f, Offset(0f, -380f * s))
            scale(s * stretch.x * (if (flip) -1f else 1f) * (1f + jelly * 0.5f), s * stretch.y * (1f - jelly * 0.5f), Offset.Zero)
            translate(0f, -HEIGHT)
        }) { block() }
    }

    private fun DrawScope.arms() {
        for (side in SIDES) {
            val wave = if (walking) 26f * sin(time * 9f) * side else if (arms > 0.05f && (cheering || joy > 0f)) 9f * sin(time * 12f + side) * arms else 1.5f * sin(time * 2.4f)
            val angle = -side * (14f + 122f * arms + wave)
            val shoulder = Offset(side * 112f, 482f + hop)
            sprite(species.forearm, shoulder, 88f, Offset(0.5f, 0.12f), angle, scaleX = side, alpha = alpha)
            sprite(outfit.shirt.sleeve, shoulder, 92f, Offset(0.5f, 0.12f), angle, scaleX = side, alpha = alpha)
        }
    }

    private fun DrawScope.face() {
        val g = Offset(gaze.x * 0.55f, gaze.y * 0.45f)
        for ((i, cx) in floatArrayOf(species.eyeLeft, species.eyeRight).withIndex()) {
            val c = Offset(cx, species.eyeY) + g
            val round = Stroke(0.85f, cap = StrokeCap.Round)
            when {
                sleeping -> drawArc(DARK, 20f, 140f, false, Offset(c.x - 1.5f, c.y - 1.4f), Size(3f, 2.4f), alpha, round)
                smile > 0.5f -> drawArc(if (species.whites) SMILE_LIGHT else DARK, 200f, 140f, false, Offset(c.x - 1.5f, c.y - 1.1f), Size(3f, 3.2f), alpha, round)
                else -> {
                    if (species.whites) withTransform({ scale(1f, max(blink, 0.2f), c) }) {
                        drawOval(Color.White, Offset(cx + g.x * 0.4f - 2.05f, species.eyeY + g.y * 0.4f - 2.5f), Size(4.1f, 5f), alpha)
                    }
                    withTransform({ scale(1f, blink, c) }) {
                        drawOval(EYE, Offset(c.x - 1.45f, c.y - 1.95f), Size(2.9f, 3.9f), alpha)
                        drawOval(IRIS, Offset(c.x - 0.95f, c.y + 0.35f), Size(1.9f, 1.25f), 0.55f * alpha)
                        drawCircle(Color.White, 0.62f, c + Offset(-0.45f, -0.85f), alpha)
                        drawCircle(Color.White, 0.28f, c + Offset(0.55f, 0.55f), 0.9f * alpha)
                    }
                }
            }
            val brow = -3.4f - 0.5f * max(mouth, smile)
            val inward = if (i == 0) 1f else -1f
            withTransform({ rotate(-24f * sorrow * inward, Offset(c.x, c.y + brow)) }) {
                drawArc(Color(species.brow), 215f, 110f, false, Offset(c.x - 1.3f, c.y + brow), Size(2.6f, 1.8f), alpha, Stroke(0.5f, cap = StrokeCap.Round))
            }
        }
        for (side in SIDES) {
            val puff = if (chewing) 1.15f + 0.12f * sin(time * 24f) else 1f
            val c = Offset(species.mouthX + side * (5.4f + (species.eyeRight - species.eyeLeft) * 0.3f), species.mouthY - 0.8f)
            drawOval(Brush.radialGradient(listOf(CHEEK, CHEEK.copy(alpha = 0f)), c, 2.1f * puff),
                Offset(c.x - 2.1f * puff, c.y - 2.1f * puff), Size(4.2f * puff, 4.2f * puff), alpha)
        }
        mouth()
    }

    private fun DrawScope.mouth() {
        val x = species.mouthX
        val y = species.mouthY
        if (mouth < 0.08f) {
            val style = Stroke(0.85f, cap = StrokeCap.Round)
            if (sorrow > 0.5f) {
                drawArc(DARK, 205f, 130f, false, Offset(x - 2f, y + 0.1f), Size(4f, 3f), alpha, style)
            } else {
                drawArc(DARK, 10f, 160f, false, Offset(x - 2.8f, y - 1.7f), Size(2.8f, 3f), alpha, style)
                drawArc(DARK, 10f, 160f, false, Offset(x, y - 1.7f), Size(2.8f, 3f), alpha, style)
            }
            return
        }
        val h = 0.9f + 4.1f * mouth
        val w = 2.1f + 0.9f * mouth
        val shape = Path().apply {
            moveTo(x - w, y)
            quadraticTo(x, y + 0.5f, x + w, y)
            cubicTo(x + w, y + h * 0.9f, x + w * 0.45f, y + h, x, y + h)
            cubicTo(x - w * 0.45f, y + h, x - w, y + h * 0.9f, x - w, y)
            close()
        }
        drawPath(shape, MOUTH, alpha)
        clipPath(shape) { drawOval(TONGUE, Offset(x - w * 0.75f, y + h * 0.55f), Size(w * 1.5f, h), alpha) }
        drawPath(shape, DARK, alpha, Stroke(0.5f))
    }

    private fun approach(from: Float, to: Float, speed: Float, dt: Float) = from + (to - from) * (1f - exp(-speed * dt))

    companion object {
        const val HEIGHT = 760f
        const val HEAD = 460f
        const val UNIT = HEAD / 32f
        private val SIDES = floatArrayOf(-1f, 1f)
        private val DARK = Color(0xFF3B2430)
        private val SMILE_LIGHT = Color(0xFFFFF6FF)
        private val CHEEK = Color(0x99FF5C7A)
        private val MOUTH = Color(0xFF8E1F3F)
        private val TONGUE = Color(0xFFFF7F93)
        private val EYE = Color(0xFF2E1B28)
        private val IRIS = Color(0xFF8A5A3C)
    }
}

/** The arms of [pal] lying on a table that hides the rest of its body. */
class Arms(private val pal: Pal, z: Float) : Actor(0, pal.at, 0f, z) {
    init { pal.ownArms = false; pokeable = false }
    override fun DrawScope.draw() = with(pal) { drawArms() }
}
