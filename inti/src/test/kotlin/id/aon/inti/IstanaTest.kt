package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IstanaTest {
    private fun permainan() = Permainan(Sumatera.buat(), modalKayu = 1000).also {
        it.pihak[PEMAIN].stok[Sumber.BATU.ordinal] = 500
        it.pilihSemua()
    }

    private fun dirikan(p: Permainan, jenis: JenisBangunan): Bangunan {
        for (r in 3..14) for (dy in -r..r) for (dx in -r..r) {
            val b = p.bangun(jenis, p.candi.x + dx, p.candi.y + dy)
            if (b != null) return b
        }
        error("tidak ada tempat")
    }

    @Test fun istanaMemberiBuffSetelahJadiDanHanyaSatu() {
        val p = permainan()
        val s = p.pihak[PEMAIN]
        val kapasitas = s.kapasitas
        val laju = s.lajuKerja
        val b = dirikan(p, JenisBangunan.ISTANA)
        assertEquals(kapasitas, s.kapasitas)
        assertEquals("Istana hanya boleh satu", p.alasanTidakBisaBangun(JenisBangunan.ISTANA))
        b.kemajuan = b.jenis.lamaBangun
        assertEquals(kapasitas + Zaman.WANUA.pendudukIstana, s.kapasitas)
        assertTrue(s.lajuKerja > laju)
        s.zaman = Zaman.KEMAHARAJAAN
        assertEquals(kapasitas + 9, s.kapasitas)
    }

    private fun jalankan(p: Permainan, detik: Float) = repeat((detik / 0.05f).toInt()) { p.perbarui(0.05f) }

    private fun berIstana(): Permainan {
        val p = permainan()
        dirikan(p, JenisBangunan.RUMAH).let { it.kemajuan = it.jenis.lamaBangun }
        p.pilihSemua()
        dirikan(p, JenisBangunan.ISTANA).let { it.kemajuan = it.jenis.lamaBangun }
        p.batalPilih()
        return p
    }

    @Test fun pegawaiDatangTanpaMemakanTempatDanMenarikPajak() {
        val p = berIstana()
        val terisi = p.pihak[PEMAIN].terisi
        val emas = p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal]
        jalankan(p, 60f)
        assertEquals(Zaman.WANUA.pegawai, p.warga.count { it.pegawai })
        assertEquals(terisi, p.pihak[PEMAIN].terisi)
        assertTrue(p.pihak[PEMAIN].stok[Sumber.EMAS.ordinal] >= emas + Zaman.WANUA.pajak)
        p.pilihSemua()
        assertTrue(p.warga.none { it.pegawai && it.terpilih })
    }

    @Test fun malamHariPegawaiMenyalakanOborDanWargaTidakMeronda() {
        val p = berIstana()
        jalankan(p, Permainan.DETIK_SIANG + 40f)
        assertTrue(p.warga.none { !it.pegawai && it.meronda })
        assertTrue(p.obor.any { it.pihak == PEMAIN && it.nyala })
        assertTrue(p.warga.none { it.pegawai && it.tidur })
    }

    @Test fun pegawaiMenghadangLawanDiSekitarCandiDanTidakDisimpan() {
        val p = berIstana()
        jalankan(p, 40f)
        val pegawai = p.warga.first { it.pegawai }
        val lawan = Warga(pegawai.x, pegawai.y, false, MUSUH)
        p.tambah(lawan)
        jalankan(p, 20f)
        assertTrue(lawan.nyawa < lawan.nyawaPenuh)
        val q = permainan()
        q.pulihkan(p.simpan())
        assertEquals(p.warga.count { !it.pegawai }, q.warga.size)
    }
}

