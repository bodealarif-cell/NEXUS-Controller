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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.protocol.Protocol
import kotlin.math.hypot

/**
 * The silhouette of the pad, in fractions of the real size, optionally shrunk toward its centre.
 * Drawing it at a few scales gives the shell its bevel and the engraved seam lines.
 */
private fun bodyPath(w: Float, h: Float, scale: Float = 1f): Path {
    fun x(f: Float) = w * (0.5f + (f - 0.5f) * scale)
    fun y(f: Float) = h * (0.5f + (f - 0.5f) * scale)
    return Path().apply {
        moveTo(x(0.060f), y(0.055f))
        cubicTo(x(0.230f), y(0.045f), x(0.390f), y(0.120f), x(0.500f), y(0.132f))
        cubicTo(x(0.610f), y(0.120f), x(0.770f), y(0.045f), x(0.940f), y(0.055f))
        cubicTo(x(0.978f), y(0.075f), x(0.998f), y(0.180f), x(0.995f), y(0.300f))
        cubicTo(x(0.992f), y(0.460f), x(0.998f), y(0.610f), x(0.985f), y(0.720f))
        cubicTo(x(0.975f), y(0.880f), x(0.955f), y(0.990f), x(0.900f), y(1.030f))
        cubicTo(x(0.855f), y(1.045f), x(0.800f), y(0.995f), x(0.762f), y(0.955f))
        cubicTo(x(0.700f), y(0.925f), x(0.610f), y(0.900f), x(0.500f), y(0.895f))
        cubicTo(x(0.390f), y(0.900f), x(0.300f), y(0.925f), x(0.238f), y(0.955f))
        cubicTo(x(0.200f), y(0.995f), x(0.145f), y(1.045f), x(0.100f), y(1.030f))
        cubicTo(x(0.045f), y(0.990f), x(0.025f), y(0.880f), x(0.015f), y(0.720f))
        cubicTo(x(0.002f), y(0.610f), x(0.008f), y(0.460f), x(0.005f), y(0.300f))
        cubicTo(x(0.002f), y(0.180f), x(0.022f), y(0.075f), x(0.060f), y(0.055f))
        close()
    }
}

/** Soft glow along a path: a few widening strokes at falling opacity, which reads as bloom. */
private fun DrawScope.glowStroke(path: Path, color: Color, base: Float, steps: Int = 3) {
    for (i in steps downTo 1) {
        drawPath(
            path,
            color.copy(alpha = 0.06f + 0.05f * (steps - i)),
            style = Stroke(width = base * (i * 3f), join = StrokeJoin.Round)
        )
    }
    drawPath(path, color.copy(alpha = 0.85f), style = Stroke(width = base, join = StrokeJoin.Round))
}

/**
 * The controller shell: two grips running off the bottom of the screen, shoulders at the top
 * corners, a dipped bridge in the middle, a raised inner face and glowing seams.
 */
@Composable
fun ControllerBody(palette: PadPalette, alpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.alpha(alpha)) {
        val w = size.width
        val h = size.height
        val shell = bodyPath(w, h)
        drawPath(
            shell,
            brush = Brush.verticalGradient(listOf(palette.bodyRim, palette.bodyBottom), startY = 0f, endY = h)
        )
        val face = bodyPath(w, h, 0.985f)
        drawPath(
            face,
            brush = Brush.verticalGradient(listOf(palette.bodyTop, palette.bodyBottom), startY = 0f, endY = h)
        )
        // Light falls from the top left, so the top edge catches it and the bottom edge does not.
        drawPath(
            face,
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.07f), Color.Transparent),
                startY = 0f, endY = h * 0.40f
            )
        )
        glowStroke(bodyPath(w, h, 0.945f), palette.seam, h * 0.0035f)
        drawPath(
            bodyPath(w, h, 0.900f),
            palette.seam.copy(alpha = 0.18f),
            style = Stroke(width = h * 0.002f, join = StrokeJoin.Round)
        )
        drawPath(shell, palette.bodyRim.copy(alpha = 0.55f), style = Stroke(width = h * 0.004f))
    }
}

