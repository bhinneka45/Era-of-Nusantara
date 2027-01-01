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
}
