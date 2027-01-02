package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Satuan khas tiap kerajaan: pemiliknya, kemampuannya, dan keseimbangannya. */
class KhasTest {
    private val khas = JenisUnit.values().filter { it.khas != null }

    /**
     * Lapangan buatan tanpa siapa pun: tanah datar dengan hutan di utara, sungai di timur, dan laut di
     * selatan. Pihak 0 pemilik [a], pihak 1 pemilik [b], keduanya di zaman tertinggi.
     */
    private fun arena(a: JenisUnit, b: JenisUnit = JenisUnit.PRAJURIT): Permainan {
        val kode = listOf(a.khas?.kerajaan ?: "sriwijaya", b.khas?.kerajaan ?: "melayu").let { if (it[0] == it[1]) listOf(it[0], "mataram") else it }
        val medan = Array(LEBAR * TINGGI) { i ->
            when {
                i / LEBAR >= LAUT -> Medan.LAUT
                i / LEBAR in 3..9 && i % LEBAR in 20..50 -> Medan.HUTAN
                i % LEBAR in 60..63 -> Medan.SUNGAI
                else -> Medan.DATARAN
            }
        }
        val kota = listOf(6, LEBAR - 7).mapIndexed { i, x -> Kerajaan(kode[i], x + 0f, 20f) }
        val p = Permainan(
            Peta(LEBAR, TINGGI, medan, kota, kota.map { Benda("candi_${it.kode}", it.x.toInt(), it.y.toInt(), 1, 1) }),
            Susunan(kode.map { Peserta(it, Kendali.MANUSIA) }, 0, bantuOtomatis = false),
        )
        p.pihak.forEach { it.unit.clear(); it.zaman = Zaman.KEMAHARAJAAN }
        return p
    }

    private fun taruh(p: Permainan, jenis: JenisUnit, x: Int, y: Int, pihak: Int = 0) =
        Warga(x + 0.5f, y + 0.5f, jenis, pihak).also { it.tingkat = 2; it.sifat = p.pihak[pihak].kelebihan; it.nyawa = it.nyawaPenuh; p.tambah(it) }

    private fun maju(p: Permainan, detik: Float) = repeat((detik * 20).toInt()) { p.perbarui(0.05f) }
    private fun luka(w: Warga) = w.nyawaPenuh - w.nyawa

    /** Adu dua regu yang berhadapan; mengembalikan bagian nyawa yang tersisa di tiap sisi. */
    private fun adu(a: JenisUnit, na: Int, b: JenisUnit, nb: Int): Pair<Float, Float> {
        val p = arena(a, b)
        val y = if (a.laut && b.laut) LAUT + 8 else 20
        val kiri = List(na) { taruh(p, a, 28 - it / 7 * (if (a.laut) 3 else 1), y - 3 + it % 7 * (if (a.laut) 2 else 1)) }
        val kanan = List(nb) { taruh(p, b, 38 + it / 7 * (if (b.laut) 3 else 1), y - 3 + it % 7 * (if (b.laut) 2 else 1), 1) }
        fun arahkan(dari: List<Warga>, ke: List<Warga>) {
            for (w in dari) if (w.nyawa > 0 && w.incaran == null) w.incaran = ke.filter { it.nyawa > 0 }.minByOrNull { hypot(it.x - w.x, it.y - w.y) }
        }
        var n = 0
        while (kiri.any { it.nyawa > 0 } && kanan.any { it.nyawa > 0 } && n++ < 4000) {
            arahkan(kiri, kanan)
            arahkan(kanan, kiri)
            p.perbarui(0.05f)
        }
        fun sisa(l: List<Warga>) = l.sumOf { maxOf(0, it.nyawa) } / l.sumOf { it.nyawaPenuh }.toFloat()
        return sisa(kiri) to sisa(kanan)
    }

    private fun latihan(j: JenisUnit) = Latihan.values().first { it.unit == j }
    private fun harga(j: JenisUnit) = latihan(j).biaya.sumOf { (s, n) -> if (s == Sumber.EMAS) n * 2 else n }

