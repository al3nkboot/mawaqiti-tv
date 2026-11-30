package com.midroid.mawaqititv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.Cities
import com.midroid.mawaqititv.data.ThemeMode
import com.midroid.mawaqititv.domain.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private val previewZone = ZoneId.of("Asia/Muscat")
private val previewDate = LocalDate.of(2026, 10, 16) // Friday
private fun at(h: Int, m: Int) = ZonedDateTime.of(previewDate, LocalTime.of(h, m), previewZone)
private val previewDay = DayTimes(
    previewDate,
    linkedMapOf(
        Prayer.FAJR to at(4, 59), Prayer.SUNRISE to at(6, 15), Prayer.DHUHR to at(12, 7),
        Prayer.ASR to at(15, 26), Prayer.MAGHRIB to at(17, 55), Prayer.ISHA to at(19, 5),
    ),
)
private val previewSettings = AppSettings(
    mosqueName = "مسجد النور",
    place = Cities.byId("muscat")!!,
    theme = ThemeMode.GOLD,
)
private val previewTicker = listOf(
    TickerEntry("إعلان — يرجى ضبط الهواتف على الوضع الصامت", null, true),
    TickerEntry("إعلان — صلاة الجمعة الساعة 1:15", null, true),
)

@Preview(name = "Main board", widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun MainBoardPreview() {
    MawaqitiTvTheme(ThemeMode.GOLD) {
        MainBoard(
            settings = previewSettings,
            now = at(11, 30),
            state = DisplayState(
                day = previewDay,
                next = Prayer.DHUHR,
                isJumuah = true,
                phase = Phase.COUNTDOWN_TO_ADHAN,
                target = at(12, 7),
                remaining = Duration.ofMinutes(37),
            ),
            ticker = previewTicker,
            onSettings = {},
        )
    }
}

@Preview(name = "Prayer in progress", widthDp = 960, heightDp = 540, showBackground = true)
@Composable
private fun PrayerInProgressPreview() {
    MawaqitiTvTheme(ThemeMode.GOLD) {
        MainBoard(
            settings = previewSettings,
            now = at(18, 20),
            state = DisplayState(
                day = previewDay,
                next = Prayer.MAGHRIB,
                isJumuah = false,
                phase = Phase.PRAYER_IN_PROGRESS,
                target = at(18, 35),
                remaining = Duration.ofMinutes(15),
            ),
            ticker = previewTicker,
            onSettings = {},
        )
    }
}
