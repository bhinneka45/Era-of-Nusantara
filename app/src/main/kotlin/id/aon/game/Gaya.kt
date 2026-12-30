package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import android.graphics.Paint
import android.graphics.RectF

/** Warna dan bentuk bersama seluruh antarmuka: kayu gelap berbingkai emas. */
object Gaya {
    val PANEL = Color.argb(226, 36, 26, 18)
    val DASAR = Color.rgb(36, 26, 18)
    val BINGKAI = Color.rgb(140, 108, 56)
    val EMAS = Color.rgb(233, 196, 106)
    val TEKS = Color.rgb(246, 238, 220)
    val REDUP = Color.rgb(178, 164, 140)
    val UTAMA = Color.rgb(158, 66, 42)
    val TOMBOL = Color.rgb(78, 58, 38)
    val MATI = Color.argb(210, 62, 56, 50)
    val KITA = Color.rgb(86, 180, 240)
    val LAWAN = Color.rgb(232, 84, 66)
    /** Tulisan di atas lembar lontar. */
    val TINTA = Color.rgb(56, 36, 18)
    val TINTA_REDUP = Color.rgb(116, 88, 54)
    val TINTA_BATA = Color.rgb(134, 46, 26)

    /** Serat kayu untuk bidang di layar permainan; dipasang oleh [TampilanWilayah]. Null = warna polos. */
    var kayu: Shader? = null

    private val catHias = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ukuranKilap = Matrix()
    private val kilap = LinearGradient(
        0f, 0f, 0f, 1f, intArrayOf(Color.argb(46, 255, 232, 190), Color.TRANSPARENT, Color.argb(92, 0, 0, 0)),
        floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP,
    )
    private val ukuranEmas = Matrix()
    private val kilauEmas = LinearGradient(
        0f, 0f, 0f, 1f, intArrayOf(Color.rgb(250, 224, 150), Color.rgb(164, 122, 56), Color.rgb(222, 182, 96)),
        floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
    )
    private val tepi = RectF()

    /**
     * Bidang berbingkai. Bila [kayu] terpasang: papan kayu diwarnai [isi], berkilap di atas, berbingkai
     * emas, dan yang cukup besar diberi ukiran di sudutnya.
     */
    fun panel(c: Canvas, cat: Paint, r: RectF, sudut: Float, dp: Float, isi: Int = PANEL, bingkai: Int = BINGKAI) {
        val serat = kayu
        cat.style = Paint.Style.FILL
        if (serat == null) {
            cat.color = isi
            c.drawRoundRect(r, sudut, sudut, cat)
            cat.style = Paint.Style.STROKE
            cat.strokeWidth = dp
            cat.color = bingkai
            c.drawRoundRect(r, sudut, sudut, cat)
            cat.style = Paint.Style.FILL
            return
        }
        catHias.style = Paint.Style.FILL
        catHias.color = Color.WHITE
        catHias.shader = serat
        c.drawRoundRect(r, sudut, sudut, catHias)
        catHias.shader = null
        // Warna penanda (terpilih, gawat, mati) tetap kentara; panel biasa membiarkan seratnya tampak.
        catHias.color = when (isi) {
            PANEL -> Color.argb(96, 18, 10, 4)
            TOMBOL -> Color.argb(120, 112, 80, 46)
            else -> Color.argb(205, Color.red(isi), Color.green(isi), Color.blue(isi))
        }
        c.drawRoundRect(r, sudut, sudut, catHias)
        catHias.color = Color.WHITE
        ukuranKilap.setScale(1f, r.height())
        ukuranKilap.postTranslate(0f, r.top)
        kilap.setLocalMatrix(ukuranKilap)
        catHias.shader = kilap
        c.drawRoundRect(r, sudut, sudut, catHias)
        // Garis luar gelap, lalu emas di dalamnya.
        catHias.shader = null
        catHias.style = Paint.Style.STROKE
        catHias.strokeWidth = 3f * dp
        catHias.color = Color.rgb(20, 11, 5)
        c.drawRoundRect(r, sudut, sudut, catHias)
        tepi.set(r)
        tepi.inset(1.4f * dp, 1.4f * dp)
        catHias.strokeWidth = 1.4f * dp
        if (bingkai == BINGKAI) {
            ukuranEmas.setScale(1f, r.height())
            ukuranEmas.postTranslate(0f, r.top)
            kilauEmas.setLocalMatrix(ukuranEmas)
            catHias.color = Color.WHITE
            catHias.shader = kilauEmas
        } else catHias.color = bingkai
        c.drawRoundRect(tepi, sudut - dp, sudut - dp, catHias)
        catHias.shader = null
        if (r.width() >= 100 * dp && r.height() >= 32 * dp) {
            tepi.inset(1.5f * dp, 1.5f * dp)
            Hiasan.sudutUkir(c, catHias, tepi, 9 * dp)
        }
        cat.style = Paint.Style.FILL
    }
}
