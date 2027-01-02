package id.aon.inti

import kotlin.math.floor

/** Keadaan satu kampung selama permainan: siapa tuannya dan sekuat apa penjaganya. */
class StatusKampung internal constructor(val kampung: Kampung) {
    /** Nomor pihak yang menjadikannya vasal; -1 = masih merdeka. */
    var tuan = -1
        internal set
    /** Nyawa tiap penjaga; 0 = gugur. */
    internal val darah = FloatArray(PENJAGA) { NYAWA_ORANG }
    /** Nyawa seluruh penjaga. */
    val nyawa get() = darah.sum()
    /** Urutan dikuasai; tuan yang punya banyak vasal mendapat peti penuh dari yang paling lama. */
    internal var urutan = 0
    /** Detik sejak terakhir diserang. */
    internal var tenang = LAMA_TENANG
    /** Letak tiap penjaga, titik ronda yang ditujunya, dan jeda sampai ia menusuk lagi. */
    internal val letakX = FloatArray(PENJAGA) { kampung.x + POS[it].first + 0.5f }
    internal val letakY = FloatArray(PENJAGA) { kampung.y + POS[it].second + 0.5f }
    internal val ronda = IntArray(PENJAGA) { it * RONDA.size / PENJAGA }
    internal val jedaPukul = FloatArray(PENJAGA)
    /** Arah hadap, sedang melangkah, dan petak yang sudah ditempuh tiap penjaga; hanya untuk layar. */
    private val arah = IntArray(PENJAGA) { 1 }
    private val berjalan = BooleanArray(PENJAGA)
    private val tempuh = FloatArray(PENJAGA)

    /** Jalan ke kota tuannya, dari kampung, dan berapa petaknya yang sudah dikerjakan. */
    internal var rute: List<Int> = emptyList()
    /** Detik pertumbuhan yang sudah terkumpul. */
    internal var umur = 0f
    /** Tahap perkembangan, 1 sampai [Vasal.TAHAP_MAKS]. */
    val tahap get() = 1 + Vasal.UMUR_TAHAP.count { umur >= it }
    internal var dibuat = 0
    internal var lamaBuat = 0f
    val sedangMembangun get() = dibuat < rute.size

    val penjaga get() = darah.count { it > 0f }
    fun hidup(i: Int) = darah.getOrElse(i) { 0f } > 0f
    fun nyawaPenjaga(i: Int) = darah[i]
    val diserang get() = tenang < 1.5f

    /** Petak tempat penjaga ke-[i] sedang berada. */
    fun tempatPenjaga(i: Int) = floor(letakX[i]).toInt() to floor(letakY[i]).toInt()

    fun xPenjaga(i: Int) = letakX[i]
    fun yPenjaga(i: Int) = letakY[i]
    fun arahPenjaga(i: Int) = arah[i]
    fun penjagaBerjalan(i: Int) = berjalan[i]
    fun tempuhPenjaga(i: Int) = tempuh[i]
    /** Kemajuan satu tusukan: 0 saat mengena, mendekati 1 sebelum tusukan berikutnya; -1 = tidak sedang menusuk. */
    fun tusukanPenjaga(i: Int) = if (jedaPukul[i] > 0f) 1f - jedaPukul[i] / Vasal.JEDA_PENJAGA else -1f

    /** Penjaga ke-[i] kembali ke tempat asalnya. */
    internal fun pulangkan(i: Int) {
        letakX[i] = kampung.x + POS[i].first + 0.5f
        letakY[i] = kampung.y + POS[i].second + 0.5f
        jedaPukul[i] = 0f
        berjalan[i] = false
    }

    internal fun hadapkan(i: Int, dx: Float, dy: Float) {
        arah[i] = arahKe(dx, dy)
        berjalan[i] = false
    }

