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

enum class Kegiatan { DIAM, MENCUCI, MENYAPU, BERMAIN, MENIMBA, NGOBROL }

/** Sumur kayu beratap di petak (x, y): tempat mencuci dan mengambil air. */
class Sumur internal constructor(val x: Int, val y: Int, val pihak: Int) {
    /** Detik sejak terakhir dibersihkan. */
    internal var lamaKotor = 0f
    /** Berlumut dan penuh daun: perlu dibersihkan tukang. */
    val kotor get() = lamaKotor >= DETIK_KOTOR

    companion object {
        const val DETIK_KOTOR = 240f
    }
}

/** Perempuan atau anak-anak di sekitar rumah. Tidak ikut disimpan; dibuat ulang saat dimuat. */
class Insan internal constructor(val jenis: Jiwa, val pihak: Int, var x: Float, var y: Float) {
    var arah = 1
        internal set
    var tempuh = 0f
        internal set
    var kegiatan = Kegiatan.DIAM
        internal set
    /** Sedang bercakap atau menawar: digambar dengan gerak tangan. */
    var berisyarat = false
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
    /** Orang yang didatangi untuk diajak mengobrol. */
    internal var teman: Insan? = null
    internal var air = 0
    internal val jalur = ArrayDeque<Pair<Float, Float>>()
    internal var rehat = 0f
}

/** Obor batu kecil di persimpangan jalan dan di depan bangunan; dinyalakan pegawai istana, atau warga sebelum ada istana. */
class Obor internal constructor(val x: Float, val y: Float, val pihak: Int, val kecil: Boolean = false) {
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
    /** Berapa kali tiap petak dilewati warga, per pihak; luntur seiring waktu. */
    private val jejak = Array(2) { HashMap<Int, Float>() }
    /** Jalan yang direncanakan karena sering dilewati, per pihak, berurutan dari jalan lama ke ujungnya. */
    val ramai = Array(2) { LinkedHashSet<Int>() }
    private var jedaTelaah = 0f
    private var umurJejak = 0f

    /** Kapan tiap petak terakhir dilewati; tidak disimpan, jadi sesudah dimuat semuanya dianggap baru. */
    private val terakhir = HashMap<Int, Float>()
    private var jam = 0f

    fun injak(pihak: Int, p: Int) {
        jejak[pihak][p] = (jejak[pihak][p] ?: 0f) + 1f
        terakhir[p] = jam
    }

    fun telaahJejak(pihak: List<Pihak>, detik: Float) {
        umurJejak += detik
        jam += detik
        if (umurJejak >= DETIK_LUNTUR) {
            umurJejak = 0f
            for (m in jejak) {
                for (p in m.keys.toList()) m[p] = m.getValue(p) / 2
                m.values.removeAll { it < 0.5f }
            }
            for (s in pihak) pangkas(s)
        }
        jedaTelaah += detik
        if (jedaTelaah < DETIK_TELAAH) return
        jedaTelaah = 0f
        for (s in pihak) {
            rencanakanJembatan(s)
            rencanakanRamai(s)
        }
    }

    private fun semuaRencana(): HashSet<Int> {
        val hasil = HashSet<Int>(jalan)
        rute.values.forEach { hasil.addAll(it) }
        ramai.forEach { hasil.addAll(it) }
        return hasil
    }

    /**
     * Jalur ramai yang lama tidak dilewati (mis. sumbernya sudah habis) dipendekkan dari ujung
     * buntunya, satu petak tiap kali; ruas yang lepas dari rencana lalu dibongkar tukang.
     */
    private fun pangkas(s: Pihak) {
        val w = peta.lebar
        val rencana = semuaRencana()
        val sekitar = listOf(-w - 1, -w, -w + 1, -1, 1, w - 1, w, w + 1)
        // Sama seperti [sambungan]: serong hanya dihitung bila tidak ada siku yang menghubungkan.
        fun cabang(p: Int) = listOf(1, -1, w, -w).count { p + it in rencana } + listOf(-w, w).sumOf { dy ->
            listOf(-1, 1).count { dx -> p + dx + dy in rencana && p + dx !in rencana && p + dy !in rencana }
        }
        ramai[s.nomor].removeAll(
            ramai[s.nomor].filter { p ->
                cabang(p) <= 1 &&
                    (sekitar + 0).all { jam - (terakhir[p + it] ?: 0f) >= DETIK_SEPI }
            }.toSet(),
        )
    }

