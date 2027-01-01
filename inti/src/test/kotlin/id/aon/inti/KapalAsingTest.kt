package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KapalAsingTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    ).also { it.sumberTakTerbatas = false }

    private fun jalankan(p: Permainan, detik: Float) { repeat((detik * 10).toInt()) { p.perbarui(0.1f) } }

    @Test fun kapalSinggahMembawaEmasLaluPergi() {
        val p = baru()
        val emas = p.pihak[0].stok[Sumber.EMAS.ordinal]
        p.kirimKapalAsing()
        assertTrue(p.semuaKapalAsing.any { it.tuju >= 0 }, "tidak ada kapal ke kerajaan")
        assertTrue(p.semuaKapalAsing.any { it.tuju < 0 }, "tidak ada kapal ke kampung")
        val tujuan = p.semuaKapalAsing.first { it.tuju >= 0 }.tuju
        val sebelum = p.pihak[tujuan].stok[Sumber.EMAS.ordinal]
        jalankan(p, 200f)
        assertTrue(p.pihak[tujuan].stok[Sumber.EMAS.ordinal] > sebelum, "emas tidak bertambah dari $emas")
        assertTrue(p.semuaKapalAsing.isEmpty(), "sisa ${p.semuaKapalAsing.map { it.tahap }}")
    }

    @Test fun semuaKerajaanBergiliran() {
        val p = baru()
        val disinggahi = HashSet<Int>()
        repeat(Singgah.SELANG_HARI) {
            p.kirimKapalAsing()
            p.semuaKapalAsing.filter { it.tuju >= 0 }.forEach { disinggahi.add(it.tuju) }
            p.waktu += Permainan.DETIK_SIANG + Permainan.DETIK_MALAM
        }
        assertEquals(setOf(0, 1), disinggahi)
    }

    @Test fun kapalAsingIkutTersimpan() {
        val p = baru()
        p.kirimKapalAsing()
        jalankan(p, 20f)
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.semuaKapalAsing.map { listOf(it.id, it.tahap, it.x, it.y) }, q.semuaKapalAsing.map { listOf(it.id, it.tahap, it.x, it.y) })
    }
}
