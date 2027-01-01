package id.aon.game

import id.aon.inti.statusKampung
import id.aon.inti.dijelajahi
import id.aon.inti.tampak
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.KameraIso
import id.aon.inti.LukisanSatelit
import id.aon.inti.Medan
import id.aon.inti.Permainan
import id.aon.inti.Sumber

/**
 * Peta kecil daerah di sekitar kamera, searah dengan tampilan utama: medan, sumber daya, bangunan,
 * unit, daerah yang sedang tampak, dan tanda tempat kita diserang. Seluruh Nusantara ada di [PetaBesar].
 */
class Minimap(private val permainan: Permainan, private val rupa: List<RupaKerajaan>, private val dp: Float, private val lukis: Lukis) {
    private val peta = permainan.peta
    private val satelit by lazy { LukisanSatelit(peta, RAPAT) }
    private val piksel = IntArray(peta.lebar * RAPAT * peta.tinggi * RAPAT)
    /** Medan dari atas bergaya citra satelit, utara di atas, [RAPAT] piksel tiap petak; dipakai juga oleh [PetaBesar]. */
    val medan: Bitmap = Bitmap.createBitmap(peta.lebar * RAPAT, peta.tinggi * RAPAT, Bitmap.Config.ARGB_8888)
    private val catMedan = Paint(Paint.FILTER_BITMAP_FLAG)
    /** Lukisan pertama selesai; sebelum itu utas latar yang memegang [piksel]. */
    @Volatile
    private var tersusun = false
    private var diperbarui = 0L
    private var baris = 0
    private val cat = Paint(Paint.ANTI_ALIAS_FLAG)
    private val matriks = Matrix()
    val kotak = RectF()
    /** Tirai kabut wilayah, dipakai juga oleh peta utama dan [PetaBesar]. */
    val kabut = LukisKabut(permainan)
    /** Pembuka [PetaBesar], di kiri bawah peta kecil. */
    val tombolPeta = RectF()
    /** Piksel layar per petak pada salah satu sumbu miring. */
    private val k = LEBAR * dp / BENTANG
    /** Petak di tengah peta kecil; tidak ikut kamera selama jari menyeretnya. */
    private var tengahX = 0f
    private var tengahY = 0f
    private var dipegang = false

    private var seranganX = 0f
    private var seranganY = 0f
    private var seranganSampai = 0L

    /** Lebar seluruh minimap di layar. */
    val lebarnya get() = (LEBAR + 2 * TEPI) * dp

    fun atur(kanan: Float, atas: Float) {
        kotak.set(kanan - lebarnya, atas, kanan, atas + (LEBAR / 2 + 2 * TEPI) * dp)
        tombolPeta.set(kotak.left, kotak.bottom + 6 * dp, kanan - 50 * dp, kotak.bottom + 40 * dp)
    }

    private fun x(mx: Float, my: Float) = kotak.centerX() + (mx - my - tengahX + tengahY) * k
    private fun y(mx: Float, my: Float) = kotak.centerY() + (mx + my - tengahX - tengahY) * k / 2

    /** Jari menyentuh minimap, lalu [lepas] saat diangkat. */
    fun pegang() {
        dipegang = true
    }

    fun lepas() {
        dipegang = false
    }

    /** Pindahkan kamera ke titik peta yang diketuk di minimap. */
    fun pindah(px: Float, py: Float, kamera: KameraIso) {
        val selisih = (px.coerceIn(kotak.left, kotak.right) - kotak.centerX()) / k
        val jumlah = (py.coerceIn(kotak.top, kotak.bottom) - kotak.centerY()) * 2 / k
        kamera.atur(tengahX + (jumlah + selisih) / 2, tengahY + (jumlah - selisih) / 2, kamera.skala)
    }

    fun diserang(mx: Float, my: Float) {
        seranganX = mx
        seranganY = my
        seranganSampai = SystemClock.uptimeMillis() + 6000
    }

    /** Tempat kita sedang diserang, atau null. */
    fun serangan() = if (SystemClock.uptimeMillis() < seranganSampai) seranganX to seranganY else null

    init {
        LapisTanah.diLatar {
            susun(0, peta.tinggi)
            medan.setPixels(piksel, 0, medan.width, 0, 0, medan.width, medan.height)
            tersusun = true
        }
    }

    private fun susun(dari: Int, sampai: Int) {
        val lebar = medan.width
        for (my in dari until sampai) for (mx in 0 until peta.lebar) {
            val tanda = when (peta.sumberDi(mx, my)) {
                Sumber.EMAS -> Color.rgb(240, 200, 60)
                Sumber.BATU -> Color.rgb(182, 182, 188)
                Sumber.MAKANAN -> if (peta.medan(mx, my) == Medan.LAUT) Color.rgb(150, 206, 220) else Color.rgb(200, 100, 150)
                else -> 0
            }
            for (dy in 0 until RAPAT) for (dx in 0 until RAPAT) {
                val x = mx * RAPAT + dx
                val y = my * RAPAT + dy
                piksel[y * lebar + x] = if (tanda != 0) tanda else satelit.warna(x, y)
            }
        }
    }

    /** Lukis ulang sebagian baris; seluruhnya sekaligus akan membuat gerak tersendat. */
    private fun perbaruiMedan(banyak: Int) {
        val sampai = minOf(baris + banyak, peta.tinggi)
        susun(baris, sampai)
        medan.setPixels(piksel, baris * RAPAT * medan.width, medan.width, 0, baris * RAPAT, medan.width, (sampai - baris) * RAPAT)
        baris = sampai
        if (baris < peta.tinggi) return
        baris = 0
        diperbarui = SystemClock.uptimeMillis()
    }

