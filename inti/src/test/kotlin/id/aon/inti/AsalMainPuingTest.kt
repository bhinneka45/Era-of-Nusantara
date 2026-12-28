package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class AsalMainPuingTest {
    private fun runtuhkanRumah(p: Permainan): Bangunan {
        val b = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        b.nyawa = 0
        p.peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
        return b
    }

    private fun jalankan(p: Permainan, detik: Int, sampai: () -> Boolean) {
        var n = 0
        while (n++ < detik * 20 && !sampai()) p.perbarui(0.05f)
    }

    @Test fun wargaMemungutPuingDanTersimpan() {
        val p = Permainan(Sumatera.buat())
        val b = runtuhkanRumah(p)
        assertTrue(p.puingDekat(b.x, b.y) != null, "puing ada")
        p.warga.forEach { it.terpilih = true }
        assertTrue(p.suruhBersihkan(b.x, b.y) > 0, "ada yang berangkat")
        jalankan(p, 60) { b.puingBersih }
        assertTrue(b.puingBersih, "puing bersih")
        assertTrue(p.puingDekat(b.x, b.y) == null)
    }

    @Test fun tukangMemungutSendiri() {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.sumberTakTerbatas = true
        p.pilihSemua()
        var istana: Bangunan? = null
        for (r in 3..16) for (dy in -r..r) for (dx in -r..r) if (istana == null) {
            istana = p.bangun(JenisBangunan.ISTANA, p.candi.x + dx, p.candi.y + dy)
        }
        istana!!.kemajuan = istana!!.jenis.lamaBangun
        p.batalPilih()
        val b = runtuhkanRumah(p)
        p.lengkapiPegawai()
        jalankan(p, 140) { b.puingBersih }
        assertTrue(b.puingBersih, "puing bersih tanpa disuruh")
    }
}
