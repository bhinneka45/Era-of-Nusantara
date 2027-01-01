package id.aon.inti

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.floor

/** Penghuni yang tidak bekerja dan tidak memakai jatah tempat tinggal. */
enum class Jiwa { PEREMPUAN, ANAK }

enum class Kegiatan { DIAM, MENCUCI, MENYAPU, BERMAIN, MENIMBA, NGOBROL }

/** Sumur kayu beratap di petak (x, y): tempat mencuci dan mengambil air. */
class Sumur internal constructor(val x: Int, val y: Int, val pihak: Int) {
    /** Detik sejak terakhir dibersihkan. */
    internal var lamaKotor = 0f
    /** Berlumut dan penuh daun: perlu dikuras tukang. */
    val kotor get() = lamaKotor >= DETIK_KOTOR

    companion object {
        const val DETIK_KOTOR = 240f
    }
}

/** Perempuan atau anak-anak di sekitar rumah; [putri] = anak perempuan. */
class Insan internal constructor(val jenis: Jiwa, val pihak: Int, var x: Float, var y: Float, val putri: Boolean = false) {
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
    /** Orang yang sedang didatangi untuk diajak mengobrol. */
    internal var teman: Insan? = null
    internal var air = 0
    internal val jalur = ArrayDeque<Pair<Float, Float>>()
    internal var rehat = 0f
    /** Urutannya di antara penghuni kerajaannya; menentukan rumahnya. */
    internal var urut = 0
}

/** Obor batu kecil di persimpangan jalan dan di depan bangunan; dinyalakan pegawai istana, atau warga sebelum ada istana. */
class Obor internal constructor(val x: Float, val y: Float, val pihak: Int, /** Di tepi alun-alun. */ val kecil: Boolean = false) {
    var nyala = false
        internal set
    internal var dipesan = false
}

/** Kehidupan semua kota: perempuan, anak-anak, jalan tanah dari candi, dan obor batu. */
internal class Kota(private val peta: Peta, private val pencari: List<Jalur>, private val daratan: Daratan) {
    val insan = ArrayList<Insan>()
    /** Semua petak jalan di peta. */
    val jalan = LinkedHashSet<Int>()
    val sumur = ArrayList<Sumur>()
    private val acak = Acak(29)

    /** Jaringan jalan dan obor satu kerajaan. */
    private class Jaringan {
        /** Petak jalan buatannya, menurut urutan terbentuknya. */
        val jalan = LinkedHashSet<Int>()
        /** Rute dari jaringan ke tiap bangunan, menurut nomor bangunan. */
        val rute = HashMap<Int, List<Int>>()
        /** Bangunan menurut urutan disambung. */
        var urutan: List<Bangunan> = emptyList()
        /** Petak jaringan jalan yang direncanakan. */
        var rencana: Set<Int> = emptySet()
        /** Ringkasan bangunan yang berdiri saat jaringan terakhir disusun. */
        var keadaan = 0
        var banyakGedung = 0
        /** Obor dan sumurnya sudah ditata menurut jalan sekarang. */
        var ditata = false
        val obor = ArrayList<Obor>()
        /** Berapa kali tiap petak di luar jalan, atau di jalan ramai, diinjak warga; luntur seiring waktu. */
        val jejak = LinkedHashMap<Int, Float>()
        /** Petak yang dijadikan jalan karena sering dilewati, bukan karena ada bangunannya. */
        val ramai = LinkedHashSet<Int>()
    }
    private val jaringan = pencari.map { Jaringan() }

    /** Obor semua kerajaan. */
    var obor: List<Obor> = emptyList()
        private set
    fun oborMilik(s: Pihak): List<Obor> = jaringan[s.nomor].obor
    internal fun ramaiMilik(s: Pihak): Set<Int> = jaringan[s.nomor].ramai

    private var jedaTelaah = 0f
    private var giliranTelaah = 0
    private var umurJejak = 0f
    /** Malam hari pasar tutup: tidak ada yang mendatanginya. */
    private var pasarTutup = false

    /** Warga pihak [nomor] melangkah ke petak [p]. */
    fun injak(nomor: Int, p: Int) {
        val j = jaringan[nomor]
        if (peta.jalanTanah[p] && p !in j.ramai) return
        j.jejak[p] = (j.jejak[p] ?: 0f) + 1f
    }

    /** Bergiliran, tiap kerajaan yang punya tukang mencari satu jalur ramai yang layak dijadikan jalan. */
    fun telaahJejak(pihak: List<Pihak>, detik: Float) {
        umurJejak += detik
        if (umurJejak >= DETIK_LUNTUR) {
            umurJejak = 0f
            for (j in jaringan) {
                val iter = j.jejak.entries.iterator()
                while (iter.hasNext()) {
                    val e = iter.next()
                    if (e.value < 1f) iter.remove() else e.setValue(e.value / 2)
                }
            }
            jaringan.forEach(::pangkas)
        }
        jedaTelaah += detik
        if (jedaTelaah < DETIK_TELAAH / pihak.size) return
        jedaTelaah = 0f
        val s = pihak[giliranTelaah++.mod(pihak.size)]
        if (!s.kalah && s.istana != null && !rencanakanJembatan(s)) rencanakanRamai(s)
    }