    @Test fun setiapKerajaanPunyaTepatSatu() {
        for (k in DaftarKerajaan.semua) {
            assertEquals(1, khas.count { it.khas!!.kerajaan == k.kode }, k.nama)
            val l = Latihan.khas(k.kode)!!
            assertEquals(JenisUnit.khas(k.kode), l.unit)
            assertEquals(Zaman.KEDATUAN, l.zaman)
            assertEquals(latihan(l.unit.golongan).tempat, l.tempat)
        }
        assertEquals(DaftarKerajaan.semua.size, khas.size)
        assertEquals(khas.size, khas.map { it.nama }.toSet().size)
    }

    /** Dari barak, candi, dermaga, dan istana, di kerajaan mana pun dan zaman mana pun. */
    @Test fun semuaUnitBaruDarahnyaPenuh() {
        for (z in Zaman.values()) {
            val p = Permainan(Nusantara.buat(), Susunan(Nusantara.KERAJAAN.map { Peserta(it.kode, Kendali.PENJAGA) }, 0))
            val terlatih = HashSet<JenisUnit>()
            for (s in p.pihak) {
                s.zaman = z
                s.unit.clear()
                for (tempat in listOf(JenisBangunan.CANDI, JenisBangunan.BARAK, JenisBangunan.DERMAGA, JenisBangunan.BALAI_SANDI)) {
                    val b = when (tempat) {
                        JenisBangunan.CANDI -> s.candi
                        JenisBangunan.DERMAGA -> p.letakDermaga(s.nomor)!!.let { (x, y) -> Bangunan(tempat, x, y, s.nomor).also { p.dirikan(it) } }
                        else -> Bangunan(tempat, s.candi.x + if (tempat == JenisBangunan.BARAK) 8 else -8, s.candi.y, s.nomor).also { p.dirikan(it) }
                    }
                    b.daftarLatih.addAll(p.latihan(b).filter { it.zaman <= z })
                }
            }
            val sudah = HashSet<Int>()
            var n = 0
            while (p.pihak.any { s -> s.gedung.any { it.antrean > 0 } } && n++ < 4000) {
                p.perbarui(0.1f)
                for (s in p.pihak) for (w in s.unit) if (sudah.add(w.id)) {
                    assertEquals(w.nyawaPenuh, w.nyawa, "${w.jenis} ${s.kerajaan.kode} di zaman ${z.nama}")
                    assertEquals(z.ordinal, w.tingkat)
                    terlatih += w.jenis
                }
            }
            assertEquals(Latihan.values().filter { it.zaman <= z }.map { it.unit }.toSet(), terlatih, "belum terlatih semua di zaman ${z.nama}")
            for (s in p.pihak) p.dirikan(Bangunan(JenisBangunan.ISTANA, s.candi.x, s.candi.y + 8, s.nomor))
            p.lengkapiPegawai()
            for (s in p.pihak) for (w in s.unit) if (sudah.add(w.id)) assertEquals(w.nyawaPenuh, w.nyawa, "pegawai ${s.kerajaan.kode} di zaman ${z.nama}")
        }
    }

    @Test fun hanyaPemiliknyaYangBisaMelatih() {
        for (j in khas) {
            val p = arena(j)
            val b = if (j.laut) Bangunan(JenisBangunan.DERMAGA, 6, LAUT + 1, 0) else Bangunan(JenisBangunan.BARAK, 12, 20, 0)
            p.dirikan(b)
            p.pihak[0].stok.fill(5000)
            assertEquals(latihan(j), p.latihan(b).last(), j.nama)
            assertEquals(null, p.alasanTidakBisaLatih(b, latihan(j)), j.nama)
            for (lain in khas) if (lain != j) assertTrue(!p.latih(b, latihan(lain)), "${j.khas!!.kerajaan} melatih ${lain.nama}")
            assertTrue(p.latih(b, latihan(j)))
            maju(p, latihan(j).lama + 1f)
            assertEquals(listOf(j), p.warga.filter { it.prajurit }.map { it.jenis })
        }
    }

