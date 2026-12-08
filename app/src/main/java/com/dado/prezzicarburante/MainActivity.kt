package com.dado.prezzicarburante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.lifecycle.ViewModelProvider
import com.dado.prezzicarburante.feature.search.MunicipalitySearchScreen
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.ui.theme.PrezziCarburanteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val search = ViewModelProvider(this)[MunicipalitySearchViewModel::class.java]
        setContent {
            PrezziCarburanteTheme {
                Surface { MunicipalitySearchScreen(search) }
            }
        }
    }
}
