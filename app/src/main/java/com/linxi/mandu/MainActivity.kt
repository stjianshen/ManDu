package com.linxi.mandu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.linxi.mandu.data.settings.ReaderSettings
import com.linxi.mandu.ui.AppRoot
import com.linxi.mandu.ui.theme.ManDuTheme

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_INITIAL_ROUTE = "initial_route"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as App).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = ReaderSettings())
            ManDuTheme(palette = settings.themePalette) {
                val route = intent.getStringExtra(EXTRA_INITIAL_ROUTE)
                AppRoot(container, initialRoute = route)
            }
        }
    }
}
