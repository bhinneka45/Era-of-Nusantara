package id.aon.inti

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Peta permainan: seluruh Nusantara dalam satu peta. Letak dan bentuk pulau mengikuti aslinya, tetapi
 * ukurannya simbolis: Jawa, Bali, Nusa Tenggara, dan Maluku diperbesar supaya setiap kerajaan muat
 * membangun kotanya. Tiap pulau punya skala sendiri, jadi garis pantainya ditulis dalam bujur dan
 * lintang asli lalu ditempatkan di petaknya.
 */
object Nusantara {
    const val LEBAR = 756
    const val TINGGI = 320

    /** Kota di petak ini, sedikit digeser dari letak sejarahnya supaya kota yang bertetangga tidak berebut lahan. */
    private class Kota(val kode: String, val bujur: Float, val lintang: Float)

    /**
     * Satu pulau atau gugus: petak (x, y) = titik (bujur, lintang) paling barat laut, lalu [sx] dan [sy]
     * petak untuk tiap derajat. [hutan] = persen rumpun hutan.
     */
    private class Gugus(
        val x: Float, val y: Float, val bujur: Float, val lintang: Float, val sx: Float, val sy: Float,
        val hutan: Int,
        val pantai: List<FloatArray>,
        val kota: List<Kota> = emptyList(),
        /** Tiap sungai ditulis dari muara (titik pertama, di laut) ke hulu. */
        val sungai: List<FloatArray> = emptyList(),
        /** Barisan gunung yang panjang; ada celah untuk lewat. */
        val barisan: List<FloatArray> = emptyList(),
        /** Gunung api yang berdiri sendiri: bujur, lintang, jari-jari (petak). */
        val gunungApi: FloatArray = FloatArray(0),
        /** Danau: bujur, lintang, setengah lebar, setengah tinggi (petak). */
        val danau: FloatArray = FloatArray(0),
        /** Pulau-pulau kecil: bujur, lintang, setengah lebar, setengah tinggi (petak). */
        val kecil: FloatArray = FloatArray(0),
    ) {
        fun keX(b: Float) = x + (b - bujur) * sx
        fun keY(l: Float) = y + (lintang - l) * sy
        fun kePetak(garis: FloatArray) = FloatArray(garis.size) { if (it % 2 == 0) keX(garis[it]) else keY(garis[it]) }
    }

    private fun p(vararg t: Float) = t

