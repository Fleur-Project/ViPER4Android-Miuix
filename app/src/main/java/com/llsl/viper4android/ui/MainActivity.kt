package com.llsl.viper4android.ui

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.llsl.viper4android.service.ViperService
import com.llsl.viper4android.ui.navigation.LauncherShortcuts
import com.llsl.viper4android.ui.navigation.ViperNavigation
import com.llsl.viper4android.ui.screens.main.MainViewModel
import com.llsl.viper4android.ui.theme.ViperTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var lastIsDark: Boolean? = null
    private val pendingShortcutIntent = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ViperService.startService(this)
        pendingShortcutIntent.value = intent
        updateEdgeToEdge(isSystemDark())
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val dynamicColorEnabled by viewModel.dynamicColorEnabled.collectAsStateWithLifecycle()
            val pitchBlackEnabled by viewModel.pitchBlackEnabled.collectAsStateWithLifecycle()
            val blurEnabled by viewModel.blurEnabled.collectAsStateWithLifecycle()
            val keyColorKey by viewModel.keyColorKey.collectAsStateWithLifecycle()
            val paletteStyle by viewModel.paletteStyle.collectAsStateWithLifecycle()
            val colorSpec by viewModel.colorSpec.collectAsStateWithLifecycle()
            val squircleEnabled by viewModel.squircleEnabled.collectAsStateWithLifecycle()
            val densityScale by viewModel.densityScale.collectAsStateWithLifecycle()
            val favoritePresets by viewModel.favoritePresets.collectAsStateWithLifecycle()
            LaunchedEffect(favoritePresets) {
                LauncherShortcuts.updateDynamicShortcuts(this@MainActivity, favoritePresets)
            }
            ViperTheme(
                themeMode = themeMode,
                dynamicColorEnabled = dynamicColorEnabled,
                pitchBlackEnabled = pitchBlackEnabled,
                blurEnabled = blurEnabled,
                keyColorKey = keyColorKey,
                paletteStyle = paletteStyle,
                colorSpec = colorSpec,
                squircleEnabled = squircleEnabled,
                densityScale = densityScale,
                onResolvedDarkThemeChanged = ::updateEdgeToEdge,
            ) {
                ViperNavigation(
                    viewModel = viewModel,
                    pendingShortcutIntent = pendingShortcutIntent.value,
                    onShortcutConsumed = { pendingShortcutIntent.value = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingShortcutIntent.value = intent
    }

    override fun onResume() {
        super.onResume()
        updateEdgeToEdge(lastIsDark ?: isSystemDark())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) updateEdgeToEdge(lastIsDark ?: isSystemDark())
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateEdgeToEdge(lastIsDark ?: isSystemDark())
    }

    private fun isSystemDark(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    private fun updateEdgeToEdge(isDark: Boolean) {
        if (lastIsDark != isDark) {
            lastIsDark = isDark
            val style =
                if (isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
            enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }
}
