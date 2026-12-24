package com.mantra.rhythm

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The colours and the letter of the web app (site/machine.css, --om-...). */
object Om {
    val room = Color(0xFF100E0D)
    val plate = Brush.verticalGradient(listOf(Color(0xFF4D5D66), Color(0xFF3F4D55)))
    val ivory = Color(0xFFECE2C8)
    val ivory2 = Color(0xFFC3BDA9)
    val glass = Color(0xFF14110D)
    val lit = Color(0xFFF0C890)
    @OptIn(ExperimentalTextApi::class)      // the file holds every weight and opens at the thinnest: the web's 400 is asked for
    val face = FontFamily(Font(R.font.josefin_sans, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))))
}

@Composable
fun Word(text: String, size: Int, color: Color, modifier: Modifier = Modifier) =
    BasicText(text, modifier, TextStyle(color = color, fontSize = size.sp, fontFamily = Om.face, textAlign = TextAlign.Center, letterSpacing = 0.06.sp * size / 2))

class MainActivity : ComponentActivity() {
    private val sound by lazy { Sound(this) }
    private var playing by mutableStateOf(false)
    private var version by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        version = "v${AppUpdater.current(this)}"
        AppUpdater.listen(this) { version = it }
        setContent { Screen() }
        AppUpdater.checkAtStart(this)
    }

    override fun onResume() { super.onResume(); AppUpdater.resume(this) }
    override fun onPause() { AppUpdater.pause(); super.onPause() }
    override fun onStop() { set(false); super.onStop() }      // out of sight it is silent
    override fun onUserInteraction() { super.onUserInteraction(); AppUpdater.touched() }

    private fun set(on: Boolean) {
        playing = on
        if (on) sound.play() else sound.stop()
        val keep = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        if (on) window.addFlags(keep) else window.clearFlags(keep)
    }

    @Composable
    private fun Screen() {
        var beat by remember { mutableIntStateOf(0) }
        LaunchedEffect(playing) {
            while (playing) withFrameNanos { beat = sound.beat() }
            beat = 0
        }
        Box(Modifier.fillMaxSize().background(Om.room).windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Word("RHYTHM GENERATOR", 16, Om.ivory)
                    Word(version, 14, Om.ivory2, Modifier.clickable { AppUpdater.check(this@MainActivity, true) }.padding(12.dp))
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Om.plate).padding(24.dp), Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)) {
                    Lamp(Act.PLAY, playing) { set(true) }
                    Lamp(Act.STOP, !playing) { set(false) }
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Om.plate).padding(16.dp)) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Om.glass).padding(12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                        Word("Malfuf", 24, Om.lit)
                        Cells(sound.player.cells, beat)
                        Word("speed ${sound.player.cells.length}/${sound.player.speed}", 15, Om.ivory2)
                    }
                }
            }
        }
    }

    @Composable
    private fun Cells(cells: String, beat: Int) = Row(Modifier.fillMaxWidth()) {
        cells.forEachIndexed { i, stroke ->
            val on = i + 1 == beat
            Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(if (on) Om.lit else Color.Transparent).padding(vertical = 8.dp), Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
                Word("${i + 1}", 13, if (on) Om.glass else Om.ivory2)
                Word(if (stroke == '-') "·" else "$stroke", 24, if (on) Om.glass else Om.ivory)
            }
        }
    }
}
