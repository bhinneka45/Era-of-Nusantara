package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AsalMainPasarHargaTest {
    private fun denganPasar(): Permainan {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.pilihSemua()
        var pasar: Bangunan? = null
        for (r in 3..18) for (dy in -r..r) for (dx in -r..r) if (pasar == null) {
            pasar = p.bangun(JenisBangunan.PASAR, p.candi.x + dx, p.candi.y + dy)
        }
        pasar!!.kemajuan = pasar!!.jenis.lamaBangun
        p.sumberTakTerbatas = true
        return p
    }

    @Test fun hargaTurunBilaDijualDanNaikBilaDibeli() {
        val p = denganPasar()
        val awal = p.hargaJual(Sumber.KAYU)
        assertTrue(p.jual(p.pihak[PEMAIN], Sumber.KAYU))
        assertTrue(p.hargaJual(Sumber.KAYU) < awal)
        val beli = p.hargaBeli(Sumber.BATU)
        assertTrue(p.beli(p.pihak[PEMAIN], Sumber.BATU))
        assertTrue(p.hargaBeli(Sumber.BATU) > beli)
        assertTrue(p.hargaBeli(Sumber.KAYU) > p.hargaJual(Sumber.KAYU))
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertEquals(p.hargaJual(Sumber.KAYU), q.hargaJual(Sumber.KAYU))
    }

    @Test fun pasarTutupMalamHari() {
        val p = denganPasar()
        var n = 0
        while (!p.malam && n++ < 4000) p.perbarui(0.1f)
        assertTrue(p.malam)
        assertTrue(!p.pasarBuka() && !p.jual(p.pihak[PEMAIN], Sumber.KAYU) && !p.beli(p.pihak[PEMAIN], Sumber.KAYU))
    }
}
