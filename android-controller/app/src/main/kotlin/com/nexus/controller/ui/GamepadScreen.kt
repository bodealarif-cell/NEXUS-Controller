package com.nexus.controller.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.update
import com.nexus.controller.NexusViewModel
import com.nexus.core.RawInput
import com.nexus.protocol.Protocol

/**
 * The gamepad screen. Every control is placed by a fraction of the real screen size taken from
 * the active [PadPreset], so the pad keeps its proportions on any phone or tablet instead of
 * relying on fixed dp offsets. Mirroring flips the fractions rather than the layout direction,
 * which leaves the glyphs and labels the right way round.
 */
@Composable
fun GamepadScreen(vm: NexusViewModel, onBack: () -> Unit) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val haptic = rememberHaptic(s.haptics)
    val preset = presetFor(s.padStyle, s.padTheme)
    val pal = preset.palette
    val lay = preset.layout
    val u = s.layoutScale
    val a = s.opacity
    fun raw(f: (RawInput) -> RawInput) = vm.manager.raw.update(f)
    fun bit(b: Int, on: Boolean) = raw { it.copy(buttons = if (on) it.buttons or b else it.buttons and b.inv()) }
    val hp by rememberUpdatedState(haptic)
    KeepScreenOn()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        StatusStrip(vm, onBack)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight
            fun mirrorX(fx: Float) = if (s.swapSides) 1f - fx else fx
            fun slotMod(fx: Float, fy: Float, d: Dp) = Modifier.offset(x = w * mirrorX(fx) - d / 2, y = h * fy - d / 2)
            fun rectMod(r: PadRect) = Modifier.offset(
                x = w * (if (s.swapSides) 1f - r.fx - r.fw else r.fx),
                y = h * r.fy
            )

            ControllerBody(pal, a, Modifier.fillMaxSize())

            val stickL = h * lay.leftStick.size * u
            val stickR = h * lay.rightStick.size * u
            val dpadD = h * lay.dpad.size * u
            val faceD = h * lay.face.size * u
            val faceGap = faceD * lay.faceSpacing / 2f
            val faceDir = if (s.swapSides) -1f else 1f
            fun faceMod(dx: Dp, dy: Dp) = Modifier.offset(
                x = w * mirrorX(lay.face.fx) + dx * faceDir - faceD / 2,
                y = h * lay.face.fy + dy - faceD / 2
            )

            fun capOf(b: Int) = preset.faceColors[b] ?: pal.capTop
            fun glyphOf(b: Int) = preset.glyphColors[b] ?: pal.label
            fun symOf(b: Int) = preset.faceSymbols[b] ?: FaceSymbol.LETTER
            fun letterOf(b: Int) = preset.faceLetters[b] ?: "?"

            // Shoulders: analog triggers on the top edge, bumpers just under them.
            if (!s.volumeTriggers) {
                TriggerCap(rectMod(lay.lt), w * lay.lt.fw, h * lay.lt.fh, "LT", pal, a, hp) { v -> raw { it.copy(lt = v) } }
                TriggerCap(rectMod(lay.rt), w * lay.rt.fw, h * lay.rt.fh, "RT", pal, a, hp) { v -> raw { it.copy(rt = v) } }
            }
            PlateCap(rectMod(lay.lb), w * lay.lb.fw, h * lay.lb.fh, "LB", pal, a, hp) { on -> bit(Protocol.BTN_LB, on) }
            PlateCap(rectMod(lay.rb), w * lay.rb.fw, h * lay.rb.fh, "RB", pal, a, hp) { on -> bit(Protocol.BTN_RB, on) }

            // Sticks.
            StickCap(
                stickL, slotMod(lay.leftStick.fx, lay.leftStick.fy, stickL), pal, s.stickDeadzone, a, hp
            ) { x, y -> raw { it.copy(lsx = x, lsy = y) } }
            StickCap(
                stickR, slotMod(lay.rightStick.fx, lay.rightStick.fy, stickR), pal, s.stickDeadzone, a, hp
            ) { x, y -> raw { it.copy(rsx = x, rsy = y) } }

            // D-pad.
            DpadCap(
                dpadD, slotMod(lay.dpad.fx, lay.dpad.fy, dpadD), pal, a, hp
            ) { b -> raw { it.copy(dpad = b) } }

            // Face cluster, in the arrangement the preset asks for.
            FaceCap(faceD, faceMod(0.dp, -faceGap), capOf(s.faceNorth), glyphOf(s.faceNorth), symOf(s.faceNorth), letterOf(s.faceNorth), pal, a, hp) { bit(s.faceNorth, it) }
            FaceCap(faceD, faceMod(0.dp, faceGap), capOf(s.faceSouth), glyphOf(s.faceSouth), symOf(s.faceSouth), letterOf(s.faceSouth), pal, a, hp) { bit(s.faceSouth, it) }
            FaceCap(faceD, faceMod(-faceGap, 0.dp), capOf(s.faceWest), glyphOf(s.faceWest), symOf(s.faceWest), letterOf(s.faceWest), pal, a, hp) { bit(s.faceWest, it) }
            FaceCap(faceD, faceMod(faceGap, 0.dp), capOf(s.faceEast), glyphOf(s.faceEast), symOf(s.faceEast), letterOf(s.faceEast), pal, a, hp) { bit(s.faceEast, it) }

            // Centre row: stick clicks and the two system buttons.
            PlateCap(rectMod(lay.l3), w * lay.l3.fw, h * lay.l3.fh, "L3", pal, a, hp) { on -> bit(Protocol.BTN_L3, on) }
            PlateCap(rectMod(lay.select), w * lay.select.fw, h * lay.select.fh, "SELECT", pal, a, hp) { on -> bit(Protocol.BTN_SELECT, on) }
            PlateCap(rectMod(lay.start), w * lay.start.fw, h * lay.start.fh, "START", pal, a, hp) { on -> bit(Protocol.BTN_START, on) }
            PlateCap(rectMod(lay.r3), w * lay.r3.fw, h * lay.r3.fh, "R3", pal, a, hp) { on -> bit(Protocol.BTN_R3, on) }
        }
    }
}
