package cz.zviratkov.core

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import cz.zviratkov.R
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.resume
import kotlin.coroutines.startCoroutine
import kotlin.coroutines.suspendCoroutine
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/** What the child can do next. Shown by the helping hand and followed by the automatic player in tests. */
sealed interface Hint {
    data class Tap(val at: Offset) : Hint
    data class Drag(val from: Offset, val to: Offset, val image: Int = 0, val width: Float = 160f) : Hint
    data class Trace(val points: List<Offset>) : Hint
}

/** A running piece of a script. It advances only when the scene is updated, so time stands still while the app is paused. */
class Task internal constructor() {
    var done = false; internal set
    internal var next: Continuation<Float>? = null
    fun cancel() { done = true; next = null }
}

/** Reaction to fingers; exactly one is active at a time. */
abstract class Touch {
    var mistakes = 0
    /** True when the gesture took hold of something and must not be stolen by another finger. */
    abstract fun down(at: Offset): Boolean
    open fun move(at: Offset) = Unit
    open fun up(at: Offset) = Unit
    open fun update(dt: Float) = Unit
    abstract fun hint(): Hint?
}

/** A place where dragged things belong. */
class Spot(var at: Offset, val radius: Float = 175f, val tag: Any? = null, val capacity: Int = 1) {
    var count = 0
    val full get() = count >= capacity
}

/**
 * One screen of the game. The story or the game is written in [script] as plain sequential code:
 * things move, then the child does something, then the next line runs.
 */
abstract class Scene(protected val g: Game) {
    val actors = ArrayList<Actor>()
    val fx = Particles(g.random)
    var background = 0
    var caption = ""
    /** Night, underwater gloom and similar. */
    var veil = Color.Transparent
    var finished = false; private set
    open val music get() = Music.PLAY
    /** Quiet scenes end without confetti and fanfares. */
    open val quiet get() = false
    open val homeButton get() = true
    /** Menus want their hint later than games. */
    protected open val hintAfter get() = 5f

    protected var time = 0f; private set
    var touch: Touch? = null; private set
    private val tasks = ArrayList<Task>()
    private var current: Task? = null
    private var finger: Offset? = null
    private var idle = 0f
    private var hinted = false
    private var cover = 0f

    protected abstract suspend fun script()
    /** Drawn between the background and the actors, or above everything. */
    protected open fun DrawScope.behind() = Unit
    protected open fun DrawScope.front() = Unit

    fun start() { launch { script(); finished = true } }

    // --- time -------------------------------------------------------------------------------

    fun update(dt: Float) {
        time += dt
        for (task in tasks.toList()) step(task, dt)
        tasks.removeAll { it.done }
        touch?.update(dt)
        idle = if (finger != null || touch == null) 0f else idle + dt
        for (a in actors.toList()) {
            if (a is Pal) a.glance = finger
            a.update(dt)
        }
        fx.update(dt)
    }

    private fun step(task: Task, dt: Float) {
        val next = task.next ?: return
        task.next = null
        val outer = current
        current = task
        next.resume(dt)
        current = outer
    }

    /** Runs [block] alongside the rest of the script. */
    fun launch(block: suspend () -> Unit): Task {
        val task = Task()
        tasks += task
        val outer = current
        current = task
        block.startCoroutine(Continuation(EmptyCoroutineContext) { task.done = true; it.getOrThrow() })
        current = outer
        return task
    }

    /** Waits for the next frame and returns its length in seconds. */
    protected suspend fun frame(): Float = suspendCoroutine { checkNotNull(current).next = it }

    protected suspend fun wait(seconds: Float) { var t = 0f; while (t < seconds) t += frame() }

    protected suspend fun until(condition: () -> Boolean) { while (!condition()) frame() }

    protected suspend fun together(vararg blocks: suspend () -> Unit) {
        val all = blocks.map { launch(it) }
        until { all.all { it.done } }
    }

