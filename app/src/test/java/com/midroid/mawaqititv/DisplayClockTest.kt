package com.midroid.mawaqititv

import com.midroid.mawaqititv.data.Cities
import com.midroid.mawaqititv.domain.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class DisplayClockTest {
    private val place = Cities.byId("buraimi")!!
    private val calc = CalcSettings()
    private val date = LocalDate.of(2026, 10, 14) // Wednesday
    private val day = PrayerEngine.day(place, date, calc)
    private val iqama = mapOf(
        Prayer.FAJR to 20, Prayer.DHUHR to 15, Prayer.ASR to 15,
        Prayer.MAGHRIB to 10, Prayer.ISHA to 20,
    )
    private fun state(now: ZonedDateTime, duration: Int = 30, jumuah: LocalTime? = null, jumuahIqama: Int? = null) =
        DisplayClock.state(place, now, calc, iqama, duration, jumuah, jumuahIqama)

    @Test fun beforeAdhanCountsDown() {
        val now = day[Prayer.FAJR].minusMinutes(10)
        val s = state(now)
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.FAJR, s.next)
        assertEquals(day[Prayer.FAJR], s.target)
        assertEquals(Duration.ofMinutes(10), s.remaining)
        assertFalse(s.isJumuah)
    }

    @Test fun betweenAdhanAndIqama() {
        val s = state(day[Prayer.FAJR].plusMinutes(5))
        assertEquals(Phase.COUNTDOWN_TO_IQAMA, s.phase)
        assertEquals(Prayer.FAJR, s.next)
        assertEquals(day[Prayer.FAJR].plusMinutes(20), s.target)
        assertEquals(Duration.ofMinutes(15), s.remaining)
    }

    @Test fun duringPrayer() {
        val s = state(day[Prayer.FAJR].plusMinutes(25))
        assertEquals(Phase.PRAYER_IN_PROGRESS, s.phase)
        assertEquals(Prayer.FAJR, s.next)
        assertEquals(day[Prayer.FAJR].plusMinutes(50), s.target)
        assertEquals(Duration.ofMinutes(25), s.remaining)
    }

    @Test fun afterPrayerGoesToNextAdhan() {
        val s = state(day[Prayer.FAJR].plusMinutes(60))
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.SUNRISE, s.next)
        assertEquals(day[Prayer.SUNRISE], s.target)
    }

    @Test fun afterIshaWrapsToTomorrowFajr() {
        val s = state(day[Prayer.ISHA].plusMinutes(120))
        val tomorrowFajr = PrayerEngine.day(place, date.plusDays(1), calc)[Prayer.FAJR]
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.FAJR, s.next)
        assertEquals(tomorrowFajr, s.target)
        assertEquals(tomorrowFajr.toLocalDate(), s.target.toLocalDate())
    }

    @Test fun fridayJumuahOverridesDhuhr() {
        val friday = LocalDate.of(2026, 10, 16)
        val at = LocalTime.of(13, 15)
        val now = ZonedDateTime.of(friday, LocalTime.of(13, 0), place.zoneId)
        val s = state(now, jumuah = at)
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.DHUHR, s.next)
        assertTrue(s.isJumuah)
        assertEquals(ZonedDateTime.of(friday, at, place.zoneId), s.target)
        assertEquals(ZonedDateTime.of(friday, at, place.zoneId), s.day[Prayer.DHUHR])
    }

    @Test fun fridayWithoutJumuahUsesCalculatedDhuhr() {
        val friday = LocalDate.of(2026, 10, 16)
        val d = PrayerEngine.day(place, friday, calc)
        val s = state(d[Prayer.DHUHR].minusMinutes(5))
        assertEquals(Prayer.DHUHR, s.next)
        assertTrue(s.isJumuah)
        assertEquals(d[Prayer.DHUHR], s.target)
    }

    @Test fun fridayJumuahIqamaFallsBackToDhuhr() {
        val friday = LocalDate.of(2026, 10, 16)
        val at = LocalTime.of(13, 15)
        val s = state(ZonedDateTime.of(friday, LocalTime.of(13, 20), place.zoneId), jumuah = at)
        assertEquals(Phase.COUNTDOWN_TO_IQAMA, s.phase)
        assertEquals(ZonedDateTime.of(friday, LocalTime.of(13, 30), place.zoneId), s.target)
    }

    @Test fun sunriseHasNoIqamaOrProgress() {
        val s = state(day[Prayer.SUNRISE].plusMinutes(1))
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.DHUHR, s.next)
        assertEquals(day[Prayer.DHUHR], s.target)
    }

    @Test fun zeroIqamaStartsPrayerImmediately() {
        val s = state(day[Prayer.FAJR].plusMinutes(5), duration = 30,
            iqama = null)
        assertEquals(Phase.PRAYER_IN_PROGRESS, s.phase)
        assertEquals(day[Prayer.FAJR].plusMinutes(30), s.target)
    }

    @Test fun zeroDurationSkipsProgressAfterIqama() {
        val s = state(day[Prayer.FAJR].plusMinutes(25), duration = 0)
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.SUNRISE, s.next)
    }

    @Test fun zeroIqamaAndZeroDurationGoesToNextAdhan() {
        val s = state(day[Prayer.FAJR], duration = 0, iqama = null)
        assertEquals(Phase.COUNTDOWN_TO_ADHAN, s.phase)
        assertEquals(Prayer.SUNRISE, s.next)
        assertEquals(day[Prayer.SUNRISE], s.target)
    }

    private fun state(now: ZonedDateTime, duration: Int, iqama: Map<Prayer, Int>?): DisplayState =
        DisplayClock.state(
            place, now, calc,
            iqama ?: mapOf(Prayer.FAJR to 0, Prayer.DHUHR to 15, Prayer.ASR to 15, Prayer.MAGHRIB to 10, Prayer.ISHA to 20),
            duration,
        )
}
