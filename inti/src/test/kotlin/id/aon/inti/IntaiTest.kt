package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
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

    @Test fun selainTelikDanPenyusupSelaluTampak() {
        val p = baru()
        val (a, _) = pasang(p, 20f, JenisUnit.PRAJURIT)
        p.segarkanIntai()
        assertTrue(a.dilihat(1))
    }

    @Test fun palingBanyakTigaTelikDiBalaiSandi() {
        val p = baru()
        val s = p.pihak[0]
        s.zaman = Zaman.KEDATUAN
        val balai = Bangunan(JenisBangunan.BALAI_SANDI, s.candi.x + 6, s.candi.y, 0).also { s.gedung.add(it) }
        assertEquals(JenisBangunan.BALAI_SANDI, Latihan.TELIK.tempat)
        assertTrue(p.alasanTidakBisaLatih(s.candi, Latihan.TELIK) != null)
        repeat(Intai.MAKS) { p.tambah(Warga(balai.x + 3.5f, balai.y + 0.5f + it, JenisUnit.TELIK, 0)) }
        assertTrue(p.alasanTidakBisaLatih(balai, Latihan.TELIK)!!.startsWith("Paling banyak"))
    }

    @Test fun jagabayaMendeteksiTelikDanPenyusupDariJauh() {
        val p = baru()
        val (telik, _) = pasang(p, 20f, JenisUnit.TELIK)
        val penyusup = Warga(telik.x, telik.y + 0.5f, JenisUnit.PENYUSUP, 0).also(p::tambah)
        val jaga = Warga(telik.x + 5.5f, telik.y, JenisUnit.JAGABAYA, 1).also(p::tambah)
        p.segarkanIntai()
        assertTrue(telik.dilihat(1), "Jagabaya harus melihat Telik dari jauh")
        assertTrue(penyusup.dilihat(1), "Jagabaya harus melihat Penyusup dari jauh")
        jaga.x = telik.x + 12f
        p.segarkanIntai()
        assertTrue(!telik.dilihat(1) && !penyusup.dilihat(1), "Di luar jarak Jagabaya kembali tersembunyi")
    }

    @Test fun penyusupTersamarSampaiDidekatiJagabaya() {
        val p = baru()
        val (penyusup, lawan) = pasang(p, 1f, JenisUnit.PENYUSUP)
        p.segarkanIntai()
        assertTrue(p.tersamar(penyusup, 1))
        assertTrue(!p.tersamar(penyusup, 0))
        assertTrue(p.lawanDekat(lawan, 12f) !== penyusup)
        Warga(lawan.x, lawan.y, JenisUnit.JAGABAYA, 1).also(p::tambah)
        assertTrue(!p.tersamar(penyusup, 1))
    }

    @Test fun penyusupMembakarBangunanDanJagabayaMemadamkan() {
        val p = baru()
        val target = p.pihak[1].candi
        val nyawaAwal = target.nyawa
        val penyusup = Warga(target.x + 2.5f, target.y + 0.5f, JenisUnit.PENYUSUP, 0).also(p::tambah)
        p.gempur(target, penyusup)
        assertTrue(target.terbakar, "Bangunan harus terbakar setelah diserang Penyusup")
        val apiAwal = target.api
        p.majukanApi(2f)
        assertTrue(target.nyawa < nyawaAwal, "Api harus mengurangi nyawa bangunan")
        assertTrue(target.api < apiAwal, "Sisa waktu api berkurang")

        // Simpan dan pulihkan status api
        val salin = baru().also { it.pulihkan(p.simpan()) }
        assertTrue(salin.pihak[1].candi.terbakar, "Status terbakar harus tersimpan")

        // Jagabaya di sebelah bangunan langsung memadamkan api
        Warga(target.x + 2.5f, target.y + 1.0f, JenisUnit.JAGABAYA, 1).also(p::tambah)
        repeat(4) { p.majukanApi(1f) }
        assertTrue(!target.terbakar, "Jagabaya harus berhasil memadamkan api")
    }
}