    protected suspend fun tween(seconds: Float, ease: (Float) -> Float = ::smooth, block: (Float) -> Unit) {
        var t = 0f
        while (t < seconds) {
            block(ease(t / seconds))
            t += frame()
        }
        block(ease(1f))
    }

    // --- things on the stage ----------------------------------------------------------------

    protected fun <T : Actor> add(actor: T): T { actors += actor; return actor }
    protected fun pic(image: Int, x: Float, y: Float, width: Float, z: Float = 0f) = add(Actor(image, Offset(x, y), width, z))
    protected fun remove(vararg gone: Actor) { actors.removeAll(gone.toSet()) }

    protected suspend fun Actor.moveTo(to: Offset, seconds: Float, hop: Float = 0f) {
        val from = at
        tween(seconds) { at = lerp(from, to, it) - Offset(0f, hop * 4f * it * (1f - it)) }
    }
    protected suspend fun Actor.popIn(seconds: Float = 0.4f, size: Float = 1f) { visible = true; tween(seconds, ::overshoot) { scale = size * it } }
    protected suspend fun Actor.popOut(seconds: Float = 0.25f) { val from = scale; tween(seconds) { scale = from * (1f - it) }; visible = false }
    protected suspend fun Actor.fadeTo(goal: Float, seconds: Float) { val from = alpha; tween(seconds) { alpha = from + (goal - from) * it } }
    protected suspend fun Actor.turnTo(goal: Float, seconds: Float) { val from = rotation; tween(seconds) { rotation = from + (goal - from) * it } }
    protected suspend fun Actor.growTo(goal: Float, seconds: Float) { val from = scale; tween(seconds) { scale = from + (goal - from) * it } }

    protected suspend fun Pal.walkTo(x: Float, y: Float = at.y, speed: Float = 420f) {
        val goal = Offset(x, y)
        val seconds = (goal - at).getDistance() / speed
        if (seconds <= 0.01f) return
        walking = true
        lookAt = goal + Offset((goal.x - at.x) * 2f, -400f * size)
        val from = at
        tween(seconds, { it }) { at = lerp(from, goal, it) }
        walking = false
        lookAt = null
    }

    /** A cloud with pictures: what somebody thinks about or wishes. */
    protected fun thought(at: Offset, vararg images: Int, z: Float = 300f, item: Float = 120f, left: Boolean = false): Actor {
        val w = images.size * (item + 14f) + 90f
        val h = item + 80f
        val bubble = Drawn(at, w, z) {
            val side = if (left) 1f else -1f
            drawCircle(BUBBLE_EDGE, 26f, Offset(side * w * 0.36f, h * 0.62f)); drawCircle(Color.White, 21f, Offset(side * w * 0.36f, h * 0.62f))
            drawCircle(BUBBLE_EDGE, 16f, Offset(side * w * 0.44f, h * 0.86f)); drawCircle(Color.White, 12f, Offset(side * w * 0.44f, h * 0.86f))
            drawRoundRect(BUBBLE_EDGE, Offset(-w / 2 - 5f, -h / 2 - 5f), Size(w + 10f, h + 10f), CornerRadius(h / 2))
            drawRoundRect(Color.White, Offset(-w / 2, -h / 2), Size(w, h), CornerRadius(h / 2))
            images.forEachIndexed { i, id -> if (id != 0) sprite(id, Offset((i - (images.size - 1) / 2f) * (item + 14f), 0f), item) }
        }
        bubble.pokeable = false
        bubble.bob = 5f
        return add(bubble)
    }

    protected fun say(text: String) { caption = text }

    protected suspend fun celebrate(seconds: Float = 2.6f) {
        g.audio.play(Sound.CELEBRATE)
        fx.confetti()
        val pals = actors.filterIsInstance<Pal>().filterNot { it.sleeping }
        pals.forEach { it.cheering = true; it.sad = false }
        wait(seconds)
        pals.forEach { it.cheering = false }
    }

