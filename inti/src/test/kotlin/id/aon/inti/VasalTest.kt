package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VasalTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    )

    private fun pasukan(p: Permainan, i: Int, nomor: Int, banyak: Int): List<Warga> {
        val k = p.peta.kampung[i]
        return (0 until banyak).map { n -> Warga(k.x + 6.5f + n % 2, k.y - 1.5f + n / 2, JenisUnit.PRAJURIT, nomor).also(p::tambah) }
    }

    private fun jalankan(p: Permainan, detik: Float) { repeat((detik * 10).toInt()) { p.perbarui(0.1f) } }

    @Test fun upetiMenjadikanVasalDanPetiDatangTiapPagi() {
        val p = baru()
        p.sumberTakTerbatas = false
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 100
        assertTrue(!p.beriUpeti(0, 0))
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 200
        assertTrue(p.beriUpeti(0, 0))
        assertEquals(0, p.statusKampung(0).tuan)
        assertEquals(50, p.pihak[0].stok[Sumber.EMAS.ordinal])
        assertTrue(!p.beriUpeti(0, 0))
        val sebelum = p.pihak[0].stok[p.peta.kampung[0].hasil.ordinal]
        p.kirimPeti()
        assertTrue(p.pihak[0].stok[p.peta.kampung[0].hasil.ordinal] > sebelum)
    }

    @Test fun vasalKeempatHanyaMemberiSeparuh() {
        val p = baru()
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 1000
        for (i in 0..3) assertTrue(p.beriUpeti(i, 0))
        p.kirimPeti()
        val isi = p.kabarVasal.filter { it.teks.startsWith("Peti") }.map { it.teks.substringAfter("+").substringBefore(" ").toInt() }
        assertEquals(4, isi.size)
        assertTrue(isi[3] == Vasal.PETI_EMAS / 2 || isi[3] == Vasal.PETI_LAIN / 2)
    }

    @Test fun pasukanCukupMenaklukkanLaluDirebutKembali() {
        val p = baru()
        val a = pasukan(p, 0, 0, 8)
        assertEquals(8, p.suruhSerbuKampung(a, 0))
        jalankan(p, 60f)
        assertEquals(0, p.statusKampung(0).tuan)
        assertTrue(a.any { it.nyawa > 0 })
        for (w in a) w.nyawa = 0
        jalankan(p, 5f)
        val b = pasukan(p, 0, 1, 8)
        p.suruhSerbuKampung(b, 0)
        jalankan(p, 60f)
        assertEquals(1, p.statusKampung(0).tuan)
    }

    @Test fun satuPrajuritTidakCukupDanPenjagaPulih() {
        val p = baru()
        val a = pasukan(p, 0, 0, 1)
        p.suruhSerbuKampung(a, 0)
        jalankan(p, 60f)
        assertEquals(-1, p.statusKampung(0).tuan)
        jalankan(p, 200f)
        assertEquals(StatusKampung.NYAWA_PENUH, p.statusKampung(0).nyawa)
    }

    @Test fun simpananMengingatVasalDanPenyerbu() {
        val p = baru()
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 500
        p.beriUpeti(1, 0)
        p.suruhSerbuKampung(pasukan(p, 0, 0, 3), 0)
        jalankan(p, 3f)
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(0, q.statusKampung(1).tuan)
        assertEquals(p.cap(), q.cap())
    }
}
