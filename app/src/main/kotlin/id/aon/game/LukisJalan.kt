package id.aon.game

import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import id.aon.inti.Peta
import id.aon.inti.PotretJalan

/**
 * Jalan tanah pada potongan tanah: bahu yang membaur ke rumput, badan jalan bertekstur kerikil,
 * lalu rumput dan kerikil di tepinya. Koordinatnya sama dengan [LapisTanah]: petak selebar 128.
 * Tiap utas memakai pelukisnya sendiri.
 */
internal class LukisJalan(private val gambar: Gambar) {
    private companion object {
        const val SETENGAH = 64f
        /** Bahu jalan: dari yang paling lebar dan samar ke yang paling pekat. */
        val LAPIS_BAHU = listOf(
            Color.argb(60, 150, 122, 76) to 0.92f,
            Color.argb(120, 140, 112, 70) to 0.76f,
            Color.argb(255, 122, 96, 62) to 0.64f,
        )
        val SISI = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        /** Rumput tepi jalan sedikit lebih kecil daripada hiasan tanah. */
        const val SKALA_HIASAN = 0.4f
        /** Sejauh ini jalan masuk ke bawah tangga bangunan, dihitung dari tengah petak pintu. */
        const val MASUK_PINTU = 0.95f
        const val MASUK_JEMBATAN = 0.55f
    }

    private val cat = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val catHiasan = Paint(Paint.FILTER_BITMAP_FLAG)
    private val lintasan = Path()
    private val kotak = RectF()
    // Tekstur menempel pada tanah.
    private val tekstur = BitmapShader(gambar.teksturJalan(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
        setLocalMatrix(Matrix().apply { setScale(0.4f, 0.2f) })
    }

    private fun sx(x: Float, y: Float) = (x - y) * SETENGAH
    private fun sy(x: Float, y: Float) = (x + y) * SETENGAH / 2

    /** Gambar jalan yang menyentuh persegi dunia bersisi [sisi] mulai ([kiri], [atas]). */
    fun gambar(c: Canvas, jalan: PotretJalan, lebarPeta: Int, kiri: Int, atas: Int, sisi: Int) {
        val dekat = jalan.darat.filter {
            val px = sx(it % lebarPeta + 0.5f, it / lebarPeta + 0.5f)
            val py = sy(it % lebarPeta + 0.5f, it / lebarPeta + 0.5f)
            px > kiri - 200 && px < kiri + sisi + 200 && py > atas - 130 && py < atas + sisi + 130
        }
        if (dekat.isEmpty()) return
        // Titik tengah tiap petak digeser sedikit (tetap untuk petak yang sama) supaya jalannya
        // berkelok alami; di depan pintu tidak digeser supaya lurus ke tangganya.
        fun gx(x: Int, y: Int) = x + 0.5f + if (jalan.diDepanPintu(x, y)) 0f else (Peta.acak(x, y) % 21 - 10) / 100f
        fun gy(x: Int, y: Int) = y + 0.5f + if (jalan.diDepanPintu(x, y)) 0f else (Peta.acak(y, x + 5) % 21 - 10) / 100f
        lintasan.rewind()
        for (t in dekat) {
            val x = t % lebarPeta
            val y = t / lebarPeta
            val ax = gx(x, y)
            val ay = gy(x, y)
            fun garis(bx: Float, by: Float) {
                lintasan.moveTo(sx(ax, ay), sy(ax, ay))
                lintasan.lineTo(sx(bx, by), sy(bx, by))
            }
            garis(ax + 0.001f, ay)
            for (d in jalan.arah(x, y)) {
                val (dx, dy) = PotretJalan.ARAH[d]
                // Jalan diteruskan sampai ke ujung jembatan.
                if (jalan.jembatanDi(x + dx, y + dy)) garis(x + 0.5f + dx * MASUK_JEMBATAN, y + 0.5f + dy * MASUK_JEMBATAN)
                else garis(gx(x + dx, y + dy), gy(x + dx, y + dy))
            }
            for (u in jalan.ujung) if (u.x == x && u.y == y) garis(ax + u.dx * MASUK_PINTU, ay + u.dy * MASUK_PINTU)
        }
        cat.shader = null
        for ((warna, lebar) in LAPIS_BAHU) {
            cat.color = warna
            cat.strokeWidth = SETENGAH * lebar
            c.drawPath(lintasan, cat)
        }
        cat.shader = tekstur
        cat.color = Color.BLACK
        cat.strokeWidth = SETENGAH * 0.58f
        c.drawPath(lintasan, cat)
        // Rumput dan kerikil menutupi tepi supaya menyatu dengan lingkungan.
        for (t in dekat) {
            val x = t % lebarPeta
            val y = t / lebarPeta
            var acak = Peta.acak(x * 7 + 3, y * 11 + 1)
            for ((dx, dy) in SISI) {
                acak = Peta.acak(acak, dx * 3 + dy)
                if (jalan.ada(x + dx, y + dy) || acak % 3 == 0) continue
                if (jalan.ujung.any { it.x == x && it.y == y && it.dx == dx && it.dy == dy }) continue
                val geser = (acak / 3 % 41 - 20) / 100f
                val jauh = 0.36f + (acak / 128 % 10) / 100f
                val s = if (acak % 7 == 1) gambar.kerikil[acak / 7 % 3] else gambar.rumput[acak / 7 % 6]
                val hx = gx(x, y) + dx * jauh - dy * geser
                val hy = gy(x, y) + dy * jauh + dx * geser
                val kx = sx(hx, hy) - s.jangkarX * SKALA_HIASAN
                val ky = sy(hx, hy) - s.jangkarY * SKALA_HIASAN
                kotak.set(kx, ky, kx + s.lebar * SKALA_HIASAN, ky + s.tinggi * SKALA_HIASAN)
                c.drawBitmap(s.bitmap, null, kotak, catHiasan)
            }
        }
    }
}
