package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class JalurRamaiTest {
    /** Petak lapang agak jauh dari candi, dilewati berkali-kali. */
    private fun ramaikan(p: Permainan): Int {
        for (r in 6..14) for (dy in -r..r) for (dx in -r..r) {
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != r || p.peta.medan(x, y) != Medan.DATARAN) continue
            if (!p.peta.bisaDilalui(x, y) || p.peta.sumberDi(x, y) != null) continue
            val t = y * p.peta.lebar + x
            repeat(20) { p.kota.injak(PEMAIN, t) }
            p.kota.telaahJejak(p.berpenghuni, 7f)
            if (t in p.kota.ramai[PEMAIN]) return t
        }
        error("tidak ada jalur ramai")
    }

    @Test fun petakRamaiDirencanakanJadiJalanDanTersimpan() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        val t = ramaikan(p)
        assertTrue(p.kota.calonJalan(t))
        assertTrue(p.kota.ramai[PEMAIN].size >= 2, "berupa jalur, bukan satu petak")
        p.selesaikanJalan()
        assertTrue(t in p.kota.jalan, "jalannya dibuat")
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertTrue(t in q.kota.jalan && t in q.kota.ramai[PEMAIN], "tersimpan")
        assertTrue(!q.kota.usang(t), "tidak dibongkar sesudah dimuat")
    }

    @Test fun petakJarangDilewatiTidakDijadikanJalan() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        p.kota.injak(PEMAIN, (p.candi.y + 8) * p.peta.lebar + p.candi.x + 8)
        p.kota.telaahJejak(p.berpenghuni, 7f)
        assertTrue(p.kota.ramai[PEMAIN].isEmpty())
    }
}
