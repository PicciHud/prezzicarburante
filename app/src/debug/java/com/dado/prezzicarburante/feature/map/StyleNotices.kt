package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapNoticeFile
import com.dado.prezzicarburante.data.map.NoticeBlock
import com.dado.prezzicarburante.data.map.formatNotice
import com.dado.prezzicarburante.feature.settings.externalLinkOpener
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun StyleNotices(onClose: () -> Unit) {
    val assets = LocalContext.current.assets
    val notices by produceState<Map<MapNoticeFile, List<NoticeBlock>>?>(null, assets) {
        value = withContext(Dispatchers.IO) {
            try {
                MapNoticeFile.entries.associateWith { file ->
                    assets.open("map/${file.path}").bufferedReader().use { file.formatNotice(it.readText()) }
                }
            } catch (_: IOException) {
                emptyMap()
            }
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        icon = { Icon(painterResource(R.drawable.ic_about_license), contentDescription = null) },
        title = { Text(stringResource(R.string.map_notices_title)) },
        text = {
            val content = notices
            when {
                content == null -> CircularProgressIndicator()
                content.isEmpty() -> Text(stringResource(R.string.map_notices_error))
                else -> NoticeContent(content)
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.detail_close)) }
        },
    )
}

@Composable
private fun NoticeContent(notices: Map<MapNoticeFile, List<NoticeBlock>>) {
    val open = externalLinkOpener()
    val colors = MaterialTheme.colorScheme
    val links = TextLinkStyles(style = SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline))
    SelectionContainer {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((file, blocks) in notices) {
                val title = when (file) {
                    MapNoticeFile.Credits -> null
                    MapNoticeFile.OpenFreeMap -> R.string.map_notices_styles
                    MapNoticeFile.Liberty -> R.string.map_notices_liberty
                    MapNoticeFile.Dark -> R.string.map_notices_dark
                }
                if (title != null) {
                    HorizontalDivider()
                    NoticeTitle(stringResource(title), 1)
                }
                for (block in blocks) {
                    when (block) {
                        NoticeBlock.Rule -> HorizontalDivider()
                        is NoticeBlock.Heading -> NoticeTitle(block.text, block.level)
                        is NoticeBlock.Paragraph -> NoticeParagraph(block, links, open)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoticeTitle(text: String, level: Int) {
    val typography = MaterialTheme.typography
    Text(
        text, Modifier.semantics { heading() },
        style = when (level) {
            1 -> typography.titleLarge
            2 -> typography.titleMedium
            else -> typography.titleSmall
        },
        color = if (level == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun NoticeParagraph(block: NoticeBlock.Paragraph, links: TextLinkStyles, open: (String) -> Unit) {
    val rule = MaterialTheme.colorScheme.outline
    val indent = if (block.quote) {
        Modifier.drawBehind { drawLine(rule, Offset.Zero, Offset(0f, size.height), 4.dp.toPx()) }
            .padding(start = 12.dp)
    } else Modifier
    val text = buildAnnotatedString {
        for (span in block.spans) {
            val url = span.url
            if (url == null) append(span.text)
            else withLink(LinkAnnotation.Url(url, styles = links, linkInteractionListener = { open(url) })) {
                append(span.text)
            }
        }
    }
    Row(indent, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (block.bullet) {
            Canvas(Modifier.padding(top = 8.dp).size(4.dp)) {
                drawCircle(rule)
            }
        }
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
