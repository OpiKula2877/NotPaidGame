package cz.zviratkov.menu

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.toSize
import cz.zviratkov.core.Activity
import cz.zviratkov.core.Captions
import cz.zviratkov.core.Game
import cz.zviratkov.core.Music
import cz.zviratkov.core.Robot
import cz.zviratkov.core.Scene
import cz.zviratkov.core.Screen
import cz.zviratkov.core.Sound
import cz.zviratkov.core.Stage
import cz.zviratkov.core.TabletAudio
import cz.zviratkov.core.iris
import cz.zviratkov.core.onStage
import kotlin.math.min

fun Screen.build(g: Game): Scene = when (this) {
    Screen.Heroes -> HeroesScene(g)
    Screen.WorldMap -> MapScene(g)
    is Screen.Street -> StreetScene(g, zone)
    is Screen.Levels -> LevelsScene(g, activity)
    is Screen.Play -> activity.scene(g, level)
    Screen.Album -> AlbumScene(g)
    Screen.Gift -> GiftScene(g)
    Screen.Break -> BreakScene(g)
}

/** Where the home button and the back gesture lead. */
fun Screen.parent(): Screen? = when (this) {
    Screen.WorldMap, Screen.Break -> null
    is Screen.Play -> if (activity.levels > 1) Screen.Levels(activity) else Screen.Street(activity.zone)
    is Screen.Levels -> Screen.Street(activity.zone)
    else -> Screen.WorldMap
}

/** Holds the current scene, the shutter between scenes and the rewards. */
class Show(private val g: Game, first: Screen, private val robot: Robot? = null) {
    var screen = first; private set
    var scene: Scene = first.build(g).also { it.start() }; private set
    var finale: Scene? = null; private set
    private var next: Screen? = null
    /** 1 is open, 0 closed. */
    var shutter = 0f; private set
    private var settle = 3
    private var played = 0f

    init {
        g.go = ::go
        g.audio.music(scene.music)
    }

    /** The scene that gets the fingers. */
    private val front get() = finale ?: scene
    val hasHome get() = finale == null && scene.homeButton && screen.parent() != null

    fun go(to: Screen) {
        if (next != null) return
        next = to
        g.audio.play(Sound.WHOOSH)
    }

    fun back(): Boolean { val p = screen.parent()?.takeIf { hasHome } ?: return false; go(p); return true }

    fun update(dt: Float) {
        played += dt
        if (next != null) {
            shutter -= dt / 0.4f
            if (shutter <= 0f) {
                shutter = 0f
                screen = rested(next!!)
                next = null
                finale = null
                scene = screen.build(g)
                scene.start()
                g.audio.music(scene.music)
                settle = 3
            }
        } else if (settle > 0) { settle--; return } // pictures are decoded behind the closed shutter
        else if (shutter < 1f) shutter = min(1f, shutter + dt / 0.4f)

        if (next == null) robot?.update(front, dt)
        scene.update(dt)
        finale?.update(dt)
        val s = screen
        if (scene.finished && finale == null && next == null && s is Screen.Play) {
            val reward = g.progress.finish(s.activity, s.level)
            scene.caption = ""
            finale = FinaleScene(g, s.activity, s.level, reward, scene.quiet).also { it.start() }
        }
    }

    /** After the time chosen by parents the animal goes to sleep, but never in the middle of a game. */
    private fun rested(to: Screen): Screen {
        val limit = g.progress.playMinutes * 60f
        if (screen == Screen.Break) { played = 0f; return to }
        return if (limit > 0f && played > limit && to != Screen.Gift) Screen.Break else to
    }

    fun down(at: Offset): Boolean {
        if (next != null || settle > 0) return true
        if (hasHome && (at - HOME).getDistance() < 82f) { back(); return true }
        return front.down(at)
    }
    fun move(at: Offset) = front.move(at)
    fun up(at: Offset) = front.up(at)

    fun DrawScope.render() = onStage {
        with(scene) { render() }
        if (hasHome) roundButton(HOME, 62f, Color(0xFF4DA3FF), Sign.HOME)
        finale?.let { with(it) { render() } }
        iris(shutter)
    }

    companion object { val HOME = Offset(85f, 85f) }
}

@Composable
fun GameHost(g: Game, audio: TabletAudio, first: Screen, robot: Robot? = null) {
    Captions.measurer = rememberTextMeasurer()
    val show = remember { Show(g, first, robot) }
    var parents by remember { mutableStateOf(false) }
    g.openParents = { parents = true }
    var frame by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) withFrameNanos { now ->
            val passed = if (frame == 0L) 0f else (now - frame) / 1e9f
            // The robot keeps real time even in a slow emulator, people get a smooth slowdown instead.
            val steps = if (robot == null) 1 else (passed * 30f).toInt().coerceIn(1, 20)
            if (!parents) repeat(steps) { show.update(min(passed / steps, 0.05f)) }
            frame = now
        }
    }
    BackHandler { if (parents) parents = false else show.back() }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    // One finger plays. Another one may take over only while the first holds nothing,
                    // so a resting palm neither blocks the game nor interrupts dragging.
                    var finger: PointerId? = null
                    var grips = false
                    while (true) {
                        for (change in awaitPointerEvent().changes) {
                            val at = Stage.toStage(change.position, size.toSize())
                            when {
                                change.changedToDownIgnoreConsumed() -> if (finger == null || !grips) {
                                    if (finger != null) show.up(at)
                                    finger = change.id
                                    grips = show.down(at)
                                }
                                change.id != finger -> Unit
                                change.changedToUpIgnoreConsumed() -> { show.up(at); finger = null }
                                change.pressed -> show.move(at)
                            }
                            change.consume()
                        }
                    }
                }
            }
        ) {
            frame // reading the frame redraws the scene
            show.run { render() }
        }
        if (parents) ParentCorner(g, audio) { parents = false }
    }
}
