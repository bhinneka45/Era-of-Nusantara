package id.aon.inti

/**
 * Peta wilayah Sumatera (95 BT sampai 107 BT, 6 LU sampai 6 LS), 1 petak = 1/15 derajat. Permainan
 * memakai [Nusantara]; peta kecil ini dipakai uji, yang mengandalkan letak petaknya.
 */
object Sumatera {
    const val UKURAN = 180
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
        val barisan = kePetak(BARISAN)
        val aliran = SUNGAI.map(::kePetak)
        val petak = Array(UKURAN * UKURAN) { i ->
            val x = i % UKURAN
            val y = i / UKURAN
            val gunung = TataKota.jarak(barisan, x + 0.5f, y + 0.5f)
            val sungai = aliran.minOf { TataKota.jarak(it, x + 0.5f, y + 0.5f) }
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
        for (k in KERAJAAN) TataKota.lapangkan(petak, UKURAN, k, 3)
        val bangunan = KERAJAAN.flatMap(TataKota::benda)
        for (b in bangunan) for (dy in -1..1) for (dx in -1..1) petak[(b.y + dy) * UKURAN + b.x + dx] = Medan.DATARAN
        val endapan = TataKota.endapan(petak, UKURAN, UKURAN, KERAJAAN) { x, y -> TataKota.jarak(barisan, x + 0.5f, y + 0.5f) < 9f }
        return Peta(UKURAN, UKURAN, petak, KERAJAAN, bangunan, endapan)
    }

    private fun kePetak(garis: FloatArray) = FloatArray(garis.size) { if (it % 2 == 0) keX(garis[it]) else keY(garis[it]) }
}
