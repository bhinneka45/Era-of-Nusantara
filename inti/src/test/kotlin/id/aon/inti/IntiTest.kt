package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class IntiTest {
    private val peta = Peta.nusantara()

    private fun medanDi(bujur: Float, lintang: Float) =
        peta.medan(Peta.keX(bujur).toInt(), Peta.keY(lintang).toInt())

    @Test fun pulauBesarAdaDiTempatnya() {
        for ((b, l) in listOf(102f to -2f, 110f to -7.3f, 114f to -1f, 120f to -2.5f, 138f to -4f))
            assertNotEquals(Medan.LAUT, medanDi(b, l), "harus daratan: $b,$l")
    }

    @Test fun lautTetapLaut() {
        for ((b, l) in listOf(110f to -4f, 123f to -6.5f, 108f to 3f, 95f to -8f))
            assertTrue(medanDi(b, l) == Medan.LAUT, "harus laut: $b,$l")
    }

    @Test fun ibuKotaDiDataran() {
        for (k in Peta.KERAJAAN)
            assertTrue(peta.medan(k.x.toInt(), k.y.toInt()) == Medan.DATARAN, k.nama)
    }

    @Test fun zoomMenahanTitikJariDanPutarLayarMenahanPusat() {
        val kamera = Kamera(peta.lebar, peta.tinggi)
        kamera.aturLayar(1220f, 2712f, 150f)
        kamera.atur(74f, 58f, 40f)
        val x = kamera.kePetaX(300f)
        val y = kamera.kePetaY(900f)
        kamera.perbesar(1.5f, 300f, 900f)
        assertTrue(abs(kamera.kePetaX(300f) - x) < 0.01f && abs(kamera.kePetaY(900f) - y) < 0.01f)
        val px = kamera.pusatX
        kamera.aturLayar(2712f, 1220f, 150f)
        assertTrue(abs(kamera.pusatX - px) < 0.01f)
    }

    @Test fun kameraTidakKeluarPeta() {
        val kamera = Kamera(peta.lebar, peta.tinggi)
        kamera.aturLayar(1220f, 2712f, 150f)
        kamera.atur(0f, 0f, 40f)
        kamera.geser(10000f, 10000f)
        assertTrue(kamera.kePetaX(0f) >= -0.01f)
    }
}