    /** Covers the stage, lets [setup] build the next page and uncovers it. */
    protected suspend fun page(picture: Int, setup: () -> Unit) {
        if (background != 0) {
            g.audio.play(Sound.WHOOSH, 1.2f)
            tween(0.45f) { cover = it }
        }
        actors.clear()
        fx.clear()
        veil = Color.Transparent
        caption = ""
        background = picture
        setup()
        cover = 1f
        frame(); frame() // pictures are decoded while the stage is covered
        tween(0.45f) { cover = 1f - it }
    }

    // --- what the child does ----------------------------------------------------------------

    fun down(at: Offset): Boolean {
        finger = at
        idle = 0f
        if (touch?.down(at) == true) return true
        val hit = actors.asReversed().firstOrNull { it.visible && it.pokeable && it.alpha > 0.5f && (it.middle - at).getDistance() < it.reach * 0.9f }
        if (hit is Pal) {
            hit.rejoice(0.9f)
            g.audio.play(Sound.GIGGLE)
        } else if (hit != null) g.audio.play(Sound.TAP)
        hit?.poke()
        return false
    }

    fun move(at: Offset) { finger = at; touch?.move(at) }

    fun up(at: Offset) {
        finger = null
        idle = 0f
        hinted = true
        touch?.up(at)
    }

    val wish: Hint? get() = touch?.hint()

    private suspend fun use(t: Touch, done: () -> Boolean) {
        check(touch == null) { "Two interactions at once in ${this::class.simpleName}" }
        idle = 0f
        hinted = false
        touch = t
        until(done)
        touch = null
    }

    protected fun near(list: Collection<Actor>, at: Offset) = list.filter { it.visible }
        .minByOrNull { (it.middle - at).getDistance() }?.takeIf { (it.middle - at).getDistance() <= it.reach }

    /**
     * Dragging [items] to [spots]. A thing dropped elsewhere glides back home, nothing is ever wrong for good.
     * [items] may be changed from [onFit]; it ends when everything is placed or [done] says so.
     */
    protected suspend fun drag(
        items: MutableList<out Actor>,
        spots: List<Spot>,
        fits: (Actor, Spot) -> Boolean = { a, s -> s.tag == null || a.tag == s.tag },
        snap: Boolean = true,
        sound: Sound? = Sound.GOOD,
        done: (() -> Boolean)? = null,
        onMiss: (Actor, Spot) -> Unit = { _, _ -> },
        onHover: (Actor?, Spot?) -> Unit = { _, _ -> },
        onFit: (Actor, Spot) -> Unit = { _, _ -> },
    ) {
        items.forEach { it.home = it.at }
        val t = object : Touch() {
            var held: Actor? = null
            var grip = Offset.Zero
            var restZ = 0f
            var close = 0f
            val returning = HashSet<Actor>()

            fun spotFor(a: Actor) = spots.filter { !it.full && fits(a, it) }.minByOrNull { (it.at - a.middle).getDistance() }

            override fun down(at: Offset): Boolean {
                if (held != null) return false
                val a = near(items, at) ?: return false
                held = a
                returning -= a
                grip = a.at - at
                restZ = a.z
                a.z = 900f
                a.held = true
                close = 0f
                g.audio.play(Sound.GRAB)
                return true
            }

            override fun move(at: Offset) { held?.at = at + grip }

            override fun up(at: Offset) {
                val a = held ?: return
                val best = spotFor(a)
                if (best != null && min((best.at - a.middle).getDistance(), (best.at - at).getDistance()) <= best.radius) place(a, best) else {
                    release(a)
                    returning += a
                    spots.firstOrNull { (it.at - a.middle).getDistance() <= it.radius }?.let { mistakes++; onMiss(a, it) }
                    if ((a.at - a.home).getDistance() > 60f) g.audio.play(Sound.BOING)
                }
            }

            private fun release(a: Actor) { a.held = false; a.z = restZ; held = null; onHover(null, null) }

            private fun place(a: Actor, spot: Spot) {
                release(a)
                spot.count++
                items.remove(a)
                sound?.let { g.audio.play(it) }
                if (snap) { val shiftBy = a.at - a.middle; launch { a.moveTo(spot.at + shiftBy, 0.18f) } }
                onFit(a, spot)
            }

            override fun update(dt: Float) {
                val pull = 1f - exp(-11f * dt)
                returning.toList().forEach {
                    it.at += (it.home - it.at) * pull
                    if ((it.home - it.at).getDistance() < 2f) { it.at = it.home; returning -= it }
                }
                val a = held ?: return
                val best = spotFor(a)
                val distance = best?.let { (it.at - a.middle).getDistance() } ?: Float.MAX_VALUE
                onHover(a, best?.takeIf { distance < it.radius * 1.5f })
                // Small children often keep holding the thing in place instead of letting go.
                close = if (best != null && distance < min(75f, best.radius * 0.5f)) close + dt else 0f
                if (close > 0.35f) place(a, best!!)
            }

            override fun hint(): Hint? {
                held?.let { return null }
                for (a in items) if (a.visible && a !in returning) spotFor(a)?.let { return Hint.Drag(a.middle, it.at, a.image, a.width * 0.9f) }
                return null
            }
        }
        use(t, done ?: { items.isEmpty() })
        onHover(null, null)
        t.held?.let { it.held = false }
        t.returning.forEach { it.at = it.home }
    }

