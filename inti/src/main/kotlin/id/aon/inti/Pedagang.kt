package id.aon.inti

import kotlin.math.floor

/** Orang atau kapal yang berjalan sendiri mengikuti rute, di luar daftar pasukan. */
open class Pejalan internal constructor(var x: Float, var y: Float) {
    internal var jalur: List<Int> = emptyList()
    internal var langkah = 0
    var arah = 1
        internal set
    /** Jarak yang sudah ditempuh, untuk gambar berjalan. */
    var tempuh = 0f
        internal set
    var berjalan = false
        internal set

    internal fun lewati(rute: List<Int>) { jalur = rute; langkah = 0 }
}

/**
 * Pedagang dari pasar (jalan kaki) atau kapal dagang dari dermaga. Berjalan sendiri pulang pergi ke
 * vasal: tidak bisa dipilih atau disuruh. Emasnya baru masuk saat ia sampai di rumah lagi.
 */
class Pedagang internal constructor(
    val id: Int, val pihak: Int, val laut: Boolean,
    /** Id pasar atau dermaga asalnya. */
    internal var asal: Int,
    x: Float, y: Float,
) : Pejalan(x, y) {
    /** Kampung tujuan; -1 = sedang di rumah. */
    var tujuan = -1
        internal set
    var pulang = false
        internal set
    /** Emas yang dibawa pulang. */
    var upah = 0
        internal set
    /** Detik menunggu sebelum berangkat (bersiap, atau belum ada vasal yang terjangkau). */
    internal var tunda = Dagang.PEDAGANG_SIAP
    /** Di dalam pasar atau bersandar: tidak digambar dan tidak bisa dirampok. */
    val diRumah get() = tujuan < 0 && !pulang
}

/** Semua pedagang yang sedang hidup. */
val Permainan.semuaPedagang: List<Pedagang> get() = daftarPedagang

private fun Permainan.pangkalan(b: Bangunan) =
    b.jenis == JenisBangunan.PASAR || b.jenis == JenisBangunan.DERMAGA

/** Petak tempat pedagang keluar masuk [b]; null bila terkurung. */
private fun Permainan.ambangDagang(b: Bangunan): Int? =
    if (b.jenis == JenisBangunan.DERMAGA) petakKeluar(b, JenisUnit.PERAHU)
    else kota.pintu(b) ?: petakKeluar(b, JenisUnit.WARGA)

/** Petak darat di sekitar rumah kepala kampung ke-[i] yang sedaratan dengan [nomor]. */
private fun Permainan.ambangKampung(i: Int, nomor: Int, daratan: Int): Int? {
    val k = peta.kampung[i]
    return listOf(2 to 0, 0 to 2, -2 to 0, 0 to -2)
        .map { (dx, dy) -> (k.y + dy) * peta.lebar + k.x + dx }
        .firstOrNull { pencari[nomor].nomorDaratan(it).let { n -> n >= 0 && (daratan < 0 || n == daratan) } }
}

/** Petak laut tempat dermaga kampung ke-[i]; null bila kampungnya jauh dari laut. */
fun Permainan.dermagaKampung(i: Int): Int? = dermagaDiKampung.getOrPut(i) {
    val k = peta.kampung[i]
    var hasil = -1
    var jauh = Dagang.PESISIR_KAMPUNG
    for (t in perairan.tepi) {
        val d = hypot((t % peta.lebar - k.x).toFloat(), (t / peta.lebar - k.y).toFloat())
        if (d < jauh) { jauh = d; hasil = t }
    }
    hasil
}.takeIf { it >= 0 }

/** Daratan tempat candi [nomor] berdiri, menurut pintunya. */
private fun Permainan.daratanKota(nomor: Int): Int =
    kota.pintu(pihak[nomor].candi)?.let { pencari[nomor].nomorDaratan(it) } ?: -1

/** Vasal yang hanya bisa dicapai lewat laut dilayani kapal; selebihnya pedagang jalan kaki. */
fun Permainan.vasalSeberang(i: Int, nomor: Int = sudut): Boolean =
    ambangKampung(i, nomor, daratanKota(nomor)) == null && dermagaKampung(i) != null

private fun Permainan.vasalDagang(nomor: Int, laut: Boolean): List<Int> =
    peta.kampung.indices.filter { statusKampung(it).tuan == nomor && vasalSeberang(it, nomor) == laut }

