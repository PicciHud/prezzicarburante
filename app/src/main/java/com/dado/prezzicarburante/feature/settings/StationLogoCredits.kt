package com.dado.prezzicarburante.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.feature.search.StationBrandLogo

private data class LogoCredit(
    val brand: Int,
    val author: Int,
    val change: Int,
    val url: Int,
    val shareAlike: Boolean = false,
)

// Keep the pinned file revisions and credits in sync with assets/station-logos.txt.
private val logoCredits = listOf(
    LogoCredit(
        R.string.logo_credits_ip, R.string.logo_credits_ip_author, R.string.logo_credits_change_ip,
        R.string.logo_credits_ip_url,
    ),
    LogoCredit(
        R.string.logo_credits_q8, R.string.logo_credits_q8_author, R.string.logo_credits_change_vector,
        R.string.logo_credits_q8_url,
    ),
    LogoCredit(
        R.string.logo_credits_esso, R.string.logo_credits_esso_author, R.string.logo_credits_change_vector,
        R.string.logo_credits_esso_url,
    ),
    LogoCredit(
        R.string.logo_credits_tamoil, R.string.logo_credits_tamoil_author, R.string.logo_credits_change_vector,
        R.string.logo_credits_tamoil_url,
    ),
    LogoCredit(
        R.string.logo_credits_eni, R.string.logo_credits_eni_author, R.string.logo_credits_change_vector,
        R.string.logo_credits_eni_url,
    ),
    LogoCredit(
        R.string.logo_credits_giap, R.string.logo_credits_giap_author, R.string.logo_credits_change_giap,
        R.string.logo_credits_giap_url,
    ),
    LogoCredit(
        R.string.logo_credits_vega, R.string.logo_credits_vega_author, R.string.logo_credits_change_vega,
        R.string.logo_credits_vega_url,
    ),
    LogoCredit(
        R.string.logo_credits_costantin, R.string.logo_credits_costantin_author, R.string.logo_credits_change_costantin,
        R.string.logo_credits_costantin_url, shareAlike = true,
    ),
)

@Composable
internal fun StationLogoCredits() {
    ExpandableAboutRow(
        R.string.logo_credits_title, R.drawable.ic_about_license,
        description = stringResource(R.string.logo_credits_intro),
        value = stringResource(R.string.logo_credits_source),
    ) {
        logoCredits.forEachIndexed { index, credit ->
            if (index > 0) SettingsDivider()
            LogoAttribution(credit)
        }
    }
}

@Composable
private fun LogoAttribution(credit: LogoCredit) {
    val brand = stringResource(credit.brand)
    val typography = MaterialTheme.typography
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StationBrandLogo(brand)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(brand, Modifier.semantics { heading() }, style = typography.titleMedium)
            Text(stringResource(credit.author), style = typography.bodyMedium)
            if (!credit.shareAlike) {
                Text(stringResource(R.string.logo_credits_public), style = typography.labelLarge, color = secondary)
            }
            Text(stringResource(credit.change), style = typography.bodySmall, color = secondary)
            if (credit.shareAlike) {
                Text(stringResource(R.string.logo_credits_costantin_note), style = typography.bodySmall, color = secondary)
            }
            FlowRow {
                CommonsLink(brand, credit.url)
                if (credit.shareAlike) {
                    AboutLink(R.string.logo_credits_share_alike, R.string.logo_credits_share_alike_url)
                }
            }
        }
    }
}

@Composable
private fun CommonsLink(brand: String, url: Int) {
    val description = stringResource(R.string.logo_credits_source_description, brand)
    TextButton(onClick = externalLinkAction(url)) {
        Text(
            stringResource(R.string.logo_credits_source),
            Modifier.weight(1f, fill = false).clearAndSetSemantics { contentDescription = description },
        )
        Spacer(Modifier.width(6.dp))
        Icon(painterResource(R.drawable.ic_about_external), contentDescription = null, modifier = Modifier.size(18.dp))
    }
}
