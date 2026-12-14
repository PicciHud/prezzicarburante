package com.dado.prezzicarburante

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dado.prezzicarburante.data.cache.LastSearchDatabase
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundaryReader
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.nearby.currentLocation
import com.dado.prezzicarburante.data.settings.SettingsDataStore
import com.dado.prezzicarburante.data.settings.SettingsRepository
import com.dado.prezzicarburante.data.settings.ThemePreference
import com.dado.prezzicarburante.feature.map.addMapModel
import com.dado.prezzicarburante.feature.map.createMapTab
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearch
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.searchDefaults
import com.dado.prezzicarburante.feature.settings.SettingsScreen
import com.dado.prezzicarburante.feature.settings.SettingsStatus
import com.dado.prezzicarburante.feature.settings.SettingsViewModel
import com.dado.prezzicarburante.ui.theme.PrezziCarburanteTheme

class MainActivity : ComponentActivity() {
    private lateinit var nearby: NearbySearchViewModel
    private val permission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Declining the upgrade may leave an earlier approximate grant in place.
        deliverLocationPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        val cache = LastSearchRepository(LastSearchDatabase.open(app).lastSearchDao())
        // The map tab is created before either search model. Release keeps no map references.
        var map: MapTab? = null
        val factory = viewModelFactory {
            addMapModel(app)
            initializer {
                MunicipalitySearchViewModel(
                    cache, { MunicipalityCatalogue.load(app.assets) },
                    loadBoundary = { MunicipalityBoundaryReader.load(app.assets, it) },
                    centreForMap = map?.municipalityCentre,
                )
            }
            initializer {
                NearbySearchViewModel(cache, { currentLocation(app) }, retainOrigin = map != null) {
                    NearbySearch(NearbyAreaSelector.load(app.assets))
                }
            }
            initializer {
                SettingsViewModel(SettingsRepository(SettingsDataStore.open(app)))
            }
        }
        val models = ViewModelProvider(this, factory)
        map = createMapTab(models)
        nearby = models[NearbySearchViewModel::class.java]
        val search = models[MunicipalitySearchViewModel::class.java]
        val settings = models[SettingsViewModel::class.java]
        setContent {
            val state by settings.state.collectAsState()
            var searchReady by remember { mutableStateOf(false) }
            LaunchedEffect(state.settings?.searchDefaults(), state.status) {
                if (state.status != SettingsStatus.Loading) {
                    applySearchSettings(settings, search, nearby)
                    searchReady = true
                }
            }
            PrezziCarburanteTheme(state.settings?.theme ?: ThemePreference.System) {
                val lightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
                SideEffect {
                    val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    window.insetsController?.setSystemBarsAppearance(if (lightSurface) mask else 0, mask)
                }
                if (searchReady) {
                    AppNavigation(search, nearby, ::startNearby, map, state.resetPending) {
                        SettingsScreen(state, settings, map?.information)
                    }
                } else {
                    Surface {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }
                }
            }
        }
    }

    private fun hasLocationPermission(permission: String) =
        checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    private fun deliverLocationPermissions() {
        nearby.permissionResult(
            preciseGranted = hasLocationPermission(Manifest.permission.ACCESS_FINE_LOCATION),
            approximateGranted = hasLocationPermission(Manifest.permission.ACCESS_COARSE_LOCATION),
        )
    }

    private fun startNearby() {
        if (!nearby.prepare()) return
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        if (nearby.needsPermissionRequest(hasLocationPermission(fine), hasLocationPermission(coarse))) {
            permission.launch(arrayOf(fine, coarse))
        } else {
            deliverLocationPermissions()
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations) nearby.stopLocating()
        super.onStop()
    }
}

internal suspend fun applySearchSettings(
    settings: SettingsViewModel,
    search: MunicipalitySearchViewModel,
    nearby: NearbySearchViewModel,
) {
    val state = settings.state.value
    search.setHistoryAvailable(state.status == SettingsStatus.Ready, nearby)
    if (state.status == SettingsStatus.Resetting) {
        settings.finishSearchReset { saved -> search.resetSearches(saved.searchDefaults(), nearby) }
    } else if (state.status == SettingsStatus.Ready) {
        val defaults = checkNotNull(state.settings).searchDefaults()
        search.updateDefaults(defaults)
        nearby.updateDefaults(defaults)
    }
}
