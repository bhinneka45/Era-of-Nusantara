package id.aon.inti

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Lawan komputer. Berpikir sekali sedetik, memakai perintah yang sama dengan pemain:
 * mengumpulkan, membangun, bertani, melatih, lalu menyerang bergelombang.
 */
internal class Komputer(private val permainan: Permainan) {
    private var jeda = 0f
    /** Prajurit yang dikumpulkan dulu sebelum menyerang; membesar tiap gelombang. */
    var besarGelombang = GELOMBANG_PERTAMA

    private val s get() = permainan.pihak[MUSUH]

    fun pikir(detik: Float) {
        jeda -= detik
        if (jeda > 0f) return
        jeda = 1f
        dirikan()
        garapLadang()
        pekerjakan()
        if (!menabung()) latih()
        serbu()
    }

    private fun menganggur(w: Warga) =
        !w.prajurit && w.tugas == null && w.proyek == null && w.incaran == null && !w.berjalan

    private fun berdiri(jenis: JenisBangunan) = s.gedung.count { it.jenis == jenis && !it.runtuh }

    private fun dirikan() {
        // Fondasi yang ditinggalkan dikerjakan lagi.
        for (b in s.gedung) {
            if (b.selesai || b.runtuh || s.unit.any { it.proyek === b }) continue
            permainan.suruhLanjutkan(tukang(b.x, b.y), b)
        }
        if (s.gedung.any { !it.selesai && !it.runtuh }) return
        val jenis = when {
            s.kapasitas - s.terisi <= 2 && s.kapasitas < Permainan.KAPASITAS_MAKS -> JenisBangunan.RUMAH
            berdiri(JenisBangunan.BARAK) == 0 && s.stok[Sumber.BATU.ordinal] >= JenisBangunan.BARAK.batu -> JenisBangunan.BARAK
            berdiri(JenisBangunan.KEBUN) < KEBUN_DICARI -> JenisBangunan.KEBUN
            else -> return
        }
        // Sisakan kayu untuk barak begitu batunya cukup.
        if (s.stok[Sumber.KAYU.ordinal] < jenis.kayu || s.stok[Sumber.BATU.ordinal] < jenis.batu) return
        val (x, y) = lahan(jenis) ?: return
        permainan.suruhBangun(s, jenis, x, y, tukang(x, y))
    }

    private fun tukang(x: Int, y: Int) = s.unit.filter { !it.prajurit && it.incaran == null && it.ladang == null }
        .sortedBy { hypot(it.x - x, it.y - y) }.take(2)

    /** Letak sah terdekat dengan candi. */
    private fun lahan(jenis: JenisBangunan): Pair<Int, Int>? {
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) != r) continue
            if (permainan.bisaBangun(jenis, s.candi.x + dx, s.candi.y + dy)) return s.candi.x + dx to s.candi.y + dy
        }
        return null
    }

    /** Ladang tanpa penggarap diberi satu warga. */
    private fun garapLadang() {
        for (b in s.gedung) {
            if (!b.selesai || b.runtuh || b.jenis.panen <= 0f || s.unit.any { it.ladang === b }) continue
            val w = s.unit.filter { !it.prajurit && it.ladang == null && it.proyek == null && it.incaran == null }
                .minByOrNull { hypot(it.x - b.x, it.y - b.y) } ?: return
            permainan.suruhGarap(listOf(w), b)
        }
    }

    private fun pekerjakan() {
        for (w in s.unit) {
            if (!menganggur(w)) continue
            // Sumber yang paling sedikit pekerjanya dibanding kebutuhannya didahulukan.
            val urut = Sumber.values().sortedBy { j ->
                (s.unit.count { it.tugas == j && it.ladang == null } + 1f) / butuh(j)
            }
            for (j in urut) {
                val (x, y) = permainan.cariSumber(s, j) ?: continue
                if (permainan.suruhKumpul(listOf(w), x, y) > 0) break
            }
        }
    }

    private fun butuh(j: Sumber) = when (j) {
        Sumber.MAKANAN -> if (berdiri(JenisBangunan.KEBUN) < KEBUN_DICARI) 3f else 1f
        Sumber.KAYU -> 3f
        Sumber.EMAS -> 2f
        Sumber.BATU -> if (berdiri(JenisBangunan.BARAK) == 0 && s.stok[Sumber.BATU.ordinal] < 50) 2f else 0.3f
    }

    /**
     * Naik zaman begitu waktunya tiba dan uangnya cukup. true = latihan ditahan dulu supaya
     * terkumpul, hanya bila pasukan sudah cukup untuk bertahan.
     */
    private fun menabung(): Boolean {
        val saatnya = when (s.zaman) {
            Zaman.WANUA -> permainan.waktu >= SAAT_KEDATUAN
            Zaman.KEDATUAN -> permainan.waktu >= SAAT_KEMAHARAJAAN
            Zaman.KEMAHARAJAAN -> false
        }
        if (!saatnya || s.naik >= 0f) return false
        return !permainan.naikZaman(s) && s.unit.count { it.prajurit } >= PENJAGA_SAAT_MENABUNG
    }

    private fun latih() {
        val jumlahWarga = s.unit.count { !it.prajurit } + s.candi.antrean
        if (jumlahWarga < WARGA_DICARI && s.candi.antrean == 0) permainan.latih(s.candi)
        for (b in s.gedung) if (b.jenis == JenisBangunan.BARAK && b.antrean < 2) permainan.latih(b)
    }

    private fun serbu() {
        val pemain = permainan.pihak[PEMAIN]
        val siaga = s.unit.filter { it.prajurit && !it.menyerbu }
        if (permainan.waktu >= SERANG_PERTAMA && siaga.size >= besarGelombang) {
            siaga.forEach { it.menyerbu = true }
            besarGelombang = minOf(GELOMBANG_TERBESAR, besarGelombang + 2)
        }
        for (w in s.unit) {
            if (!w.menyerbu || w.incaran != null || w.incaranGedung != null) continue
            val sasaran = pemain.gedung.filter { !it.runtuh }.minByOrNull { hypot(it.x - w.x, it.y - w.y) }
                ?: continue
            permainan.suruhSerang(listOf(w), null, sasaran)
            w.menyerbu = true
        }
    }

    companion object {
        /** Detik permainan sebelum serangan pertama boleh berangkat. */
        const val SERANG_PERTAMA = 420f
        const val GELOMBANG_PERTAMA = 5
        const val GELOMBANG_TERBESAR = 12
        const val WARGA_DICARI = 12
        const val KEBUN_DICARI = 3
        const val SAAT_KEDATUAN = 480f
        const val SAAT_KEMAHARAJAAN = 900f
        const val PENJAGA_SAAT_MENABUNG = 6
    }
}
