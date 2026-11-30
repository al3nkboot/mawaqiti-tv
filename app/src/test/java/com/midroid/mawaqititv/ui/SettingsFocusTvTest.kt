package com.midroid.mawaqititv.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.mawaqititv.MainActivity
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.Cities
import com.midroid.mawaqititv.data.ThemeMode
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "ar-w1920dp-h1080dp-land-xhdpi")
class SettingsFocusTvTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val fixedNow = ZonedDateTime.of(
        2026, 10, 16, 11, 30, 0, 0, ZoneId.of("Asia/Muscat"),
    )

    @Before fun setUp() {
        MainActivity.nowOverride = fixedNow
        rule.runOnUiThread {
            rule.activity.settingsRepo.update {
                AppSettings(place = Cities.byId("muscat")!!, theme = ThemeMode.GOLD)
            }
        }
        rule.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()
        rule.onNodeWithTag("settings").performClick()
        rule.waitForIdle()
    }

    @After fun tearDown() {
        MainActivity.nowOverride = null
    }

    @Test fun dpadWalksEveryManualFieldWithoutOpeningTheIme() {
        assertFocused("settings_city")

        downFrom("settings_city")
        assertFocused("manual_lat")

        downFrom("manual_lat")
        assertFocused("manual_lon")

        downFrom("manual_lon")
        assertFocused("manual_name")

        downFrom("manual_name")
        assertFocused("manual_zone")

        downFrom("manual_zone")
        assertFocused("manual_save")

        // A later, non-editor row is still reachable (method stepper).
        downFrom("manual_save")
        rule.waitForIdle()
        val focused = focusedTags()
        assertTrue(
            "expected method stepper focus after manual_save, got $focused",
            focused.any { it.startsWith("settings_method") },
        )
    }

    private fun downFrom(tag: String) {
        rule.onNodeWithTag(tag).performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle()
    }

    private fun focusedTags(): List<String> {
        rule.waitForIdle()
        return rule.onAllNodes(isFocused())
            .fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
    }

    private fun assertFocused(tag: String) {
        val focused = focusedTags()
        assertTrue("expected $tag to be focused, focused=$focused", tag in focused)
    }
}