    /**
     * Sungai yang sering direnangi warga diberi jembatan lurus sependek mungkin, lalu kedua
     * tepinya disambungkan ke jalan di sisinya masing-masing.
     */
    private fun rencanakanJembatan(s: Pihak) {
        if (s.candi.runtuh) return
        val w = peta.lebar
        fun sungai(p: Int) = peta.medan(p % w, p / w) == Medan.SUNGAI
        val rencana = semuaRencana()
        val jejakku = jejak[s.nomor]
        var pilihan = -1
        var nilai = 0f
        for (p in jejakku.keys) {
            if (!sungai(p) || p in rencana) continue
            // Perenang tidak selalu lewat petak yang sama, jadi petak di sekitarnya ikut dihitung.
            var jumlah = 0f
            for (dy in -2..2) for (dx in -2..2) {
                val t = p + dy * w + dx
                if (sungai(t)) jumlah += jejakku[t] ?: 0f
            }
            if (jumlah < AMBANG_JEJAK || jumlah <= nilai) continue
            val j = JARAK_ANTAR_JEMBATAN
            if ((-j..j).any { dy -> (-j..j).any { dx -> val t = p + dy * w + dx; t in rencana && sungai(t) } }) continue
            pilihan = p
            nilai = jumlah
        }
        if (pilihan < 0) return
        /** Petak dari [pilihan] ke arah (dx, dy) sampai tepi daratnya; null bila terlalu lebar. */
        fun keTepi(dx: Int, dy: Int): List<Int>? {
            val hasil = ArrayList<Int>()
            var x = pilihan % w
            var y = pilihan / w
            repeat(MAKS_BENTANG) {
                x += dx
                y += dy
                if (!bisaJalan(x, y) || pohon(x, y)) return null
                hasil.add(y * w + x)
                if (peta.medan(x, y) != Medan.SUNGAI) return hasil
            }
            return null
        }
        val bentang = listOf(1 to 0, 0 to 1).mapNotNull { (dx, dy) ->
            val a = keTepi(-dx, -dy) ?: return@mapNotNull null
            val b = keTepi(dx, dy) ?: return@mapNotNull null
            (a.asReversed() + pilihan + b).takeIf { it.size <= MAKS_BENTANG + 2 }
        }.minByOrNull { it.size }
        if (bentang == null) { jejakku.remove(pilihan); return }
        ramai[s.nomor].addAll(bentang)
        for (tepi in listOf(bentang.first(), bentang.last())) {
            val r = dijkstra(
                listOf(tepi), { it in rencana }, { x, y -> bisaJalan(x, y) && !pohon(x, y) && peta.medan(x, y) != Medan.SUNGAI },
                { x, y -> harga(x, y, rencana) },
            )
            if (r != null && r.size <= MAKS_SAMBUNG) ramai[s.nomor].addAll(r)
        }
    }

    /**
     * Satu jalur baru dari tempat yang paling ramai (dan paling jauh dari jalan) ke jaringan yang
     * ada. Pohon tidak ditebang untuknya, dan aturan harganya menghindari jalan sejajar.
     */
    private fun rencanakanRamai(s: Pihak) {
        val milik = ramai[s.nomor]
        if (s.candi.runtuh || milik.size >= MAKS_RAMAI) return
        val w = peta.lebar
        val jaringan = HashSet<Int>(jalan)
        rute.values.forEach { jaringan.addAll(it) }
        ramai.forEach { jaringan.addAll(it) }
        if (jaringan.isEmpty()) jaringan.add(pintuDepan(s.candi) ?: return)
        fun jauh(p: Int): Int {
            val x = p % w
            val y = p / w
            for (r in 0..JAUH_MAKS) for (dy in -r..r) for (dx in -r..r) {
                if (maxOf(abs(dx), abs(dy)) == r && (y + dy) * w + x + dx in jaringan) return r
            }
            return JAUH_MAKS
        }
        val jejakku = jejak[s.nomor]
        var pilihan = -1
        var nilai = 0f
        for ((p, n) in jejakku) {
            if (n < AMBANG_JEJAK || p in jaringan) continue
            val x = p % w
            val y = p / w
            if (!bisaJalan(x, y) || pohon(x, y) || hypot((x - s.candi.x).toFloat(), (y - s.candi.y).toFloat()) > RADIUS_RAMAI) continue
            val d = jauh(p)
            if (d >= 3 && n * d > nilai) { pilihan = p; nilai = n * d }
        }
        if (pilihan < 0) return
        val r = dijkstra(
            listOf(pilihan), { it in jaringan }, { x, y -> bisaJalan(x, y) && !pohon(x, y) },
            { x, y -> harga(x, y, jaringan) * if ((jejakku[y * w + x] ?: 0f) >= 2f) 0.6f else 1f },
        )
        if (r == null) { jejakku.remove(pilihan); return }
        for (p in r) if (p !in jaringan) milik.add(p)
    }
    /** Bangunan tiap pihak menurut urutan disambung. */
    private val urutan = HashMap<Int, ArrayList<Bangunan>>()
    private var keadaan: List<Pair<Bangunan, Boolean>> = emptyList()

