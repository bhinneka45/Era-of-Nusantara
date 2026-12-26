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

enum class Kegiatan { DIAM, MENCUCI, MENYAPU, BERMAIN, MENIMBA }

/** Sumur kayu beratap di petak (x, y): tempat mencuci dan mengambil air. */
class Sumur internal constructor(val x: Int, val y: Int, val pihak: Int)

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
    /** Sedang berjalan pulang membawa kendi berisi air. */
    var membawaAir = false
        internal set
    /** Kegiatan yang dituju, dan petak air yang dihadapi sesampainya. */
    internal var niat: Kegiatan? = null
    internal var air = 0
    internal val jalur = ArrayDeque<Pair<Float, Float>>()
    internal var rehat = 0f
}

/** Obor batu kecil di persimpangan jalan dan di depan bangunan; dinyalakan pegawai istana, atau warga sebelum ada istana. */
class Obor internal constructor(val x: Float, val y: Float, val pihak: Int) {
    var nyala = false
        internal set
    internal var dipesan = false
}

/** Kehidupan kota: perempuan, anak-anak, jalan tanah dari candi, dan obor batu. */
internal class Kota(private val peta: Peta, private val pencari: Array<Jalur>) {
    val insan = ArrayList<Insan>()
    val obor = ArrayList<Obor>()
    /** Petak jalan, menurut urutan terbentuknya. */
    val jalan = LinkedHashSet<Int>()

    private val acak = Random(29)
    private val rute = HashMap<Bangunan, List<Int>>()
    /** Bangunan tiap pihak menurut urutan disambung. */
    private val urutan = HashMap<Int, List<Bangunan>>()
    /** Petak jaringan jalan yang direncanakan tiap pihak. */
    private val rencana = HashMap<Int, Set<Int>>()
    private val keadaan = HashMap<Int, List<Pair<Bangunan, Boolean>>>()
    private val banyakGedung = HashMap<Int, Int>()
    val sumur = ArrayList<Sumur>()
    /** Banyak petak jalan saat obor dan sumur terakhir ditata. */
    private var jalanDitata = -1

    fun majukan(pihak: List<Pihak>, detik: Float, malam: Boolean, petang: Boolean) {
        periksa(pihak)
        for (s in pihak) aturPenghuni(s)
        for (i in insan) hidup(pihak[i.pihak], i, detik, malam || pihak[i.pihak].berlindung)
        if (jalan.size != jalanDitata) tata(pihak)
        if (!petang) for (o in obor) { o.nyala = false; o.dipesan = false }
    }

    /** Langsung jadi, untuk permainan yang dipulihkan dari simpanan. */
    fun seketika(pihak: List<Pihak>, jalanLama: List<Int>, sumurLama: List<Sumur> = emptyList()) {
        // Jalan lama dulu, supaya rencananya mengikuti yang sudah ada.
        jalanLama.forEach(::aspal)
        periksa(pihak)
        sumur.addAll(sumurLama)
        tata(pihak)
    }

