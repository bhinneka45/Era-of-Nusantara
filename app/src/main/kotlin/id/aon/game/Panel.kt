package id.aon.game

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView

/** Jendela dialog bergaya game; dipakai menu, pengaturan, dan pilihan permainan baru. */
class Panel(private val layar: Activity, judul: String) : Perabot(layar) {
    val isi = LinearLayout(layar).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(18), 0, px(18), px(16))
    }
    val judul = teks(judul, 19f, Gaya.EMAS).apply {
        gravity = Gravity.CENTER
        typeface = Hiasan.huruf(layar)
        setShadowLayer(3 * dp, 0f, 2 * dp, Color.BLACK)
        setPadding(px(18), px(17), px(18), px(2))
    }
    val gulir = ScrollView(layar).apply { addView(isi) }
    /** Deret mendatar yang tetap tampak di bawah isi yang digulir; kosong bila tidak dipakai. */
    val kaki = LinearLayout(layar).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(px(14), 0, px(14), 0)
    }
    private val kotak = LinearLayout(layar).apply {
        orientation = LinearLayout.VERTICAL
        background = Hiasan.papan(layar, sudut = 14f, ukir = 28f)
        val lebar = ViewGroup.LayoutParams.MATCH_PARENT
        addView(this@Panel.judul, LinearLayout.LayoutParams(lebar, ViewGroup.LayoutParams.WRAP_CONTENT))
        addView(pemisah(), LinearLayout.LayoutParams(lebar, px(16)).apply { setMargins(px(36), 0, px(36), px(2)) })
        // Hanya isinya yang menyusut dan digulir bila layarnya pendek.
        addView(gulir, LinearLayout.LayoutParams(lebar, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(kaki, LinearLayout.LayoutParams(lebar, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
    /** Paling tinggi kotaknya di jendela untuk mengetik; 0 berarti mengikuti isinya. */
    private var tinggiMaks = 0
    private val bingkai = object : FrameLayout(layar) {
        override fun onMeasure(lebar: Int, tinggi: Int) {
            if (tinggiMaks > 0) kotak.layoutParams.height = minOf(tinggiMaks, MeasureSpec.getSize(tinggi) - paddingTop - paddingBottom)
            super.onMeasure(lebar, tinggi)
        }
    }.apply { addView(kotak) }
    val dialog = Dialog(layar).apply {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setContentView(bingkai)
        // Jendela yang punya tempat menulis menyusut atau naik di atas papan ketik, bukan tertutup olehnya.
        @Suppress("DEPRECATION")
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    }

    /** Judul bagian, mis. "Audio". */
    fun bagian(judul: String) = bagian(judul, isi)

    fun tombol(tulisan: String, utama: Boolean = false, aksi: () -> Unit) = tombol(tulisan, utama, isi, aksi)

    /** [penuh] = setinggi layar, supaya ukurannya tetap walau isinya berganti. */
    fun tampil(lebarMaks: Int = 380, penuh: Boolean = false) {
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val ukuran = layar.resources.displayMetrics
            setLayout(
                minOf(ukuran.widthPixels - px(32), px(lebarMaks)),
                if (penuh) ukuran.heightPixels - px(24) else ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    /**
     * Seperti [tampil], menempel di bawah layar setinggi [tinggi] dp dan menyusut mengikuti papan
     * ketik. [pendek] dipanggil setiap kali sisa tingginya menjadi sempit atau lega lagi.
     */
    fun tampilUntukMengetik(lebarMaks: Int, tinggi: Int, pendek: (Boolean) -> Unit) {
        val tepi = px(12)
        bingkai.setPadding(0, tepi, 0, tepi)
        // Tepi di luar kotaknya tetap menutup jendela, seperti dialog lain.
        bingkai.setOnClickListener { tutup() }
        kotak.isClickable = true
        tinggiMaks = px(tinggi)
        (kotak.layoutParams as FrameLayout.LayoutParams).gravity = Gravity.BOTTOM
        if (Build.VERSION.SDK_INT >= 30) bingkai.setOnApplyWindowInsetsListener { v, sisipan ->
            // Nol bila jendelanya sudah disusutkan sistem.
            v.setPadding(0, tepi, 0, maxOf(tepi, sisipan.getInsets(WindowInsets.Type.ime()).bottom))
            sisipan
        }
        var sempit = false
        kotak.addOnLayoutChangeListener { _, _, atas, _, bawah, _, _, _, _ ->
            val kini = bawah - atas < px(300)
            if (kini != sempit) {
                sempit = kini
                kotak.post { pendek(kini) }
            }
        }
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(minOf(layar.resources.displayMetrics.widthPixels - px(32), px(lebarMaks)), ViewGroup.LayoutParams.MATCH_PARENT)
        }
    }

    fun tutup() = dialog.dismiss()
}
