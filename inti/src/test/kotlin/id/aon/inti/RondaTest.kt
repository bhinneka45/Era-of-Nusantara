package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class RondaTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    )

    @Test fun jagabayaMemburuPenyusup() {
        val p = baru()
        val k = p.peta.kampung[0]
        val jaga = Warga(k.x + 6.5f, k.y + 0.5f, JenisUnit.JAGABAYA, 1).also(p::tambah)
        val susup = Warga(k.x + 13.5f, k.y + 0.5f, JenisUnit.PENYUSUP, 0).also(p::tambah)
        p.segarkanIntai()
        p.buruIntel(jaga)
        assertTrue(jaga.incaran === susup)
    }

    @Test fun jagabayaMerondaKotaSampaiDiperintah() {
        val p = baru()
        val c = p.pihak[1].candi
        val jaga = Warga(c.x + 3.5f, c.y + 3.5f, JenisUnit.JAGABAYA, 1).also(p::tambah)
        repeat(100) { p.majukan(0.1f) }
        assertTrue(jaga.patroli || jaga.jalur.isNotEmpty())
        assertTrue(hypot(jaga.x - c.x, jaga.y - c.y) < Intai.BATAS_KOTA)
        p.batalkan(jaga)
        assertTrue(!jaga.patroli)
    }

    @Test fun balaiSandiDanTelikSejakWanua() {
        assertTrue(JenisBangunan.BALAI_SANDI.zaman == Zaman.WANUA && Latihan.TELIK.zaman == Zaman.WANUA)
        assertTrue(JenisBangunan.BALAI_SANDI.kayu > JenisBangunan.RUMAH.kayu && JenisBangunan.BALAI_SANDI.batu == 0)
    }
}
