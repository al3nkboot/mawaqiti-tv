package com.midroid.mawaqititv

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.midroid.mawaqititv.data.HisnTicker
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class) @Config(sdk = [35])
class HisnTickerTest {
    @Test fun itemsMatchJsonVerbatimForSelectedChapters() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val json = ctx.assets.open("hisn.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val categories = JSONObject(json).getJSONArray("categories")

        val expected = mutableMapOf<String, JSONObject>()
        val titles = mutableMapOf<String, String>()
        for (i in 0 until categories.length()) {
            val category = categories.getJSONObject(i)
            if (category.getString("id") !in HisnTicker.CHAPTER_IDS) continue
            val title = category.getString("title")
            val items = category.getJSONArray("items")
            for (j in 0 until items.length()) {
                val item = items.getJSONObject(j)
                val id = item.getString("id")
                expected[id] = item
                titles[id] = title
            }
        }

        val actual = HisnTicker.load(ctx)
        assertEquals(79, expected.size)
        assertEquals(expected.size, actual.size)
        assertEquals(expected.keys, actual.map { it.id }.toSet())
        val byId = actual.associateBy { it.id }
        for ((id, item) in expected) {
            val ticker = byId.getValue(id)
            assertEquals("text $id", item.getString("text"), ticker.text)
            assertEquals("ref $id", item.getString("ref"), ticker.ref)
            assertEquals("title $id", titles.getValue(id), ticker.chapterTitle)
            assertEquals("citation $id", "حصن المسلم — ${titles.getValue(id)} — ${item.getString("ref")}", ticker.citation)
        }
    }
}