    fun gambar(c: Canvas, kamera: KameraIso, lebarLayar: Int, tinggiLayar: Int) {
        val kini = SystemClock.uptimeMillis()
        // Medan jarang berubah, jadi cukup dilukis ulang sesekali.
        if (diperbarui == 0L) { if (tersusun) diperbarui = kini } else if (kini - diperbarui > 2000) perbaruiMedan(3)
        if (!dipegang) {
            tengahX = kamera.pusatX
            tengahY = kamera.pusatY
        }
        cat.style = Paint.Style.FILL
        // Di luar tepi peta ikut gelap selagi berkabut.
        cat.color = if (kabut.bitmap() != null) Color.rgb(9, 8, 10) else lukis.warna(Medan.LAUT)
        c.drawRoundRect(kotak, 8 * dp, 8 * dp, cat)
        c.save()
        c.clipRect(kotak.left + dp, kotak.top + dp, kotak.right - dp, kotak.bottom - dp)
        matriks.setValues(floatArrayOf(k, -k, x(0f, 0f), k / 2, k / 2, y(0f, 0f), 0f, 0f, 1f))
        matriks.preScale(1f / RAPAT, 1f / RAPAT)
        c.drawBitmap(medan, matriks, catMedan)
        kabut.bitmap()?.let {
            matriks.setValues(floatArrayOf(k, -k, x(0f, 0f), k / 2, k / 2, y(0f, 0f), 0f, 0f, 1f))
            c.drawBitmap(it, matriks, catMedan)
        }

        for ((i, kp) in permainan.peta.kampung.withIndex()) {
            if (!permainan.dijelajahi(kp.x, kp.y)) continue
            val tuan = permainan.statusKampung(i).tuan
            cat.color = if (tuan < 0) KAMPUNG else if (tuan == permainan.sudut) KITA else LAWAN
            val px = x(kp.x + 0.5f, kp.y + 0.5f)
            val py = y(kp.x + 0.5f, kp.y + 0.5f)
            if (kotak.contains(px, py)) c.drawCircle(px, py, 2.6f * dp, cat)
        }
        for (n in 0 until permainan.banyakPihak) for (b in permainan.bangunan(n)) {
            if (b.runtuh || !permainan.tampak(b)) continue
            val px = x(b.x + 0.5f, b.y + 0.5f)
            val py = y(b.x + 0.5f, b.y + 0.5f)
            if (!kotak.contains(px, py)) continue
            val pusat = b.jenis == JenisBangunan.CANDI
            val s = (if (pusat) 3.5f else if (b.jenis.dinding) 0.9f else if (b.jenis.pertahanan) 1.5f else 2f) * dp
            cat.color = if (n == permainan.sudut) KITA else LAWAN
            c.drawRect(px - s, py - s, px + s, py + s, cat)
            if (!pusat) continue
            cat.color = rupa[n].warna
            c.drawRect(px - s + dp, py - s + dp, px + s - dp, py + s - dp, cat)
        }
        for (n in 0 until permainan.banyakPihak) {
            cat.color = if (n == permainan.sudut) Color.WHITE else Color.rgb(255, 90, 70)
            for (w in permainan.warga(n)) {
                if (w.tidur || !permainan.tampak(w)) continue
                val px = x(w.x, w.y)
                val py = y(w.x, w.y)
                if (kotak.contains(px, py)) c.drawCircle(px, py, (if (w.jenis.laut && w.jenis != JenisUnit.PERAHU) 2.4f else 1.5f) * dp, cat)
            }
        }

        cat.style = Paint.Style.STROKE
        cat.strokeWidth = 1.5f * dp
        // Proyeksinya sama dengan tampilan utama, jadi daerah tampak berupa persegi.
        val f = k / kamera.skala
        val cx = x(kamera.pusatX, kamera.pusatY)
        val cy = y(kamera.pusatX, kamera.pusatY)
        cat.color = Color.WHITE
        c.drawRect(cx - lebarLayar * f / 2, cy - tinggiLayar * f / 2, cx + lebarLayar * f / 2, cy + tinggiLayar * f / 2, cat)
        serangan()?.let { (mx, my) ->
            // Di luar peta kecil, tandanya menempel di tepi supaya arahnya kelihatan.
            val px = x(mx, my).coerceIn(kotak.left + 6 * dp, kotak.right - 6 * dp)
            val py = y(mx, my).coerceIn(kotak.top + 6 * dp, kotak.bottom - 6 * dp)
            cat.strokeWidth = 2 * dp
            cat.color = Color.rgb(255, 60, 40)
            c.drawCircle(px, py, (4 + (kini % 600) / 60f) * dp, cat)
        }
        c.restore()
        cat.color = Gaya.BINGKAI
        cat.strokeWidth = dp
        c.drawRoundRect(kotak, 8 * dp, 8 * dp, cat)
        cat.style = Paint.Style.FILL
        Gaya.panel(c, lukis.cat, tombolPeta, 8 * dp, dp)
        lukis.tulisan.textSize = 12 * dp
        lukis.tulisan.color = Gaya.TEKS
        c.drawText("Peta", tombolPeta.centerX(), tombolPeta.centerY() + 4.5f * dp, lukis.tulisan)
    }

    private companion object {
        const val LEBAR = 112f
        const val TEPI = 4f
        const val RAPAT = 2
        /** Jumlah petak yang tampak dari tepi kiri ke tepi kanan, dihitung menurut selisih x - y. */
        const val BENTANG = 260f
        val KITA = Color.rgb(70, 190, 255)
        val LAWAN = Color.rgb(235, 60, 50)
        val KAMPUNG = Color.rgb(232, 205, 140)
    }
}
