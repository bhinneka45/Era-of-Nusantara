package id.aon.inti

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AsalMainLaporanPemainTest {
    @Test fun alunAlunAdaDiSampingCandiKerajaannyaSendiri() {
        for (pilihan in 0..1) {
            val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
            val a = p.alun(p.sudut)!!
            assertTrue(hypot((a.x - p.candi.x).toFloat(), (a.y - p.candi.y).toFloat()) < 6f, "alun-alun pemain $pilihan jauh dari candinya")
            p.perbarui(0.1f)
            val obor = p.obor.filter { it.kecil && it.pihak == p.sudut }
            assertTrue(obor.isNotEmpty())
            for (o in obor) assertTrue(hypot(o.x - p.candi.x, o.y - p.candi.y) < 10f, "obor alun-alun jauh dari candi")
        }
    }

    @Test fun anakYangDewasaDarahnyaPenuhDiZamanLanjut() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        p.pihak[PEMAIN].zaman = Zaman.entries.last()
        val sebelum = p.warga.size
        var t = 0f
        while (p.warga.size <= sebelum && t < 1500f) { p.perbarui(0.5f); t += 0.5f }
        assertTrue(p.warga.size > sebelum, "tidak ada yang dewasa")
        for (w in p.warga) assertEquals(w.nyawaPenuh, w.nyawa)
    }

    @Test fun oborTidakDinyalakanSaatMasihTerang() {
        val p = Permainan(Sumatera.buat(), pilihan = 1)
        while (p.waktu < Permainan.DETIK_SIANG - Permainan.DETIK_OBOR - 0.5f) {
            p.perbarui(0.1f)
            assertTrue(p.obor.none { it.nyala }, "obor menyala pada detik ${p.waktu}")
        }
    }
}
