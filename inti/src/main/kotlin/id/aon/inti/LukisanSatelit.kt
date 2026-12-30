package id.aon.inti

import kotlin.math.floor

/**
 * Peta permainan dilukis bergaya citra satelit, senada dengan peta halaman awal (`tools/gambar_nusantara.py`):
 * laut makin dalam makin gelap, air dangkal kehijauan di tepi pulau, hutan pekat, dan gunung berbayang
 * dari barat laut. Warnanya ARGB; [skala] = piksel tiap petak. Bentuknya tetap peta permainan.
 */
class LukisanSatelit(private val peta: Peta, val skala: Int = 2) {
    val lebar = peta.lebar * skala
    val tinggi = peta.tinggi * skala

    /** Jarak tiap petak air ke daratan terdekat, dalam petak (dibatasi [JAUH]); 0 di darat. */
    private val jarak = FloatArray(peta.lebar * peta.tinggi)
    /** Ketinggian 0..1 dari sebaran gunung, sudah dihaluskan. */
    private val bukit: FloatArray

    init {
        val l = peta.lebar
        for (y in 0 until peta.tinggi) for (x in 0 until l) jarak[y * l + x] = if (peta.medan(x, y) == Medan.LAUT) JAUH else 0f
        // Dua sapuan bolak-balik cukup untuk perkiraan jarak.
        fun dekati(x: Int, y: Int, dx: Int, dy: Int, biaya: Float) {
            val a = x + dx
            val b = y + dy
            if (a in 0 until l && b in 0 until peta.tinggi) jarak[y * l + x] = minOf(jarak[y * l + x], jarak[b * l + a] + biaya)
        }
        for (y in 0 until peta.tinggi) for (x in 0 until l) {
            dekati(x, y, -1, 0, 1f); dekati(x, y, 0, -1, 1f); dekati(x, y, -1, -1, 1.41f); dekati(x, y, 1, -1, 1.41f)
        }
        for (y in peta.tinggi - 1 downTo 0) for (x in l - 1 downTo 0) {
            dekati(x, y, 1, 0, 1f); dekati(x, y, 0, 1, 1f); dekati(x, y, 1, 1, 1.41f); dekati(x, y, -1, 1, 1.41f)
        }
        var h = FloatArray(l * peta.tinggi) { if (peta.medan(it % l, it / l) == Medan.GUNUNG) 1f else 0f }
        repeat(2) { h = haluskan(haluskan(h, 1, 0), 0, 1) }
        bukit = h
    }

    private fun haluskan(a: FloatArray, dx: Int, dy: Int): FloatArray {
        val l = peta.lebar
        return FloatArray(a.size) { i ->
            val x = i % l
            val y = i / l
            var n = 0f
            for (k in -3..3) n += a[(y + k * dy).coerceIn(0, peta.tinggi - 1) * l + (x + k * dx).coerceIn(0, l - 1)]
            n / 7
        }
    }

    private fun ambil(a: FloatArray, u: Float, v: Float): Float {
        val x0 = floor(u - 0.5f).toInt()
        val y0 = floor(v - 0.5f).toInt()
        val fx = u - 0.5f - x0
        val fy = v - 0.5f - y0
        fun p(x: Int, y: Int) = a[y.coerceIn(0, peta.tinggi - 1) * peta.lebar + x.coerceIn(0, peta.lebar - 1)]
        return (p(x0, y0) * (1 - fx) + p(x0 + 1, y0) * fx) * (1 - fy) + (p(x0, y0 + 1) * (1 - fx) + p(x0 + 1, y0 + 1) * fx) * fy
    }

    /** Derau halus -0,5..0,5 yang sama di semua HP; [sel] = lebar gumpalannya dalam petak. */
    private fun derau(u: Float, v: Float, sel: Float, benih: Int): Float {
        val a = u / sel
        val b = v / sel
        val x = floor(a).toInt()
        val y = floor(b).toInt()
        fun mulus(t: Float) = t * t * (3 - 2 * t)
        val fx = mulus(a - x)
        val fy = mulus(b - y)
        fun p(i: Int, j: Int) = (Peta.acak(i + benih * 131, j + benih * 71) and 1023) / 1023f
        return (p(x, y) * (1 - fx) + p(x + 1, y) * fx) * (1 - fy) + (p(x, y + 1) * (1 - fx) + p(x + 1, y + 1) * fx) * fy - 0.5f
    }

    /** Terang (positif) atau bayangan (negatif) lereng di titik (u, v), dengan cahaya dari barat laut. */
    private fun lereng(u: Float, v: Float): Float {
        fun h(a: Float, b: Float) = ambil(bukit, a, b) * (1f + derau(a, b, 3f, 5) * 1.3f + derau(a, b, 1.4f, 6) * 0.8f)
        val tinggi = h(u, v)
        val beda = tinggi - h(u - 1.1f, v - 1.1f)
        return beda * 1.9f + derau(u, v, 2.5f, 7) * tinggi * 0.5f
    }

