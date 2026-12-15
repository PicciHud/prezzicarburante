package com.dado.prezzicarburante.feature.settings

import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R

@Composable
internal fun AboutContent(mapInformation: (@Composable () -> Unit)?) {
    val context = LocalContext.current
    val version = remember(context) {
        try {
            context.packageManager.getPackageInfo(
                context.packageName, PackageManager.PackageInfoFlags.of(0L),
            ).versionName?.takeIf { it.isNotBlank() }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }
    SettingsRow(
        R.string.about_version, R.drawable.ic_settings_info,
        value = version ?: stringResource(R.string.about_development),
    )
    SettingsDivider()
    ExternalAboutRow(
        R.string.about_license, R.drawable.ic_about_license, R.string.about_gpl_url,
        value = stringResource(R.string.about_gpl),
    )
    SettingsDivider()
    ExpandableAboutRow(
        R.string.about_search_privacy, R.drawable.ic_about_privacy,
        description = stringResource(R.string.about_search_data),
    )
    SettingsDivider()
    ExpandableAboutRow(
        R.string.about_prices, R.drawable.ic_station_pump,
        description = stringResource(R.string.about_mimit), value = stringResource(R.string.about_mimit_short),
    ) {
        AboutLink(R.string.about_open_data, R.string.about_open_data_url)
        AboutLink(R.string.about_iodl, R.string.about_iodl_url)
    }
    SettingsDivider()
    ExpandableAboutRow(
        R.string.about_areas, R.drawable.ic_about_areas,
        description = stringResource(R.string.about_istat), value = stringResource(R.string.about_istat_short),
    ) {
        AboutLink(R.string.about_catalogue, R.string.about_catalogue_url)
        AboutLink(R.string.about_cc, R.string.about_cc_url)
    }
    mapInformation?.invoke()
    SettingsDivider()
    ExternalAboutRow(
        R.string.about_source, R.drawable.ic_about_code, R.string.about_source_url,
        value = stringResource(R.string.app_name),
    )
}

@Composable
private fun ExternalAboutRow(title: Int, icon: Int, url: Int, value: String) {
    SettingsRow(
        title, icon, value = value,
        modifier = Modifier.clickable(
            role = Role.Button, onClickLabel = stringResource(R.string.about_open_external),
            onClick = externalLinkAction(url),
        ),
    ) {
        Icon(painterResource(R.drawable.ic_about_external), contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ExpandableAboutRow(
    title: Int,
    icon: Int,
    description: String,
    value: String? = null,
    links: (@Composable () -> Unit)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val state = stringResource(if (expanded) R.string.about_expanded else R.string.about_collapsed)
    SettingsRow(
        title, icon, value = value,
        modifier = Modifier.semantics {
            heading()
            stateDescription = state
        }.clickable(role = Role.Button) { expanded = !expanded },
        trailing = { SettingsChevron(expanded) },
    )
    if (expanded) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            Text(
                description, modifier = Modifier.padding(bottom = 8.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (links != null) FlowRow { links() }
        }
    }
}

@Composable
internal fun AboutEntry(title: Int, description: String, links: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp)) {
        Text(
            stringResource(title), modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            description, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(Modifier.padding(horizontal = 4.dp)) { links() }
    }
}

@Composable
private fun externalLinkAction(url: Int): () -> Unit {
    val context = LocalContext.current
    val handler = LocalUriHandler.current
    val address = stringResource(url)
    return {
        try {
            handler.openUri(address)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_LONG).show()
        }
    }
}

@Composable
internal fun AboutLink(label: Int, url: Int, compact: Boolean = false) {
    val open = externalLinkAction(url)
    if (compact) {
        Text(
            stringResource(label),
            modifier = Modifier.clickable(role = Role.Button, onClick = open).padding(horizontal = 8.dp, vertical = 6.dp),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelMedium,
        )
    } else {
        TextButton(onClick = open) { Text(stringResource(label)) }
    }
}
