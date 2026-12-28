package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertTrue

class AsalMainJalurRamaiTest {
    /** Di sini jalan dikerjakan tukang istana, jadi istananya harus ada. */
    private fun beriIstana(p: Permainan) {
        val s = p.pihak[PEMAIN]
        val b = Bangunan(JenisBangunan.ISTANA, s.candi.x, s.candi.y + 8, s.nomor)
        b.kemajuan = b.jenis.lamaBangun
        p.dirikan(b)
    }

    /** Petak lapang agak jauh dari candi, dilewati berkali-kali. */
    private fun ramaikan(p: Permainan): Int {
        for (r in 6..14) for (dy in -r..r) for (dx in -r..r) {
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            if (maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy)) != r || p.peta.medan(x, y) != Medan.DATARAN) continue
            if (!p.peta.bisaDilalui(x, y) || p.peta.sumberDi(x, y) != null) continue
            val t = y * p.peta.lebar + x
            repeat(20) { p.kota.injak(PEMAIN, t) }
            p.kota.telaahJejak(p.pihak, 7f)
            if (t in p.kota.ramaiMilik(p.pihak[PEMAIN])) return t
        }
        error("tidak ada jalur ramai")
    }

    @Test fun petakRamaiDirencanakanJadiJalanDanTersimpan() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        beriIstana(p)
        val t = ramaikan(p)
        assertTrue(p.kota.calonJalan(t))
        assertTrue(p.kota.ramaiMilik(p.pihak[PEMAIN]).size >= 2, "berupa jalur, bukan satu petak")
        p.selesaikanJalan()
        assertTrue(t in p.kota.jalan, "jalannya dibuat")
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        assertTrue(t in q.kota.jalan && t in q.kota.ramaiMilik(q.pihak[PEMAIN]), "tersimpan")
        assertTrue(q.kota.petakUsang(q.pihak[PEMAIN], hanya = t) == null, "tidak dibongkar sesudah dimuat")
    }

    @Test fun sungaiYangSeringDirenangiDiberiJembatanTersambung() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        beriIstana(p)
        val w = p.peta.lebar
        var t = -1
        for (r in 5..40) for (dy in -r..r) for (dx in -r..r) {
            if (t >= 0) continue
            val x = p.candi.x + dx
            val y = p.candi.y + dy
            if (p.peta.medan(x, y) != Medan.SUNGAI || y * w + x in p.kota.jalan) continue
            repeat(20) { p.kota.injak(PEMAIN, y * w + x) }
            p.kota.telaahJejak(p.pihak, 7f)
            if (y * w + x in p.kota.ramaiMilik(p.pihak[PEMAIN])) t = y * w + x
        }
        assertTrue(t >= 0, "tidak ada jembatan")
        val jalur = p.kota.ramaiMilik(p.pihak[PEMAIN])
        assertTrue(jalur.count { p.peta.medan(it % w, it / w) != Medan.SUNGAI } >= 2, "kedua tepi ikut")
        p.selesaikanJalan()
        assertTrue(t in p.kota.jalan && p.peta.jalanTanah[t], "jembatannya jadi")
    }

    @Test fun jalurYangLamaSepiDipangkas() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        beriIstana(p)
        val t = ramaikan(p)
        val awal = p.kota.ramaiMilik(p.pihak[PEMAIN]).size
        repeat(40) { p.kota.telaahJejak(p.pihak, 100f) }
        assertTrue(p.kota.ramaiMilik(p.pihak[PEMAIN]).size < awal, "tidak dipangkas")
        assertTrue(t !in p.kota.ramaiMilik(p.pihak[PEMAIN]), "ujungnya masih ada")
    }

    @Test fun petakJarangDilewatiTidakDijadikanJalan() {
        val p = Permainan(Sumatera.buat())
        p.perbarui(0.05f)
        beriIstana(p)
        p.kota.injak(PEMAIN, (p.candi.y + 8) * p.peta.lebar + p.candi.x + 8)
        p.kota.telaahJejak(p.pihak, 7f)
        assertTrue(p.kota.ramaiMilik(p.pihak[PEMAIN]).isEmpty())
    }
}