    private val GUGUS = listOf(
        // Sumatera, Bangka, Nias, dan Siberut.
        Gugus(10f, 8f, 95f, 6f, 13.5f, 14f, 48,
            listOf(
                p(95.2f,5.7f, 96.2f,5.5f, 97.6f,5.5f, 98.5f,4.7f, 99.3f,3.6f, 100.1f,2.8f, 100.8f,2.2f, 101.4f,2.3f,
                    102.2f,1.4f, 103.0f,0.7f, 103.5f,0.2f, 103.4f,-0.7f, 104.3f,-1.0f, 104.6f,-1.9f, 105.0f,-2.3f,
                    106.0f,-2.9f, 105.9f,-3.9f, 105.9f,-5.7f, 105.3f,-5.5f, 104.6f,-5.9f, 103.7f,-5.0f, 102.3f,-4.0f,
                    101.3f,-3.0f, 100.8f,-2.0f, 100.3f,-1.0f, 99.6f,0.1f, 98.8f,1.6f, 97.8f,2.3f, 96.8f,3.6f, 95.6f,4.8f),
                p(105.4f,-1.5f, 106.2f,-1.5f, 107.0f,-3.0f, 106.2f,-2.9f),
                p(97.1f,1.5f, 97.9f,1.2f, 97.9f,0.6f, 97.4f,0.7f),
                p(98.9f,-0.9f, 99.3f,-1.2f, 99.8f,-2.2f, 99.4f,-2.1f),
            ),
            listOf(Kota("pasai", 97.4f, 4.5f), Kota("melayu", 102.0f, -1.95f), Kota("sriwijaya", 105.0f, -3.9f)),
            listOf(
                p(105.3f,-2.2f, 104.9f,-2.3f, 104.75f,-2.95f, 104.1f,-3.0f, 103.4f,-2.9f, 102.9f,-3.5f), // Musi
                p(104.7f,-0.9f, 104.3f,-1.1f, 103.6f,-1.4f, 103.0f,-1.3f, 102.4f,-1.2f, 101.7f,-1.0f), // Batanghari
                p(103.3f,0.8f, 102.8f,0.7f, 102.0f,0.6f, 101.4f,0.55f, 100.8f,0.3f), // Kampar
            ),
            listOf(p(95.7f,4.9f, 96.8f,3.6f, 98.4f,2.2f, 100.2f,0.2f, 101.1f,-1.9f, 102.6f,-3.6f, 104.0f,-4.7f, 104.8f,-5.4f)),
            danau = p(98.85f,2.65f, 4.5f,6.5f), // Toba
        ),
        // Semenanjung Malaya, Bintan, dan Lingga.
        Gugus(10f, 8f, 95f, 6f, 13.5f, 14f, 58,
            listOf(
                p(100.2f,6.6f, 100.4f,5.4f, 100.8f,4.2f, 101.6f,3.1f, 102.6f,2.2f, 103.7f,1.4f, 104.3f,1.5f, 103.6f,2.7f, 103.5f,4.0f, 103.2f,5.2f, 102.2f,6.6f),
            ),
            barisan = listOf(p(101.3f,5.9f, 101.6f,4.7f, 102.1f,3.5f)),
            kecil = p(104.65f,0.75f, 3.8f,3.9f, 104.70f,-0.15f, 3.0f,2.4f),
        ),
        // Jawa dan Madura.
        Gugus(160f, 185f, 105.1f, -5.9f, 18f, 27f, 38,
            listOf(
                p(105.2f,-6.85f, 105.6f,-6.5f, 105.9f,-5.95f, 106.7f,-6.05f, 107.2f,-5.95f, 108.0f,-6.2f, 108.6f,-6.6f, 109.2f,-6.8f,
                    110.4f,-6.85f, 110.7f,-6.35f, 111.1f,-6.35f, 111.5f,-6.65f, 112.0f,-6.8f, 112.55f,-6.9f, 112.8f,-7.45f, 113.1f,-7.7f,
                    114.0f,-7.6f, 114.45f,-7.75f, 114.4f,-8.7f, 113.5f,-8.55f, 112.6f,-8.5f, 111.2f,-8.4f, 110.3f,-8.25f, 109.2f,-7.95f,
                    108.4f,-7.9f, 107.5f,-7.7f, 106.5f,-7.45f, 106.3f,-7.1f, 105.8f,-7.0f),
                p(112.9f,-7.05f, 113.9f,-6.85f, 114.3f,-7.0f, 114.1f,-7.2f, 113.1f,-7.3f),
            ),
            listOf(Kota("pajajaran", 106.8f, -6.7f), Kota("mataram", 110.0f, -7.45f), Kota("majapahit", 112.7f, -7.65f)),
            listOf(
                p(107.7f,-5.9f, 107.9f,-6.3f, 108.0f,-6.7f, 107.9f,-7.0f), // Cimanuk
                p(112.1f,-6.6f, 111.8f,-7.0f, 111.4f,-7.2f, 111.3f,-7.6f), // Bengawan Solo
            ),
            gunungApi = p(107.35f,-7.05f,3.2f, 108.5f,-7.2f,2.8f, 109.2f,-7.4f,2.8f, 110.55f,-7.55f,2.6f, 111.2f,-7.9f,3f,
                112.1f,-8.05f,2.6f, 113.1f,-8.1f,3.4f, 114.0f,-8.15f,2.8f),
        ),
        // Kalimantan, Belitung, Natuna, dan Pulau Laut.
        Gugus(195f, 20f, 108.9f, 7f, 13.4f, 13f, 60,
            listOf(
                p(109.0f,1.5f, 109.65f,2.1f, 110.4f,1.7f, 111.2f,1.6f, 111.4f,2.5f, 113.0f,3.2f, 114.0f,4.6f, 115.2f,5.2f, 116.1f,6.2f, 116.8f,7.0f,
                    117.6f,6.4f, 118.2f,5.7f, 119.0f,5.2f, 118.3f,4.4f, 117.8f,3.6f, 117.7f,3.0f, 118.0f,2.2f, 118.9f,1.1f, 118.2f,0.6f, 117.8f,0.1f,
                    117.5f,-0.8f, 116.7f,-1.6f, 116.4f,-2.5f, 116.3f,-3.4f, 116.0f,-4.0f, 114.8f,-4.2f, 114.4f,-3.5f, 113.6f,-3.2f, 112.8f,-3.3f,
                    111.8f,-3.5f, 111.4f,-3.0f, 110.2f,-3.0f, 110.0f,-1.9f, 109.8f,-1.3f, 109.2f,-0.7f, 109.0f,0.3f, 108.9f,1.2f),
            ),
            listOf(Kota("tanjungpura", 111.1f, -1.9f), Kota("dipa", 115.2f, -2.95f), Kota("kutai", 116.6f, 0.5f)),
            listOf(
                p(108.8f,-0.2f, 109.6f,0.0f, 110.6f,-0.2f, 111.5f,0.1f, 112.3f,0.7f, 113.0f,0.8f), // Kapuas
                p(114.3f,-3.9f, 114.2f,-3.0f, 114.3f,-2.0f, 114.9f,-1.0f, 114.8f,-0.3f), // Barito
                p(117.8f,-0.6f, 117.2f,-0.4f, 116.5f,-0.3f, 115.9f,-0.2f, 115.4f,0.4f, 115.0f,0.9f), // Mahakam
                p(111.2f,2.4f, 112.0f,2.0f, 113.0f,2.0f, 113.7f,2.2f), // Rajang
            ),
            listOf(p(111.6f,-0.9f, 113.4f,-0.2f), p(113.6f,1.2f, 114.8f,1.8f, 115.6f,3.0f, 116.0f,4.4f), p(116.0f,-2.3f, 115.95f,-3.4f)),
            gunungApi = p(116.5f,6.0f,3.4f), // Kinabalu
            kecil = p(107.95f,-2.90f, 5.3f,4.4f, 107.90f,3.90f, 4.5f,4.4f, 117.10f,-3.60f, 3.0f,5.8f),
        ),
        // Bali dan Nusa Penida.
        Gugus(336f, 215f, 114.45f, -8.07f, 36.8f, 50f, 34,
            listOf(
                p(114.45f,-8.15f, 114.9f,-8.18f, 115.2f,-8.07f, 115.6f,-8.2f, 115.72f,-8.42f, 115.48f,-8.62f, 115.27f,-8.83f, 115.08f,-8.82f,
                    115.02f,-8.62f, 114.7f,-8.45f),
            ),
            listOf(Kota("bali", 115.2f, -8.48f)),
            gunungApi = p(115.52f,-8.33f,3.4f, 115.0f,-8.3f,2.6f),
            danau = p(115.36f,-8.21f, 2.2f,2.6f), // Batur
            kecil = p(115.65f,-8.78f, 2.9f,3.4f),
        ),
        // Lombok.
        Gugus(392f, 215f, 115.85f, -8.2f, 47f, 56f, 30,
            listOf(p(116.05f,-8.42f, 116.2f,-8.23f, 116.5f,-8.22f, 116.72f,-8.36f, 116.7f,-8.7f, 116.6f,-8.92f, 116.1f,-8.95f, 115.86f,-8.8f, 116.05f,-8.7f)),
            listOf(Kota("selaparang", 116.4f, -8.64f)),
            gunungApi = p(116.4f,-8.4f,3.8f), // Rinjani
        ),
        // Sumbawa dan Komodo.
        Gugus(440f, 216f, 116.75f, -8.12f, 27f, 44f, 26,
            listOf(
                p(116.75f,-8.6f, 117.0f,-8.36f, 117.5f,-8.42f, 117.75f,-8.55f, 117.65f,-8.22f, 117.95f,-8.12f, 118.2f,-8.25f, 118.35f,-8.38f, 118.7f,-8.14f,
                    119.15f,-8.25f, 119.2f,-8.8f, 118.7f,-9.02f, 118.3f,-9.02f, 117.5f,-9.02f, 116.8f,-9.0f),
            ),
            listOf(Kota("bima", 118.72f, -8.6f)),
            gunungApi = p(117.92f,-8.3f,3.2f, 117.2f,-8.7f,2.6f), // Tambora
            kecil = p(119.5f,-8.61f, 3f,5f),
        ),
        // Flores, Solor, Lembata, dan Alor.
        Gugus(514f, 214f, 119.8f, -8.05f, 24f, 46f, 26,
            listOf(
                p(119.8f,-8.4f, 120.4f,-8.22f, 121.0f,-8.3f, 121.7f,-8.35f, 122.3f,-8.3f, 122.85f,-8.05f, 123.1f,-8.2f, 122.95f,-8.75f, 122.2f,-8.95f,
                    121.0f,-9.0f, 120.2f,-8.85f, 119.8f,-8.8f),
            ),
            listOf(Kota("larantuka", 122.4f, -8.6f)),
            gunungApi = p(121.7f,-8.7f,2.8f, 120.5f,-8.6f,3f, 122.85f,-8.4f,2f),
            kecil = p(123.62f,-8.38f, 7.4f,9.0f, 124.60f,-8.26f, 10.8f,7.2f),
        ),
        // Sumba dan Sabu.
        Gugus(470f, 266f, 118.95f, -9.28f, 26f, 37f, 24,
            listOf(
                p(118.95f,-9.55f, 119.4f,-9.33f, 119.95f,-9.28f, 120.45f,-9.5f, 120.9f,-9.85f, 120.85f,-10.25f, 120.2f,-10.35f, 119.7f,-10.05f, 119.1f,-9.85f),
            ),
            listOf(Kota("umalulu", 120.3f, -9.85f)),
            gunungApi = p(119.7f,-9.7f,2.4f),
            kecil = p(121.85f,-10.50f, 4.4f,4.1f),
        ),
        // Timor, Rote, dan Wetar.
        Gugus(585f, 262f, 123.4f, -8.2f, 20.5f, 20f, 20,
            listOf(
                p(123.4f,-9.9f, 123.7f,-9.3f, 124.4f,-8.9f, 125.2f,-8.45f, 126.4f,-8.25f, 127.2f,-8.2f, 127.2f,-8.7f, 126.5f,-9.35f, 125.5f,-9.95f, 124.7f,-10.3f, 123.8f,-10.5f),
            ),
            listOf(Kota("wehali", 125.0f, -9.4f)),
            gunungApi = p(125.7f,-8.9f,3f, 124.2f,-9.7f,2.6f),
            kecil = p(123.00f,-10.53f, 5.7f,5.0f, 126.40f,-7.62f, 9.2f,3.9f),
        ),
        // Sulawesi, Buton, Selayar, Banggai, dan Sangihe.
        Gugus(352f, 55f, 118.8f, 1.9f, 16f, 16f, 46,
            listOf(
                p(119.7f,0.9f, 120.3f,1.45f, 121.0f,1.4f, 122.5f,1.1f, 123.5f,1.15f, 124.7f,1.9f, 125.25f,1.65f, 124.6f,0.4f, 123.2f,0.15f, 121.5f,0.25f,
                    120.6f,0.2f, 120.4f,-0.6f, 120.8f,-1.0f, 121.6f,-0.9f, 122.8f,-0.6f, 123.5f,-0.8f, 123.4f,-1.4f, 122.3f,-1.8f, 122.0f,-2.1f,
                    122.4f,-2.9f, 122.9f,-3.5f, 123.2f,-4.1f, 122.6f,-4.9f, 121.6f,-4.8f, 121.3f,-4.0f, 121.4f,-3.2f, 121.0f,-3.0f, 120.7f,-3.5f,
                    120.9f,-4.6f, 120.8f,-5.6f, 119.5f,-5.75f, 118.9f,-5.3f, 119.0f,-4.2f, 118.9f,-3.5f, 118.7f,-2.8f, 119.0f,-2.2f, 119.4f,-1.2f, 119.6f,-0.2f),
            ),
            listOf(Kota("gowa", 119.75f, -5.0f), Kota("luwu", 120.4f, -2.1f)),
            listOf(p(118.5f,-3.3f, 119.0f,-3.3f, 119.5f,-3.2f, 119.8f,-3.6f)), // Sadang
            listOf(p(120.2f,0.7f, 119.9f,-0.4f, 119.8f,-1.4f), p(120.0f,-3.0f, 120.1f,-3.9f), p(121.4f,-1.4f, 122.3f,-1.3f), p(122.0f,-3.5f, 122.4f,-4.1f)),
            gunungApi = p(120.35f,-5.3f,2.6f, 124.8f,1.3f,2.6f, 122.6f,0.7f,2f),
            danau = p(121.55f,-2.6f, 4f,3.4f), // Towuti
            kecil = p(123.60f,-5.05f, 5.4f,9.9f, 120.15f,-6.50f, 2.7f,5.4f, 123.75f,-1.95f, 6.3f,4.5f, 125.55f,2.75f, 2.7f,4.5f),
        ),
        // Ternate dan pulau-pulau kecil di selatannya: jauh lebih besar dari aslinya.
        Gugus(468f, 68f, 127.2f, 0.95f, 160f, 160f, 34,
            listOf(
                p(127.24f,0.92f, 127.31f,0.95f, 127.38f,0.93f, 127.43f,0.86f, 127.42f,0.78f, 127.36f,0.72f, 127.28f,0.72f, 127.22f,0.78f, 127.2f,0.86f),
            ),
            listOf(Kota("ternate", 127.355f, 0.80f)),
            gunungApi = p(127.275f,0.865f,3.4f, 127.395f,0.62f,2f), // Gamalama dan Kiematubu
            kecil = p(127.39f,0.62f, 8.1f,9.0f, 127.32f,0.49f, 4.5f,5.4f),
        ),
        // Halmahera, Bacan, Obi, dan Morotai.
        Gugus(516f, 45f, 127.4f, 2.2f, 40f, 26f, 48,
            listOf(
                p(127.55f,1.85f, 127.9f,2.2f, 128.1f,1.7f, 128.05f,1.3f, 128.3f,1.25f, 128.75f,1.5f, 128.8f,1.1f, 128.45f,0.75f, 128.85f,0.5f, 128.9f,0.1f,
                    128.4f,0.05f, 128.35f,-0.45f, 128.5f,-0.95f, 128.05f,-0.95f, 127.85f,-0.3f, 127.7f,0.2f, 127.45f,0.6f, 127.42f,1.2f),
            ),
            listOf(Kota("jailolo", 127.87f, 0.9f)),
            gunungApi = p(127.8f,1.65f,3f, 128.55f,1.15f,2.4f, 128.1f,0.1f,2f),
            kecil = p(127.58f,-0.68f, 7.8f,8.0f, 127.80f,-1.50f, 13.4f,5.8f, 128.50f,2.30f, 6.7f,8.7f),
        ),
        // Buru, Seram, Ambon, dan Banda.
        Gugus(478f, 148f, 125.95f, -2.8f, 25f, 36f, 46,
            listOf(
                p(126.0f,-3.2f, 126.4f,-3.0f, 127.0f,-3.05f, 127.3f,-3.35f, 127.1f,-3.75f, 126.6f,-3.85f, 126.1f,-3.6f),
                p(127.9f,-3.25f, 128.2f,-2.9f, 129.0f,-2.78f, 130.0f,-2.85f, 130.8f,-3.3f, 130.95f,-3.8f, 130.3f,-3.75f, 129.5f,-3.55f, 128.6f,-3.6f, 128.0f,-3.6f),
            ),
            listOf(Kota("sahulau", 129.0f, -3.2f)),
            barisan = listOf(p(129.7f,-3.15f, 130.4f,-3.4f)),
            gunungApi = p(126.6f,-3.4f,3f),
            kecil = p(128.20f,-3.92f, 5.6f,5.0f, 129.82f,-4.50f, 3.5f,4.0f),
        ),
        // Papua, Waigeo, Misool, Biak, Yapen, Kei, Aru, dan Tanimbar.
        Gugus(625f, 92f, 130.9f, -0.1f, 12.3f, 13.6f, 62,
            listOf(
                p(131.0f,-0.8f, 131.9f,-0.7f, 132.5f,-0.35f, 134.0f,-0.75f, 134.2f,-1.6f, 134.2f,-2.3f, 134.6f,-2.8f, 135.1f,-3.35f, 135.8f,-3.0f, 136.8f,-2.2f,
                    137.8f,-1.5f, 138.9f,-1.7f, 140.5f,-2.5f, 141.2f,-2.6f, 141.2f,-9.1f, 140.0f,-8.1f, 139.0f,-8.3f, 138.0f,-8.4f, 138.8f,-7.2f, 138.4f,-6.2f,
                    138.0f,-5.5f, 136.8f,-4.8f, 135.3f,-4.5f, 134.2f,-4.1f, 132.9f,-4.2f, 132.1f,-3.6f, 131.7f,-2.95f, 132.2f,-2.55f, 133.2f,-2.45f, 133.7f,-2.25f,
                    133.0f,-2.1f, 132.0f,-2.05f, 131.8f,-1.5f, 131.0f,-1.2f),
            ),
            listOf(Kota("onin", 133.0f, -3.2f)),
            listOf(
                p(137.9f,-1.3f, 138.0f,-2.4f, 137.4f,-3.0f, 138.6f,-3.2f, 139.8f,-3.4f), // Mamberamo
                p(138.7f,-7.4f, 139.6f,-6.8f, 140.3f,-6.2f, 140.6f,-5.7f), // Digul
            ),
            listOf(p(135.4f,-3.85f, 137.0f,-4.0f, 138.5f,-4.2f, 140.0f,-4.6f, 141.0f,-5.0f), p(132.6f,-0.95f, 133.6f,-1.15f)),
            kecil = p(131.27f,0.07f, 4.5f,3.4f, 130.50f,-1.95f, 4.1f,3.0f, 135.95f,-0.92f, 4.8f,3.4f, 135.90f,-1.80f, 6.9f,2.4f,
                132.80f,-5.70f, 2.8f,4.6f, 134.50f,-6.25f, 4.1f,9.9f, 131.35f,-7.55f, 4.8f,8.4f),
        ),
    )

