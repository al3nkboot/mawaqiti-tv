package com.midroid.mawaqititv.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.midroid.mawaqititv.R
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.TickerItem
import com.midroid.mawaqititv.domain.*
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.sqrt

data class TickerEntry(val text: String, val citation: String?, val isAnnouncement: Boolean)

private val Ltr = TextStyle(textDirection = TextDirection.Ltr)
private const val NO_IQAMA = "—"

@Composable
fun MainScreen(
    settings: AppSettings,
    now: ZonedDateTime,
    hisn: List<TickerItem>,
    onSettings: () -> Unit,
) {
    val state = remember(settings, now) {
        DisplayClock.state(
            settings.place, now, settings.calc, settings.iqama,
            settings.prayerDurationMinutes, settings.jumuahTime, settings.jumuahIqamaMinutes,
        )
    }
    val announcementFmt = stringResource(R.string.announcement_fmt)
    val entries = remember(hisn, settings.announcements, announcementFmt) {
        hisn.map { TickerEntry(it.text, it.citation, false) } +
            settings.announcements.map { TickerEntry(announcementFmt.format(it), null, true) }
    }
    MainBoard(settings, now, state, entries, onSettings)
}

@Composable
fun MainBoard(
    settings: AppSettings,
    now: ZonedDateTime,
    state: DisplayState,
    ticker: List<TickerEntry>,
    onSettings: () -> Unit,
) {
    val local = now.withZoneSameInstant(settings.place.zoneId)
    val hijri = remember(settings.place, settings.calc, settings.hijriAdjust, now) {
        Hijri.format(Hijri.at(settings.place, now, settings.calc, settings.hijriAdjust), true)
    }
    val c = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .testTag("main_board")
            .background(c.background),
    ) {
        GeometricPattern(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 52.dp, vertical = 48.dp),
        ) {
            TopBar(settings, local.toLocalDate(), hijri)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
            Spacer(Modifier.height(8.dp))
            if (state.phase == Phase.PRAYER_IN_PROGRESS) {
                InProgressBody(state, local, Modifier.weight(1f))
            } else {
                BoardBody(settings, state, local, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            BottomBar(ticker, onSettings)
        }
    }
}

@Composable
private fun TopBar(settings: AppSettings, date: LocalDate, hijri: String) {
    val c = MaterialTheme.colorScheme
    // Equal side weights keep the day column on the screen center.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.verse_salah),
            modifier = Modifier.weight(1.15f),
            color = c.primary,
            fontFamily = Amiri,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 28.sp,
            textAlign = TextAlign.Start,
            maxLines = 3,
        )
        Text(
            text = dayOfWeekName(date, true),
            modifier = Modifier.weight(0.62f).padding(horizontal = 8.dp),
            color = c.onBackground,
            fontFamily = Amiri,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Column(Modifier.weight(1.15f), horizontalAlignment = Alignment.End) {
            Text(
                text = settings.mosqueName.ifBlank { settings.place.nameAr },
                color = c.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
            Text(
                text = formatGregorianDate(date, true),
                color = c.onBackground,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
            Text(
                text = hijri,
                color = c.primary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun BoardBody(settings: AppSettings, state: DisplayState, local: ZonedDateTime, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        PrayerTable(state, settings, Modifier.weight(1f).fillMaxHeight())
        Spacer(Modifier.width(24.dp))
        ClockPane(settings, state, local, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun PrayerTable(state: DisplayState, settings: AppSettings, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(4.dp))
            Spacer(Modifier.weight(1.15f))
            Text(
                text = stringResource(R.string.adhan),
                modifier = Modifier.weight(1f),
                color = c.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.iqama),
                modifier = Modifier.weight(1f),
                color = c.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        Prayer.entries.forEach { p ->
            val active = p == state.next
            val adhan = state.day[p]
            val iqama = tableIqama(settings, adhan, p)
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(if (active) c.primary.copy(alpha = 0.16f) else Color.Transparent),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                        .background(if (active) c.primary else Color.Transparent),
                )
                Text(
                    text = prayerName(p, state.day.date),
                    modifier = Modifier.weight(1.15f).padding(start = 10.dp),
                    color = if (active) c.primary else c.onBackground,
                    fontFamily = Amiri,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BoardDigits(
                    text = formatTime(adhan, true, compact = true),
                    modifier = Modifier.weight(1f),
                    color = if (active) c.primary else c.onBackground,
                    fontSize = 24.sp,
                )
                BoardDigits(
                    text = iqama?.let { formatTime(it, true, compact = true) } ?: NO_IQAMA,
                    modifier = Modifier.weight(1f),
                    color = if (active) c.primary else c.onBackground,
                    fontSize = 24.sp,
                )
            }
        }
    }
}

@Composable
private fun ClockPane(settings: AppSettings, state: DisplayState, local: ZonedDateTime, modifier: Modifier) {
    val adhan = fridayAdhan(settings, state, local)
    val iqama = fridayIqama(settings, adhan)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.8f))
        Text(
            text = formatClock(local),
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 72.sp,
            letterSpacing = 1.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            style = Ltr,
        )
        Spacer(Modifier.weight(0.45f))
        FridayRow(adhan, iqama)
        Spacer(Modifier.weight(0.28f))
    }
}

@Composable
private fun FridayRow(adhan: ZonedDateTime, iqama: ZonedDateTime) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier
            .border(1.dp, c.primary.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        FridayStack(stringResource(R.string.adhan), formatTime(adhan, true, compact = true))
        Text(
            text = stringResource(R.string.jumuah_row),
            color = c.primary,
            fontFamily = Amiri,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            maxLines = 1,
        )
        FridayStack(stringResource(R.string.iqama), formatTime(iqama, true, compact = true))
    }
}

