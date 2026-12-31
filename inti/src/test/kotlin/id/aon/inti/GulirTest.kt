package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GulirTest {
    @Test fun isiYangMuatTidakDigulir() {
        val g = Gulir()
        g.atur(200f, 300f)
        g.geser(100f)
        assertEquals(0f, g.posisi)
        assertTrue(!g.perlu && !g.bisaKiri && !g.bisaKanan)
    }

    @Test fun gulirBerhentiDiKeduaUjung() {
        val g = Gulir()
        g.atur(500f, 300f)
        assertTrue(g.perlu && g.bisaKanan && !g.bisaKiri)
        g.geser(999f)
        assertEquals(200f, g.posisi)
        assertTrue(g.bisaKiri && !g.bisaKanan)
        g.geser(-999f)
        assertEquals(0f, g.posisi)
    }

    @Test fun panahMelompatSatuHalaman() {
        val g = Gulir()
        g.atur(1000f, 300f)
        g.halaman(1, 56f)
        assertEquals(244f, g.posisi)
        g.halaman(-1, 56f)
        assertEquals(0f, g.posisi)
    }

    @Test fun isiYangMenyusutMenarikPosisiKembali() {
        val g = Gulir()
        g.atur(1000f, 300f)
        g.geser(700f)
        g.atur(400f, 300f)
        assertEquals(100f, g.posisi)
    }
}
