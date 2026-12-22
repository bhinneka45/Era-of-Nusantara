package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import id.aon.inti.Kamera
import id.aon.inti.Permainan
import id.aon.inti.Sumatera
import id.aon.inti.Warga
import kotlin.math.hypot

/**
 * Layar permainan. Ketuk warga = pilih satu. Tahan lalu seret (atau mode Blok) = pilih banyak.
 * Ketuk tanah, atau seret dari warga terpilih = suruh berjalan. Dua jari = geser dan zoom.
 */
class TampilanWilayah(context: Context, private val keluar: () -> Unit) : View(context) {
    private enum class Sentuhan { TIDAK, TUNGGU, GESER, KOTAK, TARIK, DUA, TOMBOL }

    private val permainan = Permainan(Sumatera.buat())
    private val peta = permainan.peta
    private val kamera = Kamera(peta.lebar, peta.tinggi)
    private val dp = resources.displayMetrics.density
    private val lukis = Lukis(dp)
    private val geserMin = ViewConfiguration.get(context).scaledTouchSlop

    private var sentuhan = Sentuhan.TIDAK
    private var awalX = 0f
    private var awalY = 0f
    private var kiniX = 0f
    private var kiniY = 0f
    private var modeBlok = false
    private var sudahDiatur = false
    private var kameraAwal: FloatArray? = null
    private var waktu = 0L
    private var atasAman = 0f
    private var pesan = "Ketuk warga, atau tahan lalu seret untuk memilih banyak"

    private val namaTombol = listOf("Semua", "Blok", "Batal", "Peta")
    private val tombol = List(namaTombol.size) { RectF() }

    private val tahan = Runnable {
        if (sentuhan == Sentuhan.TUNGGU && wargaDi(awalX, awalY)?.terpilih != true) {
            sentuhan = Sentuhan.KOTAK
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            invalidate()
        }
    }

