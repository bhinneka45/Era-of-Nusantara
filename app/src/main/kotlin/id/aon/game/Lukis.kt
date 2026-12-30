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
        Medan.LAUT -> Color.rgb(30, 78, 110)
        Medan.PANTAI -> Color.rgb(214, 196, 140)
        Medan.DATARAN -> Color.rgb(112, 160, 76)
        Medan.HUTAN -> Color.rgb(66, 122, 62)
        Medan.GUNUNG -> Color.rgb(122, 112, 92)
        Medan.SUNGAI -> Color.rgb(64, 132, 168)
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
