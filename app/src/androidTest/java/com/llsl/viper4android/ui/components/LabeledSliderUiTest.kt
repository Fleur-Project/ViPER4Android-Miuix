package com.llsl.viper4android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.llsl.viper4android.ui.theme.ViperTheme
import com.llsl.viper4android.ui.theme.ViperThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text

class LabeledSliderUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun setDialogTestContent(content: @Composable () -> Unit) {
        composeRule.setContent {
            ViperTheme(themeMode = ViperThemeMode.Light, blurEnabled = false) {
                Scaffold { padding ->
                    CompositionLocalProvider(LocalViperBackdrop provides null) {
                        Box(modifier = Modifier.padding(padding)) {
                            content()
                        }
                    }
                }
            }
        }
    }

    @Test
    fun stepperDialogIncrementsAndCommitsUpdatedValue() {
        var committed = 0.0
        setDialogTestContent {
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

        composeRule.onNodeWithContentDescription("Bass Gain, 2.0 dB").performClick()
        composeRule.onNodeWithContentDescription("Increase value").performClick()
        composeRule.onNodeWithText("OK").assertIsEnabled().performClick()

        assertEquals(2.1, committed, 1e-4)
    }

    @Test
    fun stepperDialogDecrementsAndCommitsUpdatedValue() {
        var committed = 0.0
        setDialogTestContent {
            NumberInputDialog(
                label = "Bass Gain",
                edit =
                    SliderEdit(
                        displayValue = 2.0,
                        displayRange = 0.0..12.0,
                        decimals = 1,
                        unit = "dB",
                        onCommit = { committed = it },
                    ),
                onDismiss = {},
            )
        }

        composeRule.onNodeWithContentDescription("Decrease value").assertIsEnabled().performClick()
        composeRule.onNodeWithText("OK").assertIsEnabled().performClick()

        assertEquals(1.9, committed, 1e-4)
    }

    @Test
    fun stepperDisablesDecrementAtMinimumBound() {
        setDialogTestContent {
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

        composeRule.onNodeWithContentDescription("Decrease value").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Increase value").assertIsEnabled()
    }

    @Test
    fun numberInputDialogDisablesOkOnInvalidOrOutOfRangeInput() {
        setDialogTestContent {
            NumberInputDialog(
                label = "Gain",
                edit =
                    SliderEdit(
                        displayValue = 2.0,
                        displayRange = 0.0..12.0,
                        decimals = 1,
                        unit = "dB",
                        onCommit = {},
                    ),
                onDismiss = {},
            )
        }

        composeRule.onNode(hasSetTextAction()).performTextReplacement("abc")
        composeRule.onNodeWithText("Invalid number (Range: 0.0 \u2013 12.0 dB)").assertExists()
        composeRule.onNodeWithText("OK").assertIsNotEnabled()

        composeRule.onNode(hasSetTextAction()).performTextReplacement("99.0")
        composeRule.onNodeWithText("Out of range (Range: 0.0 \u2013 12.0 dB)").assertExists()
        composeRule.onNodeWithText("OK").assertIsNotEnabled()
    }

    @Test
    fun inputDialogResetsDraftAfterCancelAndReopen() {
        setDialogTestContent {
            var showInput by remember { mutableStateOf(true) }
            InputDialog(
                title = "Preset",
                initialValue = "Original",
                confirmLabel = "Save",
                onConfirm = {},
                onDismiss = { showInput = false },
                show = showInput,
            )
            if (!showInput) {
                Button(onClick = { showInput = true }) {
                    Text("Reopen")
                }
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextReplacement("Edited Draft")
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Reopen").performClick()
        composeRule.onNodeWithText("Original").assertExists()
    }
}