    /** Petak kosong di sisi bangunan; sisi pintu (+x) diutamakan. */
    fun pintu(b: Bangunan): Int? {
        for ((dx, dy) in listOf(b.setengahX + 1 to 0, 0 to b.setengahY + 1, -b.setengahX - 1 to 0, 0 to -b.setengahY - 1)) {
            if (peta.bisaDilalui(b.x + dx, b.y + dy) && !peta.adaBangunan(b.x + dx, b.y + dy)) return (b.y + dy) * peta.lebar + b.x + dx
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
        if (malam) { i.niat = null; i.membawaAir = false }
        if (i.tidur) return
        // Petaknya baru saja ditutup pagar: melangkah keluar.
        if (i.jalur.isEmpty() && pencari[i.pihak].nomorDaratan(petakDi(i.x, i.y)) < 0) {
            val x = floor(i.x).toInt()
            val y = floor(i.y).toInt()
            (-1..1).flatMap { dy -> (-1..1).map { dx -> x + dx to y + dy } }.firstOrNull { (a, b) -> peta.bisaDilalui(a, b, i.pihak) }
                ?.let { (a, b) -> i.jalur.add(a + 0.5f to b + 0.5f) }
        }
        // Jalan baru sampai di tempat cucian: pindah.
        if (i.kegiatan == Kegiatan.MENCUCI && petakDi(i.x, i.y) in jalan) {
            i.kegiatan = Kegiatan.DIAM
            i.rehat = 0f
        }
        if (i.jalur.isNotEmpty()) {
            val renang = peta.medan(floor(i.x).toInt(), floor(i.y).toInt()) == Medan.SUNGAI && !peta.jalanTanah[petakDi(i.x, i.y)]
            var sisa = detik * (if (i.jenis == Jiwa.ANAK) 1.4f else 1f) * when {
                renang -> 0.45f / Jalur.LAJU_JALAN
                peta.jalanTanah[petakDi(i.x, i.y)] -> 1f
                else -> 1f / Jalur.LAJU_JALAN
            }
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
                val niat = i.niat
                i.kegiatan = when {
                    malam || i.membawaAir -> Kegiatan.DIAM
                    i.jenis == Jiwa.ANAK -> Kegiatan.BERMAIN
                    // Mencuci hanya di tanah atau rumput, bukan di jalan atau calon jalan.
                    niat != null -> if (niat == Kegiatan.MENCUCI && calonJalan(petakDi(i.x, i.y))) Kegiatan.MENIMBA else niat
                    // Tanpa sumur atau sungai di dekatnya, mencuci di rumah.
                    else -> if (sumberAir(s, milik).isEmpty() && !calonJalan(petakDi(i.x, i.y)) && acak.nextBoolean()) {
                        Kegiatan.MENCUCI
                    } else Kegiatan.MENYAPU
                }
                i.niat = null
                i.membawaAir = false
                if (niat != null && !malam) {
                    // Menghadap air, sedikit merapat ke tepinya.
                    val dx = i.air % peta.lebar + 0.5f - i.x
                    val dy = i.air / peta.lebar + 0.5f - i.y
                    i.arah = (atan2(dy, dx) / (Math.PI / 4)).roundToInt().mod(8)
                    i.x += dx * 0.2f
                    i.y += dy * 0.2f
                }
                i.rehat = if (i.jenis == Jiwa.ANAK) 2f + acak.nextFloat() * 3 else 7f + acak.nextFloat() * 6
                // Tempatnya keburu diisi orang lain: langsung mencari tempat lain.
                if (!malam && terisi(s, i, petakDi(i.x, i.y))) { i.kegiatan = Kegiatan.DIAM; i.rehat = 0f }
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
        if (i.jenis == Jiwa.PEREMPUAN) {
            // Selesai menimba: kendi dibawa pulang.
            if (i.kegiatan == Kegiatan.MENIMBA) {
                val t = pintu(milik)
                if (t != null && (pergi(i, t, tanpaSungai = true) || pergi(i, t))) { i.membawaAir = true; return }
                i.kegiatan = Kegiatan.DIAM
            }
            if (acak.nextFloat() < 0.6f) {
                // Yang terdekat dari rumah, dan hanya yang bisa dicapai tanpa menyeberangi sungai.
                fun jauh(p: Pair<Int, Int>) =
                    hypot((p.first % peta.lebar - milik.x).toFloat(), (p.first / peta.lebar - milik.y).toFloat())
                val tempat = sumberAir(s, milik).sortedBy(::jauh)
                if (tempat.isNotEmpty()) {
                    val batas = jauh(tempat[0]) + 1.5f
                    val (dekat, lain) = tempat.partition { jauh(it) <= batas }
                    i.niat = if (acak.nextBoolean()) Kegiatan.MENCUCI else Kegiatan.MENIMBA
                    for ((berdiri, air) in (dekat.shuffled(acak) + lain).take(MAKS_COBA_AIR)) {
                        i.air = air
                        if (!terisi(s, i, berdiri) && pergi(i, berdiri, tanpaSungai = true)) return
                    }
                    i.niat = null
                }
            }
        }
        repeat(8) {
            val x = milik.x + acak.nextInt(-4, 5)
            val y = milik.y + acak.nextInt(-4, 5)
            if (peta.bisaDilalui(x, y) && !terisi(s, i, y * peta.lebar + x) && s.gedung.none { !it.runtuh && abs(x - it.x) <= it.setengahX && abs(y - it.y) <= it.setengahY }) {
                if (pergi(i, y * peta.lebar + x)) return
            }
        }
        i.rehat = 2f
    }

    /** Sudah ada orang lain yang berhenti di petak [t]. */
    private fun terisi(s: Pihak, i: Insan, t: Int) =
        insan.any { it !== i && !it.tidur && it.jalur.isEmpty() && petakDi(it.x, it.y) == t } ||
            s.unit.any { !it.tidur && !it.berjalan && petakDi(it.x, it.y) == t }

    private fun pergi(i: Insan, t: Int, tanpaSungai: Boolean = false): Boolean {
        val awal = floor(i.y).toInt() * peta.lebar + floor(i.x).toInt()
        val pencari = pencari[i.pihak]
        if (pencari.nomorDaratan(awal) != pencari.nomorDaratan(t)) return false
        val jalur = pencari.cari(awal, t, tanpaSungai, if (tanpaSungai) BATAS_AMBIL_AIR else Float.MAX_VALUE)
        if (jalur.isEmpty()) return false
        for (p in jalur) i.jalur.add(p % peta.lebar + 0.5f to p / peta.lebar + 0.5f)
        i.kegiatan = Kegiatan.DIAM
        return true
    }

    /**
     * Bila bangunan berubah (berdiri, jadi, atau runtuh), jaringan jalan direncanakan ulang: petak
     * yang tertimpa bangunan dibuang, lalu tiap bangunan disambung ke jaringan terdekat. Ruas yang
     * tidak lagi masuk rencana dibongkar tukang sesudah gantinya jadi ([petakUsang]).
     */
    private fun periksa(pihak: List<Pihak>) {
        val berubah = pihak.filter { s ->
            // Pagar dan menara hanya berpengaruh bila menimpa jalan yang direncanakan; gerbang boleh dilalui jalan.
            val kini = s.gedung.filter { !it.runtuh && (!it.jenis.pertahanan || it.jenis.gerbang) }.map { it to it.selesai }
            val dinding = s.gedung.size
            val tertimpa = banyakGedung[s.nomor] != dinding && rencana[s.nomor].orEmpty().any(::tertimpa)
            if (banyakGedung.put(s.nomor, dinding) != dinding) jalanDitata = -1
            (kini != keadaan[s.nomor] || tertimpa).also { if (it) keadaan[s.nomor] = kini }
        }
        if (berubah.isEmpty()) return
        for (s in pihak) {
            // Rencana pihak lain ikut disusun ulang hanya bila tertimpa bangunan baru.
            if (s !in berubah && rencana[s.nomor].orEmpty().none(::tertimpa)) continue
            jalanDitata = -1
            val tertimpa = jalan.filter(::tertimpa)
            for (p in tertimpa) hapus(p)
            susun(s)
            // Ujung jalan di depan pintu ikut digambar ulang.
            for (u in ujungJalan(s)) peta.berubah.add(u.y * peta.lebar + u.x)
        }
    }

    /** Ada bangunan di petak [p]; gerbang tidak menghalangi jalan. */
    private fun tertimpa(p: Int) = peta.adaBangunan(p % peta.lebar, p / peta.lebar) && !peta.adaGerbang(p % peta.lebar, p / peta.lebar)

    fun bisaDiaspal(p: Int) = !tertimpa(p)

    private fun hapus(p: Int) {
        jalan.remove(p)
        peta.jalanTanah[p] = false
        peta.berubah.add(p)
        jalanDitata = -1
    }

    private fun ujungJalan(s: Pihak): List<PotretJalan.Ujung> {
        if (s.candi.runtuh) return emptyList()
        val pintuCandi = pintu(s.candi)?.let { s.candi to it }
        val lain = urutan[s.nomor].orEmpty().mapNotNull { b -> rute[b]?.let { b to it.last() } }
        return (listOfNotNull(pintuCandi) + lain).filter { (b, p) -> p in jalan && !b.runtuh }.map { (b, p) ->
            val x = p % peta.lebar
            val y = p / peta.lebar
            PotretJalan.Ujung(x, y, (b.x - x).coerceIn(-1, 1), (b.y - y).coerceIn(-1, 1))
        }
    }

    fun potret(pihak: List<Pihak>) = PotretJalan(peta, jalan, pihak.flatMap(::ujungJalan))

    /**
     * Rencana rute semua bangunan satu pihak, mulai dari yang terdekat dengan candi. Jalan yang
     * sudah ada sedikit lebih murah, jadi hanya diganti bila ada jalur yang jelas lebih pendek.
     */
    private fun susun(s: Pihak) {
        for (b in urutan[s.nomor].orEmpty()) rute.remove(b)
        val daftar = s.gedung.filter { it.jenis != JenisBangunan.CANDI && !it.jenis.pertahanan && it.selesai && !it.runtuh }
            .sortedBy { hypot((it.x - s.candi.x).toFloat(), (it.y - s.candi.y).toFloat()) }
        urutan[s.nomor] = daftar
        val jaringan = HashSet<Int>()
        rencana[s.nomor] = jaringan
        if (s.candi.runtuh) return
        jaringan.add(pintu(s.candi) ?: return)
        for (b in daftar) {
            // Jalan berakhir tepat di depan pintu; sisi lain hanya bila pintunya terhalang.
            val r = cariRute(b, jaringan, sisiPintu(b))
                ?: (if (b.jenis.berpagar) null else cariRute(b, jaringan, sisiLain(b))) ?: continue
            rute[b] = r
            jaringan.addAll(r)
        }
    }

    private fun sisiPintu(b: Bangunan) = listOf(b.setengahX + 1 to 0)

    private fun sisiLain(b: Bangunan) = listOf(0 to b.setengahY + 1, -b.setengahX - 1 to 0, 0 to -b.setengahY - 1)

    /** Ruas jalan lama di wilayah [s] yang tidak lagi direncanakan; null bila tidak ada. */
    fun petakUsang(s: Pihak, lawan: Pihak?, dipesan: Set<Int> = emptySet(), hanya: Int = -1): Int? {
        if (s.candi.runtuh) return null
        val milik = rencana[s.nomor] ?: return null
        val lain = lawan?.let { rencana[it.nomor] }.orEmpty()
        fun jauh(p: Int, o: Pihak) = hypot((p % peta.lebar - o.candi.x).toFloat(), (p / peta.lebar - o.candi.y).toFloat())
        return (if (hanya in jalan) listOf(hanya) else jalan).firstOrNull {
            it !in milik && it !in lain && it !in dipesan && (lawan == null || jauh(it, s) <= jauh(it, lawan))
        }
    }

    /** Bongkar satu petak jalan lama. */
    fun bongkar(p: Int) {
        if (p in jalan) hapus(p)
    }

    private fun pohon(x: Int, y: Int) = peta.sumberDi(x, y) == Sumber.KAYU && peta.medan(x, y) == Medan.HUTAN

    private fun bisaJalan(x: Int, y: Int) = (!peta.adaBangunan(x, y) || peta.adaGerbang(x, y)) && (peta.bisaDilalui(x, y) || pohon(x, y))

    // Ruang kerja [cariRute], dipakai ulang supaya tidak tersendat saat jaringan disusun.
    private val biaya = FloatArray(peta.lebar * peta.tinggi)
    private val dari = IntArray(peta.lebar * peta.tinggi)
    private val cap = IntArray(peta.lebar * peta.tinggi)
    private var pencarian = 0

    /**
     * Rute termurah (Dijkstra) dari [sisi] bangunan [b] ke petak mana pun di [jaringan], diurutkan
     * dari jaringan ke bangunan. Pohon boleh ditembus bila jalan memutarnya lebih jauh; petak yang
     * membuat jalan jadi selebar dua petak dihindari.
     */
    private fun cariRute(b: Bangunan, jaringan: Set<Int>, sisi: List<Pair<Int, Int>>): List<Int>? {
        val w = peta.lebar
        pencarian++
        val antre = PriorityQueue<Pair<Float, Int>>(compareBy<Pair<Float, Int>> { it.first }.thenBy { it.second })
        fun ada(p: Int) = p in jaringan
        fun harga(x: Int, y: Int): Float {
            val p = y * w + x
            if (p in jaringan) return 0.1f
            var h = if (pohon(x, y)) HARGA_POHON
            // Jembatan lebih mahal daripada jalan darat, supaya sungai diseberangi seperlunya.
            else if (peta.medan(x, y) == Medan.SUNGAI) 3f else 1f
            if (p in jalan) h *= HEMAT_JALAN_LAMA
            for (dy in -1..1 step 2) for (dx in -1..1 step 2) {
                if (ada(p + dx) && ada(p + dy * w) && ada(p + dy * w + dx)) return h + 6f
            }
            return h
        }
        fun catat(p: Int, nilai: Float, asal: Int) {
            if (cap[p] == pencarian && biaya[p] <= nilai) return
            cap[p] = pencarian
            biaya[p] = nilai
            dari[p] = asal
            antre.add(nilai to p)
        }
        for ((dx, dy) in sisi) if (bisaJalan(b.x + dx, b.y + dy)) catat((b.y + dy) * w + b.x + dx, harga(b.x + dx, b.y + dy), -1)
        while (antre.isNotEmpty()) {
            val (k, p) = antre.poll()
            if (k > biaya[p]) continue
            if (p in jaringan) return generateSequence(p) { q -> dari[q].takeIf { it >= 0 } }.toList()
            if (k > BATAS_RUTE) break
            val x = p % w
            val y = p / w
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0 || !bisaJalan(x + dx, y + dy)) continue
                val serong = dx != 0 && dy != 0
                // Serong tidak memotong sudut.
                if (serong && (!peta.bisaDilalui(x + dx, y) || !peta.bisaDilalui(x, y + dy))) continue
                catat((y + dy) * w + x + dx, k + harga(x + dx, y + dy) * if (serong) 1.414f else 1f, p)
            }
        }
        return null
    }

