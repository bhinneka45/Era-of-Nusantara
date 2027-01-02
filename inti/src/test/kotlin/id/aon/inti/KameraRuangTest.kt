package id.aon.inti

import kotlin.test.Test
import kotlin.math.abs
import kotlin.test.assertTrue

class KameraRuangTest {
    private fun kamera() = Kamera(100, 100).apply {
        aturLayar(400f, 300f, 100f)
        atur(50f, 50f, 10f)
    }

    @Test
    fun petaBolehDigeserSejauhDaerahYangTertutupPapan() {
        val k = kamera()
        k.aturRuang(100f, 75f)
        k.atur(1000f, 1000f, 10f)
        // Tepi kanan dan bawah peta berhenti tepat di tepi papan.
        assertTrue(abs(k.keLayarX(100f) - 300f) < 0.01f)
        assertTrue(abs(k.keLayarY(100f) - 225f) < 0.01f)
    }

    @Test
    fun tanpaPapanBatasnyaTetap() {
        val k = kamera()
        k.atur(1000f, -1000f, 10f)
        assertTrue(abs(k.keLayarX(100f) - 400f) < 0.01f)
        assertTrue(abs(k.keLayarY(0f) - 0f) < 0.01f)
    }
}
