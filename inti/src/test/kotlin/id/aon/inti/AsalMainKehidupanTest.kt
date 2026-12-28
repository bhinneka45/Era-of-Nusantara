package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class AsalMainKehidupanTest {
    private fun sampai(p: Permainan, detik: Float, tiap: () -> Unit) {
        while (p.waktu < detik) { p.perbarui(0.05f); tiap() }
    }

    @Test fun pendudukMengobrolSiangDanWargaSepulangKerja() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        var penduduk = false
        var warga = false
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f) {
            if (p.insan.any { it.kegiatan == Kegiatan.NGOBROL }) penduduk = true
            if (p.warga.any { it.mengobrol }) warga = true
        }
        assertTrue(penduduk, "tidak ada penduduk yang mengobrol")
        assertTrue(warga, "tidak ada warga yang mengobrol sepulang kerja")
        assertTrue(p.warga.all { it.tidur }, "obrolan harus berakhir dengan tidur")
    }

    @Test fun tukangMenyapuAlunSaatSenggang() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        p.bangunGratis = true
        p.sumberTakTerbatas = true
        p.pilihSemua()
        var istana: Bangunan? = null
        cari@ for (r in 3..16) for (dy in -r..r) for (dx in -r..r) {
            istana = p.bangun(JenisBangunan.ISTANA, p.candi.x + dx, p.candi.y + dy)
            if (istana != null) break@cari
        }
        istana!!.kemajuan = istana!!.jenis.lamaBangun
        p.lengkapiPegawai()
        var menyapu = false
        sampai(p, Permainan.DETIK_SIANG - 40f) { if (p.warga.any { it.tukang && it.menyapu }) menyapu = true }
        assertTrue(menyapu, "tukang tidak pernah menyapu")
    }
}
