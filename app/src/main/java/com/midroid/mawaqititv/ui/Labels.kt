package com.midroid.mawaqititv.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.midroid.mawaqititv.R
import com.midroid.mawaqititv.domain.Method
import com.midroid.mawaqititv.domain.Prayer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun prayerName(p: Prayer, date: LocalDate? = null): String = stringResource(
    when (p) {
        Prayer.FAJR -> R.string.fajr
        Prayer.SUNRISE -> R.string.sunrise
        Prayer.DHUHR -> if (date?.dayOfWeek == DayOfWeek.FRIDAY) R.string.jumuah else R.string.dhuhr
        Prayer.ASR -> R.string.asr
        Prayer.MAGHRIB -> R.string.maghrib
        Prayer.ISHA -> R.string.isha
    }
)

@Composable
fun methodName(m: Method): String = stringResource(
    when (m) {
        Method.OMAN -> R.string.m_oman
        Method.UMM_AL_QURA -> R.string.m_uaq
        Method.MWL -> R.string.m_mwl
        Method.DUBAI -> R.string.m_dubai
        Method.QATAR -> R.string.m_qatar
        Method.KUWAIT -> R.string.m_kuwait
        Method.EGYPTIAN -> R.string.m_egypt
        Method.KARACHI -> R.string.m_karachi
        Method.ISNA -> R.string.m_isna
    }
)

/** 12-hour clock with Western digits and Arabic ص/م suffix.
 *  [compact] drops the suffix and zero-pads the hour for the dense board. */
fun formatTime(t: ZonedDateTime, arabic: Boolean, compact: Boolean = false): String {
    val h = t.hour % 12
    val hour = if (h == 0) 12 else h
    val body = if (compact) "%02d:%02d".format(Locale.ROOT, hour, t.minute)
        else "%d:%02d".format(Locale.ROOT, hour, t.minute)
    if (compact) return body
    return body + if (arabic) (if (t.hour < 12) " ص" else " م") else (if (t.hour < 12) " AM" else " PM")
}

/** HH:MM:SS, 12-hour, Western digits, no suffix. Ticks with the passed instant. */
fun formatClock(t: ZonedDateTime): String {
    val h = t.hour % 12
    return "%02d:%02d:%02d".format(Locale.ROOT, if (h == 0) 12 else h, t.minute, t.second)
}

fun dayOfWeekName(d: LocalDate, arabic: Boolean): String {
    val loc = if (arabic) Locale("ar") else Locale.ENGLISH
    return d.dayOfWeek.getDisplayName(TextStyle.FULL, loc)
}

/** Gregorian day, month, and year — day-of-week is shown separately on the board. */
fun formatGregorianDate(d: LocalDate, arabic: Boolean): String {
    val loc = if (arabic) Locale("ar") else Locale.ENGLISH
    val mon = d.month.getDisplayName(TextStyle.FULL, loc)
    return "${d.dayOfMonth} $mon ${d.year}"
}

fun formatGregorian(d: LocalDate, arabic: Boolean): String {
    val sep = if (arabic) "،" else ","
    return "${dayOfWeekName(d, arabic)}$sep ${formatGregorianDate(d, arabic)}"
}
