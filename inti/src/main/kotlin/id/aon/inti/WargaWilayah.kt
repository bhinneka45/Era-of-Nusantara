package id.aon.inti

import kotlin.math.floor
import kotlin.math.sqrt

enum class JenisWargaWilayah { LELAKI, PEREMPUAN, ANAK }

/** Seorang penduduk wilayah vasal pada saat ini. [tempuh] = jarak yang sudah dilangkahkan, untuk bingkai jalan. */
class WargaWilayah(
    val jenis: JenisWargaWilayah, val putri: Boolean, val x: Float, val y: Float,
    val arah: Int, val berjalan: Boolean, val tempuh: Float,
)

/**
 * Penduduk wilayah vasal: hidup berkeliling di antara rumahnya. Hanya untuk layar; letaknya dihitung
 * dari jam permainan sehingga tidak perlu disimpan dan sama di semua HP.
 */
object PendudukWilayah {
    /** Lintasan mengelilingi rumah kepala wilayah, lalu turun ke lumbung; tidak menembus bangunan. */
    private val LINTASAN = listOf(
        2 to 0, 2 to 1, 1 to 2, 0 to 2, 0 to 3, -1 to 2, -2 to 1, -2 to -1, -1 to -2, 0 to -3, 1 to -2, 2 to -1,
    )
    private val SUSUNAN = listOf(
        JenisWargaWilayah.LELAKI, JenisWargaWilayah.PEREMPUAN, JenisWargaWilayah.ANAK, JenisWargaWilayah.LELAKI,
        JenisWargaWilayah.PEREMPUAN, JenisWargaWilayah.ANAK, JenisWargaWilayah.PEREMPUAN,
        // Yang menyusul selagi wilayahnya berkembang.
        JenisWargaWilayah.LELAKI, JenisWargaWilayah.ANAK, JenisWargaWilayah.PEREMPUAN, JenisWargaWilayah.LELAKI,
    )
    /** Penduduk wilayah yang baru tahap 1, dan tambahannya tiap tahap. */
    const val BANYAK = 7
    const val TAMBAH = 2

    private const val JALAN = 7f
    private const val PUTARAN = 12f

    private val PANJANG = FloatArray(LINTASAN.size) { i ->
        val (ax, ay) = LINTASAN[i]
        val (bx, by) = LINTASAN[(i + 1) % LINTASAN.size]
        sqrt(((bx - ax) * (bx - ax) + (by - ay) * (by - ay)).toFloat())
    }
    private val KELILING = PANJANG.sum()

    fun pada(k: Kampung, waktu: Float, banyak: Int = BANYAK): List<WargaWilayah> = SUSUNAN.take(banyak).mapIndexed { n, jenis ->
        val acak = Peta.acak(k.x + n * 7, k.y + n * 13)
        val cepat = if (jenis == JenisWargaWilayah.ANAK) 0.8f else 0.5f
        val t = waktu + acak % 97 / 8f
        val putaran = floor(t / PUTARAN)
        val sisa = t - putaran * PUTARAN
        val berjalan = sisa < JALAN
        val tempuh = (putaran * JALAN + minOf(sisa, JALAN)) * cepat
        val maju = n % 2 == 0
        var s = (n * KELILING / banyak + if (maju) tempuh else -tempuh) % KELILING
        if (s < 0) s += KELILING
        var i = 0
        while (i < LINTASAN.size - 1 && s > PANJANG[i]) s -= PANJANG[i++]
        val (ax, ay) = LINTASAN[i]
        val (bx, by) = LINTASAN[(i + 1) % LINTASAN.size]
        val bagian = (s / PANJANG[i]).coerceIn(0f, 1f)
        val arah = if (maju) arahKe((bx - ax).toFloat(), (by - ay).toFloat()) else arahKe((ax - bx).toFloat(), (ay - by).toFloat())
        WargaWilayah(
            jenis, acak / 101 % 2 == 0,
            k.x + 0.5f + ax + (bx - ax) * bagian, k.y + 0.5f + ay + (by - ay) * bagian,
            arah, berjalan, tempuh,
        )
    }
}

