package com.dado.prezzicarburante

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dado.prezzicarburante.data.cache.LastSearchDatabase
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.nearby.currentLocation
import com.dado.prezzicarburante.feature.search.MunicipalitySearchScreen
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearch
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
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
        val factory = viewModelFactory {
            initializer {
                val dao = LastSearchDatabase.open(applicationContext).lastSearchDao()
                val assets = applicationContext.assets
                MunicipalitySearchViewModel(LastSearchRepository(dao), { MunicipalityCatalogue.load(assets) })
            }
            initializer {
                NearbySearchViewModel({ currentLocation(app) }, { NearbySearch(NearbyAreaSelector.load(app.assets)) })
            }
        }
        nearby = ViewModelProvider(this, factory)[NearbySearchViewModel::class.java]
        val search = ViewModelProvider(this, factory)[MunicipalitySearchViewModel::class.java]
        setContent {
            PrezziCarburanteTheme {
                Surface { MunicipalitySearchScreen(search, nearby, ::startNearby) }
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

    private fun startNearby(fuel: SearchFuel, mode: ServiceMode) {
        if (nearby.state.value.busy) return
        nearby.prepare(fuel, mode)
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
