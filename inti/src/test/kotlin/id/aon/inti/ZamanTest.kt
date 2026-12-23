package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ZamanTest {
    private fun baru() = Permainan(Sumatera.buat())
    private fun maju(p: Permainan, detik: Int) = repeat(detik * 10) { p.perbarui(0.1f) }
    private fun modali(p: Permainan) {
        p.pihak[PEMAIN].stok[Sumber.MAKANAN.ordinal] = 1000
        p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal] = 500
    }

    @Test fun naikZamanDibayarLaluMenguatkanUnit() {
        val p = baru()
        assertEquals("Makanan kurang (perlu 300)", p.alasanTidakBisaNaik())
        assertTrue(!p.naikZaman())
        modali(p)
        val w = p.warga.first()
        assertTrue(p.naikZaman())
        assertEquals(700, p.stok(Sumber.MAKANAN))
        assertEquals(400, p.stok(Sumber.EMAS))
        assertTrue(p.sedangNaikZaman && !p.naikZaman())
        maju(p, 39)
        assertEquals(Zaman.WANUA, p.zaman)
        maju(p, 2)
        assertEquals(Zaman.KEDATUAN, p.zaman)
        assertEquals(30, w.nyawaPenuh)
        assertEquals(30, w.nyawa)
        assertEquals(3, w.daya)
    }

    @Test fun zamanTersimpan() {
        val p = baru()
        modali(p)
        p.naikZaman()
        maju(p, 45)
        modali(p)
        p.naikZaman()
        maju(p, 10)
        val q = baru()
        q.pulihkan(p.simpan())
        assertEquals(Zaman.KEDATUAN, q.zaman)
        assertTrue(q.sedangNaikZaman)
        assertEquals(p.kemajuanZaman, q.kemajuanZaman)
        assertEquals(p.warga.map { it.nyawa }, q.warga.map { it.nyawa })
        maju(q, 55)
        assertEquals(Zaman.KEMAHARAJAAN, q.zaman)
        assertEquals("Sudah zaman tertinggi", q.alasanTidakBisaNaik())
    }

    @Test fun komputerIkutNaikZaman() {
        val p = Permainan(Sumatera.buat(), cerdas = true)
        p.candi.nyawa = 1_000_000 // supaya permainan tidak keburu tamat
        maju(p, 800)
        assertTrue(p.zamanLawan != Zaman.WANUA, "komputer masih ${p.zamanLawan} pada ${p.waktu}")
    }

    @Test fun bunyiKerjaDicatatLaluDibuang() {
        val p = baru()
        val (x, y) = (0 until p.peta.tinggi).flatMap { y -> (0 until p.peta.lebar).map { it to y } }
            .filter { p.peta.sumberDi(it.first, it.second) == Sumber.KAYU }
            .minByOrNull { kotlin.math.abs(it.first - p.candi.x) + kotlin.math.abs(it.second - p.candi.y) }!!
        p.pilihSemua()
        p.kumpulkan(x, y)
        var tebang = 0
        repeat(300) {
            p.perbarui(0.1f)
            tebang += p.kejadian.count { it.bunyi == Bunyi.TEBANG && it.pihak == PEMAIN }
        }
        assertTrue(tebang > 0)
        p.batalPilih()
        p.pilihSemua()
        p.perintahkan(p.candi.x + 0.5f, p.candi.y + 4.5f)
        p.perbarui(0.1f)
        assertTrue(p.kejadian.none { it.bunyi == Bunyi.TEBANG && it.pihak == PEMAIN })
    }

    @Test fun robohnyaCandiBerbunyiMenang() {
        val p = baru()
        val c = p.bangunanMusuh.first()
        c.nyawa = 1
        val w = Warga(c.x + 0.5f, c.y + c.setengahY + 1.5f, true).also { p.tambah(it) }
        p.pilih(w)
        p.serang(c)
        val terdengar = mutableSetOf<Bunyi>()
        repeat(100) { p.perbarui(0.1f); p.kejadian.forEach { terdengar.add(it.bunyi) } }
        assertTrue(Bunyi.ROBOH in terdengar && Bunyi.MENANG in terdengar, "$terdengar")
    }
}
