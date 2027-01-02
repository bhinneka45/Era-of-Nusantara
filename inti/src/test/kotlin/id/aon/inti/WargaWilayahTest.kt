package id.aon.inti

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WargaWilayahTest {
    private val peta = Nusantara.buat().also {
        Permainan(it, Susunan(listOf("sriwijaya", "melayu").map { kode -> Peserta(kode, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0))
    }

    @Test fun adaLelakiPerempuanDanAnakYangTidakMenembusBangunan() {
        for (k in peta.kampung) {
            var lalu = PendudukWilayah.pada(k, 0f)
            assertEquals(JenisWargaWilayah.values().toSet(), lalu.map { it.jenis }.toSet())
            var t = 0.1f
            while (t < 60f) {
                val kini = PendudukWilayah.pada(k, t)
                for ((a, b) in lalu.zip(kini)) {
                    assertTrue(hypot(b.x - a.x, b.y - a.y) < 0.2f)
                    assertTrue(k.bangunanDi(floor(b.x).toInt(), floor(b.y).toInt()) == null)
                    assertTrue(abs(b.x - k.x) <= Kampung.JARI && abs(b.y - k.y) <= Kampung.JARI)
                }
                lalu = kini
                t += 0.1f
            }
        }
    }

    private fun baru() = Permainan(
        Nusantara.buat(),
        Susunan(listOf("sriwijaya", "melayu").map { Peserta(it, Kendali.PENJAGA, Kesulitan.SEDANG) }, 0),
    )

    @Test fun wilayahBerkembangPelanDanTersimpan() {
        val p = baru()
        assertTrue(p.semuaStatusKampung().all { it.tahap == 1 })
        val awal = p.peta.kampung.map { it.bangunan.size }
        for (s in p.semuaStatusKampung()) s.umur = 1199.95f
        p.perbarui(0.1f)
        assertTrue(p.semuaStatusKampung().all { it.tahap == 2 })
        val tumbuh = p.peta.kampung.indices.count { p.peta.kampung[it].bangunan.size == awal[it] + 1 }
        assertTrue(tumbuh >= p.peta.kampung.size * 3 / 4, "hanya $tumbuh wilayah yang bertambah rumah")
        for (k in p.peta.kampung) for (b in k.rumahBaru) for (x in b.x - 1..b.x + 1) assertTrue(!p.peta.bisaDilalui(x, b.y))
        assertEquals(PendudukWilayah.BANYAK + PendudukWilayah.TAMBAH, p.pendudukWilayah(0).size)
        val q = baru()
        assertTrue(q.pulihkan(p.simpan()))
        assertEquals(p.peta.kampung.map { it.bangunan.size }, q.peta.kampung.map { it.bangunan.size })
        assertEquals(p.cap(), q.cap())
    }

    @Test fun wargaBekerjaMenurutHasilWilayahnya() {
        val p = baru()
        val tanpaSumber = ArrayList<String>()
        for ((i, k) in p.peta.kampung.withIndex()) {
            val tempat = p.tempatKerja(i)
            assertTrue(tempat.isNotEmpty(), "${k.nama} (${k.hasil}): tidak ada tempat kerja")
            if (tempat.none { it.alami }) tanpaSumber.add("${k.nama} ${k.hasil}")
            for (t in tempat) {
                if (t.alami && k.hasil != Sumber.MAKANAN) assertEquals(k.hasil, p.peta.sumberDi(t.sumberX, t.sumberY), k.nama)
                assertTrue(p.peta.bisaDilalui(t.x, t.y))
            }
        }
        println("tanpa sumber alami: $tanpaSumber dari ${p.peta.kampung.size}")
        val dilihat = HashSet<KegiatanKerja>()
        repeat(900) {
            p.perbarui(0.1f)
            for (o in p.pekerjaWilayah(0)) {
                dilihat.add(o.kegiatan)
                assertTrue(p.peta.bisaDilalui(floor(o.x).toInt(), floor(o.y).toInt()))
            }
        }
        assertEquals(KegiatanKerja.values().toSet(), dilihat)
    }
}
