package id.aon.inti

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Tingkat kesulitan lawan. [kode] ikut tersimpan; 0 = SEDANG supaya simpanan lama tetap terbaca.
 * [seranganPertama] = detik permainan sebelum gelombang pertama boleh berangkat.
 */
enum class Kesulitan(
    val kode: Int,
    val nama: String,
    val seranganPertama: Float,
    val gelombangPertama: Int,
    val gelombangTerbesar: Int,
    val warga: Int,
    val kebun: Int,
    val barak: Int,
    /** Detik antara dua keputusan komputer. */
    val jedaPikir: Float,
    /** Tambahan modal tiap sumber untuk komputer. */
    val bonusModal: Int,
    val saatKedatuan: Float,
    val saatKemaharajaan: Float,
    /** Pengali kecepatan komputer mengumpulkan, membangun, dan melatih. */
    val lajuKerja: Float = 1f,
    /** Tambahan besar gelombang sesudah tiap serangan. */
    val tambahGelombang: Int = 2,
    /** Sandbox: tidak ada unit lawan sama sekali. */
    val tanpaMusuh: Boolean = false,
) {
    MUDAH(1, "Mudah", 720f, 3, 6, 9, 2, 1, 2f, 0, 780f, 1500f),
    SEDANG(0, "Sedang", 420f, 5, 12, 12, 3, 1, 1f, 0, 480f, 900f),
    SULIT(2, "Sulit", 330f, 5, 18, 18, 4, 2, 0.5f, 150, 360f, 720f),
    SANGAT_SULIT(3, "Sangat Sulit", 180f, 6, 24, 20, 6, 4, 0.25f, 600, 200f, 450f, lajuKerja = 1.7f, tambahGelombang = 4),
    SANDBOX(4, "Sandbox", Float.MAX_VALUE, 0, 0, 0, 0, 0, 1f, 0, Float.MAX_VALUE, Float.MAX_VALUE, tanpaMusuh = true),
}

/**
 * Lawan komputer. Berpikir berkala, memakai perintah yang sama dengan pemain:
 * mengumpulkan, membangun, bertani, melatih, lalu menyerang bergelombang.
 */
internal class Komputer(private val permainan: Permainan) {
    private var jeda = 0f
    /** Prajurit yang dikumpulkan dulu sebelum menyerang; membesar tiap gelombang. */
    var besarGelombang = permainan.kesulitan.gelombangPertama
    private val tingkat get() = permainan.kesulitan

    private val s get() = permainan.pihak[MUSUH]

    fun pikir(detik: Float) {
        if (tingkat.tanpaMusuh) return
        jeda -= detik
        if (jeda > 0f) return
        jeda = tingkat.jedaPikir
        // Malam hari warga beristirahat: tidak diberi pekerjaan baru.
        if (!permainan.malam) {
            dirikan()
            garapLadang()
            pekerjakan()
        }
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
            berdiri(JenisBangunan.BARAK) < tingkat.barak && s.stok[Sumber.BATU.ordinal] >= JenisBangunan.BARAK.batu -> JenisBangunan.BARAK
            berdiri(JenisBangunan.KEBUN) < tingkat.kebun -> JenisBangunan.KEBUN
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
        Sumber.MAKANAN -> if (berdiri(JenisBangunan.KEBUN) < tingkat.kebun) 3f else 1f
        Sumber.KAYU -> 3f
        Sumber.EMAS -> 2f
        Sumber.BATU -> if (berdiri(JenisBangunan.BARAK) < tingkat.barak && s.stok[Sumber.BATU.ordinal] < 50) 2f else 0.3f
    }

    /**
     * Naik zaman begitu waktunya tiba dan uangnya cukup. true = latihan ditahan dulu supaya
     * terkumpul, hanya bila pasukan sudah cukup untuk bertahan.
     */
    private fun menabung(): Boolean {
        val saatnya = when (s.zaman) {
            Zaman.WANUA -> permainan.waktu >= tingkat.saatKedatuan
            Zaman.KEDATUAN -> permainan.waktu >= tingkat.saatKemaharajaan
            Zaman.KEMAHARAJAAN -> false
        }
        if (!saatnya || s.naik >= 0f) return false
        return !permainan.naikZaman(s) && s.unit.count { it.prajurit } >= PENJAGA_SAAT_MENABUNG
    }

    private fun latih() {
        val jumlahWarga = s.unit.count { !it.prajurit } + s.candi.antrean
        if (jumlahWarga < tingkat.warga && s.candi.antrean == 0) permainan.latih(s.candi)
        for (b in s.gedung) if (b.jenis == JenisBangunan.BARAK && b.antrean < 2) permainan.latih(b)
    }

    private fun serbu() {
        val pemain = permainan.pihak[PEMAIN]
        val siaga = s.unit.filter { it.prajurit && !it.menyerbu }
        if (permainan.waktu >= tingkat.seranganPertama && siaga.size >= besarGelombang) {
            siaga.forEach { it.menyerbu = true }
            besarGelombang = minOf(tingkat.gelombangTerbesar, besarGelombang + tingkat.tambahGelombang)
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
        const val PENJAGA_SAAT_MENABUNG = 6
    }
}
