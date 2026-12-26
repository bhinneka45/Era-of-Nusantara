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

    /** Petak terbuka memanjang ke timur, jauh dari kedua candi. */
    private fun lapangan(p: Permainan, panjang: Int): Pair<Int, Int> {
        for (y in 10 until p.peta.tinggi - 10) for (x in 10 until p.peta.lebar - panjang - 10) {
            if (p.pihak.any { hypot((it.candi.x - x).toFloat(), (it.candi.y - y).toFloat()) < 25f }) continue
            if ((0..panjang).all { dx -> (-3..3).all { p.peta.bisaDilalui(x + dx, y + it) } }) return x to y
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
        assertTrue(Latihan.values().filter { it.tempat == JenisBangunan.BARAK }.all { p.alasanTidakBisaLatih(barak, it) == null })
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
        p.peta.aturWaktuTunas(petak, -1f)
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
}
