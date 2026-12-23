package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KomputerTest {
    private fun baru(pilihan: Int = 0) = Permainan(Sumatera.buat(), pilihan = pilihan, cerdas = true)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 10) { p.perbarui(0.1f) }

    private fun komputerMenang(pilihan: Int) {
        val p = baru(pilihan)
        maju(p, 419)
        val rincian = "${p.bangunanMusuh.map { it.jenis }}, ${p.musuh.size} unit"
        assertTrue(p.bangunanMusuh.any { it.jenis == JenisBangunan.BARAK && it.selesai }, "tanpa barak: $rincian")
        assertTrue(p.bangunanMusuh.any { it.jenis == JenisBangunan.KEBUN && it.selesai }, "tanpa kebun: $rincian")
        assertTrue(p.musuh.count { it.prajurit } >= 5, "prajurit hanya ${p.musuh.count { it.prajurit }}: $rincian")
        assertEquals(null, p.hasil)
        var n = 0
        while (p.hasil == null && n++ < 90) maju(p, 10)
        assertEquals(MUSUH, p.hasil, "pemain diam tidak dikalahkan sampai ${p.waktu}")
        assertTrue(p.candi.runtuh && !p.adaKegiatan)
    }

    @Test fun komputerMelayuMembangunLaluMenang() = komputerMenang(0)

    @Test fun komputerSriwijayaMembangunLaluMenang() = komputerMenang(1)

    @Test fun pemainBisaMemilihMelayu() {
        val p = baru(1)
        assertEquals("Melayu", p.kerajaan.nama)
        assertEquals("candi_melayu", p.candi.gambar)
        assertEquals("Sriwijaya", p.kerajaanLawan.nama)
        assertEquals(6, p.musuh.size)
    }

    @Test fun merobohkanCandiLawanBerartiMenang() {
        val p = Permainan(Sumatera.buat())
        val c = p.bangunanMusuh.first()
        (-6..6).flatMap { dx -> (3..9).map { c.x + dx to c.y + it } }
            .filter { p.peta.bisaDilalui(it.first, it.second) }.take(25)
            .forEach { (x, y) -> p.tambah(Warga(x + 0.5f, y + 0.5f, true)) }
        p.pilihYang { it.prajurit }
        p.serang(c)
        maju(p, 120)
        assertEquals(PEMAIN, p.hasil, "candi sisa ${c.nyawa}")
    }

    @Test fun simpanDanPulihkanPermainanKomputer() {
        val p = baru()
        maju(p, 300)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.waktu, q.waktu)
        assertEquals(p.musuh.map { it.prajurit to it.nyawa }, q.musuh.map { it.prajurit to it.nyawa })
        assertEquals(p.bangunanMusuh.map { it.jenis to it.kemajuan }, q.bangunanMusuh.map { it.jenis to it.kemajuan })
        maju(q, 30)
    }

    @Test fun mengejarTidakPernahMundur() {
        val p = Permainan(Sumatera.buat())
        val c = p.candi
        val w = Warga(c.x + 0.5f, c.y + 6.5f, true).also { p.tambah(it) }
        p.pilih(w)
        p.perintahkan(w.x + 8, w.y)
        maju(p, 1)
        var sebelum = w.x
        // Perintah ulang di tengah jalan tidak boleh membuat unit melangkah balik.
        repeat(20) {
            p.perintahkan(c.x + 8.5f, c.y + 6.5f)
            p.perbarui(0.05f)
            assertTrue(w.x >= sebelum - 0.001f, "mundur dari $sebelum ke ${w.x}")
            sebelum = w.x
        }
    }
}
