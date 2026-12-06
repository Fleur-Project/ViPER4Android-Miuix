package com.llsl.viper4android.ui.screens.settings

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.llsl.viper4android.R
import com.llsl.viper4android.ui.components.LocalViperBackdrop
import com.llsl.viper4android.ui.components.UiDimens
import com.llsl.viper4android.ui.components.ViperGlassDialogButton
import com.llsl.viper4android.ui.theme.ViperSemanticColors
import com.llsl.viper4android.ui.theme.ViperThemeTokens
import com.llsl.viper4android.utils.ReleaseInfo
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassCard
import top.yukonga.miuix.kmp.glass.GlassCardDefaults
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical

@Composable
fun UpdateDialog(
    release: ReleaseInfo,
    currentVersion: String,
    upToDate: Boolean,
    downloading: Boolean,
    downloadProgress: Int,
    onDownloadInstall: () -> Unit,
    onCancelDownload: () -> Unit,
    onViewOnGithub: () -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
    onDismissFinished: (() -> Unit)? = null,
) {
    val backdrop = LocalViperBackdrop.current
    val bodyColor = MiuixTheme.colorScheme.onSurface
    val headingColor = MiuixTheme.colorScheme.primary
    val codeColor = MiuixTheme.colorScheme.onSurfaceSecondary
    val semanticColors = ViperThemeTokens.semanticColors
    val blocks = remember(release.body) { parseBlocks(release.body) }
    val cardColors =
        if (backdrop == null || !isRuntimeShaderSupported()) {
            GlassCardDefaults.colors(color = MiuixTheme.colorScheme.secondaryContainer)
        } else {
            GlassCardDefaults.colors()
        }

    GlassDialog(
        onDismissRequest = {
            if (downloading) onCancelDownload()
            onDismiss()
        },
        show = show,
        backdrop = backdrop,
        title =
            stringResource(
                if (upToDate) R.string.update_up_to_date_title else R.string.update_available_title,
            ),
        onDismissFinished = onDismissFinished,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text =
                    stringResource(
                        if (upToDate) R.string.update_latest_version else R.string.update_new_version,
                        release.name,
                    ),
                style = MiuixTheme.textStyles.subtitle,
                color = MiuixTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.update_current_version, currentVersion),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(bottom = UiDimens.Medium),
            )
            if (blocks.isNotEmpty()) {
                GlassCard(
                    colors = cardColors,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                ) {
                    CompositionLocalProvider(LocalOverscrollFactory provides null) {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = UiDimens.ReleaseNotesHeight)
                                    .overScrollVertical()
                                    .verticalScroll(rememberScrollState())
                                    .padding(UiDimens.XLarge),
                        ) {
                            blocks.forEach { block ->
                                BlockView(block, bodyColor, headingColor, codeColor, semanticColors)
                            }
                        }
                    }
                }
            }
            if (downloading) {
                Text(
                    text = stringResource(R.string.update_downloading, downloadProgress),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = UiDimens.XLarge),
                )
                LinearProgressIndicator(
                    progress = { downloadProgress / 100f },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = UiDimens.Compact),
                )
            }
            Spacer(modifier = Modifier.height(UiDimens.Standard))
            if (downloading) {
                ViperGlassDialogButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onCancelDownload,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiDimens.Large),
                ) {
                    ViperGlassDialogButton(
                        text = stringResource(R.string.update_view_on_github),
                        onClick = onViewOnGithub,
                        modifier = Modifier.weight(1f),
                    )
                    if (!upToDate) {
                        ViperGlassDialogButton(
                            text = stringResource(R.string.update_download_install),
                            onClick = onDownloadInstall,
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                        )
                    } else {
                        ViperGlassDialogButton(
                            text = stringResource(R.string.action_close),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            role = GlassDialogButtonRole.Primary,
                        )
                    }
                }
            }
        }
    }
}

private sealed interface MdBlock {
    data class Heading(
        val level: Int,
        val text: String,
    ) : MdBlock

    data class Bullet(
        val marker: String,
        val text: String,
    ) : MdBlock

    data class Paragraph(
        val text: String,
    ) : MdBlock

    data class Quote(
        val alert: String?,
        val children: List<MdBlock>,
    ) : MdBlock
}

