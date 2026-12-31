package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Dermaga, kapal, penumpang, ikan, dan pertempuran laut. */
class PelayaranTest {
    private fun baru(vararg lawan: String, saya: String = "sriwijaya", kendali: Kendali = Kendali.PENJAGA) = Permainan(
        Nusantara.buat(),
        Susunan(listOf(Peserta(saya, Kendali.MANUSIA)) + lawan.map { Peserta(it, kendali) }, 0),
        modalKayu = 5000, modalMakanan = 5000,
    ).also { it.pihak[0].stok[Sumber.EMAS.ordinal] = 5000 }

    private fun maju(p: Permainan, detik: Int, sampai: () -> Boolean = { false }): Boolean {
        repeat(detik * 20) {
            p.perbarui(0.05f)
            for (s in p.pihak) for (w in s.unit) if (!w.tidur) {
                val x = w.x.toInt()
                val y = w.y.toInt()
                assertTrue(if (w.jenis.laut) p.peta.bisaDilayari(x, y) else p.peta.medan(x, y) != Medan.LAUT, "${w.jenis} di ${p.peta.medan(x, y)} $x,$y")
            }
            if (sampai()) return true
        }
        return false
    }

    private fun kapal(p: Permainan, jenis: JenisUnit, x: Int, y: Int, pihak: Int = 0): Warga {
        val t = p.perairan.tujuanSekitar(x, y, p.perairan.utama, 1).first()
        return Warga(t % p.peta.lebar + 0.5f, t / p.peta.lebar + 0.5f, jenis, pihak).also { p.tambah(it) }
    }

    private fun dermaga(p: Permainan, nomor: Int = 0): Bangunan {
        val (x, y) = p.letakDermaga(nomor)!!
        return Bangunan(JenisBangunan.DERMAGA, x, y, nomor).also { p.dirikan(it) }
    }

    @Test fun setiapKotaBisaMembangunDermagaDanPunyaIkan() {
        val peta = Nusantara.buat()
        val p = Permainan(peta, Susunan(Nusantara.KERAJAAN.map { Peserta(it.kode, Kendali.PENJAGA) }, 0))
        for (s in p.pihak) {
            val (x, y) = p.letakDermaga(s.nomor) ?: error("${s.kerajaan.kode} tidak punya tempat dermaga")
            val ikan = (-Permainan.JARI_MELAUT..Permainan.JARI_MELAUT).sumOf { dy -> (-Permainan.JARI_MELAUT..Permainan.JARI_MELAUT).count { dx -> peta.ikanDi(x + dx, y + dy) } }
            assertTrue(ikan >= 6, "${s.kerajaan.kode} hanya punya $ikan petak ikan")
        }
    }

    @Test fun semuaPulauTersambungLewatLaut() {
        val p = baru("onin")
        val a = p.letakDermaga(0)!!
        val b = p.letakDermaga(1)!!
        val k = kapal(p, JenisUnit.JUNG, a.first, a.second)
        val rute = p.perairan.rute(p.petak(k), p.perairan.tujuanSekitar(b.first, b.second, p.perairan.utama, 1).first())
        assertTrue(rute.isNotEmpty())
        // Sebagian besar perjalanan lurus: titik beloknya jauh lebih sedikit daripada petaknya.
        assertTrue(rute.size < 120, "${rute.size} titik")
    }

    @Test fun dermagaHanyaDiTepiLaut() {
        val p = baru()
        val b = p.letakDermaga()!!
        assertTrue(p.bisaBangun(JenisBangunan.DERMAGA, b.first, b.second))
        assertTrue(!p.bisaBangun(JenisBangunan.RUMAH, b.first, b.second))
        assertTrue(!p.bisaBangun(JenisBangunan.DERMAGA, p.candi.x + 5, p.candi.y))
    }

    @Test fun wargaMembangunDermagaLaluMelatihKapal() {
        val p = baru()
        p.pilihSemua()
        val (x, y) = p.letakDermaga()!!
        val b = p.bangun(JenisBangunan.DERMAGA, x, y)!!
        assertTrue(maju(p, 120) { b.selesai }, "dermaga tidak jadi")
        assertTrue(p.latih(b, Latihan.JUNG))
        assertTrue(!p.latih(b, Latihan.LANCARAN), "belum zamannya")
        assertTrue(maju(p, 40) { p.warga.any { it.jenis == JenisUnit.JUNG } })
    }

    @Test fun perahuNelayanMengantarIkan() {
        val p = baru()
        val b = dermaga(p)
        assertTrue(p.latih(b, Latihan.PERAHU))
        assertTrue(maju(p, 20) { p.warga.any { it.jenis == JenisUnit.PERAHU } })
        val perahu = p.warga.first { it.jenis == JenisUnit.PERAHU }
        assertEquals(Sumber.MAKANAN, perahu.tugas, "langsung melaut")
        val awal = p.stok(Sumber.MAKANAN)
        maju(p, 120)
        assertTrue(p.stok(Sumber.MAKANAN) >= awal + 45, "hanya ${p.stok(Sumber.MAKANAN) - awal}")
    }

