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

    @Test fun rumahAwalPindahBesertaGambarnyaDanTetapSesudahDimuat() {
        val p = Permainan(Sumatera.buat())
        val rumah = p.bangunan.first { it.jenis == JenisBangunan.RUMAH && it.gambar != null }
        val lamaX = rumah.x
        val lamaY = rumah.y
        var pindah = false
        for (r in 4..14) for (dy in -r..r) for (dx in -r..r) if (!pindah) pindah = p.pindahkan(rumah, p.candi.x + dx, p.candi.y + dy)
        assertTrue(pindah)
        val gambar = p.peta.benda.single { it.gambar == rumah.gambar }
        assertEquals(rumah.x to rumah.y, gambar.x to gambar.y)

        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        val muat = q.bangunan.single { it.gambar == rumah.gambar }
        assertEquals(rumah.x to rumah.y, muat.x to muat.y)
        assertEquals(rumah.x to rumah.y, q.peta.benda.single { it.gambar == rumah.gambar }.let { it.x to it.y })
        assertTrue(!q.peta.bisaDilalui(rumah.x, rumah.y))
        assertTrue(q.peta.bisaDilalui(lamaX, lamaY), "petak lama bebas lagi")
    }
}
