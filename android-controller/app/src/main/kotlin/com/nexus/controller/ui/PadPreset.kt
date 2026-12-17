package com.nexus.controller.ui

import androidx.compose.ui.graphics.Color
import com.nexus.core.PadStyle
import com.nexus.core.PadTheme
import com.nexus.protocol.Protocol

/**
 * A round control: [fx]/[fy] are its centre as fractions of the screen width/height,
 * [size] is its diameter as a fraction of the screen height.
 */
data class PadSlot(val fx: Float, val fy: Float, val size: Float)

/** A rectangular control: [fx]/[fw] are fractions of the screen width, [fy]/[fh] of its height. */
data class PadRect(val fx: Float, val fy: Float, val fw: Float, val fh: Float)

/**
 * Where every control sits. Positions are fractions of the screen, never fixed dp, so the
 * same pad lands correctly on a tall phone and a wide tablet.
 */
data class PadLayout(
    val leftStick: PadSlot, val rightStick: PadSlot, val dpad: PadSlot, val face: PadSlot,
    val faceSpacing: Float,
    val lt: PadRect, val lb: PadRect, val rt: PadRect, val rb: PadRect,
    val l3: PadRect, val select: PadRect, val start: PadRect, val r3: PadRect
)

/** Every colour the skin draws with, so a new look is a new palette and nothing else. */
data class PadPalette(
    val bodyTop: Color, val bodyBottom: Color, val bodyRim: Color,
    /** Engraved seam lines and the light bleeding out of them. */
    val seam: Color, val seamGlow: Color,
    val well: Color, val wellRim: Color, val knob: Color, val knobHi: Color, val knobRim: Color,
    val capTop: Color, val capBottom: Color, val capRim: Color,
    val accent: Color, val accentGlow: Color,
    val shoulder: Color, val shoulderRim: Color, val shoulderFill: Color,
    val label: Color
)

/** What is printed on a face button: a letter (Xbox) or a geometric symbol (PlayStation). */
enum class FaceSymbol { LETTER, TRIANGLE, CIRCLE, CROSS, SQUARE }

data class PadPreset(
    val style: PadStyle,
    val theme: PadTheme,
    val palette: PadPalette,
    val layout: PadLayout,
    /** Cap colour per protocol face bit. */
    val faceColors: Map<Int, Color>,
    /** Symbol colour per protocol face bit. */
    val glyphColors: Map<Int, Color>,
    val faceSymbols: Map<Int, FaceSymbol>,
    val faceLetters: Map<Int, String>
)

// ---- Themes: the material and the light. The style only decides glyphs and control placement. ----

private val EmberPalette = PadPalette(
    bodyTop = Color(0xFF2A1C18), bodyBottom = Color(0xFF0A0606), bodyRim = Color(0xFF5A3126),
    seam = Color(0xFFFF6B35), seamGlow = Color(0xFFFF9A6B),
    well = Color(0xFF0A0606), wellRim = Color(0xFF5E3A2C),
    knob = Color(0xFF2A1A15), knobHi = Color(0xFF5A3A2E), knobRim = Color(0xFF8A4E38),
    capTop = Color(0xFF33211C), capBottom = Color(0xFF120B09), capRim = Color(0xFF6A3E2E),
    accent = Color(0xFFFF6B35), accentGlow = Color(0xFFFFA07A),
    shoulder = Color(0xFF2B1D18), shoulderRim = Color(0xFF5E3A2C), shoulderFill = Color(0xFFFF6B35),
    label = Color(0xFFE0B8A6)
)

private val FrostPalette = PadPalette(
    bodyTop = Color(0xFF16304F), bodyBottom = Color(0xFF050A12), bodyRim = Color(0xFF2F5C86),
    seam = Color(0xFF67E8F9), seamGlow = Color(0xFFCFFAFE),
    well = Color(0xFF05090F), wellRim = Color(0xFF37628C),
    knob = Color(0xFF142B40), knobHi = Color(0xFF2E5A80), knobRim = Color(0xFF5C93BF),
    capTop = Color(0xFF1B3550), capBottom = Color(0xFF08111B), capRim = Color(0xFF3C6A97),
    accent = Color(0xFF67E8F9), accentGlow = Color(0xFFBFF3FB),
    shoulder = Color(0xFF17304A), shoulderRim = Color(0xFF37628C), shoulderFill = Color(0xFF67E8F9),
    label = Color(0xFFA9CBDF)
)

private val NebulaPalette = PadPalette(
    bodyTop = Color(0xFF191227), bodyBottom = Color(0xFF04030A), bodyRim = Color(0xFF3E2A63),
    seam = Color(0xFFC084FC), seamGlow = Color(0xFF7DD3FC),
    well = Color(0xFF040309), wellRim = Color(0xFF4A3572),
    knob = Color(0xFF1B1430), knobHi = Color(0xFF3B2A5E), knobRim = Color(0xFF7C5CBF),
    capTop = Color(0xFF221A36), capBottom = Color(0xFF0A0714), capRim = Color(0xFF4E3A7A),
    accent = Color(0xFFC084FC), accentGlow = Color(0xFF9FD8FF),
    shoulder = Color(0xFF1E1733), shoulderRim = Color(0xFF4A3572), shoulderFill = Color(0xFFC084FC),
    label = Color(0xFFC3B4E0)
)