    @Test fun naikMenyeberangLaluMendarat() {
        val p = baru("pajajaran")
        val b = dermaga(p)
        val jung = kapal(p, JenisUnit.JUNG, b.x, b.y)
        p.pilihYang { !it.jenis.laut }
        assertEquals(6, p.naikKapal(jung))
        assertTrue(maju(p, 90) { jung.penumpang.size == 6 }, "naik ${jung.penumpang.size}")
        assertTrue(p.warga.count { it.tidur } == 6)
        val lawan = p.bangunanMusuh.first()
        p.pilih(jung)
        assertEquals(1, p.perintahkan(lawan.x + 0.5f, lawan.y + 3.5f))
        assertTrue(maju(p, 300) { jung.penumpang.isEmpty() }, "tidak mendarat")
        val pulau = p.peta.pulau((lawan.y + 3) * p.peta.lebar + lawan.x)
        assertEquals(6, p.warga.count { !it.jenis.laut && p.peta.pulau(p.petak(it)) == pulau })
        // Perjalanannya diteruskan ke tempat yang diketuk.
        maju(p, 40)
        assertTrue(p.warga.filter { !it.jenis.laut }.all { hypot(it.x - lawan.x, it.y - lawan.y) < 9f })
    }

    @Test fun muatanTerbatasDanGajahDihitungDua() {
        val p = baru()
        val b = dermaga(p)
        val jung = kapal(p, JenisUnit.JUNG, b.x, b.y)
        p.tambahPasukan(JenisUnit.GAJAH, 8)
        p.pilihYang { it.jenis == JenisUnit.GAJAH }
        assertEquals(6, p.naikKapal(jung))
        maju(p, 90) { jung.penumpang.size == 6 }
        assertEquals(12, jung.isiKapal)
        assertEquals(0, p.naikKapal(jung))
        p.pilih(jung)
        assertEquals(1, p.turunkan())
        assertTrue(maju(p, 60) { jung.penumpang.isEmpty() })
    }

    @Test fun karamDekatPantaiSelamatDiLautLepasTidak() {
        for (jauh in listOf(false, true)) {
            val p = baru()
            val b = dermaga(p)
            val jung = kapal(p, JenisUnit.JUNG, b.x, b.y)
            p.pilihYang { !it.jenis.laut }
            p.naikKapal(jung)
            assertTrue(maju(p, 90) { jung.penumpang.size == 6 })
            if (jauh) {
                p.pilih(jung)
                // Laut Jawa, jauh dari pantai mana pun.
                p.perintahkan(200.5f, 165.5f)
                assertTrue(maju(p, 120) { !jung.berjalan })
            }
            jung.nyawa = 1
            val pemburu = kapal(p, JenisUnit.LANCARAN, jung.x.toInt() + 3, jung.y.toInt())
            p.lukaiUntukUji(jung, pemburu)
            p.perbarui(0.05f)
            assertTrue(jung !in p.warga)
            val orang = p.warga.filter { !it.jenis.laut }
            assertEquals(if (jauh) 0 else 6, orang.size)
            assertTrue(orang.all { !it.tidur && it.nyawa <= it.nyawaPenuh / 2 + 1 })
        }
    }

    @Test fun kapalPerangMenembakBangunanPesisirDanKapalLawan() {
        val p = baru("majapahit", saya = "bali")
        val kota = p.bangunanMusuh.first()
        val perang = kapal(p, JenisUnit.JUNG_PERANG, kota.x, kota.y)
        p.pilih(perang)
        val rumah = p.bangunanMusuh.first { b -> p.bisaDiserbu(perang, b) }
        assertEquals(1, p.serang(rumah))
        val awal = rumah.nyawa
        maju(p, 40)
        assertTrue(rumah.nyawa < awal, "bangunan tidak tertembak")
        val jung = kapal(p, JenisUnit.JUNG, perang.x.toInt() + 6, perang.y.toInt(), pihak = 1)
        assertEquals(1, p.serang(jung))
        assertTrue(maju(p, 60) { jung.nyawa <= 0 }, "kapal lawan tidak karam")
    }

    @Test fun kapalAngkutTidakBisaMenyerangDanDaratTidakMengejarKeLaut() {
        val p = baru("majapahit", saya = "bali")
        val kota = p.bangunanMusuh.first()
        val jung = kapal(p, JenisUnit.JUNG, kota.x, kota.y)
        p.pilih(jung)
        assertEquals(0, p.serang(kota))
        val lepas = kapal(p, JenisUnit.JUNG, 320, 175, pihak = 1)
        p.tambahPasukan(JenisUnit.PRAJURIT, 2)
        p.pilihYang { it.jenis == JenisUnit.PRAJURIT }
        assertEquals(0, p.serang(lepas))
    }