    /** Lebih mahal daripada golongannya, tetapi tidak jauh, dan lebih baik satu lawan satu. */
    @Test fun setaraDenganHarganya() {
        for (j in khas) if (j != JenisUnit.PENDOBRAK) {
            val g = j.golongan
            val mahal = harga(j).toFloat() / harga(g)
            assertTrue(mahal in 1.1f..1.55f, "${j.nama} $mahal kali harga ${g.nama}")
            // Dari kedua sisi, sebab letak awalnya sedikit berpengaruh.
            val (kita, mereka) = adu(j, 8, g, 8).let { (a, b) -> adu(g, 8, j, 8).let { (c, d) -> a + d to b + c } }
            assertTrue(kita > mereka, "${j.nama} kalah dari ${g.nama} biasa: $kita lawan $mereka")
        }
    }

    /** Penangkal golongannya tetap menang dengan biaya yang sama. */
    @Test fun penangkalnyaSamaDenganGolongannya() {
        // Kemampuan keduanya justru menutup kelemahan golongannya terhadap pemanah.
        val kecuali = setOf(JenisUnit.TUBARANI, JenisUnit.PENUNGGANG_JARA, JenisUnit.PENDOBRAK)
        for (j in khas) if (!j.laut && j !in kecuali) {
            val lawan = when (j.golongan) { JenisUnit.PRAJURIT -> JenisUnit.PENDEKAR; JenisUnit.PENDEKAR -> JenisUnit.PEMANAH; else -> JenisUnit.PRAJURIT }
            val (kita, mereka) = adu(j, 1300 / harga(j), lawan, 1300 / harga(lawan))
            assertTrue(mereka > kita, "${j.nama} tidak punya penangkal: $kita lawan ${lawan.nama} $mereka")
        }
        // Tubarani dibuat untuk menembus hujan panah.
        val (kita, mereka) = adu(JenisUnit.TUBARANI, 9, JenisUnit.PEMANAH, 11)
        assertTrue(kita > mereka)
    }

    /** Kerusakan [a] terhadap [b] sesudah [siapkan]. */
    private fun kerusakan(a: JenisUnit, b: JenisUnit, siapkan: (Permainan, Warga, Warga) -> Unit = { _, _, _ -> }): Int {
        val p = arena(a, b)
        val x = taruh(p, a, 38, 20)
        val y = taruh(p, b, 39, 20, 1)
        siapkan(p, x, y)
        p.perbarui(0.001f)
        return p.kerusakan(x, y)
    }

    private fun kira(harap: Float, nyata: Int, pesan: String) = assertTrue(kotlin.math.abs(harap - nyata) <= 1f, "$pesan: harap $harap, nyata $nyata")

    @Test fun kemampuanMenyerang() {
        val kujang = kerusakan(JenisUnit.PRAJURIT_KUJANG, JenisUnit.PRAJURIT) { _, _, y -> y.nyawa-- }
        kira(kujang * 2f, kerusakan(JenisUnit.PRAJURIT_KUJANG, JenisUnit.PRAJURIT), "lawan yang belum terluka")
        val kasuari = kerusakan(JenisUnit.PEMBURU_KASUARI, JenisUnit.PRAJURIT)
        kira(kasuari * 1.6f, kerusakan(JenisUnit.PEMBURU_KASUARI, JenisUnit.PRAJURIT) { _, _, y -> y.nyawa = y.nyawaPenuh / 2 }, "lawan yang terluka parah")
        val bali = kerusakan(JenisUnit.DULANG_MANGAP, JenisUnit.PRAJURIT)
        kira(bali * 1.5f, kerusakan(JenisUnit.DULANG_MANGAP, JenisUnit.PRAJURIT) { _, x, _ -> x.nyawa = 1 }, "nyawanya hampir habis")
        // Lembing puhawang menembus lambung, anak panah biasa tidak.
        assertEquals(1f, JenisUnit.PUHAWANG.unggul(JenisUnit.JUNG))
        assertEquals(0.6f, JenisUnit.PENYUMPIT.unggul(JenisUnit.JUNG))
        assertTrue(JenisUnit.PENDOBRAK.unggul(JenisUnit.PRAJURIT) < 0.5f)
    }