    /**
     * Jalan ramai yang jejaknya sudah hilang, mis. karena sumbernya habis, dipendekkan satu petak dari
     * tiap ujung buntunya. Yang sudah jadi lalu dibongkar tukang.
     */
    private fun pangkas(j: Jaringan) {
        val w = peta.lebar
        fun ada(p: Int) = p in j.rencana || p in jalan
        // Seperti [sambungan]: serong hanya dihitung bila tidak ada siku yang menghubungkan.
        fun cabang(p: Int) = intArrayOf(1, -1, w, -w).count { ada(p + it) } + intArrayOf(-w, w).sumOf { dy ->
            intArrayOf(-1, 1).count { dx -> ada(p + dx + dy) && !ada(p + dx) && !ada(p + dy) }
        }
        val sepi = j.ramai.filter { p -> (-1..1).none { dy -> (-1..1).any { dx -> p + dy * w + dx in j.jejak } } && cabang(p) <= 1 }
        if (sepi.isEmpty()) return
        j.ramai.removeAll(sepi.toSet())
        j.rencana = j.rencana - sepi.toSet()
        j.ditata = false
    }

    /**
     * Sungai yang sering direnangi warga [s] diberi jembatan lurus sependek mungkin, dan kedua tepinya
     * disambungkan ke jalan di sisinya. true = ada jembatan baru yang direncanakan.
     */
    private fun rencanakanJembatan(s: Pihak): Boolean {
        val j = jaringan[s.nomor]
        if (j.ramai.size >= MAKS_RAMAI || j.rencana.isEmpty()) return false
        val w = peta.lebar
        fun sungai(p: Int) = peta.medan(p % w, p / w) == Medan.SUNGAI
        var pilihan = -1
        var nilai = 0f
        for (p in j.jejak.keys) {
            if (!sungai(p) || p in j.rencana || p in jalan || hypot((p % w - s.candi.x).toFloat(), (p / w - s.candi.y).toFloat()) > RADIUS_RAMAI) continue
            // Perenang tidak selalu lewat petak yang sama, jadi petak di sekitarnya ikut dihitung.
            var jumlah = 0f
            for (dy in -2..2) for (dx in -2..2) if (sungai(p + dy * w + dx)) jumlah += j.jejak[p + dy * w + dx] ?: 0f
            if (jumlah < AMBANG_JEJAK || jumlah <= nilai) continue
            val r = JARAK_ANTAR_JEMBATAN
            if ((-r..r).any { dy -> (-r..r).any { dx -> val t = p + dy * w + dx; sungai(t) && (t in j.rencana || t in jalan) } }) continue
            pilihan = p
            nilai = jumlah
        }
        if (pilihan < 0) return false
        /** Petak dari [pilihan] ke arah (dx, dy) sampai tepi daratnya; null bila terhalang atau terlalu lebar. */
        fun keTepi(dx: Int, dy: Int): List<Int>? {
            val hasil = ArrayList<Int>()
            for (i in 1..MAKS_BENTANG) {
                val x = pilihan % w + dx * i
                val y = pilihan / w + dy * i
                if (!bisaJalan(x, y) || pohon(x, y)) return null
                hasil.add(y * w + x)
                if (!sungai(y * w + x)) return hasil
            }
            return null
        }
        val bentang = listOf(1 to 0, 0 to 1).mapNotNull { (dx, dy) ->
            val a = keTepi(-dx, -dy) ?: return@mapNotNull null
            val b = keTepi(dx, dy) ?: return@mapNotNull null
            a.asReversed() + pilihan + b
        }.minByOrNull { it.size }
        val sambungan = bentang?.let { listOf(it.first(), it.last()) }.orEmpty()
            .mapNotNull { tepi -> cariRute(listOf(tepi), j.rencana, j.jejak, lewatSungai = false)?.takeIf { it.size <= MAKS_SAMBUNG } }
        // Tanpa sambungan ke jalan yang ada, jembatannya tidak berguna.
        if (bentang == null || sambungan.isEmpty()) { j.jejak.remove(pilihan); return false }
        val petak = bentang + sambungan.flatten()
        j.ramai.addAll(petak.filter { it !in j.rencana })
        j.rencana = j.rencana + petak
        j.ditata = false
        return true
    }

    /**
     * Satu jalur baru dari tempat yang paling ramai dan paling jauh dari jalan ke jaringan yang ada.
     * Pohon tidak ditebang untuknya.
     */
    private fun rencanakanRamai(s: Pihak) {
        val j = jaringan[s.nomor]
        if (j.ramai.size >= MAKS_RAMAI || j.rencana.isEmpty()) return
        val w = peta.lebar
        fun ada(p: Int) = p in j.rencana || p in jalan
        fun jauh(p: Int): Int {
            for (r in 0..JAUH_MAKS) for (dy in -r..r) for (dx in -r..r) {
                if (maxOf(abs(dx), abs(dy)) == r && ada(p + dy * w + dx)) return r
            }
            return JAUH_MAKS
        }
        var pilihan = -1
        var nilai = 0f
        for ((p, n) in j.jejak) {
            if (n < AMBANG_JEJAK) continue
            val x = p % w
            val y = p / w
            if (!bisaJalan(x, y) || pohon(x, y) || hypot((x - s.candi.x).toFloat(), (y - s.candi.y).toFloat()) > RADIUS_RAMAI) continue
            val d = jauh(p)
            if (d >= JARAK_RAMAI && n * d > nilai) { pilihan = p; nilai = n * d }
        }
        if (pilihan < 0) return
        val r = cariRute(listOf(pilihan), j.rencana, jejak = j.jejak)
        if (r == null) { j.jejak.remove(pilihan); return }
        j.ramai.addAll(r.filter { it !in j.rencana })
        j.rencana = j.rencana + r
        j.ditata = false
    }

    fun majukan(pihak: List<Pihak>, detik: Float, malam: Boolean, petang: Boolean) {
        pasarTutup = malam
        periksa(pihak)
        for (s in pihak) if (!s.kalah) aturPenghuni(s)
        val rumah = pihak.map { if (it.kalah) emptyList() else rumah(it) }
        val urut = IntArray(pihak.size)
        for (i in insan) i.urut = urut[i.pihak]++
        for (i in insan) hidup(pihak[i.pihak], i, rumah[i.pihak], detik, malam || pihak[i.pihak].berlindung)
        var berubah = false
        for (s in pihak) if (!jaringan[s.nomor].ditata) { tata(s); berubah = true }
        if (berubah) kumpulkanObor()
        if (!petang) for (o in obor) { o.nyala = false; o.dipesan = false }
    }

