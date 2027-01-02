package id.aon.inti

import kotlin.math.floor

/**
 * Negeri asal kapal dagang asing, emas yang dibayarnya untuk satu muatan, dan barang yang dicarinya.
 * Urutannya ikut tersimpan.
 */
enum class AsalKapal(val nama: String, val emas: Int, val beli: List<Sumber>) {
    ARAB("Arab", 60, listOf(Sumber.KAYU, Sumber.MAKANAN)),
    INDIA("India", 55, listOf(Sumber.MAKANAN, Sumber.BATU)),
    TIONGKOK("Tiongkok", 80, listOf(Sumber.KAYU, Sumber.BATU)),
    SIAM("Siam", 50, listOf(Sumber.MAKANAN)),
    RYUKYU("Ryukyu", 45, listOf(Sumber.KAYU)),
    PORTUGIS("Portugis", 75, listOf(Sumber.MAKANAN, Sumber.KAYU)),
}

/** Saudagar yang turun dari kapal asing, berjalan ke pasar lalu kembali. */
class Saudagar internal constructor(x: Float, y: Float) : Pejalan(x, y)

/**
 * Kapal dagang negeri asing: netral dan tidak bisa diserang. Datang dari laut lepas, merapat dekat kota
 * atau kampung, saudagarnya turun berdagang, lalu kapalnya pergi lagi.
 */
class KapalAsing internal constructor(
    val id: Int, val asal: AsalKapal,
    /** Nomor pihak yang disinggahi; -1 = kampung [kampung]. */
    val tuju: Int,
    val kampung: Int,
    /** Petak laut tempat ia muncul dan menghilang, dan petak darat tempat saudagarnya turun. */
    internal val muncul: Int,
    internal val pantai: Int,
    x: Float, y: Float,
) : Pejalan(x, y) {
    var tahap = DATANG
        internal set
    var saudagar: Saudagar? = null
        internal set
    /** Saudagar sudah sampai pasar dan sedang kembali. */
    internal var pulang = false
    internal var lama = 0f
    /** Sisa detik saudagar menunggu jawaban atas tawarannya; 0 = tidak sedang menawar. */
    var tawar = 0f
        internal set
    /** Hanya menginap: membayar biaya berlabuh tanpa berdagang. */
    val singgahSaja get() = tuju >= 0 && id % Singgah.SEKIAN_MENGINAP == 0

    companion object {
        const val DATANG = 0
        const val SANDAR = 1
        const val PERGI = 2
    }
}

object Singgah {
    /** Tiap kerajaan disinggahi sekali tiap sekian pagi. */
    const val SELANG_HARI = 2
    /** Kota yang pantainya lebih jauh dari ini tidak disinggahi. */
    internal const val JARAK_PANTAI = 45f
    /** Kapal muncul sejauh ini dari tempat merapatnya. */
    internal const val JARAK_MUNCUL = 40f
    internal const val LAMA_SANDAR = 12f
    /** Emas yang dibayar tiap kapal yang berlabuh di kota; separuh tanpa dermaga. */
    const val BIAYA_LABUH = 20
    /** Satu dari sekian kapal hanya menginap. */
    const val SEKIAN_MENGINAP = 3
    /** Banyak barang sekali jual ke saudagar asing, dan lama ia menunggu jawaban. */
    const val MUATAN = 60
    const val LAMA_TAWAR = 45f
    /** Lawan komputer hanya menjual bila persediaannya tetap sebanyak ini. */
    internal const val PERSEDIAAN_SISA = 200
}

val Permainan.semuaKapalAsing: List<KapalAsing> get() = daftarKapalAsing

/** Tempat saudagar turun untuk [nomor]: pantai sedaratan kota yang paling dekat dermaga atau candinya. */
private fun Permainan.rapatKota(nomor: Int): Pelayaran.Rapat? {
    val p = pihak[nomor]
    val daratan = kota.pintu(p.candi)?.let { pencari[nomor].nomorDaratan(it) } ?: return null
    val dermaga = p.gedung.firstOrNull { it.jenis == JenisBangunan.DERMAGA && it.selesai && !it.runtuh }
    val pusat = dermaga ?: p.candi
    return pelayaran.cariRapat(perairan.utama, nomor, cocok = { pencari[nomor].nomorDaratan(it) == daratan }, batas = Singgah.JARAK_PANTAI) { x, y ->
        hypot(x - pusat.x, y - pusat.y)
    }
}

