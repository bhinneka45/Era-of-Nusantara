package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class AsalMainJarakGunungTest {
    private fun gunungDalam(p: Permainan, x: Int, y: Int, j: Int) =
        (-j..j).any { dy -> (-j..j).any { dx -> p.peta.medan(x + dx, y + dy) == Medan.GUNUNG } }

    private fun gunungDalam(p: Permainan, x: Int, y: Int, jx: Int, jy: Int) =
        (-jy..jy).any { dy -> (-jx..jx).any { dx -> p.peta.medan(x + dx, y + dy) == Medan.GUNUNG } }

    @Test fun bangunanTidakMenempelGunung() {
        val p = Permainan(Sumatera.buat())
        var sah = 0
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) for (j in JenisBangunan.values()) {
            // Menara, pagar, dan gerbang sengaja boleh menempel gunung.
            if (j == JenisBangunan.CANDI || j.pertahanan || !p.bisaBangun(j, x, y)) continue
            sah++
            assertTrue(!gunungDalam(p, x, y, 1 + Permainan.JARAK_GUNUNG, j.penandaY + Permainan.JARAK_GUNUNG), "${j.nama} di $x,$y terlalu dekat gunung")
        }
        assertTrue(sah > 0)
    }

    @Test fun tepatDiLuarJarakMasihBoleh() {
        val p = Permainan(Sumatera.buat())
        val j = 1 + Permainan.JARAK_GUNUNG
        var ada = false
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) {
            // Gunung dua kotak di atas atau di bawah penanda rumah: hanya berselang satu kotak.
            if (!ada && gunungDalam(p, x, y, j, j) && p.bisaBangun(JenisBangunan.RUMAH, x, y)) ada = true
        }
        assertTrue(ada, "rumah masih bisa dibangun persis di luar jarak")
    }
}

class AsalMainSemakTest {
    @Test fun petakHutanTanpaPohonBisaDibangun() {
        val p = Permainan(Sumatera.buat())
        var letak: Pair<Int, Int>? = null
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) {
            if (letak == null && p.peta.medan(x, y) == Medan.HUTAN && p.bisaBangun(JenisBangunan.RUMAH, x, y)) letak = x to y
        }
        val (x, y) = letak!!
        assertTrue(!p.peta.adaPohon(x, y))
        p.bangunGratis = true
        p.pilihSemua()
        p.bangun(JenisBangunan.RUMAH, x, y)!!
        assertTrue(p.peta.medan(x, y) == Medan.DATARAN, "semaknya hilang")
    }
}

/** Peta permainan yang dipakai: kota awal di peta uji lama (`Sumatera`) ada yang menempel gunung. */
class AsalMainTaruhTest {
    @Test fun bangunanAwalTidakDekatGunung() {
        val p = Permainan(Nusantara.buat())
        for (g in p.pihak.flatMap { it.gedung }) {
            val jx = maxOf(g.setengahX, 1) + Permainan.JARAK_GUNUNG
            val jy = maxOf(g.setengahY, g.jenis.penandaY) + Permainan.JARAK_GUNUNG
            for (dy in -jy..jy) for (dx in -jx..jx)
                assertTrue(p.peta.medan(g.x + dx, g.y + dy) != Medan.GUNUNG, "${g.jenis.nama} di ${g.x},${g.y}")
        }
    }

    @Test fun pratinjauPindahSamaDenganPindahSungguhan() {
        for (pilihan in 0..1) {
            val p = Permainan(Nusantara.buat(), pilihan = pilihan)
            p.bangunGratis = true
            val rumah = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
            val x0 = rumah.x
            val y0 = rumah.y
            val sah = p.petakSah(rumah.jenis, x0, y0, 6, rumah)
            // Pindah ke tempat yang sama ditolak: bangunannya akan dibongkar dan dibayar tanpa berpindah.
            assertTrue(!sah[6 * 13 + 6], "letaknya sendiri ditolak")
            // Pratinjau tidak boleh mengubah peta.
            assertTrue(p.peta.adaBangunan(x0, y0))
            var cocok = 0
            for (i in sah.indices) {
                val q = Permainan(Nusantara.buat(), pilihan = pilihan)
                q.bangunGratis = true
                val r = q.bangunan.first { it.jenis == JenisBangunan.RUMAH }
                val x = x0 - 6 + i % 13
                val y = y0 - 6 + i / 13
                if (q.suruhPindah(q.pihak[q.sudut], r, x, y) == sah[i]) cocok++
            }
            assertTrue(cocok == sah.size, "hanya $cocok dari ${sah.size} petak cocok")
        }
    }
}
