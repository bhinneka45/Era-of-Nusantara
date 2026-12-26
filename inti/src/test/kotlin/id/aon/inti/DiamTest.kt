package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiamTest {
    private fun kumpulkanKabar(p: Permainan, detik: Float): List<AlasanDiam> {
        val hasil = ArrayList<AlasanDiam>()
        val sampai = p.waktu + detik
        while (p.waktu < sampai) {
            p.perbarui(0.05f)
            hasil.addAll(p.kabarDiam)
        }
        return hasil
    }

    @Test fun wargaMenganggurDikabarkanSekaliBesertaSebabnya() {
        val p = Permainan(Sumatera.buat())
        val warga = p.warga.count { !it.prajurit }
        val kabar = kumpulkanKabar(p, Permainan.DETIK_KABAR_DIAM + 3f)
        assertEquals(warga, kabar.size)
        assertTrue(kabar.all { it == AlasanDiam.BELUM_DIBERI })
        assertEquals(warga, p.jumlahMenganggur)
        assertTrue(kumpulkanKabar(p, 10f).isEmpty(), "dikabarkan berulang")

        p.pilihSemua()
        assertTrue(p.perintahkan(p.candi.x + 4f, p.candi.y + 4f) > 0)
        val lagi = kumpulkanKabar(p, 30f)
        assertEquals(warga, lagi.size)
        assertTrue(lagi.all { it == AlasanDiam.SUDAH_SAMPAI })
    }

    @Test fun selesaiMembangunDisebutSebabnya() {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.sumberTakTerbatas = true
        p.pilihSemua()
        var rumah: Bangunan? = null
        cari@ for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            rumah = p.bangun(JenisBangunan.RUMAH, p.candi.x + dx, p.candi.y + dy)
            if (rumah != null) break@cari
        }
        val kabar = kumpulkanKabar(p, 60f)
        assertTrue(rumah!!.selesai)
        assertTrue(AlasanDiam.SELESAI_BANGUN in kabar, "$kabar")
    }
}