    val KERAJAAN: List<Kerajaan> = GUGUS.flatMap { g ->
        g.kota.map { k -> Kerajaan(DaftarKerajaan.nama(k.kode), g.keX(k.bujur).roundToInt().toFloat(), g.keY(k.lintang).roundToInt().toFloat(), k.kode) }
    }.sortedBy { k -> DaftarKerajaan.semua.indexOfFirst { it.kode == k.kode } }

    /** Calon kampung: dicari tanah kosong terdekat dari (bujur, lintang) di pulau kerajaan [gaya]. */
    private class Calon(val kode: String, val nama: String, val hasil: Sumber, val gaya: String, val bujur: Float, val lintang: Float)

    private val KAMPUNG = listOf(
        Calon("pasemah", "Pasemah", Sumber.MAKANAN, "sriwijaya", 103.3f, -4.0f),
        Calon("bengkulu", "Bengkulu", Sumber.MAKANAN, "sriwijaya", 102.3f, -3.7f),
        Calon("muarojambi", "Muaro Jambi", Sumber.EMAS, "melayu", 103.6f, -1.5f),
        Calon("kerinci", "Kerinci", Sumber.EMAS, "melayu", 101.4f, -2.1f),
        Calon("lampung", "Lampung", Sumber.EMAS, "sriwijaya", 105.1f, -5.4f),
        Calon("muaratakus", "Muara Takus", Sumber.BATU, "melayu", 100.7f, 0.4f),
        Calon("barus", "Barus", Sumber.EMAS, "pasai", 98.5f, 2.2f),
        Calon("banten", "Banten", Sumber.MAKANAN, "pajajaran", 106.1f, -6.3f),
        Calon("dieng", "Dieng", Sumber.BATU, "mataram", 109.9f, -7.3f),
        Calon("blambangan", "Blambangan", Sumber.MAKANAN, "majapahit", 114.2f, -8.3f),
        Calon("sambas", "Sambas", Sumber.EMAS, "tanjungpura", 109.5f, 1.2f),
        Calon("pasir", "Pasir", Sumber.KAYU, "kutai", 116.0f, -1.9f),
        Calon("mandar", "Mandar", Sumber.KAYU, "luwu", 119.2f, -3.3f),
        Calon("bantaeng", "Bantaeng", Sumber.MAKANAN, "gowa", 119.9f, -5.3f),
        Calon("dompu", "Dompu", Sumber.MAKANAN, "bima", 118.3f, -8.6f),
        Calon("masohi", "Masohi", Sumber.MAKANAN, "sahulau", 128.9f, -3.3f),
    )