    /**
     * Melangkah lurus ke ([tx], [ty]); bila terhalang, menyusuri satu sumbunya. false = tidak bisa maju.
     */
    internal fun melangkah(i: Int, tx: Float, ty: Float, langkah: Float, bisa: (Int, Int) -> Boolean): Boolean {
        val x = letakX[i]
        val y = letakY[i]
        val dx = tx - x
        val dy = ty - y
        val jarak = hypot(dx, dy)
        berjalan[i] = false
        if (jarak <= 0f) return false
        val l = minOf(langkah, jarak)
        val mx = dx / jarak * l
        val my = dy / jarak * l
        for ((ax, ay) in listOf(mx to my, mx to 0f, 0f to my)) {
            val maju = hypot(ax, ay)
            if (maju < l / 2 || !bisa(floor(x + ax).toInt(), floor(y + ay).toInt())) continue
            letakX[i] = x + ax
            letakY[i] = y + ay
            arah[i] = arahKe(ax, ay)
            berjalan[i] = true
            tempuh[i] += maju
            return true
        }
        return false
    }

    companion object {
        const val PENJAGA = 5
        const val NYAWA_ORANG = 70f
        const val NYAWA_PENUH = PENJAGA * NYAWA_ORANG
        internal const val LAMA_TENANG = 8f
        private val POS = listOf(2 to 0, 2 to 1, 0 to 2, -1 to -3, 1 to -3)
        /** Titik ronda keliling wilayah, dihitung dari rumah kepalanya. */
        internal val RONDA = listOf(5 to 0, 5 to 5, 0 to 5, -5 to 5, -5 to 0, -5 to -5, 0 to -5, 5 to -5)
    }
}

/** Pesan untuk satu pihak tentang vasalnya, dibaca layar. */
class KabarVasal(
    val pihak: Int, val teks: String,
    /** Hasil yang melayang di peta di ([x], [y]), mis. "+20 emas"; kosong = cukup pesannya. */
    val angka: List<String> = emptyList(), val x: Float = 0f, val y: Float = 0f,
)

/** Jalan yang bisa dibuat dari vasal: [petak] baru sepanjang rute dan batu biayanya. */
class RencanaJalan(internal val rute: List<Int>, val petak: Int, val batu: Int, val halangan: String?)

object Vasal {
    /** Satu batu untuk sekian petak jalan, paling sedikit [BATU_MIN]. */
    const val PETAK_PER_BATU = 4
    const val BATU_MIN = 5
    internal const val DETIK_PASANG = 1f
    /** Melewati petak yang sudah berjalan. */
    internal const val DETIK_LEWAT = 0.3f
    /** Bagian awal waktu memasang yang dipakai melangkah ke tempat kerja. */
    internal const val PORSI_JALAN = 0.35f
    internal const val DETIK_RUSAK = 2f
    /** Detik tumbuh untuk naik ke tahap 2 dan 3; wilayah yang sudah menjadi vasal tumbuh dua kali lebih cepat. */
    internal val UMUR_TAHAP = floatArrayOf(1200f, 2880f)
    const val TAHAP_MAKS = 3
    const val UPETI = 150
    const val PETI_EMAS = 40
    const val PETI_LAIN = 60
    /** Vasal sesudah yang ketiga hanya memberi separuh. */
    const val PETI_PENUH = 3
    internal const val LUKA_PENJAGA = 6
    internal const val JEDA_PENJAGA = 1.5f
    /** Nyawa penjaga yang pulih tiap detik saat tidak diserang. */
    internal const val PULIH = 2f
    /** Penjaga mendatangi penyerang yang sejauh ini dari rumah kepala wilayahnya. */
    internal const val JARI_JAGA = 12f
    /** Tombak hanya mengenai lawan sedekat ini, sama seperti prajurit. */
    internal const val JANGKAU_TOMBAK = Permainan.JANGKAUAN
    /** Petak per detik saat meronda dan saat mendatangi penyerang. */
    internal const val LAJU_RONDA = 0.7f
    internal const val LAJU_KEJAR = 1.5f
    /** Lawan komputer baru mengincar vasal sesudah detik ke-sekian. */
    internal const val MULAI_REBUT = 1200f
    /** Lawan komputer baru memberi upeti sesudah detik ke-sekian, supaya pemain sempat lebih dulu. */
    internal const val MULAI_UPETI = 600f
}

/** Keadaan kampung ke-[i] di peta. */
fun Permainan.statusKampung(i: Int): StatusKampung = peta.kampung[i].let { k -> daftarVasal.getOrPut(k.kode) { StatusKampung(k) } }

