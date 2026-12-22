package id.aon.inti

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class SungaiTest {
    private val peta = Sumatera.buat()

    @Test fun tiapSungaiTersambungDariLautKeHulu() {
        for (s in Sumatera.SUNGAI) {
            fun petak(i: Int) = Sumatera.keX(s[i]).toInt() to Sumatera.keY(s[i + 1]).toInt()
            val hulu = petak(s.size - 2)
            val antre = ArrayDeque(listOf(hulu))
            val dilihat = hashSetOf(hulu)
            var sampaiLaut = false
            while (antre.isNotEmpty() && !sampaiLaut) {
                val (x, y) = antre.removeFirst()
                for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    val t = x + dx to y + dy
                    when (peta.medan(t.first, t.second)) {
                        Medan.LAUT -> sampaiLaut = true
                        Medan.SUNGAI -> if (dilihat.add(t)) antre.add(t)
                        else -> {}
                    }
                }
            }
            assertTrue(sampaiLaut, "sungai putus, hulu $hulu")
        }
    }

    @Test fun ibuKotaJauhDariSungai() {
        for (k in peta.kerajaan) for (dy in -8..8) for (dx in -8..8)
            assertTrue(peta.medan(k.x.toInt() + dx, k.y.toInt() + dy) != Medan.SUNGAI, "${k.nama} $dx,$dy")
    }

    @Test fun ibuKotaTetapBerjauhanDanSalingTerhubung() {
        val (a, b) = peta.kerajaan
        assertTrue(abs(a.x - b.x) + abs(a.y - b.y) > 50f)
        val jalur = Jalur(peta)
        fun nomor(k: Kerajaan) = jalur.nomorDaratan((k.y.toInt() + 2) * peta.lebar + k.x.toInt())
        assertTrue(nomor(a) == nomor(b) && nomor(a) >= 0)
    }
}
