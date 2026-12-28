package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NusantaraTest {
    private val peta = Nusantara.buat()

    private fun semua(kendali: Kendali = Kendali.KOMPUTER, saya: Int = -1) =
        Susunan(DaftarKerajaan.semua.map { Peserta(it.kode, kendali, Kesulitan.SULIT) }, saya)

    @Test fun setiapKerajaanPunyaKotaDiPeta() {
        assertEquals(DaftarKerajaan.semua.map { it.kode }, peta.kerajaan.map { it.kode })
        assertEquals(DaftarKerajaan.semua.map { it.nama }, peta.kerajaan.map { it.nama })
        assertTrue(DaftarKerajaan.semua.size <= DaftarKerajaan.MAKS_PESERTA)
    }

    @Test fun kerajaanSepulauTersambungDanYangLainTidak() {
        val nomor = peta.kerajaan.associate { it.kode to peta.pulau(it.y.toInt() * peta.lebar + it.x.toInt()) }
        for (a in DaftarKerajaan.semua) for (b in DaftarKerajaan.semua) {
            assertEquals(a.pulau == b.pulau, nomor[a.kode] == nomor[b.kode], "${a.nama} dan ${b.nama}")
        }
        // Setiap pulau besar dan sedang punya kerajaan.
        val pulau = DaftarKerajaan.semua.map { it.pulau }.toSet()
        for (p in listOf("Sumatera", "Jawa", "Kalimantan", "Sulawesi", "Papua", "Bali", "Lombok", "Sumbawa", "Flores", "Sumba", "Timor", "Halmahera", "Seram")) {
            assertTrue(p in pulau, "$p kosong")
        }
    }

    @Test fun kotaTidakBerebutLahan() {
        for (a in peta.kerajaan) for (b in peta.kerajaan) if (a !== b) {
            val jarak = hypot(a.x - b.x, a.y - b.y)
            assertTrue(jarak > 2 * Permainan.JARI_KAWASAN, "${a.nama} dan ${b.nama} hanya $jarak petak")
        }
    }

    @Test fun setiapKotaLapangDanBerkecukupan() {
        val p = Permainan(Nusantara.buat(), semua())
        for (s in p.pihak) {
            assertTrue(s.unit.size >= 6, "${s.kerajaan.nama} hanya ${s.unit.size} warga")
            assertEquals(3, s.gedung.size, s.kerajaan.nama)
            for (jenis in Sumber.values()) {
                val (x, y) = p.cariSumber(s, jenis) ?: error("${s.kerajaan.nama} tanpa ${jenis.nama}")
                val jauh = hypot(x - s.kerajaan.x, y - s.kerajaan.y)
                assertTrue(jauh < 13f, "${jenis.nama} ${s.kerajaan.nama} sejauh $jauh")
            }
            val bisa = (-20..20).sumOf { dy -> (-20..20).count { dx -> p.bisaBangun(JenisBangunan.RUMAH, s.candi.x + dx, s.candi.y + dy, s.nomor) } }
            // Alun-alun memakan sekitar 40 di antaranya.
            assertTrue(bisa > 150, "${s.kerajaan.nama} hanya $bisa tempat untuk rumah")
        }
    }

    @Test fun petaSelaluSama() {
        val lain = Nusantara.buat()
        for (y in 0 until peta.tinggi) for (x in 0 until peta.lebar) {
            assertEquals(peta.medan(x, y), lain.medan(x, y))
            assertEquals(peta.sumberDi(x, y), lain.sumberDi(x, y))
        }
    }

    @Test fun sungaiBermuaraDiLaut() {
        val l = peta.lebar
        val dilihat = HashSet<Int>()
        for (y in 0 until peta.tinggi) for (x in 0 until l) {
            if (peta.medan(x, y) != Medan.SUNGAI || !dilihat.add(y * l + x)) continue
            val antre = ArrayDeque(listOf(y * l + x))
            var laut = false
            var banyak = 0
            while (antre.isNotEmpty()) {
                val p = antre.removeFirst()
                banyak++
                for (dy in -1..1) for (dx in -1..1) {
                    val a = p % l + dx
                    val b = p / l + dy
                    if (a !in 0 until l || b !in 0 until peta.tinggi) continue
                    if (peta.medan(a, b) == Medan.LAUT) laut = true
                    if (peta.medan(a, b) == Medan.SUNGAI && dilihat.add(b * l + a)) antre.add(b * l + a)
                }
            }
            assertTrue(laut, "sungai di $x,$y tidak sampai laut")
            assertTrue(banyak > 15, "sungai terputus di $x,$y")
        }
    }
}