fun Permainan.semuaStatusKampung() = peta.kampung.indices.map { statusKampung(it) }

fun Permainan.alasanTidakBisaUpeti(i: Int, nomor: Int = sudut): String? {
    val s = statusKampung(i)
    val p = pihak[nomor]
    return when {
        s.tuan == nomor -> "Sudah menjadi vasalmu"
        s.tuan >= 0 -> "Sudah vasal ${pihak[s.tuan].kerajaan.nama}: rebut dengan pasukan"
        s.diserang -> "Sedang diserang"
        p.kabut?.dijelajahi(s.kampung.x, s.kampung.y) == false -> "Belum dijelajahi"
        punya(p, Sumber.EMAS) < Vasal.UPETI -> "Emas kurang (perlu ${Vasal.UPETI})"
        else -> null
    }
}

/** Rangkul kampung merdeka dengan upeti emas. */
internal fun Permainan.beriUpeti(i: Int, nomor: Int): Boolean {
    if (i !in peta.kampung.indices || hasil != null || alasanTidakBisaUpeti(i, nomor) != null) return false
    bayar(pihak[nomor], Sumber.EMAS, Vasal.UPETI)
    jadikanVasal(statusKampung(i), nomor)
    return true
}

fun Permainan.rencanaJalanVasal(i: Int, nomor: Int = sudut): RencanaJalan {
    val s = statusKampung(i)
    fun gagal(alasan: String) = RencanaJalan(emptyList(), 0, 0, alasan)
    if (s.tuan != nomor) return gagal("Bukan vasalmu")
    if (s.sedangMembangun) return gagal("Jalan sedang dikerjakan")
    val k = s.kampung
    val awal = listOf(2 to 0, 0 to 2, -2 to 0, 0 to -2).map { (dx, dy) -> (k.y + dy) * peta.lebar + k.x + dx }
    val rute = kota.ruteVasal(pihak[nomor], awal) ?: return gagal("Tidak ada jalan darat ke sana")
    val baru = rute.count { !peta.jalanTanah[it] }
    if (baru == 0) return gagal("Jalan sudah tersambung")
    val batu = maxOf(Vasal.BATU_MIN, baru / Vasal.PETAK_PER_BATU)
    return RencanaJalan(rute, baru, batu, if (punya(pihak[nomor], Sumber.BATU) < batu) "Batu kurang (perlu $batu)" else null)
}

internal fun Permainan.bangunJalanVasal(i: Int, nomor: Int): Boolean {
    if (i !in peta.kampung.indices || hasil != null) return false
    val r = rencanaJalanVasal(i, nomor)
    if (r.halangan != null) return false
    bayar(pihak[nomor], Sumber.BATU, r.batu)
    statusKampung(i).let { it.rute = r.rute; it.dibuat = 0; it.lamaBuat = 0f }
    return true
}

/** Jalan vasal yang lepas masuk antrean rusak; urutannya acak tetapi sama di semua HP. */
private fun Permainan.telantarkanJalan(s: StatusKampung) {
    jalanRusak.addAll(s.rute.take(s.dibuat).sortedBy { Peta.acak(it % peta.lebar, it / peta.lebar) })
    s.rute = emptyList()
    s.dibuat = 0
}

private fun Permainan.perluDipasang(p: Int) = !peta.jalanTanah[p] && kota.bisaAspal(p)

/** Seorang pekerja jalan vasal: yang memasang, atau [pembawa] batu di belakangnya. */
class PekerjaJalan(
    val x: Float, val y: Float, val arah: Int, val berjalan: Boolean, val memasang: Boolean, val pembawa: Boolean,
    val tempuh: Float,
)

/**
 * Regu pembuat jalan dari vasal ke-[i]: berjalan ke petak berikutnya lalu memasangnya. Hanya untuk layar;
 * letaknya dihitung dari kemajuan jalan. Kosong bila tidak sedang membangun atau sedang diserang.
 */