    /**
     * Letak kampung dipilih tanpa mengubah bentuk peta: jauh dari ibu kota dan kampung lain. Hutan dan
     * endapan di tanahnya disingkirkan. Calon yang tidak mendapat tempat dilewati.
     */
    private fun tempatkanKampung(petak: Array<Medan>, nomor: IntArray, endapan: MutableMap<Int, Sumber>, alun: List<Alun>): List<Kampung> {
        val hasil = ArrayList<Kampung>()
        val r = Kampung.JARI
        for (c in KAMPUNG) {
            val n = GUGUS.indexOfFirst { g -> g.kota.any { it.kode == c.gaya } }
            val g = GUGUS[n]
            val x0 = g.keX(c.bujur).roundToInt()
            val y0 = g.keY(c.lintang).roundToInt()
            fun cocok(x: Int, y: Int): Boolean {
                if (x - r < 2 || x + r >= LEBAR - 2 || y - r < 2 || y + r >= TINGGI - 2 || nomor[y * LEBAR + x] != n) return false
                if (KERAJAAN.any { hypot(it.x - x, it.y - y) < JARAK_KOTA }) return false
                if (hasil.any { hypot((it.x - x).toFloat(), (it.y - y).toFloat()) < JARAK_KAMPUNG }) return false
                // Cukup tapak bangunannya (dan selangkah di sekelilingnya) yang harus tanah; bukit di tapaknya
                // diratakan; sungai di luar tapak tidak apa-apa.
                return Kampung(c.kode, c.nama, c.hasil, c.gaya, x, y).bangunan.all { bg ->
                    (-bg.setengahY - 1..bg.setengahY + 1).all { dy -> (-bg.setengahX - 1..bg.setengahX + 1).all { dx ->
                        val tx = bg.x + dx
                        val ty = bg.y + dy
                        val m = petak[ty * LEBAR + tx]
                        m != Medan.LAUT && m != Medan.SUNGAI && alun.none { it.berisi(tx, ty) }
                    } }
                }
            }
            var letak: Pair<Int, Int>? = null
            var jari = 0
            while (letak == null && jari <= JARI_CARI) {
                var dekat = Float.MAX_VALUE
                for (dy in -jari..jari) for (dx in -jari..jari) {
                    if (maxOf(abs(dx), abs(dy)) != jari) continue
                    val d = hypot(dx.toFloat(), dy.toFloat())
                    if (d < dekat && cocok(x0 + dx, y0 + dy)) { dekat = d; letak = x0 + dx to y0 + dy }
                }
                jari++
            }
            val (x, y) = letak ?: continue
            for (dy in -r..r) for (dx in -r..r) {
                val i = (y + dy) * LEBAR + x + dx
                if (petak[i] == Medan.HUTAN) petak[i] = Medan.DATARAN
                endapan.remove(i)
            }
            val baru = Kampung(c.kode, c.nama, c.hasil, c.gaya, x, y)
            // Bukit di bawah dan di sekeliling bangunannya diratakan.
            for (bg in baru.bangunan) for (dy in -bg.setengahY - 1..bg.setengahY + 1) for (dx in -bg.setengahX - 1..bg.setengahX + 1) {
                val i = (bg.y + dy) * LEBAR + bg.x + dx
                if (petak[i] == Medan.GUNUNG) petak[i] = Medan.DATARAN
            }
            hasil.add(Kampung(c.kode, c.nama, c.hasil, c.gaya, x, y))
        }
        return hasil
    }