    /** Letak bangunan berubah: jalan, sumur, dan obor ditata ulang pada langkah berikutnya. */
    fun segarkan() { keadaan = emptyList() }
    val sumur = ArrayList<Sumur>()
    /** Banyak petak jalan saat obor dan sumur terakhir ditata. */
    private var jalanDitata = -1

    /** Malam hari pasar tutup: tidak ada yang didatangi. */
    private var pasarTutup = false

    fun majukan(pihak: List<Pihak>, detik: Float, malam: Boolean, petang: Boolean) {
        periksa(pihak)
        for (s in pihak) aturPenghuni(s)
        pasarTutup = malam
        for (i in insan) hidup(pihak[i.pihak], i, detik, malam)
        if (jalan.size != jalanDitata) tata(pihak)
        if (!petang) for (o in obor) { o.nyala = false; o.dipesan = false }
    }

    /** Langsung jadi, untuk permainan yang dipulihkan dari simpanan. */
    fun seketika(pihak: List<Pihak>, jalanLama: List<Int>, sumurLama: List<Sumur> = emptyList()) {
        // Jalan lama dipasang dulu supaya rencananya sama dengan sebelum disimpan.
        jalanLama.forEach(::aspal)
        periksa(pihak)
        sumur.addAll(sumurLama)
        catatSumur()
        tata(pihak)
    }

    /** Jalan saat ini untuk digambar; ujungnya diteruskan sampai pintu bangunan yang berdiri. */
    fun potret(gedung: List<Bangunan>) = PotretJalan(peta, jalan, gedung.mapNotNull { b ->
        val x = b.x + b.setengahX + 1
        if (!b.runtuh && x < peta.lebar && b.y * peta.lebar + x in jalan) PotretJalan.Ujung(x, b.y, -1, 0) else null
    })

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

    /**
     * Boleh disapu: tanah datar yang tidak di dekat gunung, bukan jalan, alun-alun, atau bangunan.
     * Di sekitar bangunan selain rumah (pasar, candi, istana, dan lainnya) hanya bila petak itu
     * sekaligus halaman rumah.
     */
    fun bolehSapu(s: Pihak, x: Int, y: Int): Boolean {
        val m = peta.medan(x, y)
        if (m != Medan.DATARAN && m != Medan.PANTAI) return false
        if (!peta.bisaDilalui(x, y) || peta.adaBangunan(x, y) || peta.diAlun(x, y) || calonJalan(y * peta.lebar + x)) return false
        // Gambar gunung melebar melewati petaknya, jadi lereng diberi dua kotak.
        if ((-2..2).any { dy -> (-2..2).any { dx -> peta.medan(x + dx, y + dy) == Medan.GUNUNG } }) return false
        fun jarak(b: Bangunan) = maxOf(abs(x - b.x) - maxOf(b.setengahX, 1), abs(y - b.y) - maxOf(b.setengahY, b.jenis.penandaY))
        var dekatLain = false
        for (b in s.gedung) {
            if (b.runtuh) continue
            if (b.jenis == JenisBangunan.RUMAH) { if (jarak(b) <= 1) return true }
            else if (jarak(b) <= 1) dekatLain = true
        }
        return !dekatLain
    }

