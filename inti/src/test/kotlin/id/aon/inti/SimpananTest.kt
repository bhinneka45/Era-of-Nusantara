package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals

class SimpananTest {
    private val kamera = floatArrayOf(10f, 20f, 40f)
    private fun baru() = Permainan(Sumatera.buat(), pilihan = 1, cerdas = true)

    @Test fun berkasBisaDibacaKembali() {
        val p = baru()
        repeat(300) { p.perbarui(0.1f) }
        val isi = Simpanan.baca(Simpanan.tulis(kamera, p.simpan()))!!
        assertEquals(kamera.toList(), isi.kamera.toList())
        assertEquals(p.simpan().toList(), isi.data.toList())
        assertEquals(1, isi.pilihan)
        assertEquals(p.waktu, isi.waktu)
    }

    @Test fun berkasRusakAtauVersiLainDitolak() {
        val utuh = Simpanan.tulis(kamera, baru().simpan())
        assertEquals(null, Simpanan.baca(ByteArray(0)))
        assertEquals(null, Simpanan.baca(ByteArray(200)))
        assertEquals(null, Simpanan.baca(utuh.copyOf(utuh.size - 4)))
        assertEquals(null, Simpanan.baca(Simpanan.tulis(kamera, baru().simpan().also { it[0] = 1f })))
    }

    @Test fun sisaWaktuTunasTidakDiulangDariAwal() {
        val p = Permainan(Sumatera.buat())
        val semak = (0 until p.peta.tinggi).flatMap { y -> (0 until p.peta.lebar).map { it to y } }
            .first { p.peta.sumberDi(it.first, it.second) == Sumber.MAKANAN }
        repeat(p.peta.sisaDi(semak.first, semak.second)) { p.peta.ambil(semak.first, semak.second) }
        p.perbarui(Sumber.MAKANAN.tumbuh - 10f)
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        q.perbarui(11f)
        assertEquals(Sumber.MAKANAN, q.peta.sumberDi(semak.first, semak.second))
    }
}