    /** Warna piksel (px, py). Medannya dibaca saat ini juga, jadi pohon yang ditebang ikut hilang. */
    fun warna(px: Int, py: Int): Int {
        val asliU = (px + 0.5f) / skala
        val asliV = (py + 0.5f) / skala
        // Tepi medan digoyang supaya pantai dan hutan tidak bersudut kotak.
        val u = asliU + derau(asliU, asliV, 2.2f, 1) * 1.5f
        val v = asliV + derau(asliU, asliV, 2.2f, 2) * 1.5f
        val x0 = floor(u - 0.5f).toInt()
        val y0 = floor(v - 0.5f).toInt()
        val fx = u - 0.5f - x0
        val fy = v - 0.5f - y0
        var darat = 0f
        var r = 0f
        var g = 0f
        var b = 0f
        var sungai = 0f
        for (k in 0..3) {
            val x = (x0 + k % 2).coerceIn(0, peta.lebar - 1)
            val y = (y0 + k / 2).coerceIn(0, peta.tinggi - 1)
            val bobot = (if (k % 2 == 0) 1 - fx else fx) * (if (k / 2 == 0) 1 - fy else fy)
            val m = peta.medan(x, y)
            if (m == Medan.LAUT) continue
            val c = when (m) {
                Medan.HUTAN -> HUTAN
                Medan.GUNUNG -> GUNUNG
                Medan.PANTAI -> PANTAI
                else -> DATARAN
            }
            if (m == Medan.SUNGAI) sungai += bobot
            darat += bobot
            r += (c shr 16 and 255) * bobot
            g += (c shr 8 and 255) * bobot
            b += (c and 255) * bobot
        }
        val laut = warnaLaut(asliU, asliV)
        if (darat < 0.04f) return laut
        r /= darat
        g /= darat
        b /= darat
        val butir = derau(asliU, asliV, 0.8f, 3) * 22 + derau(asliU, asliV, 5f, 4) * 20
        // Bercak lahan yang lebih kering, supaya dataran tidak satu warna.
        val kering = ((derau(asliU, asliV, 13f, 15) + derau(asliU, asliV, 4f, 16) * 0.5f - 0.12f) * 1.6f).coerceIn(0f, 0.55f)
        r += (124 - r) * kering
        g += (122 - g) * kering
        b += (76 - b) * kering
        val terang = 1f + lereng(u, v).coerceIn(-0.45f, 0.6f)
        r = (r + butir * 0.8f) * terang
        g = (g + butir) * terang
        b = (b + butir * 0.55f) * terang
        val kali = ((sungai - 0.25f) * 2.5f).coerceIn(0f, 1f)
        r += (SUNGAI_R - r) * kali
        g += (SUNGAI_G - g) * kali
        b += (SUNGAI_B - b) * kali
        val tepi = ((darat - 0.36f) / 0.24f).coerceIn(0f, 1f)
        return argb(
            255,
            (laut shr 16 and 255) + (r - (laut shr 16 and 255)) * tepi,
            (laut shr 8 and 255) + (g - (laut shr 8 and 255)) * tepi,
            (laut and 255) + (b - (laut and 255)) * tepi,
        )
    }

    private fun warnaLaut(u: Float, v: Float): Int {
        val d = ambil(jarak, u, v) + derau(u, v, 5f, 8) * 3f
        val dalam = ((d - 8f) / (JAUH - 10f) + derau(u, v, 46f, 9) * 0.7f).coerceIn(0f, 1f)
        var r = 31f + (10 - 31) * dalam
        var g = 82f + (36 - 82) * dalam
        var b = 112f + (68 - 112) * dalam
        // Alur dasar laut.
        val alur = derau(u, v * 2.2f, 17f, 10) * dalam * 20 + derau(u, v, 2f, 11) * 6
        r += alur * 0.6f
        g += alur * 0.85f
        b += alur
        fun campur(cr: Float, cg: Float, cb: Float, n: Float) {
            r += (cr - r) * n
            g += (cg - g) * n
            b += (cb - b) * n
        }
        campur(40f, 98f, 122f, ((9f - d) / 8f).coerceIn(0f, 1f) * 0.75f)
        campur(58f, 130f, 138f, ((3.5f - d) / 3f).coerceIn(0f, 1f) * (0.55f + derau(u, v, 7f, 12) * 0.9f).coerceIn(0f, 1f))
        return argb(255, r, g, b)
    }

    /**
     * Lapisan tipis tembus pandang, satu piksel tiap petak, untuk ditaruh di atas tanah isometrik: air
     * dangkal kehijauan, laut jauh digelapkan, lereng gunung berbayang, dan daratan berbelang halus seperti dilihat dari atas.
     */
    fun rona(): IntArray = IntArray(peta.lebar * peta.tinggi) { i ->
        val u = i % peta.lebar + 0.5f
        val v = i / peta.lebar + 0.5f
        if (jarak[i] > 0f) {
            val dangkal = ((4.5f - jarak[i]) / 3.5f).coerceIn(0f, 1f)
            val dalam = ((jarak[i] - 2f) / (JAUH - 8f) + derau(u, v, 30f, 9) * 0.45f).coerceIn(0f, 1f)
            // Di tepi pulau airnya kehijauan; makin jauh makin gelap.
            if (dangkal > 0f) argb((dangkal * 64).toInt(), 78f, 176f, 164f) else argb((dalam * 150).toInt(), 6f, 24f, 52f)
        } else {
            val n = lereng(u, v) * 1.3f + derau(u, v, 9f, 13) * 0.5f + derau(u, v, 3.5f, 14) * 0.25f
            if (n < 0f) argb((-n * 170).toInt().coerceAtMost(95), 8f, 26f, 12f) else argb((n * 130).toInt().coerceAtMost(70), 224f, 214f, 160f)
        }
    }

    private fun argb(a: Int, r: Float, g: Float, b: Float) =
        (a shl 24) or (r.toInt().coerceIn(0, 255) shl 16) or (g.toInt().coerceIn(0, 255) shl 8) or b.toInt().coerceIn(0, 255)

    private companion object {
        const val JAUH = 30f
        const val DATARAN = 0x5a7a38
        const val HUTAN = 0x2a4c2a
        const val GUNUNG = 0x82765a
        const val PANTAI = 0xaea47a
        const val SUNGAI_R = 70f
        const val SUNGAI_G = 122f
        const val SUNGAI_B = 134f
    }
}