/** Analog stick: recessed well with an inner shadow, dead-zone ring, and a knob that follows the finger. */
@Composable
fun StickCap(
    diameter: Dp,
    modifier: Modifier = Modifier,
    palette: PadPalette,
    deadzone: Float,
    alpha: Float,
    haptic: () -> Unit,
    onMove: (Float, Float) -> Unit
) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onMove)
    val hp by rememberUpdatedState(haptic)
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(120), label = "stickGlow")
    Box(
        modifier.size(diameter).alpha(alpha).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                hp(); active = true
                val r = size.width / 2f
                fun update(p: Offset) {
                    val d = Offset((p.x - r) / r, (p.y - r) / r)
                    val m = hypot(d.x, d.y)
                    val n = if (m > 1f) Offset(d.x / m, d.y / m) else d
                    knob = n; cb(n.x, -n.y)
                }
                update(down.position)
                try {
                    do {
                        val e = awaitPointerEvent()
                        val ch = e.changes.firstOrNull { it.id == down.id }
                        if (ch != null && ch.pressed) { update(ch.position); ch.consume() }
                    } while (e.changes.any { it.id == down.id && it.pressed })
                } finally { active = false; knob = Offset.Zero; cb(0f, 0f) }
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(listOf(palette.wellRim, palette.well), center = c, radius = r),
                radius = r, center = c
            )
            drawCircle(palette.well, radius = r * 0.90f, center = c)
            // Inner shadow: the well's upper rim falls into shadow, which is what makes it read as a hole.
            for (i in 1..3) {
                val inset = r * 0.90f - r * 0.05f * i
                drawArc(
                    Color.Black.copy(alpha = 0.16f),
                    195f, 150f, false,
                    topLeft = Offset(c.x - inset, c.y - inset),
                    size = Size(inset * 2, inset * 2),
                    style = Stroke(width = r * 0.05f)
                )
            }
            if (glow > 0f) {
                drawCircle(
                    palette.accentGlow.copy(alpha = 0.45f * glow),
                    radius = r * 0.96f, center = c,
                    style = Stroke(width = r * 0.07f)
                )
            }
            drawCircle(palette.wellRim, radius = r * 0.92f, center = c, style = Stroke(width = r * 0.04f))
            drawCircle(
                palette.knobRim.copy(alpha = 0.28f),
                radius = r * deadzone.coerceIn(0.02f, 0.55f), center = c,
                style = Stroke(width = r * 0.018f)
            )
            val kr = r * 0.46f
            val kc = Offset(c.x + knob.x * r * 0.46f, c.y + knob.y * r * 0.46f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(palette.knobHi, palette.knob),
                    center = Offset(kc.x - kr * 0.35f, kc.y - kr * 0.45f),
                    radius = kr * 1.9f
                ),
                radius = kr, center = kc
            )
            drawCircle(palette.knobRim, radius = kr, center = kc, style = Stroke(width = r * 0.032f))
            // Specular highlight on the knob's shoulder.
            drawCircle(
                Color.White.copy(alpha = 0.16f),
                radius = kr * 0.30f,
                center = Offset(kc.x - kr * 0.34f, kc.y - kr * 0.40f)
            )
            if (knob != Offset.Zero) {
                drawLine(
                    palette.accent,
                    Offset(kc.x, kc.y - kr * 0.60f), Offset(kc.x, kc.y - kr * 0.22f),
                    strokeWidth = r * 0.030f, cap = StrokeCap.Round
                )
            }
        }
    }
}

/** Face button: domed cap with a letter or a PlayStation symbol, sinking when pressed. */
@Composable
fun FaceCap(
    diameter: Dp,
    modifier: Modifier = Modifier,
    fill: Color,
    glyphColor: Color,
    symbol: FaceSymbol,
    letter: String,
    palette: PadPalette,
    alpha: Float,
    haptic: () -> Unit,
    onChange: (Boolean) -> Unit
) {
    var down by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onChange)
    val hp by rememberUpdatedState(haptic)
    val scale by animateFloatAsState(if (down) 0.90f else 1f, tween(70), label = "faceScale")
    Box(
        modifier.size(diameter).alpha(alpha).graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    down = true; hp(); cb(true)
                    try {
                        do { val e = awaitPointerEvent() } while (e.changes.any { it.pressed })
                    } finally { down = false; cb(false) }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            val face = if (down) fill.copy(alpha = 0.82f) else fill
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(face.copy(alpha = 0.98f), face.copy(alpha = 0.72f)),
                    center = Offset(c.x - r * 0.30f, c.y - r * 0.42f),
                    radius = r * 1.8f
                ),
                radius = r, center = c
            )
            if (down) {
                drawCircle(
                    palette.accentGlow.copy(alpha = 0.5f),
                    radius = r * 0.98f, center = c, style = Stroke(width = r * 0.08f)
                )
            }
            drawCircle(palette.capRim.copy(alpha = 0.75f), radius = r * 0.97f, center = c, style = Stroke(width = r * 0.05f))
            drawCircle(Color.Black.copy(alpha = 0.30f), radius = r * 0.995f, center = c, style = Stroke(width = r * 0.04f))
            // Specular smudge: the dome catching the light.
            drawCircle(
                Color.White.copy(alpha = 0.20f),
                radius = r * 0.34f,
                center = Offset(c.x - r * 0.28f, c.y - r * 0.40f)
            )
        }
        if (symbol == FaceSymbol.LETTER) {
            Text(
                letter,
                color = glyphColor,
                fontWeight = FontWeight.Black,
                fontSize = (diameter.value * 0.40f).coerceIn(9f, 26f).sp
            )
        } else {
            Canvas(Modifier.size(diameter * 0.52f)) { drawFaceSymbol(symbol, glyphColor) }
        }
    }
}

