package com.mantra.rhythm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Against golden/player.json: what site/rhythm.js itself did (RHYTHM_FEATURES/tools/web_golden.mjs). */
class PlayerTest {
    private val golden = JSONObject(javaClass.getResource("/player.json")!!.readText())
    private val mark = mapOf('D' to .1f, 'T' to .2f, 'P' to .3f, 'K' to .4f, '-' to .5f)      // one sample long, each its own height
    private val clicks = mark.mapValues { floatArrayOf(it.value) }

    private fun heard(p: Player, seconds: Double, block: Int = 480): List<Pair<Long, Char>> {
        val out = FloatArray(block); val got = ArrayList<Pair<Long, Char>>(); var at = 0L
        while (at < seconds * 48000) {
            assertTrue(p.render(out))
            out.forEachIndexed { i, x -> if (x != 0f) got += (at + i) to mark.entries.minBy { abs(it.value * Player.MIX - x) }.key }
            at += block
        }
        return got
    }

    @Test fun playsWhatTheWebPlays() {
        val cases = golden.getJSONArray("cases"); assertTrue(cases.length() >= 6)
        for (c in 0 until cases.length()) {
            val case = cases.getJSONObject(c); val times = case.getJSONArray("times"); val name = case.getString("cells") + " " + case.getInt("lower")
            val p = Player(clicks); p.set(case.getString("cells"), case.getInt("lower")); p.play()
            val got = heard(p, 6.2).take(times.length())
            assertEquals(name, case.getString("strokes"), got.map { it.second }.joinToString(""))
            got.forEachIndexed { i, (at, _) -> assertEquals("$name beat ${i + 1}", times.getDouble(i) * 48000, (at - p.lead).toDouble(), 1.0) }
        }
    }

    @Test fun theLevelIsTheWebs() = assertEquals(golden.getDouble("mix"), Player.MIX.toDouble(), 1e-6)

    @Test fun theSizeOfTheBlockChangesNothing() {
        fun run(block: Int) = Player(clicks).let { it.play(); heard(it, 5.0, block).filter { b -> b.first < 230000 } }
        assertEquals(run(480), run(331))
    }

    @Test fun stopDampsAndPlayBeginsAtTheFirstBeat() {
        val p = Player(mark.mapValues { FloatArray(48000) { .5f } }); val out = FloatArray(480)
        p.play(); repeat(60) { p.render(out) }; p.stop()
        var n = 0; while (p.render(out)) n++
        assertTrue("a hand, about 0.11 s: $n blocks", n in 8..13)
        assertFalse(p.render(out)); assertTrue(out.all { it == 0f })
        p.play(); var at = 0; while (true) { p.render(out); val i = out.indexOfFirst { it != 0f }; if (i >= 0) { at += i; break }; at += 480 }
        assertEquals(p.lead.toInt(), at)
    }

    @Test fun theLitBeatIsTheSoundingOne() {
        val p = Player(clicks); p.play()
        assertEquals(0, p.beatAt(0)); assertEquals(1, p.beatAt(p.lead)); assertEquals(1, p.beatAt(p.lead + 22499)); assertEquals(2, p.beatAt(p.lead + 22500)); assertEquals(1, p.beatAt(p.lead + 8 * 22500))
    }
}
