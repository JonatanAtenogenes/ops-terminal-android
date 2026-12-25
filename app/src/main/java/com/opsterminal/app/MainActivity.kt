package com.opsterminal.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.opsterminal.app.ui.projects.ProjectsRoute
import com.opsterminal.app.ui.theme.OpsStyle
import com.opsterminal.app.ui.theme.OpsTerminalTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark, so system bar icons must always be light
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            // Survives rotation, not an app restart; saved for real when settings exist
            var style by rememberSaveable { mutableStateOf(OpsStyle.Clean) }

            OpsTerminalTheme(style) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ProjectsRoute(
                        style = style,
                        onToggleStyle = {
                            style = if (style == OpsStyle.Clean) OpsStyle.Terminal else OpsStyle.Clean
                        },
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                    )
                }
            }
        }
    }
}