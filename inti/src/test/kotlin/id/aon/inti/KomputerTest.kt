package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KomputerTest {
    private fun baru(pilihan: Int = 0) = Permainan(Sumatera.buat(), pilihan = pilihan, cerdas = true)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 10) { p.perbarui(0.1f) }

    private fun komputerMenang(pilihan: Int) {
        val p = baru(pilihan)
        maju(p, 400)
        val barak = p.bangunanMusuh.any { it.jenis == JenisBangunan.BARAK && it.selesai }
        val prajurit = p.musuh.count { it.prajurit }
        assertTrue(barak, "tidak membangun barak: ${p.bangunanMusuh.map { it.jenis }}, ${p.musuh.size} unit")
        assertTrue(prajurit >= 5, "prajurit hanya $prajurit, ${p.musuh.size} unit")
        assertEquals(null, p.hasil)
        var n = 0
        while (p.hasil == null && n++ < 60) maju(p, 10)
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
        assertTrue(q.bangunanMusuh.filter { !it.runtuh }.all { !q.peta.bisaDilalui(it.x, it.y) })
        maju(q, 30)
    }
}
