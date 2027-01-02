package id.aon.game

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import id.aon.inti.Kamera
import id.aon.inti.Medan

/** Alat gambar bersama layar Nusantara dan layar wilayah. */
class Lukis(private val dp: Float) {
    val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    val tulisan = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val bentuk = Path()

    fun warna(m: Medan) = when (m) {
        Medan.LAUT -> Color.rgb(14, 44, 76)
        Medan.PANTAI -> Color.rgb(174, 164, 122)
        Medan.DATARAN -> Color.rgb(90, 122, 56)
        Medan.HUTAN -> Color.rgb(42, 76, 42)
        Medan.GUNUNG -> Color.rgb(130, 118, 90)
        Medan.SUNGAI -> Color.rgb(70, 122, 134)
    }

    fun segitiga(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float) {
        bentuk.rewind()
        bentuk.moveTo(ax, ay)
        bentuk.lineTo(bx, by)
        bentuk.lineTo(cx, cy)
        bentuk.close()
        c.drawPath(bentuk, cat)
    }
}