    private val cubit = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            kamera.perbesar(d.scaleFactor, d.focusX, d.focusY)
            return true
        }
    })

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        kamera.aturLayar(w.toFloat(), h.toFloat(), 80 * dp)
        if (!sudahDiatur) {
            val a = kameraAwal
            val kota = peta.kerajaan.first()
            if (a != null) kamera.atur(a[0], a[1], a[2]) else kamera.atur(kota.x, kota.y, 34 * dp)
            sudahDiatur = true
        }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        atasAman = insets.systemWindowInsetTop.toFloat()
        return super.onApplyWindowInsets(insets)
    }

    fun simpan() = floatArrayOf(kamera.pusatX, kamera.pusatY, kamera.skala) + permainan.simpan()

    fun pulihkan(data: FloatArray) {
        if (data.size < 3) return
        kameraAwal = data.copyOfRange(0, 3)
        permainan.pulihkan(data.copyOfRange(3, data.size))
    }

    private fun wargaDi(x: Float, y: Float): Warga? =
        permainan.warga
            .minByOrNull { hypot(kamera.keLayarX(it.x) - x, kamera.keLayarY(it.y) - y) }
            ?.takeIf { hypot(kamera.keLayarX(it.x) - x, kamera.keLayarY(it.y) - y) < 28 * dp }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        cubit.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                awalX = e.x; awalY = e.y; kiniX = e.x; kiniY = e.y
                val t = tombol.indexOfFirst { it.contains(e.x, e.y) }
                if (t >= 0) {
                    sentuhan = Sentuhan.TOMBOL
                } else {
                    sentuhan = Sentuhan.TUNGGU
                    postDelayed(tahan, 300L)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(tahan)
                sentuhan = Sentuhan.DUA
                kiniX = tengahX(e, -1); kiniY = tengahY(e, -1)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                kiniX = tengahX(e, e.actionIndex); kiniY = tengahY(e, e.actionIndex)
            }
            MotionEvent.ACTION_MOVE -> {
                val x = tengahX(e, -1)
                val y = tengahY(e, -1)
                if (sentuhan == Sentuhan.TUNGGU && hypot(x - awalX, y - awalY) > geserMin) {
                    removeCallbacks(tahan)
                    sentuhan = when {
                        wargaDi(awalX, awalY)?.terpilih == true -> Sentuhan.TARIK
                        modeBlok -> Sentuhan.KOTAK
                        else -> Sentuhan.GESER
                    }
                }
                if (sentuhan == Sentuhan.GESER || sentuhan == Sentuhan.DUA) kamera.geser(x - kiniX, y - kiniY)
                kiniX = x; kiniY = y
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(tahan)
                selesai(e.x, e.y)
                sentuhan = Sentuhan.TIDAK
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(tahan)
                sentuhan = Sentuhan.TIDAK
            }
        }
        invalidate()
        return true
    }

    private fun tengahX(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getX(i); n++ }
        return j / n
    }

    private fun tengahY(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getY(i); n++ }
        return j / n
    }

    private fun selesai(x: Float, y: Float) {
        when (sentuhan) {
            Sentuhan.TOMBOL -> when (tombol.indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }) {
                0 -> { permainan.pilihSemua(); pesanPilihan() }
                1 -> {
                    modeBlok = !modeBlok
                    pesan = if (modeBlok) "Mode Blok: seret satu jari untuk memilih" else "Mode Blok mati"
                }
                2 -> { permainan.batalPilih(); pesan = "Pilihan dibatalkan" }
                3 -> keluar()
            }
            Sentuhan.TUNGGU -> ketuk(x, y)
            Sentuhan.KOTAK -> if (hypot(x - awalX, y - awalY) <= geserMin) ketuk(x, y) else {
                // Kotak diukur dari badan warga yang tampak, sedikit di atas titik kakinya.
                val badan = badan()
                permainan.pilihKotak(
                    kamera.kePetaX(awalX), kamera.kePetaY(awalY + badan),
                    kamera.kePetaX(x), kamera.kePetaY(y + badan),
                )
                pesanPilihan()
            }
            Sentuhan.TARIK -> jalan(x, y)
            else -> {}
        }
    }

    private fun ketuk(x: Float, y: Float) {
        val w = wargaDi(x, y)
        if (w != null) { permainan.pilih(w); pesanPilihan() } else jalan(x, y)
    }

    private fun jalan(x: Float, y: Float) {
        val n = permainan.perintahkan(kamera.kePetaX(x), kamera.kePetaY(y))
        if (n > 0) {
            pesan = "$n warga berjalan"
            waktu = System.nanoTime()
        }
    }

    private fun pesanPilihan() {
        val n = permainan.jumlahTerpilih
        pesan = if (n == 0) "Tidak ada warga terpilih" else "$n warga terpilih. Ketuk atau seret ke tujuan"
    }

    private fun ukuranWarga() = (kamera.skala * 0.9f).coerceIn(14 * dp, 48 * dp)

    private fun badan() = ukuranWarga() * 0.4f

    override fun onDraw(c: Canvas) {
        val kini = System.nanoTime()
        if (permainan.adaYangBerjalan) {
            permainan.perbarui(((kini - waktu) / 1e9f).coerceIn(0f, 0.1f))
        }
        waktu = kini

        lukis.medan(c, peta, kamera)
        for (k in peta.kerajaan) lukis.kota(c, kamera, k.x, k.y, k.nama)
        for (w in permainan.warga.sortedBy { it.y }) gambarWarga(c, w)

        if (sentuhan == Sentuhan.KOTAK) {
            lukis.cat.color = Color.argb(60, 255, 255, 255)
            c.drawRect(minOf(awalX, kiniX), minOf(awalY, kiniY), maxOf(awalX, kiniX), maxOf(awalY, kiniY), lukis.cat)
            lukis.cat.style = Paint.Style.STROKE
            lukis.cat.strokeWidth = 2 * dp
            lukis.cat.color = Color.WHITE
            c.drawRect(minOf(awalX, kiniX), minOf(awalY, kiniY), maxOf(awalX, kiniX), maxOf(awalY, kiniY), lukis.cat)
            lukis.cat.style = Paint.Style.FILL
        }
        if (sentuhan == Sentuhan.TARIK) {
            lukis.cat.color = Color.rgb(255, 230, 120)
            lukis.cat.strokeWidth = 2 * dp
            for (w in permainan.warga) if (w.terpilih) {
                c.drawLine(kamera.keLayarX(w.x), kamera.keLayarY(w.y), kiniX, kiniY, lukis.cat)
            }
            c.drawCircle(kiniX, kiniY, 8 * dp, lukis.cat)
        }

        lukis.kepala(c, atasAman, "Sriwijaya", pesan)
        gambarTombol(c)

        if (permainan.adaYangBerjalan) postInvalidateOnAnimation()
    }

    private fun gambarWarga(c: Canvas, w: Warga) {
        val s = ukuranWarga()
        val x = kamera.keLayarX(w.x)
        val y = kamera.keLayarY(w.y)
        val cat = lukis.cat
        if (w.terpilih) {
            cat.style = Paint.Style.STROKE
            cat.strokeWidth = 2 * dp
            cat.color = Color.rgb(255, 230, 120)
            c.drawOval(x - s * 0.45f, y - s * 0.18f, x + s * 0.45f, y + s * 0.18f, cat)
            cat.style = Paint.Style.FILL
        }
        cat.color = Color.rgb(200, 85, 61) // baju
        lukis.segitiga(c, x - s * 0.28f, y, x, y - s * 0.75f, x + s * 0.28f, y)
        cat.color = Color.rgb(196, 140, 100) // kepala
        c.drawCircle(x, y - s * 0.72f, s * 0.18f, cat)
        cat.color = Color.rgb(233, 196, 106) // ikat kepala
        c.drawRect(x - s * 0.18f, y - s * 0.9f, x + s * 0.18f, y - s * 0.8f, cat)
    }

    private fun gambarTombol(c: Canvas) {
        val celah = 8 * dp
        val l = minOf((width - celah * 5) / 4, 100 * dp)
        var x = (width - l * 4 - celah * 3) / 2
        for (i in namaTombol.indices) {
            val t = tombol[i]
            t.set(x, height - 76 * dp, x + l, height - 28 * dp)
            lukis.cat.color = if (i == 1 && modeBlok) Color.rgb(200, 85, 61) else Color.argb(200, 0, 0, 0)
            c.drawRoundRect(t, 10 * dp, 10 * dp, lukis.cat)
            lukis.tulisan.textSize = 14 * dp
            lukis.tulisan.color = Color.WHITE
            c.drawText(namaTombol[i], t.centerX(), t.centerY() + 5 * dp, lukis.tulisan)
            x += l + celah
        }
    }
}
