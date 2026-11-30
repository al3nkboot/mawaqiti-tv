package com.midroid.mawaqititv

import com.midroid.mawaqititv.domain.ManualCoords
import com.midroid.mawaqititv.domain.ManualCoords.Error
import com.midroid.mawaqititv.domain.ManualCoords.Result
import org.junit.Assert.*
import org.junit.Test

class ManualCoordsParseTest {
    @Test fun decimalsAndArabicDigits() {
        assertEquals(30.0444, ManualCoords.parseNumber("30.0444")!!, 1e-9)
        assertEquals(30.0444, ManualCoords.parseNumber("30,0444")!!, 1e-9)
        assertEquals(31.2357, ManualCoords.parseNumber("٣١٫٢٣٥٧")!!, 1e-9)
        assertEquals(-33.5, ManualCoords.parseNumber(" -33.5 ")!!, 1e-9)
        assertNull(ManualCoords.parseNumber("abc")); assertNull(ManualCoords.parseNumber("")); assertNull(ManualCoords.parseNumber("1e5"))
    }
    @Test fun rangesAndZone() {
        val bad = ManualCoords.build("91", "-181", "", "Mars/Base") as Result.Bad
        assertEquals(setOf(Error.LAT, Error.LON, Error.ZONE), bad.errors)
        assertTrue(ManualCoords.build("90", "180", "", null) is Result.Ok)
        assertTrue(ManualCoords.build("-90", "-180", "", null) is Result.Ok)
        val ok = ManualCoords.build("30.0444", "31.2357", " بيتي ", "Africa/Cairo") as Result.Ok
        assertEquals("بيتي", ok.place.nameAr); assertEquals("Africa/Cairo", ok.place.zone); assertEquals(ManualCoords.ID, ok.place.id)
        val dev = ManualCoords.build("1", "2", "", null, deviceZone = "Asia/Muscat") as Result.Ok
        assertEquals("Asia/Muscat", dev.place.zone); assertEquals("إحداثيات يدوية", dev.place.nameAr)
    }
}
