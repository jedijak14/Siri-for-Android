package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SiriScreen
import com.example.ui.SiriViewModel
import com.example.ui.theme.SiriTheme

/**
 * Translucent Siri Assistant Overlay Activity launched when the user holds down
 * the Power Button (Default Digital Assistant / ACTION_ASSIST / ACTION_VOICE_COMMAND).
 */
class AssistActivity : ComponentActivity() {

    private val viewModel: SiriViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            SiriTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                BackHandler {
                    finish()
                }

                LaunchedEffect(uiState.windowBrightnessOverride) {
                    val overrideVal = uiState.windowBrightnessOverride
                    if (overrideVal != null) {
                        val lp = window.attributes
                        lp.screenBrightness = overrideVal.coerceIn(0.05f, 1.0f)
                        window.attributes = lp
                    }
                }

                SiriScreen(
                    uiState = uiState,
                    isOverlayMode = true,
                    autoListenOnEnter = true,
                    onDismissOverlay = { finish() },
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStatuses()
    }
}
