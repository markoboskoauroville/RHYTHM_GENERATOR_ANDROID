package com.mantra.rhythm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.AudioTimestamp
import android.os.Process
import kotlin.concurrent.thread

/** The phone's loudspeaker for the player: one thread that asks it for the next block, only while something sounds. */
class Sound(context: Context) {
    val player = Player(FILES.mapValues { (_, f) -> context.assets.open("drum/$f.wav").use { Player.wav(it.readBytes()) } })
    @Volatile private var track: AudioTrack? = null
    private val stamp = AudioTimestamp()
    private val lock = Any()
    private var working = false

    fun play() {
        synchronized(lock) {
            player.play()
            if (!working) { working = true; thread(name = "rhythm") { run() } }
        }
    }

    fun stop() = player.stop()

    private fun run() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val block = FloatArray(BLOCK)
        while (true) {                                 // PLAY pressed again while the last ring fades: a new track, a new start
            if (!player.render(block)) synchronized(lock) { if (!player.playing) { working = false; return } }
            if (!player.playing) continue
            val t = open(); track = t
            try {
                t.play()
                do { if (t.write(block, 0, BLOCK, AudioTrack.WRITE_BLOCKING) < 0) { player.stop(); break } } while (player.render(block))
                t.stop()                               // what is written is still played
            } finally { track = null; t.release() }
        }
    }

    private fun open(): AudioTrack {
        val format = AudioFormat.Builder().setSampleRate(RATE).setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
        val least = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT)
        return AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(format).setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setBufferSizeInBytes(maxOf(2 * least, 4 * BLOCK * 4)).build()
    }

    /** The beat that is HEARD now, 0 when none: from the loudspeaker's own clock, not from what was laid ahead. */
    fun beat(): Int {
        val t = track ?: return 0
        return runCatching {
            if (t.getTimestamp(stamp)) player.beatAt(stamp.framePosition + (System.nanoTime() - stamp.nanoTime) * RATE / 1_000_000_000L)
            else player.beatAt(t.playbackHeadPosition.toLong())
        }.getOrDefault(0)
    }

    companion object {
        const val RATE = 48000
        const val BLOCK = 480
        val FILES = mapOf('D' to "D", 'T' to "T", 'K' to "k", 'P' to "P", '-' to "touch")
    }
}
