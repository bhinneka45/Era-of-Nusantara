package id.aon.game

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Jendela dialog bergaya game; dipakai menu, pengaturan, dan pilihan permainan baru. */
class Panel(private val layar: Activity, judul: String) {
    private val dp = layar.resources.displayMetrics.density
    private fun px(n: Int) = (n * dp).toInt()

    val isi = LinearLayout(layar).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(18), px(14), px(18), px(16))
    }
    val dialog = Dialog(layar).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(
            ScrollView(layar).apply {
                background = latar(Gaya.DASAR, 14)
                addView(isi)
            },
        )
    }

    init {
        isi.addView(teks(judul, 19f, Gaya.EMAS).apply {
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, px(6))
        })
    }

    private fun latar(warna: Int, sudut: Int) = GradientDrawable().apply {
        setColor(warna)
        cornerRadius = sudut * dp
        setStroke(px(1).coerceAtLeast(1), Gaya.BINGKAI)
    }

    fun teks(tulisan: String, ukuran: Float = 13f, warna: Int = Gaya.TEKS) = TextView(layar).apply {
        text = tulisan
        textSize = ukuran
        setTextColor(warna)
    }

    /** Judul bagian, mis. "Audio". */
    fun bagian(judul: String, wadah: LinearLayout = isi) {
        wadah.addView(teks(judul.uppercase(), 12f, Gaya.EMAS).apply {
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, px(12), 0, px(4))
        })
    }

    fun tombol(tulisan: String, utama: Boolean = false, wadah: LinearLayout = isi, aksi: () -> Unit): Button {
        val t = Button(layar).apply {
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

    fun tampil() {
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(minOf(layar.resources.displayMetrics.widthPixels - px(32), px(380)), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    fun tutup() = dialog.dismiss()
}
