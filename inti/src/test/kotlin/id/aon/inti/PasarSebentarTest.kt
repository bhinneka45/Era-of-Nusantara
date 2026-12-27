package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class PasarSebentarTest {
    @Test fun penganggurTidakBerkumpulDiPasar() {
        val p = Permainan(Sumatera.buat(), bantuOtomatis = true)
        p.bangunGratis = true
        p.pilihSemua()
        var pasar: Bangunan? = null
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) {
            if (pasar == null) pasar = p.bangun(JenisBangunan.PASAR, p.candi.x + dx, p.candi.y + dy)
        }
        val b = pasar!!
        b.kemajuan = b.jenis.lamaBangun
        fun diPasar(w: Warga) = abs(w.x - b.x - 0.5f) < 1.5f && abs(w.y - b.y - 0.5f) < 1.5f
        val lama = HashMap<Warga, Float>()
        var terlama = 0f
        var t = 0f
        while (t < 100f) {
            p.perbarui(0.1f)
            t += 0.1f
            for (w in p.warga) if (!w.prajurit && !w.pegawai && w.tugas == null && w.proyek == null && w.ladang == null && w.jalur.isEmpty() && diPasar(w)) {
                val d = (lama[w] ?: 0f) + 0.1f
                lama[w] = d
                if (d > terlama) terlama = d
            } else lama.remove(w)
        }
        assertTrue(terlama < Permainan.DETIK_DI_PASAR + 1f, "terlalu lama di pasar: $terlama")
    }
}
