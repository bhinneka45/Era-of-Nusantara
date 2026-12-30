package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.Langkah
import id.aon.inti.Pemandu
import id.aon.inti.Permainan
import kotlin.math.abs

/** Pilihan pemain tentang petunjuk langkah demi langkah, dan langkah terakhir di permainan yang tersimpan. */
class PilihanPetunjuk(konteks: Context) {
    private val pilihan = konteks.getSharedPreferences("panduan", Context.MODE_PRIVATE)

    var nyala: Boolean
        get() = pilihan.getBoolean("petunjuk", true)
        // Dimatikan atau dinyalakan lagi: kelak mulai dari langkah pertama yang belum dikerjakan.
        set(nilai) = pilihan.edit().putBoolean("petunjuk", nilai).putInt("langkah", 0).apply()

    /** Permainan yang disimpan sebelum ada petunjuk dianggap sudah melewati semuanya. */
    var langkah: Int
        get() = pilihan.getInt("langkah", Langkah.values().size)
        set(nilai) = pilihan.edit().putInt("langkah", nilai).apply()
}

/**
 * Kartu petunjuk untuk pemain baru di kiri atas, beserta lingkaran berdenyut di tempat yang perlu
 * diketuk. Langkahnya diatur [Pemandu]; kartu ini menggambar, menerima ketukan, dan mengingatnya.
 */
