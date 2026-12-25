package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.dado.prezzicarburante.data.map.NoticeGroup
import com.dado.prezzicarburante.data.map.formatNotice
import com.dado.prezzicarburante.feature.settings.externalLinkOpener
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val MapNoticeFile.titleRes: Int
    get() = when (this) {
        MapNoticeFile.Credits -> R.string.map_notices_credits
        MapNoticeFile.OpenFreeMap -> R.string.map_notices_styles
        MapNoticeFile.Liberty -> R.string.map_notices_liberty
        MapNoticeFile.Dark -> R.string.map_notices_dark
        MapNoticeFile.MapLibre -> R.string.map_notices_maplibre
        MapNoticeFile.FreeType -> R.string.map_notices_freetype
        MapNoticeFile.HarfBuzz -> R.string.map_notices_harfbuzz
        MapNoticeFile.Native -> R.string.map_notices_native
        MapNoticeFile.Gestures -> R.string.map_notices_gestures
        MapNoticeFile.JavaUtilities -> R.string.map_notices_java
        MapNoticeFile.AndroidComponents -> R.string.map_notices_components
        MapNoticeFile.Apache -> R.string.map_notices_apache
    }

@Composable
internal fun StyleNotices(onClose: () -> Unit) {
    var selected by rememberSaveable { mutableStateOf<MapNoticeFile?>(null) }
    val indexScroll = rememberScrollState()
    val requested = selected
    // Keep the index visible until the selected offline document is ready.
    val blocks = if (requested == null) null else key(requested) { noticeBlocks(requested) }
    val file = requested.takeIf { blocks != null }
    AlertDialog(
        modifier = Modifier.heightIn(max = 600.dp).fillMaxHeight(),
        onDismissRequest = { if (requested == null) onClose() else selected = null },
        icon = { Icon(painterResource(R.drawable.ic_about_license), contentDescription = null) },
        title = { Text(stringResource(file?.titleRes ?: R.string.map_notices_title)) },
        text = {
            Box(Modifier.fillMaxSize()) {
                when {
                    file == null || blocks == null -> NoticeIndex(indexScroll) { selected = it }
                    blocks.isEmpty() -> Text(stringResource(R.string.map_notices_error))
                    else -> key(file) { NoticeContent(file, blocks) }
                }
            }
        },
        dismissButton = {
            if (file != null) {
                TextButton(onClick = { selected = null }) { Text(stringResource(R.string.map_notices_index)) }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(stringResource(R.string.detail_close)) }
        },
    )
}

@Composable
private fun NoticeIndex(scroll: ScrollState, onSelect: (MapNoticeFile) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(scroll)) {
        for (group in NoticeGroup.entries) {
            val label = when (group) {
                NoticeGroup.Styles -> R.string.map_notices_data_group
                NoticeGroup.Engine -> R.string.map_notices_engine_group
                NoticeGroup.Android -> R.string.map_notices_android_group
            }
            if (group != NoticeGroup.Styles) HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text(
                stringResource(label), Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall,
            )
            for (file in MapNoticeFile.entries) {
                if (file.group != group) continue
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onSelect(file) }
                        .heightIn(min = 48.dp).padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(file.titleRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Icon(
                        painterResource(R.drawable.ic_station_next), contentDescription = null,
                        modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun noticeBlocks(file: MapNoticeFile): List<NoticeBlock>? {
    val assets = LocalContext.current.assets
    val blocks by produceState<List<NoticeBlock>?>(null, assets, file) {
        value = withContext(Dispatchers.IO) {
            try {
                assets.open("map/${file.path}").bufferedReader().use { file.formatNotice(it.readText()) }
            } catch (_: IOException) {
                emptyList()
            }
        }
    }
    return blocks
}

@Composable
private fun NoticeContent(file: MapNoticeFile, blocks: List<NoticeBlock>) {
    val open = externalLinkOpener()
    val colors = MaterialTheme.colorScheme
    val links = TextLinkStyles(style = SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline))
    val spacing = Arrangement.spacedBy(12.dp)
    if (file.group == NoticeGroup.Styles) {
        SelectionContainer {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = spacing) {
                for (block in blocks) NoticeItem(block, links, open)
            }
        }
    } else {
        // Keep selection within a composed paragraph when long notices scroll off screen.
        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = spacing) {
            items(blocks) { block ->
                SelectionContainer { NoticeItem(block, links, open) }
            }
        }
    }
}

@Composable
private fun NoticeItem(block: NoticeBlock, links: TextLinkStyles, open: (String) -> Unit) {
    when (block) {
        NoticeBlock.Rule -> HorizontalDivider()
        is NoticeBlock.Heading -> NoticeTitle(block.text, block.level)
        is NoticeBlock.Paragraph -> NoticeParagraph(block, links, open)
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
