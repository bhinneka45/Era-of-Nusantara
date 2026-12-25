package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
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
            p.perbarui(0.05f)
            periksa(p)
            maju(p, 60f)
            periksa(p)
        }
        assertTrue(menimpa > 0, "tidak ada bangunan yang bisa menimpa jalan")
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
}
