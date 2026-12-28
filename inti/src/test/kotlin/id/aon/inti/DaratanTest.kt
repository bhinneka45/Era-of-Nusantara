package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals

class DaratanTest {
    /** Dua penomoran sama artinya bila petak yang senomor di satu juga senomor di yang lain. */
    private fun samaDaratan(peta: Peta, a: Daratan, b: Daratan, pihak: Int, saat: String) {
        val ke = HashMap<Int, Int>()
        val balik = HashMap<Int, Int>()
        for (p in 0 until peta.lebar * peta.tinggi) {
            val x = a.nomor(p, pihak)
            val y = b.nomor(p, pihak)
            assertEquals(x < 0, y < 0, "$saat petak $p")
            if (x < 0) continue
            assertEquals(ke.getOrPut(x) { y }, y, "$saat petak $p terpisah")
            assertEquals(balik.getOrPut(y) { x }, x, "$saat petak $p menyatu")
        }
    }

    @Test fun perubahanSebagianSamaDenganMenghitungUlangSemuanya() {
        val acak = Acak(3)
        val l = 24
        val petak = Array(l * l) { if (it % l == 0 || it / l == 0 || it % l == l - 1 || it / l == l - 1) Medan.LAUT else if (acak.nextInt(5) == 0) Medan.GUNUNG else Medan.DATARAN }
        val peta = Peta(l, l, petak, emptyList())
        val d = Daratan(peta)
        val pagar = ArrayList<Pair<Int, Int>>()
        repeat(400) { n ->
            val x = 1 + acak.nextInt(l - 2)
            val y = 1 + acak.nextInt(l - 2)
            when {
                pagar.size > 60 || pagar.isNotEmpty() && acak.nextInt(3) == 0 -> {
                    val (a, b) = pagar.removeAt(acak.nextInt(pagar.size))
                    peta.lepas(a, b, 0, 0)
                    d.ubah(a, b, a, b)
                }
                peta.bisaDilalui(x, y) && !peta.adaBangunan(x, y) -> {
                    // Sebagian menjadi gerbang salah satu dari dua kerajaan.
                    peta.pasangPertahanan(x, y, true, if (acak.nextInt(4) == 0) 1 + acak.nextInt(2) else 0)
                    pagar.add(x to y)
                    d.ubah(x, y, x, y)
                }
            }
            for (pihak in 0..2) samaDaratan(peta, d, Daratan(peta), pihak, "langkah $n pihak $pihak")
        }
    }
}
