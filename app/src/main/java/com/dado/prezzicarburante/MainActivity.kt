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
import com.dado.prezzicarburante.data.nearby.approximateLocation
import com.dado.prezzicarburante.feature.search.MunicipalitySearchScreen
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearch
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.ui.theme.PrezziCarburanteTheme

class MainActivity : ComponentActivity() {
    private lateinit var nearby: NearbySearchViewModel
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        nearby.permissionResult(granted)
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
                NearbySearchViewModel({ approximateLocation(app) }, { NearbySearch(NearbyAreaSelector.load(app.assets)) })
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

    private fun startNearby(fuel: SearchFuel, mode: ServiceMode) {
        if (nearby.state.value.busy) return
        nearby.prepare(fuel, mode)
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        if (checkSelfPermission(coarse) == PackageManager.PERMISSION_GRANTED) {
            nearby.permissionResult(true)
        } else {
            permission.launch(coarse)
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations) nearby.stopLocating()
        super.onStop()
    }
}
