package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PindahTest {
    @Test fun rumahBisaBerdekatanDanDipindahkan() {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.pilihSemua()
        var a: Bangunan? = null
        var b: Bangunan? = null
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) if (b == null) {
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            if (p.bisaBangun(JenisBangunan.RUMAH, x, y) && p.bisaBangun(JenisBangunan.RUMAH, x + 2, y) &&
                p.bisaBangun(JenisBangunan.RUMAH, x, y + 2)) {
                a = p.bangun(JenisBangunan.RUMAH, x, y)
                b = p.bangun(JenisBangunan.RUMAH, x + 2, y)
            }
        }
        val rumah = b!!
        assertEquals(2, rumah.x - a!!.x)
        rumah.kemajuan = rumah.jenis.lamaBangun
        val x = a!!.x
        val y = a!!.y + 2
        assertTrue(!p.pindahkan(rumah, a!!.x, a!!.y), "tidak boleh menimpa")
        assertTrue(p.pindahkan(rumah, x, y))
        assertEquals(x to y, rumah.x to rumah.y)
        assertTrue(!p.peta.bisaDilalui(x, y))
        assertTrue(p.peta.bisaDilalui(x + 2, y - 2), "petak lama bebas lagi")
    }
}
