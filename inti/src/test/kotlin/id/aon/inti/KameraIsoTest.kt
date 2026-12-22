package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class KameraIsoTest {
    private fun kamera() = KameraIso(120, 120).apply {
        aturLayar(1220f, 2712f, 30f, 240f)
        atur(90f, 90f, 100f)
    }

    private fun dekat(a: Float, b: Float) = abs(a - b) < 0.01f

    @Test fun bolakBalikLayarDanPeta() {
        val k = kamera()
        val px = k.keLayarX(93f, 88f)
        val py = k.keLayarY(93f, 88f)
        assertTrue(dekat(k.kePetaX(px, py), 93f) && dekat(k.kePetaY(px, py), 88f))
    }

    @Test fun geserMengikutiJari() {
        val k = kamera()
        val px = k.keLayarX(90f, 90f)
        k.geser(100f, 50f)
        assertTrue(dekat(k.keLayarX(90f, 90f), px + 100f))
    }

    @Test fun zoomMenahanTitikJari() {
        val k = kamera()
        val x = k.kePetaX(200f, 700f)
        val y = k.kePetaY(200f, 700f)
        k.perbesar(1.4f, 200f, 700f)
        assertTrue(dekat(k.kePetaX(200f, 700f), x) && dekat(k.kePetaY(200f, 700f), y))
    }
}
