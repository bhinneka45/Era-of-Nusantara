package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimpananTest {
    private val kamera = floatArrayOf(10f, 20f, 40f)
    private fun baru() = Permainan(Sumatera.buat(), pilihan = 1, cerdas = true)

    @Test fun berkasBisaDibacaKembali() {
        val p = baru()
        repeat(300) { p.perbarui(0.1f) }
        val isi = Simpanan.baca(Simpanan.tulis(kamera, p))!!
        assertEquals(kamera.toList(), isi.kamera.toList())
        assertEquals(p.simpan().toList(), isi.data.toList())
        assertEquals(listOf("melayu", "sriwijaya"), isi.susunan.peserta.map { it.kerajaan })
        assertEquals(0, isi.susunan.saya)
        assertEquals(p.waktu, isi.waktu)
    }

    @Test fun berkasRusakAtauVersiLainDitolak() {
        val utuh = Simpanan.tulis(kamera, baru())
        assertEquals(null, Simpanan.baca(ByteArray(0)))
        assertEquals(null, Simpanan.baca(ByteArray(200)))
        assertEquals(null, Simpanan.baca(utuh.copyOf(utuh.size - 4)))
        assertEquals(null, Simpanan.baca(utuh.copyOf().also { it[0] = 0 }))
    }

    @Test fun simpananVersi8MasihBisaDibuka() {
        val p = baru()
        p.perbarui(0.1f)
        val rumah = p.bangunan.first { it.jenis != JenisBangunan.CANDI }
        // Nyawa utuh menurut versi 8.
        p.candi.nyawa = 1500
        rumah.nyawa = 150
        val berkas = Simpanan.tulis(kamera, p)
        val letak = berkas.size - p.simpan().size
        // Tanda berkas lima bita, sesudahnya nomor versinya; sekali lagi di awal keadaannya.
        for (i in listOf(5, letak)) { assertEquals(18, berkas[i].toInt()); berkas[i] = 16 }
        val isi = Simpanan.baca(berkas)!!
        val q = baru()
        assertTrue(q.pulihkan(isi.data))
        assertEquals(q.candi.nyawaPenuh, q.candi.nyawa)
        assertTrue(q.bangunan.none { it.rusak })
        // Versi yang lebih lama lagi, atau yang belum dikenal, ditolak.
        for (v in listOf(14, 20)) assertEquals(null, Simpanan.baca(berkas.copyOf().also { it[5] = v.toByte() }))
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
