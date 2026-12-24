package id.aon.inti

/** Lama permainan sebagai "m:dd", atau "j:mm:dd" mulai satu jam. */
fun lamaMain(detik: Float): String {
    val d = detik.toInt().coerceAtLeast(0)
    fun dua(n: Int) = n.toString().padStart(2, '0')
    return if (d >= 3600) "${d / 3600}:${dua(d / 60 % 60)}:${dua(d % 60)}" else "${d / 60}:${dua(d % 60)}"
}
