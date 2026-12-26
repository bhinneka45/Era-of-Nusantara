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

    @Test fun jalanTersambungDanTidakDobel() {
        val p = kota()
        assertTrue(p.jalanTanah.size > 5)
        periksa(p)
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

    @Test fun jalanBerakhirDiDepanPintu() {
        val p = kota()
        val w = p.peta.lebar
        for (b in p.bangunan) if (b.selesai && !b.runtuh) {
            assertTrue(b.y * w + b.x + b.setengahX + 1 in p.jalanTanah, "${b.jenis.nama} di ${b.x},${b.y} tanpa jalan di depan pintu")
        }
        val potret = p.potretJalan()
        for (b in p.bangunan) assertTrue(
            potret.ujung.any { it.x == b.x + b.setengahX + 1 && it.y == b.y && it.dx == -1 && it.dy == 0 },
            "ujung jalan ${b.jenis.nama} tidak tergambar",
        )
    }

    @Test fun ruasLamaDibongkarSesudahBangunannyaRuntuh() {
        val p = kota(9)
        val panjang = p.jalanTanah.size
        for (b in p.bangunan.filter { it.jenis != JenisBangunan.CANDI && it.gambar == null }) b.nyawa = 0
        p.perbarui(0.05f)
        assertEquals(panjang, p.jalanTanah.size, "jalan lama hilang sendiri tanpa tukang")
        p.selesaikanJalan()
        assertTrue(p.jalanTanah.size < panjang, "ruas lama tidak dibongkar")
        periksa(p)
        // Semua petak yang tersisa masih dipakai: tidak ada lagi yang usang.
        assertEquals(null, p.kota.petakUsang(p.pihak[PEMAIN], p.pihak[MUSUH]))
    }

    @Test fun potretJalanMembedakanJembatanDanArahnya() {
        val peta = Sumatera.buat()
        val w = peta.lebar
        val sungai = (0 until w * peta.tinggi).first { t ->
            t % w in 2 until w - 2 && t / w in 2 until peta.tinggi - 2 &&
                peta.medan(t % w, t / w) == Medan.SUNGAI && peta.medan(t % w + 1, t / w) != Medan.SUNGAI
        }
        // Lurus ke timur, lalu petak serong dan siku yang saling menutupi.
        val potret = PotretJalan(peta, setOf(sungai, sungai + 1, sungai + 1 + w, sungai - 1 + w), emptyList())
        val x = sungai % w
        val y = sungai / w
        assertTrue(potret.jembatanDi(x, y) && !potret.jembatanDi(x + 1, y))
        assertTrue(sungai + 1 in potret.darat && sungai in potret.jembatan)
        // (1, 1) tidak dihitung karena sudah tersambung siku lewat (1, 0); (-1, 1) tetap serong.
        assertEquals(listOf(0, 3), potret.arah(x, y))
        assertTrue(!potret.ada(-1, 0) && !potret.ada(w, 0))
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
        for (b in p.bangunan) if (b.selesai) {
            assertTrue(p.obor.any { jarakGedung(it.x, it.y, b) <= 1f }, "${b.jenis.nama} tanpa obor di depannya")
        }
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