/** D-pad as a real cross: one rounded plus shape, arms light up as they engage. */
@Composable
fun DpadCap(
    diameter: Dp,
    modifier: Modifier = Modifier,
    palette: PadPalette,
    alpha: Float,
    haptic: () -> Unit,
    onChange: (Int) -> Unit
) {
    var bits by remember { mutableIntStateOf(0) }
    val cb by rememberUpdatedState(onChange)
    val hp by rememberUpdatedState(haptic)
    Box(
        modifier.size(diameter).alpha(alpha).pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val r = size.width / 2f
                fun update(p: Offset) {
                    val dx = p.x - r; val dy = p.y - r; val m = hypot(dx, dy)
                    var b = 0
                    if (m > r * 0.16f) {
                        val ux = dx / m; val uy = dy / m
                        if (ux > 0.38f) b = b or Protocol.DPAD_RIGHT
                        if (ux < -0.38f) b = b or Protocol.DPAD_LEFT
                        if (uy > 0.38f) b = b or Protocol.DPAD_DOWN
                        if (uy < -0.38f) b = b or Protocol.DPAD_UP
                    }
                    if (b != bits) { if (b != 0) hp(); bits = b; cb(b) }
                }
                update(down.position)
                try {
                    do {
                        val e = awaitPointerEvent()
                        val ch = e.changes.firstOrNull { it.id == down.id }
                        if (ch != null && ch.pressed) { update(ch.position); ch.consume() }
                    } while (e.changes.any { it.id == down.id && it.pressed })
                } finally { bits = 0; cb(0) }
            }
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val cx = size.width / 2f
            val cy = size.height / 2f
            val t = s * 0.36f
            val corner = CornerRadius(t * 0.30f, t * 0.30f)
            val brush = Brush.verticalGradient(
                listOf(palette.capTop, palette.capBottom),
                startY = cy - s / 2f, endY = cy + s / 2f
            )
            drawRoundRect(brush, Offset(cx - t / 2f, cy - s / 2f), Size(t, s), corner)
            drawRoundRect(brush, Offset(cx - s / 2f, cy - t / 2f), Size(s, t), corner)
            fun arm(on: Boolean, topLeft: Offset, sz: Size) {
                if (on) drawRoundRect(palette.accent.copy(alpha = 0.85f), topLeft, sz, corner)
            }
            arm(bits and Protocol.DPAD_UP != 0, Offset(cx - t / 2f, cy - s / 2f), Size(t, s / 2f - t * 0.1f))
            arm(bits and Protocol.DPAD_DOWN != 0, Offset(cx - t / 2f, cy + t * 0.1f), Size(t, s / 2f - t * 0.1f))
            arm(bits and Protocol.DPAD_LEFT != 0, Offset(cx - s / 2f, cy - t / 2f), Size(s / 2f - t * 0.1f, t))
            arm(bits and Protocol.DPAD_RIGHT != 0, Offset(cx + t * 0.1f, cy - t / 2f), Size(s / 2f - t * 0.1f, t))
            drawRoundRect(palette.capRim, Offset(cx - t / 2f, cy - s / 2f), Size(t, s), corner, style = Stroke(width = s * 0.012f))
            drawRoundRect(palette.capRim, Offset(cx - s / 2f, cy - t / 2f), Size(s, t), corner, style = Stroke(width = s * 0.012f))
            drawCircle(palette.well.copy(alpha = 0.55f), radius = t * 0.30f, center = Offset(cx, cy))
            drawCircle(palette.capRim, radius = t * 0.30f, center = Offset(cx, cy), style = Stroke(width = s * 0.012f))
        }
    }
}

