package id.aon.inti

/** Kamera pandang atas miring. [skala] = lebar satu petak dalam piksel layar. */
class Kamera(private val lebarPeta: Int, private val tinggiPeta: Int) {
    var pusatX = lebarPeta / 2f; private set
    var pusatY = tinggiPeta / 2f; private set
    var skala = 1f; private set
    private var lebarLayar = 1f
    private var tinggiLayar = 1f
    var skalaMaks = 100f; private set

    val skalaY get() = skala * MIRING
    val skalaMin get() = minOf(lebarLayar / lebarPeta, tinggiLayar / (tinggiPeta * MIRING))

    /** Dipanggil saat ukuran layar berubah (mis. diputar). Titik tengah dipertahankan. */
    fun aturLayar(lebar: Float, tinggi: Float, maks: Float) {
        lebarLayar = lebar
        tinggiLayar = tinggi
        skalaMaks = maks
        atur(pusatX, pusatY, skala)
    }

    fun atur(x: Float, y: Float, s: Float) {
        skala = s.coerceIn(skalaMin, maxOf(skalaMin, skalaMaks))
        pusatX = batasi(x, lebarLayar / skala / 2f, lebarPeta.toFloat())
        pusatY = batasi(y, tinggiLayar / skalaY / 2f, tinggiPeta.toFloat())
    }

    private fun batasi(p: Float, setengah: Float, panjang: Float) =
        if (setengah * 2 >= panjang) panjang / 2f else p.coerceIn(setengah, panjang - setengah)

    fun keLayarX(x: Float) = (x - pusatX) * skala + lebarLayar / 2f
    fun keLayarY(y: Float) = (y - pusatY) * skalaY + tinggiLayar / 2f
    fun kePetaX(px: Float) = (px - lebarLayar / 2f) / skala + pusatX
    fun kePetaY(py: Float) = (py - tinggiLayar / 2f) / skalaY + pusatY

    fun geser(dx: Float, dy: Float) = atur(pusatX - dx / skala, pusatY - dy / skalaY, skala)

    /** Perbesar dengan titik (fx, fy) di layar tetap di tempatnya. */
    fun perbesar(faktor: Float, fx: Float, fy: Float) {
        val x = kePetaX(fx)
        val y = kePetaY(fy)
        val s = (skala * faktor).coerceIn(skalaMin, maxOf(skalaMin, skalaMaks))
        atur(x - (fx - lebarLayar / 2f) / s, y - (fy - tinggiLayar / 2f) / (s * MIRING), s)
    }

    companion object { const val MIRING = 0.75f }
}
