package id.aon.inti

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SikapTest {
    private fun baru() = Permainan(Sumatera.buat())

    private fun maju(p: Permainan, detik: Float) = repeat((detik * 20).toInt()) { p.perbarui(0.05f) }

    /** Satu prajurit pemain dan satu warga lawan sejauh [jauh] petak di tanah terbuka, jauh dari kedua kota. */
    private fun hadapkan(p: Permainan, jauh: Int, sikap: Sikap): Pair<Warga, Warga> {
        val kota = p.bangunan + p.bangunanMusuh
        for (y in 5 until p.peta.tinggi - 5) for (x in 5 until p.peta.lebar - 20) {
            if (kota.any { hypot((it.x - x).toFloat(), (it.y - y).toFloat()) < 20f }) continue
            if ((-2..jauh + 2).any { dx -> (-2..2).any { dy -> !p.peta.bisaDilalui(x + dx, y + dy) } }) continue
            val kita = Warga(x + 0.5f, y + 0.5f, true).also { p.tambah(it) }
            val lawan = Warga(x + jauh + 0.5f, y + 0.5f, false, MUSUH).also { p.tambah(it) }
            p.aturSikap(listOf(kita), sikap)
            return kita to lawan
        }
        error("tidak ada tanah lapang")
    }

    @Test fun agresifMelihatLebihJauhDaripadaNetral() {
        for ((sikap, menyerang) in listOf(Sikap.NETRAL to false, Sikap.AGRESIF_UNIT to true, Sikap.SANGAT_AGRESIF to true)) {
            val p = baru()
            val (kita, lawan) = hadapkan(p, 9, sikap)
            maju(p, 0.1f)
            assertEquals(menyerang, kita.incaran === lawan, "$sikap")
        }
    }

    @Test fun sangatDefensifTidakBeranjak() {
        val p = baru()
        val (kita, lawan) = hadapkan(p, 4, Sikap.SANGAT_DEFENSIF)
        val x = kita.x
        maju(p, 3f)
        assertEquals(x, kita.x)
        assertTrue(kita.incaran !== lawan)
    }

    @Test fun defensifKembaliKeTempatnya() {
        val p = baru()
        val (kita, lawan) = hadapkan(p, 4, Sikap.DEFENSIF)
        val x = kita.x
        maju(p, 0.2f)
        assertTrue(kita.incaran === lawan)
        // Lawannya lari jauh: tidak dikejar, ia pulang ke tempat semula.
        lawan.x += 8f
        maju(p, 8f)
        assertTrue(kita.incaran == null && kotlin.math.abs(kita.x - x) < 1f, "${kita.x} dari $x")
    }

    @Test fun agresifBangunanMendahulukanBangunan() {
        val p = baru()
        val candi = p.bangunanMusuh.first()
        val (x, y) = (4..10).flatMap { dy -> (-4..4).map { candi.x + it to candi.y + dy } }.first { p.peta.bisaDilalui(it.first, it.second) }
        val w = Warga(x + 0.5f, y + 0.5f, true).also { p.tambah(it) }
        p.aturSikap(listOf(w), Sikap.AGRESIF_BANGUNAN)
        maju(p, 0.1f)
        assertTrue(w.incaranGedung != null && w.incaran == null)
    }

    @Test fun pasukanBaruMemakaiSikapBarakDanIkutTersimpan() {
        val p = Permainan(Sumatera.buat(), modalKayu = 1000, modalMakanan = 1000)
        val b = Bangunan(JenisBangunan.BARAK, p.candi.x + 6, p.candi.y + 6, PEMAIN).also { p.dirikan(it) }
        b.sikap = Sikap.DEFENSIF
        p.pihak[PEMAIN].stok.fill(1000)
        assertTrue(p.latih(b), p.alasanTidakBisaLatih(b))
        maju(p, 60f)
        val w = p.warga.first { it.prajurit }
        assertEquals(Sikap.DEFENSIF, w.sikap)
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertEquals(Sikap.DEFENSIF, q.warga.first { it.prajurit }.sikap)
        assertEquals(Sikap.DEFENSIF, q.bangunan.first { it.jenis == JenisBangunan.BARAK }.sikap)
    }

    @Test fun siagaBersamaMengajakKawanLaluSemuaPulang() {
        val p = baru()
        val (kita, lawan) = hadapkan(p, 4, Sikap.SIAGA_BERSAMA)
        // Kawan 6 petak di belakang: lawannya di luar pandangannya sendiri.
        val kawan = Warga(kita.x, kita.y, true).also { p.tambah(it) }
        kawan.x -= 6f
        assertTrue(p.peta.bisaDilalui(kawan.x.toInt(), kawan.y.toInt()), "tanah di belakang tidak lapang")
        p.aturSikap(listOf(kawan), Sikap.SIAGA_BERSAMA)
        val asal = listOf(kita.x to kita.y, kawan.x to kawan.y)
        maju(p, 0.1f)
        assertTrue(kita.incaran === lawan && kawan.incaran === lawan, "${kita.incaran} ${kawan.incaran}")
        lawan.nyawa = 0
        maju(p, 10f)
        for ((w, a) in listOf(kita, kawan).zip(asal)) assertTrue(w.incaran == null && hypot(w.x - a.first, w.y - a.second) < 1f, "${w.x},${w.y} dari $a")
    }
}
