package id.aon.inti

import kotlin.math.abs

/** Yang ada di setiap ibu kota saat permainan dimulai, sama untuk semua kerajaan supaya adil. */
internal object TataKota {
    /** Letak endapan di sekitar ibu kota, relatif terhadap petaknya. */
    private val DEKAT = listOf(
        Sumber.MAKANAN to listOf(-5 to -2, -6 to -2, -5 to -3, -6 to -3),
        Sumber.EMAS to listOf(5 to 3, 6 to 3, 6 to 4),
        Sumber.BATU to listOf(1 to -6, 2 to -6, 2 to -7),
    )

    fun benda(k: Kerajaan): List<Benda> {
        val x = k.x.toInt()
        val y = k.y.toInt()
        return listOf(
            Benda("candi_${k.kode}", x, y - 1, 1, 1),
            // Tidak di depan tangga candi (sisi +x), supaya jalan bisa sampai ke sana.
            Benda("rumah_${k.kode}_0", x + 1, y - 4, 1, 0),
            Benda("rumah_${k.kode}_1", x - 3, y + 1, 1, 0),
        )
    }

    /**
     * Alun-alun 4 x 5 di depan pintu pusat kota (sisi +x), berselang dua petak untuk jalan ke pintunya dan ke
     * rumah di sampingnya. Bila di sana ada laut atau sungai, letaknya di sisi +y.
     */
    fun alun(petak: Array<Medan>, lebar: Int, k: Kerajaan): Alun? {
        val x = k.x.toInt()
        val y = k.y.toInt()
        val a = listOf(x + 4 to y - 3, x - 1 to y + 2).map { (ax, ay) -> Alun(ax, ay, 4, 5, k.kode) }.firstOrNull { a ->
            petakAlun(a, lebar).all { petak[it] != Medan.LAUT && petak[it] != Medan.SUNGAI }
        } ?: return null
        for (i in petakAlun(a, lebar)) petak[i] = Medan.DATARAN
        return a
    }

    private fun petakAlun(a: Alun, lebar: Int) =
        (a.y until a.y + a.tinggi).flatMap { ty -> (a.x until a.x + a.lebar).map { tx -> ty * lebar + tx } }

    /** Tanah lapang sejauh [jari] petak di sekitar ibu kota; laut dan sungai tetap. */
    fun lapangkan(petak: Array<Medan>, lebar: Int, k: Kerajaan, jari: Int) {
        for (dy in -jari..jari) for (dx in -jari..jari) {
            val i = (k.y.toInt() + dy) * lebar + k.x.toInt() + dx
            if (petak[i] != Medan.LAUT && petak[i] != Medan.SUNGAI) petak[i] = Medan.DATARAN
        }
    }

    /** Endapan di dekat tiap ibu kota, lalu yang tersebar. [gunung] = dekat pegunungan: di sana ada emas dan batu. */
    fun endapan(petak: Array<Medan>, lebar: Int, tinggi: Int, kota: List<Kerajaan>, gunung: (Int, Int) -> Boolean): Map<Int, Sumber> {
        val hasil = HashMap<Int, Sumber>()
        for (k in kota) for ((jenis, letak) in DEKAT) for ((dx, dy) in letak) {
            val x = k.x.toInt() + dx
            val y = k.y.toInt() + dy
            val i = y * lebar + x
            if (petak[i] == Medan.LAUT || petak[i] == Medan.SUNGAI) continue
            // Tanah lapang di sekelilingnya agar bisa didatangi.
            for (ty in -1..1) for (tx in -1..1) {
                val j = (y + ty) * lebar + x + tx
                if (petak[j] == Medan.HUTAN || petak[j] == Medan.GUNUNG) petak[j] = Medan.DATARAN
            }
            petak[i] = Medan.DATARAN
            hasil[i] = jenis
        }
        // Tersebar: hanya di petak yang 8 tetangganya terbuka, supaya tidak menutup jalan.
        for (y in 2 until tinggi - 2) for (x in 2 until lebar - 2) {
            if (petak[y * lebar + x] != Medan.DATARAN) continue
            if (kota.any { abs(it.x.toInt() - x) <= 10 && abs(it.y.toInt() - y) <= 10 }) continue
            val n = Peta.acak(x + 31, y + 57) % 1000
            if (n >= 32) continue
            val terbuka = (-1..1).all { dy ->
                (-1..1).all { dx ->
                    val j = (y + dy) * lebar + x + dx
                    (petak[j] == Medan.DATARAN || petak[j] == Medan.HUTAN) && j !in hasil
                }
            }
            if (!terbuka) continue
            hasil[y * lebar + x] = when {
                n < 8 -> Sumber.MAKANAN
                !gunung(x, y) -> continue
                n < 20 -> Sumber.EMAS
                else -> Sumber.BATU
            }
        }
        return hasil
    }

    /** Jarak titik ke garis patah yang sudah dalam satuan petak: x0, y0, x1, y1, ... */
    fun jarak(garis: FloatArray, x: Float, y: Float): Float {
        var terdekat = Float.MAX_VALUE
        if (garis.size == 2) return hypot(x - garis[0], y - garis[1])
        for (i in 0 until garis.size / 2 - 1) {
            val ax = garis[i * 2]; val ay = garis[i * 2 + 1]
            val dx = garis[i * 2 + 2] - ax; val dy = garis[i * 2 + 3] - ay
            val t = (((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
            terdekat = minOf(terdekat, hypot(x - ax - t * dx, y - ay - t * dy))
        }
        return terdekat
    }
}
