package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BangunTest {
    private fun baru(kayu: Int = 1000, makanan: Int = 1000) =
        Permainan(Sumatera.buat(), modalKayu = kayu, modalMakanan = makanan)

    private fun maju(p: Permainan, detik: Int) = repeat(detik * 20) {
        p.perbarui(0.05f)
        for (w in p.warga) assertTrue(p.peta.bisaDilalui(w.x.toInt(), w.y.toInt()), "menembus ${w.x},${w.y}")
    }

    /** Letak sah terdekat dengan candi. */
    private fun letak(p: Permainan, jenis: JenisBangunan): Pair<Int, Int> =
        (-15..15).flatMap { dx -> (-15..15).map { p.candi.x + dx to p.candi.y + it } }
            .filter { p.bisaBangun(jenis, it.first, it.second) }
            .minByOrNull { kotlin.math.hypot(it.first - p.candi.x + 0f, it.second - p.candi.y + 0f) }!!

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        p.pilihSemua()
        val (x, y) = letak(p, jenis)
        val b = p.bangun(jenis, x, y)!!
        maju(p, 60)
        assertTrue(b.selesai, "$jenis belum selesai: ${b.kemajuan}")
        return b
    }

    @Test fun rumahMenambahKapasitasDanDibayar() {
        val p = baru()
        assertEquals(10, p.kapasitas)
        val b = dirikan(p, JenisBangunan.RUMAH)
        assertEquals(15, p.kapasitas)
        assertEquals(970, p.stok(Sumber.KAYU))
        assertTrue(!p.peta.bisaDilalui(b.x, b.y) && !p.adaKegiatan)
        assertTrue(!p.bisaBangun(JenisBangunan.RUMAH, b.x, b.y))
        assertEquals(b, p.bangunanDi(b.x + 1, b.y - 1))
    }

    @Test fun tidakBisaTanpaBiayaAtauWarga() {
        val p = baru(kayu = 10)
        val (x, y) = letak(p, JenisBangunan.RUMAH)
        assertEquals("Pilih warga dulu", p.alasanTidakBisaBangun(JenisBangunan.RUMAH))
        p.pilihSemua()
        assertEquals(null, p.bangun(JenisBangunan.RUMAH, x, y))
        assertEquals(10, p.stok(Sumber.KAYU))
        assertTrue(p.peta.bisaDilalui(x, y))
    }

    /** Bangunan jadi milik [pihak] di tempat yang ditentukan, tanpa memeriksa letaknya. */
    private fun berdiri(p: Permainan, jenis: JenisBangunan, x: Int, y: Int, pihak: Int = PEMAIN) =
        Bangunan(jenis, x, y, pihak).also { p.dirikan(it) }

    private fun jarak(b: Bangunan, x: Int, y: Int) = kotlin.math.hypot(b.x - x + 0f, b.y - y + 0f)

    @Test fun hanyaBisaMembangunDiKawasanKota() {
        val p = baru().also { it.pihak[PEMAIN].zaman = Zaman.KEMAHARAJAAN; it.pihak[PEMAIN].stok.fill(5000) }
        p.pilihSemua()
        val lawan = p.bangunanMusuh.first()
        for (jenis in JenisBangunan.values().filter { it != JenisBangunan.CANDI }) {
            // Seluruh peta, termasuk di tengah kota lawan: yang sah hanya di sekitar bangunan sendiri.
            val lebih = if (jenis.longgar) Permainan.LEBIH_PAGAR else 0f
            for (y in 2 until p.peta.tinggi - 2) for (x in 2 until p.peta.lebar - 2) {
                if (!p.bisaBangun(jenis, x, y)) continue
                assertTrue(
                    jarak(p.candi, x, y) <= Permainan.JARI_KAWASAN + lebih || p.bangunan.any { jarak(it, x, y) <= Permainan.JARI_LUAS + lebih },
                    "$jenis boleh di $x,$y",
                )
                assertTrue(jarak(lawan, x, y) > Permainan.JARI_KAWASAN, "$jenis boleh di kota lawan")
            }
        }
        assertEquals("Ini tanah kerajaan lain", p.alasanLetak(JenisBangunan.MENARA, lawan.x + 5, lawan.y + 5))
        assertEquals("Terlalu jauh dari bangunanmu", p.alasanLetak(JenisBangunan.MENARA, 3, 3))
        assertEquals(null, p.bangun(JenisBangunan.MENARA, lawan.x + 5, lawan.y + 5))
        val garis = p.rencanaPagar(JenisBangunan.PAGAR, lawan.x + 5, lawan.y - 3, lawan.x + 5, lawan.y + 3)
        assertEquals("Ini tanah kerajaan lain", p.alasanTidakBisaPagar(garis))
        assertTrue(!p.bangunPagar(garis))
        assertEquals(5000, p.stok(Sumber.KAYU))
        // Cheat bangun gratis tetap mengikuti batasnya.
        p.bangunGratis = true
        assertEquals(null, p.bangun(JenisBangunan.RUMAH, lawan.x + 6, lawan.y + 6))
        // Letak usulan selalu sah, walau pemain sedang melihat kota lawan.
        val (x, y) = p.letakTerdekat(JenisBangunan.RUMAH, lawan.x, lawan.y)!!
        assertEquals(null, p.alasanLetak(JenisBangunan.RUMAH, x, y))
    }

    /** Letak rumah yang sah dan paling dekat dengan kota lawan. */
    private fun palingMaju(p: Permainan, lawan: Bangunan, jenis: JenisBangunan = JenisBangunan.RUMAH): Pair<Int, Int> =
        (2 until p.peta.tinggi - 2).flatMap { y -> (2 until p.peta.lebar - 2).map { it to y } }
            .filter { (x, y) -> p.bisaBangun(jenis, x, y) }.minByOrNull { (x, y) -> jarak(lawan, x, y) }!!

    @Test fun kawasanMeluasMengikutiBangunanYangBerdiri() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        val (x, y) = palingMaju(p, lawan)
        val b = Bangunan(JenisBangunan.RUMAH, x, y).also { it.kemajuan = 0f; p.dirikan(it) }
        // Fondasi belum menambah apa-apa; sesudah jadi, letak berikutnya lebih jauh.
        val sebelum = palingMaju(p, lawan)
        assertTrue(jarak(lawan, sebelum.first, sebelum.second) >= jarak(lawan, x, y))
        val cap = p.capKawasan
        b.kemajuan = b.jenis.lamaBangun
        assertTrue(cap != p.capKawasan)
        val sesudah = palingMaju(p, lawan)
        assertTrue(jarak(lawan, sesudah.first, sesudah.second) < jarak(lawan, x, y) - 4f, "$x,$y lalu $sesudah")
        assertTrue(jarak(p.candi, sesudah.first, sesudah.second) > Permainan.JARI_KAWASAN)
        assertEquals(null, p.alasanLetak(JenisBangunan.RUMAH, sesudah.first, sesudah.second))
        // Bangunannya roboh: tanahnya menyusut lagi.
        b.nyawa = 0
        assertTrue(!p.bisaBangun(JenisBangunan.RUMAH, sesudah.first, sesudah.second))
    }

    @Test fun pagarDanMenaraTidakMeluaskanKota() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        for (jenis in listOf(JenisBangunan.MENARA, JenisBangunan.PAGAR, JenisBangunan.GERBANG_KAYU)) {
            val (x, y) = palingMaju(p, lawan, jenis)
            val cap = p.capKawasan
            berdiri(p, jenis, x, y)
            assertEquals(cap, p.capKawasan)
            val (x2, y2) = palingMaju(p, lawan, jenis)
            assertTrue(jarak(lawan, x2, y2) >= jarak(lawan, x, y))
        }
    }

    @Test fun kotaYangMeluasTidakMasukTanahLawan() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        // Rumah demi rumah ke arah lawan sampai tidak bisa maju lagi.
        var terakhir = Float.MAX_VALUE
        var banyak = 0
        while (banyak < 40) {
            val (x, y) = palingMaju(p, lawan)
            val sisa = jarak(lawan, x, y)
            if (sisa >= terakhir) break
            terakhir = sisa
            berdiri(p, JenisBangunan.RUMAH, x, y)
            banyak++
        }
        assertTrue(banyak in 2..39, "$banyak rumah")
        assertTrue(terakhir > Permainan.JARI_KAWASAN && terakhir < Permainan.JARI_KAWASAN + 12f, "tertahan $terakhir petak dari candi lawan")
        for (b in p.bangunanMusuh) assertTrue(p.bangunan.all { jarak(b, it.x, it.y) > Permainan.JARI_LUAS })
        // Tanah inti lawan tetap milik lawan, sedekat apa pun bangunan pemain.
        val (lx, ly) = (-18..18).flatMap { dy -> (-18..18).map { lawan.x + it to lawan.y + dy } }
            .filter { (x, y) -> jarak(lawan, x, y) <= 18f && p.bisaBangun(JenisBangunan.RUMAH, x, y, MUSUH) }
            .minByOrNull { (x, y) -> p.bangunan.minOf { jarak(it, x, y) } }!!
        assertTrue(p.bangunan.any { jarak(it, lx, ly) <= Permainan.JARI_LUAS } || terakhir > 28f)
        // Kerajaannya kalah: tanahnya terbuka.
        p.pihak[MUSUH].kalah = true
        val (x, y) = palingMaju(p, lawan)
        assertTrue(jarak(lawan, x, y) < terakhir)
    }

    @Test fun batasYangDigambarSamaDenganAturannya() {
        val p = baru()
        val lawan = p.bangunanMusuh.first()
        repeat(4) { palingMaju(p, lawan).let { (x, y) -> berdiri(p, JenisBangunan.RUMAH, x, y) } }
        berdiri(p, JenisBangunan.RUMAH, lawan.x + 14, lawan.y - 10, MUSUH)
        for (jenis in listOf(JenisBangunan.RUMAH, JenisBangunan.MENARA)) {
            val k = p.kawasan(jenis)
            assertTrue(k.luas.isNotEmpty() && k.lain.isNotEmpty())
            fun didalam(x: Int, y: Int) = k.inti.memuat(x, y) || k.luas.any { it.memuat(x, y) } && k.lain.none { it.memuat(x, y) }
            val r = jenis.setengah
            for (y in 2 until p.peta.tinggi - 2) for (x in 2 until p.peta.lebar - 2) {
                val semua = (-r..r).all { dy -> (-r..r).all { dx -> didalam(x + dx, y + dy) } }
                assertEquals(semua, p.diKawasan(jenis, x, y), "$jenis di $x,$y")
            }
        }
    }

    @Test fun kawasanKeduaKotaCukupLuasDanTidakBeririsan() {
        for (pilihan in 0..1) {
            val p = Permainan(Sumatera.buat(), pilihan = pilihan)
            val c = p.candi
            val letak = ArrayList<Pair<Int, Int>>()
            val r = Permainan.JARI_KAWASAN.toInt() - 1
            for ((x, y) in (-r..r).flatMap { dy -> (-r..r).map { c.x + it to c.y + dy } }
                .filter { (x, y) -> jarak(c, x, y) <= r }.sortedBy { (x, y) -> jarak(c, x, y) }) {
                // Sedikitnya satu petak lorong di antara dua bangunan.
                if (letak.none { maxOf(kotlin.math.abs(it.first - x), kotlin.math.abs(it.second - y)) < 4 } && p.bisaBangun(JenisBangunan.RUMAH, x, y)) letak.add(x to y)
            }
            assertTrue(letak.size >= 24, "${p.kerajaan.nama} hanya muat ${letak.size} bangunan")
            val d = p.bangunanMusuh.first()
            assertTrue(jarak(d, c.x, c.y) > 2 * (Permainan.JARI_KAWASAN + Permainan.LEBIH_PAGAR))
        }
    }

    @Test fun pagarMelewatiBatasDipotong() {
        val p = baru().also { it.pihak[PEMAIN].stok.fill(5000) }
        p.pilihSemua()
        val c = p.candi
        val r = p.rencanaPagar(JenisBangunan.PAGAR, c.x - 40, c.y + 7, c.x - 5, c.y + 7)
        assertTrue(r.terpotong && r.ruas.isNotEmpty())
        assertEquals(null, p.alasanTidakBisaPagar(r))
        assertTrue(r.ruas.all { p.diKawasan(JenisBangunan.PAGAR, it.x, it.y) })
    }

    @Test fun melatihWargaSampaiBatasPenduduk() {
        val p = baru()
        repeat(4) { assertTrue(p.latih(p.candi)) }
        assertEquals("Penduduk penuh, bangun rumah", p.alasanTidakBisaLatih(p.candi))
        maju(p, 41)
        assertEquals(10, p.warga.size)
        assertEquals(800, p.stok(Sumber.MAKANAN))
        assertEquals(10, p.warga.map { it.x to it.y }.toSet().size)
    }

    @Test fun barakMelatihPrajuritYangTidakBisaBekerja() {
        val p = baru()
        // Batu dan emas dikumpulkan dulu.
        for (jenis in listOf(Sumber.BATU, Sumber.EMAS)) {
            p.pilihSemua()
            val t = (0 until p.peta.lebar).flatMap { x -> (0 until p.peta.tinggi).map { x to it } }
                .filter { p.peta.sumberDi(it.first, it.second) == jenis }
                .minByOrNull { kotlin.math.hypot(it.first - p.candi.x + 0f, it.second - p.candi.y + 0f) }!!
            p.kumpulkan(t.first, t.second)
            maju(p, 120)
        }
        p.batalPilih()
        p.pilihSemua()
        p.perintahkan(p.candi.x + 4f, p.candi.y + 4f)
        maju(p, 30)
        val barak = dirikan(p, JenisBangunan.BARAK)
        assertTrue(p.latih(barak))
        maju(p, 16)
        val prajurit = p.warga.single { it.prajurit }
        p.pilih(prajurit)
        assertEquals(0, p.lanjutkanBangun(barak))
        assertEquals(0, p.kumpulkan(p.candi.x - 5, p.candi.y - 2))
        assertEquals(1, p.perintahkan(prajurit.x + 3, prajurit.y))
    }

    @Test fun hasilDiantarKeLumbungTerdekat() {
        val p = baru(kayu = 100)
        val lumbung = dirikan(p, JenisBangunan.LUMBUNG)
        p.pilih(p.warga[0])
        val awal = p.stok(Sumber.MAKANAN)
        p.kumpulkan(p.candi.x - 5, p.candi.y - 2)
        var n = 0
        while (p.warga[0].lamaTaruh == 0f && n++ < 4000) p.perbarui(0.05f)
        val w = p.warga[0]
        val keLumbung = kotlin.math.hypot(w.x - lumbung.x - 0.5f, w.y - lumbung.y - 0.5f)
        val keCandi = kotlin.math.hypot(w.x - p.candi.x - 0.5f, w.y - p.candi.y - 0.5f)
        assertTrue(minOf(keLumbung, keCandi) < 3f)
        maju(p, 2)
        assertEquals(awal + 10, p.stok(Sumber.MAKANAN))
    }

    @Test fun jalurDialihkanSaatBangunanMenghalangi() {
        val p = baru()
        p.pilih(p.warga[0])
        val w = p.warga[0]
        p.perintahkan(w.x + 14, w.y)
        maju(p, 1)
        val rombongan = p.warga.toList()
        p.pilihYang { it !== w }
        val t = (4..11).map { w.x.toInt() + it to w.y.toInt() }
            .firstOrNull { p.bisaBangun(JenisBangunan.RUMAH, it.first, it.second) }
        if (t != null) p.bangun(JenisBangunan.RUMAH, t.first, t.second)
        maju(p, 40)
        assertEquals(rombongan.size, p.warga.size)
        assertTrue(!w.berjalan)
    }

    @Test fun simpanDanPulihkanBangunanDanAntrean() {
        val p = baru()
        p.pilihSemua()
        val (x, y) = letak(p, JenisBangunan.RUMAH)
        p.bangun(JenisBangunan.RUMAH, x, y)
        p.latih(p.candi)
        maju(p, 4)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(p.bangunan.map { it.jenis to it.kemajuan }, q.bangunan.map { it.jenis to it.kemajuan })
        assertEquals(1, q.candi.antrean)
        assertTrue(!q.peta.bisaDilalui(x, y))
        maju(q, 60)
        assertTrue(q.bangunan[1].selesai)
        assertEquals(7, q.warga.size)
    }

    @Test fun pengumpulYangDisuruhMembangunKembaliMengumpulkanSesudahSemuaBangunanJadi() {
        val p = baru()
        val w = p.warga.first { !it.prajurit && !it.pegawai }
        val (sx, sy) = (-20..20).flatMap { dx -> (-20..20).map { p.candi.x + dx to p.candi.y + it } }
            .filter { p.peta.sumberDi(it.first, it.second) == Sumber.KAYU }
            .minByOrNull { kotlin.math.hypot(it.first - w.x, it.second - w.y) }!!
        assertEquals(1, p.suruhKumpul(listOf(w), sx, sy))
        val (x1, y1) = letak(p, JenisBangunan.RUMAH)
        val satu = p.suruhBangun(p.saya, JenisBangunan.RUMAH, x1, y1, emptyList())!!
        val (x2, y2) = letak(p, JenisBangunan.RUMAH)
        val dua = p.suruhBangun(p.saya, JenisBangunan.RUMAH, x2, y2, emptyList())!!
        assertEquals(1, p.suruhLanjutkan(listOf(w), satu))
        assertEquals(null, w.tugas)
        var lama = 0
        while (!(satu.selesai && dua.selesai) && lama++ < 4000) p.perbarui(0.05f)
        assertTrue(satu.selesai && dua.selesai, "${satu.kemajuan} ${dua.kemajuan}")
        repeat(20) { p.perbarui(0.05f) }
        assertEquals(Sumber.KAYU, w.tugas)
        assertEquals(null, w.proyek)
    }

    @Test fun perintahBaruMenghapusIngatanPekerjaanSemula() {
        val p = baru()
        val w = p.warga.first { !it.prajurit && !it.pegawai }
        w.tugas = Sumber.BATU
        val (x, y) = letak(p, JenisBangunan.RUMAH)
        val b = p.suruhBangun(p.saya, JenisBangunan.RUMAH, x, y, listOf(w))!!
        assertEquals(Sumber.BATU, w.semulaTugas)
        p.batalkan(w)
        assertEquals(null, w.semulaTugas)
        assertTrue(!b.selesai)
    }

    @Test fun wargaBisaDikerahkanKeSumberTanpaDipilih() {
        val p = baru()
        val (x, y) = p.sumberKota(PEMAIN, Sumber.KAYU)!!
        val menganggur = p.calonPengumpul(PEMAIN, Sumber.KAYU, true).size
        assertTrue(menganggur > 0)
        assertTrue(p.kerahkan(PEMAIN, x, y, true))
        assertEquals(menganggur - 1, p.calonPengumpul(PEMAIN, Sumber.KAYU, true).size)
        // Yang sudah menebang tidak dihitung sebagai calon dialihkan ke kayu.
        assertTrue(p.calonPengumpul(PEMAIN, Sumber.KAYU, false).isEmpty())
        val (bx, by) = p.sumberKota(PEMAIN, Sumber.MAKANAN)!!
        assertTrue(p.kerahkan(PEMAIN, bx, by, false))
        assertEquals(1, p.warga.count { it.tugas == Sumber.MAKANAN })
        assertEquals(0, p.warga.count { it.tugas == Sumber.KAYU })
    }
}
