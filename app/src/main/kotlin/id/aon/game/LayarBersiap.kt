package id.aon.game

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowInsets
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import id.aon.inti.Contoh
import id.aon.inti.DaftarKerajaan
import id.aon.inti.JenisUnit
import id.aon.inti.Nusantara

/**
 * Kerangka semua layar sebelum bermain, sendiri maupun bersama: kepala dengan tombol kembali, isi yang
 * digulir (satu kolom saat tegak, dua kolom saat mendatar), dan kaki yang selalu tampak.
 */
abstract class LayarBersiap(protected val layar: Activity) : LinearLayout(layar) {
    protected val alat = Perabot(layar)
    protected fun px(n: Int) = alat.px(n)
    protected val kaki = wadah()
    private var gulir = emptyList<ScrollView>()

    init {
        orientation = VERTICAL
        setBackgroundColor(Gaya.DASAR)
    }

    /** Isi kolom kiri dan kanan saat mendatar. */
    protected abstract fun duaKolom(): Pair<List<View>, List<View>>
    /** Isi dari atas ke bawah saat tegak; [Pair.first] tidak ikut digulir. */
    protected abstract fun satuKolom(): Pair<List<View>, List<View>>
    protected abstract fun kepala(): View

    protected fun wadah() = LinearLayout(layar).apply { orientation = VERTICAL }

