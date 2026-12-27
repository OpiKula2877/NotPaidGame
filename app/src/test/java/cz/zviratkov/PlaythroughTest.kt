package cz.zviratkov

import cz.zviratkov.core.Activity
import cz.zviratkov.core.Game
import cz.zviratkov.core.Hint
import cz.zviratkov.core.MemoryStore
import cz.zviratkov.core.Progress
import cz.zviratkov.core.Robot
import cz.zviratkov.core.Silence
import cz.zviratkov.core.Species
import cz.zviratkov.core.Zone
import org.junit.Assert.fail
import org.junit.Test
import kotlin.random.Random

/** Plays every activity on every level to its end by doing what the helping hand shows. */
class PlaythroughTest {
    private fun play(a: Activity, level: Int, seed: Int): String? {
        val progress = Progress(MemoryStore()).apply { hero = Species.HEROES[seed % 8] }
        val scene = a.scene(Game(Silence, progress, Random(seed)), level)
        val robot = Robot()
        val name = "$a level $level seed $seed"
        try {
            scene.start()
            var t = 0f
            var stuck = 0f
            while (!scene.finished) {
                scene.update(DT)
                robot.update(scene, DT)
                t += DT
                stuck = if (scene.touch != null && scene.wish == null) stuck + DT else 0f
                when (val h = scene.wish) {
                    is Hint.Tap -> if (!onStage(h.at.x, h.at.y)) return "$name: tap hint outside the stage at ${h.at}"
                    is Hint.Drag -> if (!onStage(h.from.x, h.from.y) || !onStage(h.to.x, h.to.y)) return "$name: drag hint outside the stage $h"
                    else -> Unit
                }
                if (stuck > 6f) return "$name: no hint for 6 s at ${t}s, caption '${scene.caption}'"
                if (t > 400f) return "$name: not finished in 400 s, caption '${scene.caption}', wish ${scene.wish}"
            }
            println("%-34s %5.0f s %4d gestures".format(name, t, robot.gestures))
        } catch (e: Throwable) {
            return "$name: $e at ${e.stackTrace.firstOrNull { it.className.startsWith("cz.") }}"
        }
        return null
    }

    private fun onStage(x: Float, y: Float) = x in 0f..1600f && y in 0f..1000f

    private fun zone(zone: Zone) {
        val games = Activity.of(zone).flatMap { a -> (0 until a.levels).flatMap { l -> (1..SEEDS).map { Triple(a, l, it * 7 + l) } } }
        val problems = games.parallelStream().map { (a, l, seed) -> play(a, l, seed) ?: "" }.toList().filter { it.isNotEmpty() }
        if (problems.isNotEmpty()) fail(problems.joinToString("\n", "\n"))
    }

    @Test fun kitchen() = zone(Zone.KITCHEN)
    @Test fun stories() = zone(Zone.STORIES)
    @Test fun play() = zone(Zone.PLAY)
    @Test fun create() = zone(Zone.CREATE)

    private companion object { const val DT = 1f / 30f; const val SEEDS = 4 }
}
