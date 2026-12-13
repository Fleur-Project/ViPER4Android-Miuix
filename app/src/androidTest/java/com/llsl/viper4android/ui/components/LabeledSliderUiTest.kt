package com.llsl.viper4android.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class LabeledSliderUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun stepperDialogIncrementsAndCommitsUpdatedValue() {
        var committed = 0.0
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                CompositionLocalProvider(LocalViperBackdrop provides null) {
                    var value by remember { mutableFloatStateOf(2.0f) }
                    LabeledSlider(
                        label = "Bass Gain",
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0f..12f,
                        valueLabel = "${String.format(java.util.Locale.US, "%.1f", value)} dB",
                        edit =
                            SliderEdit(
                                displayValue = value.toDouble(),
                                displayRange = 0.0..12.0,
                                decimals = 1,
                                unit = "dB",
                                onCommit = {
                                    committed = it
                                    value = it.toFloat()
                                },
                            ),
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Bass Gain, 2.0 dB").performClick()
        composeRule.onNodeWithContentDescription("Increase value").performClick()
        composeRule.onNodeWithText("OK").assertIsEnabled().performClick()

        assertEquals(2.1, committed, 1e-4)
    }

    @Test
    fun stepperDisablesDecrementAtMinimumBound() {
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                CompositionLocalProvider(LocalViperBackdrop provides null) {
                    NumberInputDialog(
                        label = "Gain",
                        edit =
                            SliderEdit(
                                displayValue = -12.0,
                                displayRange = -12.0..12.0,
                                decimals = 1,
                                unit = "dB",
                                onCommit = {},
                            ),
                        onDismiss = {},
                    )
                }
            }
        }

        composeRule.onNodeWithContentDescription("Decrease value").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Increase value").assertIsEnabled()
    }
}
