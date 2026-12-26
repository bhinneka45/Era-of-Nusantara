package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlunTest {
    @Test fun sekitarCandiTanpaPohonDanAlunAlunKosong() {
        val peta = Sumatera.buat()
        for (k in peta.kerajaan) for (dy in -8..8) for (dx in -8..8) {
            assertTrue(peta.medan(k.x.toInt() + dx, k.y.toInt() + dy) != Medan.HUTAN)
        }
        assertEquals(2, peta.alun.size)
        for (a in peta.alun) for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) {
            assertTrue(peta.bisaDilalui(x, y) && !peta.adaBangunan(x, y), "alun terhalang di $x,$y")
        }
    }

    @Test fun alunDiDepanCandiDanRumahAwalBerjarak() {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        val a = p.alun.first { it.pihak == PEMAIN }
        assertEquals(p.candi.x + p.candi.setengahX + 2, a.x)
        assertEquals(p.candi.y, a.y + a.tinggi / 2)
        // Petak depan pintu candi tetap terbuka untuk jalan.
        assertTrue(p.peta.bisaDilalui(a.x - 1, p.candi.y) && !p.peta.diAlun(a.x - 1, p.candi.y))
        for (r in p.bangunan.filter { it.jenis == JenisBangunan.RUMAH }) {
            assertTrue(maxOf(abs(r.x - p.candi.x), abs(r.y - p.candi.y)) >= 6, "rumah terlalu dekat candi")
        }
    }

    @Test fun istanaMuatDiSampingCandi() {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        val ada = (-6..6).any { dy -> (-6..6).any { dx -> abs(dx) <= 6 && p.bisaBangun(JenisBangunan.ISTANA, p.candi.x + dx, p.candi.y + dy) } }
        assertTrue(ada)
    }

    @Test fun alunAlunTidakBisaDibangunDanBeroborKecil() {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        val a = p.alun.first { it.pihak == PEMAIN }
        assertTrue(!p.bisaBangun(JenisBangunan.RUMAH, a.x + 2, a.y + 2))
        p.perbarui(0.05f)
        assertEquals(6, p.obor.count { it.kecil && it.pihak == PEMAIN })
    }

    @Test fun wargaBaruBerkumpulDiAlunAlun() {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        p.pihak[PEMAIN].stok[Sumber.MAKANAN.ordinal] = 1000
        val lama = p.warga.toSet()
        val a = p.alun.first { it.pihak == PEMAIN }
        assertTrue(p.latih(p.bangunan.first { it.jenis == JenisBangunan.CANDI }))
        var sampai = 0f
        while (sampai < 90f) { p.perbarui(0.05f); sampai += 0.05f }
        val baru = p.warga.first { it !in lama && !it.pegawai }
        assertTrue(a.berisi(baru.x.toInt(), baru.y.toInt()), "di ${baru.x},${baru.y}")
        // Sudut lapangan dipakai hiasan.
        assertTrue(baru.x.toInt() !in listOf(a.x, a.x + a.lebar - 1) || baru.y.toInt() !in listOf(a.y, a.y + a.tinggi - 1))
    }
}