/** Penduduk yang sedang di luar rumah: kosong pada malam hari dan selagi wilayahnya diserang. */
fun Permainan.pendudukWilayah(i: Int): List<WargaWilayah> =
    statusKampung(i).let { s ->
        if (malam || s.diserang) emptyList()
        else PendudukWilayah.pada(peta.kampung[i], waktu, PendudukWilayah.BANYAK + (s.tahap - 1) * PendudukWilayah.TAMBAH)
    }

enum class KegiatanKerja { PERGI, KERJA, PULANG, TARUH }

/** Warga yang mengumpulkan hasil wilayahnya. [tempuh] untuk bingkai jalan, [lama] untuk bingkai kerja. */
class PekerjaWilayah(val x: Float, val y: Float, val arah: Int, val kegiatan: KegiatanKerja, val tempuh: Float, val lama: Float)

/**
 * Satu tempat kerja: warga berangkat dari ([dariX], [dariY]), bekerja di petak ([x], [y]) menghadap
 * petak sumber ([sumberX], [sumberY]). [alami] = false bila tidak ada sumbernya di sekitar, jadi
 * hasilnya ditumpuk di petak sumber itu.
 */
class TempatKerja(val dariX: Int, val dariY: Int, val x: Int, val y: Int, val sumberX: Int, val sumberY: Int, val alami: Boolean)

/** Letak sawah wilayah penghasil makanan: petak tengahnya, masing-masing 3 x 3. */
fun Permainan.sawahWilayah(i: Int): List<Pair<Int, Int>> {
    val k = peta.kampung[i]
    if (k.hasil != Sumber.MAKANAN) return emptyList()
    val banyak = if (statusKampung(i).tahap >= 2) 2 else 1
    return listOf(-5 to 4, 5 to 4, 5 to -4, -5 to -4, 0 to 7, 7 to 1, -7 to 0, 1 to -7)
        .map { (dx, dy) -> k.x + dx to k.y + dy }
        .filter { (cx, cy) ->
            (cy - 1..cy + 1).all { y ->
                (cx - 1..cx + 1).all { x ->
                    peta.bisaDilalui(x, y) && !peta.adaBangunan(x, y) && peta.sumberDi(x, y) == null && !peta.jalanTanah[y * peta.lebar + x]
                }
            }
        }.take(banyak)
}

/** Petak di depan rumah tempat hasil dibawa pulang. */
private val PANGKAL = listOf(1 to 4, -1 to 4, 2 to 1, -2 to 1, 2 to -1, -2 to -1, 1 to -3, -1 to -3)
private const val JARI_KERJA = 14

/** Garis lurus antara dua petak tidak menembus air, pohon, atau bangunan. */
private fun Permainan.lempang(ax: Int, ay: Int, bx: Int, by: Int): Boolean {
    val n = maxOf(1, (hypot((bx - ax).toFloat(), (by - ay).toFloat()) * 5).toInt())
    return (0..n).all { s ->
        peta.bisaDilalui(floor(ax + 0.5f + (bx - ax) * s / n.toFloat()).toInt(), floor(ay + 0.5f + (by - ay) * s / n.toFloat()).toInt())
    }
}