fun Permainan.alasanTidakBisaPedagang(b: Bangunan): String? {
    val p = pihak[b.pihak]
    val laut = b.jenis == JenisBangunan.DERMAGA
    val nama = if (laut) "kapal dagang" else "pedagang"
    return when {
        !pangkalan(b) -> "Tidak bisa dari sini"
        !b.selesai || b.runtuh -> "Belum selesai dibangun"
        vasalDagang(b.pihak, laut).isEmpty() ->
            if (laut) "Belum punya vasal di seberang laut" else "Belum punya vasal yang bisa dicapai lewat darat"
        daftarPedagang.count { it.pihak == b.pihak && it.laut == laut } >= vasalDagang(b.pihak, laut).size ->
            "Tiap vasal sudah punya $nama"
        laut && punya(p, Sumber.KAYU) < Dagang.KAPAL_KAYU -> "Kayu kurang (perlu ${Dagang.KAPAL_KAYU})"
        !laut && punya(p, Sumber.MAKANAN) < Dagang.PEDAGANG_MAKANAN -> "Makanan kurang (perlu ${Dagang.PEDAGANG_MAKANAN})"
        punya(p, Sumber.EMAS) < Dagang.PEDAGANG_EMAS -> "Emas kurang (perlu ${Dagang.PEDAGANG_EMAS})"
        else -> null
    }
}

internal fun Permainan.buatPedagang(b: Bangunan): Boolean {
    if (hasil != null || alasanTidakBisaPedagang(b) != null) return false
    val t = ambangDagang(b) ?: return false
    val p = pihak[b.pihak]
    val laut = b.jenis == JenisBangunan.DERMAGA
    if (laut) bayar(p, Sumber.KAYU, Dagang.KAPAL_KAYU) else bayar(p, Sumber.MAKANAN, Dagang.PEDAGANG_MAKANAN)
    bayar(p, Sumber.EMAS, Dagang.PEDAGANG_EMAS)
    daftarPedagang.add(Pedagang(++urutanPedagang, b.pihak, laut, b.id, t % peta.lebar + 0.5f, t / peta.lebar + 0.5f))
    return true
}

/** Rute dari tempat [d] sekarang ke petak [ke]; kosong bila tidak ada jalan. */
internal fun Permainan.ruteJalan(d: Pejalan, laut: Boolean, nomor: Int, ke: Int): List<Int> {
    val dari = floor(d.y).toInt() * peta.lebar + floor(d.x).toInt()
    if (dari == ke) return listOf(ke)
    return if (laut) perairan.rute(dari, ke) else pencari[nomor].cari(dari, ke)
}

private fun Permainan.ruteDagang(d: Pedagang, ke: Int) = ruteJalan(d, d.laut, d.pihak, ke)

/** Pilih vasal terjauh yang belum dilayani pedagang lain: satu vasal satu pedagang. */
private fun Permainan.berangkatDagang(d: Pedagang) {
    val pilihan = vasalDagang(d.pihak, d.laut)
        .filter { i -> daftarPedagang.none { it !== d && it.pihak == d.pihak && it.tujuan == i } }
        .sortedWith(compareByDescending<Int> { hypot(peta.kampung[it].x - d.x, peta.kampung[it].y - d.y) }.thenBy { it })
    for (i in pilihan) {
        val ke = (if (d.laut) dermagaKampung(i) else ambangKampung(i, d.pihak, daratanKota(d.pihak))) ?: continue
        val rute = ruteDagang(d, ke)
        if (rute.isEmpty()) continue
        var jarak = 0f
        var ax = d.x
        var ay = d.y
        for (t in rute) {
            val bx = t % peta.lebar + 0.5f
            val by = t / peta.lebar + 0.5f
            jarak += hypot(bx - ax, by - ay)
            ax = bx; ay = by
        }
        d.tujuan = i
        d.pulang = false
        d.upah = (Dagang.UPAH_MIN + (jarak.toInt() - Dagang.UPAH_MIN) / 2).coerceIn(Dagang.UPAH_MIN, Dagang.UPAH_MAKS)
        d.jalur = rute
        d.langkah = 0
        return
    }
    d.tunda = Dagang.PEDAGANG_TUNGGU
}

private fun Permainan.kePangkalan(d: Pedagang): Boolean {
    val jenis = if (d.laut) JenisBangunan.DERMAGA else JenisBangunan.PASAR
    val calon = pihak[d.pihak].gedung.filter { it.jenis == jenis && it.selesai && !it.runtuh }
        .sortedBy { if (it.id == d.asal) -1f else hypot(it.x - d.x, it.y - d.y) }
    for (b in calon) {
        val rute = ruteDagang(d, ambangDagang(b) ?: continue)
        if (rute.isEmpty()) continue
        d.asal = b.id
        d.jalur = rute
        d.langkah = 0
        return true
    }
    return false
}

