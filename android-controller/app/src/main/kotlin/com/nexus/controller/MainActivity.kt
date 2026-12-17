package com.nexus.controller

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import com.nexus.controller.ui.NexusApp
import com.nexus.controller.ui.NexusTheme
import kotlinx.coroutines.flow.update
import kotlin.math.min

class MainActivity : ComponentActivity() {
    private val vm: NexusViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent { NexusTheme { NexusApp(vm) } }
    }

    /**
     * The phone's volume keys double as the analog LT/RT triggers while the pad is on screen and the
     * option is on. They are consumed only in that case, so everywhere else the keys change the
     * volume as usual. Holding a key repeats, and every repeat adds travel, which ramps the trigger
     * instead of snapping it to fully pressed.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val right = when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> true
            KeyEvent.KEYCODE_VOLUME_DOWN -> false
            else -> return super.dispatchKeyEvent(event)
        }
        if (!vm.settings.value.volumeTriggers || !vm.padActive.value) return super.dispatchKeyEvent(event)
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                val v = min(1f, 0.55f + 0.09f * event.repeatCount)
                vm.manager.raw.update { if (right) it.copy(rt = v) else it.copy(lt = v) }
            }
            KeyEvent.ACTION_UP -> vm.manager.raw.update { if (right) it.copy(rt = 0f) else it.copy(lt = 0f) }
        }
        return true
    }

    override fun onPause() {
        vm.manager.releaseAll() // never leave a control held while the app is in the background
        super.onPause()
    }
}
