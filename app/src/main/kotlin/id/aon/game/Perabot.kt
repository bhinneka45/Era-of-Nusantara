package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

/** Tulisan dan tombol bergaya game, dipakai semua dialog dan layar persiapan. */
open class Perabot(private val konteks: Context) {
    protected val dp = konteks.resources.displayMetrics.density
    fun px(n: Int) = (n * dp).toInt()

    fun latar(warna: Int, sudut: Int, bingkai: Int = Gaya.BINGKAI) = GradientDrawable().apply {
        setColor(warna)
        cornerRadius = sudut * dp
        setStroke(px(1).coerceAtLeast(1), bingkai)
    }

    fun teks(tulisan: String, ukuran: Float = 13f, warna: Int = Gaya.TEKS) = TextView(konteks).apply {
        text = tulisan
        textSize = ukuran
        setTextColor(warna)
    }

    /** Judul bagian, mis. "Audio". */
    fun bagian(judul: String, wadah: LinearLayout) {
        wadah.addView(teks(judul.uppercase(), 12f, Gaya.EMAS).apply {
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, px(12), 0, px(4))
        })
    }

    fun tombol(tulisan: String, utama: Boolean = false, wadah: LinearLayout, aksi: () -> Unit): Button {
        val t = Button(konteks).apply {
            text = tulisan
            isAllCaps = false
            textSize = 14f
            setTextColor(Gaya.TEKS)
            background = Hiasan.tombol(konteks, if (utama) Gaya.UTAMA else Gaya.TOMBOL, if (utama) Gaya.EMAS else Gaya.BINGKAI)
            setShadowLayer(2 * dp, 0f, dp, Color.argb(160, 0, 0, 0))
            stateListAnimator = null
            minHeight = px(42)
            minimumHeight = px(42)
            setOnClickListener { aksi() }
        }
        wadah.addView(
            t,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = px(7) },
        )
        return t
    }

    /** Garis pemisah berhias belah ketupat. */
    fun pemisah(warna: Int = Gaya.EMAS): View = object : View(konteks) {
        private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(c: Canvas) = Hiasan.garisHias(c, cat, 0f, width.toFloat(), height / 2f, dp, warna)
    }

    /** Beberapa tombol selebar sama dalam satu deret; [nyala] = nomor yang ditonjolkan, -1 = tidak ada. */
    fun deret(wadah: LinearLayout, tulisan: List<String>, nyala: Int = -1, ukuran: Float = 13f, aksi: (Int) -> Unit): LinearLayout {
        val baris = LinearLayout(konteks).apply { orientation = LinearLayout.HORIZONTAL }
        for ((i, t) in tulisan.withIndex()) tombol(t, utama = i == nyala, wadah = baris) { aksi(i) }.apply {
            textSize = ukuran
            setPadding(px(4), 0, px(4), 0)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f).apply {
                topMargin = px(7)
                if (i > 0) marginStart = px(6)
            }
        }
        wadah.addView(baris, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        return baris
    }

    /** Tombol kecil di ujung sebuah baris; [lebar] 0 = selebar tulisannya. */
    fun kecil(baris: LinearLayout, tulisan: String, lebar: Int, utama: Boolean = false, nyala: Boolean = true, aksi: () -> Unit) =
        tombol(tulisan, utama, baris, aksi).apply {
            val tepi = px(if (lebar == 0) 12 else 2)
            setPadding(tepi, 0, tepi, 0)
            textSize = 12.5f
            minWidth = 0
            minimumWidth = 0
            isEnabled = nyala
            if (!nyala) {
                background = latar(Gaya.MATI, 9)
                setTextColor(Gaya.REDUP)
            }
            layoutParams = LinearLayout.LayoutParams(if (lebar == 0) ViewGroup.LayoutParams.WRAP_CONTENT else px(lebar), px(38)).apply { marginStart = px(6) }
        }

    /** Keterangan singkat berlatar warna, mis. "Siap". */
    fun cap(tulisan: String, warna: Int) = teks(tulisan, 11.5f).apply {
        typeface = Typeface.DEFAULT_BOLD
        background = latar(warna, 9, Color.TRANSPARENT)
        setPadding(px(8), px(3), px(8), px(4))
    }

    fun bulatan(warna: Int) = View(konteks).apply {
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(warna)
            setStroke(px(1).coerceAtLeast(1), Color.argb(150, 255, 240, 210))
        }
    }

    /** Lingkaran berisi huruf pertama [nama], berwarna kerajaannya bila sudah memilih. */
    fun lencanaHuruf(nama: String, warna: Int? = null) = teks(nama.trim().take(1).uppercase(), 17f, Color.WHITE).apply {
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setShadowLayer(2 * dp, 0f, dp, Color.BLACK)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(warna ?: Gaya.TOMBOL)
            setStroke(px(2), Gaya.EMAS)
        }
    }

    /**
     * Tempat menulis satu baris. [selesai] dipanggil saat tombol selesai di papan ketik ditekan, sebab
     * papan ketik bisa menutupi tombol di bawahnya.
     */
    fun isian(petunjuk: String, awal: String, maks: Int, tombolSelesai: Int = EditorInfo.IME_ACTION_DONE, selesai: (EditText) -> Unit) = EditText(konteks).apply {
        hint = petunjuk
        setText(awal)
        setSelection(text.length)
        filters = arrayOf(InputFilter.LengthFilter(maks))
        inputType = InputType.TYPE_CLASS_TEXT or
            if (tombolSelesai == EditorInfo.IME_ACTION_DONE) InputType.TYPE_TEXT_FLAG_CAP_WORDS else InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        setSingleLine()
        imeOptions = tombolSelesai or EditorInfo.IME_FLAG_NO_EXTRACT_UI
        setOnEditorActionListener { _, _, _ ->
            selesai(this)
            true
        }
        textSize = 16f
        setTextColor(Gaya.TEKS)
        setHintTextColor(Gaya.REDUP)
        background = latar(Color.rgb(24, 17, 11), 9)
        setPadding(px(12), px(9), px(12), px(9))
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    companion object {
        val HIJAU = Color.rgb(136, 200, 112)
        val JINGGA = Color.rgb(240, 190, 110)
        val SIAP = Color.rgb(54, 112, 54)
    }
}
