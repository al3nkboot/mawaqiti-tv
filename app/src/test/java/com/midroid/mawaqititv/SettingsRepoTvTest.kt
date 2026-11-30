package com.midroid.mawaqititv

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.Cities
import com.midroid.mawaqititv.data.SettingsRepo
import com.midroid.mawaqititv.data.ThemeMode
import com.midroid.mawaqititv.domain.Asr
import com.midroid.mawaqititv.domain.CalcSettings
import com.midroid.mawaqititv.domain.HighLat
import com.midroid.mawaqititv.domain.ManualCoords
import com.midroid.mawaqititv.domain.Method
import com.midroid.mawaqititv.domain.Place
import com.midroid.mawaqititv.domain.Prayer
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalTime

@RunWith(AndroidJUnit4::class) @Config(sdk = [35])
class SettingsRepoTvTest {
    private val ctx = ApplicationProvider.getApplicationContext<Context>()

    @Before fun clear() {
        ctx.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test fun freshDefaults() {
        val s = SettingsRepo(ctx).state.value
        assertEquals(Cities.default, s.place)
        assertNull(s.manual)
        assertEquals(CalcSettings(), s.calc)
        assertEquals(0, s.hijriAdjust)
        assertEquals(AppSettings.DEFAULT_IQAMA, s.iqama)
        assertEquals(10, s.prayerDurationMinutes)
        assertEquals("", s.mosqueName)
        assertTrue(s.announcements.isEmpty())
        assertNull(s.jumuahTime)
        assertNull(s.jumuahIqamaMinutes)
        assertEquals(ThemeMode.GOLD, s.theme)
        assertTrue(s.autoStartOnBoot)
    }

    @Test fun allFieldsRoundTrip() {
        val city = Cities.byId("cairo")!!
        val expected = AppSettings(
            calc = CalcSettings(Method.EGYPTIAN, Asr.HANAFI, HighLat.SEVENTH_OF_NIGHT, listOf(1, -2, 3, 4, -5, 6)),
            place = city,
            manual = null,
            hijriAdjust = -2,
            iqama = mapOf(
                Prayer.FAJR to 18, Prayer.DHUHR to 12, Prayer.ASR to 14,
                Prayer.MAGHRIB to 8, Prayer.ISHA to 17,
            ),
            prayerDurationMinutes = 22,
            mosqueName = "مسجد النور",
            announcements = listOf("الإعلان الأول", "سطر \"ثانٍ\"\nسطر جديد"),
            jumuahTime = LocalTime.of(13, 5),
            jumuahIqamaMinutes = 7,
            theme = ThemeMode.DARK,
            autoStartOnBoot = false,
        )
        SettingsRepo(ctx).update { expected }
        assertEquals(expected, SettingsRepo(ctx).state.value)
    }

    @Test fun manualOverridesCityAndClears() {
        val muscat = Cities.byId("muscat")!!
        val manual = Place(ManualCoords.ID, "بيتي", "Home", 30.0444, 31.2357, "Africa/Cairo")
        val repo = SettingsRepo(ctx)
        repo.update { it.copy(place = muscat) }
        repo.update { it.copy(manual = manual, place = manual) }
        assertEquals(manual, repo.state.value.place)
        assertEquals(manual, repo.state.value.manual)

        val reloaded = SettingsRepo(ctx).state.value
        assertEquals(manual, reloaded.manual)
        assertEquals(manual, reloaded.place)

        repo.update { it.copy(manual = null, place = muscat) }
        val cleared = SettingsRepo(ctx).state.value
        assertNull(cleared.manual)
        assertEquals(muscat, cleared.place)
    }
}
