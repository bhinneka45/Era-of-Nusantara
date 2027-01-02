package id.aon.game

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.WindowInsets
import id.aon.inti.DaftarKerajaan
import id.aon.inti.Kamera
import id.aon.inti.Kerajaan
import id.aon.inti.Peta
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Halaman awal: peta Nusantara yang hidup, judul, dan papan tombol (di bawah saat tegak, di kanan saat mendatar). */
class TampilanPeta(
    context: Context,
    private val lanjutkan: () -> Unit,
    private val baru: () -> Unit,
    private val panduan: () -> Unit,
    private val pengaturan: () -> Unit,
) : View(context) {
    private val peta = Peta.nusantara()
    /** Semua kerajaan yang bisa dimainkan, di letak sebenarnya; yang di selatan digambar belakangan. */
    private val kota = DaftarKerajaan.semua.map { Kerajaan(it.nama, Peta.keX(it.bujur), Peta.keY(it.lintang), it.kode) }.sortedBy { it.y }
    private var dipilih: String? = null
    private val kamera = Kamera(peta.lebar, peta.tinggi)
    private val dp = resources.displayMetrics.density
    private val hidup = BerandaHidup(context.assets, dp)
    private val lukisanPeta = context.assets.open("gambar/nusantara.webp").use { BitmapFactory.decodeStream(it)!! }
    private val catPeta = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val tulisan = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val hurufJudul = Hiasan.huruf(context)
    private val lambang = context.assets.open("logo.png").use { BitmapFactory.decodeStream(it)!! }
    private val papan = Hiasan.papan(context, 16f, 28f)
    private val lembar = Hiasan.lembar(context, 10f)
    private val mukaLanjut = Hiasan.tombol(context, Color.rgb(52, 108, 72), Gaya.EMAS, 11f)
    private val mukaUtama = Hiasan.tombol(context, Gaya.UTAMA, Gaya.EMAS, 11f)
    private val mukaPanduan = Hiasan.tombol(context, Gaya.TOMBOL, Gaya.BINGKAI, 11f)
    private val mukaPanduanBaru = Hiasan.tombol(context, Gaya.TOMBOL, Gaya.EMAS, 11f)
    private val mukaAtur = Hiasan.tombol(context, Gaya.TOMBOL, Gaya.BINGKAI, 11f)
    private val bidang = RectF()
    private val tombol = RectF()
    private val tombolLanjut = RectF()
    private val tombolAtur = RectF()
    private val tombolPanduan = RectF()
    private val kotakPapan = RectF()
    private val bulat = Path()
    private val ikonJalur = Path()
    private var ditekan: RectF? = null
    private var tepiAtas: Shader? = null
    private var tepiBawah: Shader? = null
    /** Keterangan permainan yang bisa dilanjutkan; null bila tidak ada. */
    var lanjutan: String? = null
        set(nilai) {
            field = nilai
            susun()
            invalidate()
        }
    private var awal: FloatArray? = null
    private var sudahDiatur = false
    private var atasAman = 0f
    private var bawahAman = 0f
    private var kananAman = 0f
    private var judulPesan = AJAKAN
    private var isiPesan: String? = null

    private val tegak get() = height >= width

    private val cubit = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            ditekan = null
            kamera.perbesar(d.scaleFactor, d.focusX, d.focusY)
            invalidate()
            return true
        }
    })

    private val gerak = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean {
            ditekan = listOf(tombolLanjut, tombol, tombolPanduan, tombolAtur).firstOrNull { it.contains(e.x, e.y) }
            invalidate()
            return true
        }
        override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
            ditekan = null
            if (!cubit.isInProgress && !(e1 != null && kotakPapan.contains(e1.x, e1.y))) {
                kamera.geser(-dx, -dy)
                invalidate()
            }
            return true
        }
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            when {
                lanjutan != null && tombolLanjut.contains(e.x, e.y) -> lanjutkan()
                tombol.contains(e.x, e.y) -> baru()
                tombolPanduan.contains(e.x, e.y) -> panduan()
                tombolAtur.contains(e.x, e.y) -> pengaturan()
                !kotakPapan.contains(e.x, e.y) -> ketukPeta(e.x, e.y)
            }
            return true
        }
    })

    private fun ketukPeta(px: Float, py: Float) {
        fun jarak(k: Kerajaan) = hypot(kamera.keLayarX(k.x) - px, kamera.keLayarY(k.y) - 10 * dp - py)
        val kena = kota.minByOrNull(::jarak)?.takeIf { jarak(it) < 32 * dp }
        val profil = kena?.let { DaftarKerajaan.dari(it.kode) }
        dipilih = kena?.kode
        judulPesan = profil?.nama ?: AJAKAN
        isiPesan = profil?.masa
        invalidate()
    }

    fun simpan() = floatArrayOf(kamera.pusatX, kamera.pusatY, kamera.skala)
    fun pulihkan(data: FloatArray) { awal = data }

    /** Letak papan tombol dan isinya untuk ukuran layar sekarang. */
    private fun susun() {
        if (width == 0 || height == 0) return
        val isi = (if (lanjutan != null) 68 else 0) * dp + 112 * dp
        if (tegak) {
            val tepi = maxOf(16 * dp, (width - 440 * dp) / 2)
            val bawah = height - bawahAman - 18 * dp
            kotakPapan.set(tepi, bawah - isi - 40 * dp, width - tepi, bawah)
        } else {
            val kanan = width - kananAman - 12 * dp
            kotakPapan.set(kanan - minOf(320 * dp, width * 0.44f), atasAman + 12 * dp, kanan, height - bawahAman - 12 * dp)
        }
        val x0 = kotakPapan.left + 20 * dp
        val x1 = kotakPapan.right - 20 * dp
        var y = if (tegak) {
            kotakPapan.top + 20 * dp
        } else {
            // Di bawah judul bila muat; selalu menyisakan jarak ke tepi bawah papan.
            val atas = kotakPapan.top + tinggiKepalaPapan()
            minOf(maxOf(atas, atas + (kotakPapan.bottom - 12 * dp - atas - isi) / 2), kotakPapan.bottom - 12 * dp - isi)
        }
        if (lanjutan != null) {
            tombolLanjut.set(x0, y, x1, y + 58 * dp)
            y += 68 * dp
        } else {
            tombolLanjut.setEmpty()
        }
        tombol.set(x0, y, x1, y + 56 * dp)
        y += 66 * dp
        val tengah = (x0 + x1) / 2
        tombolPanduan.set(x0, y, tengah - 5 * dp, y + 46 * dp)
        tombolAtur.set(tengah + 5 * dp, y, x1, y + 46 * dp)
    }

    private fun medaliDiPapan() = kotakPapan.height() >= 372 * dp
    private fun tinggiKepalaPapan() = (if (medaliDiPapan()) 158 else 92) * dp

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w <= 0 || h <= 0) return
        susun()
        tepiAtas = LinearGradient(0f, 0f, 0f, 240 * dp, Color.argb(215, 8, 6, 4), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        tepiBawah = LinearGradient(0f, h.toFloat(), 0f, h - 320 * dp, Color.argb(190, 8, 6, 4), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        kamera.aturLayar(w.toFloat(), h.toFloat(), 28 * dp)
        // Peta boleh digeser sampai daerah di balik papan tombol ikut terlihat.
        kamera.aturRuang(if (tegak) 0f else w - kotakPapan.left, if (tegak) h - kotakPapan.top else 0f)
        if (!sudahDiatur) {
            val a = awal
            if (a != null) kamera.atur(a[0], a[1], a[2]) else mulaiDiJawa()
            sudahDiatur = true
        }
    }

    /** Pandangan pertama: peta memenuhi layar dengan Majapahit di bagian yang tidak tertutup. */
    private fun mulaiDiJawa() {
        val k = kota.first { it.kode == "majapahit" }
        val s = maxOf(height / (peta.tinggi * Kamera.MIRING), 14 * dp).coerceAtMost(28 * dp)
        val x = if (tegak) width / 2f else kotakPapan.left / 2
        val y = height * 0.56f
        kamera.atur(k.x - (x - width / 2f) / s, k.y - (y - height / 2f) / (s * Kamera.MIRING), s)
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        run {
            atasAman = insets.systemWindowInsetTop.toFloat()
            bawahAman = insets.systemWindowInsetBottom.toFloat()
            kananAman = insets.systemWindowInsetRight.toFloat()
        }
        susun()
        return super.onApplyWindowInsets(insets)
    }

    @Suppress("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        cubit.onTouchEvent(e)
        gerak.onTouchEvent(e)
        if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
            ditekan = null
            invalidate()
        }
        return true
    }

    override fun onDraw(c: Canvas) {
        c.drawColor(LAUT_DALAM)
        val jam = SystemClock.uptimeMillis()
        bidang.set(kamera.keLayarX(0f), kamera.keLayarY(0f), kamera.keLayarX(peta.lebar.toFloat()), kamera.keLayarY(peta.tinggi.toFloat()))
        c.drawBitmap(lukisanPeta, null, bidang, catPeta)
        // Di layar tegak peta bisa berhenti di atas tepi bawah layar: ujungnya dilebur ke warna laut.
        if (bidang.bottom < height) {
            val y = bidang.bottom
            cat.color = Color.BLACK
            cat.shader = LinearGradient(0f, y - 110 * dp, 0f, y - dp, LAUT_DALAM and 0x00ffffff, LAUT_DALAM, Shader.TileMode.CLAMP)
            c.drawRect(0f, y - 110 * dp, width.toFloat(), y, cat)
            cat.shader = null
        }
        hidup.bawah(c, kamera, peta, lukisanPeta, jam)
        for (k in kota) hidup.kota(c, kamera.keLayarX(k.x), kamera.keLayarY(k.y), k.kode, kamera, k.kode == dipilih, jam)
        if (kamera.skala >= 8 * dp) for (k in kota) namaKota(c, k)
        hidup.atas(c, kamera, peta, jam)

        cat.color = Color.BLACK
        cat.shader = tepiAtas
        if (tegak) c.drawRect(0f, 0f, width.toFloat(), 240 * dp, cat)
        cat.shader = tepiBawah
        if (tegak) c.drawRect(0f, height - 320 * dp, width.toFloat(), height.toFloat(), cat)
        cat.shader = null

        gambarPapan(c)
        if (tegak) gambarKepalaTegak(c) else gambarKeterangan(c, 24 * dp, minOf(300 * dp, kotakPapan.left - 36 * dp), dariBawah = height - bawahAman - 18 * dp)

        // Laut, kapal, dan awan terus bergerak selama layar ini tampak.
        postInvalidateDelayed(33L)
    }

    private fun namaKota(c: Canvas, k: Kerajaan) {
        val x = kamera.keLayarX(k.x)
        val y = kamera.keLayarY(k.y)
        if (x < -60 * dp || x > width + 60 * dp || y < -40 * dp || y > height + 40 * dp) return
        val utama = k.kode == dipilih
        tulisan.typeface = null
        tulisan.textSize = 12 * dp
        val setengah = tulisan.measureText(k.nama) / 2 + 8 * dp
        val atas = y + 12 * dp
        cat.color = if (utama) Color.rgb(110, 44, 28) else Color.argb(222, 36, 24, 14)
        c.drawRoundRect(x - setengah, atas, x + setengah, atas + 19 * dp, 5 * dp, 5 * dp, cat)
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = dp
        cat.color = if (utama) Gaya.EMAS else Gaya.BINGKAI
        c.drawRoundRect(x - setengah, atas, x + setengah, atas + 19 * dp, 5 * dp, 5 * dp, cat)
        cat.style = Paint.Style.FILL
        tulisan.color = if (utama) Color.rgb(255, 233, 168) else Color.rgb(244, 234, 212)
        c.drawText(k.nama, x, atas + 13.5f * dp, tulisan)
    }

    private fun tulis(c: Canvas, teks: String, x: Float, y: Float, ukuran: Float, warna: Int, judul: Boolean, lebar: Float, bayang: Boolean = true) {
        tulisan.typeface = if (judul) hurufJudul else null
        tulisan.textSize = ukuran
        val l = tulisan.measureText(teks)
        if (l > lebar) tulisan.textSize = ukuran * lebar / l
        tulisan.color = warna
        if (bayang) tulisan.setShadowLayer(4 * dp, 0f, 1.5f * dp, Color.argb(220, 0, 0, 0)) else tulisan.clearShadowLayer()
        c.drawText(teks, x, y, tulisan)
        tulisan.clearShadowLayer()
    }

    private fun medali(c: Canvas, x: Float, y: Float, jari: Float) {
        bulat.rewind()
        bulat.addCircle(x, y, jari, Path.Direction.CW)
        c.save()
        c.clipPath(bulat)
        bidang.set(x - jari * 1.08f, y - jari * 1.08f, x + jari * 1.08f, y + jari * 1.08f)
        c.drawBitmap(lambang, null, bidang, catPeta)
        c.restore()
        cat.style = Paint.Style.STROKE
        cat.color = Gaya.EMAS
        cat.strokeWidth = 3 * dp
        c.drawCircle(x, y, jari, cat)
        cat.strokeWidth = dp
        cat.color = Color.argb(130, 233, 196, 106)
        c.drawCircle(x, y, jari + 4 * dp, cat)
        cat.style = Paint.Style.FILL
        for (i in 0 until 4) {
            val a = i * Math.PI / 2
            Hiasan.ketupat(c, cat, x + cos(a).toFloat() * (jari + 4 * dp), y + sin(a).toFloat() * (jari + 4 * dp), 3.5f * dp, Gaya.EMAS)
        }
    }

    /** "Age of Nusantara" dua baris dengan garis hias; [y] = garis dasar baris pertama. */
    private fun judulGame(c: Canvas, x: Float, y: Float, besar: Float, lebar: Float) {
        val warna = Color.rgb(251, 226, 160)
        tulis(c, "AGE OF", x, y, besar * 0.5f, warna, true, lebar)
        tulis(c, "NUSANTARA", x, y + besar * 1.02f, besar, warna, true, lebar)
        Hiasan.garisHias(c, cat, x - lebar * 0.4f, x + lebar * 0.4f, y + besar * 1.45f, dp, Gaya.EMAS)
    }

    private fun gambarKepalaTegak(c: Canvas) {
        // Diperkecil di layar pendek supaya petanya tetap kelihatan.
        val s = (height / (860 * dp)).coerceIn(0.7f, 1f)
        val x = width / 2f
        val atas = atasAman + 12 * dp
        medali(c, x, atas + 40 * dp * s, 34 * dp * s)
        judulGame(c, x, atas + 108 * dp * s, 36 * dp * s, minOf(width - 40 * dp, 360 * dp))
        val lebar = minOf(width - 80 * dp, 320 * dp)
        gambarKeterangan(c, x - lebar / 2, lebar, dariAtas = atas + 174 * dp * s)
    }

    private fun gambarKeterangan(c: Canvas, kiri: Float, lebar: Float, dariAtas: Float? = null, dariBawah: Float = 0f) {
        val tinggi = (if (isiPesan == null) 36 else 54) * dp
        val atas = dariAtas ?: (dariBawah - tinggi)
        lembar.setBounds(kiri.toInt(), atas.toInt(), (kiri + lebar).toInt(), (atas + tinggi).toInt())
        lembar.draw(c)
        val x = kiri + lebar / 2
        val isi = isiPesan
        if (isi == null) {
            tulis(c, judulPesan, x, atas + 23 * dp, 13 * dp, Gaya.TINTA, false, lebar - 20 * dp, false)
        } else {
            tulis(c, judulPesan, x, atas + 24 * dp, 17 * dp, Gaya.TINTA, true, lebar - 20 * dp, false)
            tulis(c, isi, x, atas + 43 * dp, 12 * dp, Gaya.TINTA_REDUP, false, lebar - 20 * dp, false)
        }
    }

    private fun muka(c: Canvas, gambar: Drawable, r: RectF) {
        gambar.state = if (ditekan === r) intArrayOf(android.R.attr.state_pressed) else intArrayOf()
        gambar.setBounds(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
        gambar.current.bounds = gambar.bounds
        gambar.draw(c)
    }

    private fun gambarPapan(c: Canvas) {
        papan.setBounds(kotakPapan.left.toInt(), kotakPapan.top.toInt(), kotakPapan.right.toInt(), kotakPapan.bottom.toInt())
        papan.draw(c)
        if (!tegak) {
            val x = kotakPapan.centerX()
            var y = kotakPapan.top
            if (medaliDiPapan()) {
                medali(c, x, y + 46 * dp, 28 * dp)
                y += 66 * dp
            }
            judulGame(c, x, y + 30 * dp, 30 * dp, kotakPapan.width() - 40 * dp)
        }
        val krem = Color.rgb(255, 242, 204)
        val lanjut = lanjutan
        if (lanjut != null) {
            muka(c, mukaLanjut, tombolLanjut)
            ikon(c, Ikon.MAIN_LAGI, tombolLanjut.left + 26 * dp, tombolLanjut.centerY())
            val x = tombolLanjut.centerX() + 14 * dp
            val lebar = tombolLanjut.width() - 60 * dp
            tulisan.isFakeBoldText = true
            tulis(c, "Lanjutkan permainan", x, tombolLanjut.top + 27 * dp, 17 * dp, Color.WHITE, false, lebar)
            tulisan.isFakeBoldText = false
            tulis(c, lanjut, x, tombolLanjut.top + 46 * dp, 11.5f * dp, Color.rgb(214, 236, 217), false, lebar)
        }
        muka(c, mukaUtama, tombol)
        ikon(c, Ikon.KERIS, tombol.left + 26 * dp, tombol.centerY())
        tulis(
            c, if (lanjut == null) "MAIN" else "PERMAINAN BARU", tombol.centerX() + 14 * dp, tombol.centerY() + 7 * dp,
            (if (lanjut == null) 23 else 18) * dp, krem, true, tombol.width() - 66 * dp,
        )
        // Panduan ditonjolkan selama belum pernah bermain.
        muka(c, if (lanjut == null) mukaPanduanBaru else mukaPanduan, tombolPanduan)
        muka(c, mukaAtur, tombolAtur)
        for ((r, teks, gambar) in listOf(Triple(tombolPanduan, "Cara bermain", Ikon.BUKU), Triple(tombolAtur, "Pengaturan", Ikon.RODA))) {
            ikon(c, gambar, r.left + 19 * dp, r.centerY())
            tulis(c, teks, r.centerX() + 12 * dp, r.centerY() + 5 * dp, 13.5f * dp, krem, false, r.width() - 40 * dp)
        }
    }

    private enum class Ikon { MAIN_LAGI, KERIS, BUKU, RODA }

    private fun ikon(c: Canvas, jenis: Ikon, x: Float, y: Float) {
        c.save()
        c.translate(x, y)
        c.scale(dp, dp)
        cat.color = Gaya.EMAS
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = 1.8f
        cat.strokeCap = Paint.Cap.ROUND
        cat.strokeJoin = Paint.Join.ROUND
        val p = ikonJalur
        p.rewind()
        fun garis(x0: Float, y0: Float, x1: Float, y1: Float) {
            p.moveTo(x0, y0)
            p.lineTo(x1, y1)
        }
        when (jenis) {
            Ikon.MAIN_LAGI -> {
                cat.style = Paint.Style.FILL
                p.moveTo(-6f, -8f)
                p.lineTo(8f, 0f)
                p.lineTo(-6f, 8f)
                p.close()
            }
            Ikon.KERIS -> {
                // Dua bilah bersilang.
                garis(-8f, -8f, 6f, 6f)
                garis(8f, -8f, -6f, 6f)
                garis(3f, 9f, 9f, 3f)
                garis(-3f, 9f, -9f, 3f)
                garis(6f, 6f, 8.5f, 8.5f)
                garis(-6f, 6f, -8.5f, 8.5f)
            }
            Ikon.BUKU -> {
                p.moveTo(0f, -6f)
                p.cubicTo(-3f, -8.5f, -7f, -8.5f, -10f, -7f)
                p.lineTo(-10f, 7f)
                p.cubicTo(-7f, 5.5f, -3f, 5.5f, 0f, 8f)
                p.cubicTo(3f, 5.5f, 7f, 5.5f, 10f, 7f)
                p.lineTo(10f, -7f)
                p.cubicTo(7f, -8.5f, 3f, -8.5f, 0f, -6f)
                p.lineTo(0f, 8f)
            }
            Ikon.RODA -> {
                p.addCircle(0f, 0f, 3f, Path.Direction.CW)
                p.addCircle(0f, 0f, 6.5f, Path.Direction.CW)
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4
                    val kx = cos(a).toFloat()
                    val ky = sin(a).toFloat()
                    garis(kx * 6.5f, ky * 6.5f, kx * 9.5f, ky * 9.5f)
                }
            }
        }
        c.drawPath(p, cat)
        cat.style = Paint.Style.FILL
        c.restore()
    }

    private companion object {
        /** Warna laut di tepi selatan lukisan peta. */
        val LAUT_DALAM = Color.rgb(19, 57, 90)
        const val AJAKAN = "Ketuk kerajaan di peta untuk mengenalnya"
    }
}
