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
            maju(120)
            // Semua sudah pulang, tetapi pintu tetap terbuka sampai ada yang merapatkannya.
            assertEquals(Pintu.PULANG, k.pintu)
            assertTrue(k.ekor.none { it.diLuar || abs(it.dx) > 1.15f || abs(it.dy) > 1f }, "$jenis tertinggal di luar")
            assertTrue(k.rapatkan())
            maju(60)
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
        repeat(1200) { p.perbarui(0.05f) }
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
        while (p.waktu < Permainan.DETIK_SIANG - 20f) p.perbarui(0.05f)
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

    @Test fun tiapBangunanPunyaKeterangan() {
        for (j in JenisBangunan.values()) assertTrue(j.keterangan.size >= 2, j.nama)
        assertEquals("Biaya: 50 kayu · dibangun 20 detik", JenisBangunan.KANDANG_AYAM.keterangan[0])
    }

    @Test fun tiapKandangPunyaBunyiSendiri() {
        val bunyi = JenisBangunan.values().mapNotNull { it.ternak?.bunyi }
        assertEquals(3, bunyi.toSet().size)
    }
}
