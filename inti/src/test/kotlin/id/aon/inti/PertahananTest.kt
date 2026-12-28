package id.aon.inti

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PertahananTest {
    private fun baru() = Permainan(Sumatera.buat()).also { p ->
        p.pihak[MUSUH].unit.clear()
        p.pihak[PEMAIN].zaman = Zaman.KEMAHARAJAAN
        p.pihak[PEMAIN].stok.fill(5000)
    }

    private fun maju(p: Permainan, detik: Float) = repeat((detik * 20).toInt()) { p.perbarui(0.05f) }

    private fun majuSampai(p: Permainan, detik: Float, syarat: () -> Boolean): Boolean {
        repeat((detik * 20).toInt()) { if (syarat()) return true; p.perbarui(0.05f) }
        return syarat()
    }

    /** Berdiri langsung jadi, tanpa tukang. */
    private fun jadi(p: Permainan, jenis: JenisBangunan, x: Int, y: Int, pihak: Int = PEMAIN): Bangunan {
        val b = Bangunan(jenis, x, y, pihak)
        p.dirikan(b)
        return b
    }

    /** Petak kosong sebesar (2r+1) di dekat candi pemain. */
    private fun lapang(p: Permainan, r: Int, mulai: Int = r + 3): Pair<Int, Int> {
        val c = p.candi
        for (jauh in mulai..40) for (dy in -jauh..jauh) for (dx in -jauh..jauh) {
            if (maxOf(abs(dx), abs(dy)) != jauh) continue
            val x = c.x + dx
            val y = c.y + dy
            if ((-r..r).all { a -> (-r..r).all { b -> datar(p, x + a, y + b) } }) return x to y
        }
        error("tidak ada lahan")
    }

    private fun datar(p: Permainan, x: Int, y: Int) =
        p.peta.medan(x, y) == Medan.DATARAN && p.peta.bisaDilalui(x, y) && y * p.peta.lebar + x !in p.jalanTanah

    /** Cincin pagar rapat berjari-jari r. */
    private fun kepung(p: Permainan, jenis: JenisBangunan, x: Int, y: Int, r: Int): List<Bangunan> {
        val ruas = ArrayList<Bangunan>()
        for (dy in -r..r) for (dx in -r..r) if (maxOf(abs(dx), abs(dy)) == r) ruas.add(jadi(p, jenis, x + dx, y + dy))
        return ruas
    }

    @Test fun pagarDitarikDariTitikKeTitik() {
        val p = baru()
        val (x, y) = lapang(p, 4)
        val r = p.rencanaPagar(JenisBangunan.PAGAR, x - 4, y, x + 4, y)
        assertEquals(9, r.ruas.size)
        assertEquals(9 * JenisBangunan.PAGAR.kayu, r.kayu)
        assertEquals("Pilih warga dulu", p.alasanTidakBisaPagar(r))
        p.pilihYang { !it.prajurit }
        assertEquals(null, p.alasanTidakBisaPagar(r))
        val kayu = p.stok(Sumber.KAYU)
        assertTrue(p.bangunPagar(r))
        assertEquals(kayu - r.kayu, p.stok(Sumber.KAYU))
        val ruas = p.pihak[PEMAIN].gedung.filter { it.jenis == JenisBangunan.PAGAR }
        assertEquals(9, ruas.size)
        // Fondasinya masih bisa dilewati; sesudah jadi tidak.
        assertTrue(p.peta.bisaDilalui(x, y, PEMAIN))
        assertTrue(majuSampai(p, 90f) { ruas.all { it.selesai } }, "tukang meneruskan ke ruas berikutnya sampai habis")
        assertTrue(!p.peta.bisaDilalui(x, y, PEMAIN))
        maju(p, 5f)
        assertTrue(p.warga.all { p.peta.bisaDilalui(it.x.toInt(), it.y.toInt(), PEMAIN) }, "tidak ada yang terjepit di pagar")
    }

    @Test fun garisSerongRapat() {
        val p = baru()
        val (x, y) = lapang(p, 4)
        for (u in p.rencanaPagar(JenisBangunan.PAGAR, x - 4, y - 4, x + 4, y + 2).ruas) jadi(p, u.jenis, u.x, u.y)
        for (dx in -3..3) for (dy in -3..3) for ((ax, ay) in listOf(1 to 1, 1 to -1)) {
            val a = p.peta.bisaDilalui(x + dx, y + dy) && p.peta.bisaDilalui(x + dx + ax, y + dy + ay)
            // Bila kedua sudutnya tertutup, tidak ada celah serong.
            if (a && !p.peta.bisaDilalui(x + dx + ax, y + dy) && !p.peta.bisaDilalui(x + dx, y + dy + ay)) {
                val w = Warga(x + dx + 0.5f, y + dy + 0.5f)
                p.tambah(w)
                p.pilih(w)
                p.perintahkan(x + dx + ax + 0.5f, y + dy + ay + 0.5f)
                assertTrue(w.jalur.size != 1, "menembus celah serong")
            }
        }
    }

    @Test fun yangMemotongJalanMenjadiGerbang() {
        val p = baru()
        val (bx, by) = lapang(p, 3, 12)
        val b = jadi(p, JenisBangunan.RUMAH, bx, by)
        p.selesaikanJalan()
        // Potong jalan mendatar atau tegak yang tidak menempel bangunan.
        val l = p.peta.lebar
        // Jalannya lurus, jadi pagarnya melintang: mendatar memotong jalan tegak, atau sebaliknya.
        val (t, arah) = p.jalanTanah.firstNotNullOf { t ->
            listOf(1 to l, l to 1).firstOrNull { (a, _) ->
                (-2..2).all {
                    val q = t + it * a
                    p.diKawasan(JenisBangunan.PAGAR, q % l, q / l) && p.peta.bisaDilalui(q % l, q / l) &&
                        !p.peta.depanPintuPagar(q % l, q / l) && (it == 0 || q !in p.jalanTanah)
                }
            }?.let { t to it.first }
        }
        val awal = t - 2 * arah
        val akhir = t + 2 * arah
        val r = p.rencanaPagar(JenisBangunan.PAGAR, awal % l, awal / l, akhir % l, akhir / l)
        assertEquals(5, r.ruas.size)
        assertEquals(listOf(t), r.ruas.filter { it.jenis == JenisBangunan.GERBANG_KAYU }.map { it.y * l + it.x })
        for (u in r.ruas) jadi(p, u.jenis, u.x, u.y)
        p.selesaikanJalan()
        assertTrue(t in p.jalanTanah, "jalan tetap tersambung lewat gerbang")
        assertTrue(!b.runtuh)
        assertTrue(p.peta.bisaDilalui(t % l, t / l, PEMAIN))
        assertTrue(!p.peta.bisaDilalui(t % l, t / l, MUSUH))
    }

    @Test fun gerbangHanyaUntukKawan() {
        val p = baru()
        val (x, y) = lapang(p, 3)
        val ruas = kepung(p, JenisBangunan.PAGAR, x, y, 2)
        val w = p.warga.first { !it.prajurit }
        p.pilih(w)
        p.perintahkan(x + 0.5f, y + 0.5f)
        maju(p, 25f)
        assertTrue(maxOf(abs(w.x - x - 0.5f), abs(w.y - y - 0.5f)) > 2f, "pagar rapat tidak bisa ditembus")
        val tengah = ruas.first { it.x == x && it.y == y - 2 }
        val kayu = p.stok(Sumber.KAYU)
        val g = p.jadikanGerbang(tengah)!!
        assertEquals(kayu - (JenisBangunan.GERBANG_KAYU.kayu - JenisBangunan.PAGAR.kayu), p.stok(Sumber.KAYU))
        assertTrue(tengah.runtuh)
        assertTrue(p.bangunanDi(x, y - 2) === g)
        assertTrue(!p.gerbangTerbuka(g))
        p.pilih(w)
        assertEquals(1, p.perintahkan(x + 0.5f, y + 0.5f))
        var terbuka = false
        assertTrue(majuSampai(p, 30f) { terbuka = terbuka || p.gerbangTerbuka(g); hypot(w.x - x - 0.5f, w.y - y - 0.5f) < 0.5f })
        assertTrue(terbuka, "gerbang terbuka saat dilewati")
        assertTrue(!p.gerbangTerbuka(g))
        val o = Warga(x + 0.5f, y - 3.5f, JenisUnit.PRAJURIT, MUSUH)
        p.tambah(o)
        w.nyawa = 9999
        maju(p, 10f)
        assertTrue(o.y < y - 2, "lawan tidak bisa lewat gerbang")
    }

    @Test fun bentengMenggantikanPagar() {
        val p = baru()
        val (x, y) = lapang(p, 3)
        val lama = (-2..2).map { jadi(p, if (it == 0) JenisBangunan.GERBANG_KAYU else JenisBangunan.PAGAR, x + it, y) }
        val r = p.rencanaPagar(JenisBangunan.BENTENG, x - 2, y, x + 2, y)
        assertEquals(5, r.ruas.size)
        assertEquals(1, r.gerbang)
        assertTrue(p.rencanaPagar(JenisBangunan.PAGAR, x - 2, y, x + 2, y).ruas.isEmpty(), "pagar tidak didobel")
        p.pilihYang { !it.prajurit }
        assertTrue(p.bangunPagar(r))
        assertTrue(!p.peta.bisaDilalui(x + 1, y, PEMAIN), "selama dikerjakan pagar lamanya tetap menahan")
        assertTrue(p.peta.bisaDilalui(x, y, PEMAIN))
        assertTrue(p.rencanaPagar(JenisBangunan.BENTENG, x - 2, y, x + 2, y).ruas.isEmpty(), "yang sudah direncanakan tidak didobel")
        assertTrue(majuSampai(p, 90f) { lama.all { it.runtuh } })
        assertEquals(4, p.pihak[PEMAIN].gedung.count { it.jenis == JenisBangunan.BENTENG && it.selesai })
        assertTrue(!p.peta.bisaDilalui(x + 1, y, PEMAIN))
        assertTrue(p.peta.bisaDilalui(x, y, PEMAIN))
        assertTrue(!p.peta.bisaDilalui(x, y, MUSUH))
    }

    @Test fun membongkarMengembalikanSeparuhBahan() {
        val p = baru()
        val (x, y) = lapang(p, 2)
        val b = jadi(p, JenisBangunan.BENTENG, x, y)
        val batu = p.stok(Sumber.BATU)
        assertTrue(!p.bongkar(p.candi))
        assertTrue(p.bongkar(b))
        assertEquals(batu + JenisBangunan.BENTENG.batu / 2, p.stok(Sumber.BATU))
        assertTrue(p.peta.bisaDilalui(x, y, PEMAIN))
        assertEquals(null, p.bangunanDi(x, y))
    }

    @Test fun menaraMemanahLawanDanIsinyaMenambahPanah() {
        val p = baru()
        p.pihak[PEMAIN].unit.removeAll { it.prajurit }
        val (x, y) = lapang(p, 3)
        val m = jadi(p, JenisBangunan.MENARA, x, y)
        assertEquals(Pertahanan.JANGKAU_MENARA, p.jangkauanMenara(m))
        fun lukaDalam(detik: Float): Int {
            val o = Warga(x + 3.5f, y + 0.5f, JenisUnit.PRAJURIT, MUSUH).also { it.nyawa = 10000 }
            p.tambah(o)
            repeat((detik * 20).toInt()) { o.x = x + 3.5f; o.y = y + 0.5f; o.jalur.clear(); p.perbarui(0.05f) }
            p.pihak[MUSUH].unit.clear()
            return 10000 - o.nyawa
        }
        val kosong = lukaDalam(10f)
        assertTrue(kosong > 0)
        val regu = p.warga.filter { !it.prajurit }
        p.pilihYang { it in regu }
        assertEquals(minOf(4, regu.size), p.isiMenara(m))
        assertTrue(majuSampai(p, 60f) { m.penghuni == minOf(4, regu.size) })
        assertTrue(p.jangkauanMenara(m) > Pertahanan.JANGKAU_MENARA)
        val isi = p.warga.filter { it.didalam === m }
        assertTrue(isi.all { it.tidur && !it.terpilih })
        p.pilihSemua()
        assertTrue(isi.none { it.terpilih }, "yang di dalam menara tidak ikut terpilih")
        assertTrue(lukaDalam(10f) > kosong * 2)
        p.kosongkanMenara(m)
        assertEquals(0, m.penghuni)
        assertTrue(isi.none { it.tidur })
    }

    @Test fun menaraRobohIsinyaKeluar() {
        val p = baru()
        val (x, y) = lapang(p, 3)
        val m = jadi(p, JenisBangunan.MENARA, x, y)
        val w = p.warga.first { !it.prajurit }
        p.pilih(w)
        assertEquals(1, p.isiMenara(m))
        assertTrue(majuSampai(p, 60f) { m.penghuni == 1 })
        val g = Warga(x + 0.5f, y + 2.5f, JenisUnit.GAJAH, MUSUH).also { it.nyawa = 9000 }
        p.tambah(g)
        p.suruhSerang(listOf(g), null, m)
        assertTrue(majuSampai(p, 120f) { m.runtuh })
        assertEquals(null, w.didalam)
        assertTrue(!w.tidur)
        assertTrue(p.peta.bisaDilalui(x, y, PEMAIN))
    }

    @Test fun menaraBolehMenempelPagar() {
        val p = baru()
        val (x, y) = lapang(p, 3)
        jadi(p, JenisBangunan.PAGAR, x, y)
        assertTrue(p.bisaBangun(JenisBangunan.MENARA, x + 1, y))
        assertTrue(!p.bisaBangun(JenisBangunan.MENARA, x, y))
        assertTrue(p.bisaBangun(JenisBangunan.RUMAH, x + 2, y), "rumah boleh menempel pagar")
    }

    @Test fun kentonganMenyembunyikanLaluMengembalikan() {
        val p = baru()
        val pekerja = p.warga.filter { !it.prajurit }
        val (sx, sy) = p.cariSumber(p.pihak[PEMAIN], Sumber.KAYU)!!
        p.suruhKumpul(pekerja.take(2), sx, sy)
        val diam = pekerja[2]
        maju(p, 6f)
        val letak = diam.x to diam.y
        p.kentongan()
        assertTrue(p.berlindung)
        p.perbarui(0.05f)
        assertEquals(1, p.kejadian.count { it.bunyi == Bunyi.KENTONGAN }, "bunyinya terdengar pada langkah berikutnya")
        p.perbarui(0.05f)
        assertEquals(0, p.kejadian.count { it.bunyi == Bunyi.KENTONGAN })
        assertTrue(majuSampai(p, 40f) { pekerja.all { it.didalam != null } }, "semua warga berlindung")
        assertTrue(p.warga.filter { it.prajurit }.all { it.didalam == null }, "prajurit tetap berjaga")
        assertTrue(p.menganggur.isEmpty())
        p.kentongan()
        assertTrue(!p.berlindung)
        assertTrue(pekerja.all { it.didalam == null })
        assertTrue(pekerja.take(2).all { it.tugas == Sumber.KAYU }, "pekerjaannya tidak lupa")
        assertTrue(majuSampai(p, 60f) { pekerja[0].bekerja })
        assertTrue(hypot(diam.x - letak.first, diam.y - letak.second) < 2f, "yang menganggur kembali ke tempatnya")
    }

    @Test fun perintahMengalahkanKentongan() {
        val p = baru()
        val w = p.warga.first { !it.prajurit }
        p.kentongan()
        assertTrue(majuSampai(p, 40f) { w.didalam != null })
        // Yang di dalam tidak terpilih lewat layar, tetapi perintah mana pun mengeluarkannya.
        val (sx, sy) = p.cariSumber(p.pihak[PEMAIN], Sumber.KAYU)!!
        p.suruhKumpul(listOf(w), sx, sy)
        assertEquals(null, w.didalam)
        maju(p, 10f)
        assertEquals(null, w.didalam)
    }

    @Test fun balaiTabibMenyembuhkan() {
        fun pulih(tabib: Boolean): Int {
            val p = baru()
            // Jauh dari candi, yang juga memulihkan.
            val (x, y) = lapang(p, 3, 14)
            if (tabib) jadi(p, JenisBangunan.BALAI_TABIB, x, y)
            val w = Warga(x + 3.5f, y + 0.5f, JenisUnit.PRAJURIT)
            p.tambah(w)
            maju(p, 0.1f)
            w.nyawa = 5
            maju(p, 10f)
            return w.nyawa
        }
        assertEquals(5, pulih(false))
        assertTrue(pulih(true) > 15)
    }

    @Test fun lawanMenjebolPagarLaluMeneruskan() {
        val p = baru()
        p.pihak[PEMAIN].unit.clear()
        val (x, y) = lapang(p, 4)
        val b = jadi(p, JenisBangunan.RUMAH, x, y)
        val pagar = kepung(p, JenisBangunan.PAGAR, x, y, 3)
        val regu = List(3) { Warga(x + 0.5f + it, y - 5.5f, JenisUnit.PRAJURIT, MUSUH) }.onEach { w ->
            p.tambah(w); w.menyerbu = true
        }
        p.suruhSerang(regu, null, b)
        regu.forEach { it.menyerbu = true }
        assertTrue(majuSampai(p, 60f) { pagar.any { it.runtuh } }, "pagar dijebol")
        assertTrue(majuSampai(p, 60f) { b.runtuh }, "lalu rumahnya")
        assertTrue(pagar.count { it.runtuh } <= 2, "tidak merobohkan seluruh pagar: ${pagar.count { it.runtuh }}")
    }

    @Test fun bentengMenahanPrajuritTetapiTidakGajah() {
        fun lama(jenis: JenisUnit): Float {
            val p = baru()
            p.pihak[PEMAIN].unit.clear()
            val (x, y) = lapang(p, 3)
            val b = jadi(p, JenisBangunan.BENTENG, x, y)
            val w = Warga(x + 0.5f, y - 1.5f, jenis, MUSUH)
            p.tambah(w)
            p.suruhSerang(listOf(w), null, b)
            assertTrue(majuSampai(p, 600f) { b.runtuh })
            return p.waktu
        }
        assertTrue(lama(JenisUnit.PRAJURIT) > lama(JenisUnit.GAJAH) * 4)
    }

    @Test fun simpanDanPulihkanPertahanan() {
        val p = baru()
        val (x, y) = lapang(p, 4)
        jadi(p, JenisBangunan.PAGAR, x - 3, y)
        jadi(p, JenisBangunan.GERBANG_BATA, x - 2, y)
        val m = jadi(p, JenisBangunan.MENARA, x, y)
        val w = p.warga.first { !it.prajurit }
        p.pilih(w)
        p.isiMenara(m)
        assertTrue(majuSampai(p, 60f) { m.penghuni == 1 })
        p.kentongan()
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertTrue(q.berlindung)
        assertEquals(1, q.bangunanDi(x, y)!!.penghuni)
        assertTrue(!q.peta.bisaDilalui(x - 3, y, PEMAIN))
        assertTrue(q.peta.bisaDilalui(x - 2, y, PEMAIN))
        assertTrue(!q.peta.bisaDilalui(x - 2, y, MUSUH))
        q.kentongan()
        assertEquals(1, q.bangunanDi(x, y)!!.penghuni, "penjaga menara tidak ikut keluar")
    }

    @Test fun komputerMembangunMenara() {
        val p = Permainan(Sumatera.buat(), cerdas = true, kesulitan = Kesulitan.SULIT)
        // Cukup kuat supaya gelombang pertamanya tidak langsung menamatkan permainan.
        p.pihak[PEMAIN].stok.fill(5000)
        p.tambahPasukan(JenisUnit.PRAJURIT, 40)
        val menara = { p.pihak[MUSUH].gedung.filter { it.jenis == JenisBangunan.MENARA && it.selesai } }
        repeat(20 * 900) { if (menara().isEmpty()) p.perbarui(0.05f) }
        val m = menara().first()
        val dia = p.pihak[MUSUH].candi
        assertTrue(hypot((m.x - dia.x).toFloat(), (m.y - dia.y).toFloat()) < 12f)
        assertTrue(hypot((m.x - p.candi.x).toFloat(), (m.y - p.candi.y).toFloat()) <
            hypot((dia.x - p.candi.x).toFloat(), (dia.y - p.candi.y).toFloat()), "menghadap ke arah pemain")
    }

    @Test fun komputerMemukulKentonganSaatKotanyaDiserbu() {
        val p = Permainan(Sumatera.buat(), cerdas = true, kesulitan = Kesulitan.SEDANG)
        maju(p, 5f)
        val s = p.pihak[MUSUH]
        s.unit.removeAll { it.prajurit }
        val regu = List(5) { Warga(s.candi.x + 4.5f, s.candi.y - 1.5f + it, JenisUnit.PENDEKAR) }.onEach(p::tambah)
        assertTrue(majuSampai(p, 5f) { s.berlindung })
        assertTrue(majuSampai(p, 30f) { s.unit.any { it.didalam != null } })
        p.pihak[PEMAIN].unit.removeAll(regu)
        assertTrue(majuSampai(p, 5f) { !s.berlindung }, "aman lagi")
        assertTrue(s.unit.none { it.didalam != null })
    }
}