    fun buat(): Peta {
        val petak = Array(LEBAR * TINGGI) { Medan.LAUT }
        val dekatGunung = BooleanArray(LEBAR * TINGGI)
        val nomor = IntArray(LEBAR * TINGGI) { -1 }
        val darat = BooleanArray(LEBAR * TINGGI)
        for ((n, g) in GUGUS.withIndex()) {
            for (pantai in g.pantai) {
                val garis = lekuk(g.kePetak(pantai))
                Peta.isiPoligon(darat, LEBAR, TINGGI, garis, { it }, { it })
            }
            for (i in 0 until g.kecil.size / 4)
                Peta.isiPoligon(darat, LEBAR, TINGGI, bulat(g.keX(g.kecil[i * 4]), g.keY(g.kecil[i * 4 + 1]), g.kecil[i * 4 + 2], g.kecil[i * 4 + 3]), { it }, { it })
            for (i in darat.indices) if (darat[i] && nomor[i] < 0) nomor[i] = n
        }
        fun laut(x: Int, y: Int) = x in 0 until LEBAR && y in 0 until TINGGI && !darat[y * LEBAR + x]
        for ((n, g) in GUGUS.withIndex()) {
            val sungai = g.sungai.map { lekuk(g.kePetak(it), tutup = false) }
            val barisan = g.barisan.map(g::kePetak)
            val api = List(g.gunungApi.size / 3) { floatArrayOf(g.keX(g.gunungApi[it * 3]), g.keY(g.gunungApi[it * 3 + 1]), g.gunungApi[it * 3 + 2]) }
            val danau = List(g.danau.size / 4) { floatArrayOf(g.keX(g.danau[it * 4]), g.keY(g.danau[it * 4 + 1]), g.danau[it * 4 + 2], g.danau[it * 4 + 3]) }
            for (y in 0 until TINGGI) for (x in 0 until LEBAR) {
                val i = y * LEBAR + x
                if (nomor[i] != n) continue
                val px = x + 0.5f
                val py = y + 0.5f
                val kali = sungai.minOfOrNull { TataKota.jarak(it, px, py) } ?: Float.MAX_VALUE
                val punggung = barisan.minOfOrNull { TataKota.jarak(it, px, py) } ?: Float.MAX_VALUE
                val puncak = api.minOfOrNull { hypot(px - it[0], py - it[1]) - it[2] } ?: Float.MAX_VALUE
                dekatGunung[i] = punggung < 9f || puncak < 6f
                petak[i] = when {
                    danau.any { d -> val dx = (px - d[0]) / d[2]; val dy = (py - d[1]) / d[3]; dx * dx + dy * dy < 1f } -> Medan.LAUT
                    // Sungai didahulukan dari pantai, agar muaranya tidak terputus.
                    kali < 1.1f -> Medan.SUNGAI
                    laut(x + 1, y) || laut(x - 1, y) || laut(x, y + 1) || laut(x, y - 1) -> Medan.PANTAI
                    // Tepian sungai lapang, supaya pohon dan gunung tidak menutupi alirannya.
                    kali < 2.6f -> Medan.DATARAN
                    // Ada celah berkala di sepanjang barisan, supaya kedua sisinya tersambung lewat darat.
                    punggung < 3.3f && (x + y) % 21 > 4 && Peta.acak(x, y) % 100 < 75 -> Medan.GUNUNG
                    puncak < 0f && Peta.acak(x, y) % 100 < 85 -> Medan.GUNUNG
                    rimbun(x, y) < 0.5f + (g.hutan - 50) * 0.0075f - lapang(x, y) && Peta.acak(x, y) % 100 < 88 -> Medan.HUTAN
                    else -> Medan.DATARAN
                }
            }
        }
        for (k in KERAJAAN) TataKota.lapangkan(petak, LEBAR, k, 3)
        val benda = KERAJAAN.flatMap(TataKota::benda)
        for (b in benda) for (dy in -1..1) for (dx in -1..1) petak[(b.y + dy) * LEBAR + b.x + dx] = Medan.DATARAN
        val alun = KERAJAAN.mapNotNull { TataKota.alun(petak, LEBAR, it) }
        val endapan = HashMap(TataKota.endapan(petak, LEBAR, TINGGI, KERAJAAN) { x, y -> dekatGunung[y * LEBAR + x] })
        for (k in KERAJAAN) cukupkan(petak, endapan, k)
        val kampung = tempatkanKampung(petak, nomor, endapan, alun)
        tebarIkan(petak, nomor, endapan)
        return Peta(LEBAR, TINGGI, petak, KERAJAAN, benda, endapan, alun, kampung)
    }

