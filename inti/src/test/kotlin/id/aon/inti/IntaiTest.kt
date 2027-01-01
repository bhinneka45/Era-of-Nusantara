package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class IntaiTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    )

    /** Dua orang jauh dari kota mana pun. */
    private fun pasang(p: Permainan, jarak: Float, jenis: JenisUnit): Pair<Warga, Warga> {
        val k = p.peta.kampung[0]
        val a = Warga(k.x + 6.5f, k.y + 0.5f, jenis, 0).also(p::tambah)
        val b = Warga(k.x + 6.5f + jarak, k.y + 0.5f, JenisUnit.PRAJURIT, 1).also(p::tambah)
        return a to b
    }

    @Test fun telikBaruKetahuanDariDekat() {
        val p = baru()
        val (telik, lawan) = pasang(p, 4f, JenisUnit.TELIK)
        p.segarkanIntai()
        assertTrue(!telik.dilihat(1))
        assertTrue(telik.dilihat(0))
        assertTrue(p.lawanDekat(lawan, 12f) !== telik)
        lawan.x = telik.x + 0.5f
        p.segarkanIntai()
        assertTrue(telik.dilihat(1))
    }

    @Test fun selainTelikSelaluTampak() {
        val p = baru()
        val (a, _) = pasang(p, 20f, JenisUnit.PRAJURIT)
        p.segarkanIntai()
        assertTrue(a.dilihat(1))
    }

    @Test fun paling_banyakTigaTelik() {
        val p = baru()
        val candi = p.pihak[0].candi
        repeat(Intai.MAKS) { p.tambah(Warga(candi.x + 3.5f, candi.y + 0.5f + it, JenisUnit.TELIK, 0)) }
        assertTrue(p.alasanTidakBisaLatih(candi, Latihan.TELIK)!!.startsWith("Paling banyak"))
    }
}
