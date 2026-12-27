package id.aon.game

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.ViewGroup
import android.widget.Button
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
            background = latar(if (utama) Gaya.UTAMA else Gaya.TOMBOL, 9)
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
}