private fun Permainan.rapatKampung(i: Int): Pelayaran.Rapat? {
    val t = dermagaKampung(i) ?: return null
    val k = peta.kampung[i]
    val nomor = statusKampung(i).tuan.coerceAtLeast(0)
    return pelayaran.cariRapat(perairan.utama, nomor, cocok = { true }, batas = 6f) { x, y ->
        hypot(x - (t % peta.lebar + 0.5f), y - (t / peta.lebar + 0.5f))
    }?.takeIf { hypot((it.darat % peta.lebar - k.x).toFloat(), (it.darat / peta.lebar - k.y).toFloat()) <= Dagang.PESISIR_KAMPUNG + 4f }
}

/** Petak laut lepas untuk muncul: yang jaraknya paling mendekati [Singgah.JARAK_MUNCUL] dari tempat merapat. */
private fun Permainan.asalMuncul(laut: Int): Int? {
    val lx = laut % peta.lebar
    val ly = laut / peta.lebar
    var hasil: Int? = null
    var selisih = Float.MAX_VALUE
    for (y in 0 until peta.tinggi step 4) for (x in 0 until peta.lebar step 4) {
        val t = y * peta.lebar + x
        if (perairan.nomorDaratan(t) != perairan.utama || !perairan.lepasPantai(t)) continue
        val s = kotlin.math.abs(hypot((x - lx).toFloat(), (y - ly).toFloat()) - Singgah.JARAK_MUNCUL)
        if (s < selisih) { selisih = s; hasil = t }
    }
    return hasil
}

/** Negeri asal bergiliran; Portugis baru datang ke tuan rumah yang sudah Zaman Kemaharajaan. */
private fun Permainan.asalBerikut(nomor: Int): AsalKapal {
    val a = AsalKapal.values()[urutanKapalAsing % AsalKapal.values().size]
    val maju = nomor >= 0 && pihak[nomor].zaman == Zaman.KEMAHARAJAAN
    return if (a == AsalKapal.PORTUGIS && !maju) AsalKapal.ARAB else a
}

private fun Permainan.datangkan(tuju: Int, kampung: Int): Boolean {
    val rapat = (if (tuju >= 0) rapatKota(tuju) else rapatKampung(kampung)) ?: return false
    val muncul = asalMuncul(rapat.laut) ?: return false
    val k = KapalAsing(
        urutanKapalAsing + 1, asalBerikut(if (tuju >= 0) tuju else statusKampung(kampung).tuan), tuju, kampung, muncul, rapat.darat,
        muncul % peta.lebar + 0.5f, muncul / peta.lebar + 0.5f,
    )
    val rute = perairan.rute(muncul, rapat.laut)
    if (rute.isEmpty()) return false
    k.lewati(rute)
    urutanKapalAsing++
    daftarKapalAsing.add(k)
    return true
}

/** Tiap pagi: sebagian kerajaan dan satu kampung pesisir (bergiliran) disinggahi. */
internal fun Permainan.kirimKapalAsing() {
    for (p in pihak) if (!p.kalah && (hari + p.nomor) % Singgah.SELANG_HARI == 0) datangkan(p.nomor, -1)
    val pesisir = peta.kampung.indices.filter { dermagaKampung(it) != null }
    if (pesisir.isEmpty()) return
    for (n in pesisir.indices) if (datangkan(-1, pesisir[(hari + n) % pesisir.size])) break
}

