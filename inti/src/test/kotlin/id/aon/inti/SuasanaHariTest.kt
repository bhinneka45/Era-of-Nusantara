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
    fun bagianHariBerurutan() {
        assertEquals(listOf("fajar", "pagi", "siang", "sore", "petang", "malam"), listOf(5f, 7f, 12f, 16f, 18f, 22f).map(SuasanaHari::nama))
        assertEquals(1f, SuasanaHari.pada(23f).malam)
        assertEquals(0f, SuasanaHari.pada(12f).malam)
    }

    @Test
    fun bayanganBerputarTanpaMelompat() {
        assertTrue(SuasanaHari.bayangan(7f).x < 0f && SuasanaHari.bayangan(17f).x > 0f)
        assertTrue(abs(SuasanaHari.bayangan(12f).x) < abs(SuasanaHari.bayangan(7f).x))
        var lalu = SuasanaHari.bayangan(0f)
        for (i in 1..2400) {
            val kini = SuasanaHari.bayangan(i / 100f)
            assertTrue(abs(kini.pekat - lalu.pekat) < 0.01f)
            // Arah hanya boleh cepat berubah selagi bayangannya nyaris hilang.
            if (abs(kini.x - lalu.x) > 0.05f) assertTrue(kini.pekat < 0.01f, "jam ${i / 100f}")
            lalu = kini
        }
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
            assertTrue(abs(kini.merah - lalu.merah) < 0.04f && abs(kini.biru - lalu.biru) < 0.04f)
            lalu = kini
        }
    }
}