    private fun kumpulkanObor() { obor = jaringan.flatMap { it.obor } }

    /** Kerajaannya runtuh: penghuninya pergi, obornya padam selamanya. Jalannya tetap ada. */
    fun bubar(s: Pihak) {
        insan.removeAll { it.pihak == s.nomor }
        cabutSumur { it.pihak == s.nomor }
        jaringan[s.nomor].let {
            it.obor.clear(); it.rute.clear(); it.urutan = emptyList(); it.rencana = emptySet(); it.ditata = true
            it.jejak.clear(); it.ramai.clear()
        }
        kumpulkanObor()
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
        val rumah = rumah(s)
        for (jenis in Jiwa.values()) {
            val ingin = minOf(MAKS_JIWA, rumah.size + if (jenis == Jiwa.ANAK) 2 else 1)
            var ada = insan.count { it.pihak == s.nomor && it.jenis == jenis }
            while (ada < ingin) {
                val t = pintu(rumah[ada % rumah.size]) ?: break
                insan.add(Insan(jenis, s.nomor, t % peta.lebar + 0.5f, t / peta.lebar + 0.5f, jenis == Jiwa.ANAK && giliranPutri(s.nomor)))
                ada++
            }
        }
    }

    /** Anak berikutnya perempuan bila yang laki-laki lebih banyak. */
    private fun giliranPutri(nomor: Int): Boolean {
        val anak = insan.filter { it.pihak == nomor && it.jenis == Jiwa.ANAK }
        return anak.count { it.putri } * 2 < anak.size
    }

    /** Seorang anak sudah besar dan meninggalkan rumahnya. */
    fun lepas(i: Insan) {
        insan.remove(i)
        for (o in insan) if (o.teman === i) o.teman = null
    }

    /** Rumah [b] roboh atau dipindahkan: yang tidur di dalamnya keluar hidup-hidup. */
    fun bangunkan(b: Bangunan, x: Float, y: Float) {
        for (i in insan) if (i.pihak == b.pihak && i.tidur && hypot(i.x - x, i.y - y) < 1.5f) i.tidur = false
    }

    /**
     * Boleh disapu: tanah kosong yang bukan jalan dan tidak di dekat gunung. Di samping bangunan selain
     * rumah hanya bila petak itu sekaligus halaman rumah.
     */
    fun bolehSapu(s: Pihak, x: Int, y: Int): Boolean {
        val m = peta.medan(x, y)
        if (m != Medan.DATARAN && m != Medan.PANTAI) return false
        if (!peta.bisaDilalui(x, y) || peta.adaBangunan(x, y) || peta.diAlun(x, y) || calonJalan(y * peta.lebar + x)) return false
        if ((-2..2).any { dy -> (-2..2).any { dx -> peta.medan(x + dx, y + dy) == Medan.GUNUNG } }) return false
        var dekatLain = false
        for (b in s.gedung) {
            if (b.runtuh || abs(x - b.x) > b.setengahX + 1 || abs(y - b.y) > b.setengahY + 1) continue
            if (b.jenis == JenisBangunan.RUMAH) return true
            dekatLain = true
        }
        return !dekatLain
    }

    /** Titik berdiri di antara lapak salah satu pasar [s]; null bila tidak ada pasar yang buka. */
    fun titikPasar(s: Pihak): Pair<Float, Float>? {
        if (pasarTutup) return null
        val pasar = s.gedung.filter { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh }
        if (pasar.isEmpty()) return null
        val b = pasar[acak.nextInt(pasar.size)]
        val (dx, dy) = LORONG_PASAR[acak.nextInt(LORONG_PASAR.size)]
        return b.x + 0.5f + dx + (acak.nextFloat() - 0.5f) * 0.25f to b.y + 0.5f + dy + (acak.nextFloat() - 0.5f) * 0.25f
    }

    private fun bisaDiajak(o: Insan) = !o.tidur && o.jalur.isEmpty() && !o.membawaAir &&
        o.kegiatan != Kegiatan.MENCUCI && o.kegiatan != Kegiatan.MENIMBA && o.kegiatan != Kegiatan.NGOBROL