    /** Jadikan satu petak jalan; pohon di petak itu ditebang. */
    fun aspal(p: Int) {
        val x = p % peta.lebar
        val y = p / peta.lebar
        if (pohon(x, y)) {
            peta.tebang(p)
            pencari.forEach { it.buka(p) }
        }
        // Tidak ada tunggul atau bekas semak di tengah jalan.
        peta.bersihkan(p)
        jalan.add(p)
        peta.berubah.add(p)
        peta.jalanTanah[p] = true
        peta.adaJalanTanah = true
    }

    /**
     * Petak jalan berikutnya yang perlu dibuat tukang istana, di luar yang sudah [dipesan];
     * null bila tidak ada lagi.
     */
    fun petakJalanBerikut(s: Pihak, dipesan: Set<Int> = emptySet()): Int? {
        if (s.candi.runtuh) return null
        for (b in urutan[s.nomor] ?: return null) {
            return rute[b]?.firstOrNull { it !in jalan && it !in dipesan } ?: continue
        }
        return null
    }

    /** Perempuan yang tinggal di rumah [b]; bila tidak ada, yang terdekat. */
    fun penghuni(s: Pihak, b: Bangunan): Insan? {
        val rumah = rumah(s)
        val perempuan = insan.filter { it.pihak == s.nomor && it.jenis == Jiwa.PEREMPUAN && !it.tidur }
        return perempuan.firstOrNull { rumah[insan.indexOf(it) % rumah.size] === b }
            ?: perempuan.minByOrNull { hypot(it.x - b.x, it.y - b.y) }
    }

