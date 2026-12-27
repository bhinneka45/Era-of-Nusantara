package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Tukang dan pegawai istana, percakapan, obor, jalur ramai, sumur, dan kabar warga yang menganggur. */
class KeseharianTest {
    private fun kota(bantu: Boolean = false) = Permainan(
        Nusantara.buat(),
        Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 0, bantuOtomatis = bantu),
    )

    private fun Permainan.jalan(detik: Float, tiap: () -> Boolean = { false }): Boolean {
        val akhir = waktu + detik
        while (waktu < akhir) { perbarui(0.05f); if (tiap()) return true }
        return false
    }

    private fun jadikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.bangunGratis = true
        p.sumberTakTerbatas = true
        p.pilihSemua()
        for (r in 4..18) for (dy in -r..r) for (dx in -r..r) if (maxOf(abs(dx), abs(dy)) == r) {
            p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)?.let { it.kemajuan = jenis.lamaBangun; p.batalPilih(); return it }
        }
        error("tidak ada tempat")
    }

    private fun berIstana() = kota().also { jadikan(it, JenisBangunan.ISTANA); it.lengkapiPegawai() }

    private fun ulang(p: Permainan) = kota().also { assertTrue(it.pulihkan(p.simpan())); assertEquals(p.cap(), it.cap()) }

    // ---------- tukang dan pegawai ----------

    @Test fun tukangMenyapuAlunAlunSaatSenggang() {
        val p = berIstana()
        p.selesaikanJalan()
        val ada = p.jalan(Permainan.DETIK_SIANG - 30f) {
            p.warga.any { it.tukang && it.menyapu && !it.menguras && p.peta.diAlun(it.x.toInt(), it.y.toInt()) }
        }
        assertTrue(ada, "tukang tidak pernah menyapu")
        ulang(p)
    }

    @Test fun tukangMengurasSumurKotor() {
        val p = berIstana()
        assertTrue(p.jalan(150f) { p.sumur.any { it.pihak == 0 } }, "tidak ada sumur")
        val u = p.sumur.first { it.pihak == 0 }
        u.lamaKotor = Sumur.DETIK_KOTOR
        assertTrue(u.kotor)
        assertTrue(p.jalan(300f) { p.warga.any { it.menguras } }, "tidak dikuras")
        val q = ulang(p)
        for (k in listOf(p, q)) k.jalan(300f) { !k.sumur.first { it.pihak == 0 }.kotor }
        assertTrue(!u.kotor && !q.sumur.first { it.pihak == 0 }.kotor)
        assertEquals(p.cap(), q.cap())
    }

    @Test fun tukangMemungutPuingTanpaDisuruh() {
        val p = berIstana()
        val b = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        assertTrue(p.bongkar(b))
        assertTrue(p.jalan(170f) { b.puingBersih }, "puing tidak dipungut")
    }

    @Test fun pegawaiIkutMenghalauTernakPulang() {
        val p = berIstana()
        val b = jadikan(p, JenisBangunan.KANDANG_DOMBA)
        p.jalan(30f)
        assertTrue(b.kawanan != null)
        // Tidak ada penggarap: hanya pegawai dan tukang yang bisa menghalaunya sebelum malam.
        for (w in p.warga) if (!w.pegawai) { w.ladang = null; w.proyek = null; w.tugas = null }
        p.jalan(Permainan.DETIK_SIANG - p.waktu + 20f)
        assertTrue(b.kawanan!!.ekor.none { it.diLuar }, "ternak bermalam di luar")
    }

    @Test fun oborBaruMenyalaTepatSebelumMalam() {
        val p = berIstana()
        val terang = p.jalan(Permainan.DETIK_SIANG - Permainan.DETIK_OBOR - 0.5f) { p.obor.any { it.nyala } }
        assertTrue(!terang, "obor menyala pada ${p.waktu}")
        p.jalan(Permainan.DETIK_OBOR + 25f)
        assertTrue(p.obor.any { it.nyala && it.pihak == 0 })
    }

    // ---------- percakapan ----------

    @Test fun pendudukDanWargaMengobrolLaluTidur() {
        val p = kota()
        var penduduk = false
        var warga = false
        var isyarat = false
        p.jalan(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f) {
            penduduk = penduduk || p.insan.any { it.kegiatan == Kegiatan.NGOBROL }
            warga = warga || p.warga.any { it.mengobrol }
            isyarat = isyarat || p.insan.any { it.berisyarat }
            false
        }
        assertTrue(penduduk && isyarat, "penduduk tidak mengobrol")
        assertTrue(warga, "warga tidak mengobrol sepulang kerja")
        assertTrue(p.warga.all { it.tidur }, "obrolan harus berakhir dengan tidur")
    }

    @Test fun separuhAnakPerempuanDanTetapSamaSesudahDimuat() {
        val p = kota()
        p.perbarui(0.05f)
        val anak = p.insan.filter { it.jenis == Jiwa.ANAK && it.pihak == 0 }
        assertTrue(anak.size >= 2)
        assertTrue(kotlin.math.abs(anak.count { it.putri } * 2 - anak.size) <= 1, "${anak.count { it.putri }} dari ${anak.size}")
        assertTrue(p.insan.none { it.putri && it.jenis != Jiwa.ANAK })
        val q = kota().also { assertTrue(it.pulihkan(p.simpan())) }
        assertEquals(p.insan.map { it.putri }, q.insan.map { it.putri })
    }

    @Test fun menyapuHanyaDiHalamanAtauTanahKosong() {
        val p = kota()
        var menyapu = 0
        var sebelum = emptySet<Insan>()
        p.jalan(Permainan.DETIK_SIANG) {
            val kini = p.insan.filter { it.kegiatan == Kegiatan.MENYAPU }.toSet()
            for (i in kini - sebelum) {
                val x = i.x.toInt()
                val y = i.y.toInt()
                menyapu++
                assertTrue(!p.peta.diAlun(x, y) && !p.peta.adaBangunan(x, y) && y * p.peta.lebar + x !in p.jalanTanah, "menyapu di $x,$y")
            }
            sebelum = kini
            false
        }
        assertTrue(menyapu > 0, "tidak ada yang menyapu")
    }

    // ---------- jalur ramai dan sumur ----------

    @Test fun petakRamaiDijadikanJalanDanTersimpan() {
        val p = berIstana()
        p.jalan(0.1f)
        val w = p.peta.lebar
        var t = -1
        for (r in 7..14) for (dy in -r..r) for (dx in -r..r) if (t < 0 && maxOf(abs(dx), abs(dy)) == r) {
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            if (p.peta.medan(x, y) != Medan.DATARAN || !p.peta.bisaDilalui(x, y) || p.peta.sumberDi(x, y) != null || p.peta.diAlun(x, y)) continue
            repeat(20) { p.kota.injak(0, y * w + x) }
            repeat(p.pihak.size) { p.kota.telaahJejak(p.pihak, 7f) }
            if (y * w + x in p.kota.ramaiMilik(p.pihak[0])) t = y * w + x
        }
        assertTrue(t >= 0, "tidak ada jalur ramai")
        assertTrue(p.kota.calonJalan(t))
        p.selesaikanJalan()
        assertTrue(t in p.jalanTanah)
        val q = ulang(p)
        p.jalan(20f); q.jalan(20f)
        assertEquals(p.cap(), q.cap())
        assertTrue(t in q.jalanTanah, "dibongkar sesudah dimuat")
    }

    @Test fun sungaiYangSeringDirenangiDiberiJembatan() {
        val p = Permainan(Sumatera.buat(), Susunan(listOf(Peserta("sriwijaya", Kendali.MANUSIA), Peserta("melayu", Kendali.PENJAGA)), 0, bantuOtomatis = false))
        jadikan(p, JenisBangunan.ISTANA)
        p.lengkapiPegawai()
        p.jalan(0.1f)
        val w = p.peta.lebar
        fun sungai(t: Int) = p.peta.medan(t % w, t / w) == Medan.SUNGAI
        var t = -1
        for (r in 5..40) for (dy in -r..r) for (dx in -r..r) {
            if (t >= 0 || maxOf(abs(dx), abs(dy)) != r) continue
            val i = (p.candi.y + dy) * w + p.candi.x + dx
            if (!sungai(i) || p.kota.calonJalan(i)) continue
            // Berpencar: tidak satu petak pun yang cukup ramai sendirian.
            for (e in listOf(i, i + 1, i - 1, i + w, i - w)) if (sungai(e)) repeat(4) { p.kota.injak(0, e) }
            repeat(p.pihak.size) { p.kota.telaahJejak(p.pihak, 7f) }
            if (p.kota.ramaiMilik(p.pihak[0]).any(::sungai)) t = i
        }
        assertTrue(t >= 0, "tidak ada jembatan")
        val ramai = p.kota.ramaiMilik(p.pihak[0]).toList()
        p.selesaikanJalan()
        assertTrue(ramai.any(::sungai) && ramai.any { !sungai(it) } && ramai.all { it in p.jalanTanah }, "jembatan dan tepinya jadi")
    }

    @Test fun jalanRamaiYangLamaSepiDibongkarLagi() {
        val p = berIstana()
        p.jalan(0.1f)
        val w = p.peta.lebar
        var t = -1
        for (r in 7..14) for (dy in -r..r) for (dx in -r..r) if (t < 0 && maxOf(abs(dx), abs(dy)) == r) {
            val i = (p.candi.y + dy) * w + p.candi.x + dx
            if (p.peta.medan(i % w, i / w) != Medan.DATARAN || p.kota.calonJalan(i) || !p.peta.bisaDilalui(i % w, i / w)) continue
            repeat(20) { p.kota.injak(0, i) }
            repeat(p.pihak.size) { p.kota.telaahJejak(p.pihak, 7f) }
            if (i in p.kota.ramaiMilik(p.pihak[0])) t = i
        }
        assertTrue(t >= 0)
        p.selesaikanJalan()
        // Selama masih dilewati, jalannya tetap.
        repeat(20) { repeat(3) { p.kota.injak(0, t) }; p.kota.telaahJejak(p.pihak, 90f) }
        assertTrue(t in p.kota.ramaiMilik(p.pihak[0]), "dibongkar padahal masih dilewati")
        val sebelum = p.kota.ramaiMilik(p.pihak[0]).size
        repeat(12) { p.kota.telaahJejak(p.pihak, 90f) }
        assertTrue(p.kota.ramaiMilik(p.pihak[0]).size < sebelum, "tidak dipendekkan")
        assertTrue(t !in p.kota.ramaiMilik(p.pihak[0]), "ujungnya masih direncanakan")
        p.selesaikanJalan()
        assertTrue(t !in p.jalanTanah, "tidak dibongkar")
        ulang(p)
    }

    @Test fun petakJarangDilewatiTidakDijadikanJalan() {
        val p = berIstana()
        p.jalan(0.1f)
        p.kota.injak(0, (p.candi.y + 8) * p.peta.lebar + p.candi.x + 8)
        repeat(4) { p.kota.telaahJejak(p.pihak, 7f) }
        assertTrue(p.kota.ramaiMilik(p.pihak[0]).isEmpty())
    }

    @Test fun jalurTidakMenembusSumur() {
        val peta = Sumatera.buat()
        val p = (0 until peta.lebar * peta.tinggi).first { i ->
            (-1..1).all { dy -> (-1..3).all { dx ->
                val x = i % peta.lebar + dx
                val y = i / peta.lebar + dy
                peta.bisaDilalui(x, y) && peta.medan(x, y) == Medan.DATARAN
            } }
        }
        peta.aturSumur((p + 1) % peta.lebar, (p + 1) / peta.lebar, true)
        val jalur = Jalur(peta).cari(p, p + 2)
        assertTrue(jalur.isNotEmpty() && p + 1 !in jalur)
    }

    @Test fun yangBerdiriDiTempatSumurDigaliBisaKeluar() {
        val p = kota()
        val w = p.warga.first()
        val x = w.x.toInt()
        val y = w.y.toInt()
        p.kota.bangunSumur(Sumur(x, y, 0))
        assertTrue(!p.peta.bisaDilalui(x, y))
        p.jalan(3f)
        assertTrue(p.peta.bisaDilalui(w.x.toInt(), w.y.toInt()), "terkurung di sumur")
        assertTrue(p.daratan(w) >= 0)
    }

    // ---------- kabar menganggur ----------

    private fun kabar(p: Permainan, detik: Float) = ArrayList<AlasanDiam>().also { h -> p.jalan(detik) { h.addAll(p.kabarDiam); false } }

    @Test fun wargaMenganggurDikabarkanSekaliBesertaSebabnya() {
        val p = kota()
        val warga = p.warga.size
        assertEquals(List(warga) { AlasanDiam.BELUM_DIBERI }, kabar(p, DETIK_KABAR_DIAM + 3f))
        assertEquals(warga, p.menganggur.size)
        assertTrue(kabar(p, 10f).isEmpty(), "dikabarkan berulang")
        p.pilihSemua()
        assertTrue(p.perintahkan(p.candi.x + 4f, p.candi.y + 6f) > 0)
        assertEquals(List(warga) { AlasanDiam.SUDAH_SAMPAI }, kabar(p, 30f))
    }

    @Test fun selesaiMembangunDisebutSebabnya() {
        val p = kota()
        val b = jadikan(p, JenisBangunan.RUMAH)
        b.kemajuan = 0f
        p.pilihSemua()
        assertTrue(p.lanjutkanBangun(b) > 0)
        assertTrue(AlasanDiam.SELESAI_BANGUN in kabar(p, 60f))
        assertTrue(b.selesai)
    }

    @Test fun kabarTidakMemengaruhiPermainan() {
        val a = kota(bantu = true)
        val b = Permainan(
            Nusantara.buat(),
            Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), 1, bantuOtomatis = true),
        )
        a.jalan(60f); b.jalan(60f)
        assertEquals(a.cap(), b.cap())
    }
}