/** Nomor pencari jalan saudagar, dan petak tujuannya: pasar, candi, atau rumah kepala kampung. */
private fun Permainan.pasarTujuan(k: KapalAsing): Pair<Int, List<Int>> {
    if (k.tuju >= 0) {
        val s = pihak[k.tuju]
        val tempat = s.gedung.filter { it.jenis == JenisBangunan.PASAR && it.selesai && !it.runtuh } + s.candi
        return k.tuju to tempat.mapNotNull { kota.pintu(it) }
    }
    val q = peta.kampung[k.kampung]
    val nomor = statusKampung(k.kampung).tuan.coerceAtLeast(0)
    return nomor to listOf(2 to 0, 0 to 2, -2 to 0, 0 to -2).map { (dx, dy) -> (q.y + dy) * peta.lebar + q.x + dx }
        .filter { pencari[nomor].nomorDaratan(it) >= 0 }
}

private fun Permainan.berdermaga(nomor: Int) =
    pihak[nomor].gedung.any { it.jenis == JenisBangunan.DERMAGA && it.selesai && !it.runtuh }

/** Emas untuk satu muatan yang dibeli [k] dari [nomor]; separuh tanpa dermaga. */
fun Permainan.hargaTawaran(k: KapalAsing, nomor: Int = sudut) = if (berdermaga(nomor)) k.asal.emas else k.asal.emas / 2

/** Kapal yang sedang menunggu jawaban [nomor]; null bila tidak ada. */
fun Permainan.tawaranUntuk(nomor: Int = sudut): KapalAsing? = daftarKapalAsing.firstOrNull { it.tuju == nomor && it.tawar > 0f }

/** null bila satu muatan [jenis] bisa dijual ke [k]; selain itu alasannya. */
fun Permainan.alasanTidakBisaJualAsing(k: KapalAsing, jenis: Sumber, nomor: Int = sudut): String? = when {
    k.tuju != nomor || k.tawar <= 0f -> "Saudagarnya sudah pergi"
    jenis !in k.asal.beli -> "${jenis.nama} tidak dicari"
    punya(pihak[nomor], jenis) < Singgah.MUATAN -> "${jenis.nama} kurang (perlu ${Singgah.MUATAN})"
    else -> null
}

/** Jawab tawaran kapal ber-[id]: jual satu muatan [jenis], atau tolak bila [jenis] null. */
internal fun Permainan.jawabTawaran(id: Int, jenis: Sumber?, nomor: Int): Boolean {
    val k = daftarKapalAsing.firstOrNull { it.id == id && it.tuju == nomor && it.tawar > 0f } ?: return false
    if (hasil != null) return false
    if (jenis != null) {
        if (alasanTidakBisaJualAsing(k, jenis, nomor) != null) return false
        val emas = hargaTawaran(k, nomor)
        val s = pihak[nomor]
        bayar(s, jenis, Singgah.MUATAN)
        s.stok[Sumber.EMAS.ordinal] += emas
        val d = k.saudagar
        kabarVasal.add(KabarVasal(
            nomor, "Terjual ${Singgah.MUATAN} ${jenis.nama.lowercase()} ke saudagar ${k.asal.nama}: +$emas emas",
            listOf("+$emas emas", "−${Singgah.MUATAN} ${jenis.nama.lowercase()}"), d?.x ?: k.x, d?.y ?: k.y,
        ))
    }
    pulangkanSaudagar(k)
    return true
}

private fun Permainan.pulangkanSaudagar(k: KapalAsing) {
    k.tawar = 0f
    k.pulang = true
    val s = k.saudagar ?: return
    val nomor = if (k.tuju >= 0) k.tuju else statusKampung(k.kampung).tuan.coerceAtLeast(0)
    val rute = ruteJalan(s, false, nomor, k.pantai)
    if (rute.isEmpty()) k.saudagar = null else s.lewati(rute)
}

/**
 * Saudagar sampai di tujuan. Di wilayah vasal tuannya langsung mendapat emas. Di kota ia menawar: pemain
 * diminta menjawab, lawan komputer menjual sendiri bila persediaannya berlimpah.
 */
