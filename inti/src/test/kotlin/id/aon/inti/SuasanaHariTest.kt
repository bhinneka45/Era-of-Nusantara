package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SuasanaHariTest {
    @Test
    fun jamMulaiEnamDanBerputar() {
        assertEquals(6f, SuasanaHari.jam(0f))
        assertEquals(18f, SuasanaHari.jam(Permainan.DETIK_SIANG))
        assertEquals(6f, SuasanaHari.jam(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM))
    }

    @Test
    fun soreLebihHangatDariMalamDanPerubahannyaHalus() {
        val sore = SuasanaHari.pada(17.5f)
        val malam = SuasanaHari.pada(23f)
        assertTrue(sore.merah > sore.biru)
        assertTrue(malam.biru > malam.merah)
        var lalu = SuasanaHari.pada(0f)
        for (i in 1..480) {
            val kini = SuasanaHari.pada(i / 20f)
            assertTrue(abs(kini.merah - lalu.merah) < 0.02f && abs(kini.biru - lalu.biru) < 0.02f)
            lalu = kini
        }
    }
}