    /**
     * Kayu, emas, dan batu di sekitar tiap kota dicukupkan, supaya kerajaan di pulau yang kering atau
     * jauh dari gunung tidak kekurangan.
     */
    private fun cukupkan(petak: Array<Medan>, endapan: MutableMap<Int, Sumber>, k: Kerajaan) {
        val x0 = k.x.toInt()
        val y0 = k.y.toInt()
        val sekitar = (-JARI_CUKUP..JARI_CUKUP).flatMap { dy -> (-JARI_CUKUP..JARI_CUKUP).map { dx -> x0 + dx to y0 + dy } }
            .filter { (x, y) -> x in 2 until LEBAR - 2 && y in 2 until TINGGI - 2 && hypot((x - x0).toFloat(), (y - y0).toFloat()) <= JARI_CUKUP }
        fun sumber(x: Int, y: Int): Sumber? {
            val i = y * LEBAR + x
            return if (petak[i] == Medan.GUNUNG) { if (gunungEmas(x, y)) Sumber.EMAS else Sumber.BATU } else endapan[i]
        }
        fun jauh(x: Int, y: Int) = hypot((x - x0).toFloat(), (y - y0).toFloat())
        var pohon = sekitar.count { (x, y) -> petak[y * LEBAR + x] == Medan.HUTAN }
        for ((x, y) in sekitar.sortedBy { (x, y) -> Peta.acak(x + 3, y + 29) }) {
            if (pohon >= CUKUP_KAYU) break
            if (jauh(x, y) !in 9f..15f) continue
            for (dy in -2..2) for (dx in -2..2) {
                val i = (y + dy) * LEBAR + x + dx
                if (dx * dx + dy * dy > 5 || petak[i] != Medan.DATARAN || i in endapan || Peta.acak(x + dx, y + dy) % 100 >= 88) continue
                // Tepi sungai dan endapan tetap lapang.
                if ((-1..1).any { b -> (-1..1).any { a -> petak[i + b * LEBAR + a] == Medan.SUNGAI || i + b * LEBAR + a in endapan } }) continue
                petak[i] = Medan.HUTAN
                pohon++
            }
        }
        for (jenis in listOf(Sumber.EMAS, Sumber.BATU)) {
            var kurang = CUKUP - sekitar.count { (x, y) -> sumber(x, y) == jenis }
            for ((x, y) in sekitar.sortedBy { (x, y) -> Peta.acak(x + 7, y + jenis.ordinal * 13) }) {
                if (kurang <= 0) break
                if (jauh(x, y) < 10f || petak[y * LEBAR + x] != Medan.DATARAN) continue
                val terbuka = (-1..1).all { dy -> (-1..1).all { dx ->
                    val j = (y + dy) * LEBAR + x + dx
                    (petak[j] == Medan.DATARAN || petak[j] == Medan.HUTAN) && j !in endapan
                } }
                if (!terbuka) continue
                endapan[y * LEBAR + x] = jenis
                kurang--
            }
        }
    }