    /** Tapping [items] until [done]. Tapping a thing that is not [right] only makes it wobble. */
    protected suspend fun tap(items: Collection<Actor>, right: (Actor) -> Boolean = { true }, done: () -> Boolean, onTap: (Actor) -> Unit) = use(object : Touch() {
        override fun down(at: Offset): Boolean {
            val a = near(items, at) ?: return false
            if (right(a)) onTap(a) else {
                mistakes++
                a.poke()
                g.audio.play(Sound.BOING)
            }
            return false
        }
        override fun hint() = items.firstOrNull { it.visible && right(it) }?.let { Hint.Tap(it.middle) }
    }, done)

    /** Waits until one of [items] is tapped and returns it. */
    protected suspend fun pick(items: Collection<Actor>, right: (Actor) -> Boolean = { true }): Actor {
        var picked: Actor? = null
        tap(items, right, { picked != null }) { if (picked == null) { picked = it; it.poke(); g.audio.play(Sound.TAP) } }
        return picked!!
    }

    protected suspend fun tapOn(actor: Actor, times: Int = 1, onTap: (Int) -> Unit = {}) {
        var n = 0
        tap(listOf(actor), done = { n >= times }) { it.poke(); onTap(n++) }
    }

    /** Rubbing [dirt] away with a finger; [tool] follows the finger. [effort] is the length of rubbing in stage units. */
    protected suspend fun scrub(tool: Actor?, dirt: List<Actor>, effort: Float = 700f, sound: Sound = Sound.SCRUB, onRub: (Offset) -> Unit = {}, onClean: (Actor) -> Unit = {}) {
        val left = dirt.toMutableList()
        val full = dirt.associateWith { it.alpha }
        val rest = tool?.at
        val t = object : Touch() {
            var last: Offset? = null
            var sinceSound = 0f
            override fun down(at: Offset): Boolean { last = at; follow(at); return true }
            override fun move(at: Offset) {
                val from = last ?: return
                val path = (at - from).getDistance()
                last = at
                follow(at)
                for (d in left.toList()) if ((d.middle - at).getDistance() < d.reach + 25f) {
                    d.alpha -= full.getValue(d) * path / effort
                    sinceSound += path
                    if (sinceSound > 160f) { sinceSound = 0f; g.audio.play(sound, 0.9f + g.random.nextFloat() * 0.25f); onRub(at) }
                    if (d.alpha <= 0.12f) { d.alpha = 0f; d.visible = false; left -= d; onClean(d) }
                }
            }
            override fun up(at: Offset) { last = null }
            private fun follow(at: Offset) { tool?.at = at }
            override fun update(dt: Float) { if (last == null && tool != null && rest != null) tool.at += (rest - tool.at) * (1f - exp(-6f * dt)) }
            override fun hint() = left.firstOrNull()?.middle?.let { c ->
                Hint.Trace(listOfNotNull(tool?.at) + (0..6).map { c + Offset(if (it % 2 == 0) -75f else 75f, (it - 3) * 14f) })
            }
        }
        use(t) { left.isEmpty() }
    }

