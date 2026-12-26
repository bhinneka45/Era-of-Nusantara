package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IstanaTest {
    private fun permainan() = Permainan(Sumatera.buat(), modalKayu = 1000).also {
        it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 500
        it.pilihSemua()
    }

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat")
    }

    @Test fun istanaMemberiBuffSetelahJadiDanHanyaSatu() {
        val p = permainan()
        val s = p.pihak[PEMAIN]
        val kapasitas = s.kapasitas
        val laju = s.lajuKerja
        val b = dirikan(p, JenisBangunan.ISTANA)
        assertEquals(kapasitas, s.kapasitas)
        assertEquals("Istana hanya boleh satu", p.alasanTidakBisaBangun(JenisBangunan.ISTANA))
        b.kemajuan = b.jenis.lamaBangun
        assertEquals(kapasitas + Zaman.WANUA.pendudukIstana, s.kapasitas)
        assertTrue(s.lajuKerja > laju)
        s.zaman = Zaman.KEMAHARAJAAN
        assertEquals(kapasitas + 9, s.kapasitas)
    }
}
