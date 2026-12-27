package cz.zviratkov.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import java.io.IOException
import cz.zviratkov.R

enum class Sound(val res: Int) {
    GRAB(R.raw.grab), TAP(R.raw.tap), BOING(R.raw.boing), CHOMP(R.raw.chomp), YUMMY(R.raw.yummy), GOOD(R.raw.good),
    GIGGLE(R.raw.giggle), POP(R.raw.pop), SPLASH(R.raw.splash), SCRUB(R.raw.scrub), CHOP(R.raw.chop), WHOOSH(R.raw.whoosh),
    PUFF(R.raw.puff), ROCKET(R.raw.rocket), STAR(R.raw.star), MAGIC(R.raw.magic), UNWRAP(R.raw.unwrap), BEEP(R.raw.beep),
    DRUM(R.raw.drum), CYMBAL(R.raw.cymbal), TRAIN(R.raw.train), FIRE(R.raw.fire), CELEBRATE(R.raw.celebrate), FANFARE(R.raw.fanfare),
    XYLO_0(R.raw.xylo_0), XYLO_1(R.raw.xylo_1), XYLO_2(R.raw.xylo_2), XYLO_3(R.raw.xylo_3),
    XYLO_4(R.raw.xylo_4), XYLO_5(R.raw.xylo_5), XYLO_6(R.raw.xylo_6), XYLO_7(R.raw.xylo_7),
    TRUMPET_0(R.raw.trumpet_0), TRUMPET_1(R.raw.trumpet_1), TRUMPET_2(R.raw.trumpet_2);

    companion object {
        val XYLO = listOf(XYLO_0, XYLO_1, XYLO_2, XYLO_3, XYLO_4, XYLO_5, XYLO_6, XYLO_7)
        val TRUMPET = listOf(TRUMPET_0, TRUMPET_1, TRUMPET_2)
    }
}

enum class Music(val res: Int) { MENU(R.raw.music_menu), PLAY(R.raw.music_play), CALM(R.raw.music_calm), NONE(0) }

/** Behind an interface so that whole scenes run in plain JVM tests. */
interface Audio {
    fun play(sound: Sound, rate: Float = 1f)
    fun music(music: Music)
}

object Silence : Audio {
    override fun play(sound: Sound, rate: Float) = Unit
    override fun music(music: Music) = Unit
}

class TabletAudio(private val context: Context) : Audio {
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val ids = Sound.entries.associateWith { pool.load(context, it.res, 1) }
    private var player: MediaPlayer? = null
    private var wanted = Music.NONE
    private var playing = Music.NONE
    private var awake = true

    /** 0..1, set in the parent corner. */
    var volume = 0.8f
        set(value) { field = value; player?.setVolume(musicVolume, musicVolume) }
    var musicOn = true
        set(value) { field = value; refresh() }
    private val musicVolume get() = volume * 0.28f

    override fun play(sound: Sound, rate: Float) {
        if (awake) pool.play(ids.getValue(sound), volume, volume, 1, 0, rate)
    }

    override fun music(music: Music) {
        wanted = music
        refresh()
    }

    fun pause() { awake = false; refresh() }
    fun resume() { awake = true; refresh() }

    private fun refresh() {
        val target = if (musicOn && awake) wanted else Music.NONE
        if (target == playing) return
        player?.release()
        player = null
        playing = target
        if (target == Music.NONE) return
        // Prepared in the background, so a new scene never waits for its music.
        val next = MediaPlayer()
        player = next
        try {
            context.resources.openRawResourceFd(target.res).use { next.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            next.isLooping = true
            next.setVolume(musicVolume, musicVolume)
            next.setOnPreparedListener { if (it === player) it.start() }
            next.setOnErrorListener { _, _, _ -> true } // a tablet that cannot play it stays quiet
            next.prepareAsync()
        } catch (e: IOException) {
            next.release()
            player = null
        }
    }

    fun release() {
        player?.release()
        player = null
        pool.release()
    }
}