    /** Petak jalan yang digambar tersambung dengan [p]: siku, atau serong bila tidak ada siku. */
    private fun sambungan(p: Int): List<Int> {
        val w = peta.lebar
        val hasil = ArrayList<Int>()
        for (d in intArrayOf(1, -1, w, -w)) if (p + d in jalan) hasil.add(p + d)
        for (dy in intArrayOf(-w, w)) for (dx in intArrayOf(-1, 1)) {
            if (p + dx + dy in jalan && p + dx !in jalan && p + dy !in jalan) hasil.add(p + dx + dy)
        }
        return hasil
    }

    /**
     * Jarak titik (x, y) dari garis jalan terdekat seperti tampak di layar (isometrik), dalam
     * satuan setengah lebar petak. Jalan di layar selebar [LEBAR_JALAN].
     */
    fun jarakKeJalan(x: Float, y: Float): Float {
        fun lx(a: Float, b: Float) = a - b
        fun ly(a: Float, b: Float) = (a + b) / 2
        val px = lx(x, y)
        val py = ly(x, y)
        var terdekat = Float.MAX_VALUE
        for (dy in -2..2) for (dx in -2..2) {
            val tx = floor(x).toInt() + dx
            val ty = floor(y).toInt() + dy
            val p = ty * peta.lebar + tx
            if (p !in jalan) continue
            val ax = lx(tx + 0.5f, ty + 0.5f)
            val ay = ly(tx + 0.5f, ty + 0.5f)
            terdekat = minOf(terdekat, hypot(px - ax, py - ay))
            for (n in sambungan(p)) {
                val bx = lx(n % peta.lebar + 0.5f, n / peta.lebar + 0.5f) - ax
                val by = ly(n % peta.lebar + 0.5f, n / peta.lebar + 0.5f) - ay
                val t = (((px - ax) * bx + (py - ay) * by) / (bx * bx + by * by)).coerceIn(0f, 1f)
                terdekat = minOf(terdekat, hypot(px - ax - bx * t, py - ay - by * t))
            }
        }
        return terdekat
    }

