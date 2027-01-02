package id.aon.inti

import kotlin.math.floor

/** Seberapa dekat lawan harus berada supaya Telik atau Penyusup ketahuan, dan aturan api. */
object Intai {
    const val MAKS = 3
    const val MAKS_JAGABAYA = 4
    const val MAKS_PENYUSUP = 3
    internal const val BERGERAK = 2.5f
    internal const val DIAM = 1.6f
    /** Diam di hutan: nyaris harus terinjak. */
    internal const val DI_HUTAN = 0.9f
    internal const val MENYERANG = 5f
    internal const val DEKAT_MENARA = 4f
    internal const val DEKAT_GEDUNG = 2f
    /** Jarak Jagabaya mengenali Telik maupun Penyusup. */
    internal const val DETEKSI_JAGABAYA = 6.5f
    /** Lama api menyala sebelum padam sendiri (detik). */
    const val LAMA_API = 25f
    /** Nyawa bangunan berkurang per detik saat terbakar. */
    const val BAKAR_PER_DETIK = 12f
    /** Kecepatan Jagabaya dan penjaga istana memadamkan api (detik api per detik). */
    const val PADAM_PER_DETIK = 10f
    internal const val JARAK_PADAM = 2.8f
}

/** Tentukan pihak mana saja yang sedang mengetahui tiap Telik atau Penyusup. */
internal fun Permainan.segarkanIntai() {
    for (s in pihak) for (w in s.unit) {
        if (w.jenis != JenisUnit.TELIK && w.jenis != JenisUnit.PENYUSUP) continue
        val jari = when {
            w.menyerang -> Intai.MENYERANG
            w.berjalan -> Intai.BERGERAK
            peta.medan(w.x.toInt(), w.y.toInt()) == Medan.HUTAN -> Intai.DI_HUTAN
            else -> Intai.DIAM
        }
        var bit = 0
        for (l in pihak) {
            if (l === s || l.kalah) continue
            val orang = l.unit.any {
                if (it.nyawa <= 0 || it.tidur || it.diKapal != null) false else {
                    val batas = if (it.jenis == JenisUnit.JAGABAYA) maxOf(jari, Intai.DETEKSI_JAGABAYA) else jari
                    hypot(it.x - w.x, it.y - w.y) <= batas
                }
            }
            val gedung = !orang && l.gedung.any { b ->
                if (b.runtuh || !b.selesai) false else {
                    val tinggi = b.jenis == JenisBangunan.MENARA || b.jenis == JenisBangunan.CANDI
                    val batas = if (tinggi) Intai.DEKAT_MENARA else Intai.DEKAT_GEDUNG
                    hypot(b.x + 0.5f - w.x, b.y + 0.5f - w.y) <= batas
                }
            }
            if (orang || gedung) bit = bit or (1 shl l.nomor)
        }
        w.ketahuan = bit
    }
}

/** Penyusup yang bagi pihak [nomor] tampak seperti warga biasa: belum beraksi dan tidak ada Jagabaya di dekatnya. */
fun Permainan.tersamar(w: Warga, nomor: Int): Boolean =
    w.jenis == JenisUnit.PENYUSUP && w.pihak != nomor && !w.menyerang && warga(nomor).none {
        it.jenis == JenisUnit.JAGABAYA && it.nyawa > 0 && !it.tidur && it.diKapal == null &&
            hypot(it.x - w.x, it.y - w.y) <= Intai.DETEKSI_JAGABAYA
    }

/** Majukan kebakaran bangunan tiap langkah; Jagabaya menganggur otomatis membantu memadamkan. */
internal fun Permainan.majukanApi(detik: Float) {
    for (s in pihak) {
        for (b in s.gedung) {
            if (b.runtuh) { b.api = 0f; b.sisaApi = 0f; continue }
            if (b.api <= 0f) continue
            b.api = maxOf(0f, b.api - detik)
            b.sisaApi += Intai.BAKAR_PER_DETIK * detik
            val luka = b.sisaApi.toInt()
            b.sisaApi -= luka
            if (luka > 0) {
                b.nyawa = maxOf(0, b.nyawa - luka)
                if (b.pihak == sudut) peringatkan(b.x.toFloat(), b.y.toFloat())
                if (b.runtuh) {
                    b.api = 0f
                    b.sisaApi = 0f
                    runtuhkan(b)
                }
            }
        }
        if (s.gedung.none { it.terbakar }) continue
        for (w in s.unit) {
            if (w.jenis != JenisUnit.JAGABAYA || w.nyawa <= 0 || w.incaran != null || w.incaranGedung != null || w.diKapal != null) continue
            padamkanApi(s, w, detik)
        }
    }
}

/** Kirim [w] (Jagabaya atau penjaga istana) ke bangunan terbakar terdekat dan padamkan apinya. */
internal fun Permainan.padamkanApi(s: Pihak, w: Warga, detik: Float): Boolean {
    val apiGedung = s.gedung.filter { it.terbakar }
        .minByOrNull { hypot(it.x + 0.5f - w.x, it.y + 0.5f - w.y) } ?: return false
    val jarak = hypot(apiGedung.x + 0.5f - w.x, apiGedung.y + 0.5f - w.y)
    if (jarak <= Intai.JARAK_PADAM + apiGedung.setengahX) {
        w.arah = arahKe(apiGedung.x + 0.5f - w.x, apiGedung.y + 0.5f - w.y)
        apiGedung.api = maxOf(0f, apiGedung.api - Intai.PADAM_PER_DETIK * detik)
        if (apiGedung.api <= 0f) apiGedung.sisaApi = 0f
        return true
    }
    val tujuan = kota.pintu(apiGedung) ?: tempatBerdiri(w, apiGedung.x, apiGedung.y, apiGedung.setengahX, apiGedung.setengahY) ?: return false
    if (w.jalur.isEmpty()) return pergiKe(w, tujuan)
    return true
}
