package com.dado.prezzicarburante.feature.settings

import android.content.pm.PackageManager
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R

@Composable
internal fun AboutContent() {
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
    AboutEntry(
        R.string.app_name,
        if (version == null) stringResource(R.string.about_development) else stringResource(R.string.about_version, version),
    ) {
        AboutLink(R.string.about_source, R.string.about_source_url)
        AboutLink(R.string.about_gpl, R.string.about_gpl_url)
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
    AboutEntry(R.string.about_search_privacy, stringResource(R.string.about_search_data)) {}
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
    AboutEntry(R.string.about_prices, stringResource(R.string.about_mimit)) {
        AboutLink(R.string.about_open_data, R.string.about_open_data_url)
        AboutLink(R.string.about_iodl, R.string.about_iodl_url)
    }
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
    AboutEntry(R.string.about_areas, stringResource(R.string.about_istat)) {
        AboutLink(R.string.about_catalogue, R.string.about_catalogue_url)
        AboutLink(R.string.about_cc, R.string.about_cc_url)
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
internal fun AboutLink(label: Int, url: Int, compact: Boolean = false) {
    val context = LocalContext.current
    val handler = LocalUriHandler.current
    val address = stringResource(url)
    val open: () -> Unit = {
        try {
            handler.openUri(address)
        } catch (_: IllegalArgumentException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, R.string.about_link_unavailable, Toast.LENGTH_LONG).show()
        }
    }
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
