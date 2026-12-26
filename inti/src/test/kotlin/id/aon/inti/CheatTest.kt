package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CheatTest {
    @Test fun sumberTakTerbatasTidakMemotongStok() {
        val p = Permainan(Sumatera.buat(), modalKayu = 0, modalMakanan = 0)
        p.sumberTakTerbatas = true
        assertEquals(Permainan.STOK_CHEAT, p.stok(Sumber.EMAS))
        assertTrue(p.latih(p.candi))
        p.sumberTakTerbatas = false
        assertEquals(0, p.stok(Sumber.MAKANAN))
        assertEquals(0, p.stok(Sumber.EMAS))
    }

    @Test fun bangunGratis() {
        val p = Permainan(Sumatera.buat(), modalKayu = 0)
        p.pilihSemua()
        assertTrue(p.alasanTidakBisaBangun(JenisBangunan.BARAK) != null)
        p.bangunGratis = true
        assertEquals(null, p.alasanTidakBisaBangun(JenisBangunan.BARAK))
        val c = p.candi
        val b = (3..14).firstNotNullOf { r -> p.bangun(JenisBangunan.BARAK, c.x, c.y + r) }
        assertTrue(!b.selesai)
        assertEquals(0, p.stok(Sumber.KAYU))
        assertEquals(0, p.stok(Sumber.BATU))
    }

    @Test fun tambahWargaDanPrajurit() {
        val p = Permainan(Sumatera.buat())
        val awal = p.penduduknya
        assertEquals(5, p.tambahPasukan(JenisUnit.WARGA, 5))
        assertEquals(5, p.tambahPasukan(JenisUnit.PRAJURIT, 5))
        assertEquals(awal + 10, p.penduduknya)
        assertEquals(5, p.warga.count { it.prajurit })
        assertEquals(p.warga.size, p.warga.map { it.x.toInt() to it.y.toInt() }.toSet().size)
        assertTrue(p.warga.all { p.peta.bisaDilalui(it.x.toInt(), it.y.toInt()) })
        repeat(40) { p.tambahPasukan(JenisUnit.WARGA, 5) }
        assertEquals(Permainan.UNIT_CHEAT_MAKS, p.penduduknya)
    }

    @Test fun cheatTersimpan() {
        val p = Permainan(Sumatera.buat())
        p.sumberTakTerbatas = true
        p.bangunGratis = true
        p.tambahPasukan(JenisUnit.PRAJURIT, 5)
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertTrue(q.sumberTakTerbatas && q.bangunGratis)
        assertEquals(p.penduduknya, q.penduduknya)
        q.sumberTakTerbatas = false
        assertEquals(100, q.stok(Sumber.KAYU))
    }
}
