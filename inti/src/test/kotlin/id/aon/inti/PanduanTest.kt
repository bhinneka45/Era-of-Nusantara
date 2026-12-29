package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PanduanTest {
    private fun teks(b: Bab) = b.butir.joinToString("\n") { it.judul + "\n" + it.isi.joinToString("\n") }
    private val semua = Panduan.bab.joinToString("\n", transform = ::teks)

    @Test fun babPertamaMenjelaskanMenangDanKalah() {
        val isi = Panduan.bab.first().butir
        assertTrue(isi.any { "MENANG" in it.judul && "candi lawan roboh" in it.judul })
        assertTrue(isi.any { "KALAH" in it.judul && "candimu roboh" in it.judul })
    }

    @Test fun babTersusunMenurutKelompoknya() {
        val urutan = Panduan.bab.map { it.kelompok.ordinal }
        assertEquals(urutan.sorted(), urutan, "bab satu kelompok harus berurutan")
        assertEquals(Kelompok.values().toSet(), Panduan.bab.map { it.kelompok }.toSet())
    }

    /** Yang baru ditambahkan ke enum tidak boleh terlewat dari panduan. */
    @Test fun semuaIsiPermainanDijelaskan() {
        val nama = JenisBangunan.values().map { it.nama } + Latihan.values().map { it.nama } + Zaman.values().map { it.nama } +
            Ilmu.values().map { it.nama } + Kesulitan.values().map { it.nama } + DaftarKerajaan.semua.map { it.nama } + Pangkat.values().map { it.nama }
        for (n in nama) assertTrue(semua.contains(n, ignoreCase = true), "$n belum dijelaskan di panduan")
        for (l in Langkah.values()) assertTrue(l.petunjuk() in semua, "${l.name} tidak ada di panduan")
    }

    @Test fun kalimatPendekDanTidakAdaYangKosong() {
        assertEquals(Panduan.bab.size, Panduan.bab.map { it.judul }.toSet().size)
        for (b in Panduan.bab) for (u in b.butir) {
            assertTrue(u.judul.isNotBlank() && u.isi.isNotEmpty() && u.isi.none { it.isBlank() }, "${b.judul}: ${u.judul}")
            for (k in u.isi) assertTrue(k.length <= 220, "Terlalu panjang: $k")
        }
        // Kartu di dalam permainan hanya muat beberapa baris.
        for (l in Langkah.values()) for (k in DaftarKerajaan.semua) {
            assertTrue(l.petunjuk(k.pusat).length <= 135, "Terlalu panjang: ${l.petunjuk(k.pusat)}")
        }
    }

    @Test fun angkanyaSesuaiKode() {
        assertTrue("3.500 nyawa" in semua)
        assertTrue("Siang berlangsung 2,5 menit, malam 1,5 menit." in semua)
        assertTrue("Biaya: 300 makanan, 100 emas, 40 detik." in semua)
        assertTrue("Serangan pertama paling cepat 5,5 menit sesudah mulai, dengan 5 orang." in semua)
    }

    // ---------- petunjuk langkah demi langkah ----------

    /** Kerjakan langkah yang sedang ditunjukkan, persis seperti petunjuknya. */
    private fun kerjakan(p: Permainan, m: Pemandu) {
        fun pilihWarga(n: Int) {
            var sisa = n
            p.pilihYang { !it.prajurit && !it.pegawai && it.tugas == null && sisa-- > 0 }
            if (p.jumlahTerpilih == 0) p.pilih(p.warga.first { !it.prajurit && !it.pegawai })
        }
        fun ambil() {
            pilihWarga(1)
            val (x, y) = m.letak()!!
            assertTrue(p.kumpulkan(x.toInt(), y.toInt()) > 0, "${m.kini}: tempat yang ditunjukkan tidak bisa dicapai")
        }
        fun dirikan(j: JenisBangunan): Bangunan {
            pilihWarga(2)
            val (x, y) = (if (j.pesisir) p.letakDermaga() else p.letakTerdekat(j, p.candi.x, p.candi.y))!!
            return p.bangun(j, x, y)!!
        }
        when (m.kini!!) {
            Langkah.PILIH -> pilihWarga(1)
            Langkah.MAKANAN, Langkah.KAYU, Langkah.TAMBANG -> ambil()
            Langkah.LATIH -> assertTrue(p.latih(p.candi))
            Langkah.RUMAH -> dirikan(JenisBangunan.RUMAH)
            Langkah.LADANG -> dirikan(JenisBangunan.KEBUN)
            Langkah.BARAK -> {
                val b = dirikan(JenisBangunan.BARAK)
                repeat(4000) { if (!b.selesai) p.perbarui(0.1f) }
            }
            Langkah.PASUKAN -> assertTrue(p.latih(p.bangunan.first { it.jenis == JenisBangunan.BARAK }))
            Langkah.ZAMAN -> assertTrue(p.naikZaman())
            Langkah.KAPAL -> {
                val d = dirikan(JenisBangunan.DERMAGA)
                repeat(4000) { if (!d.selesai) p.perbarui(0.1f) }
                assertTrue(p.latih(d, Latihan.JUNG))
            }
            Langkah.SERBU -> {
                val candi = p.bangunanMusuh.first { it.jenis == JenisBangunan.CANDI }
                p.tambahPasukan(JenisUnit.GAJAH, 40)
                p.pilihYang { it.prajurit }
                repeat(6000) {
                    if (p.hasil == null) {
                        if (it % 50 == 0) p.serang(candi)
                        p.perbarui(0.1f)
                    }
                }
            }
        }
    }

    @Test fun petunjukMajuSampaiMenang() {
        for (pilihan in 0..1) {
            val p = Permainan(Sumatera.buat(), pilihan = pilihan)
            p.sumberTakTerbatas = true
            val m = Pemandu(p)
            val urutan = ArrayList<Langkah>()
            while (true) {
                m.perbarui()
                val l = m.kini ?: break
                assertTrue(l !in urutan, "$l tidak dianggap selesai")
                urutan.add(l)
                // Tambang batu dan emas dianggap sudah ada bila persediaannya tak terbatas.
                kerjakan(p, m)
            }
            assertEquals(Langkah.values().toList() - Langkah.TAMBANG - Langkah.KAPAL, urutan)
            assertEquals(PEMAIN, p.hasil)
        }
    }

    @Test fun petunjukTambangMemintaBatuLaluEmas() {
        for (pilihan in 0..1) {
            val p = Permainan(Sumatera.buat(), pilihan = pilihan)
            val m = Pemandu(p, Langkah.TAMBANG.ordinal)
            for (s in listOf(Sumber.BATU, Sumber.EMAS)) {
                m.perbarui()
                assertEquals(Langkah.TAMBANG, m.kini)
                val (x, y) = m.letak()!!
                assertEquals(s, p.peta.sumberDi(x.toInt(), y.toInt()))
                kerjakan(p, m)
            }
            assertTrue(m.perbarui())
            assertEquals(Langkah.BARAK, m.kini)
        }
    }

    @Test fun tanpaLawanTidakDisuruhMenyerang() {
        val p = Permainan(Sumatera.buat(), Susunan(listOf(Peserta("melayu", Kendali.MANUSIA))))
        val m = Pemandu(p, Langkah.SERBU.ordinal)
        assertEquals(null, m.kini)
        assertEquals(Langkah.values().size - 2, m.banyak)
        assertEquals(null, m.letak())
    }

    @Test fun lawanDiSeberangMenyuruhMenyiapkanKapal() {
        val p = Permainan(Nusantara.buat(), Susunan(listOf(Peserta("bali", Kendali.MANUSIA), Peserta("selaparang", Kendali.KOMPUTER, Kesulitan.MUDAH))))
        p.sumberTakTerbatas = true
        val m = Pemandu(p, Langkah.KAPAL.ordinal)
        assertEquals(Langkah.KAPAL, m.kini)
        val (x, y) = m.letak()!!
        assertEquals(p.letakDermaga(), x.toInt() to y.toInt())
        kerjakan(p, m)
        assertTrue(m.perbarui())
        assertEquals(Langkah.SERBU, m.kini)
        assertEquals(p.pihak[1].candi.x, m.letak()!!.first.toInt())
    }

    @Test fun langkahTidakMundurWalauPilihanDilepas() {
        val p = Permainan(Sumatera.buat())
        assertEquals(Pemandu.WARGA_AWAL, p.warga.size)
        val m = Pemandu(p)
        assertEquals(Langkah.PILIH, m.kini)
        p.pilih(p.warga[0])
        assertTrue(m.perbarui())
        p.batalPilih()
        assertTrue(!m.perbarui())
        assertEquals(Langkah.MAKANAN, m.kini)
    }
}
