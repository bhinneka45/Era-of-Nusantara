package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Komputer menyeberang laut. */
class ArmadaTest {
    private fun baru(vararg kode: String, tingkat: Kesulitan = Kesulitan.SULIT) =
        Permainan(Nusantara.buat(), Susunan(kode.map { Peserta(it, Kendali.KOMPUTER, tingkat) }, -1))

    private fun Permainan.jalan(detik: Int, sampai: () -> Boolean = { false }): Boolean {
        repeat(detik) {
            repeat(10) { perbarui(0.1f) }
            if (sampai()) return true
        }
        return false
    }

    private fun Permainan.adaPendarat() = pihak.any { s ->
        val rumah = peta.pulau(s.kerajaan.y.toInt() * peta.lebar + s.kerajaan.x.toInt())
        s.unit.any { it.tempur && !it.jenis.laut && it.diKapal == null && peta.pulau(petak(it)) != rumah }
    }

    @Test fun setiapTingkatMenyerangLewatLaut() {
        for (tingkat in Kesulitan.values()) {
            val p = baru("bali", "selaparang", tingkat = tingkat)
            assertTrue(p.jalan(35 * 60) { p.adaPendarat() }, "${tingkat.nama} tidak pernah mendarat")
        }
    }

    @Test fun pasukanTertinggalDijemput() {
        val p = baru("bali", "selaparang")
        val s = p.pihak[0]
        val (x, y) = p.letakDermaga(0)!!
        p.dirikan(Bangunan(JenisBangunan.DERMAGA, x, y, 0))
        val t = p.perairan.tujuanSekitar(x, y, p.perairan.utama, 1).first()
        p.tambah(Warga(t % p.peta.lebar + 0.5f, t / p.peta.lebar + 0.5f, JenisUnit.JUNG, 0))
        // Dua prajurit terdampar di Sumbawa, yang tidak ada kerajaannya di permainan ini.
        val darat = p.pencari[0].tujuanSekitar(470, 235, p.pencari[0].nomorDaratan(235 * p.peta.lebar + 470).also { assertTrue(it >= 0) }, 2)
        val regu = darat.map { Warga(it % p.peta.lebar + 0.5f, it / p.peta.lebar + 0.5f, JenisUnit.PRAJURIT, 0).also(p::tambah) }
        val rumah = p.peta.pulau(s.kerajaan.y.toInt() * p.peta.lebar + s.kerajaan.x.toInt())
        assertTrue(p.jalan(400) { regu.all { it.diKapal == null && p.peta.pulau(p.petak(it)) == rumah } }, "tidak dijemput")
    }

    @Test fun perangLautSamaPersisDiSetiapHp() {
        val a = baru("ternate", "jailolo", "gowa", tingkat = Kesulitan.SANGAT_SULIT)
        val b = baru("ternate", "jailolo", "gowa", tingkat = Kesulitan.SANGAT_SULIT)
        repeat(4) {
            a.jalan(240); b.jalan(240)
            assertEquals(a.cap(), b.cap(), "berbeda pada ${a.waktu}")
        }
        val c = baru("ternate", "jailolo", "gowa", tingkat = Kesulitan.SANGAT_SULIT)
        assertTrue(c.pulihkan(a.simpan()))
        a.jalan(120); c.jalan(120)
        assertEquals(a.cap(), c.cap(), "berbeda sesudah dipulihkan")
    }
}
