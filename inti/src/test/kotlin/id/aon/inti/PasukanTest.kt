package id.aon.inti

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PasukanTest {
    private fun baru() = Permainan(Sumatera.buat())

    private fun maju(p: Permainan, detik: Float) = repeat((detik * 20).toInt()) { p.perbarui(0.05f) }

    /** Permainan tanpa unit lawan, di zaman tertinggi dan dengan persediaan penuh. */
    private fun kaya(zaman: Zaman = Zaman.KEMAHARAJAAN) = baru().also { p ->
        p.pihak[MUSUH].unit.clear()
        p.pihak[PEMAIN].zaman = zaman
        p.pihak[PEMAIN].stok.fill(5000)
    }

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        val c = p.candi
        for (r in 4..14) for (dy in -r..r) for (dx in -r..r) {
            if (!p.bisaBangun(jenis, c.x + dx, c.y + dy)) continue
            p.suruhBangun(p.pihak[PEMAIN], jenis, c.x + dx, c.y + dy, p.warga.filter { !it.prajurit })
            val b = p.bangunan.last()
            var n = 0
            while (!b.selesai && n++ < 4000) p.perbarui(0.05f)
            assertTrue(b.selesai, "$jenis tidak selesai")
            return b
        }
        error("tidak ada lahan untuk $jenis")
    }

    /** Petak terbuka memanjang ke timur, jauh dari kedua candi. [datar] = baris tengahnya tanah datar semua. */
    private fun lapangan(p: Permainan, panjang: Int, datar: Boolean = false): Pair<Int, Int> {
        for (y in 10 until p.peta.tinggi - 10) for (x in 10 until p.peta.lebar - panjang - 10) {
            if (p.pihak.any { hypot((it.candi.x - x).toFloat(), (it.candi.y - y).toFloat()) < 25f }) continue
            if ((0..panjang).all { dx -> (-3..3).all {
                p.peta.bisaDilalui(x + dx, y + it) && (!datar || it != 0 || p.peta.medan(x + dx, y) == Medan.DATARAN)
            } }) return x to y
        }
        error("tidak ada lapangan sepanjang $panjang")
    }

    private fun taruh(p: Permainan, jenis: JenisUnit, x: Int, y: Int, pihak: Int = PEMAIN) =
        Warga(x + 0.5f, y + 0.5f, jenis, pihak).also { p.pihak[pihak].unit.add(it) }

    @Test fun keunggulanBerputar() {
        val u = JenisUnit.values().associateWith { Warga(0f, 0f, it) }
        val p = baru()
        fun luka(a: JenisUnit, b: JenisUnit) = p.kerusakan(u.getValue(a), u.getValue(b))
        assertTrue(luka(JenisUnit.PRAJURIT, JenisUnit.GAJAH) > luka(JenisUnit.PRAJURIT, JenisUnit.PRAJURIT))
        assertTrue(luka(JenisUnit.PENDEKAR, JenisUnit.PRAJURIT) > luka(JenisUnit.PENDEKAR, JenisUnit.PENDEKAR))
        assertTrue(luka(JenisUnit.PEMANAH, JenisUnit.PENDEKAR) > luka(JenisUnit.PEMANAH, JenisUnit.PRAJURIT))
    }

    /** Adu [a] lawan [b] yang dilepas saling berhadapan; mengembalikan yang masih hidup di tiap sisi. */
    private fun adu(a: JenisUnit, na: Int, b: JenisUnit, nb: Int): Pair<Int, Int> {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        // Di zaman tertinggi, saat semua satuan sudah bisa dilatih.
        p.pihak.forEach { it.zaman = Zaman.KEMAHARAJAAN }
        val (x, y) = lapangan(p, 14)
        val kiri = List(na) { taruh(p, a, x + 2 - it / 7, y - 3 + it % 7) }
        val kanan = List(nb) { taruh(p, b, x + 11 + it / 7, y - 3 + it % 7, MUSUH) }
        fun arahkan(dari: List<Warga>, ke: List<Warga>) {
            for (w in dari) if (w.nyawa > 0 && w.incaran == null) w.incaran = ke.filter { it.nyawa > 0 }.minByOrNull { hypot(it.x - w.x, it.y - w.y) }
        }
        var n = 0
        while (kiri.any { it.nyawa > 0 } && kanan.any { it.nyawa > 0 } && n++ < 3000) {
            arahkan(kiri, kanan)
            arahkan(kanan, kiri)
            p.perbarui(0.05f)
        }
        return kiri.count { it.nyawa > 0 } to kanan.count { it.nyawa > 0 }
    }

    @Test fun tiapSatuanPunyaPenangkal() {
        // Biaya kedua sisi setara: satu gajah kira-kira seharga tiga prajurit.
        assertEquals(0, adu(JenisUnit.PRAJURIT, 8, JenisUnit.PEMANAH, 8).second, "prajurit harus mengalahkan pemanah")
        assertEquals(0, adu(JenisUnit.PENDEKAR, 8, JenisUnit.PRAJURIT, 8).second, "pendekar harus mengalahkan prajurit")
        assertEquals(0, adu(JenisUnit.PEMANAH, 8, JenisUnit.PENDEKAR, 8).second, "pemanah harus mengalahkan pendekar")
        assertEquals(0, adu(JenisUnit.PRAJURIT, 8, JenisUnit.GAJAH, 3).second, "prajurit harus mengalahkan gajah")
        assertEquals(0, adu(JenisUnit.GAJAH, 3, JenisUnit.PENDEKAR, 8).second, "gajah harus mengalahkan pendekar")
    }

    @Test fun tiapUnitPunyaLajuDanSeranganSendiri() {
        val semua = JenisUnit.values().filter { !it.laut && it.khas == null }
        assertEquals(semua.size, semua.map { it.laju }.toSet().size, "ada laju yang sama")
        assertEquals(semua.size, semua.map { it.jeda }.toSet().size, "ada kecepatan serang yang sama")
        // Penangkal harus bisa mengejar mangsanya, atau menembaknya dari jauh.
        for (a in semua) for (b in semua) if (a.unggul(b) > 1f) {
            assertTrue(a.laju > b.laju || a.jarakJauh, "${a.nama} tidak bisa mengejar ${b.nama}")
        }
        // Yang tertulis sama dengan yang terjadi di peta.
        val jarak = semua.associateWith { j ->
            val p = baru()
            p.pihak[MUSUH].unit.clear()
            val (x, y) = lapangan(p, 12, datar = true)
            val w = taruh(p, j, x, y)
            p.pilih(w)
            assertEquals(1, p.perintahkan(x + 11.5f, y + 0.5f))
            maju(p, 5f)
            w.tempuh
        }
        for (j in semua) assertEquals(j.laju, jarak.getValue(j) / jarak.getValue(JenisUnit.WARGA), 0.03f, j.nama)
    }

    private fun assertEquals(harap: Float, nyata: Float, beda: Float, pesan: String) =
        assertTrue(kotlin.math.abs(harap - nyata) <= beda, "$pesan: harap $harap, nyata $nyata")

    @Test fun bergantiSasaranTidakMempercepatSerangan() {
        for (j in listOf(JenisUnit.PRAJURIT, JenisUnit.PENDEKAR)) {
            val p = baru()
            p.pihak[MUSUH].unit.clear()
            val (x, y) = lapangan(p, 10)
            val w = taruh(p, j, x, y)
            // Setitik, dan masing-masing tumbang sekali pukul.
            val lawan = List(12) { taruh(p, JenisUnit.WARGA, x + 1, y, MUSUH).also { it.nyawa = 1 } }
            w.incaran = lawan[0]
            var pertama = -1f
            var tumbang = 0
            repeat(100) {
                p.perbarui(0.05f)
                val n = lawan.count { it.nyawa <= 0 }
                assertTrue(n - tumbang <= 1, "satu pukulan menumbangkan ${n - tumbang} orang")
                if (n > 0 && pertama < 0f) pertama = p.waktu
                tumbang = n
                if (pertama >= 0f) assertTrue(n <= (p.waktu - pertama + 0.06f) / j.jeda + 1, "${j.nama}: $n pukulan dalam ${p.waktu - pertama} detik")
            }
            assertTrue(tumbang >= 3, "${j.nama} hanya menumbangkan $tumbang")
        }
    }

    @Test fun mundurLaluMenyerangLagiTidakMenghapusJeda() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val w = taruh(p, JenisUnit.GAJAH, x, y)
        val lawan = taruh(p, JenisUnit.GAJAH, x + 1, y, MUSUH)
        w.incaran = lawan
        val saat = ArrayList<Float>()
        var nyawa = lawan.nyawa
        repeat(200) {
            p.perbarui(0.05f)
            if (lawan.nyawa < nyawa) {
                saat.add(p.waktu)
                nyawa = lawan.nyawa
                // Batalkan dan serang lagi tepat sesudah menghantam.
                w.incaran = null
                w.menyerang = false
                w.lamaSerang = 0f
            }
            w.incaran = lawan
        }
        assertTrue(saat.size >= 3)
        assertTrue(saat.zipWithNext().all { (a, b) -> b - a >= JenisUnit.GAJAH.jeda - 0.06f }, "$saat")
    }

    @Test fun seranganTunggalHanyaMelukaiSatuDariYangBertumpuk() {
        for (j in listOf(JenisUnit.PRAJURIT, JenisUnit.PENDEKAR, JenisUnit.PEMANAH)) {
            val p = baru()
            p.pihak[MUSUH].unit.clear()
            val (x, y) = lapangan(p, 10)
            val w = taruh(p, j, x, y)
            val lawan = List(8) { taruh(p, JenisUnit.WARGA, x + 1, y, MUSUH) }
            w.incaran = lawan[3]
            var n = 0
            while (lawan.all { it.nyawa == it.nyawaPenuh } && n++ < 100) p.perbarui(0.05f)
            val terluka = lawan.filter { it.nyawa < it.nyawaPenuh }
            assertEquals(listOf(lawan[3]), terluka, "${j.nama} melukai ${terluka.size} orang")
            assertEquals(p.kerusakan(w, lawan[3]), lawan[3].nyawaPenuh - lawan[3].nyawa)
        }
    }

    @Test fun panahTidakTerbuangPadaLawanYangBertumpuk() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val regu = List(7) { taruh(p, JenisUnit.PEMANAH, x, y - 3 + it) }
        // Tiap orang tumbang oleh satu panah; semuanya setitik dan terus berjalan di tempat.
        val lawan = List(14) { taruh(p, JenisUnit.WARGA, x + 4, y, MUSUH).also { it.nyawa = 5 } }
        regu.forEach { it.incaran = lawan[0] }
        val panah = HashSet<Panah>()
        var n = 0
        while (lawan.any { it.nyawa > 0 } && n++ < 400) { p.perbarui(0.05f); panah.addAll(p.panah) }
        assertTrue(lawan.all { it.nyawa <= 0 }, "tersisa ${lawan.count { it.nyawa > 0 }}")
        assertTrue(panah.size <= 16, "${panah.size} panah untuk 14 orang")
    }

    @Test fun panahMengenaiYangBertumpukBilaSasarannyaKeburuTumbang() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val w = taruh(p, JenisUnit.PEMANAH, x, y)
        val sasaran = taruh(p, JenisUnit.WARGA, x + 4, y, MUSUH)
        val setitik = taruh(p, JenisUnit.WARGA, x + 4, y + 1, MUSUH)
        val jauh = taruh(p, JenisUnit.WARGA, x + 6, y, MUSUH)
        w.incaran = sasaran
        while (p.panah.isEmpty()) p.perbarui(0.05f)
        setitik.x = sasaran.x
        setitik.y = sasaran.y
        sasaran.nyawa = 0
        while (p.panah.isNotEmpty()) p.perbarui(0.05f)
        assertTrue(setitik.nyawa < setitik.nyawaPenuh, "panahnya hilang")
        assertEquals(jauh.nyawaPenuh, jauh.nyawa)
    }

    @Test fun hantamanGajahMelukaiSemuaYangBertumpukMenurutJaraknya() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val gajah = taruh(p, JenisUnit.GAJAH, x, y)
        val kawan = taruh(p, JenisUnit.PRAJURIT, x + 1, y)
        val sasaran = taruh(p, JenisUnit.PRAJURIT, x + 1, y, MUSUH)
        val setitik = List(5) { taruh(p, JenisUnit.PRAJURIT, x + 1, y, MUSUH) }
        val dekat = taruh(p, JenisUnit.PRAJURIT, x + 1, y + 1, MUSUH)
        val jauh = taruh(p, JenisUnit.PRAJURIT, x + 3, y, MUSUH)
        val kaki = Warga(gajah.x - 0.2f, gajah.y, JenisUnit.PRAJURIT, MUSUH).also(p::tambah)
        // Langsung satu hantaman, sebelum ada yang sempat bergeser.
        gajah.incaran = sasaran
        gajah.menyerang = true
        gajah.lamaSerang = gajah.jedaSerang - 0.01f
        p.perbarui(0.02f)
        fun luka(w: Warga) = w.nyawaPenuh - w.nyawa
        assertEquals(p.kerusakan(gajah, sasaran), luka(sasaran))
        assertEquals(1, setitik.map(::luka).toSet().size, "yang setitik harus terluka sama")
        assertTrue(luka(sasaran) > luka(setitik[0]) && luka(setitik[0]) > luka(dekat) && luka(dekat) > 0)
        assertTrue(luka(kaki) > 0, "yang di bawah kaki gajah lolos")
        assertEquals(0, luka(jauh))
        assertEquals(0, luka(kawan), "kawan ikut terluka")
        assertEquals(0f, JenisUnit.bagianInjak(JenisUnit.JARI_INJAK + 0.01f))
    }

    @Test fun gerakMenyerangMulusSampaiHantaman() {
        for (j in JenisUnit.values()) {
            val w = Warga(0f, 0f, j)
            var lama = 0f
            for (i in 0..200) {
                w.lamaSerang = j.jeda * i / 201f
                val f = w.faseSerang
                assertTrue(f in lama..1f && f - lama < 0.05f, "${j.nama} melompat dari $lama ke $f")
                lama = f
            }
            assertTrue(lama > 0.95f)
        }
    }

    @Test fun pemanahMemanahDariJauh() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val w = taruh(p, JenisUnit.PEMANAH, x, y)
        val sasaran = taruh(p, JenisUnit.WARGA, x + 4, y, MUSUH)
        p.pilih(w)
        assertEquals(1, p.serang(sasaran))
        var terlihat = false
        repeat(60) {
            p.perbarui(0.05f)
            if (p.panah.isNotEmpty()) {
                if (!terlihat) assertEquals(sasaran.nyawaPenuh, sasaran.nyawa, "terluka sebelum panahnya tiba")
                terlihat = true
            }
        }
        assertTrue(terlihat, "tidak ada anak panah")
        assertTrue(sasaran.nyawa < sasaran.nyawaPenuh)
        assertTrue(hypot(w.x - x - 0.5f, w.y - y - 0.5f) < 0.1f, "pemanah mendekat padahal sudah terjangkau")
    }

    @Test fun gajahMenginjakYangBerdekatan() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val gajah = taruh(p, JenisUnit.GAJAH, x, y)
        val depan = taruh(p, JenisUnit.PRAJURIT, x + 1, y, MUSUH)
        val samping = taruh(p, JenisUnit.PRAJURIT, x + 1, y + 1, MUSUH)
        gajah.incaran = depan
        maju(p, 2f)
        assertTrue(depan.nyawa < depan.nyawaPenuh)
        assertTrue(samping.nyawa < samping.nyawaPenuh, "yang di sebelahnya tidak terluka")
        assertTrue(samping.nyawa > depan.nyawa)
    }

    @Test fun pasukanMelawanYangDitemuiLaluMeneruskanPerjalanan() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 18)
        val w = taruh(p, JenisUnit.PRAJURIT, x, y)
        val penghadang = taruh(p, JenisUnit.WARGA, x + 9, y + 2, MUSUH)
        p.pilih(w)
        assertEquals(1, p.perintahkan(x + 17.5f, y + 0.5f))
        maju(p, 40f)
        assertTrue(penghadang.nyawa <= 0, "penghadang dilewati begitu saja")
        assertTrue(hypot(w.x - x - 17.5f, w.y - y - 0.5f) < 1.5f, "tidak meneruskan perjalanan, berhenti di ${w.x - x}")
    }

    @Test fun diperintahPergiSaatBertarungBerartiMundur() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 18)
        val w = taruh(p, JenisUnit.PENDEKAR, x + 14, y)
        val lawan = taruh(p, JenisUnit.PRAJURIT, x + 15, y, MUSUH)
        w.incaran = lawan
        maju(p, 1f)
        p.pilih(w)
        p.perintahkan(x + 0.5f, y + 0.5f)
        maju(p, 3f)
        assertEquals(null, w.incaran)
        assertTrue(w.x < x + 12, "tidak mundur, masih di ${w.x - x}")
    }

    @Test fun pulihDiDekatCandiSesudahTenang() {
        val p = baru()
        p.tambahPasukan(JenisUnit.PRAJURIT, 1)
        val w = p.warga.last()
        w.nyawa = 10
        maju(p, Permainan.DETIK_TENANG - 1f)
        assertEquals(10, w.nyawa)
        maju(p, 60f)
        assertEquals(w.nyawaPenuh, w.nyawa)
        // Jauh dari candi tidak pulih, kecuali Senapati.
        val (x, y) = lapangan(p, 5)
        val jauh = taruh(p, JenisUnit.PRAJURIT, x, y)
        val senapati = taruh(p, JenisUnit.PRAJURIT, x + 4, y).also { it.kalahkan = Pangkat.SENAPATI.perlu }
        jauh.nyawa = 10
        senapati.nyawa = 10
        maju(p, 20f)
        assertEquals(10, jauh.nyawa)
        assertTrue(senapati.nyawa > 10)
    }

    @Test fun pangkatNaikDariLawanBersenjata() {
        val p = baru()
        p.pihak[MUSUH].unit.clear()
        val (x, y) = lapangan(p, 10)
        val w = taruh(p, JenisUnit.PRAJURIT, x, y)
        val biasa = w.nyawaPenuh to w.daya
        fun kalahkan(jenis: JenisUnit) {
            val m = taruh(p, jenis, x + 1, y, MUSUH)
            m.nyawa = 1
            w.incaran = m
            maju(p, 2f)
            assertTrue(m.nyawa <= 0)
        }
        repeat(4) { kalahkan(JenisUnit.WARGA) }
        assertEquals(Pangkat.BIASA, w.pangkat)
        repeat(3) { kalahkan(JenisUnit.PEMANAH) }
        assertEquals(Pangkat.HULUBALANG, w.pangkat)
        assertTrue(w.nyawaPenuh > biasa.first && w.daya > biasa.second)
        repeat(4) { kalahkan(JenisUnit.PEMANAH) }
        assertEquals(Pangkat.SENAPATI, w.pangkat)
    }

    @Test fun satuanTerbukaMenurutZaman() {
        val p = kaya(Zaman.WANUA)
        val barak = dirikan(p, JenisBangunan.BARAK)
        assertEquals(null, p.alasanTidakBisaLatih(barak, Latihan.PRAJURIT))
        assertEquals("Perlu Zaman Kedatuan", p.alasanTidakBisaLatih(barak, Latihan.PEMANAH))
        assertEquals("Perlu Zaman Kemaharajaan", p.alasanTidakBisaLatih(barak, Latihan.GAJAH))
        p.pilihSemua()
        assertEquals("Perlu Zaman Kedatuan", p.alasanTidakBisaBangun(JenisBangunan.BENGKEL))
        assertTrue(!p.latih(barak, Latihan.PEMANAH))
        assertTrue(!p.latih(barak, Latihan.WARGA), "warga dilatih di candi")
        p.pihak[PEMAIN].zaman = Zaman.KEMAHARAJAAN
        assertTrue(p.latihan(barak).all { p.alasanTidakBisaLatih(barak, it) == null })
    }

    @Test fun antreanCampuranBerurutanDanTersimpan() {
        val p = kaya()
        val barak = dirikan(p, JenisBangunan.BARAK)
        val terisi = p.pihak[PEMAIN].terisi
        assertTrue(p.latih(barak, Latihan.PEMANAH) && p.latih(barak, Latihan.PRAJURIT) && p.latih(barak, Latihan.PENDEKAR))
        assertEquals(terisi + 3, p.pihak[PEMAIN].terisi)
        val q = baru()
        q.pulihkan(p.simpan())
        val salinan = q.bangunan.last()
        assertEquals(listOf(Latihan.PEMANAH, Latihan.PRAJURIT, Latihan.PENDEKAR), salinan.daftarLatih.toList())
        maju(q, 47f)
        assertEquals(
            listOf(JenisUnit.PEMANAH, JenisUnit.PRAJURIT, JenisUnit.PENDEKAR),
            q.warga.filter { it.prajurit }.map { it.jenis },
        )
    }

    @Test fun gajahMemakanDuaTempat() {
        val p = kaya()
        val penduduk = p.penduduknya
        p.tambahPasukan(JenisUnit.GAJAH, 1)
        assertEquals(penduduk + 2, p.penduduknya)
    }

    @Test fun titikKumpulMengirimWargaBekerjaDanPasukanBerjaga() {
        val p = kaya()
        val sumber = p.cariSumber(p.pihak[PEMAIN], Sumber.KAYU)!!
        assertTrue(p.aturKumpul(p.candi, sumber.first, sumber.second))
        val lama = p.warga.toSet()
        p.latih(p.candi)
        maju(p, 11f)
        assertEquals(Sumber.KAYU, p.warga.first { it !in lama }.tugas)

        val barak = dirikan(p, JenisBangunan.BARAK)
        val tujuan = (6..10).map { barak.x + it to barak.y }.firstOrNull { p.peta.bisaDilalui(it.first, it.second) }
            ?: (barak.x to barak.y + 5)
        assertTrue(p.aturKumpul(barak, tujuan.first, tujuan.second))
        p.latih(barak, Latihan.PRAJURIT)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.candi.kumpul, q.candi.kumpul)
        assertEquals(barak.kumpul, q.bangunan.last().kumpul)
        maju(q, 45f)
        val w = q.warga.first { it.prajurit }
        assertTrue(hypot(w.x - tujuan.first - 0.5f, w.y - tujuan.second - 0.5f) < 2f, "prajurit tidak ke titik kumpul")
        // Mengetuk bangunannya sendiri menghapus titik kumpul; laut ditolak.
        assertTrue(p.aturKumpul(barak, barak.x, barak.y))
        assertEquals(-1, barak.kumpul)
        assertTrue(!p.aturKumpul(barak, 0, 0))
    }

    @Test fun reguDisimpanDipilihDanIkutTersimpan() {
        val p = baru()
        p.tambahPasukan(JenisUnit.PEMANAH, 3)
        p.pilihYang { it.jenis == JenisUnit.PEMANAH }
        assertEquals(3, p.simpanRegu(2))
        p.pilihSemua()
        assertEquals(3, p.pilihRegu(2))
        assertTrue(p.warga.filter { it.terpilih }.all { it.jenis == JenisUnit.PEMANAH })
        p.warga.last().kalahkan = 4
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(3, q.isiRegu(2).size)
        assertEquals(Pangkat.HULUBALANG, q.warga.last().pangkat)
        assertEquals(0, q.isiRegu(1).size)
    }

    @Test fun wargaMenganggurTerdaftar() {
        val p = baru()
        assertEquals(p.warga.size, p.menganggur.size)
        val (x, y) = p.cariSumber(p.pihak[PEMAIN], Sumber.KAYU)!!
        p.pilih(p.warga[0])
        p.kumpulkan(x, y)
        assertEquals(p.warga.size - 1, p.menganggur.size)
    }

    @Test fun bengkelMenempaMemperkuatPasukanDanTersimpan() {
        val p = kaya()
        assertEquals("Perlu bengkel", p.alasanTidakBisaTempa(Ilmu.BILAH))
        dirikan(p, JenisBangunan.BENGKEL)
        val a = Warga(0f, 0f, JenisUnit.PRAJURIT)
        val b = Warga(0f, 0f, JenisUnit.PRAJURIT, MUSUH)
        val luka = p.kerusakan(a, b)
        val balas = p.kerusakan(b, a)
        val laju = p.pihak[PEMAIN].lajuKerja
        assertTrue(p.tempa(Ilmu.BILAH))
        assertTrue(!p.tempa(Ilmu.PERISAI), "dua tempaan sekaligus")
        maju(p, 15f)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(Ilmu.BILAH, q.tempa)
        maju(q, 16f)
        assertEquals(1, q.tingkatIlmu(Ilmu.BILAH))
        assertEquals(null, q.tempa)
        assertTrue(q.kerusakan(a, b) > luka)
        val r = baru()
        r.pulihkan(q.simpan())
        assertEquals(1, r.tingkatIlmu(Ilmu.BILAH))
        for (i in listOf(Ilmu.PERISAI, Ilmu.PERISAI, Ilmu.PERKAKAS)) { assertTrue(q.tempa(i), "$i"); maju(q, 41f) }
        assertEquals("Sudah tingkat tertinggi", q.alasanTidakBisaTempa(Ilmu.PERISAI))
        assertTrue(q.kerusakan(b, a) < balas)
        assertTrue(q.pihak[PEMAIN].lajuKerja > laju)
    }

    @Test fun simpananLamaTetapTerbaca() {
        // Simpanan sebelum tahap 17 mencatat unit sebagai 0/1 dan antrean sebagai banyaknya saja.
        val p = kaya(Zaman.WANUA)
        repeat(3) { p.latih(p.candi) }
        p.tambahPasukan(JenisUnit.PRAJURIT, 2)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(3, q.candi.antrean)
        assertEquals(2, q.warga.count { it.jenis == JenisUnit.PRAJURIT })
    }

    @Test fun tunggulYangDibersihkanTidakMenjadiJalan() {
        val p = kaya()
        val (x, y) = p.cariSumber(p.pihak[PEMAIN], Sumber.KAYU)!!
        val petak = y * p.peta.lebar + x
        p.peta.bersihkan(petak)
        val q = baru()
        q.pulihkan(p.simpan())
        assertTrue(!q.peta.jalanTanah[petak], "petak bersih berubah menjadi jalan")
    }

    @Test fun komputerMelatihBeragamSatuan() {
        val p = Permainan(Sumatera.buat(), cerdas = true, kesulitan = Kesulitan.SULIT)
        p.tambahPasukan(JenisUnit.PRAJURIT, 40)
        val jenis = HashSet<JenisUnit>()
        while (p.waktu < 1200f && p.hasil == null) {
            p.perbarui(0.1f)
            p.musuh.mapTo(jenis) { it.jenis }
        }
        assertTrue(JenisUnit.PEMANAH in jenis && JenisUnit.PENDEKAR in jenis, "hanya $jenis")
        assertTrue(p.bangunanMusuh.any { it.jenis == JenisBangunan.BENGKEL }, "lawan tidak membuat bengkel")
    }

    /** Banyak hantaman seorang [jenis] di zaman tertinggi sampai [gedung] roboh. */
    private fun hantaman(jenis: JenisUnit, gedung: JenisBangunan, bilah: Int = 0): Int {
        val p = kaya()
        p.pihak[MUSUH].zaman = Zaman.KEMAHARAJAAN
        p.pihak[PEMAIN].ilmu[Ilmu.BILAH.ordinal] = bilah
        val b = Bangunan(gedung, 5, 5, MUSUH).also { p.dirikan(it) }
        val w = Warga(3f, 3f, jenis).also { p.tambah(it) }
        p.perbarui(0.05f)
        assertEquals((gedung.nyawa * Zaman.KEMAHARAJAAN.kokoh).toInt(), b.nyawaPenuh)
        var n = 0
        while (!b.runtuh) { p.gempur(b, w); n++ }
        return n
    }

    @Test fun bangunanTidakRobohSekejap() {
        for (b in JenisBangunan.values()) {
            val gajah = hantaman(JenisUnit.GAJAH, b)
            val perlu = when { b == JenisBangunan.CANDI -> 80; b.dinding || b.panen > 0f -> 5; b == JenisBangunan.MENARA -> 8; else -> 11 }
            assertTrue(gajah >= perlu, "$b roboh dalam $gajah hantaman gajah")
            // Dengan tempaan terbaik pun tidak dua-tiga hantaman.
            assertTrue(hantaman(JenisUnit.GAJAH, b, Ilmu.TINGKAT_MAKS) >= 4, "$b")
            // Gajah tetap yang paling cepat merobohkan, menurut waktunya; pemanah yang paling lambat.
            val detik = JenisUnit.values().filter { it.daya > 0 && it.khas == null }.associateWith { hantaman(it, b) * it.jeda }
            val lamaGajah = detik[JenisUnit.GAJAH]!!
            for ((j, lama) in detik) if (j != JenisUnit.GAJAH) assertTrue(lama > lamaGajah * if (j.laut) 1f else 2f, "$j lebih cepat daripada gajah pada $b")
            // Cetbang jung perang jauh lebih merusak daripada panah lancaran.
            assertTrue(detik[JenisUnit.JUNG_PERANG]!! * 4 < detik[JenisUnit.LANCARAN]!!, "$b")
            assertTrue(detik.filterKeys { it != JenisUnit.WARGA && it != JenisUnit.PEMANAH && it != JenisUnit.TELIK && it != JenisUnit.JAGABAYA && it != JenisUnit.PENYUSUP }.values.all { it < detik[JenisUnit.PEMANAH]!! }, "$b")
        }
    }

    @Test fun bangunanMenguatSaatNaikZaman() {
        val p = kaya(Zaman.WANUA)
        val c = p.candi
        val penyerang = Warga(3f, 3f, JenisUnit.GAJAH, MUSUH).also { p.tambah(it) }
        assertEquals(JenisBangunan.CANDI.nyawa, c.nyawaPenuh)
        repeat(10) { p.gempur(c, penyerang) }
        val luka = c.nyawaPenuh - c.nyawa
        assertTrue(luka > 0)
        assertTrue(p.naikZaman())
        maju(p, Zaman.KEDATUAN.lama + 1f)
        assertEquals(Zaman.KEDATUAN, p.zaman)
        assertEquals((JenisBangunan.CANDI.nyawa * Zaman.KEDATUAN.kokoh).toInt(), c.nyawaPenuh)
        // Lukanya tidak sembuh karena naik zaman.
        assertTrue(c.nyawaPenuh - c.nyawa in 1..luka)
        // Bangunan baru langsung sekuat zamannya.
        assertEquals((JenisBangunan.RUMAH.nyawa * Zaman.KEDATUAN.kokoh).toInt(), dirikan(p, JenisBangunan.RUMAH).nyawaPenuh)
    }
}
