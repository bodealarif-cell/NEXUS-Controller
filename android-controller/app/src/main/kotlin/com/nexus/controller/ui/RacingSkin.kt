package com.nexus.controller.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.protocol.RacingMath

/**
 * The backdrop for the racing screen: the same moulded shell language as the gamepad, with the
 * engraved seam and the bloom around it, but shaped for a cockpit layout instead of a pad.
 */
@Composable
fun CockpitPanel(palette: PadPalette, alpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.alpha(alpha)) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(h * 0.10f, h * 0.10f)
        drawRoundRect(
            Brush.verticalGradient(listOf(palette.bodyRim, palette.bodyBottom), startY = 0f, endY = h),
            Offset.Zero, size, cr
        )
        val inset = h * 0.014f
        drawRoundRect(
            Brush.verticalGradient(listOf(palette.bodyTop, palette.bodyBottom), startY = 0f, endY = h),
            Offset(inset, inset), Size(w - inset * 2, h - inset * 2),
            CornerRadius(h * 0.09f, h * 0.09f)
        )
        drawRoundRect(
            Color.White.copy(alpha = 0.06f),
            Offset(inset, inset), Size(w - inset * 2, h * 0.35f),
            CornerRadius(h * 0.09f, h * 0.09f)
        )
        // Seam + bloom, matching the gamepad shell.
        for (i in 3 downTo 1) {
            drawRoundRect(
                palette.seam.copy(alpha = 0.06f + 0.05f * (3 - i)),
                Offset(inset * 2.5f, inset * 2.5f),
                Size(w - inset * 5f, h - inset * 5f),
                CornerRadius(h * 0.08f, h * 0.08f),
                style = Stroke(width = h * 0.0035f * (i * 3f))
            )
        }
        drawRoundRect(
            palette.seam.copy(alpha = 0.8f),
            Offset(inset * 2.5f, inset * 2.5f),
            Size(w - inset * 5f, h - inset * 5f),
            CornerRadius(h * 0.08f, h * 0.08f),
            style = Stroke(width = h * 0.0035f)
        )
    }
}

/** Steering wheel: drag horizontally, springs back to centre when released. */
@Composable
fun RacingWheel(
    diameter: Dp,
    modifier: Modifier = Modifier,
    palette: PadPalette,
    returnSpeed: Float,
    alpha: Float,
    haptic: () -> Unit,
    onValue: (Float) -> Unit
) {
    var v by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onValue)
    val hp by rememberUpdatedState(haptic)
    val glow by animateFloatAsState(if (holding) 1f else 0f, tween(120), label = "wheelGlow")
    LaunchedEffect(holding, returnSpeed) {
        if (!holding) {
            var last = withFrameNanos { it }
            while (v != 0f) {
                val now = withFrameNanos { it }
                v = RacingMath.returnToCenter(v, returnSpeed, (now - last) / 1_000_000_000f); last = now
                cb(v)
            }
            cb(0f)
        }
    }
    Box(
        modifier.size(diameter).alpha(alpha).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                hp(); holding = true
                fun update(p: Offset) {
                    val n = ((p.x / size.width) * 2f - 1f).coerceIn(-1f, 1f); v = n; cb(n)
                }
                update(down.position)
                try {
                    do {
                        val e = awaitPointerEvent()
                        val ch = e.changes.firstOrNull { it.id == down.id }
                        if (ch != null && ch.pressed) { update(ch.position); ch.consume() }
                    } while (e.changes.any { it.id == down.id && it.pressed })
                } finally { holding = false }
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val d = size.minDimension * 0.96f
            val c = Offset(size.width / 2f, size.height / 2f)
            val rim = d / 2f
            // Rim: dark outer band with a lit inner edge, so it reads as a moulded wheel.
            drawCircle(
                Brush.verticalGradient(
                    listOf(palette.capTop, palette.bodyBottom),
                    startY = c.y - rim, endY = c.y + rim
                ),
                radius = rim, center = c
            )
            drawCircle(palette.capRim, radius = rim, center = c, style = Stroke(width = d * 0.018f))
            drawCircle(palette.knob, radius = rim * 0.84f, center = c)
            if (glow > 0f) {
                drawCircle(
                    palette.accentGlow.copy(alpha = 0.35f * glow),
                    radius = rim * 0.99f, center = c, style = Stroke(width = d * 0.03f)
                )
            }
            rotate(v * 110f, c) {
                // Spokes and hub.
                drawLine(palette.capRim, Offset(c.x - rim * 0.92f, c.y), Offset(c.x + rim * 0.92f, c.y), d * 0.05f, StrokeCap.Round)
                drawLine(palette.capRim, c, Offset(c.x, c.y + rim * 0.92f), d * 0.05f, StrokeCap.Round)
                drawCircle(palette.capTop, radius = d * 0.14f, center = c)
                drawCircle(palette.capRim, radius = d * 0.14f, center = c, style = Stroke(width = d * 0.014f))
                drawCircle(Color.White.copy(alpha = 0.14f), radius = d * 0.06f, center = Offset(c.x - d * 0.03f, c.y - d * 0.05f))
                // Top marker, the thing your eye follows while steering.
                drawLine(
                    palette.accent,
                    Offset(c.x, c.y - rim * 0.98f), Offset(c.x, c.y - rim * 0.72f),
                    d * 0.045f, StrokeCap.Round
                )
            }
        }
    }
}