    /** Petak yang sudah atau akan menjadi jalan. */
    fun calonJalan(p: Int) = p in jalan || rencana.values.any { p in it }

    private fun petakDi(x: Float, y: Float) = floor(y).toInt() * peta.lebar + floor(x).toInt()

    private fun lowong(x: Float, y: Float): Boolean {
        val tx = floor(x).toInt()
        val ty = floor(y).toInt()
        return peta.bisaDilalui(tx, ty) && !peta.adaBangunan(tx, ty) && peta.medan(tx, ty) != Medan.SUNGAI &&
            sumur.none { it.x == tx && it.y == ty }
    }

    /** Menata sumur lalu obor menurut jalan dan bangunan sekarang. Obor yang tetap di tempat tidak padam. */
    private fun tata(pihak: List<Pihak>) {
        jalanDitata = jalan.size
        for (s in pihak) tataSumur(s)
        val baru = ArrayList<Obor>()
        fun coba(x: Float, y: Float, pemilik: Int, jarak: Float): Boolean {
            if (!lowong(x, y) || jarakKeJalan(x, y) < JARAK_TEPI || baru.any { hypot(it.x - x, it.y - y) < jarak }) return false
            baru.add(obor.firstOrNull { it.x == x && it.y == y && it.pihak == pemilik } ?: Obor(x, y, pemilik))
            return true
        }
        // Di depan tiap bangunan, di samping jalan masuknya.
        for (s in pihak) for (b in s.gedung) {
            if (!b.selesai || b.runtuh || b.jenis.pertahanan) continue
            val ujung = rute[b]?.lastOrNull() ?: pintu(b)
            val arah = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1).sortedByDescending { (dx, dy) ->
                if (ujung == null) 0 else (ujung % peta.lebar - b.x) * dx + (ujung / peta.lebar - b.y) * dy
            }
            run {
                for ((dx, dy) in arah) for (geser in floatArrayOf(0.8f, -0.8f, 1.3f, -1.3f)) {
                    val jauh = (if (dx != 0) b.setengahX else b.setengahY) + 0.85f
                    if (coba(b.x + 0.5f + dx * jauh - dy * geser, b.y + 0.5f + dy * jauh + dx * geser, s.nomor, 1f)) return@run
                }
            }
        }
        // Di persimpangan: petak jalan bercabang tiga atau lebih.
        for (p in jalan) {
            if (sambungan(p).size < 3) continue
            val cx = p % peta.lebar + 0.5f
            val cy = p / peta.lebar + 0.5f
            val pemilik = pihak.minBy { hypot(it.candi.x - cx, it.candi.y - cy) }.nomor
            if (baru.any { hypot(it.x - cx, it.y - cy) < 1.8f }) continue
            SEKITAR_SIMPANG.any { (dx, dy) -> coba(cx + dx, cy + dy, pemilik, 1.8f) }
        }
        obor.clear()
        obor.addAll(baru)
    }

    private fun tempatSumur(x: Int, y: Int): Boolean =
        peta.medan(x, y) == Medan.DATARAN && peta.bisaDilalui(x, y) && peta.sumberDi(x, y) == null &&
            y * peta.lebar + x !in jalan && (-1..1).all { dy -> (-1..1).all { dx -> !peta.adaBangunan(x + dx, y + dy) } }

    /** Sumur yang tertimpa bangunan atau jalan hilang. */
    private fun tataSumur(s: Pihak) {
        sumur.removeAll { it.pihak == s.nomor && !tempatSumur(it.x, it.y) }
    }

    /** Sumur yang dibuat tukang istana. */
    fun bangunSumur(u: Sumur) {
        if (!tempatSumur(u.x, u.y)) return
        sumur.add(u)
        jalanDitata = -1
    }

    /**
     * Tempat sumur berikutnya: satu sumur, ditambah satu tiap tiga rumah, paling banyak
     * [MAKS_SUMUR]; null bila sudah cukup atau tidak ada tempat.
     */
    fun rencanaSumur(s: Pihak): Sumur? {
        if (s.candi.runtuh) return null
        val rumah = rumah(s)
        if (sumur.count { it.pihak == s.nomor } >= minOf(MAKS_SUMUR, 1 + rumah.size / 3)) return null
        var ke = 0
        while (ke < rumah.size + 2) {
            val b = rumah[(ke++ * 3) % rumah.size]
            var pilihan: Sumur? = null
            var nilai = Float.MAX_VALUE
            for (dy in -7..7) for (dx in -7..7) {
                val x = b.x + dx
                val y = b.y + dy
                if (!tempatSumur(x, y) || calonJalan(y * peta.lebar + x) || sumur.any { hypot((it.x - x).toFloat(), (it.y - y).toFloat()) < 6f }) continue
                // Dekat rumah, sebaiknya di tepi jalan.
                val tepiJalan = (-1..1).any { a -> (-1..1).any { c -> (y + a) * peta.lebar + x + c in jalan } }
                val n = hypot(dx.toFloat(), dy.toFloat()) - if (tepiJalan) 2f else 0f
                if (n < nilai) { nilai = n; pilihan = Sumur(x, y, s.nomor) }
            }
            if (pilihan != null) return pilihan
        }
        return null
    }

    /** Tempat berdiri di tepi sumur atau sungai dekat [b], beserta petak airnya. */
    private fun sumberAir(s: Pihak, b: Bangunan): List<Pair<Int, Int>> {
        val w = peta.lebar
        val hasil = ArrayList<Pair<Int, Int>>()
        fun tepi(ax: Int, ay: Int) {
            for ((dx, dy) in listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)) {
                val x = ax + dx
                val y = ay + dy
                if (lowong(x + 0.5f, y + 0.5f)) hasil.add(y * w + x to ay * w + ax)
            }
        }
        for (u in sumur) if (u.pihak == s.nomor && hypot((u.x - b.x).toFloat(), (u.y - b.y).toFloat()) < JARI_AIR) tepi(u.x, u.y)
        for (y in b.y - JARI_AIR..b.y + JARI_AIR) for (x in b.x - JARI_AIR..b.x + JARI_AIR) {
            if (peta.medan(x, y) == Medan.SUNGAI) tepi(x, y)
        }
        return hasil
    }

    companion object {
        /** Harga menembus petak berpohon, dibanding 1 untuk tanah biasa. */
        const val HARGA_POHON = 2.5f
        /** Potongan harga petak yang sudah berupa jalan. */
        private const val HEMAT_JALAN_LAMA = 0.8f
        private const val BATAS_RUTE = 90f
        const val MAKS_SUMUR = 3
        /** Sejauh ini perempuan pergi mengambil air. */
        const val JARI_AIR = 10
        private const val BATAS_AMBIL_AIR = 30f
        private const val MAKS_COBA_AIR = 8
        /** Lebar jalan di layar, dalam satuan setengah lebar petak. */
        const val LEBAR_JALAN = 0.66f
        /** Jarak terdekat obor dari garis jalan: separuh lebar jalan dan kaki obor. */
        const val JARAK_TEPI = LEBAR_JALAN / 2 + 0.14f
        private val SEKITAR_SIMPANG = buildList {
            for (dy in -6..6) for (dx in -6..6) add(dx * 0.25f to dy * 0.25f)
        }.sortedBy { (x, y) -> hypot(x - y, (x + y) / 2) }
        const val MAKS_JIWA = 8
    }
}
