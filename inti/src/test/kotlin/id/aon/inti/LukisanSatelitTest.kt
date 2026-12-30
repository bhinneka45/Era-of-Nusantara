package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LukisanSatelitTest {
    private val peta = Nusantara.buat()
    private val lukisan = LukisanSatelit(peta, 1)

    private fun biru(c: Int) = (c and 255) > (c shr 16 and 255) + 30

    private fun cari(ok: (Int, Int) -> Boolean): Pair<Int, Int> {
        for (y in 20 until peta.tinggi - 20) for (x in 20 until peta.lebar - 20) if (ok(x, y)) return x to y
        error("tidak ditemukan")
    }

    private fun seluruh(x: Int, y: Int, r: Int, m: (Medan) -> Boolean) = (-r..r).all { b -> (-r..r).all { a -> m(peta.medan(x + a, y + b)) } }

    @Test
    fun lautBiruDanDaratTidak() {
        val (lx, ly) = cari { x, y -> seluruh(x, y, 4) { it == Medan.LAUT } }
        val (dx, dy) = cari { x, y -> seluruh(x, y, 3) { it == Medan.HUTAN || it == Medan.DATARAN } }
        assertTrue(biru(lukisan.warna(lx, ly)))
        assertTrue(!biru(lukisan.warna(dx, dy)))
        assertEquals(255, lukisan.warna(dx, dy) ushr 24)
    }

    @Test
    fun ronaMenggelapkanLautDalamSajaDanSelaluSama() {
        val rona = lukisan.rona()
        val (jx, jy) = cari { x, y -> seluruh(x, y, 18) { it == Medan.LAUT } }
        val (px, py) = cari { x, y -> peta.medan(x, y) == Medan.LAUT && peta.medan(x + 1, y) == Medan.PANTAI }
        assertTrue((rona[jy * peta.lebar + jx] ushr 24) > (rona[py * peta.lebar + px] ushr 24))
        assertTrue(rona.contentEquals(LukisanSatelit(peta, 1).rona()))
    }
}
