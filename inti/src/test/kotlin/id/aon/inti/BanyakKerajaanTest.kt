package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BanyakKerajaanTest {
    private fun susunan(vararg kode: String, saya: Int = 0, tingkat: Kesulitan = Kesulitan.SULIT) =
        Susunan(kode.mapIndexed { i, k -> Peserta(k, if (i == saya) Kendali.MANUSIA else Kendali.KOMPUTER, tingkat) }, saya)

    private fun Permainan.jalan(detik: Int) = apply { repeat(detik * 20) { perbarui(0.05f) } }

    private fun robohkan(p: Permainan, nomor: Int, oleh: Int) {
        val penyerang = p.pihak[oleh].unit.first()
        val c = p.pihak[nomor].candi
        repeat(5000) { if (!c.runtuh) p.gempur(c, penyerang) }
        assertTrue(c.runtuh)
    }

    @Test fun kerajaanYangTidakIkutTidakPunyaKota() {
        val p = Permainan(Nusantara.buat(), susunan("mataram", "pajajaran"))
        assertEquals(6, p.peta.benda.size)
        assertEquals(listOf("Mataram Kuno", "Pajajaran"), (0 until p.banyakPihak).map { p.kerajaanDari(it).nama })
        val bali = p.peta.kerajaan.first { it.kode == "bali" }
        assertTrue(p.peta.bisaDilalui(bali.x.toInt(), bali.y.toInt() - 1), "bekas candi masih menutup petak")
    }

    @Test fun kerajaanKalahSatuPerSatuSampaiTinggalSatu() {
        val p = Permainan(Nusantara.buat(), susunan("mataram", "pajajaran", "majapahit", "bali")).jalan(5)
        robohkan(p, 1, 0)
        p.jalan(1)
        assertTrue(p.kalah(1) && !p.kalah(2))
        assertEquals(0, p.warga(1).size)
        assertTrue(p.bangunan(1).all { it.runtuh })
        assertEquals(null, p.hasil)
        robohkan(p, 2, 0)
        p.jalan(1)
        assertEquals(null, p.hasil)
        robohkan(p, 3, 0)
        assertEquals(0, p.hasil)
    }

    @Test fun pemainYangKalahMembiarkanYangLainMeneruskan() {
        val p = Permainan(Nusantara.buat(), susunan("mataram", "pajajaran", "majapahit")).jalan(5)
        robohkan(p, 0, 1)
        assertTrue(p.kalah(0) && p.hasil == null)
        val waktu = p.waktu
        p.jalan(30)
        assertTrue(p.waktu > waktu + 29f)
        assertTrue(p.warga(1).isNotEmpty() && p.warga(2).isNotEmpty())
    }

    @Test fun komputerSepulauSalingMenyerang() {
        val p = Permainan(Nusantara.buat(), susunan("pajajaran", "mataram", "majapahit", saya = -1, tingkat = Kesulitan.SANGAT_SULIT))
        var n = 0
        while (p.hasil == null && n++ < 60 * 45) p.jalan(1)
        assertTrue((0..2).count { p.kalah(it) } >= 1, "tidak ada yang kalah pada ${p.waktu}")
    }

    @Test fun komputerDiPulauLainMenungguKapal() {
        val p = Permainan(Nusantara.buat(), susunan("ternate", "gowa", saya = 0, tingkat = Kesulitan.SANGAT_SULIT))
        val gowa = p.pihak[1]
        val asal = p.peta.pulau(gowa.kerajaan.y.toInt() * p.peta.lebar + gowa.kerajaan.x.toInt())
        // Sebelum punya jung, tidak ada yang mencoba menyeberang dengan berenang.
        while (gowa.unit.none { it.jenis == JenisUnit.JUNG } && p.waktu < 900f) {
            p.jalan(1)
            assertTrue(gowa.unit.all { w -> w.jenis.laut || p.peta.pulau(p.petak(w)).let { it == asal || it < 0 } })
        }
        assertTrue(p.waktu < 900f, "gowa tidak membuat jung")
        assertEquals(null, p.hasil)
        assertTrue(gowa.gedung.size > 8, "gowa hanya ${gowa.gedung.size} bangunan")
    }

    @Test fun semuaKerajaanBersamaanTetapSamaDanBisaDipulihkan() {
        fun baru() = Permainan(Nusantara.buat(), Susunan(DaftarKerajaan.semua.map { Peserta(it.kode, Kendali.KOMPUTER, Kesulitan.SANGAT_SULIT) }, -1))
        val a = baru().jalan(240)
        val b = baru()
        assertTrue(b.pulihkan(a.simpan()))
        a.jalan(60); b.jalan(60)
        assertEquals(a.cap(), b.cap())
        for (s in a.pihak) assertTrue(s.gedung.size > 3, "${s.kerajaan.nama} belum membangun")
    }

    @Test fun kelebihanMengubahAngkanya() {
        val p = Permainan(Nusantara.buat(), Susunan(DaftarKerajaan.semua.map { Peserta(it.kode, Kendali.MANUSIA) }))
        fun nomor(kode: String) = p.susunan.peserta.indexOfFirst { it.kerajaan == kode }
        fun nyawa(kode: String, j: JenisUnit) = Warga(5f, 5f, j, nomor(kode)).also { p.tambah(it) }.nyawaPenuh
        assertTrue(nyawa("majapahit", JenisUnit.PRAJURIT) > nyawa("bali", JenisUnit.PRAJURIT))
        assertEquals(nyawa("majapahit", JenisUnit.PEMANAH), nyawa("bali", JenisUnit.PEMANAH))
        assertTrue(p.pihak[nomor("dipa")].candi.nyawaPenuh > p.pihak[nomor("bali")].candi.nyawaPenuh)
        assertEquals(p.pihak[nomor("bali")].kapasitas + 5, p.pihak[nomor("selaparang")].kapasitas)
        for (k in DaftarKerajaan.semua) assertTrue(k.kelebihan.teks.isNotEmpty() && k.sejarah.isNotEmpty() && k.pusat.isNotEmpty(), k.nama)
    }
}
