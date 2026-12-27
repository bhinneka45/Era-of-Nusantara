package id.aon.inti

/** Peta wilayah Sumatera (95 BT sampai 107 BT, 6 LU sampai 6 LS), 1 petak = 1/15 derajat. */
object Sumatera {
    const val UKURAN = 180
    private const val JARI_LAPANG = 8
    private const val PER_DERAJAT = 15f

    fun keX(bujur: Float) = (bujur - 95f) * PER_DERAJAT
    fun keY(lintang: Float) = (6f - lintang) * PER_DERAJAT

    private fun p(vararg t: Float) = t

    private val DARATAN = listOf(
        p(95.2f,5.6f, 96.2f,5.3f, 97.5f,5.25f, 98.3f,4.4f, 99.2f,3.5f, 100.1f,2.8f, 100.8f,2.2f, 101.4f,2.3f,
            102.2f,1.4f, 103.0f,0.7f, 103.5f,0.2f, 103.4f,-0.7f, 104.3f,-1.0f, 104.6f,-1.9f, 105.0f,-2.3f,
            106.0f,-2.9f, 105.9f,-3.9f, 105.9f,-5.7f, 105.3f,-5.5f, 104.6f,-5.9f, 103.7f,-5.0f, 102.3f,-4.0f,
            101.3f,-3.0f, 100.8f,-2.0f, 100.3f,-1.0f, 99.6f,0.1f, 98.8f,1.6f, 97.8f,2.3f, 96.8f,3.6f, 95.6f,4.8f),
        p(105.2f,-1.5f, 106.0f,-1.5f, 106.9f,-3.1f, 105.9f,-2.8f), // Bangka
        p(97.1f,1.5f, 97.9f,1.2f, 97.9f,0.6f, 97.4f,0.7f), // Nias
        p(98.9f,-0.9f, 99.3f,-1.2f, 99.8f,-2.2f, 99.4f,-2.1f), // Siberut
    )

    /** Tiap sungai ditulis dari muara (titik pertama, di laut) ke hulu. */
    internal val SUNGAI = listOf(
        p(105.3f,-2.2f, 104.9f,-2.3f, 104.75f,-2.95f, 104.1f,-3.0f, 103.4f,-2.9f, 102.9f,-3.5f), // Musi
        p(104.5f,-0.8f, 104.3f,-1.1f, 103.6f,-1.6f, 103.0f,-1.6f, 102.4f,-1.5f, 101.7f,-1.1f), // Batanghari
        p(103.3f,0.8f, 102.8f,0.7f, 102.0f,0.6f, 101.4f,0.55f, 100.8f,0.3f), // Kampar
    )

    private val BARISAN = p(95.7f,5.0f, 97.2f,3.8f, 98.6f,2.4f, 100.2f,0.2f, 101.3f,-1.7f, 102.6f,-3.4f, 104.0f,-4.6f, 104.8f,-5.3f)

    val KERAJAAN = listOf(
        // Di selatan Sungai Musi, agar bangunan tidak menimpa sungai.
        Kerajaan("Sriwijaya", keX(104.8f), keY(-3.7f)),
        // Dekat Dharmasraya di hulu Batanghari, pusat Melayu pada abad ke-13.
        Kerajaan("Melayu", keX(102.1f), keY(-2.15f)),
    )