    /**
     * Gerombolan ikan di laut dangkal: tidak menempel ke pantai, supaya hanya bisa diambil perahu,
     * dan setiap kota mendapat beberapa gerombolan yang tidak jauh.
     */
    private fun tebarIkan(petak: Array<Medan>, darat: IntArray, endapan: MutableMap<Int, Sumber>) {
        fun laut(x: Int, y: Int) = x in 0 until LEBAR && y in 0 until TINGGI && petak[y * LEBAR + x] == Medan.LAUT && darat[y * LEBAR + x] < 0
        fun lapang(x: Int, y: Int) = (-3..3).all { dy -> (-3..3).all { dx -> laut(x + dx, y + dy) } }
        val pusat = ArrayList<Pair<Int, Int>>()
        fun tebar(x: Int, y: Int) {
            pusat.add(x to y)
            for (dy in -1..1) for (dx in -1..1) {
                if (dx == 0 && dy == 0 || Peta.acak(x + dx, y + dy) % 100 < 45) endapan[(y + dy) * LEBAR + x + dx] = Sumber.MAKANAN
            }
        }
        fun jauh(x: Int, y: Int) = pusat.minOfOrNull { hypot((it.first - x).toFloat(), (it.second - y).toFloat()) } ?: Float.MAX_VALUE
        // Dekat kota lebih dulu, lalu sepanjang pesisir lain.
        for (k in KERAJAAN) {
            val x0 = k.x.toInt()
            val y0 = k.y.toInt()
            val calon = (-JARI_IKAN..JARI_IKAN).flatMap { dy -> (-JARI_IKAN..JARI_IKAN).map { dx -> x0 + dx to y0 + dy } }
                .filter { (x, y) -> hypot((x - x0).toFloat(), (y - y0).toFloat()) <= JARI_IKAN && lapang(x, y) }
                .sortedBy { (x, y) -> hypot((x - x0).toFloat(), (y - y0).toFloat()) + Peta.acak(x + 11, y + 5) % 100 * 0.06f }
            var banyak = 0
            for ((x, y) in calon) {
                if (banyak >= IKAN_KOTA) break
                if (jauh(x, y) < 6f) continue
                tebar(x, y)
                banyak++
            }
        }
        for (b in 0 until TINGGI / PETAK_IKAN) for (a in 0 until LEBAR / PETAK_IKAN) {
            val x = a * PETAK_IKAN + Peta.acak(a, b + 40) % PETAK_IKAN
            val y = b * PETAK_IKAN + Peta.acak(a + 40, b) % PETAK_IKAN
            val pesisir = lapang(x, y) && (-9..9 step 3).any { dy -> (-9..9 step 3).any { dx -> x + dx in 0 until LEBAR && y + dy in 0 until TINGGI && darat[(y + dy) * LEBAR + x + dx] >= 0 } }
            if (pesisir && jauh(x, y) >= 9f) tebar(x, y)
        }
    }