/** Pasukan lawan yang cukup dekat merampas barangnya. */
private fun Permainan.dirampok(d: Pedagang): Boolean {
    var perampok = false
    lawanSekitar(d.pihak, d.x, d.y, if (d.laut) Dagang.JARI_BAJAK else Dagang.JARI_RAMPOK) { o, _ ->
        if (o.tempur && o.jenis != JenisUnit.TELIK && o.jenis.daya > 0 && o.jenis.laut == d.laut && o.diKapal == null && o.didalam == null) perampok = true
    }
    return perampok
}

/** Majukan [d] sepanjang rutenya; true bila rutenya habis. */
internal fun Permainan.langkahJalan(d: Pejalan, laut: Boolean, nomor: Int, detik: Float): Boolean {
    var sisa = if (laut) JenisUnit.PERAHU.laju * Permainan.LAJU_LAUT * detik else {
        val t = floor(d.y).toInt() * peta.lebar + floor(d.x).toInt()
        JenisUnit.WARGA.laju * detik * if (peta.jalanTanah[t]) Permainan.LAJU_DI_JALAN else Permainan.LAJU_DI_JALAN / Jalur.LAJU_JALAN
    }
    while (sisa > 0f && d.langkah < d.jalur.size) {
        val t = d.jalur[d.langkah]
        // Bangunan baru menutupi rutenya: cari jalan lain.
        if (!laut && d.langkah < d.jalur.lastIndex && pencari[nomor].nomorDaratan(t) < 0) {
            val rute = ruteJalan(d, false, nomor, d.jalur.last())
            if (rute.isNotEmpty()) d.lewati(rute)
            return false
        }
        val dx = t % peta.lebar + 0.5f - d.x
        val dy = t / peta.lebar + 0.5f - d.y
        val jauh = hypot(dx, dy)
        if (jauh > 0.001f) d.arah = arahKe(dx, dy)
        if (jauh <= sisa) {
            d.x += dx; d.y += dy
            sisa -= jauh
            d.tempuh += jauh
            d.langkah++
        } else {
            d.x += dx / jauh * sisa
            d.y += dy / jauh * sisa
            d.tempuh += sisa
            sisa = 0f
        }
    }
    return d.langkah >= d.jalur.size
}

internal fun Permainan.majukanPedagang(detik: Float) {
    if (daftarPedagang.isEmpty()) return
    val hilang = ArrayList<Pedagang>()
    for (d in daftarPedagang) {
        d.berjalan = false
        if (pihak[d.pihak].kalah) { hilang.add(d); continue }
        if (d.diRumah) {
            val asal = bangunanBerId(d.pihak, d.asal)?.takeIf { !it.runtuh }
            if (asal == null) { if (!kePangkalan(d)) { hilang.add(d); continue } else { d.pulang = true; d.upah = 0; continue } }
            d.tunda -= detik
            if (d.tunda <= 0f) { d.tunda = 0f; berangkatDagang(d) }
            continue
        }
        if (dirampok(d)) {
            hilang.add(d)
            kabarVasal.add(KabarVasal(d.pihak, if (d.laut) "Kapal dagangmu dibajak lawan" else "Pedagangmu dirampok lawan"))
            continue
        }
        d.berjalan = true
        if (!langkahJalan(d, d.laut, d.pihak, detik)) continue
        d.berjalan = false
        if (!d.pulang) {
            // Vasalnya sudah lepas: pulang dengan tangan kosong.
            if (statusKampung(d.tujuan).tuan != d.pihak) d.upah = 0
            d.pulang = true
            if (!kePangkalan(d)) { d.jalur = emptyList(); d.langkah = 0; d.tunda = 0f }
        } else if (d.jalur.isEmpty()) {
            // Belum ada jalan pulang: coba lagi nanti, kecuali rumahnya memang sudah tidak ada.
            d.tunda -= detik
            if (d.tunda <= 0f) {
                d.tunda = Dagang.PEDAGANG_TUNGGU
                val jenis = if (d.laut) JenisBangunan.DERMAGA else JenisBangunan.PASAR
                if (!kePangkalan(d) && pihak[d.pihak].gedung.none { it.jenis == jenis && !it.runtuh }) hilang.add(d)
            }
        } else {
            pihak[d.pihak].stok[Sumber.EMAS.ordinal] += d.upah
            d.upah = 0
            d.tujuan = -1
            d.pulang = false
            d.tunda = Dagang.PEDAGANG_ISTIRAHAT
        }
    }
    daftarPedagang.removeAll(hilang)
}
