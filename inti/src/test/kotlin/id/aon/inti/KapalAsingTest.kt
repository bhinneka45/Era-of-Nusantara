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

    private fun manusia() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya" to Kendali.MANUSIA, "melayu" to Kendali.PENJAGA).map { Peserta(it.first, it.second, Kesulitan.SEDANG) }, 0),
    ).also { it.sumberTakTerbatas = false }

    /** Jalankan sampai ada saudagar yang menawar ke pemain. */
    private fun tungguTawaran(p: Permainan): KapalAsing {
        repeat(8) {
            p.kirimKapalAsing()
            var t = 0
            while (p.tawaranUntuk(0) == null && t++ < 1500 && p.semuaKapalAsing.isNotEmpty()) p.perbarui(0.1f)
            p.tawaranUntuk(0)?.let { return it }
            p.waktu += Permainan.DETIK_SIANG + Permainan.DETIK_MALAM
        }
        error("tidak ada tawaran")
    }

    @Test fun barangTerjualHanyaSesudahDisetujui() {
        val p = manusia()
        for (s in Sumber.values()) p.pihak[0].stok[s.ordinal] = 500
        val k = tungguTawaran(p)
        val jenis = k.asal.beli.first()
        val stok = p.pihak[0].stok[jenis.ordinal]
        val emas = p.pihak[0].stok[Sumber.EMAS.ordinal]
        val harga = p.hargaTawaran(k, 0)
        jalankan(p, 5f)
        assertTrue(k.tawar > 0f)
        val q = manusia()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.cap(), q.cap())
        assertTrue(p.jawabTawaran(k.id, jenis, 0))
        assertEquals(stok - Singgah.MUATAN, p.pihak[0].stok[jenis.ordinal])
        assertEquals(emas + harga, p.pihak[0].stok[Sumber.EMAS.ordinal])
        assertTrue(!p.jawabTawaran(k.id, jenis, 0), "tidak boleh dua kali")
        // Jawaban di antara dua langkah tetap terkabar ke layar, sekali saja.
        p.perbarui(0.1f)
        assertTrue(p.kabarVasal.any { "−${Singgah.MUATAN}" in it.angka.joinToString() })
        p.perbarui(0.1f)
        assertTrue(p.kabarVasal.none { it.angka.isNotEmpty() })
        jalankan(p, 200f)
        assertTrue(k !in p.semuaKapalAsing)
    }

    @Test fun tawaranYangDibiarkanAtauDitolakTidakMengurangiApaPun() {
        val p = manusia()
        for (s in Sumber.values()) p.pihak[0].stok[s.ordinal] = 500
        val k = tungguTawaran(p)
        val sebelum = k.asal.beli.map { p.pihak[0].stok[it.ordinal] }
        jalankan(p, Singgah.LAMA_TAWAR + 1f)
        assertEquals(0f, k.tawar)
        assertEquals(sebelum, k.asal.beli.map { p.pihak[0].stok[it.ordinal] })
        val lagi = tungguTawaran(p)
        assertTrue(p.jawabTawaran(lagi.id, null, 0))
        assertEquals(0f, lagi.tawar)
    }

    @Test fun kapalYangMenginapHanyaMembayarBiayaLabuh() {
        val p = manusia()
        var menginap: KapalAsing? = null
        var hari = 0
        while (menginap == null && hari++ < 12) {
            p.kirimKapalAsing()
            menginap = p.semuaKapalAsing.firstOrNull { it.tuju == 0 && it.singgahSaja }
            if (menginap == null) { jalankan(p, 200f); p.waktu += Permainan.DETIK_SIANG + Permainan.DETIK_MALAM }
        }
        val k = menginap!!
        var t = 0
        while (k.tahap == KapalAsing.DATANG && t++ < 2000) p.perbarui(0.1f)
        assertEquals(KapalAsing.SANDAR, k.tahap)
        assertEquals(null, k.saudagar)
    }
}