/** Tempat kerja wilayah ke-[i], sebanyak pekerjanya. Dihitung dari peta; diingat beberapa detik. */
fun Permainan.tempatKerja(i: Int): List<TempatKerja> {
    val s = statusKampung(i)
    val kunci = (waktu / 4f).toInt() * 4 + s.tahap
    ingatanKerja[i]?.let { if (it.first == kunci) return it.second }
    val k = peta.kampung[i]
    val banyak = s.tahap + 1
    fun dari(x: Int, y: Int, sx: Int, sy: Int, alami: Boolean) = PANGKAL.map { (dx, dy) -> k.x + dx to k.y + dy }
        .firstOrNull { (px, py) -> lempang(px, py, x, y) }
        ?.let { (px, py) -> TempatKerja(px, py, x, y, sx, sy, alami) }
    val hasil = ArrayList<TempatKerja>()
    if (k.hasil == Sumber.MAKANAN) {
        val petak = sawahWilayah(i).flatMap { (x, y) -> listOf(x to y, x - 1 to y, x to y + 1, x + 1 to y, x to y - 1) }
        // Bergantian antarsawah supaya tidak semua di satu petak.
        for ((x, y) in petak.indices.sortedBy { it % 5 }.map { petak[it] }) {
            if (hasil.size >= banyak) break
            dari(x, y, x, y, true)?.let { hasil.add(it) }
        }
    }
    if (hasil.size < banyak) {
        val dekat = ArrayList<Pair<Int, Int>>()
        for (y in k.y - JARI_KERJA..k.y + JARI_KERJA) for (x in k.x - JARI_KERJA..k.x + JARI_KERJA) {
            if (peta.sumberDi(x, y) == k.hasil) dekat.add(x to y)
        }
        dekat.sortBy { (x, y) -> (x - k.x) * (x - k.x) + (y - k.y) * (y - k.y) }
        for ((sx, sy) in dekat) {
            if (hasil.size >= banyak) break
            listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1).map { (dx, dy) -> sx + dx to sy + dy }
                .filter { (x, y) -> peta.bisaDilalui(x, y) && hasil.none { it.x == x && it.y == y } }
                .firstNotNullOfOrNull { (x, y) -> dari(x, y, sx, sy, true) }
                ?.let { hasil.add(it) }
        }
    }
    // Tidak ada sumbernya di sekitar: bekerja pada tumpukan di pinggir wilayah.
    for ((dx, dy) in listOf(-5 to 2, 5 to 2, 2 to 5, -5 to -2, 5 to -2, 2 to -5, -2 to 5, -2 to -5)) {
        if (hasil.size >= banyak) break
        val x = k.x + dx
        val y = k.y + dy
        val sx = x + if (dx < 0) -1 else 1
        if (peta.bisaDilalui(x, y) && peta.bisaDilalui(sx, y)) dari(x, y, sx, y, false)?.let { hasil.add(it) }
    }
    ingatanKerja[i] = kunci to hasil
    return hasil
}

private const val LAJU_KERJA = 0.6f
private const val LAMA_KERJA = 7f
private const val LAMA_TARUH = 1.5f

/** Pekerja wilayah ke-[i] saat ini: berangkat, bekerja, lalu membawa pulang. Libur malam hari dan saat diserang. */
fun Permainan.pekerjaWilayah(i: Int): List<PekerjaWilayah> {
    if (malam || statusKampung(i).diserang) return emptyList()
    return tempatKerja(i).mapIndexed { n, t ->
        val dx = (t.x - t.dariX).toFloat()
        val dy = (t.y - t.dariY).toFloat()
        val jarak = hypot(dx, dy)
        val jalan = maxOf(0.5f, jarak / LAJU_KERJA)
        val putaran = jalan * 2 + LAMA_KERJA + LAMA_TARUH
        val geser = waktu + n * 5.3f + Peta.acak(t.dariX + n, t.dariY) % 50 / 10f
        val ke = floor(geser / putaran)
        var s = geser - ke * putaran
        val kegiatan: KegiatanKerja
        val maju: Float
        if (s < jalan) {
            kegiatan = KegiatanKerja.PERGI; maju = s / jalan
        } else if (s < jalan + LAMA_KERJA) {
            kegiatan = KegiatanKerja.KERJA; maju = 1f; s -= jalan
        } else if (s < jalan * 2 + LAMA_KERJA) {
            kegiatan = KegiatanKerja.PULANG; maju = 1f - (s - jalan - LAMA_KERJA) / jalan
        } else {
            kegiatan = KegiatanKerja.TARUH; maju = 0f; s -= jalan * 2 + LAMA_KERJA
        }
        val arah = when (kegiatan) {
            KegiatanKerja.PERGI -> arahKe(dx, dy)
            KegiatanKerja.KERJA -> if (t.sumberX == t.x && t.sumberY == t.y) arahKe(1f, 0f) else arahKe((t.sumberX - t.x).toFloat(), (t.sumberY - t.y).toFloat())
            else -> arahKe(-dx, -dy)
        }
        val tempuh = ke * jarak * 2 + if (kegiatan == KegiatanKerja.PULANG) jarak * (2 - maju) else jarak * maju
        PekerjaWilayah(t.dariX + 0.5f + dx * maju, t.dariY + 0.5f + dy * maju, arah, kegiatan, tempuh, s)
    }
}
