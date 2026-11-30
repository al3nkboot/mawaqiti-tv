package com.midroid.mawaqititv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.midroid.mawaqititv.R
import com.midroid.mawaqititv.data.AppSettings
import com.midroid.mawaqititv.data.Cities
import com.midroid.mawaqititv.data.ThemeMode
import com.midroid.mawaqititv.domain.*
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onClearManual: () -> Unit,
    onCity: () -> Unit,
    onAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    val manual = settings.manual
    var lat by rememberSaveable(manual?.lat) { mutableStateOf(manual?.lat?.toString() ?: "") }
    var lon by rememberSaveable(manual?.lon) { mutableStateOf(manual?.lon?.toString() ?: "") }
    var name by rememberSaveable(manual?.nameAr) { mutableStateOf(manual?.nameAr ?: "") }
    var zone by rememberSaveable(manual?.zone) { mutableStateOf(manual?.zone ?: ZoneId.systemDefault().id) }
    var manualError by remember { mutableStateOf(false) }
    var newAnnouncement by rememberSaveable { mutableStateOf("") }

    fun setOffset(index: Int, value: Int) = onChange {
        it.copy(calc = it.calc.copy(adjustments = it.calc.adjustments.mapIndexed { i, v -> if (i == index) value else v }))
    }

    fun setIqama(p: Prayer, value: Int) = onChange {
        it.copy(iqama = it.iqama + (p to value.coerceIn(0, 60)))
    }

    fun setJumuah(t: LocalTime) = onChange { it.copy(jumuahTime = t) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("settings_list").background(MaterialTheme.colorScheme.background).padding(horizontal = 40.dp),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.settings),
                color = MaterialTheme.colorScheme.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 48.sp,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        item {
            TvClickRow(
                label = stringResource(R.string.section_city),
                value = settings.place.nameAr,
                onClick = onCity,
                modifier = Modifier.focusRequester(firstFocus),
            )
        }
        item { SectionTitle(stringResource(R.string.section_manual)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.manual_note), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                if (manual != null) {
                    Text(stringResource(R.string.manual_active), color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                }
                OutlinedTextField(
                    value = lat,
                    onValueChange = { lat = it; manualError = false },
                    label = { Text(stringResource(R.string.lat)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = lon,
                    onValueChange = { lon = it; manualError = false },
                    label = { Text(stringResource(R.string.lon)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.place_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = zone,
                    onValueChange = { zone = it; manualError = false },
                    label = { Text(stringResource(R.string.timezone)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (manualError) {
                    Text(stringResource(R.string.manual_error), color = MaterialTheme.colorScheme.error, fontSize = 18.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton(stringResource(R.string.save), onClick = {
                        when (val r = ManualCoords.build(lat, lon, name, zone)) {
                            is ManualCoords.Result.Ok -> {
                                manualError = false
                                onChange { it.copy(manual = r.place, place = r.place) }
                            }
                            is ManualCoords.Result.Bad -> manualError = true
                        }
                    }, modifier = Modifier.width(160.dp))
                    if (manual != null) {
                        TvButton(stringResource(R.string.clear_manual), onClick = {
                            manualError = false
                            onClearManual()
                        }, modifier = Modifier.width(250.dp))
                    }
                }
            }
        }

        item {
            ChoiceStepperRow(
                label = stringResource(R.string.section_method),
                value = methodName(settings.calc.method),
                onPrev = {
                    val v = Method.entries
                    onChange { it.copy(calc = it.calc.copy(method = v[(v.indexOf(it.calc.method) - 1 + v.size) % v.size])) }
                },
                onNext = {
                    val v = Method.entries
                    onChange { it.copy(calc = it.calc.copy(method = v[(v.indexOf(it.calc.method) + 1) % v.size])) }
                },
            )
        }
        item {
            ChoiceStepperRow(
                label = stringResource(R.string.section_asr),
                value = if (settings.calc.asr == Asr.HANAFI) stringResource(R.string.asr_hanafi) else stringResource(R.string.asr_shafi),
                onPrev = {
                    onChange { it.copy(calc = it.calc.copy(asr = if (it.calc.asr == Asr.HANAFI) Asr.SHAFI else Asr.HANAFI)) }
                },
                onNext = {
                    onChange { it.copy(calc = it.calc.copy(asr = if (it.calc.asr == Asr.HANAFI) Asr.SHAFI else Asr.HANAFI)) }
                },
            )
        }
        item {
            ChoiceStepperRow(
                label = stringResource(R.string.section_highlat),
                value = highLatName(settings.calc.highLat),
                onPrev = {
                    val v = HighLat.entries
                    onChange { it.copy(calc = it.calc.copy(highLat = v[(v.indexOf(it.calc.highLat) - 1 + v.size) % v.size])) }
                },
                onNext = {
                    val v = HighLat.entries
                    onChange { it.copy(calc = it.calc.copy(highLat = v[(v.indexOf(it.calc.highLat) + 1) % v.size])) }
                },
            )
        }

        item { SectionTitle(stringResource(R.string.section_offsets)) }
        items(Prayer.entries) { p ->
            val value = settings.calc.adjustments.getOrElse(p.ordinal) { 0 }
            StepperRow(
                label = prayerName(p),
                value = if (value > 0) "+$value" else "$value",
                onPrev = { setOffset(p.ordinal, (value - 1).coerceIn(-60, 60)) },
                onNext = { setOffset(p.ordinal, (value + 1).coerceIn(-60, 60)) },
            )
        }

        item { SectionTitle(stringResource(R.string.section_iqama)) }
        items(Prayer.entries.filter { it != Prayer.SUNRISE }) { p ->
            val value = settings.iqama[p] ?: AppSettings.DEFAULT_IQAMA.getValue(p)
            StepperRow(
                label = prayerName(p),
                value = "$value",
                onPrev = { setIqama(p, value - 1) },
                onNext = { setIqama(p, value + 1) },
            )
        }
        item {
            StepperRow(
                label = stringResource(R.string.section_duration),
                value = "${settings.prayerDurationMinutes}",
                onPrev = { onChange { it.copy(prayerDurationMinutes = (it.prayerDurationMinutes - 1).coerceIn(0, 180)) } },
                onNext = { onChange { it.copy(prayerDurationMinutes = (it.prayerDurationMinutes + 1).coerceIn(0, 180)) } },
            )
        }

        item {
            OutlinedTextField(
                value = settings.mosqueName,
                onValueChange = { v -> onChange { it.copy(mosqueName = v) } },
                label = { Text(stringResource(R.string.mosque_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item { SectionTitle(stringResource(R.string.section_announcements)) }
        if (settings.announcements.isEmpty()) {
            item { Text(stringResource(R.string.no_announcements), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 18.sp) }
        } else {
            itemsIndexed(settings.announcements) { index, text ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text, Modifier.weight(1f), fontSize = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    TvButton(
                        label = stringResource(R.string.remove),
                        onClick = { onChange { it.copy(announcements = it.announcements.filterIndexed { i, _ -> i != index }) } },
                        modifier = Modifier.width(110.dp),
                    )
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = newAnnouncement,
                    onValueChange = { newAnnouncement = it },
                    label = { Text(stringResource(R.string.announcement_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TvButton(
                    label = stringResource(R.string.add),
                    onClick = {
                        val text = newAnnouncement.trim()
                        if (text.isNotEmpty()) {
                            onChange { it.copy(announcements = it.announcements + text) }
                            newAnnouncement = ""
                        }
                    },
                    modifier = Modifier.width(140.dp),
                )
            }
        }

        item { SectionTitle(stringResource(R.string.section_jumuah)) }
        val jumuah = settings.jumuahTime
        if (jumuah == null) {
            item { Text(stringResource(R.string.jumuah_auto), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 18.sp) }
        }
        item {
            StepperRow(
                label = stringResource(R.string.jumuah_hour),
                value = jumuah?.let { "%02d".format(Locale.ROOT, it.hour) } ?: "—",
                onPrev = { setJumuah((jumuah ?: LocalTime.of(12, 30)).minusHours(1)) },
                onNext = { setJumuah((jumuah ?: LocalTime.of(12, 30)).plusHours(1)) },
            )
        }
        item {
            StepperRow(
                label = stringResource(R.string.jumuah_minute),
                value = jumuah?.let { "%02d".format(Locale.ROOT, it.minute) } ?: "—",
                onPrev = { setJumuah((jumuah ?: LocalTime.of(12, 30)).minusMinutes(5)) },
                onNext = { setJumuah((jumuah ?: LocalTime.of(12, 30)).plusMinutes(5)) },
            )
        }
        if (jumuah != null) {
            item {
                TvClickRow(
                    label = stringResource(R.string.clear_jumuah),
                    value = "%02d:%02d".format(Locale.ROOT, jumuah.hour, jumuah.minute),
                    onClick = { onChange { it.copy(jumuahTime = null) } },
                )
            }
        }
        val jumuahIqama = settings.jumuahIqamaMinutes
        val dhuhrIqama = settings.iqama[Prayer.DHUHR] ?: AppSettings.DEFAULT_IQAMA.getValue(Prayer.DHUHR)
        item {
            StepperRow(
                label = stringResource(R.string.jumuah_iqama),
                value = jumuahIqama?.toString() ?: stringResource(R.string.jumuah_iqama_auto),
                onPrev = { onChange { it.copy(jumuahIqamaMinutes = ((jumuahIqama ?: dhuhrIqama) - 1).coerceIn(0, 60)) } },
                onNext = { onChange { it.copy(jumuahIqamaMinutes = ((jumuahIqama ?: dhuhrIqama) + 1).coerceIn(0, 60)) } },
            )
        }
        if (jumuahIqama != null) {
            item {
                TvClickRow(
                    label = stringResource(R.string.reset_default),
                    value = stringResource(R.string.jumuah_iqama_auto),
                    onClick = { onChange { it.copy(jumuahIqamaMinutes = null) } },
                )
            }
        }

        item {
            val v = settings.hijriAdjust
            StepperRow(
                label = stringResource(R.string.section_hijri),
                value = if (v > 0) "+$v" else "$v",
                onPrev = { onChange { it.copy(hijriAdjust = (it.hijriAdjust - 1).coerceIn(-5, 5)) } },
                onNext = { onChange { it.copy(hijriAdjust = (it.hijriAdjust + 1).coerceIn(-5, 5)) } },
            )
        }
        item {
            ChoiceStepperRow(
                label = stringResource(R.string.section_theme),
                value = themeName(settings.theme),
                onPrev = {
                    onChange { it.copy(theme = if (it.theme == ThemeMode.GOLD) ThemeMode.DARK else ThemeMode.GOLD) }
                },
                onNext = {
                    onChange { it.copy(theme = if (it.theme == ThemeMode.GOLD) ThemeMode.DARK else ThemeMode.GOLD) }
                },
            )
        }

        item { SectionTitle(stringResource(R.string.section_boot)) }
        item {
            TvClickRow(
                label = stringResource(R.string.auto_start),
                value = stringResource(if (settings.autoStartOnBoot) R.string.on else R.string.off),
                onClick = { onChange { it.copy(autoStartOnBoot = !it.autoStartOnBoot) } },
            )
        }
        item {
            TvClickRow(label = stringResource(R.string.about), onClick = onAbout, modifier = Modifier.testTag("about"))
        }
        item {
            TvClickRow(label = stringResource(R.string.back), onClick = onBack, modifier = Modifier.testTag("settings_back"))
        }
    }
}

@Composable
fun CityPickerScreen(settings: AppSettings, onSelect: (Place) -> Unit, onBack: () -> Unit) {
    val firstFocus = remember { FocusRequester() }
    val firstCity = remember { Cities.all.first() }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
    val groups = remember { Cities.all.groupBy { it.countryAr.ifBlank { "أخرى" } } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("city_list").background(MaterialTheme.colorScheme.background).padding(horizontal = 40.dp),
        contentPadding = PaddingValues(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.choose_city),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = Amiri,
                    fontWeight = FontWeight.Bold,
                    fontSize = 44.sp,
                )
                TvButton(stringResource(R.string.back), onBack, Modifier.width(150.dp))
            }
        }
        groups.forEach { (country, cities) ->
            item(key = "country_$country") {
                Text(
                    text = country,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
                )
            }
            items(cities, key = { it.id }) { city ->
                TvClickRow(
                    label = city.nameAr,
                    value = if (city.id == settings.place.id) "✓" else "",
                    selected = city.id == settings.place.id,
                    onClick = { onSelect(city) },
                    modifier = if (city.id == firstCity.id) Modifier.focusRequester(firstFocus) else Modifier,
                )
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Box(
        Modifier.fillMaxSize().testTag("about_screen").background(MaterialTheme.colorScheme.background).padding(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.app_name),
                color = MaterialTheme.colorScheme.primary,
                fontFamily = Amiri,
                fontWeight = FontWeight.Bold,
                fontSize = 64.sp,
            )
            Text(
                text = stringResource(R.string.about_version, com.midroid.mawaqititv.BuildConfig.VERSION_NAME, com.midroid.mawaqititv.BuildConfig.VERSION_CODE),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 24.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.about_x), fontSize = 22.sp)
            Text("https://x.com/midroid5G", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
            Text(stringResource(R.string.about_paypal), fontSize = 22.sp)
            Text("https://paypal.me/Midroid5G", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.credit_hisn), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 17.sp)
            Text(stringResource(R.string.credit_adhan), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 17.sp)
            Spacer(Modifier.height(20.dp))
            TvButton(stringResource(R.string.back), onBack, Modifier.focusRequester(focus).width(200.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 26.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    )
}

@Composable
private fun ChoiceStepperRow(label: String, value: String, onPrev: () -> Unit, onNext: () -> Unit) {
    StepperRow(label, value, onPrev, onNext)
}

@Composable
private fun StepperRow(label: String, value: String, onPrev: () -> Unit, onNext: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .border(1.dp, c.outline, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(0.7f), fontSize = 22.sp, fontWeight = FontWeight.Medium)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.weight(1.3f), verticalAlignment = Alignment.CenterVertically) {
                StepButton("−", onPrev)
                Text(
                    text = value,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 22.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                StepButton("+", onNext)
            }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier.size(52.dp)
            .onFocusChanged { focused = it.isFocused }
            .border(if (focused) 3.dp else 1.dp, if (focused) c.primary else c.outline, RoundedCornerShape(10.dp)),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused) c.primary else c.surfaceVariant,
            contentColor = if (focused) c.onPrimary else c.onSurface,
        ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(label, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun TvClickRow(
    label: String,
    onClick: () -> Unit,
    value: String? = null,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp)
            .onFocusChanged { focused = it.isFocused }
            .border(
                if (focused) 3.dp else if (selected) 2.dp else 1.dp,
                if (focused || selected) c.primary else c.outline,
                RoundedCornerShape(12.dp),
            ),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused) c.primary else if (selected) c.primary.copy(alpha = 0.12f) else c.surface,
            contentColor = if (focused) c.onPrimary else if (selected) c.primary else c.onSurface,
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Start)
            if (value != null) {
                Text(value, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun highLatName(h: HighLat): String = stringResource(
    when (h) {
        HighLat.NONE -> R.string.hl_none
        HighLat.MIDDLE_OF_NIGHT -> R.string.hl_middle
        HighLat.SEVENTH_OF_NIGHT -> R.string.hl_seventh
        HighLat.TWILIGHT_ANGLE -> R.string.hl_twilight
    },
)

@Composable
private fun themeName(t: ThemeMode): String = stringResource(
    if (t == ThemeMode.GOLD) R.string.theme_gold else R.string.theme_dark,
)
