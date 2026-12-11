package com.dado.prezzicarburante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dado.prezzicarburante.data.cache.LastSearchDatabase
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.feature.search.MunicipalitySearchScreen
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.ui.theme.PrezziCarburanteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val factory = viewModelFactory {
            initializer {
                val dao = LastSearchDatabase.open(applicationContext).lastSearchDao()
                val assets = applicationContext.assets
                MunicipalitySearchViewModel(LastSearchRepository(dao), { MunicipalityCatalogue.load(assets) })
            }
        }
        val search = ViewModelProvider(this, factory)[MunicipalitySearchViewModel::class.java]
        setContent {
            PrezziCarburanteTheme {
                Surface { MunicipalitySearchScreen(search) }
            }
        }
    }
}
