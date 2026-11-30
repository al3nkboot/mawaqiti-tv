package com.midroid.mawaqititv.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

enum class Phase { COUNTDOWN_TO_ADHAN, COUNTDOWN_TO_IQAMA, PRAYER_IN_PROGRESS }

data class DisplayState(
    val day: DayTimes,
    val next: Prayer,
    val isJumuah: Boolean,
    val phase: Phase,
    val target: ZonedDateTime,
    val remaining: Duration,
)

/** Turns prayer times + iqama settings into the current display phase. Pure Kotlin. */
object DisplayClock {
    fun state(
        place: Place,
        now: ZonedDateTime,
        calc: CalcSettings,
        iqamaMinutes: Map<Prayer, Int>,
        prayerDurationMinutes: Int,
        jumuahTime: LocalTime? = null,
        jumuahIqamaMinutes: Int? = null,
    ): DisplayState {
        val local = now.withZoneSameInstant(place.zoneId)
        val isFriday = local.dayOfWeek == DayOfWeek.FRIDAY
        var day = PrayerEngine.day(place, local.toLocalDate(), calc)
        if (isFriday && jumuahTime != null) {
            val jumuah = ZonedDateTime.of(local.toLocalDate(), jumuahTime, place.zoneId)
                .truncatedTo(ChronoUnit.MINUTES)
            day = day.copy(times = day.times + (Prayer.DHUHR to jumuah))
        }

        fun iqamaOf(p: Prayer): Int {
            val v = if (p == Prayer.DHUHR && isFriday) {
                jumuahIqamaMinutes ?: iqamaMinutes[p] ?: 0
            } else {
                iqamaMinutes[p] ?: 0
            }
            return v.coerceAtLeast(0)
        }

        var active: Prayer? = null
        var activePhase: Phase? = null
        var activeTarget: ZonedDateTime? = null
        val duration = prayerDurationMinutes.coerceAtLeast(0).toLong()

        for (p in Prayer.entries) {
            if (p == Prayer.SUNRISE) continue
            val adhan = day[p]
            if (local.isBefore(adhan)) continue
            val iqamaAt = adhan.plusMinutes(iqamaOf(p).toLong())
            val endAt = iqamaAt.plusMinutes(duration)
            if (iqamaOf(p) > 0 && local.isBefore(iqamaAt)) {
                active = p
                activePhase = Phase.COUNTDOWN_TO_IQAMA
                activeTarget = iqamaAt
            } else if (local.isBefore(endAt)) {
                active = p
                activePhase = Phase.PRAYER_IN_PROGRESS
                activeTarget = endAt
            }
        }

        if (active != null) {
            return DisplayState(
                day = day,
                next = active,
                isJumuah = isFriday && active == Prayer.DHUHR,
                phase = activePhase!!,
                target = activeTarget!!,
                remaining = Duration.between(local, activeTarget),
            )
        }

        val entry = day.times.entries.firstOrNull { it.value.isAfter(local) }
        val next = entry?.key ?: Prayer.FAJR
        val target = entry?.value
            ?: PrayerEngine.day(place, local.toLocalDate().plusDays(1), calc)[Prayer.FAJR]
        return DisplayState(
            day = day,
            next = next,
            isJumuah = isFriday && next == Prayer.DHUHR,
            phase = Phase.COUNTDOWN_TO_ADHAN,
            target = target,
            remaining = Duration.between(local, target),
        )
    }
}
