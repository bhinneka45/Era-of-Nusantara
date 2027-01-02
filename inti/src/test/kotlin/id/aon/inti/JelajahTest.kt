package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class JelajahTest {
    private fun baru(kendali: Kendali = Kendali.PENJAGA, k: Kesulitan = Kesulitan.SEDANG) = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, kendali, k) }, 0),
    )

    @Test fun wargaMenjelajahSampaiDiperintahLain() {
        val p = baru()
        val w = p.warga(0).first { !it.prajurit && !it.pegawai }
        val x = w.x
        val y = w.y
        assertTrue(p.aturJelajah(listOf(w), true) == 1)
        repeat(600) { p.majukan(0.1f) }
        assertTrue(w.jelajah)
        assertTrue(hypot(w.x - x, w.y - y) > 3f, "harus sudah berjalan jauh dari tempat semula")
        p.batalkan(w)
        assertTrue(!w.jelajah)
    }

    @Test fun jelajahIkutTersimpan() {
        val p = baru()
        val w = p.warga(0).first { !it.prajurit && !it.pegawai }
        p.aturJelajah(listOf(w), true)
        val salin = baru().also { it.pulihkan(p.simpan()) }
        assertTrue(salin.warga(0).first { it.id == w.id }.jelajah)
    }

    @Test fun komputerMemberiUpeti() {
        val p = baru(Kendali.KOMPUTER, Kesulitan.SEDANG)
        p.waktu = Vasal.MULAI_UPETI
        for (s in p.pihak) s.stok[Sumber.EMAS.ordinal] = 1000
        repeat(4) { p.komputerMengurusVasal() }
        assertTrue(p.semuaStatusKampung().any { it.tuan >= 0 })
        assertTrue(p.semuaStatusKampung().count { it.tuan == 0 } <= Vasal.PETI_PENUH)
    }
}
