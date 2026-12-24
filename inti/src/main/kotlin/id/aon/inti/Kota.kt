package id.aon.inti

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/** Penghuni yang tidak bekerja dan tidak memakai jatah tempat tinggal. */
enum class Jiwa { PEREMPUAN, ANAK }

enum class Kegiatan { DIAM, MENCUCI, MENYAPU, BERMAIN }

/** Perempuan atau anak-anak di sekitar rumah. Tidak ikut disimpan; dibuat ulang saat dimuat. */
class Insan internal constructor(val jenis: Jiwa, val pihak: Int, var x: Float, var y: Float) {
    var arah = 1
        internal set
    var tempuh = 0f
        internal set
    var kegiatan = Kegiatan.DIAM
        internal set
    /** Lama sejak kegiatan dimulai, untuk animasi. */
    var lama = 0f
        internal set
    /** Sudah masuk rumah untuk tidur: tidak tampak. */
    var tidur = false
        internal set
    val berjalan get() = jalur.isNotEmpty()
    internal val jalur = ArrayDeque<Pair<Float, Float>>()
    internal var rehat = 0f
}

/** Obor batu kecil di tepi jalan; dinyalakan warga yang berkeliling di malam hari. */
class Obor internal constructor(val x: Float, val y: Float, val pihak: Int) {
    var nyala = false
        internal set
    internal var dipesan = false
}

/** Kehidupan kota: perempuan, anak-anak, jalan tanah dari candi, dan obor batu. */
internal class Kota(private val peta: Peta, private val pencari: Jalur) {
    val insan = ArrayList<Insan>()
    val obor = ArrayList<Obor>()
    /** Petak jalan, menurut urutan terbentuknya. */
    val jalan = LinkedHashSet<Int>()

    private val acak = Random(29)
    private val rute = HashMap<Bangunan, List<Int>>()
    private val antreanObor = ArrayDeque<Obor>()
    private var jedaJalan = 0f
    private var jedaObor = 0f

    fun majukan(pihak: List<Pihak>, detik: Float, malam: Boolean) {
        for (s in pihak) aturPenghuni(s)
        for (i in insan) hidup(pihak[i.pihak], i, detik, malam)
        jedaJalan += detik
        while (jedaJalan >= DETIK_JALAN) {
            jedaJalan -= DETIK_JALAN
            for (s in pihak) bangunJalan(s)
        }
        jedaObor += detik
        while (jedaObor >= DETIK_OBOR) {
            jedaObor -= DETIK_OBOR
            antreanObor.removeFirstOrNull()?.let { pasang(it) }
        }
        if (!malam) for (o in obor) { o.nyala = false; o.dipesan = false }
    }

    /** Langsung jadi, untuk permainan yang dipulihkan dari simpanan. */
    fun seketika(pihak: List<Pihak>) {
        for (s in pihak) while (bangunJalan(s)) Unit
        while (antreanObor.isNotEmpty()) pasang(antreanObor.removeFirst())
    }

    /** Petak kosong di sisi bangunan; sisi pintu (+x) diutamakan. */
    fun pintu(b: Bangunan): Int? {
        for ((dx, dy) in listOf(b.setengahX + 1 to 0, 0 to b.setengahY + 1, -b.setengahX - 1 to 0, 0 to -b.setengahY - 1)) {
            if (peta.bisaDilalui(b.x + dx, b.y + dy)) return (b.y + dy) * peta.lebar + b.x + dx
        }
        return null
    }

    /** Rumah-rumah yang berdiri; sebelum ada rumah, semua tinggal di sekitar candi. */
    fun rumah(s: Pihak): List<Bangunan> =
        s.gedung.filter { it.jenis == JenisBangunan.RUMAH && it.selesai && !it.runtuh }.ifEmpty { listOf(s.candi) }

    private fun aturPenghuni(s: Pihak) {
        if (s.candi.runtuh) return
        val rumah = rumah(s)
        for (jenis in Jiwa.values()) {
            val ingin = minOf(MAKS_JIWA, rumah.size + if (jenis == Jiwa.ANAK) 2 else 1)
            var ada = insan.count { it.pihak == s.nomor && it.jenis == jenis }
            while (ada < ingin) {
                val t = pintu(rumah[ada % rumah.size]) ?: break
                insan.add(Insan(jenis, s.nomor, t % peta.lebar + 0.5f, t / peta.lebar + 0.5f))
                ada++
            }
        }
    }

