package com.midroid.mawaqititv.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.mawaqititv.MainActivity
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.Cities
import com.midroid.mawaqititv.data.ThemeMode
import com.midroid.mawaqititv.domain.Prayer
import com.midroid.mawaqititv.domain.PrayerEngine
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-w1920dp-h1080dp-land-xhdpi")
class ScreenshotsTvTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val shotsDir = File(System.getProperty("user.dir") ?: ".").let { cwd ->
        File(if (cwd.name == "app") cwd else File(cwd, "app"), "build/screenshots").apply { mkdirs() }
    }
    private val zone = ZoneId.of("Asia/Muscat")
    private val fixedNow = ZonedDateTime.of(2026, 10, 16, 11, 30, 0, 0, zone)

    @Before fun setUp() {
        MainActivity.nowOverride = fixedNow
        rule.runOnUiThread {
            rule.activity.settingsRepo.update {
                AppSettings(place = Cities.byId("muscat")!!, mosqueName = "مسجد التجارب", theme = ThemeMode.GOLD)
            }
        }
        rule.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
    }

    @After fun tearDown() {
        MainActivity.nowOverride = null
    }

    @Test fun render() {
        rule.onNodeWithTag("main_board").assertExists()
        shot("01_main_board_gold")

        rule.runOnUiThread { rule.activity.settingsRepo.update { it.copy(theme = ThemeMode.DARK) } }
        rule.waitForIdle()
        shot("02_main_board_dark")

        rule.runOnUiThread { rule.activity.settingsRepo.update { it.copy(theme = ThemeMode.GOLD) } }
        rule.waitForIdle()
        rule.onNodeWithTag("settings").performClick()
        rule.waitForIdle()
        shot("03_settings")

        rule.onNodeWithTag("settings_list").performScrollToNode(hasTestTag("about"))
        rule.onNodeWithTag("about").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("about_screen").assertExists()
        shot("04_about")

        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()

        val s = rule.activity.settingsRepo.state.value
        val day = PrayerEngine.day(s.place, fixedNow.toLocalDate(), s.calc)
        val iqama = s.iqama[Prayer.DHUHR] ?: 15
        MainActivity.nowOverride = day[Prayer.DHUHR].plusMinutes(iqama + 2L)
        rule.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
        rule.onNodeWithTag("prayer_in_progress").assertExists()
        shot("05_prayer_in_progress")
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val file = File(shotsDir, "$name.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        runCatching {
            val artifacts = File("/workspace/apps/mawaqiti-tv-artifacts/1.0.0/screenshots").apply { mkdirs() }
            file.copyTo(File(artifacts, file.name), overwrite = true)
        }.onFailure { println("Screenshot artifact copy failed: ${it.message}") }
    }
}