    @Test fun kemampuanBertahan() {
        val biasa = kerusakan(JenisUnit.PRAJURIT, JenisUnit.PENGAWAL_BATANGHARI)
        kira(biasa * 0.65f, kerusakan(JenisUnit.PRAJURIT, JenisUnit.PENGAWAL_BATANGHARI) { p, _, _ -> p.dirikan(Bangunan(JenisBangunan.RUMAH, 42, 20, 1)) }, "dekat bangunan sendiri")
        val datar = kerusakan(JenisUnit.PRAJURIT, JenisUnit.PEMBURU_ALIFURU)
        kira(datar * 0.6f, kerusakan(JenisUnit.PRAJURIT, JenisUnit.PEMBURU_ALIFURU) { _, _, y -> y.y = 6.5f }, "di dalam hutan")
        // Anak panah 45% lebih ringan, pedang tidak.
        val p = arena(JenisUnit.PEMANAH, JenisUnit.TUBARANI)
        kira(taruh(p, JenisUnit.PEMANAH, 38, 20).daya * 1.75f * 0.55f, p.kerusakan(p.warga.last(), taruh(p, JenisUnit.TUBARANI, 39, 20, 1)), "baju rantai")
        // Pukulan ketiga ditangkis; hantaman gajah tidak.
        val q = arena(JenisUnit.PRAJURIT, JenisUnit.PEPADU)
        val a = taruh(q, JenisUnit.PRAJURIT, 38, 20)
        val gajah = taruh(q, JenisUnit.GAJAH, 38, 22)
        val b = taruh(q, JenisUnit.PEPADU, 39, 20, 1)
        val kena = List(9) { b.nyawa = b.nyawaPenuh; q.lukaiUntukUji(b, a); luka(b) > 0 }
        assertEquals(List(9) { it % 3 != 2 }, kena)
        repeat(3) { b.nyawa = b.nyawaPenuh; q.lukaiUntukUji(b, gajah); assertTrue(luka(b) > 0) }
    }

    @Test fun pengaruhPadaYangDiDekatnyaTidakBertumpuk() {
        fun dekat(jenis: JenisUnit, pihak: Int, banyak: Int, jauh: Int = 0): Int {
            val a = if (pihak == 0) jenis else JenisUnit.GAJAH
            val b = if (pihak == 1) jenis else JenisUnit.GAJAH
            val p = arena(a, b)
            val x = taruh(p, JenisUnit.GAJAH, 38, 20)
            val y = taruh(p, JenisUnit.PENDEKAR, 39, 20, 1)
            repeat(banyak) { taruh(p, jenis, 37 + it, 22 + jauh, pihak) }
            p.perbarui(0.001f)
            return p.kerusakan(x, y)
        }
        for ((jenis, pihak, kali) in listOf(Triple(JenisUnit.PANRE_BESSI, 0, 1.12f), Triple(JenisUnit.MEO, 1, 0.85f), Triple(JenisUnit.BHAYANGKARA, 1, 0.85f))) {
            val tanpa = dekat(jenis, pihak, 0)
            kira(tanpa * kali, dekat(jenis, pihak, 1), jenis.nama)
            assertEquals(dekat(jenis, pihak, 1), dekat(jenis, pihak, 3), "${jenis.nama} bertumpuk")
            assertEquals(tanpa, dekat(jenis, pihak, 1, jauh = 4), "${jenis.nama} terlalu jauh")
        }
    }

    @Test fun ayunanGadaMengenaiYangDiSebelahnya() {
        val p = arena(JenisUnit.PENGGADA)
        val w = taruh(p, JenisUnit.PENGGADA, 38, 20)
        val sasaran = taruh(p, JenisUnit.PRAJURIT, 39, 20, 1)
        val sebelah = taruh(p, JenisUnit.PRAJURIT, 39, 21, 1)
        val jauh = taruh(p, JenisUnit.PRAJURIT, 39, 23, 1)
        w.incaran = sasaran
        w.menyerang = true
        w.lamaSerang = w.jedaSerang - 0.01f
        p.perbarui(0.02f)
        assertTrue(luka(sasaran) > luka(sebelah) && luka(sebelah) > 0)
        assertEquals(0, luka(jauh))
    }