    private fun hidup(s: Pihak, i: Insan, detik: Float, malam: Boolean) {
        val rumah = rumah(s)
        val milik = rumah[insan.indexOf(i) % rumah.size]
        i.lama += detik
        if (!malam && i.tidur) { i.tidur = false; i.rehat = acak.nextFloat() * 3 }
        if (i.tidur) return
        if (i.jalur.isNotEmpty()) {
            var sisa = detik * if (i.jenis == Jiwa.ANAK) 1.4f else 1f
            while (sisa > 0f && i.jalur.isNotEmpty()) {
                val (tx, ty) = i.jalur.first()
                val jarak = hypot(tx - i.x, ty - i.y)
                if (jarak > 0.001f) i.arah = (atan2(ty - i.y, tx - i.x) / (Math.PI / 4)).roundToInt().mod(8)
                i.tempuh += minOf(jarak, sisa)
                if (jarak <= sisa) { i.x = tx; i.y = ty; i.jalur.removeFirst(); sisa -= jarak }
                else { i.x += (tx - i.x) / jarak * sisa; i.y += (ty - i.y) / jarak * sisa; sisa = 0f }
            }
            if (i.jalur.isEmpty()) {
                i.lama = 0f
                i.kegiatan = when {
                    malam -> Kegiatan.DIAM
                    i.jenis == Jiwa.ANAK -> Kegiatan.BERMAIN
                    acak.nextBoolean() -> Kegiatan.MENCUCI
                    else -> Kegiatan.MENYAPU
                }
                i.rehat = if (i.jenis == Jiwa.ANAK) 2f + acak.nextFloat() * 3 else 7f + acak.nextFloat() * 6
            }
            return
        }
        if (malam) {
            val t = pintu(milik)
            val di = floor(i.y).toInt() * peta.lebar + floor(i.x).toInt()
            if (t == null || t == di || !pergi(i, t)) { i.tidur = true; i.kegiatan = Kegiatan.DIAM }
            return
        }
        i.rehat -= detik
        if (i.rehat > 0f) return
        repeat(8) {
            val x = milik.x + acak.nextInt(-4, 5)
            val y = milik.y + acak.nextInt(-4, 5)
            if (peta.bisaDilalui(x, y) && s.gedung.none { !it.runtuh && abs(x - it.x) <= it.setengahX && abs(y - it.y) <= it.setengahY }) {
                if (pergi(i, y * peta.lebar + x)) return
            }
        }
        i.rehat = 2f
    }

    private fun pergi(i: Insan, t: Int): Boolean {
        val awal = floor(i.y).toInt() * peta.lebar + floor(i.x).toInt()
        if (pencari.nomorDaratan(awal) != pencari.nomorDaratan(t)) return false
        val jalur = pencari.cari(awal, t)
        if (jalur.isEmpty()) return false
        for (p in jalur) i.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
        i.kegiatan = Kegiatan.DIAM
        return true
    }

    /** Menambah satu petak jalan menuju bangunan yang belum terhubung. false bila sudah semua. */
    private fun bangunJalan(s: Pihak): Boolean {
        if (s.candi.runtuh) return false
        val asal = pintu(s.candi) ?: return false
        for (b in s.gedung) {
            if (b.jenis == JenisBangunan.CANDI || !b.selesai || b.runtuh) continue
            val sudah = rute[b]
            val r = sudah ?: run {
                val t = pintu(b) ?: return@run null
                if (pencari.nomorDaratan(t) != pencari.nomorDaratan(asal)) return@run null
                (listOf(asal) + pencari.cari(asal, t)).also { rute[b] = it }
            } ?: continue
            val baru = r.firstOrNull { it !in jalan }
            if (baru != null) {
                jalan.add(baru)
                if (r.all { it in jalan }) rencanakanObor(s, r)
                return true
            }
        }
        return false
    }

    /** Obor tiap lima petak di tepi rute, ditambah satu di ujungnya. */
    private fun rencanakanObor(s: Pihak, r: List<Int>) {
        for (k in r.indices) {
            if (k % 5 != 2 && k != r.lastIndex) continue
            val x = r[k] % peta.lebar
            val y = r[k] / peta.lebar
            val sebelum = r[maxOf(0, k - 1)]
            // Di tepi jalan, tegak lurus arah jalan.
            val datar = sebelum / peta.lebar == y
            antreanObor.add(Obor(x + if (datar) 0.5f else 0.92f, y + if (datar) 0.92f else 0.5f, s.nomor))
        }
    }

    private fun pasang(o: Obor) {
        if (obor.count { it.pihak == o.pihak } >= MAKS_OBOR) return
        if (obor.any { hypot(it.x - o.x, it.y - o.y) < 2.5f }) return
        obor.add(o)
    }

    companion object {
        /** Selang tiap petak jalan baru. */
        const val DETIK_JALAN = 1.5f
        const val DETIK_OBOR = 6f
        const val MAKS_OBOR = 24
        const val MAKS_JIWA = 8
    }
}