fun paletteFor(theme: PadTheme): PadPalette = when (theme) {
    PadTheme.EMBER -> EmberPalette
    PadTheme.FROST -> FrostPalette
    PadTheme.NEBULA -> NebulaPalette
}

/**
 * Xbox: left stick high on the left, D-pad low on the left, face cluster high on the right,
 * right stick low on the right.
 */
private val xboxLayout = PadLayout(
    leftStick = PadSlot(0.185f, 0.430f, 0.330f),
    rightStick = PadSlot(0.815f, 0.775f, 0.300f),
    dpad = PadSlot(0.140f, 0.800f, 0.225f),
    face = PadSlot(0.815f, 0.420f, 0.122f),
    faceSpacing = 1.52f,
    lt = PadRect(0.038f, 0.056f, 0.162f, 0.082f),
    lb = PadRect(0.062f, 0.150f, 0.130f, 0.058f),
    rt = PadRect(0.800f, 0.056f, 0.162f, 0.082f),
    rb = PadRect(0.808f, 0.150f, 0.130f, 0.058f),
    l3 = PadRect(0.300f, 0.795f, 0.072f, 0.056f),
    select = PadRect(0.400f, 0.795f, 0.072f, 0.056f),
    start = PadRect(0.528f, 0.795f, 0.072f, 0.056f),
    r3 = PadRect(0.628f, 0.795f, 0.072f, 0.056f)
)

/** PlayStation: D-pad and face cluster high, both sticks low and symmetric. */
private val playstationLayout = xboxLayout.copy(
    leftStick = PadSlot(0.205f, 0.770f, 0.300f),
    rightStick = PadSlot(0.795f, 0.770f, 0.300f),
    dpad = PadSlot(0.150f, 0.400f, 0.230f),
    face = PadSlot(0.850f, 0.400f, 0.122f)
)

private val xboxLetters = mapOf(
    Protocol.BTN_A to "A", Protocol.BTN_B to "B", Protocol.BTN_X to "X", Protocol.BTN_Y to "Y"
)

private val xboxSymbols = mapOf(
    Protocol.BTN_A to FaceSymbol.LETTER, Protocol.BTN_B to FaceSymbol.LETTER,
    Protocol.BTN_X to FaceSymbol.LETTER, Protocol.BTN_Y to FaceSymbol.LETTER
)

private val psSymbols = mapOf(
    Protocol.BTN_A to FaceSymbol.CROSS, Protocol.BTN_B to FaceSymbol.CIRCLE,
    Protocol.BTN_X to FaceSymbol.SQUARE, Protocol.BTN_Y to FaceSymbol.TRIANGLE
)

/** Xbox caps are coloured with a dark letter; PlayStation caps are dark with a coloured symbol. */
private fun faceColours(style: PadStyle, p: PadPalette): Pair<Map<Int, Color>, Map<Int, Color>> = when (style) {
    PadStyle.XBOX -> mapOf(
        Protocol.BTN_A to Color(0xFF4CAF50), Protocol.BTN_B to Color(0xFFE0453C),
        Protocol.BTN_X to Color(0xFF2E86D6), Protocol.BTN_Y to Color(0xFFF2B233)
    ) to mapOf(
        Protocol.BTN_A to Color(0xFF08110A), Protocol.BTN_B to Color(0xFF12080A),
        Protocol.BTN_X to Color(0xFF07101A), Protocol.BTN_Y to Color(0xFF140F04)
    )
    PadStyle.PLAYSTATION -> mapOf(
        Protocol.BTN_A to p.capTop, Protocol.BTN_B to p.capTop,
        Protocol.BTN_X to p.capTop, Protocol.BTN_Y to p.capTop
    ) to mapOf(
        Protocol.BTN_A to Color(0xFF7C9BFF), Protocol.BTN_B to Color(0xFFF0656E),
        Protocol.BTN_X to Color(0xFFE88BD6), Protocol.BTN_Y to Color(0xFF3FD0B0)
    )
}

fun presetFor(style: PadStyle, theme: PadTheme): PadPreset {
    val p = paletteFor(theme)
    val (caps, glyphs) = faceColours(style, p)
    return PadPreset(
        style = style,
        theme = theme,
        palette = p,
        layout = if (style == PadStyle.XBOX) xboxLayout else playstationLayout,
        faceColors = caps,
        glyphColors = glyphs,
        faceSymbols = if (style == PadStyle.XBOX) xboxSymbols else psSymbols,
        faceLetters = xboxLetters
    )
}
