package com.midroid.mawaqititv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

/** TV safe-area inset (~5% of 1080p). */
private val TvSafePadding = 48.dp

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
    val listState = rememberLazyListState()

    val manual = settings.manual
    var lat by rememberSaveable(manual?.lat) { mutableStateOf(manual?.lat?.toString() ?: "") }
    var lon by rememberSaveable(manual?.lon) { mutableStateOf(manual?.lon?.toString() ?: "") }
    var name by rememberSaveable(manual?.nameAr) { mutableStateOf(manual?.nameAr ?: "") }
    var zone by rememberSaveable(manual?.zone) { mutableStateOf(manual?.zone ?: ZoneId.systemDefault().id) }
    var manualError by remember { mutableStateOf(false) }
    var newAnnouncement by rememberSaveable { mutableStateOf("") }
    // Which row, if any, is in edit mode. Only one editor can be open at a time.
    var editingTag by rememberSaveable { mutableStateOf<String?>(null) }

    fun setOffset(index: Int, value: Int) = onChange {
        it.copy(calc = it.calc.copy(adjustments = it.calc.adjustments.mapIndexed { i, v -> if (i == index) value else v }))
    }

    fun setIqama(p: Prayer, value: Int) = onChange {
        it.copy(iqama = it.iqama + (p to value.coerceIn(0, 60)))
    }

    fun setJumuah(t: LocalTime) = onChange { it.copy(jumuahTime = t) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().testTag("settings_list")
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .padding(horizontal = TvSafePadding),
        contentPadding = PaddingValues(top = 32.dp, bottom = 140.dp),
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
                modifier = Modifier.focusRequester(firstFocus).testTag("settings_city"),
            )
        }
        item { SectionTitle(stringResource(R.string.section_manual)) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.manual_note), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                if (manual != null) {
                    Text(stringResource(R.string.manual_active), color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                }
            }
        }
        item {
            TvEditRow(
                label = stringResource(R.string.lat),
                value = lat,
                onValueChange = { lat = it; manualError = false },
                editing = editingTag == "manual_lat",
                onEdit = { editingTag = "manual_lat" },
                onDone = { editingTag = null },
                testTag = "manual_lat",
                keyboardType = KeyboardType.Decimal,
            )
        }
        item {
            TvEditRow(
                label = stringResource(R.string.lon),
                value = lon,
                onValueChange = { lon = it; manualError = false },
                editing = editingTag == "manual_lon",
                onEdit = { editingTag = "manual_lon" },
                onDone = { editingTag = null },
                testTag = "manual_lon",
                keyboardType = KeyboardType.Decimal,
            )
        }
        item {
            TvEditRow(
                label = stringResource(R.string.place_name),
                value = name,
                onValueChange = { name = it },
                editing = editingTag == "manual_name",
                onEdit = { editingTag = "manual_name" },
                onDone = { editingTag = null },
                testTag = "manual_name",
            )
        }
        item {
            TvEditRow(
                label = stringResource(R.string.timezone),
                value = zone,
                onValueChange = { zone = it; manualError = false },
                editing = editingTag == "manual_zone",
                onEdit = { editingTag = "manual_zone" },
                onDone = { editingTag = null },
                testTag = "manual_zone",
            )
        }
        if (manualError) {
            item {
                Text(stringResource(R.string.manual_error), color = MaterialTheme.colorScheme.error, fontSize = 18.sp)
            }
        }
        item {
            TvButton(stringResource(R.string.save), onClick = {
                editingTag = null
                when (val r = ManualCoords.build(lat, lon, name, zone)) {
                    is ManualCoords.Result.Ok -> {
                        manualError = false
                        onChange { it.copy(manual = r.place, place = r.place) }
                    }
                    is ManualCoords.Result.Bad -> manualError = true
                }
            }, modifier = Modifier.fillMaxWidth().testTag("manual_save"))
        }
        if (manual != null) {
            item {
                TvButton(stringResource(R.string.clear_manual), onClick = {
                    manualError = false
                    onClearManual()
                }, modifier = Modifier.fillMaxWidth())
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
                tag = "settings_method",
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
            TvEditRow(
                label = stringResource(R.string.mosque_name),
                value = settings.mosqueName,
                onValueChange = { v -> onChange { it.copy(mosqueName = v) } },
                editing = editingTag == "settings_mosque",
                onEdit = { editingTag = "settings_mosque" },
                onDone = { editingTag = null },
                testTag = "settings_mosque",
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
            TvEditRow(
                label = stringResource(R.string.announcement_hint),
                value = newAnnouncement,
                onValueChange = { newAnnouncement = it },
                editing = editingTag == "settings_announcement",
                onEdit = { editingTag = "settings_announcement" },
                onDone = { editingTag = null },
                testTag = "settings_announcement",
            )
        }
        item {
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

/**
 * TV-safe text editor row. It is a normal focusable row until OK/click starts edit mode; only then
 * is the TextField shown and the IME opened. Up/Down never enter edit mode from the row, and while
 * editing they close the IME and move focus to the adjacent row.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvEditRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    editing: Boolean,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val rowFocus = remember { FocusRequester() }
    val fieldFocus = remember { FocusRequester() }
    val bringRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var pendingMove by remember { mutableStateOf<FocusDirection?>(null) }
    var wasEditing by remember { mutableStateOf(false) }

    fun bringIntoView() {
        scope.launch { runCatching { bringRequester.bringIntoView() } }
    }

    LaunchedEffect(editing) {
        if (editing) {
            wasEditing = true
            keyboard?.show()
            fieldFocus.requestFocus()
            // Let the IME resize settle, then make sure the editor sits above it.
            delay(250)
            runCatching { bringRequester.bringIntoView() }
        } else if (wasEditing) {
            wasEditing = false
            withFrameNanos { }
            runCatching { rowFocus.requestFocus() }
            val move = pendingMove
            pendingMove = null
            if (move != null) runCatching { focusManager.moveFocus(move) }
            runCatching { bringRequester.bringIntoView() }
        }
    }

    // Consume Back only while editing so the keyboard closes instead of leaving Settings.
    BackHandler(enabled = editing) {
        keyboard?.hide()
        onDone()
    }

    Box(Modifier.fillMaxWidth().bringIntoViewRequester(bringRequester)) {
        if (editing) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    keyboard?.hide()
                    onDone()
                }),
                modifier = Modifier.fillMaxWidth()
                    .focusRequester(fieldFocus)
                    .testTag(testTag)
                    .semantics { contentDescription = label }
                    .onPreviewKeyEvent { e ->
                        val isVertical = e.key == Key.DirectionUp || e.key == Key.DirectionDown
                        if (!isVertical) return@onPreviewKeyEvent false
                        if (e.type == KeyEventType.KeyDown) {
                            pendingMove = if (e.key == Key.DirectionDown) FocusDirection.Down else FocusDirection.Up
                            keyboard?.hide()
                            onDone()
                        }
                        true
                    },
            )
        } else {
            TvClickRow(
                label = label,
                value = value.ifBlank { "—" },
                onClick = onEdit,
                modifier = Modifier.focusRequester(rowFocus)
                    .testTag(testTag)
                    .onFocusChanged { if (it.isFocused) bringIntoView() },
            )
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
        modifier = Modifier.fillMaxSize().testTag("city_list")
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = TvSafePadding),
        contentPadding = PaddingValues(top = 32.dp, bottom = 72.dp),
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
        Modifier.fillMaxSize().testTag("about_screen").background(MaterialTheme.colorScheme.background).padding(TvSafePadding),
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
private fun ChoiceStepperRow(label: String, value: String, onPrev: () -> Unit, onNext: () -> Unit, tag: String? = null) {
    StepperRow(label, value, onPrev, onNext, tag)
}

@Composable
private fun StepperRow(label: String, value: String, onPrev: () -> Unit, onNext: () -> Unit, tag: String? = null) {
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
                StepButton("−", onPrev, tag?.let { "${it}_prev" })
                Text(
                    text = value,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    textAlign = TextAlign.Center,
                    fontSize = 22.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                StepButton("+", onNext, tag?.let { "${it}_next" })
            }
        }
    }
}

@Composable
private fun StepButton(label: String, onClick: () -> Unit, tag: String? = null) {
    var focused by remember { mutableStateOf(false) }
    val c = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier.size(52.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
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
