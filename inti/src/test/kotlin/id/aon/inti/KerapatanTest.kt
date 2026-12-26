package id.aon.inti

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KerapatanTest {
    private fun baru(musuh: Boolean = false) = Permainan(Sumatera.buat()).also { p ->
        if (!musuh) p.pihak[MUSUH].unit.clear()
        p.pihak[PEMAIN].zaman = Zaman.KEMAHARAJAAN
        p.pihak[PEMAIN].stok.fill(5000)
    }

    private fun maju(p: Permainan, detik: Float) = repeat((detik * 20).toInt()) { p.perbarui(0.05f) }

    /** Jarak terdekat dua orang yang sama-sama berhenti dan tampak. */
    private fun terdekat(orang: List<Warga>): Float {
        val diam = orang.filter { !it.berjalan && !it.tidur && it.nyawa > 0 }
        var d = Float.MAX_VALUE
        for (i in diam.indices) for (j in i + 1 until diam.size) d = minOf(d, hypot(diam[i].x - diam[j].x, diam[i].y - diam[j].y))
        return d
    }

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        val c = p.candi
        for (r in 4..14) for (dy in -r..r) for (dx in -r..r) {
            if (!p.bisaBangun(jenis, c.x + dx, c.y + dy)) continue
            val b = p.suruhBangun(p.pihak[PEMAIN], jenis, c.x + dx, c.y + dy, p.warga.filter { !it.prajurit })!!
            var n = 0
            while (!b.selesai && n++ < 4000) p.perbarui(0.05f)
            return b
        }
        error("tidak ada lahan")
    }

    @Test fun yangDikirimSatuPerSatuTidakMenumpuk() {
        val p = baru()
        p.warga.toList().forEach { p.pihak[PEMAIN].unit.remove(it) }
        assertEquals(10, p.tambahPasukan(JenisUnit.PRAJURIT, 10))
        val x = p.candi.x + 4.5f
        val y = p.candi.y + 4.5f
        for (w in p.warga) {
            p.pilih(w)
            assertEquals(1, p.perintahkan(x, y))
            maju(p, 3f)
        }
        maju(p, 20f)
        assertTrue(p.warga.none { it.berjalan })
        assertTrue(terdekat(p.warga) >= Kerapatan.JARAK_ORANG, "jarak ${terdekat(p.warga)}")
    }

    @Test fun yangBaruDilatihTidakMenumpukDiTitikKumpul() {
        val p = baru()
        val b = dirikan(p, JenisBangunan.BARAK)
        assertTrue(p.aturKumpul(b, p.candi.x + 4, p.candi.y + 4))
        for (l in listOf(Latihan.PRAJURIT, Latihan.PRAJURIT, Latihan.PEMANAH, Latihan.PENDEKAR)) {
            p.pihak[PEMAIN].unit.removeAll { !it.prajurit }
            assertTrue(p.latih(b, l))
        }
        maju(p, 80f)
        assertEquals(4, p.warga.count { it.prajurit })
        assertTrue(terdekat(p.warga) >= Kerapatan.JARAK_ORANG)
    }

    @Test fun yangSetitikMemisahkanDiri() {
        val p = baru()
        val w = p.warga[0]
        repeat(6) { p.tambah(Warga(w.x, w.y, JenisUnit.PRAJURIT)) }
        repeat(2) { p.tambah(Warga(w.x, w.y, JenisUnit.GAJAH)) }
        maju(p, 8f)
        assertTrue(p.warga.none { it.berjalan }, "masih mondar-mandir")
        assertTrue(terdekat(p.warga) >= Kerapatan.JARAK_ORANG, "jarak ${terdekat(p.warga)}")
        assertTrue(terdekat(p.warga.filter { it.jenis == JenisUnit.GAJAH }) >= Kerapatan.JARAK_GAJAH, "gajah menumpuk")
        val letak = p.warga.map { it.x to it.y }
        maju(p, 3f)
        assertEquals(letak, p.warga.map { it.x to it.y }, "yang sudah lapang tidak perlu pindah lagi")
    }

    @Test fun penggarapLadangTidakMenumpuk() {
        val p = baru()
        val b = dirikan(p, JenisBangunan.SAWAH)
        while (p.warga.size < 12) p.tambah(Warga(p.candi.x + 2.5f, p.candi.y + 2.5f))
        p.pilihSemua()
        assertEquals(12, p.garap(b))
        var ramai = 0
        repeat(40) {
            maju(p, 1f)
            val penggarap = p.warga.filter { it.bekerja }
            ramai = maxOf(ramai, penggarap.size)
            assertTrue(terdekat(penggarap) >= 0.45f, "jarak ${terdekat(penggarap)}")
        }
        assertTrue(ramai >= 6, "paling banyak $ramai yang menggarap bersamaan")
    }

    @Test fun pengeroyokMengepungTanpaMenumpuk() {
        val p = baru()
        val u = p.warga[0]
        p.pihak[PEMAIN].unit.clear()
        // Semua datang dari titik yang sama ke sasaran yang sama.
        val gajah = Warga(u.x + 6, u.y, JenisUnit.GAJAH, MUSUH).also { it.tingkat = 2; p.tambah(it) }
        p.pihak[MUSUH].zaman = Zaman.KEMAHARAJAAN
        gajah.nyawa = gajah.nyawaPenuh
        val regu = List(6) { Warga(u.x, u.y, JenisUnit.PRAJURIT).also(p::tambah) }
        p.suruhSerang(regu, gajah, null)
        maju(p, 5f)
        assertTrue(gajah.nyawa in 1 until gajah.nyawaPenuh)
        assertTrue(regu.count { it.menyerang } >= 4, "hanya ${regu.count { it.menyerang }} yang memukul")
        assertTrue(terdekat(regu.filter { it.menyerang }) >= 0.5f, "jarak ${terdekat(regu.filter { it.menyerang })}")
    }

    /** Dua kota ramai yang saling berperang: tidak ada pasangan yang tetap menumpuk. */
    @Test fun sepanjangPermainanTidakAdaYangMenumpukLama() {
        val p = Permainan(Sumatera.buat(), cerdas = true, kesulitan = Kesulitan.SULIT, bantuOtomatis = true)
        p.pihak[PEMAIN].stok.fill(3000)
        for (j in JenisUnit.values().drop(1)) p.tambahPasukan(j, 5)
        val lama = HashMap<Pair<Warga, Warga>, Int>()
        repeat(9 * 60 * 2) {
            repeat(10) { p.perbarui(0.05f) }
            val diam = (p.warga + p.musuh).filter { !it.berjalan && !it.tidur }
            val kini = HashSet<Pair<Warga, Warga>>()
            for (i in diam.indices) for (j in i + 1 until diam.size) {
                if (hypot(diam[i].x - diam[j].x, diam[i].y - diam[j].y) < 0.45f) kini.add(diam[i] to diam[j])
            }
            lama.keys.retainAll(kini)
            for (q in kini) {
                lama[q] = (lama[q] ?: 0) + 1
                assertTrue(lama[q]!! < 5, "menumpuk di (${q.first.x}, ${q.first.y}): ${q.first.jenis} dan ${q.second.jenis}")
            }
        }
    }
}
