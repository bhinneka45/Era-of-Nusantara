package id.aon.inti

/** Kamera pandang atas miring. [skala] = lebar satu petak dalam piksel layar. */
class Kamera(private val lebarPeta: Int, private val tinggiPeta: Int) {
    var pusatX = lebarPeta / 2f; private set
    var pusatY = tinggiPeta / 2f; private set
    var skala = 1f; private set
    private var lebarLayar = 1f
    private var tinggiLayar = 1f
    var skalaMaks = 100f; private set
    /** Piksel di tepi kanan dan bawah layar yang tertutup papan tombol; peta boleh digeser sejauh itu lagi. */
    private var ruangKanan = 0f
    private var ruangBawah = 0f

    val skalaY get() = skala * MIRING
    val skalaMin get() = minOf(lebarLayar / lebarPeta, tinggiLayar / (tinggiPeta * MIRING))

    /** Dipanggil saat ukuran layar berubah (mis. diputar). Titik tengah dipertahankan. */
    fun aturLayar(lebar: Float, tinggi: Float, maks: Float) {
        lebarLayar = lebar
        tinggiLayar = tinggi
        skalaMaks = maks
        atur(pusatX, pusatY, skala)
    }

    fun aturRuang(kanan: Float, bawah: Float) {
        ruangKanan = kanan
        ruangBawah = bawah
        atur(pusatX, pusatY, skala)
    }

    fun atur(x: Float, y: Float, s: Float) {
        skala = s.coerceIn(skalaMin, maxOf(skalaMin, skalaMaks))
        pusatX = batasi(x, lebarLayar / skala / 2f, lebarPeta.toFloat(), ruangKanan / skala)
        pusatY = batasi(y, tinggiLayar / skalaY / 2f, tinggiPeta.toFloat(), ruangBawah / skalaY)
    }

    private fun batasi(p: Float, setengah: Float, panjang: Float, lebih: Float) =
        p.coerceIn(minOf(setengah, panjang / 2f), maxOf(panjang - setengah, panjang / 2f) + lebih)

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
