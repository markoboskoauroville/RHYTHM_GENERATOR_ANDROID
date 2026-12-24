package com.mantra.rhythm

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** The glass lamps of the web transport (site/machine.css, .om-lamp), the same colours. */
enum class Act(val word: String, val sign: Color, val dark: List<Color>, val light: List<Color>) {
    PLAY("Play", Color(0xFF7FD3A3), listOf(Color(0xFF51705C), Color(0xFF1C3325), Color(0xFF0D1A12)), listOf(Color(0xFFE6FFEF), Color(0xFF33D17A), Color(0xFF128A49))),
    STOP("Stop", Color(0xFFEE8573), listOf(Color(0xFF79504B), Color(0xFF40160F), Color(0xFF1C0906)), listOf(Color(0xFFFFF0EA), Color(0xFFFF4B36), Color(0xFFA01409))),
}

@Composable
fun Lamp(act: Act, on: Boolean, press: () -> Unit) {
    val touch = remember { MutableInteractionSource() }
    Canvas(Modifier.size(84.dp).semantics { contentDescription = act.word; selected = on }.clickable(touch, null, role = Role.Button, onClick = press)) {
        val l = size.minDimension; val c = center; val r = l / 2
        if (on) drawCircle(Brush.radialGradient(listOf(act.light[1].copy(alpha = .6f), Color.Transparent), c, r * 1.5f), r * 1.5f)
        drawCircle(Brush.verticalGradient(listOf(Color(0xFFE4DFD2), Color(0xFF77736A))), r)
        val (a, b, d) = if (on) act.light else act.dark
        drawCircle(Brush.radialGradient(0f to a, (if (on) .45f else .6f) to b, 1f to d, center = Offset(l * .42f, l * .34f), radius = l * .55f), l * .38f)
        val ink = if (on) Color(0xFF1D1206) else act.sign
        when (act) {
            Act.PLAY -> drawPath(Path().apply { val w = l * .28f; val h = l * .32f; val x = c.x - w * .38f; moveTo(x, c.y - h / 2); lineTo(x + w, c.y); lineTo(x, c.y + h / 2); close() }, ink)
            Act.STOP -> drawRect(ink, Offset(c.x - l * .135f, c.y - l * .135f), Size(l * .27f, l * .27f))
        }
        drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = .5f), Color.Transparent), Offset(l * .44f, l * .28f), l * .2f), Offset(l * .25f, l * .17f), Size(l * .38f, l * .22f))
    }
}
