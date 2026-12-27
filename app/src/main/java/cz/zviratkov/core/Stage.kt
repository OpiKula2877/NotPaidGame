package cz.zviratkov.core

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** Every scene is laid out on a fixed 1600x1000 stage, centred and scaled to fit any tablet. */
object Stage {
    const val WIDTH = 1600f
    const val HEIGHT = 1000f
    val CENTER = Offset(WIDTH / 2, HEIGHT / 2)

    fun scale(screen: Size) = min(screen.width / WIDTH, screen.height / HEIGHT)

    fun origin(screen: Size): Offset {
        val s = scale(screen)
        return Offset((screen.width - WIDTH * s) / 2, (screen.height - HEIGHT * s) / 2)
    }

    fun toStage(point: Offset, screen: Size) = (point - origin(screen)) / scale(screen)
}

inline fun DrawScope.onStage(crossinline block: DrawScope.() -> Unit) {
    val s = Stage.scale(size)
    val o = Stage.origin(size)
    withTransform({
        translate(o.x, o.y)
        scale(s, s, Offset.Zero)
    }) { block() }
}

/** Decoded pictures. The oldest ones are dropped, so moving between scenes never piles up memory. */
object Art {
    lateinit var resources: Resources
    private val cache = object : LruCache<Int, ImageBitmap>(110_000) {
        override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height / 256 // kB
    }

    operator fun get(id: Int): ImageBitmap = cache.get(id) ?: decode(id).also { cache.put(id, it) }

    private fun decode(id: Int): ImageBitmap {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = checkNotNull(BitmapFactory.decodeResource(resources, id, options)) { "Cannot decode $id" }
        bitmap.prepareToDraw()
        return bitmap.asImageBitmap()
    }
}

/** Short Czech captions. They are decoration for adults, the child never has to read. */
object Captions {
    lateinit var measurer: TextMeasurer
    private val cache = HashMap<Triple<String, Int, Color>, TextLayoutResult>()

    fun measure(text: String, size: Int, color: Color): TextLayoutResult {
        if (cache.size > 60) cache.clear()
        return cache.getOrPut(Triple(text, size, color)) {
            // Density 1 keeps the text in stage units.
            measurer.measure(text, TextStyle(fontSize = size.sp, fontWeight = FontWeight.Black, color = color), density = Density(1f))
        }
    }
}

fun DrawScope.label(text: String, center: Offset, size: Int = 40, color: Color = Color(0xFF6B4A7E), alpha: Float = 1f) {
    val t = Captions.measure(text, size, color)
    drawText(t, topLeft = center - Offset(t.size.width / 2f, t.size.height / 2f), alpha = alpha)
}

/**
 * Draws picture [id] so that its [anchor] (0..1 within the image) lies at [at].
 * Rotation and scaling happen around that anchor.
 */
fun DrawScope.sprite(
    id: Int,
    at: Offset,
    width: Float,
    anchor: Offset = CENTER_ANCHOR,
    rotation: Float = 0f,
    scaleX: Float = 1f,
    scaleY: Float = 1f,
    alpha: Float = 1f,
    filter: ColorFilter? = null,
) {
    if (alpha <= 0.004f || scaleX == 0f || scaleY == 0f) return
    val image = Art[id]
    val factor = width / image.width
    withTransform({
        translate(at.x, at.y)
        rotate(rotation, Offset.Zero)
        scale(scaleX * factor, scaleY * factor, Offset.Zero)
        translate(-anchor.x * image.width, -anchor.y * image.height)
    }) {
        drawImage(
            image,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(image.width, image.height),
            alpha = alpha.coerceIn(0f, 1f),
            colorFilter = filter,
            filterQuality = FilterQuality.Medium,
        )
    }
}

val CENTER_ANCHOR = Offset(0.5f, 0.5f)