private fun Permainan.berdagang(k: KapalAsing) {
    val s = k.saudagar ?: return
    if (k.tuju < 0) {
        val tuan = statusKampung(k.kampung).tuan
        if (tuan >= 0) {
            pihak[tuan].stok[Sumber.EMAS.ordinal] += k.asal.emas
            kabarVasal.add(KabarVasal(
                tuan, "Saudagar ${k.asal.nama} di ${peta.kampung[k.kampung].nama}: +${k.asal.emas} emas",
                listOf("+${k.asal.emas} emas"), s.x, s.y,
            ))
        }
        pulangkanSaudagar(k)
        return
    }
    val p = pihak[k.tuju]
    k.tawar = Singgah.LAMA_TAWAR
    if (p.kendali == Kendali.MANUSIA) {
        kabarVasal.add(KabarVasal(k.tuju, "Saudagar ${k.asal.nama} ingin membeli: jawab di sisi kiri layar"))
        return
    }
    val jenis = k.asal.beli.firstOrNull { p.stok[it.ordinal] >= Singgah.PERSEDIAAN_SISA + Singgah.MUATAN }
    jawabTawaran(k.id, jenis, k.tuju)
}

/** Kapal merapat di kota: biaya berlabuh langsung dibayar. */
private fun Permainan.labuh(k: KapalAsing) {
    val biaya = if (berdermaga(k.tuju)) Singgah.BIAYA_LABUH else Singgah.BIAYA_LABUH / 2
    pihak[k.tuju].stok[Sumber.EMAS.ordinal] += biaya
    val apa = if (k.singgahSaja) "menginap" else "berlabuh"
    kabarVasal.add(KabarVasal(k.tuju, "Kapal ${k.asal.nama} $apa: +$biaya emas", listOf("+$biaya emas"), k.x, k.y))
}

internal fun Permainan.majukanKapalAsing(detik: Float) {
    if (daftarKapalAsing.isEmpty()) return
    val hilang = ArrayList<KapalAsing>()
    for (k in daftarKapalAsing) {
        k.berjalan = false
        when (k.tahap) {
            KapalAsing.DATANG -> {
                k.berjalan = true
                if (!langkahJalan(k, true, 0, detik)) continue
                k.berjalan = false
                k.tahap = KapalAsing.SANDAR
                k.lama = Singgah.LAMA_SANDAR
                if (k.tuju >= 0) labuh(k)
                if (k.singgahSaja) continue
                val (nomor, tujuan) = pasarTujuan(k)
                val s = Saudagar(k.pantai % peta.lebar + 0.5f, k.pantai / peta.lebar + 0.5f)
                for (t in tujuan) {
                    val rute = ruteJalan(s, false, nomor, t)
                    if (rute.isNotEmpty()) { s.lewati(rute); k.saudagar = s; break }
                }
            }
            KapalAsing.SANDAR -> {
                val s = k.saudagar
                if (s == null) {
                    // Tidak ada jalan ke pasar, atau saudagar sudah kembali: istirahat sebentar lalu berlayar.
                    k.lama -= detik
                    if (k.lama > 0f) continue
                    val ke = perairan.rute(floor(k.y).toInt() * peta.lebar + floor(k.x).toInt(), k.muncul)
                    if (ke.isEmpty()) { hilang.add(k); continue }
                    k.lewati(ke)
                    k.tahap = KapalAsing.PERGI
                    continue
                }
                if (k.tawar > 0f) {
                    // Menunggu jawaban di pasar; terlalu lama dianggap ditolak.
                    k.tawar -= detik
                    if (k.tawar <= 0f || pihak[k.tuju].kalah) pulangkanSaudagar(k)
                    continue
                }
                val nomor = if (k.tuju >= 0) k.tuju else statusKampung(k.kampung).tuan.coerceAtLeast(0)
                s.berjalan = true
                if (!langkahJalan(s, false, nomor, detik)) continue
                s.berjalan = false
                if (!k.pulang) berdagang(k) else k.saudagar = null
            }
            else -> {
                k.berjalan = true
                if (langkahJalan(k, true, 0, detik)) hilang.add(k)
            }
        }
    }
    daftarKapalAsing.removeAll(hilang)
}
