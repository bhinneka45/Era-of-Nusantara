package id.aon.inti

/** Jelajah otomatis: orang yang disuruh menjelajah terus berjalan sendiri, mendahulukan tanah yang belum pernah didatangi. */
object Jelajah {
    /** Jauh satu langkah jelajah, dalam petak; pendek supaya sering menengok sekitarnya. */
    internal const val DEKAT = 20
    /** Dipakai bila di dekatnya sudah tidak ada tanah yang belum dikenal. */
    internal const val JAUH = 60
    internal const val COBA = 16
}

/** Nyalakan atau matikan jelajah [regu]; mengembalikan banyaknya yang menurut. */
internal fun Permainan.aturJelajah(regu: List<Warga>, nyala: Boolean): Int {
    var n = 0
    for (w in regu) {
        if (w.pegawai || w.nyawa <= 0 || w.diKapal != null || !nyala && !w.jelajah) continue
        batalkan(w)
        w.jalur.clear()
        w.jelajah = nyala
        n++
    }
    return n
}

/** Pilih tujuan berikutnya bagi penjelajah yang sedang berhenti. */
internal fun Permainan.melangkahJelajah(w: Warga) {
    val cari = cari(w)
    val nomor = daratan(w)
    if (nomor < 0) return
    val kabut = pihak[w.pihak].kabut
    var cadangan = -1
    for (jari in intArrayOf(Jelajah.DEKAT, Jelajah.JAUH)) {
        for (i in 0 until Jelajah.COBA) {
            val x = (w.x.toInt() + acakPintu.nextInt(jari * 2 + 1) - jari).coerceIn(0, peta.lebar - 1)
            val y = (w.y.toInt() + acakPintu.nextInt(jari * 2 + 1) - jari).coerceIn(0, peta.tinggi - 1)
            val t = y * peta.lebar + x
            if (t == petak(w) || cari.nomorDaratan(t) != nomor) continue
            if (kabut != null && !kabut.dijelajahi(x, y)) return tuju(w, t)
            if (cadangan < 0) cadangan = t
        }
        // Tanpa kabut tidak ada yang perlu dicari jauh-jauh.
        if (kabut == null) break
    }
    if (cadangan >= 0) tuju(w, cadangan)
}
