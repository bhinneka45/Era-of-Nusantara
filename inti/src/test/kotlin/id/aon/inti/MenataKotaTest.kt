package id.aon.inti

import id.aon.inti.jaringan.Perintah
import id.aon.inti.jaringan.jalankan
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Alun-alun, pasar, membongkar dan memindahkan bangunan, puing, dan mengirim warga ke bangunan. */
class MenataKotaTest {
    /** Mataram dan Pajajaran di peta Nusantara; keduanya diam supaya kota pemain tidak terganggu. */
    private fun kota(saya: Int = 0) = Permainan(
        Nusantara.buat(),
        Susunan(listOf(Peserta("mataram", Kendali.MANUSIA), Peserta("pajajaran", Kendali.PENJAGA)), saya, bantuOtomatis = false),
    )

    private fun kotaKaya() = kota().also { it.bangunGratis = true; it.sumberTakTerbatas = true; it.pilihSemua() }

    private fun Permainan.jalan(detik: Float, sampai: () -> Boolean = { false }) {
        val akhir = waktu + detik
        while (waktu < akhir && !sampai()) perbarui(0.05f)
    }

    private fun cari(p: Permainan, syarat: (Int, Int) -> Boolean): Pair<Int, Int> {
        for (r in 4..18) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) == r && syarat(p.candi.x + dx, p.candi.y + dy)) return p.candi.x + dx to p.candi.y + dy
        }
        error("tidak ada tempat")
    }

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        val (x, y) = cari(p) { x, y -> p.bisaBangun(jenis, x, y) }
        return p.bangun(jenis, x, y)!!
    }

    private fun jadikan(p: Permainan, jenis: JenisBangunan) = dirikan(p, jenis).also { it.kemajuan = jenis.lamaBangun }

    private fun ulang(p: Permainan) = kota().also { assertTrue(it.pulihkan(p.simpan())); assertEquals(p.cap(), it.cap()) }

    private fun milik(p: Permainan, b: Bangunan) = p.bangunan.single { it.id == b.id }

    // ---------- alun-alun ----------

    @Test fun setiapKotaPunyaAlunAlunLapangDiDekatPusatnya() {
        val p = Permainan(Nusantara.buat(), Susunan(DaftarKerajaan.semua.map { Peserta(it.kode, Kendali.PENJAGA) }, 0))
        assertEquals(DaftarKerajaan.semua.size, p.peta.alun.size)
        for (s in p.pihak) {
            val a = p.alun(s.nomor) ?: error("${s.kerajaan.nama} tanpa alun-alun")
            assertTrue(hypot(a.x + a.lebar / 2f - s.candi.x, a.y + a.tinggi / 2f - s.candi.y) < 8f, "${s.kerajaan.nama}: jauh dari pusat")
            for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) {
                assertTrue(p.peta.bisaDilalui(x, y) && !p.peta.adaBangunan(x, y), "${s.kerajaan.nama}: terhalang di $x,$y")
                assertTrue(p.peta.sumberDi(x, y) == null && p.peta.medan(x, y) == Medan.DATARAN, s.kerajaan.nama)
                assertTrue(JenisBangunan.values().none { p.bisaBangun(it, x, y, s.nomor) }, s.kerajaan.nama)
            }
        }
        p.perbarui(0.05f)
        for (s in p.pihak) assertEquals(6, p.obor.count { it.kecil && it.pihak == s.nomor }, s.kerajaan.nama)
    }

    @Test fun kerajaanYangTidakIkutTanpaAlunAlun() {
        assertEquals(setOf("mataram", "pajajaran"), kota().peta.alun.map { it.kode }.toSet())
    }

    @Test fun jalanTidakMemotongAlunAlun() {
        val p = kotaKaya()
        repeat(6) { jadikan(p, JenisBangunan.RUMAH) }
        p.jalan(1f)
        p.selesaikanJalan()
        assertTrue(p.jalanTanah.none { p.peta.diAlun(it % p.peta.lebar, it / p.peta.lebar) })
    }

    @Test fun wargaBaruBerkumpulDiAlunAlun() {
        val p = kota()
        p.pihak[0].stok[Sumber.MAKANAN.ordinal] = 1000
        val lama = p.warga.toSet()
        val a = p.alun(0)!!
        assertTrue(p.latih(p.candi))
        p.jalan(60f) { p.warga.any { it !in lama && !it.berjalan && a.berisi(it.x.toInt(), it.y.toInt()) } }
        val baru = p.warga.single { it !in lama }
        assertTrue(a.berisi(baru.x.toInt(), baru.y.toInt()), "di ${baru.x},${baru.y}")
        // Sudut lapangan ditempati hiasan.
        assertTrue(baru.x.toInt() !in listOf(a.x, a.x + a.lebar - 1) || baru.y.toInt() !in listOf(a.y, a.y + a.tinggi - 1))
    }

    // ---------- pasar ----------

    @Test fun hargaBergeserDanTersimpan() {
        val p = kotaKaya()
        assertEquals("Belum ada pasar", p.alasanTidakBisaJual(Sumber.KAYU))
        assertTrue(!p.jual(p.pihak[0], Sumber.KAYU))
        jadikan(p, JenisBangunan.PASAR)
        p.pihak[0].stok.fill(1000)
        assertEquals(Dagang.JUAL to Dagang.BELI, p.hargaJual(Sumber.KAYU) to p.hargaBeli(Sumber.KAYU))
        assertTrue(p.jual(p.pihak[0], Sumber.KAYU) && p.beli(p.pihak[0], Sumber.BATU))
        assertTrue(p.hargaJual(Sumber.KAYU) < Dagang.JUAL && p.hargaBeli(Sumber.BATU) > Dagang.BELI)
        // Kerajaan lain punya harganya sendiri.
        assertEquals(Dagang.JUAL, p.hargaJual(Sumber.KAYU, 1))
        assertEquals("Emas tidak diperdagangkan", p.alasanTidakBisaBeli(Sumber.EMAS))
        assertEquals(p.hargaJual(Sumber.KAYU), ulang(p).hargaJual(Sumber.KAYU))
    }

    @Test fun jualBeliBolakBalikSelaluRugi() {
        val p = kotaKaya()
        jadikan(p, JenisBangunan.PASAR)
        p.bangunGratis = false
        p.sumberTakTerbatas = false
        val s = p.pihak[0]
        s.stok.fill(5000)
        repeat(20) { p.jual(s, Sumber.KAYU) }
        repeat(20) { p.beli(s, Sumber.KAYU) }
        assertEquals(5000, s.stok[Sumber.KAYU.ordinal])
        assertTrue(s.stok[Sumber.EMAS.ordinal] < 5000, "untung dari jual beli bolak-balik")
    }

    @Test fun pasarTutupMalamHariDanHargaMendekatiWajarEsoknya() {
        val p = kotaKaya()
        jadikan(p, JenisBangunan.PASAR)
        val s = p.pihak[0]
        s.stok.fill(5000)
        repeat(10) { p.jual(s, Sumber.KAYU) }
        val murah = p.hargaJual(Sumber.KAYU)
        p.jalan(400f) { p.malam }
        assertEquals("Pasar tutup di malam hari", p.alasanTidakBisaJual(Sumber.KAYU))
        p.jalan(400f) { !p.malam }
        assertTrue(p.pasarBuka())
        assertTrue(p.hargaJual(Sumber.KAYU) > murah)
    }

    @Test fun pendudukMendatangiPasarYangBisaDimasuki() {
        val p = kotaKaya()
        val b = jadikan(p, JenisBangunan.PASAR)
        assertTrue(p.peta.bisaDilalui(b.x, b.y))
        var ada = false
        p.jalan(180f) { ada = ada || p.insan.any { b.diLapak(it.x, it.y) }; ada }
        assertTrue(ada, "tidak ada pengunjung")
    }

    // ---------- membongkar ----------

    @Test fun semuaBangunanSelainPusatBisaDibongkar() {
        val p = kota()
        assertTrue(!p.bongkar(p.candi))
        val rumah = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        val kayu = p.stok(Sumber.KAYU)
        assertTrue(p.bongkar(rumah))
        assertEquals(kayu + JenisBangunan.RUMAH.kayu / 2, p.stok(Sumber.KAYU))
        assertTrue(rumah.runtuh && p.peta.bisaDilalui(rumah.x, rumah.y))
        assertEquals(rumah.x to rumah.y, p.puingDekat(rumah.x, rumah.y))
    }

    @Test fun membongkarBarakMengembalikanBiayaLatihan() {
        val p = kotaKaya()
        val barak = jadikan(p, JenisBangunan.BARAK)
        p.bangunGratis = false
        p.sumberTakTerbatas = false
        p.pihak[0].stok.fill(1000)
        val l = barak.latihan.first()
        val makanan = p.stok(Sumber.MAKANAN)
        assertTrue(p.latih(barak, l) && p.latih(barak, l))
        assertTrue(p.bongkar(barak))
        assertEquals(makanan, p.stok(Sumber.MAKANAN))
    }

    @Test fun penghuniRumahYangRobohTetapHidup() {
        val p = kota()
        p.jalan(Permainan.DETIK_SIANG + Permainan.DETIK_MALAM - 5f)
        assertTrue(p.warga.all { it.tidur })
        val banyak = p.warga.size
        val jiwa = p.insan.size
        for (r in p.bangunan.filter { it.jenis == JenisBangunan.RUMAH }) assertTrue(p.bongkar(r))
        assertEquals(banyak, p.warga.size)
        assertEquals(jiwa, p.insan.size)
        assertTrue(p.warga.any { !it.tidur } && p.insan.any { !it.tidur }, "tidak ada yang keluar")
    }

    // ---------- memindahkan ----------

    @Test fun memindahkanRumahAwal() {
        val p = kota()
        val rumah = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        val (lx, ly) = rumah.x to rumah.y
        val (kayu, batu) = p.biayaPindah(JenisBangunan.RUMAH)
        assertEquals(JenisBangunan.RUMAH.kayu * 7 / 10 to JenisBangunan.RUMAH.batu * 7 / 10, kayu to batu)
        assertTrue(p.alasanTidakBisaPindah(p.candi) != null)
        val punya = p.stok(Sumber.KAYU)
        val (x, y) = cari(p) { x, y -> p.bisaBangun(JenisBangunan.RUMAH, x, y, kecuali = rumah) }
        assertTrue(!p.suruhPindah(p.pihak[0], rumah, p.candi.x, p.candi.y), "menimpa pusat kota")
        assertTrue(p.suruhPindah(p.pihak[0], rumah, x, y))
        assertEquals(x to y, rumah.x to rumah.y)
        assertEquals(punya - kayu, p.stok(Sumber.KAYU))
        assertTrue(!rumah.selesai && !p.peta.bisaDilalui(x, y) && p.peta.bisaDilalui(lx, ly))
        assertEquals(lx to ly, p.puingDekat(lx, ly))
        assertEquals(2, p.pekerjaDi(rumah), "dibangun ulang tanpa disuruh")
        assertEquals("Belum selesai dibangun", p.alasanTidakBisaPindah(rumah))

        // Gambarnya ikut pindah, juga sesudah permainan dibuka lagi.
        for (q in listOf(p, ulang(p))) {
            val b = milik(q, rumah)
            assertEquals(x to y, q.peta.benda.single { it.gambar == rumah.gambar }.let { it.x to it.y })
            assertTrue(!q.peta.bisaDilalui(x, y) && q.peta.bisaDilalui(lx, ly))
            assertEquals(lx to ly, q.puingDekat(lx, ly))
            q.jalan(120f) { b.selesai }
            assertTrue(b.selesai, "tidak selesai dibangun ulang")
            assertEquals(null, q.puingDekat(lx, ly))
        }
    }

    @Test fun bangunanBisaDigeserSedikitKeBekasTapaknya() {
        val p = kotaKaya()
        val barak = jadikan(p, JenisBangunan.PASAR)
        val (dx, dy) = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).first { (dx, dy) ->
            p.bisaBangun(JenisBangunan.PASAR, barak.x + dx, barak.y + dy, kecuali = barak)
        }
        assertTrue(!p.bisaBangun(JenisBangunan.PASAR, barak.x + dx, barak.y + dy))
        val sah = p.petakSah(JenisBangunan.PASAR, barak.x, barak.y, 1, barak)
        assertTrue(sah[(dy + 1) * 3 + dx + 1] && !sah[4], "letak lama sendiri tidak dihitung pindah")
        assertTrue(p.suruhPindah(p.pihak[0], barak, barak.x + dx, barak.y + dy))
        assertTrue(p.petakPuing().isEmpty(), "puingnya tertutup bangunan")
    }

    @Test fun ladangYangDipindahkanTidakLagiDigarap() {
        val p = kotaKaya()
        val sawah = jadikan(p, JenisBangunan.SAWAH)
        p.pilihSemua()
        assertTrue(p.garap(sawah) > 0)
        p.jalan(10f)
        val (x, y) = cari(p) { x, y -> p.bisaBangun(JenisBangunan.SAWAH, x, y, kecuali = sawah) }
        assertTrue(p.suruhPindah(p.pihak[0], sawah, x, y))
        assertTrue(p.warga.none { it.ladang === sawah })
        p.jalan(5f)
        assertTrue(p.peta.bisaDilalui(p.warga.first().x.toInt(), p.warga.first().y.toInt()))
    }

    // ---------- puing ----------

    @Test fun wargaMemungutPuingDanTersimpan() {
        val p = kota()
        val b = p.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        assertTrue(p.bongkar(b))
        p.pilihSemua()
        assertTrue(p.suruhBersihkan(b.x, b.y) > 0)
        p.jalan(60f) { b.puingBersih }
        assertTrue(b.puingBersih && p.puingDekat(b.x, b.y) == null)
        assertTrue(ulang(p).petakPuing().isEmpty())
    }

    @Test fun puingTidakDihitungBilaSudahDitimpaBangunan() {
        val p = kotaKaya()
        val b = jadikan(p, JenisBangunan.RUMAH)
        assertTrue(p.bongkar(b))
        assertEquals(1, p.petakPuing().size)
        assertTrue(p.bangun(JenisBangunan.RUMAH, b.x, b.y) != null)
        assertTrue(p.petakPuing().isEmpty())
    }

    // ---------- mengirim warga ----------

    @Test fun wargaDikirimSatuPerSatu() {
        val p = kotaKaya()
        val kebun = jadikan(p, JenisBangunan.KEBUN)
        val rumah = dirikan(p, JenisBangunan.RUMAH)
        p.perintahkan(p.candi.x + 4f, p.candi.y + 4f)
        val semua = p.warga.size
        assertEquals(semua to 0, p.calonPekerja(rumah, true).size to p.calonPekerja(rumah, false).size)
        assertTrue(p.tempatkan(rumah, true))
        assertEquals(1, p.pekerjaDi(rumah))
        assertEquals(semua - 1, p.calonPekerja(kebun, true).size)
        // Yang sudah bertugas di rumah dialihkan ke kebun.
        assertTrue(p.tempatkan(kebun, false))
        assertEquals(1 to 0, p.pekerjaDi(kebun) to p.pekerjaDi(rumah))
        assertTrue(!p.butuhPekerja(p.candi) && !p.tempatkan(p.candi, true))
    }

    // ---------- main bersama ----------

    @Test fun perintahBaruSamaDiSemuaHp() {
        val a = kota(0)
        val b = kota(1)
        for (p in listOf(a, b)) {
            p.pihak[0].stok.fill(2000)
            p.jalan(1f)
        }
        fun suruh(jenis: Perintah.Jenis, vararg angka: Int): Int {
            val hasil = listOf(a, b).map { Perintah(jenis, if (jenis.perluUnit) it.pihak[0].unit.map { w -> w.id } else emptyList(), *angka).jalankan(it, 0) }
            assertEquals(hasil[0], hasil[1])
            assertEquals(a.cap(), b.cap(), "berbeda sesudah $jenis")
            return hasil[0]
        }
        val rumah = a.bangunan.first { it.jenis == JenisBangunan.RUMAH }
        val (x, y) = cari(a) { x, y -> a.bisaBangun(JenisBangunan.RUMAH, x, y, kecuali = rumah) }
        assertEquals(1, suruh(Perintah.Jenis.PINDAH, rumah.id, x, y))
        assertEquals(1, suruh(Perintah.Jenis.TEMPATKAN, rumah.id, 1))
        assertEquals(0, suruh(Perintah.Jenis.JUAL, Sumber.KAYU.ordinal))
        val kayu = a.stok(Sumber.KAYU)
        val (px, py) = cari(a) { px, py -> a.bisaBangun(JenisBangunan.PASAR, px, py) }
        assertEquals(1, suruh(Perintah.Jenis.BANGUN, JenisBangunan.PASAR.ordinal, px, py))
        assertEquals(kayu - JenisBangunan.PASAR.kayu, a.stok(Sumber.KAYU))
        for (p in listOf(a, b)) p.pihak[0].gedung.last().kemajuan = JenisBangunan.PASAR.lamaBangun
        assertEquals(1, suruh(Perintah.Jenis.JUAL, Sumber.KAYU.ordinal))
        assertEquals(1, suruh(Perintah.Jenis.BELI, Sumber.BATU.ordinal))
        assertEquals(0, suruh(Perintah.Jenis.BELI, 99))
        assertEquals(1, suruh(Perintah.Jenis.BONGKAR, rumah.id))
        a.jalan(60f); b.jalan(60f)
        assertEquals(a.cap(), b.cap())
    }
}