    /** Tombol di kiri dan judul di tengah, dengan keterangan kecil bila ada. */
    protected fun kepala(tombol: String, judul: String, bawah: String, tekan: () -> Unit) = LinearLayout(layar).apply {
        gravity = Gravity.CENTER_VERTICAL
        isBaselineAligned = false
        setPadding(px(12), px(6), px(12), px(4))
        alat.tombol(tombol, wadah = this) { tekan() }.layoutParams = LayoutParams(px(96), WRAP_CONTENT)
        val tengah = wadah()
        tengah.addView(alat.teks(judul, 18f, Gaya.EMAS).apply {
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        if (bawah.isNotEmpty()) tengah.addView(alat.teks(bawah, 12f, Gaya.REDUP).apply { gravity = Gravity.CENTER }, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(tengah, LayoutParams(0, WRAP_CONTENT, 1f))
        addView(View(layar), LayoutParams(px(96), 1))
    }

    /** Pilihan "Main sendiri" atau "Main bersama", sama di kedua layarnya. */
    protected fun deretMode(bersama: Boolean, pindah: () -> Unit) = wadah().also { w ->
        val kini = if (bersama) 1 else 0
        alat.deret(w, listOf("Main sendiri", "Main bersama"), nyala = kini, ukuran = 14f) { if (it != kini) pindah() }
        w.setPadding(0, 0, 0, px(6))
    }

    /** Letakkan semua bagian menurut arah layar. */
    protected fun tata(k: Configuration = resources.configuration) {
        removeAllViews()
        for (g in gulir) (g.getChildAt(0) as ViewGroup).removeAllViews()
        (kaki.parent as? ViewGroup)?.removeView(kaki)
        fun lepas(v: View) = v.also { (it.parent as? ViewGroup)?.removeView(it) }
        addView(lepas(kepala()), LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        fun kolom(isi: List<View>) = ScrollView(layar).apply {
            isFillViewport = true
            addView(wadah().apply {
                setPadding(px(12), 0, px(12), px(12))
                for (v in isi) addView(lepas(v), LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            })
        }
        if (k.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            val (kiri, kanan) = duaKolom()
            gulir = listOf(kolom(kiri), kolom(kanan))
            val dua = LinearLayout(layar)
            for (g in gulir) dua.addView(g, LayoutParams(0, MATCH_PARENT, 1f))
            addView(dua, LayoutParams(MATCH_PARENT, 0, 1f))
        } else {
            val (tetap, isi) = satuKolom()
            for (v in tetap) addView(lepas(v), LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { marginStart = px(12); marginEnd = px(12) })
            gulir = listOf(kolom(isi))
            addView(gulir[0], LayoutParams(MATCH_PARENT, 0, 1f))
        }
        kaki.setPadding(px(12), 0, px(12), px(10))
        addView(kaki, LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }

    protected val mendatar get() = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
        return super.onApplyWindowInsets(insets)
    }

    override fun onConfigurationChanged(baru: Configuration) {
        super.onConfigurationChanged(baru)
        tata(baru)
    }

    // ---- Kerajaan ----

    /** Kotak berisi gambar bangunan pusat, sejarah, dan kelebihan [kode]; tombolnya ditambahkan pemanggil. */
    protected fun kartuKerajaan(kode: String): LinearLayout {
        val p = DaftarKerajaan.dari(kode)!!
        val kotak = kotak()
        val atas = LinearLayout(layar).apply { gravity = Gravity.CENTER_VERTICAL }
        atas.addView(gambarPusat(kode), LayoutParams(px(84), px(84)).apply { marginEnd = px(12) })
        val judul = wadah()
        judul.addView(alat.teks(p.nama, 18f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
        judul.addView(alat.teks("${p.pulau} · ${p.masa}", 12f, Gaya.REDUP))
        for (k in p.kelebihan.teks) judul.addView(alat.teks("★ $k", 13f).apply { setPadding(0, px(3), 0, 0) })
        atas.addView(judul, LayoutParams(0, WRAP_CONTENT, 1f))
        kotak.addView(atas)
        JenisUnit.khas(kode)?.let { kotak.addView(satuanKhas(kode, it)) }
        kotak.addView(alat.teks("${p.sejarah} Bangunan pusatnya: ${p.pusat}.", 12.5f).apply {
            setPadding(0, px(8), 0, 0)
            setLineSpacing(0f, 1.1f)
        })
        return kotak
    }

    /** Gambar, nama, dan kemampuan satuan khas kerajaan [kode]. */
    private fun satuanKhas(kode: String, j: JenisUnit) = LinearLayout(layar).apply {
        gravity = Gravity.CENTER_VERTICAL
        background = alat.latar(BARIS_KHAS, 10)
        setPadding(px(8), px(6), px(10), px(6))
        addView(ImageView(layar).apply {
            setImageBitmap(KHAS.getOrPut(kode) { Cuplikan(layar.assets, kode).ambil(Contoh.Orang(j)) })
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LayoutParams(px(60), px(60)).apply { marginEnd = px(10) })
        val tulisan = wadah()
        tulisan.addView(alat.teks("Satuan khas: ${j.nama}", 13.5f, Gaya.EMAS).apply { typeface = Typeface.DEFAULT_BOLD })
        tulisan.addView(alat.teks("${j.khas!!.asal} Kemampuannya: ${j.khas!!.teks}.", 12.5f).apply { setLineSpacing(0f, 1.08f) })
        addView(tulisan, LayoutParams(0, WRAP_CONTENT, 1f))
        layoutParams = LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(8) }
    }

    protected fun gambarPusat(kode: String) = ImageView(layar).apply {
        setImageBitmap(PUSAT.getOrPut(kode) { Cuplikan(layar.assets, kode).pusat() })
        scaleType = ImageView.ScaleType.FIT_CENTER
    }

    protected fun kotak() = wadah().apply {
        background = alat.latar(KOTAK, 12)
        setPadding(px(12), px(10), px(12), px(12))
        layoutParams = LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply { topMargin = px(8) }
    }

    /** Titik berwarna kerajaannya, sama dengan di peta. */
    protected fun titik(kode: String) = View(layar).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(RupaKerajaan.dari(kode).warna)
            setStroke(px(1), Color.BLACK)
        }
        layoutParams = LayoutParams(px(16), px(16)).apply { marginEnd = px(10) }
    }

    /** Peta seluruh Nusantara yang bisa diketuk untuk melihat sebuah kerajaan. */
    protected class PetaPilih(konteks: Context, private val ketuk: (String) -> Unit) : View(konteks) {
        private val dp = resources.displayMetrics.density
        private val lukisan = PetaNusantara(dp, Lukis(dp))
        private var titik = emptyList<PetaNusantara.Titik>()
        private var dilihat = -1

        init {
            LapisTanah.diLatar {
                PetaNusantara.lukisan
                postInvalidate()
            }
        }

        fun tampilkan(dilihat: String, peran: (String) -> PetaNusantara.Peran) {
            titik = Nusantara.KERAJAAN.map { k -> PetaNusantara.Titik(k.x, k.y, k.nama, RupaKerajaan.dari(k.kode).warna, peran(k.kode)) }
            this.dilihat = Nusantara.KERAJAAN.indexOfFirst { it.kode == dilihat }
            invalidate()
        }

        override fun onMeasure(lebar: Int, tinggi: Int) {
            val l = MeasureSpec.getSize(lebar)
            setMeasuredDimension(l, l * Nusantara.TINGGI / Nusantara.LEBAR + (8 * dp).toInt())
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = lukisan.atur(0f, 0f, w.toFloat(), h.toFloat())

        override fun onDraw(c: Canvas) = lukisan.gambar(c, if (PetaNusantara.siap) PetaNusantara.lukisan else null, titik, dilihat)

        override fun onTouchEvent(e: MotionEvent): Boolean {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                val i = lukisan.kena(titik, e.x, e.y)
                if (i >= 0) ketuk(Nusantara.KERAJAAN[i].kode)
                performClick()
            }
            return true
        }

        override fun performClick() = super.performClick()
    }

    private companion object {
        val KOTAK = Color.rgb(50, 37, 26)
        /** Gambar bangunan pusat yang sudah pernah dilihat, dipakai semua layar. */
        val PUSAT = HashMap<String, Bitmap?>()
        val KHAS = HashMap<String, Bitmap?>()
        val BARIS_KHAS = Color.rgb(68, 50, 34)
    }
}
