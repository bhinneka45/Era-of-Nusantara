package id.aon.inti

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PagarTest {
    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.pilihSemua()
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat")
    }

    @Test fun pagarHanyaBisaDilewatiLewatPintu() {
        val peta = Sumatera.buat()
        peta.pagari(20, 20, 1, 1)
        assertTrue(peta.tembusPagar(21, 20, 22, 20))
        assertTrue(peta.tembusPagar(22, 20, 21, 20))
        assertTrue(peta.tembusPagar(20, 20, 21, 21))
        assertTrue(!peta.tembusPagar(21, 21, 22, 21))
        assertTrue(!peta.tembusPagar(19, 20, 18, 20))
        assertTrue(!peta.tembusPagar(20, 21, 20, 22))
        assertTrue(!peta.tembusPagar(21, 20, 22, 21))
        assertTrue(!peta.tembusPagar(22, 22, 21, 21))
        peta.lepas(20, 20, 1, 1)
        assertTrue(peta.tembusPagar(21, 21, 22, 21))
    }

    @Test fun wargaKeluarMasukLewatPintu() {
        for (jenis in JenisBangunan.values().filter { it.berpagar }) {
            val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
            val b = dirikan(p, jenis)
            fun dalam(x: Int, y: Int) = abs(x - b.x) <= 1 && abs(y - b.y) <= 1
            val sebelum = HashMap<Warga, Pair<Int, Int>>()
            var lewat = 0
            repeat(6000) {
                p.perbarui(0.05f)
                for (w in p.warga) {
                    val kini = w.x.toInt() to w.y.toInt()
                    val lalu = sebelum.put(w, kini) ?: continue
                    if (b.selesai && dalam(lalu.first, lalu.second) != dalam(kini.first, kini.second)) {
                        assertEquals(b.y, lalu.second, "${jenis.nama}: menembus pagar $lalu -> $kini")
                        assertEquals(b.y, kini.second, "${jenis.nama}: menembus pagar $lalu -> $kini")
                        assertEquals(b.x + 1, minOf(lalu.first, kini.first))
                        lewat++
                    }
                }
            }
            assertTrue(lewat > 0, "${jenis.nama}: tidak ada yang lewat pintu")
        }
    }

    @Test fun hewanDiDalamSelamaPintuTertutup() {
        for (jenis in Ternak.values()) {
            val k = Kawanan(jenis, 5)
            var berjalan = false
            repeat(200) {
                k.perbarui(0.05f) { _, _, _, _ -> true }
                if (k.pintu != Pintu.TERTUTUP) return@repeat
                for (h in k.ekor) {
                    assertTrue(abs(h.dx) <= 1.15f && abs(h.dy) <= 1f)
                    berjalan = berjalan || h.berjalan
                }
            }
            assertTrue(berjalan)
        }
    }

    @Test fun hewanKeluarLewatPintuLaluPulang() {
        for (jenis in Ternak.values()) {
            val k = Kawanan(jenis, 7)
            k.buka()
            var keluar = false
            var lalu = k.ekor.map { it.dx to it.dy }
            fun maju(detik: Int) = repeat(detik * 20) {
                k.perbarui(0.05f) { _, _, _, _ -> true }
                k.ekor.forEachIndexed { i, h ->
                    val (ax, ay) = lalu[i]
                    assertTrue(hypot(h.dx - ax, h.dy - ay) < 0.05f, "$jenis melompat")
                    // Garis pagar (|x| atau |y| = 1,5) hanya boleh dilintasi di pintu.
                    if ((abs(ax) <= 1.5f && abs(ay) <= 1.5f) != (abs(h.dx) <= 1.5f && abs(h.dy) <= 1.5f) && h.dx > 1.2f && ax < 1.8f && ax > 1.2f) {
                        keluar = true
                    }
                }
                lalu = k.ekor.map { it.dx to it.dy }
            }
            maju(60)
            assertEquals(Pintu.TERBUKA, k.pintu, "pintu berubah sendiri")
            assertTrue(keluar || k.ekor.any { it.diLuar }, "$jenis tidak keluar")
            k.tutup()
            maju(30)
            assertTrue(k.ekor.any { it.diLuar }, "$jenis pulang tanpa digiring")
            k.ekor.forEach(k::giring)
            maju(120)
            // Semua sudah pulang, tetapi pintu tetap terbuka sampai ada yang merapatkannya.
            assertEquals(Pintu.PULANG, k.pintu)
            assertTrue(k.ekor.none { it.diLuar || abs(it.dx) > 1.15f || abs(it.dy) > 1f }, "$jenis tertinggal di luar")
            assertTrue(k.rapatkan())
            maju(60)
            assertEquals(Pintu.TERTUTUP, k.pintu)
        }
    }

    @Test fun gembalaMendatangiTernakLaluMenggiringnya() {
        for (jenis in listOf(JenisBangunan.KANDANG_AYAM, JenisBangunan.KANDANG_DOMBA, JenisBangunan.PETERNAKAN)) {
            val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
            val b = dirikan(p, jenis)
            while (b.kawanan?.let { k -> k.ekor.count { it.diLuar && maxOf(abs(it.dx), abs(it.dy)) > 2.5f } > 0 } != true) {
                p.perbarui(0.05f)
                assertTrue(p.waktu < Permainan.DETIK_SIANG - 30f, "${jenis.nama}: tidak ada yang keluar")
            }
            val k = b.kawanan!!
            if (k.pintu != Pintu.TERBUKA) continue
            assertTrue(p.suruhPintu(b))
            val w = p.warga.first { it.urusPintu === b }
            var terdekat = Float.MAX_VALUE
            var n = 0
            while (w.urusPintu === b && n++ < 4000) {
                p.perbarui(0.05f)
                for (h in k.ekor) if (h.diLuar) terdekat = minOf(terdekat, hypot(b.x + 0.5f + h.dx - w.x, b.y + 0.5f + h.dy - w.y))
            }
            assertTrue(terdekat < 2f, "${jenis.nama}: gembala tidak mendatangi ternak ($terdekat)")
            assertTrue(k.semuaDiDalam, "${jenis.nama}: masih ada di luar")
            assertEquals(Pintu.TERTUTUP, k.pintu)
        }
    }

    @Test fun penggarapKadangMeninggalkanPintuTerbukaKadangTertutup() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
        val b = dirikan(p, JenisBangunan.KANDANG_DOMBA)
        val keadaan = HashSet<Pintu>()
        repeat(20000) {
            p.perbarui(0.05f)
            b.kawanan?.let { keadaan.add(it.pintu) }
        }
        assertTrue(Pintu.TERBUKA in keadaan && Pintu.TERTUTUP in keadaan, "$keadaan")
    }

    @Test fun wargaMembukaDanMenutupPintu() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
        val b = dirikan(p, JenisBangunan.KANDANG_AYAM)
        repeat(900) { p.perbarui(0.05f) }
        assertTrue(b.selesai)
        for (kali in 0..1) {
            val ingin = b.kawanan!!.pintu != Pintu.TERBUKA
            assertTrue(p.suruhPintu(b))
            val w = p.warga.first { it.urusPintu === b }
            var n = 0
            while (w.urusPintu === b && n++ < 4000) p.perbarui(0.05f)
            assertEquals(ingin, b.kawanan!!.pintu == Pintu.TERBUKA)
        }
    }

    @Test fun siangSelaluAdaYangTinggalDanMalamTidakKeluar() {
        for (jenis in Ternak.values()) {
            val k = Kawanan(jenis, 11)
            k.buka()
            var terbanyak = 0
            repeat(4000) {
                k.perbarui(0.05f) { _, _, _, _ -> true }
                terbanyak = maxOf(terbanyak, k.ekor.count { it.diLuar })
            }
            assertEquals(jenis.banyak - 1, terbanyak, "$jenis")
            k.malam = true
            repeat(2400) { k.perbarui(0.05f) { _, _, _, _ -> true } }
            assertTrue(k.semuaDiDalam, "$jenis masih di luar")
        }
    }

    @Test fun pagiPintuDibukaDanMalamDigiringMasuk() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
        val b = dirikan(p, JenisBangunan.KANDANG_DOMBA)
        fun sampai(detik: Float) { while (p.waktu < detik) p.perbarui(0.05f) }
        val sehari = Permainan.DETIK_SIANG + Permainan.DETIK_MALAM
        sampai(Permainan.DETIK_SIANG - 20f)
        assertTrue(!p.malam && p.gelap == 0f)
        sampai(sehari - 20f)
        assertTrue(p.malam && p.gelap == 1f)
        assertEquals(Pintu.TERTUTUP, b.kawanan!!.pintu)
        assertTrue(b.kawanan!!.semuaDiDalam)
        var terbuka = false
        while (p.waktu < sehari + 40f) {
            p.perbarui(0.05f)
            terbuka = terbuka || b.kawanan!!.pintu == Pintu.TERBUKA
        }
        assertTrue(terbuka, "pintu tidak dibuka pagi hari")
    }

    @Test fun pintuTampakTertutupDiMalamHariWalauDimasuki() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500)
        val b = dirikan(p, JenisBangunan.KANDANG_AYAM)
        while (b.kawanan == null) p.perbarui(0.05f) // tunggu sampai jadi
        assertTrue(!p.malam)
        fun keDepanPintu(w: Warga) { w.x = b.x + 0.5f + Permainan.PINTU_GAMBAR; w.y = b.y + 0.5f }
        val w = p.warga.first()
        for (lain in p.warga) { lain.ladang = null; lain.urusPintu = null }
        b.kawanan!!.rapatkan()
        for (k in b.kawanan!!.ekor) k.diLuar = false
        assertTrue(b.kawanan!!.rapatkan())
        keDepanPintu(w)
        assertTrue(!p.pintuTampak(b), "orang lewat biasa tidak membuka pintu")
        w.ladang = b
        assertTrue(p.pintuTampak(b), "siang: terbuka saat penggembala masuk")
        // Tidak ada yang memanen selama menunggu malam, supaya kandangnya tidak habis.
        for (lain in p.warga) { lain.ladang = null; lain.tugas = null; lain.urusPintu = null; lain.proyek = null }
        while (!p.malam) p.perbarui(0.05f)
        for (k in b.kawanan!!.ekor) k.diLuar = false
        assertTrue(b.kawanan!!.rapatkan())
        keDepanPintu(w)
        w.ladang = b
        assertTrue(!p.pintuTampak(b), "malam: tetap tertutup")
    }

    @Test fun muatanDariKandangTercatatAsalnya() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500)
        val b = dirikan(p, JenisBangunan.KANDANG_AYAM)
        repeat(2000) { p.perbarui(0.05f) }
        p.pilihSemua()
        assertTrue(p.garap(b) > 0)
        var tercatat = false
        repeat(1200) {
            p.perbarui(0.05f)
            tercatat = tercatat || p.warga.any { it.muatan > 0 && it.asalMuatan == JenisBangunan.KANDANG_AYAM }
        }
        assertTrue(tercatat)
    }

    private fun sampai(p: Permainan, detik: Float) { while (p.waktu < detik) p.perbarui(0.05f) }

    @Test fun wargaMerondaLaluTidurDanBangunPagi() {
        val p = Permainan(Sumatera.buat())
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        assertTrue(p.warga.all { it.tidur }, "masih ada yang terjaga")
        assertTrue(p.insan.all { it.tidur })
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM + 5f)
        assertTrue(p.warga.none { it.tidur || it.meronda })
        assertTrue(p.insan.none { it.tidur })
    }

    @Test fun penghuniKeluarHidupSaatRumahnyaRoboh() {
        val p = Permainan(Sumatera.buat())
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        val rumah = p.bangunan.filter { it.jenis == JenisBangunan.RUMAH }
        val sebelum = p.warga.size
        val penyerang = p.musuh.first()
        for (r in rumah) { r.nyawa = 1; p.hantam(r, penyerang) }
        assertTrue(rumah.all { it.runtuh })
        assertEquals(sebelum, p.warga.size)
        assertTrue(p.warga.any { !it.tidur }, "penghuni tidak keluar")
    }

    @Test fun perintahMalamHariTidakDibatalkanTidur() {
        val p = Permainan(Sumatera.buat())
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 30f)
        p.pilihSemua()
        assertTrue(p.perintahkan(p.candi.x + 4f, p.candi.y + 4f) > 0)
        repeat(100) { p.perbarui(0.05f) }
        assertTrue(p.warga.none { it.tidur || it.meronda })
    }

    @Test fun wargaBaruDilatihDiMalamHariTetapDiLuar() {
        val p = Permainan(Sumatera.buat(), modalMakanan = 500)
        sampai(p, Permainan.DETIK_SIANG + 5f)
        val lama = p.warga.toSet()
        assertTrue(p.latih(p.bangunan.first()))
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        val w = p.warga.single { it !in lama }
        assertTrue(!w.tidur && !w.meronda, "warga baru ikut pulang")
        assertTrue(hypot(w.x - p.candi.x, w.y - p.candi.y) < 5f, "warga baru menjauhi candi")
        assertTrue(lama.all { it.tidur })
    }

    @Test fun kokokBerbunyiSekaliTiapPagi() {
        val p = Permainan(Sumatera.buat())
        var kokok = 0
        while (p.waktu < 500f) {
            p.perbarui(0.05f)
            kokok += p.kejadian.count { it.bunyi == Bunyi.KOKOK }
        }
        assertEquals(2, kokok)
    }

    @Test fun anakTumbuhJadiWargaDanDigantiAnakBaru() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        val sebelum = p.warga.toSet()
        val anak = p.insan.count { it.pihak == PEMAIN && it.jenis == Jiwa.ANAK }
        assertTrue(anak > 0 && p.insan.any { it.jenis == Jiwa.PEREMPUAN })
        assertEquals(600f, Permainan.DETIK_TUMBUH)
        var kabar = 0
        while (p.waktu < Permainan.DETIK_TUMBUH + 2f) {
            p.perbarui(0.05f)
            kabar += p.kejadian.count { it.bunyi == Bunyi.DEWASA && it.pihak == PEMAIN }
        }
        assertEquals(1, kabar, "pemain diberi tahu sekali saat anaknya dewasa")
        assertEquals(minOf(sebelum.size + 1, p.kapasitas), p.penduduknya)
        assertEquals(anak, p.insan.count { it.pihak == PEMAIN && it.jenis == Jiwa.ANAK })
        val dewasa = p.warga.first { it !in sebelum }
        assertTrue(dewasa.baru, "anak yang tumbuh dewasa ditandai baru")
        assertTrue(
            maxOf(kotlin.math.abs(dewasa.x - p.candi.x), kotlin.math.abs(dewasa.y - p.candi.y)) <= p.candi.jenis.setengah + 4,
            "berdiri di depan candi",
        )
        // Masuk malam berikutnya (630..719): tetap tidak meronda atau pulang tidur sebelum diberi pekerjaan.
        sampai(p, 700f)
        assertTrue(p.malam && !dewasa.meronda && !dewasa.tidur, "tidak pulang saat malam sebelum diberi kerja")
    }

    @Test fun jalanTerbentukBertahapLaluOborMenyalaMalam() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500)
        dirikan(p, JenisBangunan.RUMAH)
        dirikan(p, JenisBangunan.LUMBUNG)
        assertTrue(p.jalanTanah.isEmpty())
        sampai(p, 100f)
        assertTrue(p.jalanTanah.isEmpty(), "tanpa istana tidak ada jalan")
        p.selesaikanJalan()
        assertTrue(p.jalanTanah.isNotEmpty() && p.obor.isNotEmpty())
        assertTrue(p.obor.none { it.nyala })
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        assertTrue(p.obor.any { it.pihak == PEMAIN && it.nyala })
        val lagi = Permainan(Sumatera.buat()).also { it.pulihkan(p.simpan()) }
        assertTrue(lagi.jalanTanah.isNotEmpty())
    }

    @Test fun sesudahPagiWargaMelanjutkanPekerjaanSemula() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
        val kebun = dirikan(p, JenisBangunan.KEBUN)
        sampai(p, 100f)
        val (penebang, petani, pembangun) = p.warga
        p.pilih(penebang)
        val pohon = (0 until p.peta.tinggi * p.peta.lebar)
            .map { it % p.peta.lebar to it / p.peta.lebar }
            .filter { (x, y) -> p.peta.sumberDi(x, y) == Sumber.KAYU }
            .sortedBy { (x, y) -> hypot(x - penebang.x, y - penebang.y) }
        assertTrue(pohon.take(200).any { (x, y) -> p.kumpulkan(x, y) > 0 }, "A")
        p.pilih(petani)
        assertTrue(p.garap(kebun) > 0, "B")
        sampai(p, Permainan.DETIK_SIANG - 2f)
        p.pilih(pembangun)
        var barak: Bangunan? = null
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) {
            if (barak == null) barak = p.bangun(JenisBangunan.BARAK, p.candi.x + dx, p.candi.y + dy)
        }
        assertTrue(barak != null, "C " + p.alasanTidakBisaBangun(JenisBangunan.BARAK))
        // Barak dibiarkan belum jadi sampai malam, supaya ada yang harus dilanjutkan.
        barak!!.kemajuan = -200f
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        assertTrue(listOf(penebang, petani, pembangun).all { it.tidur }, "belum tidur")
        val kayu = p.stok(Sumber.KAYU)
        val makanan = p.stok(Sumber.MAKANAN)
        val kemajuan = barak.kemajuan
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM + 60f)
        assertEquals(Sumber.KAYU, penebang.tugas)
        assertTrue(petani.ladang === kebun, "D")
        assertTrue(pembangun.proyek === barak, "E")
        assertTrue(p.stok(Sumber.KAYU) > kayu, "tidak menebang lagi")
        assertTrue(p.stok(Sumber.MAKANAN) > makanan, "tidak menggarap lagi")
        assertTrue(barak.kemajuan > kemajuan, "tidak membangun lagi")
    }

    @Test fun peternakDanPenambangKembaliBekerjaSesudahPagi() {
        for (sumber in listOf(Sumber.EMAS, Sumber.BATU)) for (jenis in listOf(JenisBangunan.KANDANG_AYAM, JenisBangunan.PETERNAKAN)) {
            val p = Permainan(Sumatera.buat(), modalKayu = 500).also { it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 100 }
            val kandang = dirikan(p, jenis)
            sampai(p, 100f)
            val (penambang, peternak) = p.warga
            p.pilih(penambang)
            val tambang = (0 until p.peta.tinggi * p.peta.lebar)
                .map { it % p.peta.lebar to it / p.peta.lebar }
                .filter { (x, y) -> p.peta.sumberDi(x, y) == sumber }
                .sortedBy { (x, y) -> hypot(x - penambang.x, y - penambang.y) }
            assertTrue(tambang.take(200).any { (x, y) -> p.kumpulkan(x, y) > 0 }, "$sumber tidak terjangkau")
            p.pilih(peternak)
            assertTrue(p.garap(kandang) > 0)
            sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
            assertTrue(penambang.tidur && peternak.tidur, "belum tidur")
            val hasil = p.stok(sumber)
            val makanan = p.stok(Sumber.MAKANAN)
            sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM + 90f)
            assertEquals(sumber, penambang.tugas)
            assertTrue(peternak.ladang === kandang)
            assertTrue(p.stok(sumber) > hasil, "$sumber tidak ditambang lagi")
            assertTrue(p.stok(Sumber.MAKANAN) > makanan, "${jenis.nama} tidak digarap lagi")
        }
    }

    @Test fun wargaMenganggurMembangunLaluMengumpulkan() {
        val p = Permainan(Sumatera.buat(), modalKayu = 500, bantuOtomatis = true)
        val rumah = dirikan(p, JenisBangunan.RUMAH)
        // Perintah berjalan melepas tugas membangun: sesudah sampai, mereka menganggur.
        assertTrue(p.perintahkan(p.candi.x + 3f, p.candi.y + 3f) > 0)
        assertTrue(p.warga.all { it.proyek == null })
        sampai(p, Permainan.DETIK_DIAM + 8f)
        assertTrue(p.warga.any { it.proyek === rumah }, "tidak membantu membangun")
        sampai(p, 100f)
        assertTrue(rumah.selesai)
        // Selesai membangun mereka menganggur lagi, dan menunggu dulu sebelum mengumpulkan.
        sampai(p, 100f + Permainan.DETIK_DIAM + 8f)
        assertTrue(p.warga.all { it.tugas != null }, "tidak mengumpulkan sumber")
    }

    @Test fun menjelangMalamMuatanDisetorWalauBelumPenuh() {
        val p = Permainan(Sumatera.buat())
        sampai(p, Permainan.DETIK_SIANG - 20f)
        p.pilihSemua()
        val w = p.warga.first()
        val pohon = (0 until p.peta.tinggi * p.peta.lebar)
            .map { it % p.peta.lebar to it / p.peta.lebar }
            .filter { (x, y) -> p.peta.sumberDi(x, y) == Sumber.KAYU }
            .sortedBy { (x, y) -> hypot(x - w.x, y - w.y) }
        assertTrue(pohon.take(200).any { (x, y) -> p.kumpulkan(x, y) > 0 })
        sampai(p, Permainan.DETIK_SIANG - 0.1f)
        val dibawa = p.warga.sumOf { it.muatan }
        assertTrue(dibawa > 0, "tidak ada muatan")
        val kayu = p.stok(Sumber.KAYU)
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        assertTrue(p.warga.all { it.muatan == 0 && it.tidur }, "muatan belum disetor")
        assertTrue(p.stok(Sumber.KAYU) >= kayu + dibawa)
    }

    @Test fun tidakAdaWargaMematungSaatMalamTiba() {
        val p = Permainan(Sumatera.buat(), bantuOtomatis = true)
        sampai(p, Permainan.DETIK_SIANG - 20f)
        val diam = HashMap<Warga, Float>()
        var lalu = p.warga.associateWith { it.x to it.y }
        while (p.waktu < Permainan.DETIK_SIANG + 30f) {
            p.perbarui(0.05f)
            for (w in p.warga) {
                val sibuk = w.tidur || w.mengobrol || w.bekerja || w.membangun || w.lamaTaruh > 0f || w.urusPintu != null ||
                    lalu[w] != w.x to w.y
                diam[w] = if (sibuk) 0f else (diam[w] ?: 0f) + 0.05f
                if (p.waktu > Permainan.DETIK_SIANG) assertTrue(diam.getValue(w) < 1.5f, "mematung pada ${p.waktu}")
            }
            lalu = p.warga.associateWith { it.x to it.y }
        }
    }

    @Test fun lawanIkutTidurDanTidakDiberiKerjaMalamHari() {
        val p = Permainan(Sumatera.buat(), cerdas = true)
        sampai(p, Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        val sipil = p.musuh.filter { !it.prajurit }
        assertTrue(sipil.isNotEmpty() && sipil.all { it.tidur }, "lawan masih terjaga")
    }

    @Test fun tiapBangunanPunyaKeterangan() {
        for (j in JenisBangunan.values()) assertTrue(j.keterangan.size >= 2, j.nama)
        assertEquals("Biaya: 50 kayu · dibangun 20 detik", JenisBangunan.KANDANG_AYAM.keterangan[0])
    }

    @Test fun tiapKandangPunyaBunyiSendiri() {
        val bunyi = JenisBangunan.values().mapNotNull { it.ternak?.bunyi }
        assertEquals(3, bunyi.toSet().size)
    }
}
