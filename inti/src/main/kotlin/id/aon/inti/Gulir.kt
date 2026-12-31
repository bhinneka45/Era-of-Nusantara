package id.aon.inti

/** Posisi gulir sederet isi selebar [isi] yang dilihat lewat jendela selebar [jendela]. */
class Gulir {
    private var isi = 0f
    private var jendela = 0f
    var posisi = 0f
        private set

    private val terjauh get() = maxOf(0f, isi - jendela)
    val perlu get() = terjauh > 0f
    val bisaKiri get() = posisi > 0.5f
    val bisaKanan get() = posisi < terjauh - 0.5f

    fun atur(isi: Float, jendela: Float) {
        this.isi = isi
        this.jendela = jendela
        geser(0f)
    }

    /** Positif = melihat isi yang lebih kanan. */
    fun geser(jarak: Float) { posisi = (posisi + jarak).coerceIn(0f, terjauh) }

    /** Satu halaman ke kiri (-1) atau kanan (1); [langkah] = lebar satu tombol, disisakan sebagai pegangan mata. */
    fun halaman(arah: Int, langkah: Float) = geser(arah * maxOf(langkah, jendela - langkah))

    fun keAwal() { posisi = 0f }
}
