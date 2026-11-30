package com.midroid.mawaqititv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.midroid.mawaqititv.data.HisnTicker
import com.midroid.mawaqititv.data.SettingsRepo
import com.midroid.mawaqititv.ui.AboutScreen
import com.midroid.mawaqititv.ui.CityPickerScreen
import com.midroid.mawaqititv.ui.MainScreen
import com.midroid.mawaqititv.ui.MawaqitiTvTheme
import com.midroid.mawaqititv.ui.SettingsScreen
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

private enum class Screen { BOARD, SETTINGS, CITY, ABOUT }

class MainActivity : ComponentActivity() {
    internal val settingsRepo by lazy { SettingsRepo(this) }

    companion object {
        /** Test hook. Null uses the real clock. */
        @Volatile var nowOverride: ZonedDateTime? = null
        fun now(): ZonedDateTime = nowOverride ?: ZonedDateTime.now()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val repo = settingsRepo
        setContent {
            val settings by repo.state.collectAsState()
            var screen by rememberSaveable { mutableStateOf(Screen.BOARD) }
            var now by remember { mutableStateOf(MainActivity.now()) }
            LaunchedEffect(Unit) {
                while (true) {
                    now = MainActivity.now()
                    delay(1000L - System.currentTimeMillis() % 1000L)
                }
            }
            val hisn = remember { HisnTicker.load(this@MainActivity) }
            // Registered before the screen content so an editor's BackHandler (added later)
            // takes priority while the keyboard is open.
            BackHandler(enabled = screen != Screen.BOARD) {
                screen = if (screen == Screen.SETTINGS) Screen.BOARD else Screen.SETTINGS
            }
            MawaqitiTvTheme(settings.theme) {
                when (screen) {
                    Screen.BOARD -> MainScreen(
                        settings = settings,
                        now = now,
                        hisn = hisn,
                        onSettings = { screen = Screen.SETTINGS },
                    )
                    Screen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onChange = { repo.update(it) },
                        onClearManual = { repo.clearManual() },
                        onCity = { screen = Screen.CITY },
                        onAbout = { screen = Screen.ABOUT },
                        onBack = { screen = Screen.BOARD },
                    )
                    Screen.CITY -> CityPickerScreen(
                        settings = settings,
                        onSelect = { city ->
                            repo.update { it.copy(manual = null, place = city) }
                            screen = Screen.SETTINGS
                        },
                        onBack = { screen = Screen.SETTINGS },
                    )
                    Screen.ABOUT -> AboutScreen(onBack = { screen = Screen.SETTINGS })
                }
            }
        }
    }
}
