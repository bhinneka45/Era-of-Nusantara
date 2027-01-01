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
    )
    val BANYAK = SUSUNAN.size

    private const val JALAN = 7f
    private const val PUTARAN = 12f

    private val PANJANG = FloatArray(LINTASAN.size) { i ->
        val (ax, ay) = LINTASAN[i]
        val (bx, by) = LINTASAN[(i + 1) % LINTASAN.size]
        sqrt(((bx - ax) * (bx - ax) + (by - ay) * (by - ay)).toFloat())
    }
    private val KELILING = PANJANG.sum()

    fun pada(k: Kampung, waktu: Float): List<WargaWilayah> = SUSUNAN.mapIndexed { n, jenis ->
        val acak = Peta.acak(k.x + n * 7, k.y + n * 13)
        val cepat = if (jenis == JenisWargaWilayah.ANAK) 0.8f else 0.5f
        val t = waktu + acak % 97 / 8f
        val putaran = floor(t / PUTARAN)
        val sisa = t - putaran * PUTARAN
        val berjalan = sisa < JALAN
        val tempuh = (putaran * JALAN + minOf(sisa, JALAN)) * cepat
        val maju = n % 2 == 0
        var s = (n * KELILING / SUSUNAN.size + if (maju) tempuh else -tempuh) % KELILING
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
    if (malam || statusKampung(i).diserang) emptyList() else PendudukWilayah.pada(peta.kampung[i], waktu)