fun Permainan.pekerjaJalan(i: Int): List<PekerjaJalan> {
    val s = statusKampung(i)
    if (!s.sedangMembangun || s.diserang) return emptyList()
    val pasang = perluDipasang(s.rute[s.dibuat])
    val lama = if (pasang) Vasal.DETIK_PASANG else Vasal.DETIK_LEWAT
    val bagian = (s.lamaBuat / lama).coerceIn(0f, 1f)
    val porsiJalan = if (pasang) Vasal.PORSI_JALAN else 1f
    val berjalan = bagian < porsiJalan
    val maju = (bagian / porsiJalan).coerceAtMost(1f)
    fun petak(n: Int) = s.rute[n.coerceIn(0, s.rute.size - 1)].let { it % peta.lebar to it / peta.lebar }
    return (0..2).map { mundur ->
        val (ax, ay) = petak(s.dibuat - 2 - mundur)
        val (bx, by) = petak(s.dibuat - 1 - mundur)
        val (tx, ty) = petak(s.dibuat - mundur)
        val bergerak = berjalan && (ax != bx || ay != by)
        val arah = if (bergerak) arahKe((bx - ax).toFloat(), (by - ay).toFloat()) else arahKe((tx - bx).toFloat(), (ty - by).toFloat())
        // Pembawa batu berjalan di tepi jalan supaya tidak menumpuk.
        val tepi = if (mundur == 0) 0f else if (mundur == 1) 0.22f else -0.22f
        PekerjaJalan(
            ax + (bx - ax) * maju + 0.5f + tepi, ay + (by - ay) * maju + 0.5f - tepi, arah,
            bergerak, mundur == 0 && !berjalan, mundur > 0, s.dibuat + maju,
        )
    }
}

/** Warga kampung memasang jalan petak demi petak, dan jalan yang terbengkalai hilang pelan-pelan. */
private fun Permainan.majukanJalanVasal(detik: Float) {
    for (i in peta.kampung.indices) {
        val s = statusKampung(i)
        if (!s.sedangMembangun || s.diserang) continue
        s.lamaBuat += detik
        val p = s.rute[s.dibuat]
        val pasang = perluDipasang(p)
        val lama = if (pasang) Vasal.DETIK_PASANG else Vasal.DETIK_LEWAT
        if (s.lamaBuat < lama) continue
        s.lamaBuat -= lama
        if (pasang) {
            kota.aspalVasal(p)
            jalanRusak.remove(p)
        }
        s.dibuat++
    }
    if (jalanRusak.isEmpty()) return
    lamaRusak += detik
    if (lamaRusak < Vasal.DETIK_RUSAK) return
    lamaRusak -= Vasal.DETIK_RUSAK
    val dipakai = peta.kampung.indices.flatMapTo(HashSet()) { statusKampung(it).rute }
    while (jalanRusak.isNotEmpty()) {
        val p = jalanRusak.first()
        jalanRusak.remove(p)
        if (p in dipakai || !peta.jalanTanah[p]) continue
        kota.rusakkan(p)
        break
    }
}

private fun Permainan.jadikanVasal(s: StatusKampung, nomor: Int) {
    s.tuan = nomor
    s.urutan = ++urutanVasal
    for (p in pihak) for (w in p.unit) if (p.nomor == nomor && w.serbuKampung >= 0 && peta.kampung[w.serbuKampung] === s.kampung) w.serbuKampung = -1
    kabarVasal.add(KabarVasal(nomor, "Wilayah ${s.kampung.nama} kini vasalmu"))
}

/**
 * Pasukan darat [regu] menyerang wilayah vasal ke-[i]; mengembalikan banyaknya yang berangkat. Dengan [kunci],
 * mereka mengincar penjaga itu dulu; tanpa itu, penjaga terdekat.
 */
internal fun Permainan.suruhSerbuKampung(regu: List<Warga>, i: Int, kunci: Int = -1): Int {
    if (i !in peta.kampung.indices) return 0
    val s = statusKampung(i)
    var berangkat = 0
    for (w in regu) {
        if (w.pihak == s.tuan || !w.tempur || w.jenis.laut || w.jenis.daya == 0) continue
        val sasaran = if (s.hidup(kunci)) s.tempatPenjaga(kunci) else null
        val t = (if (sasaran != null) tempatBerdiri(w, sasaran.first, sasaran.second, 0, 0, berbagi = true)
            else tempatBerdiri(w, s.kampung.x, s.kampung.y, 2, 2, berbagi = true)) ?: continue
        w.berhenti()
        w.jalur.clear()
        w.serbuKampung = i
        w.incarPenjaga = if (sasaran != null) kunci else -1
        tuju(w, t)
        berangkat++
    }
    return berangkat
}

