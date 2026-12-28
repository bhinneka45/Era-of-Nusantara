package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JalanTest {
    private fun dirikan(p: Permainan, jenis: JenisBangunan, mulai: Int = 3): Bangunan {
        p.pilihSemua()
        for (r in mulai..16) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat untuk ${jenis.nama}")
    }

    private fun maju(p: Permainan, detik: Float) {
        val sampai = p.waktu + detik
        while (p.waktu < sampai) p.perbarui(0.05f)
    }

    private fun kota(jarak: Int = 5): Permainan {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        p.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 1000
        for (jenis in listOf(JenisBangunan.RUMAH, JenisBangunan.LUMBUNG, JenisBangunan.KEBUN, JenisBangunan.RUMAH)) {
            dirikan(p, jenis, jarak)
            maju(p, 60f)
        }
        maju(p, 60f)
        p.selesaikanJalan()
        return p
    }

    /** Petak jalan yang bisa dicapai dari [awal] lewat petak jalan bersebelahan. */
    private fun terhubung(p: Permainan, awal: Int): Set<Int> {
        val w = p.peta.lebar
        val dilihat = hashSetOf(awal)
        val antre = ArrayDeque(listOf(awal))
        while (antre.isNotEmpty()) {
            val t = antre.removeFirst()
            for (dy in -1..1) for (dx in -1..1) {
                val n = t + dy * w + dx
                if (n in p.jalanTanah && dilihat.add(n)) antre.add(n)
            }
        }
        return dilihat
    }

    private fun periksa(p: Permainan) {
        val w = p.peta.lebar
        for (kota in listOf(p.bangunan, p.bangunanMusuh)) {
            val candi = kota.first { it.jenis == JenisBangunan.CANDI }
            val dekatCandi = p.jalanTanah.firstOrNull {
                abs(it % w - candi.x) <= candi.setengahX + 1 && abs(it / w - candi.y) <= candi.setengahY + 1
            } ?: continue
            val sambung = terhubung(p, dekatCandi)
            for (b in kota) {
                if (b === candi || !b.selesai || b.runtuh) continue
                assertTrue(
                    sambung.any { abs(it % w - b.x) <= b.setengahX + 1 && abs(it / w - b.y) <= b.setengahY + 1 },
                    "${b.jenis.nama} di ${b.x},${b.y} tidak tersambung",
                )
            }
        }
        for (t in p.jalanTanah) {
            assertTrue(!p.peta.adaBangunan(t % w, t / w), "jalan di bawah bangunan")
            assertTrue(p.peta.bisaDilalui(t % w, t / w), "jalan tertutup pohon atau air")
            assertTrue(!(t + 1 in p.jalanTanah && t + w in p.jalanTanah && t + w + 1 in p.jalanTanah), "jalan dobel")
        }
    }

    @Test fun jalanSampaiDepanPintuDanSisaJalanLamaDibongkar() {
        val p = kota(7)
        val w = p.peta.lebar
        fun periksaPintu() {
            for (b in p.bangunan) {
                val x = b.x + b.setengahX + 1
                if (b.selesai && !b.runtuh && p.peta.bisaDilalui(x, b.y)) {
                    assertTrue(b.y * w + x in p.jalanTanah, "${b.jenis.nama} tanpa jalan di depan pintu")
                }
            }
        }
        periksaPintu()
        val sebelum = p.jalanTanah.toSet()
        dirikan(p, JenisBangunan.RUMAH, 6)
        maju(p, 60f)
        p.selesaikanJalan()
        periksaPintu()
        periksa(p)
        // Jaringan boleh tetap bila depan pintu rumah baru sudah berada di jalan lama.
        val baru = p.bangunan.last { it.jenis == JenisBangunan.RUMAH }
        assertTrue(p.jalanTanah != sebelum || baru.y * w + baru.x + baru.setengahX + 1 in sebelum)
    }

    @Test fun jalanTersambungDanTidakDobel() {
        val p = kota()
        assertTrue(p.jalanTanah.size > 5)
        periksa(p)
    }

    @Test fun wargaMemilihLewatJalan() {
        val p = Permainan(Sumatera.buat())
        val peta = p.peta
        val w = peta.lebar
        // Jalan berbentuk U di tanah lapang: memutar lewat jalan lebih jauh daripada memotong lurus.
        val y0 = p.candi.y
        val x0 = (3 until w - 12).first { x ->
            (0..6).all { dx -> (0..3).all { dy -> peta.bisaDilalui(x + dx, y0 + dy) } }
        }
        val jalan = (0..3).map { (y0 + it) * w + x0 } + (1..6).map { (y0 + 3) * w + x0 + it } + (0..2).map { (y0 + it) * w + x0 + 6 }
        for (t in jalan) peta.jalanTanah[t] = true
        peta.adaJalanTanah = true
        val awal = y0 * w + x0
        val akhir = y0 * w + x0 + 6
        val prajurit = p.pencari.cari(awal, akhir)
        val warga = p.pencari.cari(awal, akhir, luar = Jalur.ENGGAN_LUAR_JALAN)
        assertEquals(6, prajurit.size)
        assertTrue(warga.count { peta.jalanTanah[it] } == warga.size, "warga memotong lewat rumput")
    }

    @Test fun jalanYangTertimpaBangunanDisambungLagi() {
        // Bangunan berjauhan supaya jalannya panjang dan ada ruang untuk menimpanya.
        val p = kota(9)
        val w = p.peta.lebar
        var menimpa = 0
        repeat(3) {
            p.pilihSemua()
            // Bersihkan pohon di sekitar jalan supaya ada lahan untuk menimpanya.
            for (t in p.jalanTanah.toList()) for (dy in -3..3) for (dx in -3..3) {
                if (p.peta.medan(t % w + dx, t / w + dy) == Medan.HUTAN) p.peta.tebang(t + dy * w + dx)
            }
            p.perbarui(0.05f)
            // Letak apa pun yang menutupi petak jalan.
            val b = p.jalanTanah.toList().firstNotNullOfOrNull { t ->
                (-1..1).firstNotNullOfOrNull { dy ->
                    (-1..1).firstNotNullOfOrNull { dx -> p.bangun(JenisBangunan.RUMAH, t % w + dx, t / w + dy) }
                }
            }
                ?: return@repeat
            menimpa++
            // Langsung sesudah tertimpa pun tidak boleh ada yang terputus.
            p.selesaikanJalan()
            periksa(p)
            maju(p, 60f)
            p.selesaikanJalan()
            periksa(p)
        }
        assertTrue(menimpa > 0, "tidak ada bangunan yang bisa menimpa jalan")
    }

    @Test fun jalanSamaSesudahDimuat() {
        val p = kota()
        val lagi = Permainan(Sumatera.buat()).also { it.pulihkan(p.simpan()) }
        periksa(lagi)
        assertTrue(lagi.jalanTanah.isNotEmpty())
    }

    @Test fun semuaPekerjaLanjutSesudahDuaMalam() {
        val p = Permainan(Sumatera.buat(), modalKayu = 2000)
        p.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 1000
        val ladang = listOf(JenisBangunan.SAWAH, JenisBangunan.KANDANG_DOMBA, JenisBangunan.KEBUN).map { jenis ->
            dirikan(p, jenis).also { b -> while (!b.selesai && p.waktu < 130f) p.perbarui(0.05f) }
        }
        assertTrue(ladang.all { it.selesai }, "ladang belum jadi: ${p.waktu}")
        val petani = p.warga.take(ladang.size)
        for ((w, l) in petani.zip(ladang)) {
            p.pilih(w)
            assertTrue(p.garap(l) > 0, l.jenis.nama)
        }
        val hari = Permainan.DETIK_SIANG + Permainan.DETIK_MALAM
        for (ke in 1..2) {
            while (p.waktu < hari * ke + 2f) p.perbarui(0.05f)
            val awal = p.stok(Sumber.MAKANAN)
            maju(p, 100f)
            for ((w, l) in petani.zip(ladang)) assertTrue(w.ladang === l, "hari $ke: ${l.jenis.nama} ditinggalkan")
            assertTrue(p.stok(Sumber.MAKANAN) > awal, "hari $ke: tidak ada panen")
        }
    }

    @Test fun oborDiTepiJalanDiPersimpanganDanDepanBangunan() {
        val p = kota(7)
        val w = p.peta.lebar
        assertTrue(p.obor.isNotEmpty())
        val gedung = p.bangunan + p.bangunanMusuh
        fun jarakGedung(x: Float, y: Float, b: Bangunan) = maxOf(
            abs(x - (b.x + 0.5f)) - (b.setengahX + 0.5f), abs(y - (b.y + 0.5f)) - (b.setengahY + 0.5f),
        )
        for (o in p.obor) {
            if (o.kecil) continue
            // Tidak di tengah jalan: paling tidak 0,62 petak dari pusat petak jalan mana pun menurut layar.
            for (t in p.jalanTanah) {
                val dx = o.x - (t % w + 0.5f)
                val dy = o.y - (t / w + 0.5f)
                assertTrue(kotlin.math.hypot(dx - dy, (dx + dy) / 2) >= 0.46f, "obor di jalan ${o.x},${o.y}")
            }
            assertTrue(
                gedung.any { jarakGedung(o.x, o.y, it) <= 1f } ||
                    p.jalanTanah.any { kotlin.math.hypot(o.x - (it % w + 0.5f), o.y - (it / w + 0.5f)) <= 2.2f },
                "obor jauh dari bangunan dan jalan",
            )
        }
        // Rumah yang berhimpitan boleh tanpa obor: tidak ada tempat yang tidak menimpa gambarnya.
        fun berhimpit(b: Bangunan) = gedung.any { it !== b && it.jenis.setengah == 0 && abs(it.x - b.x) <= 2 && abs(it.y - b.y) <= 2 }
        for (b in p.bangunan) if (b.selesai && !berhimpit(b)) {
            assertTrue(p.obor.any { jarakGedung(it.x, it.y, b) <= 1f }, "${b.jenis.nama} tanpa obor di depannya")
        }
    }

    @Test fun oborTidakMenimpaRumahBerdempetan() {
        val p = Permainan(Sumatera.buat())
        p.bangunGratis = true
        p.pilihSemua()
        val rumah = JenisBangunan.RUMAH
        var deret = emptyList<Bangunan>()
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) if (deret.isEmpty()) {
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            val letak = listOf(x to y, x to y + 2, x + 3 to y, x + 3 to y + 2)
            if (letak.all { p.bisaBangun(rumah, it.first, it.second) })
                deret = letak.mapNotNull { p.bangun(rumah, it.first, it.second) }
        }
        assertEquals(4, deret.size)
        for (b in deret) b.kemajuan = rumah.lamaBangun
        repeat(100) { p.perbarui(0.05f) }
        assertTrue(p.obor.isNotEmpty())
        for (o in p.obor) for (b in p.bangunan + p.bangunanMusuh) {
            if (b.jenis.setengah != 0 || b.runtuh) continue
            val dx = o.x - (b.x + 0.5f)
            val dy = o.y - (b.y + 0.5f)
            assertTrue(!(dx in -1f..1.25f && abs(dy) <= 0.6f), "obor di tangga rumah ${b.x},${b.y}: ${o.x},${o.y}")
        }
    }

    @Test fun menyapuHanyaDiHalamanRumahAtauTanahKosong() {
        val p = kota()
        var menyapu = 0
        val sampai = p.waktu + 400f
        while (p.waktu < sampai) {
            val sebelum = p.insan.filter { it.kegiatan == Kegiatan.MENYAPU }.toSet()
            p.perbarui(0.05f)
            for (i in p.insan) if (i.kegiatan == Kegiatan.MENYAPU && i !in sebelum) {
                val x = i.x.toInt()
                val y = i.y.toInt()
                menyapu++
                assertTrue((-1..1).all { dy -> (-1..1).all { dx -> p.peta.medan(x + dx, y + dy) != Medan.GUNUNG } }, "menyapu di lereng $x,$y")
                assertTrue(!p.peta.diAlun(x, y) && !p.peta.adaBangunan(x, y), "menyapu di $x,$y")
            }
        }
        assertTrue(menyapu > 0, "tidak ada yang menyapu")
    }

    @Test fun sumurSedikitDanDipakaiPerempuan() {
        val p = kota()
        val milik = p.sumur.filter { it.pihak == PEMAIN }
        assertTrue(milik.size in 1..3, "sumur ${milik.size}")
        for (u in p.sumur) {
            assertTrue(!p.peta.adaBangunan(u.x, u.y) && u.y * p.peta.lebar + u.x !in p.jalanTanah)
        }
        val kegiatan = HashSet<Kegiatan>()
        var membawa = false
        val sampai = p.waktu + 400f
        while (p.waktu < sampai) {
            p.perbarui(0.05f)
            for (i in p.insan) if (i.jenis == Jiwa.PEREMPUAN && !i.tidur) {
                kegiatan.add(i.kegiatan)
                membawa = membawa || i.membawaAir
            }
        }
        assertTrue(Kegiatan.MENIMBA in kegiatan && Kegiatan.MENCUCI in kegiatan, "$kegiatan")
        assertTrue(membawa, "tidak ada yang membawa air pulang")
    }

    @Test fun jalurMemilihJalanBilaLebihCepatSaja() {
        val peta = Sumatera.buat()
        val jalur = Jalur(peta)
        val w = peta.lebar
        // Cari lapangan kosong 20 x 14 petak.
        val (x0, y0) = (0 until peta.tinggi - 14).flatMap { y -> (0 until w - 20).map { it to y } }
            .first { (x, y) -> (0 until 14).all { dy -> (0 until 20).all { dx -> peta.bisaDilalui(x + dx, y + dy) } } }
        fun p(dx: Int, dy: Int) = (y0 + dy) * w + x0 + dx
        fun jalanU(turun: Int) {
            peta.jalanTanah.fill(false)
            for (dy in 0..turun) { peta.jalanTanah[p(0, dy)] = true; peta.jalanTanah[p(14, dy)] = true }
            for (dx in 0..14) peta.jalanTanah[p(dx, turun)] = true
            peta.adaJalanTanah = true
        }
        jalanU(3)
        assertTrue(jalur.cari(p(0, 0), p(14, 0)).count { peta.jalanTanah[it] } > 10, "tidak memakai jalan yang lebih cepat")
        jalanU(12)
        assertTrue(jalur.cari(p(0, 0), p(14, 0)).count { peta.jalanTanah[it] } < 4, "memutar terlalu jauh lewat jalan")
    }

    @Test fun ambilAirTidakMenyeberangiSungai() {
        val p = Permainan(Sumatera.buat())
        val peta = p.peta
        fun sungai(x: Int, y: Int) = peta.medan(x, y) == Medan.SUNGAI
        repeat(20 * 150) {
            p.perbarui(0.05f)
            for (i in p.insan) if (i.niat != null || i.membawaAir) {
                assertTrue(!sungai(i.x.toInt(), i.y.toInt()), "menyeberang di ${i.x},${i.y}")
            }
        }
    }

    @Test fun ruteTanpaSungaiTidakMasukSungai() {
        val peta = Sumatera.buat()
        val jalur = Jalur(peta)
        val w = peta.lebar
        var diuji = 0
        for (y in 1 until peta.tinggi - 1) for (x in 2 until w - 2) {
            if (diuji >= 20 || peta.medan(x, y) != Medan.SUNGAI) continue
            val a = y * w + x - 2
            val b = y * w + x + 2
            if (jalur.nomorDaratan(a) < 0 || jalur.nomorDaratan(a) != jalur.nomorDaratan(b)) continue
            diuji++
            val rute = jalur.cari(a, b, tanpaSungai = true, batas = 30f)
            assertTrue(rute.none { peta.medan(it % w, it / w) == Medan.SUNGAI })
            assertTrue(rute.isEmpty() || rute.last() == b)
        }
        assertTrue(diuji > 0)
    }

    @Test fun jalanBersihDariTunggulDanCucianTidakDiJalan() {
        val p = Permainan(Sumatera.buat())
        val w = p.peta.lebar
        repeat(20 * 150) {
            p.perbarui(0.05f)
            for (i in p.insan) if (i.kegiatan == Kegiatan.MENCUCI && !i.berjalan) {
                assertTrue(i.y.toInt() * w + i.x.toInt() !in p.jalanTanah, "mencuci di jalan")
            }
        }
        p.selesaikanJalan()
        assertTrue(p.jalanTanah.isNotEmpty())
        assertTrue(p.jalanTanah.none { p.peta.tunasDi(it % w, it / w) != null }, "ada tunggul di jalan")
    }

    @Test fun totalHasilKandangBerbonus() {
        assertEquals(750, JenisBangunan.PETERNAKAN.isi)
        assertEquals(300, JenisBangunan.KANDANG_AYAM.isi)
        assertEquals(540, JenisBangunan.KANDANG_DOMBA.isi)
    }
}