    /** Berjalan ke samping orang terdekat yang sedang senggang, untuk mengobrol. */
    private fun datangiTeman(s: Pihak, i: Insan): Boolean {
        val teman = insan.filter { it !== i && it.pihak == i.pihak && bisaDiajak(it) && hypot(it.x - i.x, it.y - i.y) <= JARI_NGOBROL }
            .minByOrNull { hypot(it.x - i.x, it.y - i.y) } ?: return false
        val x = floor(teman.x).toInt()
        val y = floor(teman.y).toInt()
        for ((dx, dy) in listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)) {
            val t = (y + dy) * peta.lebar + x + dx
            if (!peta.bisaDilalui(x + dx, y + dy) || terisi(s, i, t)) continue
            if (t != petakDi(i.x, i.y)) {
                if (!pergi(i, t)) continue
            } else i.jalur.add(x + dx + 0.5f to y + dy + 0.5f)
            i.teman = teman
            return true
        }
        return false
    }

    /** Sesampai di samping [o]: keduanya berhadapan bila ia masih senggang di situ. */
    private fun mengobrol(i: Insan, o: Insan): Boolean {
        if (!bisaDiajak(o) || hypot(o.x - i.x, o.y - i.y) > 1.6f) return false
        i.arah = arahKe(o.x - i.x, o.y - i.y)
        o.arah = (i.arah + 4) % 8
        o.kegiatan = Kegiatan.NGOBROL
        o.lama = 0f
        o.rehat = DETIK_NGOBROL
        return true
    }

    private fun hidup(s: Pihak, i: Insan, rumah: List<Bangunan>, detik: Float, malam: Boolean) {
        val milik = rumah[i.urut % rumah.size]
        i.lama += detik
        if (!malam && i.tidur) { i.tidur = false; i.rehat = acak.nextFloat() * 3 }
        if (malam) { i.niat = null; i.membawaAir = false; i.teman = null }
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
                if (jarak > 0.001f) i.arah = arahKe(tx - i.x, ty - i.y)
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
                    } else if (bolehSapu(s, floor(i.x).toInt(), floor(i.y).toInt())) Kegiatan.MENYAPU else Kegiatan.DIAM
                }
                i.niat = null
                i.membawaAir = false
                if (niat != null && !malam) {
                    // Menghadap air, sedikit merapat ke tepinya.
                    val dx = i.air % peta.lebar + 0.5f - i.x
                    val dy = i.air / peta.lebar + 0.5f - i.y
                    i.arah = arahKe(dx, dy)
                    i.x += dx * 0.2f
                    i.y += dy * 0.2f
                }
                i.rehat = if (i.kegiatan == Kegiatan.NGOBROL) DETIK_NGOBROL
                else if (i.jenis == Jiwa.ANAK) 2f + acak.nextFloat() * 3 else 7f + acak.nextFloat() * 6
                // Tempatnya keburu diisi orang lain: langsung mencari tempat lain.
                if (!malam && !diPasar(s, i.x, i.y) && terisi(s, i, petakDi(i.x, i.y))) { i.kegiatan = Kegiatan.DIAM; i.rehat = 0f }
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
        if (i.kegiatan != Kegiatan.MENIMBA) {
            // Sesekali berbelanja atau bermain di pasar, atau mendatangi orang untuk mengobrol.
            if (acak.nextFloat() < PELUANG_PASAR) {
                val titik = titikPasar(s)
                if (titik != null && pergi(i, petakDi(titik.first, titik.second))) { i.jalur.add(titik); return }
            }
            if (acak.nextFloat() < PELUANG_NGOBROL && datangiTeman(s, i)) return
        }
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
                    for ((berdiri, air) in (acak.kocok(dekat) + lain).take(MAKS_COBA_AIR)) {
                        i.air = air
                        if (!terisi(s, i, berdiri) && pergi(i, berdiri, tanpaSungai = true)) return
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
            if (peta.bisaDilalui(x, y) && !terisi(s, i, y * peta.lebar + x) && s.gedung.none { !it.runtuh && abs(x - it.x) <= it.setengahX && abs(y - it.y) <= it.setengahY }) {
                if (pergi(i, y * peta.lebar + x)) return
            }
        }
        i.rehat = 2f
    }

    private fun diPasar(s: Pihak, x: Float, y: Float) = s.gedung.any { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh && it.diLapak(x, y) }

    /** Sudah ada orang lain yang berhenti di petak [t]. */
    private fun terisi(s: Pihak, i: Insan, t: Int) =
        insan.any { it !== i && !it.tidur && it.jalur.isEmpty() && petakDi(it.x, it.y) == t } ||
            s.unit.any { !it.tidur && !it.berjalan && petakDi(it.x, it.y) == t }

    private fun pergi(i: Insan, t: Int, tanpaSungai: Boolean = false): Boolean {
        val awal = floor(i.y).toInt() * peta.lebar + floor(i.x).toInt()
        val pencari = pencari[i.pihak]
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
     * Bila bangunan berubah (berdiri, jadi, atau runtuh), jaringan jalan direncanakan ulang: petak
     * yang tertimpa bangunan dibuang, lalu tiap bangunan disambung ke jaringan terdekat. Ruas yang
     * tidak lagi masuk rencana dibongkar tukang sesudah gantinya jadi ([petakUsang]).
     */
    private fun periksa(pihak: List<Pihak>) {
        for (s in pihak) {
            if (s.kalah) continue
            val j = jaringan[s.nomor]
            // Pagar dan menara hanya berpengaruh bila menimpa jalan yang direncanakan; gerbang boleh dilalui jalan.
            var kini = 17
            for (b in s.gedung) if (!b.runtuh && (!b.jenis.pertahanan || b.jenis.gerbang)) kini = kini * 31 + b.id * 2 + if (b.selesai) 1 else 0
            var berubah = kini != j.keadaan
            if (j.banyakGedung != s.gedung.size) {
                j.ditata = false
                j.banyakGedung = s.gedung.size
                if (!berubah) berubah = j.rencana.any(::tertimpa)
            }
            if (!berubah) continue
            j.keadaan = kini
            j.ditata = false
            for (p in j.jalan.filter(::tertimpa)) hapus(p)
            susun(s)
            // Ujung jalan di depan pintu ikut digambar ulang.
            for (u in ujungJalan(s)) peta.berubah.add(u.y * peta.lebar + u.x)
        }
    }

    /** Ada bangunan di petak [p]; gerbang tidak menghalangi jalan. */
    private fun tertimpa(p: Int) = peta.adaBangunan(p % peta.lebar, p / peta.lebar) && !peta.adaGerbang(p % peta.lebar, p / peta.lebar)

    /** Letak bangunan [s] berubah: jalan, sumur, dan obornya ditata ulang pada langkah berikutnya. */
    fun segarkan(s: Pihak) { jaringan[s.nomor].banyakGedung = -1; jaringan[s.nomor].keadaan = 0 }

    fun bisaDiaspal(p: Int) = !tertimpa(p)

    private fun hapus(p: Int) {
        jalan.remove(p)
        for (j in jaringan) if (j.jalan.remove(p)) j.ditata = false
        peta.jalanTanah[p] = false
        peta.berubah.add(p)
    }

    private fun ujungJalan(s: Pihak): List<PotretJalan.Ujung> {
        if (s.kalah) return emptyList()
        val j = jaringan[s.nomor]
        val pintuCandi = pintu(s.candi)?.let { s.candi to it }
        val lain = j.urutan.mapNotNull { b -> j.rute[b.id]?.let { b to it.last() } }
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
        val j = jaringan[s.nomor]
        j.rute.clear()
        j.urutan = s.gedung.filter { it.jenis != JenisBangunan.CANDI && !it.jenis.pertahanan && it.selesai && !it.runtuh }
            .sortedBy { hypot((it.x - s.candi.x).toFloat(), (it.y - s.candi.y).toFloat()) }
        val petak = HashSet<Int>()
        j.rencana = petak
        petak.add(pintu(s.candi) ?: return)
        for (b in j.urutan) {
            // Jalan berakhir tepat di depan pintu; sisi lain hanya bila pintunya terhalang.
            val r = cariRute(b, petak, if (b.jenis.pesisir) sekeliling(b) else sisiPintu(b))
                ?: (if (b.jenis.berpagar || b.jenis.pesisir) null else cariRute(b, petak, sisiLain(b))) ?: continue
            j.rute[b.id] = r
            petak.addAll(r)
        }
        // Jalan ramai yang terputus dari jaringan, mis. karena ada bangunan di tengahnya, ditinggalkan.
        val sisa = j.ramai.filterTo(LinkedHashSet()) { it !in petak && bisaJalan(it % peta.lebar, it / peta.lebar) }
        j.ramai.clear()
        do {
            val sambung = sisa.filter { p -> (-1..1).any { dy -> (-1..1).any { dx -> p + dy * peta.lebar + dx in petak } } }
            sisa.removeAll(sambung.toSet())
            j.ramai.addAll(sambung)
            petak.addAll(sambung)
        } while (sambung.isNotEmpty())
    }

    private fun sisiPintu(b: Bangunan) = listOf(b.setengahX + 1 to 0)

    /** Dermaga didatangi dari sisi mana pun yang ada daratnya. */
    private fun sekeliling(b: Bangunan) = (-b.setengahY - 1..b.setengahY + 1).flatMap { dy -> (-b.setengahX - 1..b.setengahX + 1).map { it to dy } }
        .filter { (dx, dy) -> (abs(dx) > b.setengahX) != (abs(dy) > b.setengahY) }

    private fun sisiLain(b: Bangunan) = listOf(0 to b.setengahY + 1, -b.setengahX - 1 to 0, 0 to -b.setengahY - 1)

    /** Ruas jalan lama milik [s] yang tidak lagi direncanakan siapa pun; null bila tidak ada. */
    fun petakUsang(s: Pihak, dipesan: Set<Int> = emptySet(), hanya: Int = -1): Int? {
        if (s.kalah) return null
        val milik = jaringan[s.nomor]
        fun usang(p: Int) = p !in dipesan && jaringan.none { p in it.rencana }
        return if (hanya in milik.jalan) hanya.takeIf(::usang) else milik.jalan.firstOrNull(::usang)
    }

    /** Bongkar satu petak jalan lama. */
    fun bongkar(p: Int) {
        if (p in jalan) hapus(p)
    }

    private fun pohon(x: Int, y: Int) = peta.sumberDi(x, y) == Sumber.KAYU && peta.medan(x, y) == Medan.HUTAN

    private fun bisaJalan(x: Int, y: Int) = (!peta.adaBangunan(x, y) || peta.adaGerbang(x, y)) && !peta.diAlun(x, y) &&
        (peta.bisaDilalui(x, y) || pohon(x, y))

    // Ruang kerja [cariRute], dipakai ulang supaya tidak tersendat saat jaringan disusun.
    private val biaya = FloatArray(peta.lebar * peta.tinggi * 5)
    private val dari = IntArray(peta.lebar * peta.tinggi * 5)
    private val cap = IntArray(peta.lebar * peta.tinggi * 5)
    private var pencarian = 0

    /**
     * Rute termurah (Dijkstra) dari [sisi] bangunan [b] ke petak mana pun di [jaringan], diurutkan
     * dari jaringan ke bangunan. Pohon boleh ditembus bila jalan memutarnya lebih jauh; petak yang
     * membuat jalan jadi selebar dua petak dihindari.
     */
    private fun cariRute(b: Bangunan, jaringan: Set<Int>, sisi: List<Pair<Int, Int>>) =
        cariRute(sisi.filter { (dx, dy) -> bisaJalan(b.x + dx, b.y + dy) }.map { (dx, dy) -> (b.y + dy) * peta.lebar + b.x + dx }, jaringan)

    /** Seperti di atas, mulai dari petak-petak [awal]. Bila [jejak] diisi, pohon tidak ditebang dan jejak yang ramai diikuti. */
    private fun cariRute(
        awal: List<Int>, jaringan: Set<Int>, jejak: Map<Int, Float>? = null, lewatSungai: Boolean = true, batas: Float = BATAS_RUTE,
    ): List<Int>? {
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
            if (jejak != null && (jejak[p] ?: 0f) >= 2f) h *= HEMAT_JEJAK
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
        // Keadaan = petak * 5 + arah datang (4 = titik awal). Hanya melangkah searah petak dan tiap
        // belokan dikenai biaya, supaya jalannya lurus.
        for (p in awal) catat(p * 5 + 4, harga(p % w, p / w), -1)
        while (antre.isNotEmpty()) {
            val (k, keadaan) = antre.poll()
            if (k > biaya[keadaan]) continue
            val p = keadaan / 5
            val datang = keadaan % 5
            if (p in jaringan) return generateSequence(keadaan) { q -> dari[q].takeIf { it >= 0 } }.map { it / 5 }.toList()
            if (k > batas) break
            val x = p % w
            val y = p / w
            for ((arah, d) in LURUS.withIndex()) {
                val (dx, dy) = d
                if (!bisaJalan(x + dx, y + dy) || jejak != null && pohon(x + dx, y + dy)) continue
                if (!lewatSungai && peta.medan(x + dx, y + dy) == Medan.SUNGAI) continue
                val t = (y + dy) * w + x + dx
                // Menyusuri jalan yang sudah ada tepat di sebelahnya membuat jalan dobel.
                val sisi = if (dx != 0) w else 1
                val sejajar = !(p in jaringan && t in jaringan) && (ada(p + sisi) && ada(t + sisi) || ada(p - sisi) && ada(t - sisi))
                val belok = if (datang == 4 || datang == arah) 0f else HARGA_BELOK
                catat(t * 5 + arah, k + harga(x + dx, y + dy) + belok + if (sejajar) 6f else 0f, keadaan)
            }
        }
        return null
    }

    /**
     * Rute jalan dari salah satu petak [awal] (di kampung) ke jalan atau pintu candi [s], diurutkan dari
     * kampung. null bila tidak tersambung lewat darat atau terlalu jauh.
     */
    fun ruteVasal(s: Pihak, awal: List<Int>): List<Int>? {
        val tujuan = HashSet(jaringan[s.nomor].jalan)
        pintu(s.candi)?.let(tujuan::add)
        if (tujuan.isEmpty()) return null
        val boleh = awal.filter { bisaJalan(it % peta.lebar, it / peta.lebar) }
        return cariRute(boleh, tujuan, batas = BATAS_RUTE_VASAL)?.asReversed()
    }

    fun bisaAspal(p: Int) = bisaJalan(p % peta.lebar, p / peta.lebar)

    /** Petak jalan vasal: bukan bagian jaringan kota mana pun, jadi tidak dibongkar tukang. */
    fun aspalVasal(p: Int) = aspalkan(p)

    /** Satu petak jalan vasal yang terbengkalai hilang, kecuali kota sudah memakai atau merencanakannya. */
    fun rusakkan(p: Int) {
        if (p !in jalan || jaringan.any { p in it.jalan }) return
        val pemakai = jaringan.firstOrNull { p in it.rencana }
        if (pemakai != null) pemakai.jalan.add(p) else hapus(p)
    }

    /** Jadikan satu petak jalan milik [s]; pohon di petak itu ditebang. */
    fun aspal(s: Pihak, p: Int) {
        if (aspalkan(p)) jaringan[s.nomor].jalan.add(p)
        jaringan[s.nomor].ditata = false
    }

    /** true bila petak itu baru menjadi jalan. */
    private fun aspalkan(p: Int): Boolean {
        val x = p % peta.lebar
        val y = p / peta.lebar
        if (pohon(x, y)) {
            peta.tebang(p)
            daratan.buka(p)
        }
        // Tidak ada tunggul atau bekas semak di tengah jalan.
        peta.bersihkan(p)
        val baru = jalan.add(p)
        peta.berubah.add(p)
        peta.jalanTanah[p] = true
        peta.adaJalanTanah = true
        return baru
    }

    /**
     * Petak jalan berikutnya yang perlu dibuat tukang istana, di luar yang sudah [dipesan];
     * null bila tidak ada lagi.
     */
    fun petakJalanBerikut(s: Pihak, dipesan: Set<Int> = emptySet()): Int? {
        if (s.kalah) return null
        val j = jaringan[s.nomor]
        for (b in j.urutan) {
            return j.rute[b.id]?.firstOrNull { it !in jalan && it !in dipesan } ?: continue
        }
        return j.ramai.firstOrNull { it !in jalan && it !in dipesan }
    }

    /** Perempuan yang tinggal di rumah [b]; bila tidak ada, yang terdekat. */
    fun penghuni(s: Pihak, b: Bangunan): Insan? {
        val rumah = rumah(s)
        val perempuan = insan.filter { it.pihak == s.nomor && it.jenis == Jiwa.PEREMPUAN && !it.tidur }
        return perempuan.firstOrNull { rumah[it.urut % rumah.size] === b }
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
    fun calonJalan(p: Int) = p in jalan || jaringan.any { p in it.rencana }

    private fun petakDi(x: Float, y: Float) = floor(y).toInt() * peta.lebar + floor(x).toInt()

    private fun lowong(x: Float, y: Float): Boolean {
        val tx = floor(x).toInt()
        val ty = floor(y).toInt()
        return peta.bisaDilalui(tx, ty) && !peta.adaBangunan(tx, ty) && peta.medan(tx, ty) != Medan.SUNGAI &&
            sumur.none { it.x == tx && it.y == ty }
    }

    /** Menata sumur lalu obor kerajaan [s] menurut jalan dan bangunan sekarang. Obor yang tetap di tempat tidak padam. */
    private fun tata(s: Pihak) {
        val j = jaringan[s.nomor]
        j.ditata = true
        if (s.kalah) return
        tataSumur(s)
        val baru = ArrayList<Obor>()
        // Rumah, lumbung, dan barak gambarnya lebih lebar dari tapaknya: obor di situ tampak menembusnya.
        fun tertimpa(x: Float, y: Float) = s.gedung.any { b ->
            val dx = x - (b.x + 0.5f)
            val dy = y - (b.y + 0.5f)
            !b.runtuh && when {
                b.jenis == JenisBangunan.BARAK -> dx in -1.1f..1.25f && dy in -0.9f..1.1f
                b.jenis == JenisBangunan.RUMAH || b.jenis == JenisBangunan.LUMBUNG -> dx in -1.0f..1.25f && dy in -0.7f..0.7f
                else -> false
            }
        }
        fun coba(x: Float, y: Float, jarak: Float): Boolean {
            if (!lowong(x, y) || peta.diAlun(floor(x).toInt(), floor(y).toInt()) || tertimpa(x, y) || jarakKeJalan(x, y) < JARAK_TEPI || baru.any { hypot(it.x - x, it.y - y) < jarak }) return false
            baru.add(j.obor.firstOrNull { it.x == x && it.y == y } ?: Obor(x, y, s.nomor))
            return true
        }
        // Di depan tiap bangunan, di samping jalan masuknya.
        for (b in s.gedung) {
            if (!b.selesai || b.runtuh || b.jenis.pertahanan) continue
            val ujung = j.rute[b.id]?.lastOrNull() ?: pintu(b)
            val arah = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1).sortedByDescending { (dx, dy) ->
                if (ujung == null) 0 else (ujung % peta.lebar - b.x) * dx + (ujung / peta.lebar - b.y) * dy
            }
            run {
                for ((dx, dy) in arah) for (geser in floatArrayOf(0.8f, -0.8f, 1.3f, -1.3f)) {
                    val jauh = (if (dx != 0) b.setengahX else b.setengahY) + 0.85f
                    if (coba(b.x + 0.5f + dx * jauh - dy * geser, b.y + 0.5f + dy * jauh + dx * geser, 1f)) return@run
                }
            }
        }
        // Di persimpangan: petak jalan bercabang tiga atau lebih.
        for (p in j.jalan) {
            if (sambungan(p).size < 3) continue
            val cx = p % peta.lebar + 0.5f
            val cy = p / peta.lebar + 0.5f
            if (baru.any { hypot(it.x - cx, it.y - cy) < 1.8f }) continue
            SEKITAR_SIMPANG.any { (dx, dy) -> coba(cx + dx, cy + dy, 1.8f) }
        }
        // Obor kecil di sudut dan tengah tepi alun-alun.
        for (a in peta.alun) if (a.kode == s.kerajaan.kode) for (x in floatArrayOf(a.x + 0.3f, a.x + a.lebar - 0.3f)) {
            for (y in floatArrayOf(a.y + 0.3f, a.y + a.tinggi / 2f, a.y + a.tinggi - 0.3f)) {
                baru.add(j.obor.firstOrNull { it.x == x && it.y == y } ?: Obor(x, y, s.nomor, kecil = true))
            }
        }
        j.obor.clear()
        j.obor.addAll(baru)
    }

    private fun tempatSumur(x: Int, y: Int): Boolean =
        peta.medan(x, y) == Medan.DATARAN && (peta.bisaDilalui(x, y) || peta.adaSumur(x, y)) && peta.sumberDi(x, y) == null &&
            !peta.diAlun(x, y) && y * peta.lebar + x !in jalan && (-1..1).all { dy -> (-1..1).all { dx -> !peta.adaBangunan(x + dx, y + dy) } }

    /** Sumur yang tertimpa bangunan atau jalan hilang. */
    private fun tataSumur(s: Pihak) {
        cabutSumur { it.pihak == s.nomor && !tempatSumur(it.x, it.y) }
    }

    private fun cabutSumur(syarat: (Sumur) -> Boolean) {
        val buang = sumur.filter(syarat)
        sumur.removeAll(buang)
        for (u in buang) {
            peta.aturSumur(u.x, u.y, false)
            daratan.ubah(u.x, u.y, u.x, u.y)
        }
    }

    /** Sumur yang dibuat tukang istana. */
    fun bangunSumur(u: Sumur) {
        if (!tempatSumur(u.x, u.y) || peta.adaSumur(u.x, u.y)) return
        sumur.add(u)
        peta.aturSumur(u.x, u.y, true)
        daratan.ubah(u.x, u.y, u.x, u.y)
        jaringan[u.pihak].ditata = false
    }

    /**
     * Tempat sumur berikutnya: satu sumur, ditambah satu tiap tiga rumah, paling banyak
     * [MAKS_SUMUR]; null bila sudah cukup atau tidak ada tempat.
     */
    fun rencanaSumur(s: Pihak): Sumur? {
        if (s.kalah) return null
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

    fun tulis(k: Penulis) {
        k.bulat(acak.keadaan)
        k.bulat(insan.size)
        for (i in insan) {
            k.bulat(i.jenis.ordinal); k.bulat(i.pihak); k.pecahan(i.x); k.pecahan(i.y); k.bulat(i.arah); k.pecahan(i.tempuh)
            k.bulat(i.kegiatan.ordinal); k.pecahan(i.lama); k.benar(i.tidur); k.benar(i.membawaAir)
            k.bulat(i.niat?.ordinal ?: -1); k.bulat(i.air); k.pecahan(i.rehat); k.bulat(i.urut); k.benar(i.putri)
            k.bulat(i.teman?.let(insan::indexOf) ?: -1)
            k.jalur(i.jalur)
        }
        k.bulat(jalan.size)
        for (p in jalan) k.bulat(p)
        k.bulat(sumur.size)
        for (u in sumur) { k.bulat(u.x); k.bulat(u.y); k.bulat(u.pihak); k.pecahan(u.lamaKotor) }
        k.pecahan(jedaTelaah); k.bulat(giliranTelaah); k.pecahan(umurJejak)
        for (j in jaringan) {
            k.daftar(j.jalan)
            k.bulat(j.rute.size)
            for ((id, r) in j.rute.toSortedMap()) { k.bulat(id); k.daftar(r) }
            k.daftar(j.urutan.map { it.id })
            k.daftar(j.rencana.sorted())
            k.bulat(j.keadaan); k.bulat(j.banyakGedung); k.benar(j.ditata)
            k.bulat(j.obor.size)
            for (o in j.obor) { k.pecahan(o.x); k.pecahan(o.y); k.benar(o.nyala); k.benar(o.dipesan); k.benar(o.kecil) }
            k.bulat(j.jejak.size)
            for ((p, n) in j.jejak) { k.bulat(p); k.pecahan(n) }
            k.daftar(j.ramai)
        }
    }

    /** [bangunan] mencari bangunan menurut nomornya. [lama] = simpanan dari sebelum ada alun-alun dan pasar. */
    fun baca(k: Pembaca, lama: Boolean, bangunan: (Int) -> Bangunan?) {
        acak.keadaan = k.bulat()
        insan.clear()
        val teman = ArrayList<Int>()
        repeat(k.bulat()) {
            val jenis = Jiwa.values()[k.bulat()]
            val nomor = k.bulat(); val x = k.pecahan(); val y = k.pecahan(); val arah = k.bulat(); val tempuh = k.pecahan()
            val kegiatan = Kegiatan.values()[k.bulat()]; val lamanya = k.pecahan(); val tidur = k.benar(); val membawaAir = k.benar()
            val niat = Kegiatan.values().getOrNull(k.bulat()); val air = k.bulat(); val rehat = k.pecahan(); val urut = k.bulat()
            val i = Insan(jenis, nomor, x, y, if (lama) jenis == Jiwa.ANAK && giliranPutri(nomor) else k.benar())
            i.arah = arah; i.tempuh = tempuh; i.kegiatan = kegiatan; i.lama = lamanya; i.tidur = tidur; i.membawaAir = membawaAir
            i.niat = niat; i.air = air; i.rehat = rehat; i.urut = urut
            teman.add(if (lama) -1 else k.bulat())
            k.jalur(i.jalur)
            insan.add(i)
        }
        for ((n, i) in insan.withIndex()) i.teman = insan.getOrNull(teman[n])
        jalan.clear()
        repeat(k.bulat()) { jalan.add(k.bulat()) }
        peta.jalanTanah.fill(false)
        for (p in jalan) peta.jalanTanah[p] = true
        peta.adaJalanTanah = jalan.isNotEmpty()
        sumur.clear()
        repeat(k.bulat()) { sumur.add(Sumur(k.bulat(), k.bulat(), k.bulat()).also { if (!lama) it.lamaKotor = k.pecahan() }) }
        peta.tanpaSumur()
        for (u in sumur) peta.aturSumur(u.x, u.y, true)
        if (!lama) { jedaTelaah = k.pecahan(); giliranTelaah = k.bulat(); umurJejak = k.pecahan() }
        for ((n, j) in jaringan.withIndex()) {
            j.jalan.clear(); j.jalan.addAll(k.daftar())
            j.rute.clear()
            repeat(k.bulat()) { val id = k.bulat(); j.rute[id] = k.daftar() }
            j.urutan = k.daftar().mapNotNull(bangunan)
            j.rencana = HashSet(k.daftar())
            j.keadaan = k.bulat(); j.banyakGedung = k.bulat(); j.ditata = k.benar()
            j.obor.clear()
            repeat(k.bulat()) {
                val x = k.pecahan(); val y = k.pecahan(); val nyala = k.benar(); val dipesan = k.benar()
                j.obor.add(Obor(x, y, n, !lama && k.benar()).also { it.nyala = nyala; it.dipesan = dipesan })
            }
            j.jejak.clear(); j.ramai.clear()
            if (!lama) {
                repeat(k.bulat()) { val p = k.bulat(); j.jejak[p] = k.pecahan() }
                j.ramai.addAll(k.daftar())
            }
        }
        kumpulkanObor()
    }

    companion object {
        /** Harga menembus petak berpohon, dibanding 1 untuk tanah biasa. */
        const val HARGA_POHON = 2.5f
        /** Potongan harga petak yang sudah berupa jalan. */
        private const val HEMAT_JALAN_LAMA = 0.8f
        /** Potongan harga petak yang sering diinjak, saat mencari jalan ramai. */
        private const val HEMAT_JEJAK = 0.6f
        private const val BATAS_RUTE = 150f
        private const val BATAS_RUTE_VASAL = 400f
        private const val HARGA_BELOK = 1.5f
        private val LURUS = listOf(1 to 0, 0 to 1, -1 to 0, 0 to -1)
        /** Diinjak sebanyak ini baru dianggap layak dijadikan jalan; jejaknya luntur separuh tiap [DETIK_LUNTUR]. */
        const val AMBANG_JEJAK = 5f
        const val DETIK_TELAAH = 6f
        private const val DETIK_LUNTUR = 90f
        /** Jalan ramai sedikitnya sejauh ini dari jalan yang sudah ada, dan sebanyak ini tiap kerajaan. */
        private const val JARAK_RAMAI = 3
        const val MAKS_RAMAI = 160
        /** Jembatan karena sering direnangi: selebar ini sungainya, sejauh ini dari jembatan lain, dan sepanjang ini sambungannya. */
        private const val MAKS_BENTANG = 8
        private const val JARAK_ANTAR_JEMBATAN = 5
        private const val MAKS_SAMBUNG = 25
        private const val JAUH_MAKS = 12
        private const val RADIUS_RAMAI = 45f
        /** Celah di antara lapak, dihitung dari tengah pasar. */
        private val LORONG_PASAR = listOf(-0.2f to 0.0f, 0.25f to 0.65f, 0.45f to -0.45f, -0.15f to -0.45f, 0.75f to 0.85f, 0.2f to 0.05f)
        const val PELUANG_PASAR = 0.3f
        /** Peluang seseorang mencari teman mengobrol sesudah rehat, sejauh apa, dan berapa lama. */
        const val PELUANG_NGOBROL = 0.3f
        const val JARI_NGOBROL = 7f
        const val DETIK_NGOBROL = 6f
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
