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
            if (p.bisaBangun(JenisBangunan.RUMAH, x, y) && p.bisaBangun(JenisBangunan.RUMAH, x + 3, y) &&
                p.bisaBangun(JenisBangunan.RUMAH, x, y + 3)) {
                a = p.bangun(JenisBangunan.RUMAH, x, y)
                b = p.bangun(JenisBangunan.RUMAH, x + 3, y)
            }
        }
        val rumah = b!!
        assertEquals(3, rumah.x - a!!.x)
        rumah.kemajuan = rumah.jenis.lamaBangun
        val x = a!!.x
        val y = a!!.y + 3
        assertTrue(!p.pindahkan(rumah, a!!.x, a!!.y), "tidak boleh menimpa")
        assertTrue(p.pindahkan(rumah, x, y))
        assertEquals(x to y, rumah.x to rumah.y)
        assertTrue(!rumah.selesai, "dibangun ulang di tempat baru")
        assertEquals(listOf((a!!.x + 3) to a!!.y), p.puingPindah())
        assertTrue(!p.peta.bisaDilalui(x, y))
        assertTrue(p.peta.bisaDilalui(x + 3, y - 3), "petak lama bebas lagi")
    }

    @Test fun petakBersentuhanBolehTetapiTidakBertumpuk() {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.pilihSemua()
        val rumah = JenisBangunan.RUMAH
        var diuji = false
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) if (!diuji) {
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            if (listOf(x to y, x + 3 to y, x to y + 3).all { p.bisaBangun(rumah, it.first, it.second) }) {
                p.bangun(rumah, x, y)!!
                assertTrue(p.bisaBangun(rumah, x + 3, y), "berdampingan rapat")
                assertTrue(p.bisaBangun(rumah, x, y + 3), "berderet rapat")
                assertTrue(p.bisaBangun(JenisBangunan.LUMBUNG, x, y + 3))
                for (ty in -2..2) for (tx in -2..2) {
                    assertTrue(!p.bisaBangun(rumah, x + tx, y + ty), "petak bertumpuk di geser $tx,$ty")
                    assertTrue(!p.bisaBangun(JenisBangunan.LUMBUNG, x + tx, y + ty))
                }
                diuji = true
            }
        }
        assertTrue(diuji)
    }

    @Test fun petakTidakMenimpaAlunAlun() {
        val p = Permainan(Sumatera.buat())
        for (y in 0 until p.peta.tinggi) for (x in 0 until p.peta.lebar) if (p.bisaBangun(JenisBangunan.RUMAH, x, y))
            for (ty in -1..1) for (tx in -1..1) assertTrue(!p.peta.diAlun(x + tx, y + ty), "rumah di $x,$y")
    }

    @Test fun memindahkanBerbiayaTujuhPersepuluhDanPuingHilangSesudahBerdiri() {
        val p = Permainan(Sumatera.buat())
        val rumah = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        val (kayu, batu) = p.biayaPindah(JenisBangunan.RUMAH)
        assertEquals(JenisBangunan.RUMAH.kayu * 7 / 10, kayu)
        assertEquals(JenisBangunan.RUMAH.batu * 7 / 10, batu)
        val lama = rumah.x to rumah.y
        val punya = p.stok(Sumber.KAYU)
        var pindah = false
        for (r in 4..14) for (dy in -r..r) for (dx in -r..r) if (!pindah) pindah = p.pindahkan(rumah, p.candi.x + dx, p.candi.y + dy)
        assertTrue(pindah)
        assertEquals(punya - kayu, p.stok(Sumber.KAYU))
        assertEquals(listOf(lama), p.puingPindah())
        assertTrue(p.warga.any { it.proyek === rumah }, "warga langsung membangunnya")

        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertEquals(listOf(lama), q.puingPindah())
        assertTrue(!q.bangunan.single { it.gambar == rumah.gambar }.selesai)

        var t = 0f
        while (!rumah.selesai && t < 240f) { p.perbarui(0.1f); t += 0.1f }
        assertTrue(rumah.selesai, "tidak selesai dibangun ulang")
        assertTrue(p.puingPindah().isEmpty())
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
