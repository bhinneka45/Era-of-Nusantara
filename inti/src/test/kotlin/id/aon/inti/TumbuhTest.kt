package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TumbuhTest {
    private fun maju(p: Permainan, detik: Float) = repeat((detik * 10).toInt()) { p.perbarui(0.1f) }

    private fun habiskan(jenis: Sumber): Triple<Permainan, Int, Int> {
        val p = Permainan(Sumatera.buat(), jumlahWarga = 1)
        val (x, y) = (0 until p.peta.lebar).flatMap { x -> (0 until p.peta.tinggi).map { x to it } }
            .filter { p.peta.sumberDi(it.first, it.second) == jenis }
            .minByOrNull { kotlin.math.hypot(it.first - p.candi.x + 0f, it.second - p.candi.y + 0f) }!!
        // Sisakan satu, lalu biarkan warga mengambilnya.
        repeat(jenis.isi - 1) { p.peta.ambil(x, y) }
        p.pilihSemua()
        p.kumpulkan(x, y)
        var n = 0
        while (p.peta.sumberDi(x, y) != null && n++ < 600) p.perbarui(0.1f)
        p.perintahkan(p.candi.x + 3f, p.candi.y + 4f)
        return Triple(p, x, y)
    }

    private fun uji(jenis: Sumber, lama: Float) {
        val (p, x, y) = habiskan(jenis)
        assertEquals(null, p.peta.sumberDi(x, y))
        assertEquals(1, p.tunas.size)
        val q = Permainan(Sumatera.buat(), jumlahWarga = 1).also { it.pulihkan(p.simpan()) }
        for (g in listOf(p, q)) {
            maju(g, lama + 10)
            assertEquals(jenis, g.peta.sumberDi(x, y))
            assertEquals(jenis.isi, g.peta.sisaDi(x, y))
            assertTrue(g.tunas.isEmpty())
        }
    }

    @Test fun semakTumbuhLagi() = uji(Sumber.MAKANAN, Permainan.DETIK_TUMBUH_SEMAK)

    @Test fun pohonTumbuhLagi() = uji(Sumber.KAYU, Permainan.DETIK_TUMBUH_POHON)
}