    /** Sliding a finger from [from] to [to]; progress stays when the finger is lifted. */
    protected suspend fun slide(from: Offset, to: Offset, radius: Float = 170f, onProgress: (Float) -> Unit) {
        var p = 0f
        val t = object : Touch() {
            var on = false
            private fun along(at: Offset): Float {
                val d = to - from
                return ((at - from).x * d.x + (at - from).y * d.y) / (d.x * d.x + d.y * d.y)
            }
            override fun down(at: Offset): Boolean {
                on = (at - lerp(from, to, p)).getDistance() < radius
                return on
            }
            override fun move(at: Offset) {
                if (!on) return
                val q = along(at).coerceIn(0f, 1f)
                if ((at - lerp(from, to, q)).getDistance() > radius * 1.3f) return
                if (q > p) { p = min(q, p + 0.5f); onProgress(p) }
            }
            override fun up(at: Offset) { on = false }
            override fun hint() = Hint.Drag(lerp(from, to, p), to)
        }
        use(t) { p >= 0.94f }
        onProgress(1f)
    }

    /** [actor] swims, flies or walks after the finger and collects [goals]. */
    protected suspend fun steer(actor: Actor, goals: MutableList<Actor>, speed: Float = 620f, onReach: (Actor) -> Unit) = use(object : Touch() {
        var goal: Offset? = null
        override fun down(at: Offset): Boolean { goal = at; return true }
        override fun move(at: Offset) { goal = at }
        override fun up(at: Offset) { goal = null }
        override fun update(dt: Float) {
            val to = goal
            if (to != null) {
                val d = to - actor.middle
                val length = d.getDistance()
                if (length > 4f) actor.at += d / length * min(length, speed * dt)
                if (d.x < -30f) actor.flip = true else if (d.x > 30f) actor.flip = false
            }
            goals.filter { it.visible && (it.middle - actor.middle).getDistance() < it.reach * 0.6f + 60f }.forEach { goals.remove(it); onReach(it) }
        }
        override fun hint() = goals.minByOrNull { (it.middle - actor.middle).getDistance() }?.let { Hint.Drag(actor.middle, it.middle) }
    }) { goals.isEmpty() }

    /** Any other game with its own rules for fingers. */
    protected suspend fun custom(t: Touch, done: () -> Boolean) = use(t, done)

    // --- eating -----------------------------------------------------------------------------

    /** Dragging [food] into the mouth of [pal]. */
    protected suspend fun feed(pal: Pal, food: MutableList<Actor>, crumbs: Color = Color(0xFFE8A64C), count: Int = food.size) {
        var eaten = 0
        val mouth = Spot(pal.mouthAt, 260f * pal.size + 60f, capacity = count)
        drag(food, listOf(mouth), snap = false, sound = null, done = { eaten >= count }, onHover = { a, s ->
            pal.wantsFood = s != null
            pal.lookAt = a?.at
        }) { a, _ -> launch { eat(pal, a, crumbs); eaten++ } }
    }

    protected suspend fun eat(pal: Pal, food: Actor, crumbs: Color) {
        pal.wantsFood = false
        food.z = 500f
        val from = food.scale
        launch { food.moveTo(pal.mouthAt, 0.2f) }
        pal.chewing = true
        repeat(3) { i ->
            wait(0.3f)
            food.scale = from * (0.78f - 0.24f * i)
            g.audio.play(Sound.CHOMP, 0.92f + g.random.nextFloat() * 0.16f)
            fx.crumbs(pal.mouthAt, crumbs)
        }
        food.visible = false
        remove(food)
        wait(0.25f)
        pal.chewing = false
        pal.lookAt = null
        pal.rejoice(1.3f)
        g.audio.play(Sound.YUMMY)
        fx.rising(pal.middle, count = 5, spread = 330f * pal.size)
    }

