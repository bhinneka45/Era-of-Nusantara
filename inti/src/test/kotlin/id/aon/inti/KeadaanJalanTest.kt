package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Jarak bangunan, jalan lurus, dan warga yang memilih lewat jalan ikut menentukan jalannya
 * permainan, jadi HP yang masuk di tengah (dari simpanan) harus tetap sama persis.
 */
class KeadaanJalanTest {
    private fun dunia() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("mataram", "pajajaran", "sriwijaya", "melayu").map { Peserta(it, Kendali.KOMPUTER, Kesulitan.SULIT) }, -1),
    ).also { p ->
        // Modal besar supaya cepat sampai ke istana; tanpa tukang istana tidak ada jalan baru.
        for (s in p.pihak) for (i in s.stok.indices) s.stok[i] = 3000
    }

    private fun Permainan.jalan(detik: Int) = apply { repeat(detik * 20) { perbarui(0.05f) } }

    @Test fun petaNusantaraSesudahAdaJalanTetapSamaPersis() {
        val a = dunia()
        val kembar = dunia()
        for (detik in listOf(120, 360, 600, 900)) {
            a.jalan(detik); kembar.jalan(detik)
            assertEquals(a.cap(), kembar.cap(), "dua permainan berbeda pada ${a.waktu}")
            val b = dunia()
            assertTrue(b.pulihkan(a.simpan()))
            assertTrue(a.simpan().contentEquals(b.simpan()), "simpanannya berubah pada ${a.waktu}")
            // Cukup lama untuk mencari jalur baru, membuat jalan, dan membangun.
            repeat(6) {
                a.jalan(20); b.jalan(20); kembar.jalan(20)
                assertEquals(a.cap(), b.cap(), "yang masuk di tengah berbeda pada ${a.waktu}")
            }
        }
        assertTrue(a.jalanTanah.size > 10, "belum ada jalan, jadi ujinya tidak membuktikan apa pun")
    }
}
