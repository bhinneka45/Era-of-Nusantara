package id.aon.inti

import kotlin.math.floor

/** Negeri asal kapal dagang asing dan emas yang dibawanya ke tempat berdermaga. Urutannya ikut tersimpan. */
enum class AsalKapal(val nama: String, val emas: Int, val beliPangan: Boolean = false) {
    ARAB("Arab", 60), INDIA("India", 50, beliPangan = true), TIONGKOK("Tiongkok", 80), SIAM("Siam", 35, beliPangan = true),
    RYUKYU("Ryukyu", 25), PORTUGIS("Portugis", 70),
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
    const val PANGAN_DIBELI = 60
    internal const val PANGAN_SISA = 200
    const val BONUS_PANGAN = 30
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

/** Saudagar sampai di pasar: emas masuk ke pemilik tempat itu. */
private fun Permainan.berdagang(k: KapalAsing) {
    val nomor = if (k.tuju >= 0) k.tuju else statusKampung(k.kampung).tuan
    if (nomor < 0) return
    val s = pihak[nomor]
    val dermaga = k.tuju < 0 || s.gedung.any { it.jenis == JenisBangunan.DERMAGA && it.selesai && !it.runtuh }
    var emas = if (dermaga) k.asal.emas else k.asal.emas / 2
    var beli = ""
    // Saudagar pembeli pangan menambah bayaran, hanya bila persediaan masih berlimpah.
    if (k.tuju >= 0 && k.asal.beliPangan && s.stok[Sumber.MAKANAN.ordinal] >= Singgah.PANGAN_SISA + Singgah.PANGAN_DIBELI) {
        s.stok[Sumber.MAKANAN.ordinal] -= Singgah.PANGAN_DIBELI
        emas += Singgah.BONUS_PANGAN
        beli = ", membeli ${Singgah.PANGAN_DIBELI} makanan"
    }
    s.stok[Sumber.EMAS.ordinal] += emas
    kabarVasal.add(KabarVasal(nomor, "Saudagar ${k.asal.nama}: +$emas emas$beli"))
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
                val (nomor, tujuan) = pasarTujuan(k)
                val s = Saudagar(k.pantai % peta.lebar + 0.5f, k.pantai / peta.lebar + 0.5f)
                for (t in tujuan) {
                    val rute = ruteJalan(s, false, nomor, t)
                    if (rute.isNotEmpty()) { s.lewati(rute); k.saudagar = s; break }
                }
                if (k.tuju >= 0) kabarVasal.add(KabarVasal(k.tuju, "Kapal ${k.asal.nama} berlabuh"))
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
                val nomor = if (k.tuju >= 0) k.tuju else statusKampung(k.kampung).tuan.coerceAtLeast(0)
                s.berjalan = true
                if (!langkahJalan(s, false, nomor, detik)) continue
                s.berjalan = false
                if (!k.pulang) {
                    berdagang(k)
                    k.pulang = true
                    val rute = ruteJalan(s, false, nomor, k.pantai)
                    if (rute.isEmpty()) k.saudagar = null else s.lewati(rute)
                } else {
                    k.saudagar = null
                }
            }
            else -> {
                k.berjalan = true
                if (langkahJalan(k, true, 0, detik)) hilang.add(k)
            }
        }
    }
    daftarKapalAsing.removeAll(hilang)
}
