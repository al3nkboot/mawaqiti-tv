package com.midroid.mawaqititv.ui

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.midroid.mawaqititv.R
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.TickerItem
import com.midroid.mawaqititv.domain.*
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

data class TickerEntry(val text: String, val citation: String?, val isAnnouncement: Boolean)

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
    Column(
        Modifier.fillMaxSize().testTag("main_board").background(MaterialTheme.colorScheme.background).padding(horizontal = 48.dp, vertical = 32.dp),
    ) {
        Header(settings, onSettings)
        if (state.phase == Phase.PRAYER_IN_PROGRESS) {
            InProgressBody(state, local, Modifier.weight(1f))
        } else {
            BoardBody(state, local, hijri, Modifier.weight(1f))
        }
        Ticker(ticker)
    }
}

@Composable
private fun Header(settings: AppSettings, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = settings.mosqueName.ifBlank { settings.place.nameAr },
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.primary,
            fontFamily = Amiri,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        SettingsButton(onSettings)
    }
}

@Composable
private fun BoardBody(state: DisplayState, local: ZonedDateTime, hijri: String, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.6f))
        Text(
            text = formatTime(local, true),
            color = MaterialTheme.colorScheme.onBackground,
            fontFamily = Amiri,
            fontWeight = FontWeight.Bold,
            fontSize = 112.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(formatGregorian(local.toLocalDate(), true), fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("•", fontSize = 24.sp, color = MaterialTheme.colorScheme.outline)
            Text(hijri, fontSize = 26.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = stringResource(
                if (state.phase == Phase.COUNTDOWN_TO_IQAMA) R.string.iqama_after else R.string.adhan_after,
            ),
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = PrayerEngine.formatCountdown(state.remaining),
            color = MaterialTheme.colorScheme.primary,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 64.sp,
            style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
        )
        Spacer(Modifier.weight(0.6f))
        PrayerTimesRow(state)
    }
}

@Composable
private fun PrayerTimesRow(state: DisplayState) {
    Row(
        Modifier.fillMaxWidth().height(116.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val c = MaterialTheme.colorScheme
        Prayer.entries.forEach { p ->
            val active = p == state.next
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) c.primary.copy(alpha = 0.16f) else c.surface)
                    .border(if (active) 2.dp else 1.dp, if (active) c.primary else c.outline, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = prayerName(p, state.day.date),
                    color = if (active) c.primary else c.onSurfaceVariant,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatTime(state.day[p], true),
                    color = if (active) c.primary else c.onSurface,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun InProgressBody(state: DisplayState, local: ZonedDateTime, modifier: Modifier) {
    Box(modifier.fillMaxWidth().testTag("prayer_in_progress")) {
        Text(
            text = formatTime(local, true),
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = Amiri,
            fontSize = 36.sp,
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.prayer_in_progress),
                color = MaterialTheme.colorScheme.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 100.sp,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = prayerName(state.next, state.day.date),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 44.sp,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Ticker(entries: List<TickerEntry>) {
    if (entries.isEmpty()) return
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
    Row(
        Modifier.fillMaxWidth().height(86.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
            .border(1.dp, c.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = item.text,
                modifier = Modifier.fillMaxWidth().basicMarquee(initialDelayMillis = 0),
                color = if (item.isAnnouncement) c.primary else c.onSurface,
                fontSize = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
            item.citation?.let {
                Spacer(Modifier.height(3.dp))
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