    // --- drawing ----------------------------------------------------------------------------

    fun DrawScope.render() {
        if (background != 0) sprite(background, Offset(-400f, -200f), 2400f, Offset.Zero)
        behind()
        actors.sortBy { it.z }
        for (a in actors) if (a.visible) with(a) { draw() }
        if (veil.alpha > 0f) drawRect(veil, Offset(-1200f, -1200f), Size(4000f, 3400f))
        front()
        with(fx) { draw() }
        if (caption.isNotEmpty()) {
            val w = Captions.measure(caption, 38, TEXT).size.width + 70f
            drawRoundRect(Color(0xCCFFFFFF), Offset(800f - w / 2, 22f), Size(w, 66f), CornerRadius(33f))
            label(caption, Offset(800f, 55f), 38, TEXT)
        }
        val delay = when { (touch?.mistakes ?: 0) >= 2 -> 1.5f; hinted -> hintAfter; else -> min(hintAfter, 3f) }
        if (idle > delay) wish?.let { drawHand(it, idle - delay) }
        if (cover > 0f) iris(1f - cover)
    }

    private fun DrawScope.drawHand(hint: Hint, t: Float) {
        val hand = R.drawable.i_hand
        when (hint) {
            is Hint.Tap -> {
                val press = 0.5f + 0.5f * sin(t * 6f)
                drawCircle(Color.White, 60f + 50f * press, hint.at, alpha = 0.5f * (1f - press))
                sprite(hand, hint.at + Offset(26f, 30f + 26f * (1f - press)), 160f, HAND_TIP, -12f, alpha = min(1f, t * 3f))
            }
            is Hint.Drag -> {
                val p = t.mod(2.6f) / 2.6f
                val at = lerp(hint.from, hint.to, smooth(((p - 0.15f) / 0.55f).coerceIn(0f, 1f)))
                val a = min(p / 0.12f, (1f - p) / 0.15f).coerceIn(0f, 1f)
                if (hint.image != 0) sprite(hint.image, at, hint.width, alpha = 0.5f * a)
                sprite(hand, at + Offset(18f, 14f), 160f, HAND_TIP, -12f, alpha = a)
            }
            is Hint.Trace -> {
                val p = (t.mod(3f) / 3f) * (hint.points.size - 1)
                val i = p.toInt().coerceAtMost(hint.points.size - 2)
                sprite(hand, lerp(hint.points[i], hint.points[i + 1], p - i) + Offset(18f, 14f), 160f, HAND_TIP, -12f, alpha = min(1f, min(t.mod(3f), 3f - t.mod(3f)) * 4f))
            }
        }
    }

    protected companion object {
        val HAND_TIP = Offset(0.42f, 0.06f)
        val TEXT = Color(0xFF6B4A7E)
        val BUBBLE_EDGE = Color(0xFFCBB9E6)
    }
}

/** Closes the stage like the shutter of an old cartoon; [open] 1 shows everything. */
fun DrawScope.iris(open: Float, center: Offset = Stage.CENTER, color: Color = Color(0xFFFFB84D)) {
    if (open >= 1f) return
    val path = Path().apply {
        fillType = PathFillType.EvenOdd
        addRect(Rect(-1200f, -1200f, 2800f, 2200f))
        if (open > 0.001f) addOval(Rect(center, 1500f * open))
    }
    drawPath(path, color)
}

fun lerp(a: Offset, b: Offset, t: Float) = a + (b - a) * t
fun smooth(t: Float) = t * t * (3f - 2f * t)
fun overshoot(t: Float): Float { val u = t - 1f; return 1f + 2.7f * u * u * u + 1.7f * u * u }
