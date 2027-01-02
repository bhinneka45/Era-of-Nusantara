package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KentonganJagaTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    )

    private val jaga = listOf(Bunyi.KENTONGAN_PENYUSUP, Bunyi.KENTONGAN_TELIK, Bunyi.KENTONGAN_MUSUH)

    private fun pukulan(p: Permainan) = p.baruTerjadi.filter { it.bunyi in jaga }.map { it.bunyi }.also { p.baruTerjadi.clear() }

    @Test fun tiapMacamLawanPunyaKentonganDanTidakDiulangTerus() {
        val p = baru()
        val k = p.peta.kampung[0]
        fun orang(jenis: JenisUnit, dx: Float, nomor: Int) = Warga(k.x + 6.5f + dx, k.y + 0.5f, jenis, nomor).also(p::tambah)
        orang(JenisUnit.JAGABAYA, 0f, 0)
        p.baruTerjadi.clear()
        p.kentonganJaga(1f)
        assertEquals(emptyList(), pukulan(p))
        val musuh = orang(JenisUnit.PRAJURIT, 3f, 1)
        orang(JenisUnit.TELIK, 4f, 1)
        orang(JenisUnit.PENYUSUP, 5f, 1)
        p.kentonganJaga(1f)
        assertEquals(jaga.toSet(), pukulan(p).toSet())
        repeat(60) { p.kentonganJaga(1f) }
        assertEquals(emptyList(), pukulan(p))
        musuh.x += 40f
        repeat(25) { p.kentonganJaga(1f) }
        musuh.x -= 40f
        p.kentonganJaga(1f)
        assertEquals(listOf(Bunyi.KENTONGAN_MUSUH), pukulan(p))
    }

    @Test fun jagabayaBeroborHanyaSaatMalam() {
        val p = baru()
        val w = Warga(20.5f, 20.5f, JenisUnit.JAGABAYA, 0).also(p::tambah)
        assertTrue(!p.berobor(w))
        p.waktu = Permainan.DETIK_SIANG + 5f
        assertTrue(p.berobor(w))
    }
}
