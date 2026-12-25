package id.aon.inti

/** Lama permainan sebagai "m:dd", atau "j:mm:dd" mulai satu jam. */
fun lamaMain(detik: Float): String {
    val d = detik.toInt().coerceAtLeast(0)
    fun dua(n: Int) = n.toString().padStart(2, '0')
    return if (d >= 3600) "${d / 3600}:${dua(d / 60 % 60)}:${dua(d % 60)}" else "${d / 60}:${dua(d % 60)}"
}

/**
 * Jam di dalam permainan ("JJ:MM", format 24 jam).
 * Siang (0..[detikSiang]) dipetakan ke 06:00..18:00; malam dipetakan ke 18:00..06:00.
 */
fun jamHari(
    waktu: Float,
    detikSiang: Float = Permainan.DETIK_SIANG,
    detikMalam: Float = Permainan.DETIK_MALAM,
): String {
    val total = detikSiang + detikMalam
    val j = waktu.coerceAtLeast(0f).mod(total)
    val menitDariEnam = if (j < detikSiang) {
        (j / detikSiang) * 720f
    } else {
        720f + ((j - detikSiang) / detikMalam) * 720f
    }
    val totalMenit = (360 + Math.round(menitDariEnam)) % 1440
    fun dua(n: Int) = n.toString().padStart(2, '0')
    return "${dua(totalMenit / 60)}:${dua(totalMenit % 60)}"
}

