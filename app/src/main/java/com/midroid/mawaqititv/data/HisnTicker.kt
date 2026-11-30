package com.midroid.mawaqititv.data

import android.content.Context
import org.json.JSONObject

data class TickerItem(
    val id: String,
    val text: String,
    val chapterTitle: String,
    val ref: String,
) {
    val citation: String get() = "حصن المسلم — $chapterTitle — $ref"
}

/** Loads the verbatim Hisn al-Muslim asset, restricted to the chapters used by the TV ticker. */
object HisnTicker {
    val CHAPTER_IDS = listOf("h12", "h13", "h14", "h24", "h26", "h27", "h107", "h130")

    fun load(context: Context): List<TickerItem> =
        context.assets.open("hisn.json").bufferedReader(Charsets.UTF_8).use { it.readText() }.let(::parse)

    internal fun parse(json: String): List<TickerItem> {
        val wanted = CHAPTER_IDS.toSet()
        val categories = JSONObject(json).getJSONArray("categories")
        val out = mutableListOf<TickerItem>()
        for (i in 0 until categories.length()) {
            val category = categories.optJSONObject(i) ?: continue
            if (category.optString("id") !in wanted) continue
            val title = category.optString("title")
            val items = category.optJSONArray("items") ?: continue
            for (j in 0 until items.length()) {
                val item = items.optJSONObject(j) ?: continue
                val id = item.optString("id")
                val text = item.optString("text")
                val ref = item.optString("ref")
                if (id.isEmpty() || text.isEmpty() || ref.isEmpty() || title.isEmpty()) continue
                out += TickerItem(id = id, text = text, chapterTitle = title, ref = ref)
            }
        }
        return out
    }
}
