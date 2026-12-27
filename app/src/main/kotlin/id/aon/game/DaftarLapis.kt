package id.aon.game

/** Satu gambar yang menunggu giliran menurut letaknya. */
internal class Lapis {
    lateinit var s: Gambar.Sprite
    var x = 0f
    var y = 0f
    /** Kunci urutan gambar. */
    var letak = 0f
    /** Untuk orang: dalamnya badan di sungai. Negatif = bukan orang. */
    var tenggelam = -1f
    var benih = 0
    /** Menutupi api yang letaknya di belakang angka ini; negatif = tidak menutupi apa pun. */
    var tutup = -1f
}

/** Daftar [Lapis] yang objeknya dipakai ulang, supaya tiap bingkai tidak membuat objek baru. */
internal class DaftarLapis {
    private val isi = ArrayList<Lapis>()
    private val menurutLetak = Comparator<Lapis> { a, b -> a.letak.compareTo(b.letak) }
    var size = 0
        private set

    operator fun get(n: Int) = isi[n]

    fun clear() {
        size = 0
    }

    fun tambah(letak: Float, s: Gambar.Sprite, x: Float, y: Float, tutup: Float = -1f, tenggelam: Float = -1f, benih: Int = 0) {
        if (size == isi.size) isi.add(Lapis())
        val l = isi[size++]
        l.letak = letak
        l.s = s
        l.x = x
        l.y = y
        l.tutup = tutup
        l.tenggelam = tenggelam
        l.benih = benih
    }

    fun urutkan() = isi.subList(0, size).sortWith(menurutLetak)
}
