package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import java.util.Locale

internal fun stationBrandLogoRes(brand: String?): Int? = when (brand?.trim()?.lowercase(Locale.ROOT)) {
    "api-ip", "ip" -> R.drawable.ic_brand_ip
    "q8" -> R.drawable.ic_brand_q8
    "esso" -> R.drawable.ic_brand_esso
    "tamoil" -> R.drawable.ic_brand_tamoil
    "agip eni", "agipeni", "eni" -> R.drawable.ic_brand_eni
    "giap" -> R.drawable.ic_brand_giap
    "vega" -> R.drawable.ic_brand_vega
    "costantin" -> R.drawable.ic_brand_costantin
    else -> null
}

// Shared by Compose tiles and the selected marker on the native map canvas.
internal fun stationBrandBackground(logoRes: Int): Int =
    if (logoRes == R.drawable.ic_brand_eni) 0xFF20242A.toInt() else 0xFFFFFFFF.toInt()

@Composable
internal fun StationBrandLogo(brand: String?, size: Dp = 40.dp) {
    val logo = stationBrandLogoRes(brand)
    val colors = MaterialTheme.colorScheme
    val background = if (logo == null) colors.surface else Color(stationBrandBackground(logo))
    Box(
        Modifier.size(size).background(background, RoundedCornerShape(25)),
        contentAlignment = Alignment.Center,
    ) {
        if (logo == null) {
            Icon(
                painterResource(R.drawable.ic_station_pump), contentDescription = null,
                modifier = Modifier.size(size * 0.6f), tint = colors.primary,
            )
        } else {
            Image(painterResource(logo), contentDescription = null, modifier = Modifier.size(size * 0.8f))
        }
    }
}