    /** Hutan menipis di dekat kota, supaya setiap kerajaan punya lahan membangun yang setara. */
    private fun lapang(x: Int, y: Int): Float {
        val jauh = KERAJAAN.minOf { hypot(it.x - x, it.y - y) }
        return maxOf(0f, 15f - jauh) * 0.045f
    }

    /** Kerapatan hutan 0..1 yang berubah halus, supaya tepi hutannya tidak kotak-kotak. */
    private fun rimbun(x: Int, y: Int): Float {
        fun halus(sisi: Int, geser: Int): Float {
            val a = x / sisi
            val b = y / sisi
            fun n(i: Int, j: Int) = Peta.acak(i + geser, j + geser * 3) % 1000 / 999f
            val u = (x % sisi + 0.5f) / sisi
            val v = (y % sisi + 0.5f) / sisi
            val tu = u * u * (3 - 2 * u)
            val tv = v * v * (3 - 2 * v)
            return (n(a, b) * (1 - tu) + n(a + 1, b) * tu) * (1 - tv) + (n(a, b + 1) * (1 - tu) + n(a + 1, b + 1) * tu) * tv
        }
        return halus(9, 5) * 0.7f + halus(4, 71) * 0.3f
    }

    /** Garis pantai pulau kecil: lonjong yang tidak rata. */
    private fun bulat(x: Float, y: Float, rx: Float, ry: Float): FloatArray {
        val n = LINGKARAN.size / 2
        return FloatArray(n * 2) { i ->
            val besar = 0.82f + Peta.acak(x.toInt() + i / 2 * 5, y.toInt() + i / 2) % 100 * 0.0036f
            if (i % 2 == 0) x + LINGKARAN[i] * rx * besar else y + LINGKARAN[i] * ry * besar
        }
    }

    /** Ruas yang panjang dan lurus dipecah lalu digeser sedikit, supaya pantai dan sungai berkelok alami. */
    private fun lekuk(titik: FloatArray, tutup: Boolean = true): FloatArray {
        val hasil = ArrayList<Float>()
        val n = titik.size / 2
        for (i in 0 until if (tutup) n else n - 1) {
            val x0 = titik[i * 2]; val y0 = titik[i * 2 + 1]
            val x1 = titik[(i + 1) % n * 2]; val y1 = titik[(i + 1) % n * 2 + 1]
            val panjang = hypot(x1 - x0, y1 - y0)
            val ruas = maxOf(1, (panjang / PANJANG_RUAS).toInt())
            hasil.add(x0); hasil.add(y0)
            for (r in 1 until ruas) {
                val t = r / ruas.toFloat()
                val x = x0 + (x1 - x0) * t
                val y = y0 + (y1 - y0) * t
                val geser = (Peta.acak(x.toInt(), y.toInt()) % 200 / 100f - 1f) * minOf(LEKUK, panjang / 8f)
                hasil.add(x - (y1 - y0) / panjang * geser)
                hasil.add(y + (x1 - x0) / panjang * geser)
            }
        }
        if (!tutup) { hasil.add(titik[titik.size - 2]); hasil.add(titik[titik.size - 1]) }
        return hasil.toFloatArray()
    }

    /** Dua belas titik di lingkaran; ditulis angkanya supaya sama persis di semua HP. */
    private val LINGKARAN = p(1f,0f, 0.87f,0.5f, 0.5f,0.87f, 0f,1f, -0.5f,0.87f, -0.87f,0.5f, -1f,0f, -0.87f,-0.5f, -0.5f,-0.87f, 0f,-1f, 0.5f,-0.87f, 0.87f,-0.5f)
    /** Di sekitar tiap kota ada paling sedikit sekian petak emas dan sekian petak batu. */
    private const val CUKUP = 14
    private const val CUKUP_KAYU = 110
    /** Tiap kota mendapat sekian gerombolan ikan sejauh paling banyak [JARI_IKAN]; di tempat lain satu tiap kotak [PETAK_IKAN]. */
    private const val IKAN_KOTA = 4
    private const val JARI_IKAN = 30
    private const val PETAK_IKAN = 14
    private const val JARI_CUKUP = 18
    /** Jarak kampung paling dekat ke ibu kota dan ke kampung lain, dan sejauh mana tempatnya dicari. */
    private const val JARAK_KOTA = 20f
    private const val JARAK_KAMPUNG = 16f
    private const val JARI_CARI = 40
    private const val PANJANG_RUAS = 4.5f
    private const val LEKUK = 1.6f
}
