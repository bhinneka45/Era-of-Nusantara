package id.aon.game

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowInsets
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kamera
import id.aon.inti.Kerajaan
import id.aon.inti.Medan
import id.aon.inti.Peta
import kotlin.math.hypot

class TampilanPeta(
    context: Context,
    private val lanjutkan: () -> Unit,
    private val baru: () -> Unit,
    private val panduan: () -> Unit,
    private val pengaturan: () -> Unit,
) : View(context) {
    private val peta = Peta.nusantara()
    /** Semua kerajaan yang bisa dimainkan, di letak sebenarnya. */
    private val kota = DaftarKerajaan.semua.map { Kerajaan(it.nama, Peta.keX(it.bujur), Peta.keY(it.lintang), it.kode) }
    private var dipilih: String? = null
    private val kamera = Kamera(peta.lebar, peta.tinggi)
    private val dp = resources.displayMetrics.density
    private val lukis = Lukis(dp)
    private val riak = Riak(dp)
    private val lukisanPeta = context.assets.open("gambar/nusantara.webp").use { BitmapFactory.decodeStream(it)!! }
    private val catPeta = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val lambang = context.assets.open("logo.png").use { BitmapFactory.decodeStream(it)!! }
    private val kotakLambang = RectF()
    private val bidang = RectF()
    private val tombol = RectF()
    private val tombolLanjut = RectF()
    private val tombolAtur = RectF()
    private val tombolPanduan = RectF()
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
            if (tombolPanduan.contains(e.x, e.y)) {
                panduan()
                return true
            }
            if (tombolAtur.contains(e.x, e.y)) {
                pengaturan()
                return true
            }
            val x = kamera.kePetaX(e.x)
            val y = kamera.kePetaY(e.y)
            fun jarak(k: Kerajaan) = hypot(kamera.keLayarX(k.x) - e.x, kamera.keLayarY(k.y) - e.y)
            val kena = kota.minByOrNull(::jarak)?.takeIf { jarak(it) < 28 * dp }
            dipilih = kena?.kode
            pesan = kena?.let { k -> DaftarKerajaan.dari(k.kode)?.let { "${it.nama}, ${it.masa}" } } ?: namaMedan(peta.medan(x.toInt(), y.toInt()))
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
        kamera.aturLayar(w.toFloat(), h.toFloat(), 28 * dp)
        if (!sudahDiatur && w > 0 && h > 0) {
            val a = awal
            if (a != null) kamera.atur(a[0], a[1], a[2])
            else kota.first { it.kode == "majapahit" }.let { kamera.atur(it.x, it.y, 14 * dp) }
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

    /** Riak hanya di laut lepas, jauh dari garis pantai. */
    private fun gambarRiak(c: Canvas, jam: Long) {
        val x0 = kamera.kePetaX(0f).toInt().coerceAtLeast(0)
        val x1 = kamera.kePetaX(width.toFloat()).toInt().coerceAtMost(peta.lebar - 1)
        val y0 = kamera.kePetaY(0f).toInt().coerceAtLeast(0)
        val y1 = kamera.kePetaY(height.toFloat()).toInt().coerceAtMost(peta.tinggi - 1)
        val jarang = if (kamera.skala < 9 * dp) 13 else 5
        for (y in y0..y1) for (x in x0..x1) {
            val acak = Peta.acak(x + 3, y + 5)
            if (acak % jarang != 0 || peta.medan(x, y) != Medan.LAUT) continue
            if (peta.medan(x - 1, y) != Medan.LAUT || peta.medan(x + 1, y) != Medan.LAUT) continue
            riak.tambah(
                kamera.keLayarX(x + 0.5f), kamera.keLayarY(y + 0.5f),
                acak / 7, jam, kamera.skala * 0.3f, kamera.skala * 0.4f,
            )
        }
        riak.gambar(c)
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.rgb(24, 78, 116))
        bidang.set(kamera.keLayarX(0f), kamera.keLayarY(0f), kamera.keLayarX(peta.lebar.toFloat()), kamera.keLayarY(peta.tinggi.toFloat()))
        c.drawBitmap(lukisanPeta, null, bidang, catPeta)
        val jam = SystemClock.uptimeMillis()
        gambarRiak(c, jam)
        for (k in kota) lukis.kota(c, kamera, k.x, k.y, k.nama, k.kode == dipilih, jam)
        lukis.kepala(c, atasAman, "Age of Nusantara", pesan)
        // Lambang di kiri judul, setinggi pita kepala.
        kotakLambang.set(8 * dp, atasAman + 12 * dp, 52 * dp, atasAman + 56 * dp)
        c.drawBitmap(lambang, null, kotakLambang, catPeta)

        val l = minOf(280 * dp, width - 32 * dp)
        tombol.set((width - l) / 2, height - 80 * dp, (width + l) / 2, height - 28 * dp)
        Gaya.panel(c, lukis.cat, tombol, 12 * dp, dp, Gaya.UTAMA, Gaya.EMAS)
        lukis.tulisan.textSize = 16 * dp
        lukis.tulisan.color = Color.WHITE
        c.drawText(if (lanjutan == null) "Main" else "Permainan baru", tombol.centerX(), tombol.centerY() + 6 * dp, lukis.tulisan)

        // Panduan dan pengaturan sebaris; panduan ditonjolkan selama belum pernah bermain.
        tombolPanduan.set((width - l) / 2, height - 136 * dp, width / 2f - 4 * dp, height - 92 * dp)
        tombolAtur.set(width / 2f + 4 * dp, height - 136 * dp, (width + l) / 2, height - 92 * dp)
        lukis.tulisan.textSize = 15 * dp
        for ((t, judul) in listOf(tombolPanduan to "Cara bermain", tombolAtur to "Pengaturan")) {
            Gaya.panel(c, lukis.cat, t, 12 * dp, dp, bingkai = if (t === tombolPanduan && lanjutan == null) Gaya.EMAS else Gaya.BINGKAI)
            c.drawText(judul, t.centerX(), t.centerY() + 5.5f * dp, lukis.tulisan)
        }

        // Air dan penanda terus bergerak selama layar ini tampak.
        postInvalidateDelayed(80L)

        val keterangan = lanjutan ?: return
        tombolLanjut.set((width - l) / 2, height - 200 * dp, (width + l) / 2, height - 148 * dp)
        Gaya.panel(c, lukis.cat, tombolLanjut, 12 * dp, dp, Color.rgb(52, 108, 72), Gaya.EMAS)
        lukis.tulisan.textSize = 16 * dp
        c.drawText("Lanjutkan permainan", tombolLanjut.centerX(), tombolLanjut.top + 23 * dp, lukis.tulisan)
        lukis.tulisan.textSize = 11 * dp
        c.drawText(keterangan, tombolLanjut.centerX(), tombolLanjut.top + 41 * dp, lukis.tulisan)
    }
}
