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
    internal const val DETEKSI_JAGABAYA = 9f
    /** Pos sejauh ini dari candi dianggap di kota: rondanya mengelilingi candi. */
    internal const val BATAS_KOTA = 20f
    /** Kentongan yang sama tidak dipukul lagi sebelum lawannya hilang selama ini. */
    internal const val JEDA_KENTONGAN_JAGA = 20f
    internal const val RONDA_KOTA = 9
    internal const val RONDA_POS = 4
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

/**
 * Jagabaya memukul kentongan begitu melihat Penyusup, Telik, atau pasukan lawan; tiap macam bunyinya
 * sendiri. Hanya kabar untuk pemain: tidak memengaruhi jalannya permainan, jadi tidak disimpan.
 */
internal fun Permainan.kentonganJaga(detik: Float) {
    val bunyi = arrayOf(Bunyi.KENTONGAN_PENYUSUP, Bunyi.KENTONGAN_TELIK, Bunyi.KENTONGAN_MUSUH)
    for (s in pihak) {
        if (s.kalah) continue
        val pemukul = arrayOfNulls<Warga>(bunyi.size)
        for (j in s.unit) {
            if (j.jenis != JenisUnit.JAGABAYA || j.nyawa <= 0 || j.tidur || j.diKapal != null) continue
            for (l in pihak) {
                if (l === s || l.kalah) continue
                for (o in l.unit) {
                    if (o.nyawa <= 0 || o.tidur || o.diKapal != null) continue
                    val macam = when {
                        o.jenis == JenisUnit.PENYUSUP -> 0
                        o.jenis == JenisUnit.TELIK -> 1
                        o.tempur && !o.pegawai -> 2
                        else -> continue
                    }
                    if (hypot(o.x - j.x, o.y - j.y) <= Intai.DETEKSI_JAGABAYA) pemukul[macam] = j
                }
            }
        }
        for (n in bunyi.indices) {
            val j = pemukul[n]
            if (j == null) s.jagaSunyi[n] = maxOf(0f, s.jagaSunyi[n] - detik)
            else {
                if (s.jagaSunyi[n] <= 0f) catat(bunyi[n], j.x, j.y, s.nomor)
                s.jagaSunyi[n] = Intai.JEDA_KENTONGAN_JAGA
            }
        }
    }
}

/** Jagabaya membawa obor selagi berjaga malam; diletakkan saat bertarung. */
fun Permainan.berobor(w: Warga) =
    w.jenis == JenisUnit.JAGABAYA && saatObor && w.nyawa > 0 && !w.menyerang && !w.tidur && w.diKapal == null && w.didalam == null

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
        w.patroli = false
        w.arah = arahKe(apiGedung.x + 0.5f - w.x, apiGedung.y + 0.5f - w.y)
        apiGedung.api = maxOf(0f, apiGedung.api - Intai.PADAM_PER_DETIK * detik)
        if (apiGedung.api <= 0f) apiGedung.sisaApi = 0f
        return true
    }
    val tujuan = kota.pintu(apiGedung) ?: tempatBerdiri(w, apiGedung.x, apiGedung.y, apiGedung.setengahX, apiGedung.setengahY) ?: return false
    if (w.patroli) { w.patroli = false; w.jalur.clear() }
    if (w.jalur.isEmpty()) return pergiKe(w, tujuan)
    return true
}

/** Jagabaya mendahulukan Telik dan penyusup: begitu terendus, ditinggalkannya ronda atau lawan lain untuk memburunya. */
internal fun Permainan.buruIntel(w: Warga) {
    // Yang sedang berjalan karena diperintah tidak dibelokkan.
    if (w.jalur.isNotEmpty() && !w.patroli || w.incaran?.jenis?.mengendap == true) return
    var buruan: Warga? = null
    var dekat = Float.MAX_VALUE
    lawanSekitar(w.pihak, w.x, w.y, Intai.DETEKSI_JAGABAYA) { o, jarak ->
        if (o.jenis.mengendap && (jarak < dekat || jarak == dekat && o.id < buruan!!.id) && terjangkau(w, o)) { dekat = jarak; buruan = o }
    }
    w.incaran = buruan ?: return
    w.incaranGedung = null
    w.patroli = false
    w.jalur.clear()
}

/** Ronda Jagabaya yang menganggur: keliling kota, atau keliling tempat ia terakhir disuruh bila itu jauh dari kota. */
internal fun Permainan.rondaJagabaya(w: Warga) {
    val s = pihak[w.pihak]
    // Selagi ada kebakaran ia tidak meninggalkan tugas memadamkan.
    if (s.gedung.any { it.terbakar }) return
    val nomor = daratan(w)
    if (nomor < 0) return
    val diKota = hypot(w.posX - s.candi.x, w.posY - s.candi.y) <= Intai.BATAS_KOTA
    val x = if (diKota) s.candi.x else w.posX.toInt()
    val y = if (diKota) s.candi.y else w.posY.toInt()
    val jari = if (diKota) Intai.RONDA_KOTA else Intai.RONDA_POS
    for (i in 0 until 8) {
        val tx = (x + acakPintu.nextInt(jari * 2 + 1) - jari).coerceIn(0, peta.lebar - 1)
        val ty = (y + acakPintu.nextInt(jari * 2 + 1) - jari).coerceIn(0, peta.tinggi - 1)
        val t = ty * peta.lebar + tx
        if (t == petak(w) || cari(w).nomorDaratan(t) != nomor) continue
        tuju(w, t)
        w.patroli = true
        return
    }
}