    @Test fun terjanganPenunggangJaraSesudahBerlari() {
        fun pertama(jarak: Int): Int {
            val p = arena(JenisUnit.PENUNGGANG_JARA)
            val w = taruh(p, JenisUnit.PENUNGGANG_JARA, 38 - jarak, 20)
            val u = taruh(p, JenisUnit.WARGA, 39, 20, 1).also { it.nyawa = 500 }
            w.incaran = u
            var n = 0
            while (u.nyawa == 500 && n++ < 400) p.perbarui(0.05f)
            val hasil = 500 - u.nyawa
            // Serangan sesudahnya biasa lagi.
            u.nyawa = 500
            n = 0
            while (u.nyawa == 500 && n++ < 400) p.perbarui(0.05f)
            if (jarak > 4) assertTrue(hasil in (500 - u.nyawa) * 2 - 1..(500 - u.nyawa) * 2 + 1)
            return hasil
        }
        assertTrue(pertama(8) > pertama(0) * 1.8f)
    }

    @Test fun kapitaMakinCepatLaluTenangLagi() {
        val p = arena(JenisUnit.KAPITA)
        val w = taruh(p, JenisUnit.KAPITA, 38, 20)
        val u = taruh(p, JenisUnit.WARGA, 39, 20, 1).also { it.nyawa = 100000 }
        w.incaran = u
        maju(p, 8f)
        assertEquals(JenisUnit.KAPITA.jeda / 1.5f, w.jedaSerang)
        u.nyawa = 0
        maju(p, Khas.LAMA_GIAT + 0.5f)
        assertEquals(JenisUnit.KAPITA.jeda, w.jedaSerang)
    }

    @Test fun kemenanganMemberiEmasAtauNyawa() {
        val p = arena(JenisUnit.PENGAWAL_BANDAR)
        val w = taruh(p, JenisUnit.PENGAWAL_BANDAR, 38, 20)
        val emas = p.pihak[0].stok[Sumber.EMAS.ordinal]
        p.lukaiUntukUji(taruh(p, JenisUnit.WARGA, 39, 20, 1).also { it.nyawa = 1 }, w)
        assertEquals(emas, p.pihak[0].stok[Sumber.EMAS.ordinal], "warga bukan lawan bersenjata")
        p.lukaiUntukUji(taruh(p, JenisUnit.PRAJURIT, 39, 20, 1).also { it.nyawa = 1 }, w)
        assertEquals(emas + 12, p.pihak[0].stok[Sumber.EMAS.ordinal])
        val q = arena(JenisUnit.PRAJURIT_MANDAU)
        val m = taruh(q, JenisUnit.PRAJURIT_MANDAU, 38, 20).also { it.nyawa = 10 }
        q.lukaiUntukUji(taruh(q, JenisUnit.PRAJURIT, 39, 20, 1).also { it.nyawa = 1 }, m)
        kira(10 + m.nyawaPenuh / 4f, m.nyawa, "pulih")
    }

    @Test fun racunTerusMelukaiDanTidakMenumpuk() {
        val p = arena(JenisUnit.PENYUMPIT)
        val w = taruh(p, JenisUnit.PENYUMPIT, 34, 20)
        val u = taruh(p, JenisUnit.PRAJURIT, 39, 20, 1)
        val langsung = p.kerusakan(w, u)
        repeat(3) { p.lukaiUntukUji(u, w) }
        assertEquals(langsung * 3, luka(u))
        w.incaran = null
        w.x = 20.5f
        u.incaran = null
        maju(p, Khas.LAMA_RACUN + 1f)
        assertEquals(langsung * 3 + (Khas.LAMA_RACUN * (JenisUnit.PENYUMPIT.khas!!.racun + 1)).toInt(), luka(u))
        assertEquals(0f, u.racun)
        // Yang gugur karena racun terhitung kemenangan penyumpitnya.
        val v = taruh(p, JenisUnit.PRAJURIT, 39, 22, 1)
        p.lukaiUntukUji(v, w)
        v.nyawa = 1
        maju(p, 1.5f)
        assertTrue(v.nyawa <= 0)
        assertEquals(1, w.kalahkan)
    }

