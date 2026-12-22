package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowInsets
import id.aon.inti.Kamera
import id.aon.inti.Medan
import id.aon.inti.Peta

class TampilanPeta(context: Context) : View(context) {
    private val peta = Peta.nusantara()
    private val kamera = Kamera(peta.lebar, peta.tinggi)
    private val dp = resources.displayMetrics.density
    private val cat = Paint()
    private val tulisan = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val bentuk = Path()
    private var awal: FloatArray? = null
    private var sudahDiatur = false
    private var atasAman = 0f
    private var pesan = "Geser untuk menjelajah, cubit untuk memperbesar"

    private val cubit = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            kamera.perbesar(d.scaleFactor, d.focusX, d.focusY)
            invalidate()
            return true
        }
    })

    private val gerak = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            if (!cubit.isInProgress) {
                kamera.geser(-dx, -dy)
                invalidate()
            }
            return true
        }
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            val x = kamera.kePetaX(e.x)
            val y = kamera.kePetaY(e.y)
            val kota = Peta.KERAJAAN.firstOrNull {
                kotlin.math.hypot(kamera.keLayarX(it.x) - e.x, kamera.keLayarY(it.y) - e.y) < 28 * dp
            }
            pesan = kota?.let { "Kerajaan ${it.nama}" } ?: namaMedan(peta.medan(x.toInt(), y.toInt()))
            invalidate()
            return true
        }
    })

    private fun namaMedan(m: Medan) = when (m) {
        Medan.LAUT -> "Laut"
        Medan.PANTAI -> "Pantai"
        Medan.DATARAN -> "Dataran"
        Medan.HUTAN -> "Hutan"
        Medan.GUNUNG -> "Gunung"
    }

    fun simpan() = floatArrayOf(kamera.pusatX, kamera.pusatY, kamera.skala)
    fun pulihkan(data: FloatArray) { awal = data }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        kamera.aturLayar(w.toFloat(), h.toFloat(), 64 * dp)
        if (!sudahDiatur && w > 0 && h > 0) {
            val a = awal
            if (a != null) kamera.atur(a[0], a[1], a[2])
            else Peta.KERAJAAN.first { it.nama == "Majapahit" }.let { kamera.atur(it.x, it.y, 20 * dp) }
            sudahDiatur = true
        }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        atasAman = insets.systemWindowInsetTop.toFloat()
        return super.onApplyWindowInsets(insets)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        cubit.onTouchEvent(e)
        gerak.onTouchEvent(e)
        return true
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(warna(Medan.LAUT))
        val x0 = kamera.kePetaX(0f).toInt().coerceAtLeast(0)
        val x1 = kamera.kePetaX(width.toFloat()).toInt().coerceAtMost(peta.lebar - 1)
        val y0 = kamera.kePetaY(0f).toInt().coerceAtLeast(0)
        val y1 = kamera.kePetaY(height.toFloat()).toInt().coerceAtMost(peta.tinggi - 1)

        // Petak sejenis yang berderet digambar sekali jalan.
        for (y in y0..y1) {
            var x = x0
            while (x <= x1) {
                val m = peta.medan(x, y)
                var akhir = x + 1
                while (akhir <= x1 && peta.medan(akhir, y) == m) akhir++
                if (m != Medan.LAUT) {
                    cat.color = warna(m)
                    c.drawRect(
                        kamera.keLayarX(x.toFloat()), kamera.keLayarY(y.toFloat()),
                        kamera.keLayarX(akhir.toFloat()) + 1, kamera.keLayarY(y + 1f) + 1, cat,
                    )
                }
                x = akhir
            }
        }
        if (kamera.skala >= 14 * dp) {
            for (y in y0..y1) for (x in x0..x1) hiasan(c, x, y)
        }
        for (k in Peta.KERAJAAN) kota(c, kamera.keLayarX(k.x), kamera.keLayarY(k.y), k.nama)

        tulisan.textSize = 16 * dp
        cat.color = Color.argb(170, 0, 0, 0)
        val atas = atasAman + 8 * dp
        c.drawRect(0f, atas, width.toFloat(), atas + 52 * dp, cat)
        tulisan.color = Color.rgb(233, 196, 106)
        c.drawText("Age of Nusantara", width / 2f, atas + 20 * dp, tulisan)
        tulisan.textSize = 13 * dp
        tulisan.color = Color.WHITE
        c.drawText(pesan, width / 2f, atas + 41 * dp, tulisan)
    }

    private fun warna(m: Medan) = when (m) {
        Medan.LAUT -> Color.rgb(30, 78, 110)
        Medan.PANTAI -> Color.rgb(214, 196, 140)
        Medan.DATARAN -> Color.rgb(112, 160, 76)
        Medan.HUTAN -> Color.rgb(66, 122, 62)
        Medan.GUNUNG -> Color.rgb(122, 112, 92)
    }

    private fun hiasan(c: Canvas, x: Int, y: Int) {
        val m = peta.medan(x, y)
        val s = kamera.skala
        val px = kamera.keLayarX(x + 0.5f)
        val py = kamera.keLayarY(y + 0.8f)
        when (m) {
            Medan.HUTAN -> {
                cat.color = Color.rgb(96, 66, 40)
                c.drawRect(px - s * 0.05f, py - s * 0.25f, px + s * 0.05f, py, cat)
                cat.color = Color.rgb(36, 92, 46)
                c.drawCircle(px, py - s * 0.4f, s * 0.27f, cat)
            }
            Medan.GUNUNG -> {
                cat.color = Color.rgb(86, 78, 66)
                segitiga(c, px - s * 0.5f, py, px, py - s * 0.85f, px + s * 0.5f, py)
                cat.color = Color.rgb(220, 214, 200)
                segitiga(c, px - s * 0.14f, py - s * 0.61f, px, py - s * 0.85f, px + s * 0.14f, py - s * 0.61f)
            }
            else -> {}
        }
    }

    private fun segitiga(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) {
        bentuk.rewind()
        bentuk.moveTo(ax, ay)
        bentuk.lineTo(bx, by)
        bentuk.lineTo(cx, cy)
        bentuk.close()
        c.drawPath(bentuk, cat)
    }

    /** Penanda ibu kota: gapura merah bata, dengan nama bila cukup besar. */
    private fun kota(c: Canvas, x: Float, y: Float, nama: String) {
        val s = (kamera.skala * 1.1f).coerceAtLeast(8 * dp)
        cat.color = Color.rgb(200, 85, 61)
        segitiga(c, x - s * 0.6f, y + s * 0.3f, x - s * 0.12f, y - s * 0.8f, x - s * 0.12f, y + s * 0.3f)
        segitiga(c, x + s * 0.6f, y + s * 0.3f, x + s * 0.12f, y - s * 0.8f, x + s * 0.12f, y + s * 0.3f)
        if (kamera.skala >= 6 * dp) {
            tulisan.textSize = 12 * dp
            tulisan.color = Color.WHITE
            tulisan.setShadowLayer(3 * dp, 0f, 0f, Color.BLACK)
            c.drawText(nama, x, y + s * 0.3f + 14 * dp, tulisan)
            tulisan.clearShadowLayer()
        }
    }
}
