package id.aon.game

import android.content.Context
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.StateListDrawable

/**
 * Hiasan bersama seluruh antarmuka, buatan sendiri: papan kayu berbingkai emas dengan ukiran sulur di
 * sudutnya, lembar lontar, tombol timbul, motif kawung dan tumpal, gunungan, dan huruf judul.
 * Tekstur kayu dan lontar dibuat oleh tools/buat_antarmuka.py.
 */
object Hiasan {
    private var hurufJudul: Typeface? = null
    private var kayuBitmap: Bitmap? = null
    private var lontarBitmap: Bitmap? = null

    /** Huruf judul bergaya pahatan prasasti (Cinzel, lisensi OFL). */
    fun huruf(konteks: Context): Typeface = hurufJudul
        ?: Typeface.createFromAsset(konteks.assets, "huruf/Cinzel-Bold.ttf").also { hurufJudul = it }

    private fun muat(aset: AssetManager, nama: String) =
        aset.open("antarmuka/$nama.webp").use { BitmapFactory.decodeStream(it)!! }

    private val ikonSimpanan = HashMap<String, Bitmap>()

    /** Ikon tampilan saat bermain, buatan tools/buat_ikon.py. */
    fun ikon(konteks: Context, nama: String): Bitmap =
        ikonSimpanan.getOrPut(nama) { muat(konteks.assets, "ikon_$nama") }