/** Dipanggil untuk penyerang kampung yang sedang tidak bertarung dengan orang lain dan sudah berhenti. */
internal fun Permainan.serbuKampung(w: Warga, detik: Float) {
    if (w.serbuKampung !in peta.kampung.indices) { w.serbuKampung = -1; return }
    val s = statusKampung(w.serbuKampung)
    if (w.pihak == s.tuan) { w.serbuKampung = -1; w.menyerang = false; return }
    if (!s.hidup(w.incarPenjaga)) w.incarPenjaga = -1
    val n = if (w.incarPenjaga >= 0) w.incarPenjaga else (0 until StatusKampung.PENJAGA).filter { s.hidup(it) }
        .minByOrNull { hypot(s.letakX[it] - w.x, s.letakY[it] - w.y) } ?: return
    val (gx, gy) = s.tempatPenjaga(n)
    val dx = s.letakX[n] - w.x
    val dy = s.letakY[n] - w.y
    if (hypot(dx, dy) <= jangkauan(w) || bersebelahan(w, gx, gy, 0, 0)) {
        w.menyerang = true
        w.arah = arahKe(dx, dy)
        w.lamaSerang += detik
        if (w.lamaSerang >= w.jedaSerang) {
            w.lamaSerang -= w.jedaSerang
            catat(Bunyi.PUKUL, gx + 0.5f, gy + 0.5f, w.pihak)
            s.darah[n] = maxOf(0f, s.darah[n] - maxOf(1, w.daya))
            s.tenang = 0f
            if (s.tuan == sudut) peringatkan(gx + 0.5f, gy + 0.5f)
            if (s.penjaga == 0) taklukkan(s, w.pihak)
        }
    } else {
        w.menyerang = false
        val t = tempatBerdiri(w, gx, gy, 0, 0, berbagi = true)
        if (t == null || t == petak(w)) { w.serbuKampung = -1; return }
        tuju(w, t)
    }
}

private fun Permainan.taklukkan(s: StatusKampung, nomor: Int) {
    if (s.tuan >= 0) kabarVasal.add(KabarVasal(s.tuan, "Vasal ${s.kampung.nama} direbut ${pihak[nomor].kerajaan.nama}"))
    telantarkanJalan(s)
    // Yang ikut menyerbu berhenti mengayun.
    for (w in pihak[nomor].unit) if (w.serbuKampung >= 0 && peta.kampung[w.serbuKampung] === s.kampung) w.menyerang = false
    jadikanVasal(s, nomor)
    // Penjaga baru baru sedikit; sisanya pulih pelan-pelan.
    for (n in s.darah.indices) {
        s.darah[n] = if (n < 2) StatusKampung.NYAWA_ORANG else 0f
        s.pulangkan(n)
    }
}

/** Penjaga meronda dan membalas, pulih, dan vasal milik kerajaan yang runtuh merdeka lagi. */
internal fun Permainan.majukanVasal(detik: Float) {
    majukanJalanVasal(detik)
    for (i in peta.kampung.indices) {
        val s = statusKampung(i)
        if (s.tuan >= 0 && pihak[s.tuan].kalah) {
            s.tuan = -1
            telantarkanJalan(s)
        }
        s.tenang += detik
        // Pulih satu per satu.
        if (s.tenang >= StatusKampung.LAMA_TENANG) s.darah.indexOfFirst { it < StatusKampung.NYAWA_ORANG }.let { n ->
            if (n >= 0) {
                if (!s.hidup(n)) s.pulangkan(n)
                s.darah[n] = minOf(StatusKampung.NYAWA_ORANG, s.darah[n] + Vasal.PULIH * detik)
            }
        }
        majukanPenjaga(s, i, detik)
        if (s.tenang >= StatusKampung.LAMA_TENANG && s.tahap < Vasal.TAHAP_MAKS) {
            val lama = s.tahap
            s.umur += detik * if (s.tuan >= 0) 2 else 1
            if (s.tahap > lama) dirikanRumahBaru(s.kampung)
        }
    }
}

