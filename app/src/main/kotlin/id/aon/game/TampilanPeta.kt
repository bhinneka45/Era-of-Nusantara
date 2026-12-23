package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.RectF
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowInsets
import id.aon.inti.Kamera
import id.aon.inti.Medan
import id.aon.inti.Peta

class TampilanPeta(
    context: Context,
    private val lanjutkan: () -> Unit,
    private val baru: () -> Unit,
    private val pengaturan: () -> Unit,
) : View(context) {
    private val peta = Peta.nusantara()
    private val kamera = Kamera(peta.lebar, peta.tinggi)
    private val dp = resources.displayMetrics.density
    private val lukis = Lukis(dp)
    private val tombol = RectF()
    private val tombolLanjut = RectF()
    private val tombolAtur = RectF()
    /** Keterangan permainan yang bisa dilanjutkan; null bila tidak ada. */
    var lanjutan: String? = null
        set(nilai) {
            field = nilai
            tombolLanjut.setEmpty()
            invalidate()
        }
    private var awal: FloatArray? = null
    private var sudahDiatur = false
    private var atasAman = 0f
    private var pesan = "Ketuk tombol di bawah untuk bermain"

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
            if (lanjutan != null && tombolLanjut.contains(e.x, e.y)) {
                lanjutkan()
                return true
            }
            if (tombol.contains(e.x, e.y)) {
                baru()
                return true
            }
            if (tombolAtur.contains(e.x, e.y)) {
                pengaturan()
                return true
            }
            val x = kamera.kePetaX(e.x)
            val y = kamera.kePetaY(e.y)
            val kota = peta.kerajaan.firstOrNull {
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
        Medan.SUNGAI -> "Sungai"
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
        lukis.medan(c, peta, kamera)
        for (k in peta.kerajaan) lukis.kota(c, kamera, k.x, k.y, k.nama)
        lukis.kepala(c, atasAman, "Age of Nusantara", pesan)

        val l = minOf(280 * dp, width - 32 * dp)
        tombol.set((width - l) / 2, height - 80 * dp, (width + l) / 2, height - 28 * dp)
        lukis.cat.color = Color.rgb(200, 85, 61)
        c.drawRoundRect(tombol, 12 * dp, 12 * dp, lukis.cat)
        lukis.tulisan.textSize = 16 * dp
        lukis.tulisan.color = Color.WHITE
        c.drawText(if (lanjutan == null) "Mainkan wilayah Sumatera" else "Permainan baru", tombol.centerX(), tombol.centerY() + 6 * dp, lukis.tulisan)

        tombolAtur.set((width - l) / 2, height - 136 * dp, (width + l) / 2, height - 92 * dp)
        lukis.cat.color = Color.argb(200, 0, 0, 0)
        c.drawRoundRect(tombolAtur, 12 * dp, 12 * dp, lukis.cat)
        c.drawText("Pengaturan", tombolAtur.centerX(), tombolAtur.centerY() + 6 * dp, lukis.tulisan)

        val keterangan = lanjutan ?: return
        tombolLanjut.set((width - l) / 2, height - 200 * dp, (width + l) / 2, height - 148 * dp)
        lukis.cat.color = Color.rgb(46, 125, 80)
        c.drawRoundRect(tombolLanjut, 12 * dp, 12 * dp, lukis.cat)
        lukis.tulisan.textSize = 16 * dp
        c.drawText("Lanjutkan permainan", tombolLanjut.centerX(), tombolLanjut.top + 23 * dp, lukis.tulisan)
        lukis.tulisan.textSize = 11 * dp
        c.drawText(keterangan, tombolLanjut.centerX(), tombolLanjut.top + 41 * dp, lukis.tulisan)
    }
}
