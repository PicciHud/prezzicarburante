package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.feature.settings.AboutLink
import com.dado.prezzicarburante.feature.settings.ExpandableAboutRow
import com.dado.prezzicarburante.feature.settings.externalLinkAction

internal data class MapConsentLabels(
    val status: Int? = null,
    val error: Int? = null,
    val reset: Int? = null,
)

internal fun MapDecision.settingsLabels(): MapConsentLabels = when (this) {
    MapDecision.Loading -> MapConsentLabels(status = R.string.map_choice_loading)
    MapDecision.Ask -> MapConsentLabels(status = R.string.map_choice_ask)
    MapDecision.Session -> MapConsentLabels(status = R.string.map_choice_session, reset = R.string.map_reset)
    MapDecision.Remembered -> MapConsentLabels(status = R.string.map_choice_remembered, reset = R.string.map_reset)
    MapDecision.Saving -> MapConsentLabels(status = R.string.map_choice_saving)
    // A read failure can hide an earlier acceptance on disk. Keep removal available.
    MapDecision.ReadError -> MapConsentLabels(error = R.string.map_read_error, reset = R.string.map_reset)
    MapDecision.WriteError -> MapConsentLabels(error = R.string.map_choice_write_error, reset = R.string.map_reset)
    MapDecision.ResetError -> MapConsentLabels(error = R.string.map_reset_error, reset = R.string.search_retry)
}

@Composable
internal fun MapInformation(decision: MapDecision, onReset: () -> Unit) {
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    ExpandableAboutRow(
        R.string.map_credits, R.drawable.ic_map,
        description = stringResource(R.string.map_credits_description),
    ) {
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            AboutLink(R.string.map_provider, R.string.map_provider_url, textAlign = TextAlign.Center)
            AboutLink(R.string.map_tiles, R.string.map_tiles_url, textAlign = TextAlign.Center)
            AboutLink(R.string.map_osm, R.string.map_osm_url, textAlign = TextAlign.Center)
        }
        OutlinedButton(
            onClick = { showLicenses = true },
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
            Icon(painterResource(R.drawable.ic_about_license), contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.map_notices), textAlign = TextAlign.Center)
        }
    }
    if (showLicenses) StyleNotices { showLicenses = false }

    val labels = decision.settingsLabels()
    ExpandableAboutRow(
        R.string.map_notice_title, R.drawable.ic_map_online,
        description = stringResource(R.string.map_notice),
        value = labels.status?.let { stringResource(it) },
        alwaysVisible = { MapConsentActions(labels, onReset) },
    ) {
        Text(
            stringResource(R.string.map_log_retention),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MapPolicyLink()
        Text(
            stringResource(R.string.map_guide),
            modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
        )
        MapGuide()
    }
}

@Composable
internal fun MapPolicyLink() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TextButton(onClick = externalLinkAction(R.string.map_policy_url)) {
            Text(
                stringResource(R.string.map_policy), modifier = Modifier.weight(1f, fill = false),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                painterResource(R.drawable.ic_about_external), contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MapConsentActions(labels: MapConsentLabels, onReset: () -> Unit) {
    labels.error?.let { error ->
        Text(
            stringResource(error),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium,
        )
    }
    labels.reset?.let { label ->
        OutlinedButton(
            onClick = onReset,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        ) {
            Text(stringResource(label), textAlign = TextAlign.Center)
        }
    }
}