private val LETAK_RUMAH_BARU = listOf(3 to 2, 0 to -4, 4 to 0, -4 to 0, 3 to 4, -3 to 4, 3 to -4, -3 to -4)

/** Satu rumah lagi di tempat kosong pertama; tidak ada tempat berarti wilayahnya tetap segitu. */
private fun Permainan.dirikanRumahBaru(k: Kampung) {
    val diinjak = pihak.flatMapTo(HashSet()) { p -> p.unit.map { floor(it.x).toInt() to floor(it.y).toInt() } }
    val s = daftarVasal.getValue(k.kode)
    for (n in 0 until StatusKampung.PENJAGA) if (s.hidup(n)) diinjak.add(s.tempatPenjaga(n))
    val (x, y) = LETAK_RUMAH_BARU.map { (dx, dy) -> k.x + dx to k.y + dy }.firstOrNull { (x, y) ->
        (x - 1..x + 1).all { tx ->
            peta.bisaDilalui(tx, y) && !peta.adaBangunan(tx, y) && !peta.jalanTanah[y * peta.lebar + tx] && (tx to y) !in diinjak
        }
    } ?: return
    k.dirikanRumah(x, y)
    peta.tutup(x, y, 1, 0)
    daratan.ubah(x - 1, y, x + 1, y)
    kisi.segar = false
    alihkanJalur()
}

/** Tiap penjaga mendatangi penyerang terdekat dan menusuknya dari dekat; tanpa penyerang ia meronda. */
private fun Permainan.majukanPenjaga(s: StatusKampung, i: Int, detik: Float) {
    if (s.penjaga == 0) return
    val kx = s.kampung.x + 0.5f
    val ky = s.kampung.y + 0.5f
    val penyerang = pihak.flatMap { p -> p.unit.filter { it.serbuKampung == i && it.nyawa > 0 && hypot(it.x - kx, it.y - ky) <= Vasal.JARI_JAGA } }
    for (n in 0 until StatusKampung.PENJAGA) {
        if (!s.hidup(n)) continue
        s.jedaPukul[n] = maxOf(0f, s.jedaPukul[n] - detik)
        val x = s.letakX[n]
        val y = s.letakY[n]
        val lawan = penyerang.filter { it.nyawa > 0 }.minByOrNull { hypot(it.x - x, it.y - y) }
        if (lawan == null) {
            val (dx, dy) = StatusKampung.RONDA[s.ronda[n]]
            val tx = kx + dx
            val ty = ky + dy
            val maju = s.melangkah(n, tx, ty, Vasal.LAJU_RONDA * detik, peta::bisaDilalui)
            // Sampai, atau terhalang (air, pohon, rumah): ke titik berikutnya.
            if (!maju || hypot(tx - s.letakX[n], ty - s.letakY[n]) < 0.1f) s.ronda[n] = (s.ronda[n] + 1) % StatusKampung.RONDA.size
        } else if (hypot(lawan.x - x, lawan.y - y) > Vasal.JANGKAU_TOMBAK) {
            s.melangkah(n, lawan.x, lawan.y, Vasal.LAJU_KEJAR * detik, peta::bisaDilalui)
        } else {
            s.hadapkan(n, lawan.x - x, lawan.y - y)
            if (s.jedaPukul[n] > 0f) continue
            s.jedaPukul[n] = Vasal.JEDA_PENJAGA
            s.tenang = 0f
            kurangi(lawan, Vasal.LUKA_PENJAGA)
        }
    }
}

/** Tiap pagi setiap vasal mengirim satu peti ke tuannya. */
internal fun Permainan.kirimPeti() {
    val milik = semuaStatusKampung().filter { it.tuan >= 0 }.sortedBy { it.urutan }
    val urutan = IntArray(pihak.size)
    for (s in milik) {
        val jenis = s.kampung.hasil
        val penuh = if (jenis == Sumber.EMAS) Vasal.PETI_EMAS else Vasal.PETI_LAIN
        val n = if (urutan[s.tuan]++ < Vasal.PETI_PENUH) penuh else penuh / 2
        pihak[s.tuan].stok[jenis.ordinal] += n
        kabarVasal.add(KabarVasal(s.tuan, "Peti dari ${s.kampung.nama}: +$n ${jenis.nama.lowercase()}"))
    }
}