    private fun hidup(s: Pihak, i: Insan, detik: Float, malam: Boolean) {
        val rumah = rumah(s)
        val milik = rumah[insan.indexOf(i) % rumah.size]
        i.lama += detik
        if (!malam && i.tidur) { i.tidur = false; i.rehat = acak.nextFloat() * 3 }
        if (malam) { i.niat = null; i.membawaAir = false; i.teman = null }
        if (i.tidur) return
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
                val teman = i.teman
                i.teman = null
                i.kegiatan = when {
                    malam || i.membawaAir -> Kegiatan.DIAM
                    teman != null -> if (mengobrol(i, teman)) Kegiatan.NGOBROL else Kegiatan.DIAM
                    i.jenis == Jiwa.ANAK -> Kegiatan.BERMAIN
                    // Mencuci hanya di tanah atau rumput, bukan di jalan atau calon jalan.
                    niat != null -> if (niat == Kegiatan.MENCUCI && calonJalan(petakDi(i.x, i.y))) Kegiatan.MENIMBA else niat
                    // Tanpa sumur atau sungai di dekatnya, mencuci di rumah.
                    else -> if (sumberAir(s, milik).isEmpty() && !calonJalan(petakDi(i.x, i.y)) && acak.nextBoolean()) {
                        Kegiatan.MENCUCI
                    } else Kegiatan.MENYAPU
                }
                // Menyapu hanya di halaman rumah atau tanah kosong.
                if (i.kegiatan == Kegiatan.MENYAPU && !bolehSapu(s, floor(i.x).toInt(), floor(i.y).toInt())) i.kegiatan = Kegiatan.DIAM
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
                i.rehat = if (i.kegiatan == Kegiatan.NGOBROL) DETIK_NGOBROL
                else if (i.jenis == Jiwa.ANAK) 2f + acak.nextFloat() * 3 else 7f + acak.nextFloat() * 6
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
        // Sesekali berbelanja atau bermain di pasar.
        if (i.kegiatan != Kegiatan.MENIMBA && acak.nextFloat() < 0.3f) {
            val titik = titikPasar(s)
            if (titik != null && pergi(i, petakDi(titik.first, titik.second))) {
                i.jalur.add(titik)
                return
            }
        }
        if (i.kegiatan != Kegiatan.MENIMBA && acak.nextFloat() < PELUANG_NGOBROL && datangiTeman(i)) return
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
                        if (pergi(i, berdiri, tanpaSungai = true)) return
                    }
                    i.niat = null
                }
            }
        }
        repeat(8) { coba ->
            // Perempuan lebih dulu mencari tempat di halaman rumahnya sendiri.
            val jari = if (i.jenis == Jiwa.PEREMPUAN && coba < 5) 2 else 4
            val x = milik.x + acak.nextInt(-jari, jari + 1)
            val y = milik.y + acak.nextInt(-jari, jari + 1)
            if (peta.bisaDilalui(x, y) && s.gedung.none { !it.runtuh && abs(x - it.x) <= it.setengahX && abs(y - it.y) <= it.setengahY }) {
                if (pergi(i, y * peta.lebar + x)) return
            }
        }
        i.rehat = 2f
    }

    /** Tempat berdiri di lorong salah satu pasar milik [s], atau null bila belum ada pasar. */
    fun titikPasar(s: Pihak): Pair<Float, Float>? {
        val pasar = s.gedung.filter { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh }
        if (pasarTutup || pasar.isEmpty()) return null
        val b = pasar[acak.nextInt(pasar.size)]
        val (dx, dy) = LORONG_PASAR[acak.nextInt(LORONG_PASAR.size)]
        return b.x + 0.5f + dx + (acak.nextFloat() - 0.5f) * 0.25f to b.y + 0.5f + dy + (acak.nextFloat() - 0.5f) * 0.25f
    }

    private fun bisaDiajak(o: Insan) = !o.tidur && o.jalur.isEmpty() && !o.membawaAir &&
        o.kegiatan != Kegiatan.MENCUCI && o.kegiatan != Kegiatan.MENIMBA && o.kegiatan != Kegiatan.NGOBROL

    /** Berjalan ke samping orang terdekat yang sedang senggang, untuk mengobrol. */
    private fun datangiTeman(i: Insan): Boolean {
        val teman = insan.filter { it !== i && it.pihak == i.pihak && bisaDiajak(it) && hypot(it.x - i.x, it.y - i.y) <= JARI_NGOBROL }
            .minByOrNull { hypot(it.x - i.x, it.y - i.y) } ?: return false
        val x = floor(teman.x).toInt()
        val y = floor(teman.y).toInt()
        for ((dx, dy) in listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)) {
            if (!peta.bisaDilalui(x + dx, y + dy) || !pergi(i, (y + dy) * peta.lebar + x + dx)) continue
            i.teman = teman
            return true
        }
        return false
    }

    /** Sesampai di samping [o]: keduanya saling berhadapan bila ia masih senggang di situ. */
    private fun mengobrol(i: Insan, o: Insan): Boolean {
        if (!bisaDiajak(o) || hypot(o.x - i.x, o.y - i.y) > 1.6f) return false
        i.arah = (atan2(o.y - i.y, o.x - i.x) / (Math.PI / 4)).roundToInt().mod(8)
        o.arah = (i.arah + 4) % 8
        o.kegiatan = Kegiatan.NGOBROL
        o.lama = 0f
        o.rehat = DETIK_NGOBROL
        return true
    }

    private fun pergi(i: Insan, t: Int, tanpaSungai: Boolean = false): Boolean {
        val awal = floor(i.y).toInt() * peta.lebar + floor(i.x).toInt()
        if (pencari.nomorDaratan(awal) != pencari.nomorDaratan(t)) return false
        val jalur = pencari.cari(
            awal, t, tanpaSungai, if (tanpaSungai) BATAS_AMBIL_AIR else Float.MAX_VALUE,
            // Batas jarak ambil air dihitung dengan jarak biasa.
            if (tanpaSungai) 1f else Jalur.ENGGAN_LUAR_JALAN,
        )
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
        jalanDitata = -1
        for (s in pihak) susun(s)
        // Jalan buatan tetap ada, kecuali petaknya kini tertimpa bangunan.
        val tertimpa = jalan.filter { peta.adaBangunan(it % peta.lebar, it / peta.lebar) }.toSet()
        for (p in tertimpa) peta.jalanTanah[p] = false
        peta.berubah.addAll(tertimpa)
        // Ujung jalan di depan pintu ikut digambar ulang saat bangunannya jadi atau roboh.
        for (s in pihak) for (b in s.gedung) if (b.x + b.setengahX + 1 < peta.lebar)
            peta.berubah.add(b.y * peta.lebar + b.x + b.setengahX + 1)
        jalan.removeAll(tertimpa)
        for (r in ramai) r.removeAll { peta.adaBangunan(it % peta.lebar, it / peta.lebar) || peta.diAlun(it % peta.lebar, it / peta.lebar) }
        // Sisa jalan lama di luar rencana yang membuat jalan selebar dua petak dibongkar.
        val rencana = rute.values.flatMapTo(HashSet()) { it }
        ramai.forEach { rencana.addAll(it) }
        val w = peta.lebar
        fun ada(p: Int) = p in jalan || p in rencana
        for (p in jalan.filter { it !in rencana }) {
            val dobel = listOf(-1 to -w, 1 to -w, -1 to w, 1 to w).any { (dx, dy) -> ada(p + dx) && ada(p + dy) && ada(p + dx + dy) }
            if (dobel) { jalan.remove(p); peta.jalanTanah[p] = false; peta.berubah.add(p) }
        }
    }

    /**
     * Rencana rute semua bangunan satu pihak, disusun ulang dari yang terdekat ke candi. Jalan yang
     * sudah ada sedikit lebih disukai, tetapi ditinggalkan bila ada jalur yang jelas lebih pendek.
     */
    private fun susun(s: Pihak) {
        val daftar = urutan.getOrPut(s.nomor) { ArrayList() }
        for (b in daftar) rute.remove(b)
        daftar.clear()
        daftar.addAll(
            s.gedung.filter { it.jenis != JenisBangunan.CANDI && it.selesai && !it.runtuh }
                .sortedBy { hypot((it.x - s.candi.x).toFloat(), (it.y - s.candi.y).toFloat()) },
        )
        if (s.candi.runtuh) return
        val asal = pintuDepan(s.candi) ?: pintu(s.candi) ?: return
        val jaringan = hashSetOf(asal)
        jaringan.addAll(ramai[s.nomor].filter { it in jalan })
        for (b in daftar) {
            val r = cariRute(b, asal, jaringan) ?: continue
            rute[b] = r
            jaringan.addAll(r)
        }
    }

    /** Petak tepat di depan pintu: tengah sisi +x, tempat pintu bangunan dan pagar digambar. */
    fun pintuDepan(b: Bangunan): Int? {
        val x = b.x + b.setengahX + 1
        return if (bisaJalan(x, b.y)) b.y * peta.lebar + x else null
    }

    private fun pohon(x: Int, y: Int) = peta.sumberDi(x, y) == Sumber.KAYU && peta.medan(x, y) == Medan.HUTAN

    private fun bisaJalan(x: Int, y: Int) = !peta.adaBangunan(x, y) && !peta.diAlun(x, y) && (peta.bisaDilalui(x, y) || pohon(x, y))

    /**
     * Rute termurah (Dijkstra) dari depan pintu bangunan [b] ke depan candi ([asal]), diurutkan dari
     * candi ke bangunan. Ruas yang sudah masuk [jaringan] sangat murah sehingga dipakai bersama,
     * sedangkan ruas baru yang berdampingan dengannya dihindari supaya tidak ada dua jalan sejajar.
     */
    private fun cariRute(b: Bangunan, asal: Int, jaringan: Set<Int>): List<Int>? {
        val w = peta.lebar
        // Jalan berujung di depan pintu; sisi lain hanya bila depan pintunya terhalang.
        val depan = pintuDepan(b)
        val awal = if (depan != null) listOf(depan) else
            listOf(0 to b.setengahY + 1, -b.setengahX - 1 to 0, 0 to -b.setengahY - 1)
                .filter { (dx, dy) -> bisaJalan(b.x + dx, b.y + dy) }.map { (dx, dy) -> (b.y + dy) * w + b.x + dx }
        // Menyusuri jalan yang sudah ada tepat di sebelahnya membuat jalan dobel.
        fun sejajar(p: Int, t: Int): Float {
            if (p in jaringan && t in jaringan) return 0f
            val sisi = if (abs(t - p) == 1) w else 1
            return if (listOf(sisi, -sisi).any { p + it in jaringan && t + it in jaringan }) 6f else 0f
        }
        return dijkstra(awal, { it == asal }, ::bisaJalan, { x, y -> harga(x, y, jaringan) }, ::sejajar)
    }

    private fun harga(x: Int, y: Int, jaringan: Set<Int>): Float {
        val w = peta.lebar
        val p = y * w + x
        if (p in jaringan) return HARGA_BERSAMA
        fun ada(p: Int) = p in jaringan
        fun dekat(jarak: Int) =
            ada(p - jarak) || ada(p + jarak) || ada((y - jarak) * w + x) || ada((y + jarak) * w + x)
        var h = if (pohon(x, y)) HARGA_POHON else if (p in jalan) 0.8f
        // Jembatan lebih mahal daripada jalan darat, supaya sungai diseberangi seperlunya.
        else if (peta.medan(x, y) == Medan.SUNGAI) 3f else 1f
        val dobel = listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1).any { (dx, dy) ->
            ada(p + dx) && ada((y + dy) * w + x) && ada((y + dy) * w + x + dx)
        }
        if (dobel) h += 6f
        h += if (dekat(1)) 0.8f else if (dekat(2)) 0.4f else 0f
        return h
    }

    /**
     * Rute termurah dari [awal] sampai petak pertama yang memenuhi [tiba]; hasilnya dari tujuan ke asal.
     * Hanya melangkah searah petak dan setiap belokan dikenai biaya, supaya jalannya lurus.
     */
    private fun dijkstra(
        awal: List<Int>, tiba: (Int) -> Boolean, boleh: (Int, Int) -> Boolean, harga: (Int, Int) -> Float,
        tambahan: (Int, Int) -> Float = { _, _ -> 0f },
    ): List<Int>? {
        val w = peta.lebar
        // Keadaan = petak * 5 + arah datang (4 = titik awal).
        val biaya = HashMap<Int, Float>()
        val dari = HashMap<Int, Int>()
        val antre = PriorityQueue<Pair<Float, Int>>(compareBy<Pair<Float, Int>> { it.first }.thenBy { it.second })
        for (p in awal) {
            val k = p * 5 + 4
            biaya[k] = harga(p % w, p / w)
            antre.add(biaya.getValue(k) to k)
        }
        while (antre.isNotEmpty()) {
            val (nilai, k) = antre.poll()
            if (nilai > biaya.getValue(k)) continue
            val p = k / 5
            val datang = k % 5
            if (tiba(p)) return generateSequence(k) { dari[it] }.map { it / 5 }.toList()
            if (nilai > BATAS_RUTE) break
            val x = p % w
            val y = p / w
            for ((arah, d) in LURUS.withIndex()) {
                val (dx, dy) = d
                if (!boleh(x + dx, y + dy)) continue
                val t = ((y + dy) * w + x + dx) * 5 + arah
                val baru = nilai + harga(x + dx, y + dy) + (if (datang == 4 || datang == arah) 0f else HARGA_BELOK) +
                    tambahan(p, t / 5)
                if (baru < (biaya[t] ?: Float.MAX_VALUE)) {
                    biaya[t] = baru
                    dari[t] = k
                    antre.add(baru to t)
                }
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
            pencari.buka(p)
        }
        // Tidak ada tunggul atau bekas semak di tengah jalan.
        peta.bersihkan(p)
        jalan.add(p)
        peta.jalanTanah[p] = true
        peta.adaJalanTanah = true
        peta.berubah.add(p)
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
        return ramai[s.nomor].firstOrNull { it !in jalan && it !in dipesan }
    }

    /** Jalan lama yang tidak masuk rencana mana pun. */
    fun usang(p: Int) = p in jalan && rute.values.none { p in it } && ramai.none { p in it }

    /**
     * Petak jalan lama berikutnya untuk dibongkar tukang [s]: hanya sesudah semua ruas barunya jadi,
     * supaya tidak ada bangunan yang sempat terputus. Tiap petak diurus pihak yang candinya terdekat.
     */
    fun petakJalanUsang(s: Pihak, pihak: List<Pihak>, dipesan: Set<Int> = emptySet()): Int? {
        if (s.candi.runtuh || petakJalanBerikut(s) != null) return null
        val rencana = rute.values.flatMapTo(HashSet()) { it }
        ramai.forEach { rencana.addAll(it) }
        fun jarak(o: Pihak, p: Int) = hypot((o.candi.x - p % peta.lebar).toFloat(), (o.candi.y - p / peta.lebar).toFloat())
        return jalan.firstOrNull { p ->
            p !in rencana && p !in dipesan && pihak.none { it !== s && !it.candi.runtuh && jarak(it, p) < jarak(s, p) }
        }
    }

    fun bongkar(p: Int) {
        jalan.remove(p)
        peta.jalanTanah[p] = false
        peta.berubah.add(p)
        jalanDitata = -1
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
    fun calonJalan(p: Int) = p in jalan || rute.values.any { p in it } || ramai.any { p in it }

    private fun petakDi(x: Float, y: Float) = floor(y).toInt() * peta.lebar + floor(x).toInt()

    private fun lowong(x: Float, y: Float): Boolean {
        val tx = floor(x).toInt()
        val ty = floor(y).toInt()
        return peta.bisaDilalui(tx, ty) && !peta.adaBangunan(tx, ty) && peta.medan(tx, ty) != Medan.SUNGAI &&
            sumur.none { it.x == tx && it.y == ty }
    }

    /**
     * Benar bila (x, y) tertimpa gambar rumah, lumbung, atau barak [b]. Tapaknya hanya satu petak,
     * tetapi gambar dan tangganya lebih lebar, sehingga obor di situ tampak menembusnya.
     */
    internal fun tertimpaGambar(b: Bangunan, x: Float, y: Float): Boolean {
        if (b.jenis.setengah != 0 || b.runtuh) return false
        val dx = x - (b.x + 0.5f)
        val dy = y - (b.y + 0.5f)
        return if (b.jenis == JenisBangunan.BARAK) dx in -1.1f..1.25f && dy in -0.9f..1.1f
        else dx in -1.0f..1.25f && dy in -0.7f..0.7f
    }

    /** Menata sumur lalu obor menurut jalan dan bangunan sekarang. Obor yang tetap di tempat tidak padam. */
    private fun tata(pihak: List<Pihak>) {
        jalanDitata = jalan.size
        for (s in pihak) tataSumur(s)
        catatSumur()
        val baru = ArrayList<Obor>()
        fun tertimpa(x: Float, y: Float) = pihak.any { s -> s.gedung.any { tertimpaGambar(it, x, y) } }
        fun coba(x: Float, y: Float, pemilik: Int, jarak: Float): Boolean {
            if (peta.diAlun(floor(x).toInt(), floor(y).toInt()) || !lowong(x, y) || tertimpa(x, y) || jarakKeJalan(x, y) < JARAK_TEPI || baru.any { hypot(it.x - x, it.y - y) < jarak }) return false
            baru.add(obor.firstOrNull { it.x == x && it.y == y && it.pihak == pemilik } ?: Obor(x, y, pemilik))
            return true
        }
        // Di depan tiap bangunan, di samping jalan masuknya.
        for (s in pihak) for (b in s.gedung) {
            if (!b.selesai || b.runtuh) continue
            val ujung = rute[b]?.lastOrNull() ?: pintu(b)
            val arah = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1).sortedByDescending { (dx, dy) ->
                if (ujung == null) 0 else (ujung % peta.lebar - b.x) * dx + (ujung / peta.lebar - b.y) * dy
            }
            run {
                for ((dx, dy) in arah) for (geser in floatArrayOf(0.8f, -0.8f, 1.3f, -1.3f, 0.45f, -0.45f)) {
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
        // Obor kecil di tepi alun-alun, dinyalakan pegawai istana bersama obor lainnya.
        for (a in peta.alun) {
            // Di peta alun-alun bernomor kerajaan, bukan nomor pihak.
            val milik = pihak.firstOrNull { it.kerajaan == peta.kerajaan[a.pihak] } ?: continue
            if (milik.candi.runtuh) continue
            for (x in floatArrayOf(a.x + 0.3f, a.x + a.lebar - 0.3f)) {
                for (y in floatArrayOf(a.y + 0.3f, a.y + a.tinggi / 2f, a.y + a.tinggi - 0.3f)) {
                    if (tertimpa(x, y)) continue
                    baru.add(obor.firstOrNull { it.x == x && it.y == y } ?: Obor(x, y, milik.nomor, kecil = true))
                }
            }
        }
        obor.clear()
        obor.addAll(baru)
    }

    private fun tempatSumur(x: Int, y: Int): Boolean =
        peta.medan(x, y) == Medan.DATARAN && peta.bisaDilalui(x, y) && peta.sumberDi(x, y) == null && !peta.diAlun(x, y) &&
            y * peta.lebar + x !in jalan && (-1..1).all { dy -> (-1..1).all { dx -> !peta.adaBangunan(x + dx, y + dy) } }

    private fun catatSumur() {
        val baru = sumur.mapTo(HashSet()) { it.y * peta.lebar + it.x }
        if (baru == peta.petakSumur) return
        peta.petakSumur.clear()
        peta.petakSumur.addAll(baru)
        pencari.hitungDaratan()
    }

    /** Sumur yang tertimpa bangunan atau jalan hilang. */
    private fun tataSumur(s: Pihak) {
        sumur.removeAll { it.pihak == s.nomor && !tempatSumur(it.x, it.y) }
    }

    /** Sumur yang dibuat tukang istana. */
    fun bangunSumur(u: Sumur) {
        if (!tempatSumur(u.x, u.y)) return
        sumur.add(u)
        catatSumur()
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
        private const val BATAS_RUTE = 250f
        private const val HARGA_BELOK = 1.5f
        private val LURUS = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)
        /** Dilewati sebanyak ini baru dianggap layak dijadikan jalan. */
        const val AMBANG_JEJAK = 5f
        /** Lama tidak dilewati sampai jalur ramai mulai dipangkas. */
        const val DETIK_SEPI = 600f
        private const val MAKS_BENTANG = 8
        private const val JARAK_ANTAR_JEMBATAN = 5
        private const val MAKS_SAMBUNG = 25
        private const val DETIK_TELAAH = 6f
        private const val DETIK_LUNTUR = 90f
        const val MAKS_RAMAI = 160
        private const val JAUH_MAKS = 12
        private const val RADIUS_RAMAI = 45f
        private const val HARGA_BERSAMA = 0.35f
        const val MAKS_SUMUR = 3
        /** Celah di antara lapak, dihitung dari tengah pasar. */
        private val LORONG_PASAR = listOf(-0.2f to 0.0f, 0.25f to 0.65f, 0.45f to -0.45f, -0.15f to -0.45f, 0.75f to 0.85f, 0.2f to 0.05f)
        /** Sejauh ini perempuan pergi mengambil air. */
        const val JARI_AIR = 10
        private const val BATAS_AMBIL_AIR = 30f
        const val DETIK_NGOBROL = 6f
        /** Peluang seseorang mencari teman mengobrol sesudah rehat. */
        const val PELUANG_NGOBROL = 0.3f
        const val JARI_NGOBROL = 7f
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