    private fun ubin(b: Bitmap, dp: Float) = BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT).apply {
        // Satu ubin 384 piksel tampil selebar 192 dp.
        setLocalMatrix(Matrix().apply { setScale(dp / 2f, dp / 2f) })
    }

    fun kayu(konteks: Context): Shader =
        ubin(kayuBitmap ?: muat(konteks.assets, "kayu").also { kayuBitmap = it }, konteks.resources.displayMetrics.density)

    fun lontar(konteks: Context): Shader =
        ubin(lontarBitmap ?: muat(konteks.assets, "lontar").also { lontarBitmap = it }, konteks.resources.displayMetrics.density)

    private val EMAS_TERANG = Color.rgb(250, 224, 150)
    private val EMAS_GELAP = Color.rgb(150, 110, 48)

    private fun emas(tinggi: Float) = LinearGradient(
        0f, 0f, 0f, tinggi.coerceAtLeast(1f), intArrayOf(EMAS_TERANG, Gaya.EMAS, EMAS_GELAP, Gaya.EMAS),
        floatArrayOf(0f, 0.3f, 0.75f, 1f), Shader.TileMode.CLAMP,
    )

    // ---------- ukiran ----------

    /** Ukiran sulur untuk sudut kiri atas, dalam kotak 1 x 1: siku, dua gelung, dan sehelai daun. */
    private val gelung = Path().apply {
        moveTo(0.09f, 0.98f)
        lineTo(0.09f, 0.09f)
        lineTo(0.98f, 0.09f)
        // Gelung di ujung atas, lalu cerminnya di ujung kiri.
        cubicTo(0.80f, 0.40f, 0.54f, 0.36f, 0.56f, 0.23f)
        cubicTo(0.58f, 0.13f, 0.74f, 0.14f, 0.72f, 0.24f)
        moveTo(0.09f, 0.98f)
        cubicTo(0.40f, 0.80f, 0.36f, 0.54f, 0.23f, 0.56f)
        cubicTo(0.13f, 0.58f, 0.14f, 0.74f, 0.24f, 0.72f)
    }
    private val daun = Path().apply {
        moveTo(0.20f, 0.20f)
        quadTo(0.45f, 0.19f, 0.50f, 0.50f)
        quadTo(0.19f, 0.45f, 0.20f, 0.20f)
        close()
    }

    /** Ukiran di keempat sudut [r], bersisi [s]. */
    fun sudutUkir(c: Canvas, cat: Paint, r: RectF, s: Float) {
        for (i in 0..3) {
            c.save()
            c.translate(if (i % 2 == 0) r.left else r.right, if (i < 2) r.top else r.bottom)
            c.scale(if (i % 2 == 0) s else -s, if (i < 2) s else -s)
            cat.shader = null
            cat.style = Paint.Style.STROKE
            cat.strokeCap = Paint.Cap.ROUND
            cat.strokeJoin = Paint.Join.ROUND
            // Bayangan dulu, lalu emasnya.
            cat.strokeWidth = 0.13f
            cat.color = Color.argb(150, 0, 0, 0)
            c.drawPath(gelung, cat)
            cat.strokeWidth = 0.075f
            cat.color = Gaya.EMAS
            c.drawPath(gelung, cat)
            cat.style = Paint.Style.FILL
            c.drawPath(daun, cat)
            cat.color = EMAS_TERANG
            c.drawCircle(0.09f, 0.09f, 0.085f, cat)
            c.restore()
        }
    }

    /** Belah ketupat kecil, penanda dan hiasan garis pemisah. */
    fun ketupat(c: Canvas, cat: Paint, x: Float, y: Float, jari: Float, warna: Int) {
        cat.shader = null
        cat.style = Paint.Style.FILL
        cat.color = warna
        c.save()
        c.rotate(45f, x, y)
        c.drawRect(x - jari * 0.7f, y - jari * 0.7f, x + jari * 0.7f, y + jari * 0.7f, cat)
        c.restore()
    }

    /** Garis pemisah dari [kiri] ke [kanan] yang menebal ke tengah, dengan tiga belah ketupat. */
    fun garisHias(c: Canvas, cat: Paint, kiri: Float, kanan: Float, y: Float, dp: Float, warna: Int) {
        val tengah = (kiri + kanan) / 2
        cat.style = Paint.Style.FILL
        cat.color = Color.BLACK
        for (sisi in intArrayOf(-1, 1)) {
            val ujung = if (sisi < 0) kiri else kanan
            cat.shader = LinearGradient(ujung, y, tengah, y, warna and 0x00ffffff, warna, Shader.TileMode.CLAMP)
            c.drawRect(minOf(ujung, tengah + sisi * 12 * dp), y - dp * 0.75f, maxOf(ujung, tengah + sisi * 12 * dp), y + dp * 0.75f, cat)
        }
        cat.shader = null
        ketupat(c, cat, tengah, y, 5 * dp, warna)
        ketupat(c, cat, tengah - 9 * dp, y, 2.5f * dp, warna)
        ketupat(c, cat, tengah + 9 * dp, y, 2.5f * dp, warna)
    }

    /** Deret tumpal (segitiga kain batik) yang menggantung dari garis [atas]. */
    fun tumpal(c: Canvas, cat: Paint, kiri: Float, kanan: Float, atas: Float, lebar: Float, tinggi: Float) {
        val n = ((kanan - kiri) / lebar).toInt().coerceAtLeast(1)
        val l = (kanan - kiri) / n
        val jalur = Path()
        cat.shader = null
        cat.style = Paint.Style.FILL
        for (i in 0 until n) {
            val x = kiri + i * l
            jalur.rewind()
            jalur.moveTo(x, atas)
            jalur.lineTo(x + l, atas)
            jalur.lineTo(x + l / 2, atas + tinggi)
            jalur.close()
            cat.color = Gaya.BINGKAI
            c.drawPath(jalur, cat)
            jalur.rewind()
            jalur.moveTo(x + l * 0.28f, atas)
            jalur.lineTo(x + l * 0.72f, atas)
            jalur.lineTo(x + l / 2, atas + tinggi * 0.55f)
            jalur.close()
            cat.color = Gaya.UTAMA
            c.drawPath(jalur, cat)
        }
    }

    /** Motif kawung samar sebagai ubin: empat kelopak lonjong mengelilingi satu titik. */
    fun kawung(dp: Float, warna: Int): Shader {
        val s = (34 * dp).toInt().coerceAtLeast(8)
        val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val cat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp
            color = warna
        }
        val t = s / 2f
        for (sudut in intArrayOf(45, 135, 225, 315)) {
            c.save()
            c.rotate(sudut.toFloat(), t, t)
            c.drawOval(t + s * 0.08f, t - s * 0.15f, t + s * 0.66f, t + s * 0.15f, cat)
            c.restore()
        }
        cat.style = Paint.Style.FILL
        c.drawCircle(t, t, 1.6f * dp, cat)
        for ((x, y) in listOf(0f to 0f, s.toFloat() to 0f, 0f to s.toFloat(), s.toFloat() to s.toFloat())) c.drawCircle(x, y, 1.6f * dp, cat)
        return BitmapShader(b, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    // ---------- bidang ----------

    /**
     * Papan kayu. [ukir] = sisi ukiran sudut dalam dp (0 = tanpa), [sudut] dalam dp,
     * [bingkai] = warna garis luarnya.
     */
    fun papan(konteks: Context, sudut: Float = 14f, ukir: Float = 30f, bingkai: Int? = null): Drawable {
        val dp = konteks.resources.displayMetrics.density
        val kayu = kayu(konteks)
        return object : Gambaran() {
            override fun gambar(c: Canvas, r: RectF) {
                val s = sudut * dp
                cat.style = Paint.Style.FILL
                cat.shader = kayu
                c.drawRoundRect(r, s, s, cat)
                // Tepi papan sedikit lebih gelap supaya berkesan tebal.
                cat.shader = RadialGradient(
                    r.centerX(), r.centerY(), maxOf(r.width(), r.height()) * 0.75f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(120, 0, 0, 0)), floatArrayOf(0.45f, 1f), Shader.TileMode.CLAMP,
                )
                c.drawRoundRect(r, s, s, cat)
                cat.style = Paint.Style.STROKE
                if (bingkai == null) {
                    r.inset(1.25f * dp, 1.25f * dp)
                    cat.shader = emas(r.height())
                    cat.strokeWidth = 2.5f * dp
                    c.drawRoundRect(r, s, s, cat)
                    r.inset(4 * dp, 4 * dp)
                    cat.shader = null
                    cat.color = Color.argb(120, 233, 196, 106)
                    cat.strokeWidth = dp
                    c.drawRoundRect(r, maxOf(0f, s - 4 * dp), maxOf(0f, s - 4 * dp), cat)
                } else {
                    r.inset(dp * 0.75f, dp * 0.75f)
                    cat.shader = null
                    cat.color = bingkai
                    cat.strokeWidth = 1.5f * dp
                    c.drawRoundRect(r, s, s, cat)
                }
                if (ukir > 0f) {
                    r.set(bounds)
                    r.inset(2.5f * dp, 2.5f * dp)
                    sudutUkir(c, cat, r, ukir * dp)
                }
            }
        }
    }

    /** Lembar lontar: terang di tengah, menua di tepinya. */
    fun lembar(konteks: Context, sudut: Float = 10f): Drawable {
        val dp = konteks.resources.displayMetrics.density
        val lontar = lontar(konteks)
        return object : Gambaran() {
            override fun gambar(c: Canvas, r: RectF) {
                val s = sudut * dp
                cat.style = Paint.Style.FILL
                cat.shader = lontar
                c.drawRoundRect(r, s, s, cat)
                cat.shader = RadialGradient(
                    r.centerX(), r.centerY(), maxOf(r.width(), r.height()) * 0.72f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(95, 122, 82, 34)), floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP,
                )
                c.drawRoundRect(r, s, s, cat)
                cat.shader = null
                cat.style = Paint.Style.STROKE
                cat.color = Gaya.BINGKAI
                cat.strokeWidth = 2 * dp
                r.inset(dp, dp)
                c.drawRoundRect(r, s, s, cat)
                cat.color = Color.argb(90, 122, 82, 34)
                cat.strokeWidth = dp
                r.inset(4 * dp, 4 * dp)
                c.drawRoundRect(r, maxOf(0f, s - 4 * dp), maxOf(0f, s - 4 * dp), cat)
            }
        }
    }

    /** Muka tombol timbul; [dasar] = warnanya. */
    private fun muka(dp: Float, dasar: Int, bingkai: Int, ditekan: Boolean, sudut: Float) = object : Gambaran() {
        override fun gambar(c: Canvas, r: RectF) {
            val s = sudut * dp
            r.inset(dp * 0.75f, dp * 0.75f)
            cat.style = Paint.Style.FILL
            cat.shader = LinearGradient(
                0f, r.top, 0f, r.bottom,
                if (ditekan) campur(dasar, Color.BLACK, 0.3f) else campur(dasar, Color.WHITE, 0.14f),
                if (ditekan) campur(dasar, Color.BLACK, 0.12f) else campur(dasar, Color.BLACK, 0.24f),
                Shader.TileMode.CLAMP,
            )
            c.drawRoundRect(r, s, s, cat)
            cat.shader = null
            cat.style = Paint.Style.STROKE
            cat.color = bingkai
            cat.strokeWidth = 1.5f * dp
            c.drawRoundRect(r, s, s, cat)
            if (!ditekan) {
                // Kilap tipis di bibir atas.
                cat.color = Color.argb(55, 255, 240, 205)
                cat.strokeWidth = dp
                c.drawLine(r.left + s, r.top + 2 * dp, r.right - s, r.top + 2 * dp, cat)
            }
        }
    }

    /** Tombol dengan tanggapan saat ditekan. */
    fun tombol(konteks: Context, dasar: Int, bingkai: Int = Gaya.BINGKAI, sudut: Float = 10f): Drawable {
        val dp = konteks.resources.displayMetrics.density
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), muka(dp, dasar, Gaya.EMAS, true, sudut))
            addState(intArrayOf(), muka(dp, dasar, bingkai, false, sudut))
        }
    }

    /** Bingkai bulat emas untuk gambar bangunan atau orang. */
    fun medali(konteks: Context, terang: Boolean = false): Drawable {
        val dp = konteks.resources.displayMetrics.density
        return object : Gambaran() {
            override fun gambar(c: Canvas, r: RectF) {
                val jari = minOf(r.width(), r.height()) / 2 - 1.5f * dp
                cat.style = Paint.Style.FILL
                cat.shader = RadialGradient(
                    r.centerX(), r.centerY() - jari * 0.3f, jari * 1.5f,
                    if (terang) Color.rgb(250, 238, 204) else Color.rgb(112, 84, 52),
                    if (terang) Color.rgb(202, 172, 118) else Color.rgb(34, 23, 14), Shader.TileMode.CLAMP,
                )
                c.drawCircle(r.centerX(), r.centerY(), jari, cat)
                cat.style = Paint.Style.STROKE
                cat.shader = emas(r.height())
                cat.strokeWidth = 2.5f * dp
                c.drawCircle(r.centerX(), r.centerY(), jari, cat)
                cat.shader = null
            }
        }
    }

    /** Gunungan (kayon) wayang: lambang pembuka di judul. */
    fun gunungan(konteks: Context): Drawable {
        val luar = Path().apply {
            moveTo(0.5f, 0f)
            cubicTo(0.62f, 0.20f, 0.97f, 0.36f, 0.94f, 0.64f)
            cubicTo(0.92f, 0.82f, 0.74f, 0.84f, 0.61f, 0.83f)
            lineTo(0.57f, 0.93f)
            lineTo(0.70f, 1f)
            lineTo(0.30f, 1f)
            lineTo(0.43f, 0.93f)
            lineTo(0.39f, 0.83f)
            cubicTo(0.26f, 0.84f, 0.08f, 0.82f, 0.06f, 0.64f)
            cubicTo(0.03f, 0.36f, 0.38f, 0.20f, 0.5f, 0f)
            close()
        }
        val pohon = Path().apply {
            moveTo(0.5f, 0.80f)
            lineTo(0.5f, 0.20f)
            for ((y, l) in listOf(0.70f to 0.30f, 0.54f to 0.24f, 0.39f to 0.15f)) {
                for (s in intArrayOf(-1, 1)) {
                    moveTo(0.5f, y)
                    quadTo(0.5f + s * l * 0.9f, y + 0.02f, 0.5f + s * l, y - 0.12f)
                }
            }
        }
        return object : Gambaran() {
            override fun gambar(c: Canvas, r: RectF) {
                c.save()
                c.translate(r.left, r.top)
                c.scale(r.width(), r.height())
                cat.style = Paint.Style.FILL
                cat.shader = emas(1f)
                c.drawPath(luar, cat)
                cat.shader = null
                cat.style = Paint.Style.STROKE
                cat.strokeCap = Paint.Cap.ROUND
                cat.strokeWidth = 0.055f
                cat.color = Color.rgb(92, 40, 22)
                c.drawPath(pohon, cat)
                c.restore()
            }
        }
    }

    fun campur(a: Int, b: Int, n: Float) = Color.argb(
        Color.alpha(a),
        (Color.red(a) + (Color.red(b) - Color.red(a)) * n).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * n).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * n).toInt(),
    )

    /** Drawable yang digambar sendiri; [gambar] menerima salinan batasnya. */
    abstract class Gambaran : Drawable() {
        protected val cat = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        private val kotak = RectF()

        abstract fun gambar(c: Canvas, r: RectF)

        private var alfa = 255

        override fun draw(c: Canvas) {
            // Alpha warna dari gambaran sebelumnya ikut memudarkan isian bertekstur; kembalikan dulu.
            cat.color = Color.BLACK
            cat.alpha = alfa
            cat.shader = null
            cat.style = Paint.Style.FILL
            kotak.set(bounds)
            gambar(c, kotak)
        }

        override fun setAlpha(alpha: Int) { alfa = alpha }
        override fun setColorFilter(filter: ColorFilter?) { cat.colorFilter = filter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}