@Composable
private fun FridayStack(label: String, time: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.primary,
            fontFamily = Amiri,
            fontSize = 13.sp,
            maxLines = 1,
        )
        BoardDigits(time, color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp)
    }
}

@Composable
private fun InProgressBody(state: DisplayState, local: ZonedDateTime, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().testTag("prayer_in_progress")) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatClock(local),
                color = c.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 36.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = Ltr,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.prayer_in_progress),
                color = c.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 76.sp,
                textAlign = TextAlign.Center,
                lineHeight = 88.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = prayerName(state.next, state.day.date),
                color = c.onBackground,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 40.sp,
            )
        }
    }
}

@Composable
private fun BoardDigits(
    text: String,
    modifier: Modifier = Modifier,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = fontSize,
        textAlign = TextAlign.Center,
        maxLines = 1,
        softWrap = false,
        style = Ltr,
    )
}

/** Quiet 8-pointed khatam lattice. Strokes only, low alpha, so the board stays readable. */
@Composable
private fun GeometricPattern(modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val step = 196.dp.toPx()
        val arm = 36.dp.toPx()
        val diag = arm * sqrt(2f)
        val stroke = Stroke(width = 1.15.dp.toPx())
        val ink = tint.copy(alpha = 0.085f)
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        val x0 = (size.width - (cols - 1) * step) / 2f
        val y0 = (size.height - (rows - 1) * step) / 2f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val center = Offset(x0 + c * step, y0 + r * step)
                drawPath(khatamSquare(center, arm), ink, style = stroke)
                drawPath(khatamDiamond(center, diag), ink, style = stroke)
            }
        }
    }
}

private fun khatamSquare(c: Offset, arm: Float) = Path().apply {
    moveTo(c.x - arm, c.y - arm)
    lineTo(c.x + arm, c.y - arm)
    lineTo(c.x + arm, c.y + arm)
    lineTo(c.x - arm, c.y + arm)
    close()
}

private fun khatamDiamond(c: Offset, r: Float) = Path().apply {
    moveTo(c.x, c.y - r)
    lineTo(c.x + r, c.y)
    lineTo(c.x, c.y + r)
    lineTo(c.x - r, c.y)
    close()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BottomBar(entries: List<TickerEntry>, onSettings: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(c.primary.copy(alpha = 0.7f)))
        Row(
            Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(c.surface)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TickerText(entries, Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            SettingsButton(onSettings)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TickerText(entries: List<TickerEntry>, modifier: Modifier) {
    if (entries.isEmpty()) {
        Spacer(modifier)
        return
    }
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(entries) {
        index = 0
        while (entries.size > 1) {
            delay(12_000)
            index = (index + 1) % entries.size
        }
    }
    val item = entries[index.coerceIn(0, entries.lastIndex)]
    val c = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.Center) {
        Text(
            text = item.text,
            modifier = Modifier.fillMaxWidth().basicMarquee(initialDelayMillis = 0),
            color = if (item.isAnnouncement) c.primary else c.onSurface,
            fontSize = 22.sp,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
        item.citation?.let {
            Spacer(Modifier.height(2.dp))
            Text(
                text = it,
                modifier = Modifier.fillMaxWidth().basicMarquee(initialDelayMillis = 1500),
                color = c.onSurfaceVariant,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    TvButton(
        label = stringResource(R.string.settings),
        onClick = onClick,
        modifier = Modifier.focusRequester(focus).width(190.dp).testTag("settings"),
    )
}

@Composable
internal fun TvButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.height(58.dp)
            .onFocusChanged { focused = it.isFocused }
            .border(if (focused) 4.dp else 2.dp, if (focused) c.primary else c.outline, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused) c.primary else c.surface,
            contentColor = if (focused) c.onPrimary else c.primary,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

private fun tableIqama(settings: AppSettings, adhan: ZonedDateTime, p: Prayer): ZonedDateTime? {
    if (p == Prayer.SUNRISE) return null
    val mins = (settings.iqama[p] ?: AppSettings.DEFAULT_IQAMA[p] ?: 0).coerceAtLeast(0)
    return adhan.plusMinutes(mins.toLong())
}

/** Jumuah adhan: explicit setting, otherwise today's Dhuhr (already the jumuah time on Friday). */
private fun fridayAdhan(settings: AppSettings, state: DisplayState, local: ZonedDateTime): ZonedDateTime {
    val t = settings.jumuahTime ?: return state.day[Prayer.DHUHR]
    return ZonedDateTime.of(local.toLocalDate(), t, settings.place.zoneId).truncatedTo(ChronoUnit.MINUTES)
}

private fun fridayIqama(settings: AppSettings, adhan: ZonedDateTime): ZonedDateTime {
    val mins = settings.jumuahIqamaMinutes
        ?: settings.iqama[Prayer.DHUHR]
        ?: AppSettings.DEFAULT_IQAMA.getValue(Prayer.DHUHR)
    return adhan.plusMinutes(mins.coerceAtLeast(0).toLong())
}