    @Test fun talinyaMenahanKapal() {
        fun jarak(kena: Boolean): Float {
            val p = arena(JenisUnit.PELEDANG)
            val w = taruh(p, JenisUnit.PELEDANG, 30, LAUT + 8)
            val u = taruh(p, JenisUnit.JUNG, 33, LAUT + 8, 1)
            if (kena) p.lukaiUntukUji(u, w)
            w.nyawa = 0
            p.berangkatkan(listOf(u), 60, LAUT + 8)
            maju(p, 2f)
            return u.tempuh
        }
        assertTrue(jarak(true) in jarak(false) * 0.45f..jarak(false) * 0.55f)
    }

    @Test fun puhawangMenyeberangSungaiSecepatBerjalan() {
        fun lama(j: JenisUnit): Float {
            val p = arena(j)
            val w = taruh(p, j, 58, 20)
            p.berangkatkan(listOf(w), 66, 20)
            while (w.berjalan && p.waktu < 60f) p.perbarui(0.05f)
            return p.waktu * j.laju
        }
        // Pemanah Sriwijaya pun sudah pandai berenang, tetapi masih lebih lambat.
        assertTrue(lama(JenisUnit.PEMANAH) > lama(JenisUnit.PUHAWANG) * 1.07f)
    }

    @Test fun pemburuAlifuruPulihDiHutan() {
        val p = arena(JenisUnit.PEMBURU_ALIFURU)
        val hutan = taruh(p, JenisUnit.PEMBURU_ALIFURU, 40, 6).also { it.nyawa = 10 }
        val datar = taruh(p, JenisUnit.PEMBURU_ALIFURU, 40, 16).also { it.nyawa = 10 }
        maju(p, Permainan.DETIK_TENANG + 10f)
        assertTrue(hutan.nyawa > 10)
        assertEquals(10, datar.nyawa)
    }

    @Test fun koraKoraMengangkutDanBertempur() {
        val p = arena(JenisUnit.KORA_KORA)
        val k = taruh(p, JenisUnit.KORA_KORA, 30, LAUT + 1)
        val regu = List(8) { taruh(p, JenisUnit.PRAJURIT, 27 + it, LAUT - 3) }
        assertEquals(6, p.pelayaran.naik(regu, k))
        maju(p, 25f)
        assertEquals(6, k.penumpang.size)
        // Selagi berisi tetap memanah kapal lawan.
        val lawan = taruh(p, JenisUnit.JUNG, 34, LAUT + 4, 1)
        p.suruhSerang(listOf(k), lawan, null)
        maju(p, 6f)
        assertTrue(luka(lawan) > 0)
        assertEquals(6, k.penumpang.size)
        lawan.nyawa = 0
        p.berangkatkan(listOf(k), 55, LAUT - 4)
        maju(p, 40f)
        assertEquals(0, k.penumpang.size)
        assertTrue(regu.count { it.diKapal == null && it.x > 45f } == 6)
    }

    /** Alat pendobrak merobohkan bangunan mulai Kedatuan, tetapi gajah perang tetap yang tercepat. */
    @Test fun pendobrakHampirSekuatGajah() {
        fun detik(j: JenisUnit): Float {
            val p = arena(JenisUnit.PENDOBRAK)
            val b = Bangunan(JenisBangunan.BARAK, 40, 20, 1).also { p.dirikan(it) }
            val w = taruh(p, j, 38, 20)
            p.perbarui(0.05f)
            var n = 0
            while (!b.runtuh) { p.gempur(b, w); n++ }
            return n * j.jeda
        }
        val gajah = detik(JenisUnit.GAJAH)
        assertTrue(detik(JenisUnit.PENDOBRAK) in gajah * 1.15f..gajah * 1.7f, "${detik(JenisUnit.PENDOBRAK)} lawan $gajah")
        for (j in khas) if (!j.laut && j != JenisUnit.PENDOBRAK) assertTrue(detik(j) > gajah * 1.9f, "${j.nama} ${detik(j)} lawan $gajah")
    }

