package app.novamouse

import android.os.Bundle
import android.graphics.Color
import android.view.KeyEvent
import app.novamouse.input.KeyRouter
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.navigation.NovaNavigation
import app.novamouse.presentation.MainViewModel
import app.novamouse.presentation.MappingViewModel
import app.novamouse.presentation.theme.NovaTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    private val mapping: MappingViewModel by viewModels { MappingViewModel.Factory }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        KeyRouter.target?.handleKey(event) == true || super.dispatchKeyEvent(event)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            NovaTheme(settings.accent, settings.pureBlack) { NovaNavigation(viewModel, mapping) }
        }
    }
}
