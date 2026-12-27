package cz.zviratkov

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import cz.zviratkov.core.Activity
import cz.zviratkov.core.Art
import cz.zviratkov.core.Game
import cz.zviratkov.core.Progress
import cz.zviratkov.core.Robot
import cz.zviratkov.core.Screen
import cz.zviratkov.core.Store
import cz.zviratkov.core.TabletAudio
import cz.zviratkov.core.Zone
import cz.zviratkov.menu.GameHost

class MainActivity : ComponentActivity() {
    private lateinit var audio: TabletAudio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Art.resources = resources
        audio = TabletAudio(applicationContext)
        val progress = Progress(TabletStore(this))
        audio.volume = progress.volume
        audio.musicOn = progress.music
        val game = Game(audio, progress)
        val start = debugScreen() ?: if (progress.hero == null) Screen.Heroes else Screen.WorldMap
        val robot = if (BuildConfig.DEBUG && intent.getBooleanExtra("robot", false)) Robot(1100f, 0.5f) else null
        setContent { GameHost(remember { game }, audio, start, robot) }
    }

    /** Debug builds can open any screen: adb shell am start ... --es open PIZZA --ei level 2 */
    private fun debugScreen(): Screen? {
        val name = intent.getStringExtra("open")?.takeIf { BuildConfig.DEBUG } ?: return null
        Activity.entries.firstOrNull { it.name == name }?.let { return Screen.Play(it, intent.getIntExtra("level", 0)) }
        Activity.entries.firstOrNull { "LEVELS_${it.name}" == name }?.let { return Screen.Levels(it) }
        Zone.entries.firstOrNull { it.name == name }?.let { return Screen.Street(it) }
        return when (name) { "ALBUM" -> Screen.Album; "GIFT" -> Screen.Gift; "BREAK" -> Screen.Break; "HEROES" -> Screen.Heroes; else -> null }
    }

    override fun onResume() { super.onResume(); audio.resume() }
    override fun onPause() { super.onPause(); audio.pause() }
    override fun onDestroy() { super.onDestroy(); audio.release() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
}

private class TabletStore(context: Context) : Store {
    private val data = context.getSharedPreferences("progress", Context.MODE_PRIVATE)
    override fun get(key: String): String? = data.getString(key, null)
    override fun set(key: String, value: String) = data.edit { putString(key, value) }
    override fun clear() = data.edit { clear() }
}