    @Test fun komputerMelatihSatuanKhasnya() {
        val p = Permainan(Nusantara.buat(), Susunan(DaftarKerajaan.semua.map { Peserta(it.kode, Kendali.KOMPUTER, Kesulitan.SULIT) }, -1))
        for (s in p.pihak) s.zaman = Zaman.KEDATUAN
        val belum = p.pihak.toMutableList()
        while (belum.isNotEmpty() && p.waktu < 900f) {
            // Yang diuji pilihannya, bukan nasibnya dalam perang: bahannya selalu cukup.
            for (s in belum) for (i in s.stok.indices) s.stok[i] = maxOf(s.stok[i], 1500)
            p.perbarui(0.1f)
            belum.removeAll { s -> s.unit.any { it.jenis == s.satuanKhas } }
        }
        assertTrue(belum.isEmpty(), belum.joinToString { it.kerajaan.nama })
    }

    @Test fun pengaruhnyaIkutTersimpan() {
        val p = arena(JenisUnit.PENYUMPIT, JenisUnit.KAPITA)
        val w = taruh(p, JenisUnit.PENYUMPIT, 34, 20)
        val u = taruh(p, JenisUnit.KAPITA, 38, 20, 1)
        u.incaran = w
        w.incaran = u
        maju(p, 6f)
        assertTrue(u.racun > 0f || u.tabuh > 0)
        val q = arena(JenisUnit.PENYUMPIT, JenisUnit.KAPITA)
        assertTrue(q.pulihkan(p.simpan()))
        repeat(400) { p.perbarui(0.05f); q.perbarui(0.05f) }
        assertEquals(p.cap(), q.cap())
    }

    /** Angka di keterangan pemain sama dengan yang dihitung. */
    @Test fun keteranganSesuaiKode() {
        fun ada(j: JenisUnit, vararg angka: String) { for (a in angka) assertTrue(a in j.khas!!.teks, "${j.nama}: $a tidak ada di \"${j.khas!!.teks}\"") }
        fun persen(n: Float) = "${kotlin.math.abs((n - 1f) * 100).let { Math.round(it) }}%"
        ada(JenisUnit.PENGAWAL_BANDAR, "${JenisUnit.PENGAWAL_BANDAR.khas!!.upeti} emas")
        ada(JenisUnit.PENGAWAL_BATANGHARI, persen(JenisUnit.PENGAWAL_BATANGHARI.khas!!.tahanKota))
        ada(JenisUnit.BHAYANGKARA, persen(JenisUnit.BHAYANGKARA.khas!!.lindungi))
        ada(JenisUnit.DULANG_MANGAP, persen(1f + JenisUnit.DULANG_MANGAP.khas!!.amuk))
        ada(JenisUnit.PENUNGGANG_JARA, "${Khas.JARAK_TERJANG.toInt()} petak")
        ada(JenisUnit.MEO, persen(JenisUnit.MEO.khas!!.gentar))
        ada(JenisUnit.PENYUMPIT, "${Khas.LAMA_RACUN.toInt()} detik")
        ada(JenisUnit.TUBARANI, persen(JenisUnit.TUBARANI.khas!!.tahanPanah))
        ada(JenisUnit.PANRE_BESSI, persen(JenisUnit.PANRE_BESSI.khas!!.semangat))
        ada(JenisUnit.KORA_KORA, "${JenisUnit.KORA_KORA.muat} orang")
        ada(JenisUnit.KAPITA, persen(1f + JenisUnit.KAPITA.khas!!.giat))
        ada(JenisUnit.PEMBURU_ALIFURU, persen(JenisUnit.PEMBURU_ALIFURU.khas!!.tahanHutan))
        ada(JenisUnit.PEMBURU_KASUARI, persen(JenisUnit.PEMBURU_KASUARI.khas!!.sekarat))
        for (j in khas) assertTrue(j.khas!!.teks.length <= 90 && j.khas!!.asal.length <= 130, j.nama)
    }
}

private const val LEBAR = 80
private const val TINGGI = 56
private const val LAUT = 34
