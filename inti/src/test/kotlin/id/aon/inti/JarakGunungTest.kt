package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class JarakGunungTest {
    private fun gunungDalam(p: Permainan, x: Int, y: Int, j: Int) =
        (-j..j).any { dy -> (-j..j).any { dx -> p.peta.medan(x + dx, y + dy) == Medan.GUNUNG } }

    @Test fun bangunanTidakMenempelGunung() {
        val p = Permainan(Sumatera.buat())
        var sah = 0
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) for (j in JenisBangunan.values()) {
            if (j == JenisBangunan.CANDI || !p.bisaBangun(j, x, y)) continue
            sah++
            assertTrue(!gunungDalam(p, x, y, 1 + Permainan.JARAK_GUNUNG), "${j.nama} di $x,$y terlalu dekat gunung")
        }
        assertTrue(sah > 0)
    }

    @Test fun tepatDiLuarJarakMasihBoleh() {
        val p = Permainan(Sumatera.buat())
        val j = 1 + Permainan.JARAK_GUNUNG
        var ada = false
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) {
            if (!ada && gunungDalam(p, x, y, j + 1) && p.bisaBangun(JenisBangunan.RUMAH, x, y)) ada = true
        }
        assertTrue(ada, "rumah masih bisa dibangun persis di luar jarak")
    }
}

class TaruhTest {
    @Test fun bangunanAwalTidakDekatGunung() {
        val p = Permainan(Sumatera.buat())
        for (g in p.pihak.flatMap { it.gedung }) {
            val jx = maxOf(g.setengahX, 1) + Permainan.JARAK_GUNUNG
            val jy = maxOf(g.setengahY, 1) + Permainan.JARAK_GUNUNG
            for (dy in -jy..jy) for (dx in -jx..jx)
                assertTrue(p.peta.medan(g.x + dx, g.y + dy) != Medan.GUNUNG, "${g.jenis.nama} di ${g.x},${g.y}")
        }
    }

    @Test fun pratinjauPindahSamaDenganPindahSungguhan() {
        for (pilihan in 0..1) {
            val p = Permainan(Sumatera.buat(), pilihan = pilihan)
            p.bangunGratis = true
            val rumah = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
            val x0 = rumah.x
            val y0 = rumah.y
            val sah = p.petakSah(rumah.jenis, x0, y0, 6, rumah)
            assertTrue(sah[6 * 13 + 6], "letaknya sendiri sah")
            // Pratinjau tidak boleh mengubah peta.
            assertTrue(p.peta.adaBangunan(x0, y0))
            var cocok = 0
            for (i in sah.indices) {
                val q = Permainan(Sumatera.buat(), pilihan = pilihan)
                q.bangunGratis = true
                val r = q.bangunan.first { it.jenis == JenisBangunan.RUMAH }
                val x = x0 - 6 + i % 13
                val y = y0 - 6 + i / 13
                if (q.pindahkan(r, x, y) == sah[i]) cocok++
            }
            assertTrue(cocok == sah.size, "hanya $cocok dari ${sah.size} petak cocok")
        }
    }
}