/** Analog trigger: a shoulder plate whose travel fills as the finger slides down it. */
@Composable
fun TriggerCap(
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
    val scale by animateFloatAsState(if (down) 0.97f else 1f, tween(70), label = "triggerScale")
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
            val cr = CornerRadius(size.height * 0.34f, size.height * 0.34f)
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(palette.shoulder, palette.bodyBottom),
                    startY = 0f, endY = size.height
                ),
                Offset.Zero, size, cr
            )
            if (value > 0f) {
                drawRoundRect(
                    palette.shoulderFill.copy(alpha = 0.55f),
                    Offset(0f, 0f), Size(size.width, size.height * value), cr
                )
            }
            drawRoundRect(
                if (down) palette.accent else palette.shoulderRim,
                Offset.Zero, size, cr, style = Stroke(width = size.height * 0.07f)
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.08f),
                Offset(0f, 0f), Size(size.width, size.height * 0.4f), cr
            )
        }
        Text(
            label,
            color = if (value > 0.05f) Color(0xFF07101A) else palette.label,
            fontWeight = FontWeight.Black,
            fontSize = (width.value * 0.12f).coerceIn(8f, 12f).sp
        )
    }
}

/** Momentary shoulder / system plate. */
@Composable
fun PlateCap(
    modifier: Modifier = Modifier,
    width: Dp,
    height: Dp,
    label: String,
    palette: PadPalette,
    alpha: Float,
    haptic: () -> Unit,
    onChange: (Boolean) -> Unit
) {
    var down by remember { mutableStateOf(false) }
    val cb by rememberUpdatedState(onChange)
    val hp by rememberUpdatedState(haptic)
    val scale by animateFloatAsState(if (down) 0.95f else 1f, tween(70), label = "plateScale")
    Box(
        modifier.size(width, height).alpha(alpha).graphicsLayer { scaleX = scale; scaleY = scale }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    down = true; hp(); cb(true)
                    try {
                        do { val e = awaitPointerEvent() } while (e.changes.any { it.pressed })
                    } finally { down = false; cb(false) }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cr = CornerRadius(size.height * 0.34f, size.height * 0.34f)
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(palette.shoulder, palette.bodyBottom),
                    startY = 0f, endY = size.height
                ),
                Offset.Zero, size, cr
            )
            if (down) drawRoundRect(palette.shoulderFill.copy(alpha = 0.75f), Offset.Zero, size, cr)
            drawRoundRect(
                if (down) palette.accent else palette.shoulderRim,
                Offset.Zero, size, cr, style = Stroke(width = size.height * 0.07f)
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.07f),
                Offset.Zero, Size(size.width, size.height * 0.42f), cr
            )
        }
        Text(
            label,
            color = if (down) Color(0xFF07101A) else palette.label,
            fontWeight = FontWeight.Black,
            fontSize = (width.value * 0.15f).coerceIn(8f, 11f).sp
        )
    }
}

/** The PlayStation geometric symbols, drawn as strokes so they stay crisp at any size. */
private fun DrawScope.drawFaceSymbol(symbol: FaceSymbol, color: Color) {
    val w = size.width
    val h = size.height
    val stroke = w * 0.13f
    when (symbol) {
        FaceSymbol.TRIANGLE -> {
            val p = Path().apply {
                moveTo(w * 0.50f, h * 0.06f)
                lineTo(w * 0.96f, h * 0.90f)
                lineTo(w * 0.04f, h * 0.90f)
                close()
            }
            drawPath(p, color, style = Stroke(width = stroke, join = StrokeJoin.Round))
        }
        FaceSymbol.CIRCLE -> drawCircle(
            color, radius = w * 0.42f, center = Offset(w / 2f, h / 2f),
            style = Stroke(width = stroke)
        )
        FaceSymbol.CROSS -> {
            drawLine(color, Offset(w * 0.12f, h * 0.12f), Offset(w * 0.88f, h * 0.88f), stroke, StrokeCap.Round)
            drawLine(color, Offset(w * 0.88f, h * 0.12f), Offset(w * 0.12f, h * 0.88f), stroke, StrokeCap.Round)
        }
        FaceSymbol.SQUARE -> drawRect(
            color, topLeft = Offset(w * 0.12f, h * 0.12f),
            size = Size(w * 0.76f, h * 0.76f), style = Stroke(width = stroke)
        )
        FaceSymbol.LETTER -> Unit
    }
}
