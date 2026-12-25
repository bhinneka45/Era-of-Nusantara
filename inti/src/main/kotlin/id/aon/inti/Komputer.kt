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
    val saatKedatuan: Float,
    val saatKemaharajaan: Float,
    /** Tambahan besar gelombang sesudah tiap serangan. */
    val tambahGelombang: Int = 2,
    /** Sandbox: tidak ada unit lawan sama sekali. */
    val tanpaMusuh: Boolean = false,
    /** Menarik pasukan untuk membela kotanya saat diserang. */
    val membela: Boolean = false,
    /** Menyesuaikan jumlah pasukan dan barak dengan pasukan pemain. */
    val imbangi: Boolean = false,
    /** Sebelum ke candi, mengincar warga lalu barak. */
    val incarWarga: Boolean = false,
    /** Langsung ke candi saat pemain lengah, dan mundur saat kalah jumlah. */
    val cerdik: Boolean = false,
) {
    // Modal dan kecepatan kerja semua tingkat sama dengan pemain; bedanya hanya kecerdasan.
    MUDAH(1, "Mudah", 720f, 3, 6, 9, 2, 1, 2f, 780f, 1500f),
    SEDANG(0, "Sedang", 420f, 5, 12, 12, 3, 1, 1f, 480f, 900f, membela = true),
    SULIT(2, "Sulit", 330f, 5, 18, 18, 4, 2, 0.5f, 360f, 720f, membela = true, imbangi = true, incarWarga = true),
    SANGAT_SULIT(
        3, "Sangat Sulit", 240f, 6, 24, 20, 5, 3, 0.25f, 300f, 600f, tambahGelombang = 4,
        membela = true, imbangi = true, incarWarga = true, cerdik = true,
    ),
    SANDBOX(4, "Sandbox", Float.MAX_VALUE, 0, 0, 0, 0, 0, 1f, Float.MAX_VALUE, Float.MAX_VALUE, tanpaMusuh = true),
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
            berdiri(JenisBangunan.BARAK) < barakPerlu() && s.stok[Sumber.BATU.ordinal] >= JenisBangunan.BARAK.batu -> JenisBangunan.BARAK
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
        Sumber.BATU -> if (berdiri(JenisBangunan.BARAK) < barakPerlu() && s.stok[Sumber.BATU.ordinal] < 50) 2f else 0.3f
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

    private fun prajuritPemain() = permainan.pihak[PEMAIN].unit.filter { it.prajurit && it.nyawa > 0 }

    /** Satu barak tambahan bila pasukan pemain lebih banyak. */
    private fun barakPerlu() = tingkat.barak +
        if (tingkat.imbangi && prajuritPemain().size > s.unit.count { it.prajurit }) 1 else 0

    private fun serbu() {
        val pemain = permainan.pihak[PEMAIN]
        val musuh = prajuritPemain()
        val prajurit = s.unit.filter { it.prajurit }
        if (tingkat.membela && bela(prajurit, musuh)) return
        if (tingkat.cerdik) mundur(prajurit, musuh)
        val siaga = prajurit.filter { !it.menyerbu && !it.mundur }
        var perlu = besarGelombang
        if (tingkat.imbangi) perlu = maxOf(perlu, minOf(tingkat.gelombangTerbesar, musuh.size + 2))
        val lengah = tingkat.cerdik && siaga.size >= SERBUAN_KECIL && siaga.size > musuh.size * 2
        if (permainan.waktu >= tingkat.seranganPertama && (siaga.size >= perlu || lengah)) {
            siaga.forEach { it.menyerbu = true }
            besarGelombang = minOf(tingkat.gelombangTerbesar, besarGelombang + tingkat.tambahGelombang)
        }
        val sasaran = tahapSerangan(lengah)
        for (w in s.unit) {
            if (!w.menyerbu || w.incaran != null || w.incaranGedung != null) continue
            serbuKe(w, pemain, sasaran)
            w.menyerbu = true
        }
    }

    /**
     * Semua tingkat akhirnya mengincar candi; yang lebih cerdas melemahkan pemain dulu.
     * Dihitung dari jumlah gelombang yang sudah berangkat (tersirat di [besarGelombang]).
     */
    private fun tahapSerangan(lengah: Boolean): Sasaran {
        val gelombang = (besarGelombang - tingkat.gelombangPertama) / tingkat.tambahGelombang.coerceAtLeast(1)
        return when {
            lengah -> Sasaran.CANDI
            tingkat.incarWarga && gelombang <= 1 -> Sasaran.WARGA
            tingkat.incarWarga && gelombang == 2 -> Sasaran.BARAK
            tingkat.membela && !tingkat.incarWarga && gelombang <= 1 -> Sasaran.TERDEKAT
            else -> Sasaran.CANDI
        }
    }

    private fun serbuKe(w: Warga, pemain: Pihak, sasaran: Sasaran) {
        fun jarak(b: Bangunan) = hypot(b.x - w.x, b.y - w.y)
        if (sasaran == Sasaran.WARGA) {
            val korban = pemain.unit.filter { !it.prajurit && !it.tidur && it.nyawa > 0 }
                .minByOrNull { hypot(it.x - w.x, it.y - w.y) }
            if (korban != null) {
                permainan.suruhSerang(listOf(w), korban, null)
                return
            }
        }
        val berdiri = pemain.gedung.filter { !it.runtuh }
        val pilihan = when (sasaran) {
            Sasaran.CANDI -> pemain.candi.takeIf { !it.runtuh && permainan.bisaDidatangi(w, it) }
            Sasaran.BARAK -> berdiri.filter { it.jenis == JenisBangunan.BARAK }.minByOrNull(::jarak)
            else -> null
        }
        // Sasaran tidak ada atau terhalang: robohkan yang terdekat dulu.
        permainan.suruhSerang(listOf(w), null, pilihan ?: berdiri.minByOrNull(::jarak) ?: return)
    }

    private enum class Sasaran { TERDEKAT, WARGA, BARAK, CANDI }

    /** Prajurit pemain di dekat kota dilawan; penyerbu ditarik pulang bila penjaga kurang. true = sedang bertahan. */
    private fun bela(prajurit: List<Warga>, musuh: List<Warga>): Boolean {
        val ancaman = musuh.filter { m ->
            s.gedung.any { !it.runtuh && hypot(it.x - m.x, it.y - m.y) <= JARI_BELA }
        }
        if (ancaman.isEmpty()) return false
        val tarik = prajurit.count { !it.menyerbu } < ancaman.size
        for (w in prajurit) {
            if (w.menyerbu && !tarik) continue
            if (w.menyerbu) pulangkan(w)
            w.mundur = false
            if (w.incaran != null) continue
            val sasaran = ancaman.minByOrNull { hypot(it.x - w.x, it.y - w.y) } ?: continue
            // Yang masih jauh dari posnya pulang dulu.
            if (hypot(sasaran.x - w.posX, sasaran.y - w.posY) <= JARI_BELA &&
                hypot(w.x - w.posX, w.y - w.posY) <= JARI_BELA
            ) permainan.suruhSerang(listOf(w), sasaran, null)
        }
        return true
    }

    /** Penyerbu yang jauh kalah jumlah kembali ke kotanya. */
    private fun mundur(prajurit: List<Warga>, musuh: List<Warga>) {
        for (w in prajurit) {
            if (!w.menyerbu) continue
            val lawan = musuh.count { hypot(it.x - w.x, it.y - w.y) <= JARI_HITUNG }
            val kawan = prajurit.count { hypot(it.x - w.x, it.y - w.y) <= JARI_HITUNG }
            if (lawan >= 2 && lawan * 2 > kawan * 3) {
                pulangkan(w)
                w.mundur = true
            }
        }
    }

    private fun pulangkan(w: Warga) {
        w.menyerbu = false
        w.incaran = null
        w.incaranGedung = null
        w.jalur.clear()
    }

    companion object {
        const val PENJAGA_SAAT_MENABUNG = 6
        const val SERBUAN_KECIL = 4
        const val JARI_BELA = 12f
        const val JARI_HITUNG = 6f
    }
}
