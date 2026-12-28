package id.aon.inti

/**
 * Orang dikelompokkan menurut kotak [SISI] x [SISI] petak, supaya mencari yang berada di dekat suatu
 * titik tidak perlu memeriksa semua orang di seluruh Nusantara. Disusun ulang tiap langkah; di antaranya
 * orang bergeser paling jauh [LONGGAR] petak.
 */
internal class Kisi(peta: Peta) {
    private val lebar = peta.lebar / SISI + 1
    private val tinggi = peta.tinggi / SISI + 1
    private val kotak = arrayOfNulls<ArrayList<Warga>>(lebar * tinggi)
    private val terpakai = ArrayList<Int>()
    /** false = letaknya sudah berubah sejak disusun. */
    var segar = false

    fun susun(pihak: List<Pihak>) {
        for (i in terpakai) kotak[i]!!.clear()
        terpakai.clear()
        for (s in pihak) for (w in s.unit) tambah(w)
        segar = true
    }

    fun tambah(w: Warga) {
        val i = (w.y.toInt() / SISI).coerceIn(0, tinggi - 1) * lebar + (w.x.toInt() / SISI).coerceIn(0, lebar - 1)
        val isi = kotak[i] ?: ArrayList<Warga>().also { kotak[i] = it }
        if (isi.isEmpty()) terpakai.add(i)
        isi.add(w)
    }

    /** Semua orang yang mungkin berada sejauh [jari] dari (x, y); jaraknya masih harus diperiksa. */
    inline fun sekitar(x: Float, y: Float, jari: Float, aksi: (Warga) -> Unit) {
        val r = jari + LONGGAR
        val x0 = ((x - r).toInt() / SISI).coerceIn(0, lebar - 1)
        val x1 = ((x + r).toInt() / SISI).coerceIn(0, lebar - 1)
        val y0 = ((y - r).toInt() / SISI).coerceIn(0, tinggi - 1)
        val y1 = ((y + r).toInt() / SISI).coerceIn(0, tinggi - 1)
        for (b in y0..y1) for (a in x0..x1) {
            val isi = kotak[b * lebar + a] ?: continue
            for (i in isi.indices) aksi(isi[i])
        }
    }

    companion object {
        const val SISI = 8
        const val LONGGAR = 2f
    }
}
