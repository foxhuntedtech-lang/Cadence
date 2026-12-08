package com.cadence.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cadence.app.data.PreferencesRepository
import com.cadence.app.ui.MainScreen
import com.cadence.app.ui.theme.CadenceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = PreferencesRepository.getInstance(applicationContext)
        setContent {
            CadenceTheme {
                MainScreen(repository = repository)
            }
        }
    }
}