@Composable
private fun BlockView(
    block: MdBlock,
    bodyColor: Color,
    headingColor: Color,
    codeColor: Color,
    semanticColors: ViperSemanticColors,
) {
    when (block) {
        is MdBlock.Heading -> {
            MdText(
                text = block.text,
                bodyColor = bodyColor,
                codeColor = codeColor,
                color = headingColor,
                style = headingStyle(block.level).copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(top = UiDimens.Medium, bottom = UiDimens.Tiny),
            )
        }

        is MdBlock.Bullet -> {
            Row(
                horizontalArrangement = Arrangement.spacedBy(UiDimens.Compact),
                modifier = Modifier.padding(start = UiDimens.XSmall, top = UiDimens.Hairline),
            ) {
                Text(text = block.marker, color = bodyColor, style = MiuixTheme.textStyles.body2)
                MdText(
                    text = block.text,
                    bodyColor = bodyColor,
                    codeColor = codeColor,
                    color = bodyColor,
                    style = MiuixTheme.textStyles.body2,
                )
            }
        }

        is MdBlock.Paragraph -> {
            if (block.text.isNotBlank()) {
                MdText(
                    text = block.text,
                    bodyColor = bodyColor,
                    codeColor = codeColor,
                    color = bodyColor,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(top = UiDimens.Tiny),
                )
            }
        }

        is MdBlock.Quote -> {
            val accent = alertColor(block.alert, headingColor, semanticColors)
            Column(
                modifier =
                    Modifier
                        .padding(vertical = UiDimens.XSmall)
                        .fillMaxWidth()
                        .squircleSurface(
                            color = accent.copy(alpha = 0.14f),
                            cornerRadius = UiDimens.Compact,
                        ).padding(vertical = UiDimens.Compact, horizontal = UiDimens.ListItemGap),
            ) {
                block.alert?.let {
                    Text(
                        text = it,
                        color = accent,
                        style = MiuixTheme.textStyles.subtitle,
                    )
                }
                block.children.forEach { child ->
                    BlockView(child, bodyColor, headingColor, codeColor, semanticColors)
                }
            }
        }
    }
}

private val TASK_MARKER = Regex("""^\[([ xX])] +""")
private val ALERT_MARKER = Regex("""^\[!(NOTE|TIP|IMPORTANT|WARNING|CAUTION)]\s*$""", RegexOption.IGNORE_CASE)
private val INLINE_TOKEN = Regex("""\*\*(.+?)\*\*|`([^`]+?)`|\[([^]]+?)]\(([^)]+?)\)""")

@Composable
private fun headingStyle(level: Int): TextStyle =
    when (level) {
        1 -> MiuixTheme.textStyles.title3
        2 -> MiuixTheme.textStyles.headline1
        3 -> MiuixTheme.textStyles.headline2
        else -> MiuixTheme.textStyles.body2
    }

private fun alertColor(
    alert: String?,
    default: Color,
    semanticColors: ViperSemanticColors,
): Color =
    when (alert?.uppercase()) {
        "NOTE" -> semanticColors.mdAlertNote
        "TIP" -> semanticColors.mdAlertTip
        "IMPORTANT" -> semanticColors.mdAlertImportant
        "WARNING" -> semanticColors.mdAlertWarning
        "CAUTION" -> semanticColors.mdAlertCaution
        else -> default
    }

private fun parseBlocks(source: String): List<MdBlock> {
    val lines = source.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MdBlock>()
    var i = 0
    while (i < lines.size) {
        val trimmed = lines[i].trim()
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                i++
            }
            var alert: String? = null
            val contentLines = quoteLines.toMutableList()
            ALERT_MARKER.find(contentLines.firstOrNull() ?: "")?.let {
                alert = it.groupValues[1].uppercase()
                contentLines.removeAt(0)
            }
            blocks.add(MdBlock.Quote(alert, parseBlocks(contentLines.joinToString("\n"))))
        } else {
            parseLine(trimmed)?.let { blocks.add(it) }
            i++
        }
    }
    return blocks
}

private fun parseLine(trimmed: String): MdBlock? =
    when {
        trimmed.isBlank() -> {
            null
        }

        trimmed.startsWith("#") -> {
            val level = trimmed.takeWhile { it == '#' }.length
            MdBlock.Heading(level, trimmed.drop(level).trim())
        }

        trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
            val rest = trimmed.drop(2)
            val task = TASK_MARKER.find(rest)
            if (task != null) {
                val glyph = if (task.groupValues[1] != " ") "\u2611 " else "\u2610 "
                MdBlock.Bullet(glyph, rest.substring(task.value.length))
            } else {
                MdBlock.Bullet("\u2022  ", rest)
            }
        }

        else -> {
            MdBlock.Paragraph(trimmed)
        }
    }

@Composable
private fun MdText(
    text: String,
    bodyColor: Color,
    codeColor: Color,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    Text(
        text = buildInline(text, bodyColor, codeColor),
        color = color,
        style = style,
        modifier = modifier,
    )
}

private fun buildInline(
    text: String,
    bodyColor: Color,
    codeColor: Color,
): AnnotatedString =
    buildAnnotatedString {
        var cursor = 0
        for (match in INLINE_TOKEN.findAll(text)) {
            if (match.range.first > cursor) {
                withStyle(SpanStyle(color = bodyColor)) {
                    append(text.substring(cursor, match.range.first))
                }
            }
            val bold = match.groupValues[1]
            val code = match.groupValues[2]
            val linkText = match.groupValues[3]
            when {
                bold.isNotEmpty() -> {
                    withStyle(SpanStyle(color = bodyColor, fontWeight = FontWeight.Bold)) { append(bold) }
                }

                code.isNotEmpty() -> {
                    withStyle(SpanStyle(color = codeColor, fontFamily = FontFamily.Monospace)) { append(code) }
                }

                else -> {
                    withStyle(SpanStyle(color = bodyColor)) { append(linkText) }
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            withStyle(SpanStyle(color = bodyColor)) { append(text.substring(cursor)) }
        }
    }