/** Pedal: a tall plate whose travel fills from the bottom as the finger slides down. */
@Composable
fun PedalCap(
    modifier: Modifier = Modifier,
    width: Dp,
    height: Dp,
    label: String,
    palette: PadPalette,
    alpha: Float,
    haptic: () -> Unit,
    onValue: (Float) -> Unit
) {
    var value by remember { mutableFloatStateOf(0f) }
    var down by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onValue)
    val hp by rememberUpdatedState(haptic)
    val scale by animateFloatAsState(if (down) 0.97f else 1f, tween(70), label = "pedalScale")
    Box(
        modifier.size(width, height).alpha(alpha).graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val d = awaitFirstDown(requireUnconsumed = false)
                    down = true; hp()
                    fun update(p: Offset) {
                        val v = (p.y / size.height).coerceIn(0f, 1f)
                        value = v; cb(v)
                    }
                    update(d.position)
                    try {
                        do {
                            val e = awaitPointerEvent()
                            val ch = e.changes.firstOrNull { it.id == d.id }
                            if (ch != null && ch.pressed) { update(ch.position); ch.consume() }
                        } while (e.changes.any { it.id == d.id && it.pressed })
                    } finally { down = false; value = 0f; cb(0f) }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cr = CornerRadius(size.height * 0.22f, size.height * 0.22f)
            drawRoundRect(
                Brush.verticalGradient(listOf(palette.shoulder, palette.bodyBottom), startY = 0f, endY = size.height),
                Offset.Zero, size, cr
            )
            if (value > 0f) {
                val fillH = size.height * value
                drawRoundRect(
                    palette.shoulderFill.copy(alpha = 0.55f),
                    Offset(0f, size.height - fillH), Size(size.width, fillH), cr
                )
            }
            drawRoundRect(
                if (down) palette.accent else palette.shoulderRim,
                Offset.Zero, size, cr, style = Stroke(width = size.height * 0.02f)
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.07f),
                Offset.Zero, Size(size.width, size.height * 0.30f), cr
            )
            // Grip ribs, like a pedal face.
            repeat(5) { i ->
                val y = size.height * (0.30f + i * 0.12f)
                drawLine(
                    Color.White.copy(alpha = 0.05f),
                    Offset(size.width * 0.18f, y), Offset(size.width * 0.82f, y),
                    size.height * 0.012f, StrokeCap.Round
                )
            }
        }
        Text(
            label,
            color = if (value > 0.05f) Color(0xFF07101A) else palette.label,
            fontWeight = FontWeight.Black,
            fontSize = (width.value * 0.16f).coerceIn(9f, 13f).sp
        )
    }
}

/** Themed bar used for the tilt-steering readout. */
@Composable
fun TiltBar(progress: Float, palette: PadPalette, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val h = size.height
        val cr = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(palette.well, Offset.Zero, size, cr)
        val p = progress.coerceIn(0f, 1f)
        drawRoundRect(
            Brush.horizontalGradient(listOf(palette.accent.copy(alpha = 0.75f), palette.accentGlow)),
            Offset(0f, 0f), Size(size.width * p, h), cr
        )
        drawRoundRect(palette.capRim, Offset.Zero, size, cr, style = Stroke(width = h * 0.10f))
    }
}
