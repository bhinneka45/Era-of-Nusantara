package id.aon.inti

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Lawan komputer. Berpikir sekali sedetik, memakai perintah yang sama dengan pemain:
 * mengumpulkan, membangun, melatih, lalu menyerang bergelombang.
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
        pekerjakan()
        latih()
        serbu()
    }

    private fun menganggur(w: Warga) =
        !w.prajurit && w.tugas == null && w.proyek == null && w.incaran == null && !w.berjalan

    private fun ada(jenis: JenisBangunan) = s.gedung.any { it.jenis == jenis && !it.runtuh }

    private fun dirikan() {
        // Fondasi yang ditinggalkan dikerjakan lagi.
        for (b in s.gedung) {
            if (b.selesai || b.runtuh || s.unit.any { it.proyek === b }) continue
            permainan.suruhLanjutkan(tukang(b.x, b.y), b)
        }
        if (s.gedung.any { !it.selesai && !it.runtuh }) return
        val jenis = when {
            !ada(JenisBangunan.BARAK) -> JenisBangunan.BARAK
            s.kapasitas - s.terisi <= 2 && s.kapasitas < Permainan.KAPASITAS_MAKS -> JenisBangunan.RUMAH
            else -> return
        }
        if (s.stok[Sumber.KAYU.ordinal] < jenis.kayu || s.stok[Sumber.BATU.ordinal] < jenis.batu) return
        val (x, y) = lahan(jenis) ?: return
        permainan.suruhBangun(s, jenis, x, y, tukang(x, y))
    }

    private fun tukang(x: Int, y: Int) = s.unit.filter { !it.prajurit && it.incaran == null }
        .sortedBy { hypot(it.x - x, it.y - y) }.take(2)

    /** Letak sah terdekat dengan candi. */
    private fun lahan(jenis: JenisBangunan): Pair<Int, Int>? {
        for (r in 4..16) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) != r) continue
            if (permainan.bisaBangun(jenis, s.candi.x + dx, s.candi.y + dy)) return s.candi.x + dx to s.candi.y + dy
        }
        return null
    }

    private fun pekerjakan() {
        for (w in s.unit) {
            if (!menganggur(w)) continue
            // Sumber yang paling sedikit pekerjanya dibanding kebutuhannya didahulukan.
            val urut = Sumber.values().sortedBy { j ->
                (s.unit.count { it.tugas == j } + 1f) / butuh(j)
            }
            for (j in urut) {
                val (x, y) = permainan.cariSumber(s, j) ?: continue
                if (permainan.suruhKumpul(listOf(w), x, y) > 0) break
            }
        }
    }

    private fun butuh(j: Sumber) = when (j) {
        Sumber.MAKANAN -> 4f
        Sumber.KAYU -> 3f
        Sumber.EMAS -> 2f
        Sumber.BATU -> if (!ada(JenisBangunan.BARAK) && s.stok[Sumber.BATU.ordinal] < 50) 2f else 0.3f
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
    }
}
