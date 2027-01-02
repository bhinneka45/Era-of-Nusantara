package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VasalTest {
    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    )

    private fun pasukan(p: Permainan, i: Int, nomor: Int, banyak: Int): List<Warga> {
        val k = p.peta.kampung[i]
        return (0 until banyak).map { n -> Warga(k.x + 6.5f + n % 2, k.y - 1.5f + n / 2, JenisUnit.PRAJURIT, nomor).also(p::tambah) }
    }

    private fun jalankan(p: Permainan, detik: Float) { repeat((detik * 10).toInt()) { p.perbarui(0.1f) } }

    @Test fun upetiMenjadikanVasalDanPetiDatangTiapPagi() {
        val p = baru()
        p.sumberTakTerbatas = false
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 100
        assertTrue(!p.beriUpeti(0, 0))
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 200
        assertTrue(p.beriUpeti(0, 0))
        assertEquals(0, p.statusKampung(0).tuan)
        assertEquals(50, p.pihak[0].stok[Sumber.EMAS.ordinal])
        assertTrue(!p.beriUpeti(0, 0))
        val sebelum = p.pihak[0].stok[p.peta.kampung[0].hasil.ordinal]
        p.kirimPeti()
        assertTrue(p.pihak[0].stok[p.peta.kampung[0].hasil.ordinal] > sebelum)
    }

    @Test fun vasalKeempatHanyaMemberiSeparuh() {
        val p = baru()
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 1000
        for (i in 0..3) assertTrue(p.beriUpeti(i, 0))
        p.kirimPeti()
        val isi = p.kabarVasal.filter { it.teks.startsWith("Peti") }.map { it.teks.substringAfter("+").substringBefore(" ").toInt() }
        assertEquals(4, isi.size)
        assertTrue(isi[3] == Vasal.PETI_EMAS / 2 || isi[3] == Vasal.PETI_LAIN / 2)
    }

    @Test fun pasukanCukupMenaklukkanLaluDirebutKembali() {
        val p = baru()
        val a = pasukan(p, 0, 0, 8)
        assertEquals(8, p.suruhSerbuKampung(a, 0))
        jalankan(p, 60f)
        assertEquals(0, p.statusKampung(0).tuan)
        assertTrue(a.any { it.nyawa > 0 })
        for (w in a) w.nyawa = 0
        jalankan(p, 5f)
        val b = pasukan(p, 0, 1, 8)
        p.suruhSerbuKampung(b, 0)
        jalankan(p, 60f)
        assertEquals(1, p.statusKampung(0).tuan)
    }

    @Test fun satuPrajuritTidakCukupDanPenjagaPulih() {
        val p = baru()
        val a = pasukan(p, 0, 0, 1)
        p.suruhSerbuKampung(a, 0)
        jalankan(p, 60f)
        assertEquals(-1, p.statusKampung(0).tuan)
        jalankan(p, 200f)
        assertEquals(StatusKampung.NYAWA_PENUH, p.statusKampung(0).nyawa)
    }

    @Test fun simpananMengingatVasalDanPenyerbu() {
        val p = baru()
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 500
        p.beriUpeti(1, 0)
        p.suruhSerbuKampung(pasukan(p, 0, 0, 3), 0)
        jalankan(p, 3f)
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(0, q.statusKampung(1).tuan)
        assertEquals(p.cap(), q.cap())
    }

    @Test fun jalanVasalTerpasangLaluRusakSesudahDirebut() {
        val p = baru()
        p.pihak[0].kabut = null
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 5000
        p.pihak[0].stok[Sumber.BATU.ordinal] = 500
        var i = -1
        for (n in p.peta.kampung.indices) {
            p.beriUpeti(n, 0)
            if (p.rencanaJalanVasal(n, 0).halangan == null) { i = n; break }
        }
        assertTrue(i >= 0, "tidak ada kampung yang bisa dijalani")
        val r = p.rencanaJalanVasal(i, 0)
        assertTrue(p.bangunJalanVasal(i, 0))
        assertEquals(500 - r.batu, p.pihak[0].stok[Sumber.BATU.ordinal])
        val awal = p.jalanTanah.size
        var lalu = p.pekerjaJalan(i)
        assertEquals(3, lalu.size)
        var t = 0
        while (p.statusKampung(i).sedangMembangun && t++ < 6000) {
            p.perbarui(0.1f)
            val kini = p.pekerjaJalan(i)
            // Pekerja melangkah, tidak meloncat.
            for ((a, b) in lalu.zip(kini)) assertTrue(kotlin.math.hypot(b.x - a.x, b.y - a.y) < 0.75f, "${a.x},${a.y} ${b.x},${b.y}")
            lalu = kini
        }
        assertTrue(!p.statusKampung(i).sedangMembangun)
        val terpasang = p.jalanTanah.size
        assertTrue(terpasang >= awal + r.petak / 2, "$awal $terpasang ${r.petak}")
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.cap(), q.cap())
        p.suruhSerbuKampung(pasukan(p, i, 1, 12), i)
        jalankan(p, 60f)
        assertEquals(1, p.statusKampung(i).tuan)
        jalankan(p, r.petak * 2f + 30f)
        assertTrue(p.jalanTanah.size < terpasang - r.petak / 2, "$terpasang ${p.jalanTanah.size}")
    }

    @Test fun wilayahVasalSendiriBebasKabut() {
        val p = Permainan(
            Nusantara.buat(),
            Susunan(listOf("sriwijaya" to Kendali.MANUSIA, "melayu" to Kendali.PENJAGA).map { Peserta(it.first, it.second, Kesulitan.SEDANG) }, 0),
        )
        val k = p.peta.kampung.first()
        val kabut = p.pihak[0].kabut!!
        assertTrue(!kabut.terpantau(k.x, k.y))
        p.segarkanKabut()
        p.pihak[0].stok[Sumber.EMAS.ordinal] = 500
        kabut.jelajah[k.y * p.peta.lebar + k.x] = true
        assertTrue(p.beriUpeti(0, 0))
        p.segarkanKabut()
        for (dy in -Kampung.JARI..Kampung.JARI) for (dx in -Kampung.JARI..Kampung.JARI) {
            assertTrue(kabut.terpantau(k.x + dx, k.y + dy) && kabut.dijelajahi(k.x + dx, k.y + dy))
        }
    }

    @Test fun penjagaYangDikunciKenaLebihDulu() {
        val p = baru()
        assertEquals(8, p.suruhSerbuKampung(pasukan(p, 0, 0, 8), 0, 3))
        val s = p.statusKampung(0)
        var t = 0
        while (s.nyawa == StatusKampung.NYAWA_PENUH && t++ < 300) p.perbarui(0.1f)
        assertTrue(s.nyawaPenjaga(3) < StatusKampung.NYAWA_ORANG)
        for (n in 0 until StatusKampung.PENJAGA) if (n != 3) assertEquals(StatusKampung.NYAWA_ORANG, s.nyawaPenjaga(n))
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.cap(), q.cap())
    }

    @Test fun penjagaMerondaSaatTenang() {
        val p = baru()
        for (i in p.peta.kampung.indices) {
            val s = p.statusKampung(i)
            val awal = (0 until StatusKampung.PENJAGA).map { s.xPenjaga(it) to s.yPenjaga(it) }
            val jauh = FloatArray(StatusKampung.PENJAGA)
            repeat(100) {
                p.perbarui(0.1f)
                for (n in jauh.indices) {
                    jauh[n] = maxOf(jauh[n], kotlin.math.hypot(s.xPenjaga(n) - awal[n].first, s.yPenjaga(n) - awal[n].second))
                    val (x, y) = s.tempatPenjaga(n)
                    assertTrue(p.peta.bisaDilalui(x, y), "${s.kampung.nama}: penjaga $n di petak terhalang $x,$y")
                }
            }
            assertTrue(jauh.all { it > 1f }, "${s.kampung.nama}: ${jauh.toList()}")
        }
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.cap(), q.cap())
    }

    @Test fun tombakPenjagaHanyaMelukaiDariDekat() {
        val p = baru()
        val a = pasukan(p, 0, 0, 8)
        p.suruhSerbuKampung(a, 0)
        val s = p.statusKampung(0)
        var kena = 0
        repeat(600) {
            val sebelum = a.map { it.nyawa }
            p.perbarui(0.1f)
            a.forEachIndexed { m, w ->
                if (w.nyawa >= sebelum[m]) return@forEachIndexed
                kena++
                // Penjaga yang baru gugur pada langkah ini masih tercatat letaknya.
                val dekat = (0 until StatusKampung.PENJAGA).minOf { n -> kotlin.math.hypot(s.xPenjaga(n) - w.x, s.yPenjaga(n) - w.y) }
                assertTrue(dekat <= Vasal.JANGKAU_TOMBAK + 0.2f, "kena dari $dekat petak")
            }
        }
        assertTrue(kena > 0, "penjaga tidak pernah menusuk")
    }
}
