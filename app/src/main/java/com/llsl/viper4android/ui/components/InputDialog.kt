package com.llsl.viper4android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField

@Composable
fun InputDialog(
    title: String,
    initialValue: String,
    confirmLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = stringResource(android.R.string.cancel),
    body: String? = null,
    placeholder: String = "",
    show: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
) {
    val state = remember { TextFieldState(initialValue) }
    val latestInitialValue by rememberUpdatedState(initialValue)

    LaunchedEffect(show) {
        if (show) {
            state.setTextAndPlaceCursorAtEnd(latestInitialValue)
        }
    }

    val text = state.text.toString()

    GlassDialog(
        onDismissRequest = onDismiss,
        show = show,
        backdrop = LocalViperBackdrop.current,
        title = title,
        summary = body,
        onDismissFinished = onDismissFinished,
    ) {
        Column {
            GlassTextField(
                state = state,
                label = placeholder,
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(UiDimens.Standard))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
            ) {
                ViperGlassDialogButton(
                    text = dismissLabel,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                ViperGlassDialogButton(
                    text = confirmLabel,
                    onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
                    enabled = text.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}
