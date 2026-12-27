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
