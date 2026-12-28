package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AsalMainAlunTest {
    @Test fun alunDiDepanCandiDanRumahAwalBerjarak() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        val a = p.alun(p.sudut)!!
        assertEquals(p.candi.x + p.candi.setengahX + 3, a.x)
        assertEquals(p.candi.y, a.y + a.tinggi / 2)
        // Petak depan pintu candi tetap terbuka untuk jalan.
        assertTrue(p.peta.bisaDilalui(a.x - 1, p.candi.y) && !p.peta.diAlun(a.x - 1, p.candi.y))
        for (r in p.bangunan.filter { it.jenis == JenisBangunan.RUMAH }) {
            assertTrue(maxOf(abs(r.x - p.candi.x), abs(r.y - p.candi.y)) >= 6, "rumah terlalu dekat candi")
        }
    }

    @Test fun istanaMuatDiSampingCandi() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        val ada = (-6..6).any { dy -> (-6..6).any { dx -> abs(dx) <= 6 && p.bisaBangun(JenisBangunan.ISTANA, p.candi.x + dx, p.candi.y + dy) } }
        assertTrue(ada)
    }

    @Test fun alunAlunTidakBisaDibangunDanBeroborKecil() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        val a = p.alun(p.sudut)!!
        assertTrue(!p.bisaBangun(JenisBangunan.RUMAH, a.x + 2, a.y + 2))
        p.perbarui(0.05f)
        assertEquals(6, p.obor.count { it.kecil && it.pihak == p.sudut })
    }

    @Test fun wargaBaruBerkumpulDiAlunAlun() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        p.pihak[PEMAIN].stok[Sumber.MAKANAN.ordinal] = 1000
        val lama = p.warga.toSet()
        val a = p.alun(p.sudut)!!
        assertTrue(p.latih(p.bangunan.first { it.jenis == JenisBangunan.CANDI }))
        var sampai = 0f
        while (sampai < 90f) { p.perbarui(0.05f); sampai += 0.05f }
        val baru = p.warga.first { it !in lama && !it.pegawai }
        assertTrue(a.berisi(baru.x.toInt(), baru.y.toInt()), "di ${baru.x},${baru.y}")
        // Sudut lapangan dipakai hiasan.
        assertTrue(baru.x.toInt() !in listOf(a.x, a.x + a.lebar - 1) || baru.y.toInt() !in listOf(a.y, a.y + a.tinggi - 1))
    }
}