    fun buat(): Peta {
        val darat = BooleanArray(UKURAN * UKURAN)
        for (d in DARATAN) Peta.isiPoligon(darat, UKURAN, UKURAN, d, ::keX, ::keY)
        fun laut(x: Int, y: Int) = x in 0 until UKURAN && y in 0 until UKURAN && !darat[y * UKURAN + x]
        val petak = Array(UKURAN * UKURAN) { i ->
            val x = i % UKURAN
            val y = i / UKURAN
            val gunung = jarak(BARISAN, x + 0.5f, y + 0.5f)
            val sungai = SUNGAI.minOf { jarak(it, x + 0.5f, y + 0.5f) }
            when {
                !darat[i] -> Medan.LAUT
                // Sungai didahulukan dari pantai, agar muaranya tidak terputus.
                sungai < 1.1f -> Medan.SUNGAI
                laut(x + 1, y) || laut(x - 1, y) || laut(x, y + 1) || laut(x, y - 1) -> Medan.PANTAI
                // Tepian sungai lapang, supaya pohon dan gunung tidak menutupi alirannya.
                sungai < 2.6f -> Medan.DATARAN
                // Setiap 21 petak ada celah, supaya pantai barat bisa dicapai lewat darat.
                gunung < 3.3f && y % 21 > 4 && Peta.acak(x, y) % 100 < 75 -> Medan.GUNUNG
                Peta.acak(x / 6, y / 6) % 100 < 45 && Peta.acak(x, y) % 100 < 85 -> Medan.HUTAN
                else -> Medan.DATARAN
            }
        }
        // Danau Toba
        for (y in 0 until UKURAN) for (x in 0 until UKURAN) {
            val dx = x + 0.5f - keX(98.85f)
            val dy = y + 0.5f - keY(2.65f)
            if (dx * dx / 20f + dy * dy / 45f < 1f) petak[y * UKURAN + x] = Medan.LAUT
        }
        // Tanah lapang di sekitar ibu kota.
        for (k in KERAJAAN) for (dy in -3..3) for (dx in -3..3) {
            val i = (k.y.toInt() + dy) * UKURAN + k.x.toInt() + dx
            if (petak[i] != Medan.LAUT && petak[i] != Medan.SUNGAI) petak[i] = Medan.DATARAN
        }
        // Lapangan tanpa pohon di sekitar candi, supaya istana muat di sampingnya dan pandangan lega.
        for (k in KERAJAAN) for (dy in -JARI_LAPANG..JARI_LAPANG) for (dx in -JARI_LAPANG..JARI_LAPANG) {
            val i = (k.y.toInt() + dy) * UKURAN + k.x.toInt() + dx
            if (petak[i] == Medan.HUTAN) petak[i] = Medan.DATARAN
        }
        // Alun-alun 4 x 5 tepat di depan candi (sisi +x), berselang satu petak untuk jalan ke pintunya.
        val alun = KERAJAAN.mapIndexed { n, k -> Alun(k.x.toInt() + 3, k.y.toInt() - 3, 4, 5, n) }
        for (a in alun) for (y in a.y until a.y + a.tinggi) for (x in a.x until a.x + a.lebar) petak[y * UKURAN + x] = Medan.DATARAN
        val bangunan = KERAJAAN.flatMap { k ->
            val x = k.x.toInt()
            val y = k.y.toInt()
            val nama = k.nama.lowercase()
            listOf(
                Benda("candi_$nama", x, y - 1, 1, 1),
                // Rumah awal agak jauh di belakang candi, menyisakan tempat untuk kompleks istana.
                Benda("rumah_${nama}_0", x - 4, y - 7, 1, 0),
                // Milik Melayu lebih ke barat daya: di letak biasa ia terlalu dekat gunung.
                if (nama == "melayu") Benda("rumah_${nama}_1", x - 7, y + 7, 1, 0)
                else Benda("rumah_${nama}_1", x - 4, y + 5, 1, 0),
            )
        }
        for (b in bangunan) for (dy in -1..1) for (dx in -1..1) petak[(b.y + dy) * UKURAN + b.x + dx] = Medan.DATARAN
        // Letak lama rumah Melayu tetap datar: simpanan lama masih menaruh rumahnya di situ.
        val lama = KERAJAAN[1]
        for (dy in -1..1) for (dx in -1..1) petak[(lama.y.toInt() + 5 + dy) * UKURAN + lama.x.toInt() - 4 + dx] = Medan.DATARAN
        return Peta(UKURAN, UKURAN, petak, KERAJAAN, bangunan, endapan(petak), alun)
    }

    /** Letak endapan di sekitar tiap ibu kota, relatif terhadap petak ibu kota. */
    private val DEKAT_KOTA = listOf(
        Sumber.MAKANAN to listOf(-5 to -2, -6 to -2, -5 to -3, -6 to -3),
        Sumber.EMAS to listOf(5 to 3, 6 to 3, 6 to 4),
        Sumber.BATU to listOf(1 to -6, 2 to -6, 2 to -7),
    )

    private fun endapan(petak: Array<Medan>): Map<Int, Sumber> {
        val hasil = HashMap<Int, Sumber>()
        for (k in KERAJAAN) for ((jenis, letak) in DEKAT_KOTA) for ((dx, dy) in letak) {
            val x = k.x.toInt() + dx
            val y = k.y.toInt() + dy
            val i = y * UKURAN + x
            if (petak[i] == Medan.LAUT || petak[i] == Medan.SUNGAI) continue
            // Tanah lapang di sekelilingnya agar bisa didatangi.
            for (ty in -1..1) for (tx in -1..1) {
                val j = (y + ty) * UKURAN + x + tx
                if (petak[j] == Medan.HUTAN || petak[j] == Medan.GUNUNG) petak[j] = Medan.DATARAN
            }
            petak[i] = Medan.DATARAN
            hasil[i] = jenis
        }
        // Tersebar: hanya di petak yang 8 tetangganya terbuka, supaya tidak menutup jalan.
        for (y in 2 until UKURAN - 2) for (x in 2 until UKURAN - 2) {
            if (petak[y * UKURAN + x] != Medan.DATARAN) continue
            if (KERAJAAN.any { kotlin.math.abs(it.x.toInt() - x) <= 10 && kotlin.math.abs(it.y.toInt() - y) <= 10 }) continue
            val terbuka = (-1..1).all { dy ->
                (-1..1).all { dx ->
                    val j = (y + dy) * UKURAN + x + dx
                    (petak[j] == Medan.DATARAN || petak[j] == Medan.HUTAN) && j !in hasil
                }
            }
            if (!terbuka) continue
            val dekatGunung = jarak(BARISAN, x + 0.5f, y + 0.5f) < 9f
            val n = Peta.acak(x + 31, y + 57) % 1000
            hasil[y * UKURAN + x] = when {
                n < 8 -> Sumber.MAKANAN
                dekatGunung && n < 20 -> Sumber.EMAS
                dekatGunung && n < 32 -> Sumber.BATU
                else -> continue
            }
        }
        return hasil
    }

    /** Jarak titik ke garis patah (bujur, lintang), dalam satuan petak. */
    private fun jarak(garis: FloatArray, x: Float, y: Float): Float {
        var terdekat = Float.MAX_VALUE
        for (i in 0 until garis.size / 2 - 1) {
            val ax = keX(garis[i * 2]); val ay = keY(garis[i * 2 + 1])
            val dx = keX(garis[i * 2 + 2]) - ax; val dy = keY(garis[i * 2 + 3]) - ay
            val t = (((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)).coerceIn(0f, 1f)
            terdekat = minOf(terdekat, kotlin.math.hypot(x - ax - t * dx, y - ay - t * dy))
        }
        return terdekat
    }
}
