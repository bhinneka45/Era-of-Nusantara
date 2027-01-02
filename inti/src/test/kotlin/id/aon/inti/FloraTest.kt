package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FloraTest {
    private val peta = Nusantara.buat()

    private fun petak() = (0 until peta.tinggi).asSequence().flatMap { y -> (0 until peta.lebar).asSequence().map { x -> x to y } }

    @Test
    fun semuaTanamanMunculDiPeta() {
        val muncul = HashSet<Tanaman>()
        for ((x, y) in petak()) {
            if (peta.medan(x, y) == Medan.LAUT) continue
            muncul.add(Flora.pohon(peta, x, y))
            Flora.pangan(peta, x, y)?.let { muncul.add(it) }
            muncul.add(Flora.pantai(x, y))
        }
        assertEquals(Tanaman.values().toSet(), muncul)
    }

    @Test
    fun pohonPanganTidakMenjadiPohonKayu() {
        val pangan = Tanaman.values().filter { it >= Tanaman.PISANG }.toSet()
        assertTrue(petak().none { (x, y) -> Flora.pohon(peta, x, y) in pangan })
    }

    @Test
    fun ibuKotaBeradaDiBentangYangBenar() {
        val harapan = mapOf(
            "sriwijaya" to Bentang.SUMATRA, "majapahit" to Bentang.JAWA, "kutai" to Bentang.KALIMANTAN,
            "gowa" to Bentang.SULAWESI, "ternate" to Bentang.MALUKU, "selaparang" to Bentang.NUSA_TENGGARA,
        )
        for ((kode, bentang) in harapan) {
            val k = peta.kerajaan.first { it.kode == kode }
            assertEquals(bentang, Flora.bentang(k.x.toInt(), k.y.toInt()), kode)
        }
    }

    @Test
    fun semuaHiasanMunculDanTetapJarang() {
        val hitung = HashMap<Hijauan, Int>()
        var darat = 0
        for ((x, y) in petak()) {
            val isi = Flora.hiasan(peta, x, y)
            assertTrue(isi.size <= 6)
            assertEquals(isi, Flora.hiasan(peta, x, y))
            if (peta.medan(x, y).let { it == Medan.LAUT || it == Medan.SUNGAI || it == Medan.GUNUNG }) assertTrue(isi.isEmpty())
            else darat++
            for (h in isi) hitung[h] = (hitung[h] ?: 0) + 1
        }
        assertEquals(Hijauan.values().toSet(), hitung.keys)
        // Semak dan bunga tidak boleh memenuhi layar.
        val besar = hitung.filterKeys { it >= Hijauan.SEPATU }.values.sum()
        assertTrue(besar < darat / 5, "semak dan bunga $besar dari $darat petak")
    }
}
