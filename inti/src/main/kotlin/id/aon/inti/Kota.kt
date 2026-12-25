package id.aon.inti

import java.util.PriorityQueue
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
    /** Bangunan tiap pihak menurut urutan disambung. */
    private val urutan = HashMap<Int, ArrayList<Bangunan>>()
    private val tersambung = HashSet<Bangunan>()
    private var keadaan: List<Pair<Bangunan, Boolean>> = emptyList()
    private val antreanObor = ArrayDeque<Obor>()
    private var jedaJalan = 0f
    private var jedaObor = 0f

    fun majukan(pihak: List<Pihak>, detik: Float, malam: Boolean) {
        periksa(pihak)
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
        periksa(pihak)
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

    /**
     * Bila bangunan berubah (berdiri, jadi, atau runtuh), jaringan jalan disusun ulang: petak yang
     * tertimpa bangunan dibuang, lalu tiap bangunan disambung ke jaringan terdekat. Yang tadinya
     * sudah tersambung langsung diperbaiki, lewat rute yang sama atau memutar.
     */
    private fun periksa(pihak: List<Pihak>) {
        val kini = pihak.flatMap { s -> s.gedung.filter { !it.runtuh }.map { it to it.selesai } }
        if (kini == keadaan) return
        keadaan = kini
        val rencana = HashSet<Int>()
        for (s in pihak) susun(s, rencana)
        jalan.retainAll(rencana)
        for (s in pihak) {
            val daftar = urutan.getValue(s.nomor)
            // Sambungan lama bisa menumpang rute bangunan sebelumnya, jadi semua sampai yang terakhir dibangun.
            val akhir = daftar.indexOfLast { it in tersambung }
            for (k in 0..akhir) selesaikan(s, daftar[k])
        }
        tersambung.retainAll(rute.keys)
        obor.removeAll { o -> peta.adaBangunan(floor(o.x).toInt(), floor(o.y).toInt()) || !dekatJalan(o) }
    }

    private fun dekatJalan(o: Obor): Boolean {
        val x = floor(o.x).toInt()
        val y = floor(o.y).toInt()
        return (-1..1).any { dy -> (-1..1).any { dx -> (y + dy) * peta.lebar + x + dx in jalan } }
    }

    /** Rencana rute semua bangunan satu pihak; urutan lama dipertahankan supaya jalannya tidak berpindah-pindah. */
    private fun susun(s: Pihak, rencana: HashSet<Int>) {
        val daftar = urutan.getOrPut(s.nomor) { ArrayList() }
        for (b in daftar) rute.remove(b)
        daftar.removeAll { it.runtuh || it !in s.gedung }
        daftar.addAll(
            s.gedung.filter { it.jenis != JenisBangunan.CANDI && it.selesai && !it.runtuh && it !in daftar }
                .sortedBy { hypot((it.x - s.candi.x).toFloat(), (it.y - s.candi.y).toFloat()) },
        )
        if (s.candi.runtuh) return
        val asal = pintu(s.candi) ?: return
        val jaringan = hashSetOf(asal)
        rencana.add(asal)
        for (b in daftar) {
            val r = cariRute(b, jaringan) ?: continue
            rute[b] = r
            jaringan.addAll(r)
            rencana.addAll(r)
        }
    }

    private fun pohon(x: Int, y: Int) = peta.sumberDi(x, y) == Sumber.KAYU && peta.medan(x, y) == Medan.HUTAN

    private fun bisaJalan(x: Int, y: Int) = !peta.adaBangunan(x, y) && (peta.bisaDilalui(x, y) || pohon(x, y))

    /**
     * Rute termurah (Dijkstra) dari sisi bangunan [b] ke petak mana pun di [jaringan], diurutkan dari
     * jaringan ke bangunan. Pohon boleh ditembus bila jalan memutarnya lebih jauh; petak yang membuat
     * jalan jadi selebar dua petak dihindari.
     */
    private fun cariRute(b: Bangunan, jaringan: Set<Int>): List<Int>? {
        val w = peta.lebar
        val biaya = HashMap<Int, Float>()
        val dari = HashMap<Int, Int>()
        val antre = PriorityQueue<Pair<Float, Int>>(compareBy<Pair<Float, Int>> { it.first }.thenBy { it.second })
        fun harga(x: Int, y: Int): Float {
            val p = y * w + x
            if (p in jaringan) return 0.1f
            var h = if (pohon(x, y)) HARGA_POHON else if (p in jalan) 0.6f else 1f
            val dobel = listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1).any { (dx, dy) ->
                (y * w + x + dx) in jaringan && ((y + dy) * w + x) in jaringan && ((y + dy) * w + x + dx) in jaringan
            }
            if (dobel) h += 6f
            return h
        }
        // Kandang dan kebun berpagar hanya punya pintu di sisi +x.
        val sisi = if (b.jenis.berpagar) listOf(b.setengahX + 1 to 0)
        else listOf(b.setengahX + 1 to 0, 0 to b.setengahY + 1, -b.setengahX - 1 to 0, 0 to -b.setengahY - 1)
        for ((dx, dy) in sisi) {
            val x = b.x + dx
            val y = b.y + dy
            if (!bisaJalan(x, y)) continue
            val p = y * w + x
            biaya[p] = harga(x, y)
            antre.add(biaya.getValue(p) to p)
        }
        while (antre.isNotEmpty()) {
            val (k, p) = antre.poll()
            if (k > biaya.getValue(p)) continue
            if (p in jaringan) return generateSequence(p) { dari[it] }.toList()
            if (k > BATAS_RUTE) break
            val x = p % w
            val y = p / w
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0 || !bisaJalan(x + dx, y + dy)) continue
                val serong = dx != 0 && dy != 0
                // Serong tidak memotong sudut.
                if (serong && (!peta.bisaDilalui(x + dx, y) || !peta.bisaDilalui(x, y + dy))) continue
                val t = (y + dy) * w + x + dx
                val baru = k + harga(x + dx, y + dy) * if (serong) 1.414f else 1f
                if (baru < (biaya[t] ?: Float.MAX_VALUE)) {
                    biaya[t] = baru
                    dari[t] = p
                    antre.add(baru to t)
                }
            }
        }
        return null
    }

    /** Jadikan satu petak jalan; pohon di petak itu ditebang. */
    private fun aspal(p: Int) {
        val x = p % peta.lebar
        val y = p / peta.lebar
        if (pohon(x, y)) {
            peta.tebang(p)
            pencari.buka(p)
        }
        jalan.add(p)
    }

    private fun selesaikan(s: Pihak, b: Bangunan) {
        val r = rute[b] ?: return
        r.forEach(::aspal)
        tersambung.add(b)
        rencanakanObor(s, r)
    }

    /** Menambah satu petak jalan menuju bangunan yang belum terhubung. false bila sudah semua. */
    private fun bangunJalan(s: Pihak): Boolean {
        if (s.candi.runtuh) return false
        for (b in urutan[s.nomor] ?: return false) {
            val r = rute[b] ?: continue
            val baru = r.firstOrNull { it !in jalan }
            if (baru == null) {
                if (tersambung.add(b)) rencanakanObor(s, r)
                continue
            }
            aspal(baru)
            if (r.all { it in jalan }) selesaikan(s, b)
            return true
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
        /** Harga menembus petak berpohon, dibanding 1 untuk tanah biasa. */
        const val HARGA_POHON = 2.5f
        private const val BATAS_RUTE = 90f
        const val DETIK_OBOR = 6f
        const val MAKS_OBOR = 24
        const val MAKS_JIWA = 8
    }
}
