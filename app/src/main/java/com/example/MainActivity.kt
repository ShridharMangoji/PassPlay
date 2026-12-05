package com.example

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PassPlayNavGraph
import com.example.ui.PassPlayViewModel
import com.example.ui.theme.PassPlayTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: PassPlayViewModel

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("passplay_locale", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", "en") ?: "en"
        super.attachBaseContext(wrapLocale(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val app = application as PassPlayApplication
        viewModel = ViewModelProvider(
            this,
            PassPlayViewModel.Factory(app.container)
        )[PassPlayViewModel::class.java]

        val systemReduceMotion = try {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            PassPlayTheme(reduceMotion = systemReduceMotion || !settings.animationsEnabled) {
                PassPlayNavGraph(
                    viewModel = viewModel,
                    onLanguageChanged = { code ->
                        getSharedPreferences("passplay_locale", Context.MODE_PRIVATE)
                            .edit()
                            .putString("lang", code)
                            .apply()
                        recreate()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val app = application as PassPlayApplication
        app.container.billingManager.queryPurchases()
    }

    override fun onDestroy() {
        if (isFinishing) {
            val app = application as PassPlayApplication
            app.container.feedback.release()
        }
        super.onDestroy()
    }

    companion object {
        private fun wrapLocale(context: Context, languageCode: String): Context {
            val locale = Locale.forLanguageTag(languageCode)
            Locale.setDefault(locale)
            val config = Configuration(context.resources.configuration)
            config.setLocale(locale)
            return context.createConfigurationContext(config)
        }
    }
}
