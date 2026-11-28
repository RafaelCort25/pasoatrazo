package com.pasoatrazo.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.pasoatrazo.ui.PasoApp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocalePreference.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val container = (application as PasoATrazoApplication).container
        setContent { PasoApp(container) }

        // Language changes need a fresh configuration, so mirror the setting and recreate once.
        lifecycleScope.launch {
            container.settingsRepository.observeSettings()
                .map { it.language.tag }
                .distinctUntilChanged()
                .collect { tag ->
                    if (LocalePreference.persist(this@MainActivity, tag) && !isFinishing) {
                        recreate()
                    }
                }
        }
    }
}