class KartuPemandu(
    konteks: Context, private val permainan: Permainan, private val dp: Float, private val lukis: Lukis, private val hud: Hud,
    /** false saat bermain bersama: pemain lain tidak menunggu orang yang sedang belajar. */
    private val aktif: Boolean = true,
) {
    private val pilihan = PilihanPetunjuk(konteks)
    private val cuplikan = Cuplikan(konteks.assets, permainan.kerajaan.kode)
    private var pemandu = Pemandu(permainan)
    private var baru = true
    private val kotak = RectF()
    private val silang = RectF()
    private val ruang = RectF()
    private val catGambar = Paint(Paint.FILTER_BITMAP_FLAG)
    private var bagusSampai = 0L
    private var sejakLangkah = SystemClock.uptimeMillis()

    /** Sesudah langkah berganti, sekian bingkai lagi (tombolnya sudah tertata) letaknya diperiksa. */
    private var periksaLetak = JEDA_PERIKSA
    /** Tempat yang sedang dituju kamera; null = diam. */
    private var geserKe: Pair<Float, Float>? = null

    private var barisUntuk: Langkah? = null
    private var lebarBaris = 0f
    private var baris = emptyList<String>()

    /** Tepi bawah kartu; 0 bila tidak tampil. */
    val bawah get() = kotak.bottom

    /** Meneruskan permainan yang tersimpan: lanjut dari langkah terakhirnya, bukan dari awal. */
    fun lanjutkan() {
        baru = false
    }

    /** Langkah yang harus tampil sekarang, atau null. Nomor langkah di [pilihan] yang menentukan. */
    private fun kini(): Langkah? {
        if (!aktif || !pilihan.nyala || permainan.hasil != null || permainan.penonton || permainan.kalah(permainan.sudut)) return null
        val saat = SystemClock.uptimeMillis()
        if (baru) {
            baru = false
            pilihan.langkah = 0
        }
        val nomor = minOf(pilihan.langkah, pemandu.banyak)
        if (nomor != pemandu.nomor) {
            pemandu = Pemandu(permainan, nomor)
            sejakLangkah = saat
            periksaLetak = JEDA_PERIKSA
        }
        if (pemandu.perbarui()) {
            bagusSampai = saat + LAMA_BAGUS
            sejakLangkah = saat
            periksaLetak = JEDA_PERIKSA
            pilihan.langkah = pemandu.nomor
            if (pemandu.kini == null) matikan()
        }
        // Langkah terakhir berlangsung sepanjang permainan, jadi kartunya pamit sesudah terbaca.
        if (pemandu.kini == Langkah.SERBU && saat - sejakLangkah > LAMA_TERAKHIR) matikan()
        return pemandu.kini.takeIf { pilihan.nyala }
    }

    private fun matikan() {
        pilihan.nyala = false
        geserKe = null
        kotak.setEmpty()
    }

    /** Lingkaran berdenyut di tempat yang perlu diketuk; digambar di atas peta, di bawah tombol. */
    fun gambarPenanda(c: Canvas, kamera: KameraIso) {
        if (kini() == null) return
        val (mx, my) = pemandu.letak() ?: return
        val x = kamera.keLayarX(mx, my)
        val y = kamera.keLayarY(mx, my)
        val denyut = (SystemClock.uptimeMillis() % 1300) / 1300f
        val cat = lukis.cat
        cat.style = Paint.Style.STROKE
        cat.strokeWidth = 3 * dp
        for (ke in 0..1) {
            val r = maxOf(kamera.skala * 0.55f, 16 * dp) * (0.8f + 0.7f * if (ke == 0) denyut else 0f)
            cat.color = Color.argb(if (ke == 0) (220 * (1 - denyut)).toInt() else 230, 255, 224, 96)
            c.drawOval(x - r, y - r * 0.5f, x + r, y + r * 0.5f, cat)
        }
        cat.style = Paint.Style.FILL
    }

    /**
     * Gambar kartunya. [kananMaks] = tepi kiri minimap, [bawahMaks] = tepi atas deret tombol. Di layar
     * lebar kartunya di samping bar, selain itu di bawah pesan singkat. true selama kamera masih
     * bergeser ke tempat yang ditunjukkan, jadi layar perlu digambar lagi.
     */
    fun gambar(c: Canvas, kamera: KameraIso, atasAman: Float, kananMaks: Float, bawahMaks: Float): Boolean {
        val l = kini()
        if (l == null) {
            kotak.setEmpty()
            return false
        }
        val samping = hud.kiri - 12 * dp
        val diSamping = samping >= 150 * dp
        val lebar = if (diSamping) minOf(samping, 230 * dp) else minOf(kananMaks - 12 * dp, 270 * dp)
        // Di layar mendatar kartunya tepat di bawah bar kiri; pesan tidak lewat situ.
        val atas = if (diSamping) atasAman + 6 * dp else if (hud.mendatar) hud.bawahKecepatan + 6 * dp else hud.bawah + 80 * dp
        val tulisan = lebar - 20 * dp
        susunBaris(l, tulisan)
        kotak.set(6 * dp, atas, 6 * dp + lebar, atas + (58 + baris.size * 16) * dp)
        Gaya.panel(c, lukis.cat, kotak, 10 * dp, dp, bingkai = Gaya.EMAS)

        ruang.set(kotak.left + 8 * dp, kotak.top + 6 * dp, kotak.left + 46 * dp, kotak.top + 44 * dp)
        cuplikan.ambil(l.contoh)?.let { b ->
            val s = minOf(ruang.width() / b.width, ruang.height() / b.height)
            val w = b.width * s / 2
            val h = b.height * s / 2
            ruang.set(ruang.centerX() - w, ruang.centerY() - h, ruang.centerX() + w, ruang.centerY() + h)
            c.drawBitmap(b, null, ruang, catGambar)
        }
        val kiri = kotak.left + 54 * dp
        val bagus = SystemClock.uptimeMillis() < bagusSampai
        val nomor = "${pemandu.nomor + 1}/${pemandu.banyak}"
        hud.tulis(
            c, if (bagus) "✓ Bagus! Lanjut $nomor" else "Petunjuk $nomor", kiri, kotak.top + 18 * dp, 10f,
            if (bagus) HIJAU else Gaya.REDUP, Paint.Align.LEFT, kotak.right - 34 * dp - kiri, bagus,
        )
        hud.tulis(c, l.judul, kiri, kotak.top + 36 * dp, 14f, Gaya.EMAS, Paint.Align.LEFT, kotak.right - 10 * dp - kiri, true)
        for ((i, isi) in baris.withIndex()) {
            hud.tulis(c, isi, kotak.left + 10 * dp, kotak.top + (60 + i * 16) * dp, UKURAN, Gaya.TEKS, Paint.Align.LEFT)
        }

        silang.set(kotak.right - 34 * dp, kotak.top, kotak.right, kotak.top + 30 * dp)
        lukis.cat.color = Gaya.REDUP
        lukis.cat.strokeWidth = 2 * dp
        val x = silang.centerX() + 3 * dp
        val y = silang.centerY() - 1 * dp
        c.drawLine(x - 5 * dp, y - 5 * dp, x + 5 * dp, y + 5 * dp, lukis.cat)
        c.drawLine(x - 5 * dp, y + 5 * dp, x + 5 * dp, y - 5 * dp, lukis.cat)

        if (periksaLetak > 0 && --periksaLetak == 0) {
            // Kota lawan jauh; ke sana hanya bila pemain mengetuk kartunya.
            if (l != Langkah.SERBU) geserKe = pemandu.letak()?.takeIf { (mx, my) ->
                val sx = kamera.keLayarX(mx, my)
                val sy = kamera.keLayarY(mx, my)
                val tepi = 24 * dp
                val atasBebas = (if (diSamping) hud.bawahKecepatan else kotak.bottom) + 2 * tepi
                sx !in tepi..c.width - tepi || sy !in atasBebas..bawahMaks - tepi
            }
        }
        return geser(kamera) || periksaLetak > 0
    }

    /** Satu bingkai gerakan kamera menuju [geserKe]. */
    private fun geser(kamera: KameraIso): Boolean {
        val (mx, my) = geserKe ?: return false
        val dx = mx - kamera.pusatX
        val dy = my - kamera.pusatY
        if (abs(dx) + abs(dy) < 0.05f) {
            geserKe = null
            return false
        }
        val x = kamera.pusatX
        val y = kamera.pusatY
        kamera.atur(x + dx * LAJU_GESER, y + dy * LAJU_GESER, kamera.skala)
        // Tertahan tepi peta: sudah sedekat mungkin.
        if (x == kamera.pusatX && y == kamera.pusatY) geserKe = null
        return geserKe != null
    }

    /** Pemain menyentuh layar: jangan rebut kameranya. */
    fun disentuh() {
        geserKe = null
    }

    private fun susunBaris(l: Langkah, lebar: Float) {
        if (l == barisUntuk && lebar == lebarBaris) return
        barisUntuk = l
        lebarBaris = lebar
        val t = lukis.tulisan
        t.textSize = UKURAN * dp
        t.isFakeBoldText = false
        val hasil = ArrayList<String>()
        val petunjuk = l.petunjuk(permainan.namaBangunan(JenisBangunan.CANDI))
        val isi = if (l == Langkah.SERBU) "$petunjuk Ketuk kartu ini untuk melihatnya." else petunjuk
        for (kata in isi.split(' ')) {
            val coba = if (hasil.isEmpty()) kata else "${hasil.last()} $kata"
            if (hasil.isEmpty()) hasil.add(kata)
            else if (t.measureText(coba) <= lebar) hasil[hasil.lastIndex] = coba
            else hasil.add(kata)
        }
        baris = hasil
    }

    fun kena(x: Float, y: Float) = kotak.contains(x, y)

    /** Ketukan di kartu: silang menutupnya, selain itu peta melompat ke tempat yang ditunjukkan. */
    fun ketuk(x: Float, y: Float): String? {
        if (silang.contains(x, y)) {
            matikan()
            return "Petunjuk ditutup. Buka lagi lewat menu, Cara bermain"
        }
        geserKe = pemandu.letak()
        return null
    }

    private companion object {
        const val UKURAN = 12f
        const val LAMA_BAGUS = 3000L
        const val LAMA_TERAKHIR = 45_000L
        const val JEDA_PERIKSA = 3
        /** Bagian jarak yang ditempuh kamera tiap bingkai. */
        const val LAJU_GESER = 0.12f
        val HIJAU = Color.rgb(140, 214, 120)
    }
}
