package com.opsterminal.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsterminal.app.ui.appearance.AppearanceScreen
import com.opsterminal.app.ui.appearance.AppearanceViewModel
import com.opsterminal.app.ui.projects.ProjectsRoute
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appearanceViewModel: AppearanceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSystemBars(isLight = appearanceViewModel.appearance.value.palette.isLight)
        setContent {
            val appearance by appearanceViewModel.appearance.collectAsStateWithLifecycle()
            var isAppearanceOpen by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(appearance.palette.isLight) {
                setSystemBars(appearance.palette.isLight)
            }

            OpsTerminalTheme(appearance.style, appearance.palette) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val screenModifier = Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)

                    if (isAppearanceOpen) {
                        AppearanceScreen(
                            appearance = appearance,
                            onPaletteChange = appearanceViewModel::setPalette,
                            onStyleChange = appearanceViewModel::setStyle,
                            onClose = { isAppearanceOpen = false },
                            modifier = screenModifier,
                        )
                    } else {
                        ProjectsRoute(
                            style = appearance.style,
                            onOpenAppearance = { isAppearanceOpen = true },
                            modifier = screenModifier,
                        )
                    }
                }
            }
        }
    }

    // The icons follow the theme of the app, not the one of the phone
    private fun setSystemBars(isLight: Boolean) {
        val barStyle = if (isLight) {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        } else {
            SystemBarStyle.dark(Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
}