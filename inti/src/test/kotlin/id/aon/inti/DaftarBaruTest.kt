package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DaftarBaruTest {
    @Test fun jalurTidakMenembusSumur() {
        val peta = Sumatera.buat()
        val pencari = Jalur(peta)
        // Cari tiga petak mendatar yang lapang.
        val p = (0 until peta.lebar * peta.tinggi).first { i ->
            (-1..1).all { dy -> (-1..3).all { dx -> peta.bisaDilalui(i % peta.lebar + dx, i / peta.lebar + dy) && peta.medan(i % peta.lebar + dx, i / peta.lebar + dy) == Medan.DATARAN } }
        }
        peta.petakSumur.add(p + 1)
        pencari.hitungDaratan()
        val jalur = pencari.cari(p, p + 2)
        assertTrue(jalur.isNotEmpty())
        assertTrue(p + 1 !in jalur)
        assertTrue(pencari.cari(p + 1, p + 2).isNotEmpty(), "yang terlanjur di sumur bisa keluar")
        assertEquals(pencari.nomorDaratan(p), pencari.nomorDaratan(p + 1))
    }

    @Test fun pasarDanBongkar() {
        val p = Permainan(Sumatera.buat(), modalKayu = 1000)
        p.pilihSemua()
        assertTrue(!p.jual(Sumber.KAYU), "tanpa pasar tidak bisa berdagang")
        assertTrue(!p.bongkar(p.candi))
    }
}
