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

    @Test fun wargaPerempuanDanAnakMasukPasar() {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        p.bangunGratis = true
        p.pilihSemua()
        var b: Bangunan? = null
        for (r in 4..14) for (dy in -r..r) for (dx in -r..r) if (b == null) b = p.bangun(JenisBangunan.PASAR, p.candi.x + dx, p.candi.y + dy)
        val pasar = b!!
        assertTrue(p.peta.bisaDilalui(pasar.x, pasar.y), "pasar bisa dimasuki")
        pasar.kemajuan = pasar.jenis.lamaBangun
        val pengunjung = HashSet<Any>()
        repeat(3000) {
            p.perbarui(0.1f)
            for (i in p.insan) if (kotlin.math.abs(i.x - pasar.x - 0.5f) < 1f && kotlin.math.abs(i.y - pasar.y - 0.5f) < 1f) pengunjung.add(i)
        }
        assertTrue(pengunjung.isNotEmpty())
    }
}