/**
 * Tiap pagi lawan komputer yang punya cukup pasukan menganggur mengirim sebagian untuk merebut vasal
 * kerajaan lain yang sedaratan dan tidak terlalu jauh.
 */
internal fun Permainan.komputerMerebut() {
    komputerMengurusVasal()
    if (waktu < Vasal.MULAI_REBUT) return
    for (p in pihak) {
        if (p.kalah || p.komputer == null || p.unit.any { it.serbuKampung >= 0 }) continue
        val bebas = p.unit.filter { it.tempur && !it.jenis.intelijen && !it.jenis.laut && it.nyawa > 0 && !it.menyerbu && !it.bertempur && it.jalur.isEmpty() && it.diKapal == null && it.didalam == null }
        if (bebas.size < PASUKAN_REBUT + 1) continue
        val nomor = daratan(bebas.first())
        val sasaran = peta.kampung.indices.map { it to statusKampung(it) }
            // Tingkat yang mengimbangi juga menaklukkan wilayah merdeka, sampai petinya penuh.
            .filter { (_, s) -> s.tuan != p.nomor && (s.tuan >= 0 || p.kesulitan.imbangi && jumlahVasal(p.nomor) < Vasal.PETI_PENUH) }
            .map { (i, s) -> Triple(i, s, hypot((s.kampung.x - p.kerajaan.x.toInt()).toFloat(), (s.kampung.y - p.kerajaan.y.toInt()).toFloat())) }
            .filter { (_, s, jauh) -> jauh <= JAUH_REBUT && pencari[p.nomor].nomorDaratan((s.kampung.y + 2) * peta.lebar + s.kampung.x) == nomor }
            .minByOrNull { it.third } ?: continue
        suruhSerbuKampung(bebas.take(PASUKAN_REBUT), sasaran.first)
    }
}

private fun Permainan.jumlahVasal(nomor: Int) = semuaStatusKampung().count { it.tuan == nomor }

/** Urusan pagi lawan komputer dengan vasalnya: upeti, jalan, dan pedagang. Tingkat mudah tidak ikut. */
internal fun Permainan.komputerMengurusVasal() {
    for (p in pihak) {
        if (p.kalah || p.komputer == null || !p.kesulitan.membela) continue
        if (waktu >= Vasal.MULAI_UPETI && jumlahVasal(p.nomor) < Vasal.PETI_PENUH && punya(p, Sumber.EMAS) >= Vasal.UPETI + CADANGAN_EMAS) {
            peta.kampung.indices.filter { i ->
                val k = peta.kampung[i]
                hypot(k.x - p.kerajaan.x, k.y - p.kerajaan.y) <= JAUH_REBUT && alasanTidakBisaUpeti(i, p.nomor) == null
            }.minByOrNull { hypot(peta.kampung[it].x - p.kerajaan.x, peta.kampung[it].y - p.kerajaan.y) }
                ?.let { beriUpeti(it, p.nomor) }
        }
        for (i in peta.kampung.indices) {
            if (statusKampung(i).tuan != p.nomor) continue
            val r = rencanaJalanVasal(i, p.nomor)
            if (r.halangan == null && punya(p, Sumber.BATU) >= r.batu + CADANGAN_BATU && bangunJalanVasal(i, p.nomor)) break
        }
        if (punya(p, Sumber.EMAS) < CADANGAN_EMAS + Dagang.PEDAGANG_EMAS) continue
        for (b in p.gedung.filter { it.jenis == JenisBangunan.PASAR || it.jenis == JenisBangunan.DERMAGA }) {
            if (alasanTidakBisaPedagang(b) == null) buatPedagang(b)
        }
    }
}

private const val CADANGAN_EMAS = 100
private const val CADANGAN_BATU = 60
private const val PASUKAN_REBUT = 6
private const val JAUH_REBUT = 110f

/** Untuk uji dan layar: petak tempat [w] berdiri di tanah kampung ke-[i]. */
fun Permainan.diTanahKampung(w: Warga, i: Int) = peta.kampung[i].berisi(floor(w.x).toInt(), floor(w.y).toInt())
