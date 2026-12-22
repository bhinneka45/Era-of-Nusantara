package id.aon.inti

/** Kamera isometrik 2:1. Satu petak tampil sebagai belah ketupat selebar 2 x [skala] piksel. */
class KameraIso(private val lebarPeta: Int, private val tinggiPeta: Int) {
    var pusatX = lebarPeta / 2f; private set
    var pusatY = tinggiPeta / 2f; private set
    var skala = 1f; private set
    var skalaMin = 1f; private set
    private var skalaMaks = 100f
    private var lebarLayar = 1f
    private var tinggiLayar = 1f

    fun aturLayar(lebar: Float, tinggi: Float, min: Float, maks: Float) {
        lebarLayar = lebar
        tinggiLayar = tinggi
        skalaMin = min
        skalaMaks = maks
        atur(pusatX, pusatY, skala)
    }

    /** Titik tengah layar selalu berada di dalam peta. */
    fun atur(x: Float, y: Float, s: Float) {
        skala = s.coerceIn(skalaMin, maxOf(skalaMin, skalaMaks))
        pusatX = x.coerceIn(0f, lebarPeta.toFloat())
        pusatY = y.coerceIn(0f, tinggiPeta.toFloat())
    }

    fun keLayarX(x: Float, y: Float) = ((x - y) - (pusatX - pusatY)) * skala + lebarLayar / 2f
    fun keLayarY(x: Float, y: Float) = ((x + y) - (pusatX + pusatY)) * skala / 2f + tinggiLayar / 2f

    private fun selisih(px: Float) = (px - lebarLayar / 2f) / skala
    private fun jumlah(py: Float) = (py - tinggiLayar / 2f) / (skala / 2f)

    fun kePetaX(px: Float, py: Float) = pusatX + (jumlah(py) + selisih(px)) / 2f
    fun kePetaY(px: Float, py: Float) = pusatY + (jumlah(py) - selisih(px)) / 2f

    fun geser(dx: Float, dy: Float) = atur(
        kePetaX(lebarLayar / 2f - dx, tinggiLayar / 2f - dy),
        kePetaY(lebarLayar / 2f - dx, tinggiLayar / 2f - dy),
        skala,
    )

    fun perbesar(faktor: Float, fx: Float, fy: Float) {
        val x = kePetaX(fx, fy)
        val y = kePetaY(fx, fy)
        val s = (skala * faktor).coerceIn(skalaMin, maxOf(skalaMin, skalaMaks))
        skala = s
        atur(pusatX + x - kePetaX(fx, fy), pusatY + y - kePetaY(fx, fy), s)
    }
}