    @Test fun lancaranMengalahkanJungPerangDenganHargaYangSama() {
        val p = baru("majapahit", saya = "bali")
        val a = List(3) { kapal(p, JenisUnit.LANCARAN, 325 + it * 2, 170) }
        val b = List(2) { kapal(p, JenisUnit.JUNG_PERANG, 325 + it * 2, 178, pihak = 1) }
        p.pilihYang { it in a }
        p.serang(b[0])
        maju(p, 90) { a.none { it.nyawa > 0 } || b.none { it.nyawa > 0 } }
        assertTrue(a.any { it.nyawa > 0 } && b.none { it.nyawa > 0 }, "sisa ${a.map { it.nyawa }} lawan ${b.map { it.nyawa }}")
    }

    @Test fun kapalYangMengejarTidakMajuMundur() {
        val p = baru("majapahit", saya = "bali")
        val a = List(5) { kapal(p, JenisUnit.LANCARAN, 320 + it * 2, 170 + it % 2) }
        val sasaran = kapal(p, JenisUnit.JUNG, 342, 171, pihak = 1)
        sasaran.nyawa = 100_000
        p.pilihYang { it in a }
        p.serang(sasaran)
        var balik = 0
        // Letak dan langkah terakhir tiap kapal.
        val lalu = a.map { floatArrayOf(it.x, it.y, 0f, 0f) }
        repeat(20 * 15) { n ->
            if (n % 100 == 0) p.tuju(sasaran, p.perairan.tujuanSekitar(354, 171, p.perairan.utama, 1).first())
            p.perbarui(0.05f)
            for ((w, l) in a.zip(lalu)) {
                val dx = w.x - l[0]
                val dy = w.y - l[1]
                if (dx * l[2] + dy * l[3] < -0.0005f) balik++
                if (dx * dx + dy * dy > 1e-6f) { l[2] = dx; l[3] = dy }
                l[0] = w.x
                l[1] = w.y
            }
        }
        assertTrue(balik < 20, "berbalik arah $balik kali")
        assertTrue(sasaran.nyawa < 100_000, "sasaran tidak tertembak")
    }

    @Test fun armadaYangSudahSampaiDiamTanpaDempet() {
        val p = baru()
        for (jenis in listOf(JenisUnit.JUNG_PERANG, JenisUnit.LANCARAN)) {
            val y = if (jenis == JenisUnit.JUNG_PERANG) 170 else 186
            val a = List(6) { kapal(p, jenis, 322 + it % 3 * 3, y + it / 3 * 3) }
            p.pilihYang { it in a }
            for ((tx, ty) in listOf(336 to 172, 343 to 176, 331 to 177)) {
                p.berangkatkan(a, tx, ty)
                maju(p, 30)
                val letak = a.map { it.x to it.y }
                maju(p, 5)
                assertEquals(letak, a.map { it.x to it.y }, "$jenis masih bergeser sesudah sampai di $tx,$ty")
                for (i in a.indices) for (j in i + 1 until a.size) {
                    assertTrue(kotlin.math.hypot(a[i].x - a[j].x, a[i].y - a[j].y) >= 0.95f, "$jenis menumpuk")
                }
            }
        }
    }

    @Test fun kapalDiperbaikiDiDermaga() {
        val p = baru()
        val b = dermaga(p)
        val jung = kapal(p, JenisUnit.JUNG, b.x, b.y)
        jung.nyawa = 50
        maju(p, 30)
        assertTrue(jung.nyawa > 100, "${jung.nyawa}")
    }

    @Test fun simpananDenganKapalBerjalanSamaPersis() {
        fun buat() = baru("pajajaran", kendali = Kendali.KOMPUTER)
        val a = buat()
        val b = dermaga(a)
        val jung = kapal(a, JenisUnit.JUNG, b.x, b.y)
        a.latih(b, Latihan.PERAHU)
        a.pilihYang { !it.jenis.laut }
        a.naikKapal(jung)
        fun samakan(saat: String) {
            val c = buat()
            assertTrue(c.pulihkan(a.simpan()), saat)
            assertEquals(a.cap(), c.cap(), saat)
            repeat(20 * 20) { a.perbarui(0.05f); c.perbarui(0.05f) }
            assertEquals(a.cap(), c.cap(), "20 detik sesudah $saat")
        }
        samakan("berjalan ke kapal")
        maju(a, 60) { jung.penumpang.size == 6 }
        a.pilih(jung)
        a.perintahkan(a.candi.x + 0.5f, a.candi.y + 3.5f)
        samakan("mendarat")
    }
}
