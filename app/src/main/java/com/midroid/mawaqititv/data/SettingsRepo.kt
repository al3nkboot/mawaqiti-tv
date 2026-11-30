package com.midroid.mawaqititv.data

import android.content.Context
import com.midroid.mawaqititv.domain.Asr
import com.midroid.mawaqititv.domain.CalcSettings
import com.midroid.mawaqititv.domain.HighLat
import com.midroid.mawaqititv.domain.ManualCoords
import com.midroid.mawaqititv.domain.Method
import com.midroid.mawaqititv.domain.Place
import com.midroid.mawaqititv.domain.Prayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import java.time.LocalTime
import java.time.ZoneId

enum class ThemeMode { GOLD, DARK }

data class AppSettings(
    val calc: CalcSettings = CalcSettings(),
    val place: Place = Cities.default,
    /** Manual coordinates; when set they override [place] until cleared. */
    val manual: Place? = null,
    val hijriAdjust: Int = 0,
    /** Iqama minutes after adhan for Fajr, Dhuhr, Asr, Maghrib, Isha. Sunrise is unused. */
    val iqama: Map<Prayer, Int> = DEFAULT_IQAMA,
    val prayerDurationMinutes: Int = 10,
    val mosqueName: String = "",
    val announcements: List<String> = emptyList(),
    val jumuahTime: LocalTime? = null,
    val jumuahIqamaMinutes: Int? = null,
    val theme: ThemeMode = ThemeMode.GOLD,
    val autoStartOnBoot: Boolean = true,
) {
    companion object {
        val DEFAULT_IQAMA = mapOf(
            Prayer.FAJR to 15, Prayer.DHUHR to 15, Prayer.ASR to 15,
            Prayer.MAGHRIB to 10, Prayer.ISHA to 15,
        )
    }
}

class SettingsRepo(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state

    private inline fun <reified E : Enum<E>> enumOr(key: String, def: E): E =
        sp.getString(key, null)?.let { v -> enumValues<E>().firstOrNull { it.name == v } } ?: def

    private fun load(): AppSettings {
        val city = sp.getString("place_id", null)?.let { Cities.byId(it) } ?: Cities.default
        val manual = if (sp.getBoolean("manual_on", false)) {
            val zone = sp.getString("manual_zone", null)?.takeIf { runCatching { ZoneId.of(it) }.isSuccess }
                ?: ZoneId.systemDefault().id
            Place(
                ManualCoords.ID,
                sp.getString("manual_ar", "")!!,
                sp.getString("manual_en", "")!!,
                java.lang.Double.longBitsToDouble(sp.getLong("manual_lat", 0L)),
                java.lang.Double.longBitsToDouble(sp.getLong("manual_lon", 0L)),
                zone,
            )
        } else null
        val announcements = sp.getString("announcements", null)?.let { raw ->
            runCatching {
                val a = JSONArray(raw)
                List(a.length()) { i -> a.getString(i) }
            }.getOrElse { emptyList() }
        } ?: emptyList()

        return AppSettings(
            calc = CalcSettings(
                method = enumOr("method", Method.OMAN),
                asr = enumOr("asr", Asr.SHAFI),
                highLat = enumOr("highlat", HighLat.NONE),
                adjustments = List(6) { sp.getInt("adj_$it", 0) },
            ),
            place = manual ?: city,
            manual = manual,
            hijriAdjust = sp.getInt("hijri_adj", 0),
            iqama = Prayer.entries.filter { it != Prayer.SUNRISE }.associateWith { p ->
                sp.getInt("iqama_${p.name.lowercase()}", AppSettings.DEFAULT_IQAMA.getValue(p))
            },
            prayerDurationMinutes = sp.getInt("prayer_duration", 10),
            mosqueName = sp.getString("mosque_name", "")!!,
            announcements = announcements,
            jumuahTime = sp.getString("jumuah_time", null)?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
            jumuahIqamaMinutes = sp.getInt("jumuah_iqama", -1).takeIf { it >= 0 },
            theme = enumOr("theme", ThemeMode.GOLD),
            autoStartOnBoot = sp.getBoolean("auto_start_boot", true),
        )
    }

    fun update(f: (AppSettings) -> AppSettings) {
        val r = f(_state.value)
        // manual coordinates win over a picked city until cleared
        val n = if (r.manual != null && r.place != r.manual) {
            if (r.place.id != ManualCoords.ID) savePlace(r.place)
            r.copy(place = r.manual)
        } else r
        sp.edit().apply {
            putString("method", n.calc.method.name)
            putString("asr", n.calc.asr.name)
            putString("highlat", n.calc.highLat.name)
            n.calc.adjustments.forEachIndexed { i, v -> putInt("adj_$i", v) }
            putInt("hijri_adj", n.hijriAdjust)
            Prayer.entries.filter { it != Prayer.SUNRISE }.forEach { p ->
                putInt("iqama_${p.name.lowercase()}", n.iqama[p] ?: AppSettings.DEFAULT_IQAMA.getValue(p))
            }
            putInt("prayer_duration", n.prayerDurationMinutes)
            putString("mosque_name", n.mosqueName)
            putString("announcements", JSONArray(n.announcements).toString())
            if (n.jumuahTime != null) putString("jumuah_time", n.jumuahTime.toString()) else remove("jumuah_time")
            if (n.jumuahIqamaMinutes != null) putInt("jumuah_iqama", n.jumuahIqamaMinutes) else remove("jumuah_iqama")
            putString("theme", n.theme.name)
            putBoolean("auto_start_boot", n.autoStartOnBoot)
            putBoolean("manual_on", n.manual != null)
            n.manual?.let { m ->
                putString("manual_ar", m.nameAr)
                putString("manual_en", m.nameEn)
                putLong("manual_lat", java.lang.Double.doubleToRawLongBits(m.lat))
                putLong("manual_lon", java.lang.Double.doubleToRawLongBits(m.lon))
                putString("manual_zone", m.zone)
            }
        }.apply()
        if (n.place.id != ManualCoords.ID) savePlace(n.place)
        _state.value = n
    }

    /** Clear manual coordinates and return to the last picked city. */
    fun clearManual() = update { it.copy(manual = null, place = basePlace()) }

    private fun basePlace(): Place = sp.getString("place_id", null)?.let { Cities.byId(it) } ?: Cities.default

    private fun savePlace(p: Place) = sp.edit().putString("place_id", p.id).apply()
}
