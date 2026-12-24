package com.mantra.rhythm

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * THE PLAYER, the web's site/rhythm.js in Kotlin: no Android here, so the tests read it as it is.
 * THE COMMON PULSE: beat k is at start + k x 60 / 32 / speed; speed is the lower number of 8/4.
 * It makes the sound itself, sample by sample: a beat is placed by counting samples, never by a timer.
 * render() belongs to the sound thread; play() and stop() may come from any other.
 */
class Player(private val bank: Map<Char, FloatArray>, private val rate: Int = 48000) {
    private class Voice(val sound: FloatArray, var at: Int)

    @Volatile var cells: String = "D--T--T-"          // D P T K or - (a ghost note) for every beat
        private set
    @Volatile var speed: Int = 4
        private set
    @Volatile private var wanted = false

    private var running = false
    private var frame = 0L                            // samples since PLAY; the first beat is at LEAD
    private var k = 0L                                // the next beat to lay
    private var damp = 1f
    private val voices = ArrayList<Voice>()
    private val fall = exp(-1.0 / (0.012 * rate)).toFloat()      // STOP: the ringing skin is damped by a hand, not cut

    val lead = (0.08 * rate).toLong()
    private fun step() = 60.0 / 32 / speed * rate
    private fun beatFrame(k: Long) = lead + (k * step()).roundToLong()

    fun set(cells: String, speed: Int) {              // before PLAY; a change while it plays is slice 3
        require(cells.isNotEmpty() && cells.all { it in "DPTK-" } && speed in SPEEDS)
        check(!wanted) { "stop first" }
        this.cells = cells; this.speed = speed
    }

    val playing get() = wanted
    fun play() { wanted = true }
    fun stop() { wanted = false }

    /** The beat that sounds at this sample since PLAY, 1 for the first, 0 before it. */
    fun beatAt(at: Long): Int = if (at < lead) 0 else (floor((at - lead + 0.5) / step()).toLong() % cells.length).toInt() + 1

    /** Fills the block; false when all is silent after a STOP, and the next PLAY begins at the first beat. */
    fun render(out: FloatArray): Boolean {
        out.fill(0f)
        if (wanted && !running) { running = true; frame = 0; k = 0; damp = 1f; voices.clear() }
        if (!running) return false
        val end = frame + out.size
        while (wanted && beatFrame(k) < end) {
            voices += Voice(bank.getValue(cells[(k % cells.length).toInt()]), (frame - beatFrame(k)).toInt()); k++
        }
        for (v in voices) {
            val from = maxOf(0, -v.at); var s = maxOf(0, v.at)
            for (i in from until out.size) { if (s >= v.sound.size) break; out[i] += v.sound[s++] * MIX }
            v.at += out.size
        }
        voices.removeAll { it.at >= it.sound.size }
        if (!wanted) for (i in out.indices) { damp *= fall; out[i] *= damp }
        for (i in out.indices) out[i] = out[i].coerceIn(-1f, 1f)
        frame = end
        if (!wanted && damp < 1e-4f) running = false
        return running
    }

    companion object {
        const val MIX = 0.7f                          // voices/voices.js, the headroom; the test compares it
        val SPEEDS = listOf(1, 2, 4, 8)

        /** 48 kHz, 16 bit, mono: the samples as the web has them. */
        fun wav(bytes: ByteArray): FloatArray {
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN); var at = 12
            while (at + 8 <= bytes.size) {
                val id = String(bytes, at, 4, Charsets.ISO_8859_1); val size = b.getInt(at + 4); val d = at + 8
                if (id == "fmt ") require(b.getShort(d + 2).toInt() == 1 && b.getInt(d + 4) == 48000 && b.getShort(d + 14).toInt() == 16) { "not 48 kHz 16 bit mono" }
                if (id == "data") return FloatArray(minOf(size, bytes.size - d) / 2) { b.getShort(d + 2 * it) / 32768f }
                at = d + size + (size and 1)
            }
            error("no sound in the file")
        }
    }
}
