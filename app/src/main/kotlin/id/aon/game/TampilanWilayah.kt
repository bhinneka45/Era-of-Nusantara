package id.aon.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Rect
import android.graphics.RectF
import android.os.SystemClock
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import id.aon.inti.AlasanDiam
import id.aon.inti.Bangunan
import id.aon.inti.Bunyi
import id.aon.inti.Insan
import id.aon.inti.Jiwa
import id.aon.inti.Kegiatan
import id.aon.inti.Kejadian
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.Pintu
import id.aon.inti.Ternak
import id.aon.inti.Kesulitan
import id.aon.inti.MUSUH
import id.aon.inti.jamHari
import id.aon.inti.lamaMain
import id.aon.inti.KetukBeruntun
import id.aon.inti.Medan
import id.aon.inti.PEMAIN
import id.aon.inti.Permainan
import id.aon.inti.Peta
import id.aon.inti.PotretJalan
import id.aon.inti.Sumber
import id.aon.inti.Sumatera
import id.aon.inti.Warga
import kotlin.math.roundToInt
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Layar permainan. Ketuk warga = pilih satu. Tahan lalu seret (atau mode Blok) = pilih banyak.
 * Ketuk tanah, atau seret dari warga terpilih = suruh berjalan. Ke pohon, semak, atau tambang =
 * suruh mengumpulkan; ke kebun, sawah, atau peternakan = suruh menggarap. Dua jari = geser dan zoom. Saat warga terpilih, tombol bangunan muncul:
 * ketuk tanah untuk memindah letaknya, lalu "Letakkan". Ketuk candi atau barak untuk melatih.
 * Dengan unit terpilih, ketuk unit atau bangunan lawan untuk menyerang.
 * [pilihan] = nomor kerajaan pemain di peta; lawannya dijalankan komputer.
 */
class TampilanWilayah(
    context: Context,
    private val gambar: Gambar,
    private val suara: Suara,
    pilihan: Int,
    kesulitan: Kesulitan,
    private val menu: () -> Unit,
    private val keluar: () -> Unit,
    private val mainLagi: () -> Unit,
) : View(context) {
    private enum class Sentuhan { TIDAK, TUNGGU, GESER, KOTAK, TARIK, DUA, TOMBOL, MINIMAP }

    val permainan = Permainan(Sumatera.buat(), pilihan = pilihan, cerdas = true, kesulitan = kesulitan, bantuOtomatis = true)
    private val peta = permainan.peta
    private val kamera = KameraIso(peta.lebar, peta.tinggi)
    private val rupaSaya = gambar.rupa(permainan.kerajaan.nama)
    private val rupaLawan = gambar.rupa(permainan.kerajaanLawan.nama)
    private val catHasil = RectF()
    private val tombolLagi = RectF()
    private val tombolKePeta = RectF()
    private val tanah = LapisTanah(peta, gambar, permainan::potretJalan) { postInvalidateOnAnimation() }
    private val lintasanBendera = Path()
    private val catGambar = Paint(Paint.FILTER_BITMAP_FLAG)
    /** Kilatan pada unit yang baru terkena pukulan. */
    private val kedip = LightingColorFilter(Color.WHITE, Color.rgb(90, 40, 30))
    private val kotak = RectF()
    private val jalurTapak = Path()
    private val dp = resources.displayMetrics.density
    private val lukis = Lukis(dp)
    private val minimap = Minimap(permainan, dp, lukis)
    private val riak = Riak(dp)
    private val geserMin = ViewConfiguration.get(context).scaledTouchSlop

    private var sentuhan = Sentuhan.TIDAK
    private var awalX = 0f
    private var awalY = 0f
    private var kiniX = 0f
    private var kiniY = 0f
    private var modeBlok = false
    private var sudahDiatur = false
    private var kameraAwal: FloatArray? = null
    private var waktu = 0L
    private var atasAman = 0f
    private var dewasaSampai = 0L
    private var diamSampai = 0L
    private var diamTulisan = ""
    private var pesanSejak = SystemClock.uptimeMillis()
    private var pesan = "Ketuk warga, atau tahan lalu seret untuk memilih banyak"
        set(nilai) {
            field = nilai
            pesanSejak = SystemClock.uptimeMillis()
        }

    private val hud = Hud(dp, lukis)
    private val namaTombol = listOf("Semua", "Warga", "Prajurit", "Blok", "Batal")
    private val beruntun = KetukBeruntun()
    /** Barak yang menunggu pemain mengetuk letak titik kumpulnya. */
    private var aturTitik: Bangunan? = null
    private val tombol = List(namaTombol.size) { RectF() }

    /** Tombol baris atas, isinya mengikuti yang sedang dipilih. */
    /** Satu gambar penyusun ikon, digeser [x], [y] petak dari pusat bangunan. */
    private class Lapis(val gambar: Gambar.Sprite, val x: Float = 0f, val y: Float = 0f)

    /** [ikon] tidak kosong = tombol bergambar: hanya gambar dan [judul]. */
    private class Aksi(
        val judul: String,
        val rincian: String,
        val aktif: Boolean,
        val ikon: List<Lapis> = emptyList(),
        val jalankan: () -> Unit,
    ) {
        val kotak = RectF()
    }
    private var aksi = emptyList<Aksi>()
    private var aksiDitekan: Aksi? = null

    private var rencana: JenisBangunan? = null
    /** Tombol Peternakan sedang terbuka: tampilkan pilihan kandang. */
    private var pilihKandang = false
    private var rencanaX = 0
    private var rencanaY = 0
    private var gedungPilihan: Bangunan? = null
    private var pasarBeli = false
    /** Bangunan yang tombol bongkarnya sudah ditekan sekali. */
    private var mauBongkar: Bangunan? = null

    /** Bangunan yang menunggu letak barunya diketuk. */
    private var dipindah: Bangunan? = null

    private fun aksiPindah(b: Bangunan) =
        Aksi("Pindah", "ketuk tanah", b.selesai && b.jenis != JenisBangunan.CANDI) {
            dipindah = b
            pesan = "Ketuk tempat baru untuk ${b.jenis.nama}"
        }

    private fun aksiBongkar(b: Bangunan) =
        Aksi(if (mauBongkar === b) "Yakin?" else "Bongkar", "separuh kembali", b.jenis != JenisBangunan.CANDI) {
            if (mauBongkar !== b) {
                mauBongkar = b
                pesan = "Ketuk sekali lagi untuk membongkar ${b.jenis.nama}"
            } else {
                mauBongkar = null
                if (permainan.bongkar(b)) { gedungPilihan = null; pesan = "${b.jenis.nama} dibongkar" }
            }
        }
    private val kartu = RectF()

    // Urutan gambar; daftar dipakai ulang tiap bingkai.
    private val urutanUnit = ArrayList<Warga>()
    private val urutanBenda = ArrayList<Pair<Int, () -> Unit>>()
    private val menurutLetak = Comparator<Warga> { a, b -> (a.x + a.y).compareTo(b.x + b.y) }
    /** Pagar depan dan kerbau, diurutkan bersama unit menurut x + y. */
    private val urutanSela = ArrayList<Pair<Float, () -> Unit>>()

    // Permainan dimajukan seirama layar (vsync), bukan saat menggambar.
    private var berputar = false
    private val catRiak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(214, 238, 242)
    }
    private val catCahaya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, Color.argb(255, 255, 170, 60), Color.argb(0, 255, 140, 40), Shader.TileMode.CLAMP)
    }
    private var santai = false
    private val putaran = object : Choreographer.FrameCallback {
        override fun doFrame(nanos: Long) {
            if (!berputar) return
            val maks = if (santai) 0.3f else 0.1f
            val dt = if (waktu == 0L) 0f else ((nanos - waktu) / 1e9f).coerceIn(0f, maks)
            waktu = nanos
            // Pada 2x/3x, pecah menjadi langkah normal agar gerak, tempur, dan AI tetap stabil.
            repeat(kecepatan) {
                permainan.perbarui(dt)
                permainan.kejadian.forEach(::dengar)
                if (permainan.kabarDiam.isNotEmpty()) kabariDiam(permainan.kabarDiam)
            }
            invalidate()
            // Tanpa kegiatan, jam siang-malam tetap berjalan dengan bingkai jarang.
            santai = !permainan.adaKegiatan && permainan.insan.all { it.tidur }
            if (permainan.hasil != null) berputar = false
            else Choreographer.getInstance().postFrameCallbackDelayed(this, if (santai) 200L else 0L)
        }
    }

    /** Pengali kecepatan permainan: 0 = jeda, 1 = normal, 2 = 2x, 3 = 3x. */
    var kecepatan = 1
        set(nilai) {
            field = nilai.coerceIn(0, 3)
            if (field == 0) hentikanGerak() else mulaiGerak()
        }

    /** Permainan berhenti selama menu terbuka. */
    var dijeda = false
        set(nilai) {
            field = nilai
            if (nilai) hentikanGerak() else mulaiGerak()
        }

    fun beriTahu(teks: String) {
        pesan = teks
        invalidate()
    }

    /** Tulisan warga menganggur: banyaknya sekarang, dan sebab yang paling sering di antara yang baru. */
    private fun kabariDiam(sebab: List<AlasanDiam>) {
        val n = permainan.jumlahMenganggur
        val utama = sebab.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: return
        diamTulisan = "$n warga menganggur"
        diamSampai = SystemClock.uptimeMillis() + LAMA_KABAR
        pesan = "$n warga menganggur: ${utama.teks}"
    }

    /** Bunyi kerja dan tempur hanya yang tampak di layar; kabar penting selalu terdengar. */
    private fun dengar(k: Kejadian) {
        val milikku = k.pihak == PEMAIN
        when (k.bunyi) {
            Bunyi.DISERANG -> {
                suara.bunyikan(k.bunyi)
                minimap.diserang(k.x, k.y)
            }
            Bunyi.MENANG, Bunyi.KALAH, Bunyi.KOKOK -> suara.bunyikan(k.bunyi)
            Bunyi.DEWASA -> if (milikku) {
                suara.bunyikan(k.bunyi)
                dewasaSampai = SystemClock.uptimeMillis() + LAMA_KABAR
                pesan = "Seorang anak telah dewasa dan siap bekerja di depan candi"
            }
            Bunyi.BANGUNAN_SELESAI, Bunyi.UNIT_JADI -> if (milikku) suara.bunyikan(k.bunyi)
            Bunyi.ZAMAN -> {
                suara.bunyikan(k.bunyi)
                pesan = if (milikku) "Kerajaanmu memasuki Zaman ${permainan.zaman.nama}"
                else "${permainan.kerajaanLawan.nama} memasuki Zaman ${permainan.zamanLawan.nama}"
            }
            else -> {
                val x = kamera.keLayarX(k.x, k.y)
                val y = kamera.keLayarY(k.x, k.y)
                if (x >= 0 && x <= width && y >= 0 && y <= height) suara.bunyikan(k.bunyi)
            }
        }
    }

    private fun mulaiGerak() {
        if (dijeda || kecepatan == 0 || !isAttachedToWindow || windowVisibility != VISIBLE || permainan.hasil != null) return
        if (berputar) {
            // Ada perintah baru saat santai: jangan tunggu bingkai berikutnya.
            if (santai && (permainan.adaKegiatan || permainan.insan.any { !it.tidur })) {
                santai = false
                Choreographer.getInstance().removeFrameCallback(putaran)
                Choreographer.getInstance().postFrameCallback(putaran)
            }
            return
        }
        berputar = true
        santai = false
        waktu = 0L
        Choreographer.getInstance().postFrameCallback(putaran)
    }

    private fun hentikanGerak() {
        berputar = false
        Choreographer.getInstance().removeFrameCallback(putaran)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        mulaiGerak()
    }

    override fun onDetachedFromWindow() {
        hentikanGerak()
        super.onDetachedFromWindow()
    }

    // Komputer tidak boleh terus bermain saat aplikasi tidak tampak.
    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE) mulaiGerak() else hentikanGerak()
    }

    private val tahan = Runnable {
        if (sentuhan == Sentuhan.TUNGGU && rencana == null && wargaDi(awalX, awalY)?.terpilih != true) {
            sentuhan = Sentuhan.KOTAK
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            invalidate()
        }
    }

    private val cubit = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean {
            kamera.perbesar(d.scaleFactor, d.focusX, d.focusY)
            return true
        }
    })

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (w == 0 || h == 0) return
        kamera.aturLayar(w.toFloat(), h.toFloat(), 16 * dp, 64 * dp)
        if (!sudahDiatur) {
            val a = kameraAwal
            val kota = permainan.kerajaan
            if (a != null) kamera.atur(a[0], a[1], a[2]) else kamera.atur(kota.x, kota.y + 1f, 40 * dp)
            sudahDiatur = true
        }
    }

    override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
        @Suppress("DEPRECATION")
        atasAman = insets.systemWindowInsetTop.toFloat()
        return super.onApplyWindowInsets(insets)
    }

    // Sebelum layar pernah tampil, kamera belum diatur: simpan posisi yang dipulihkan.
    fun simpan() = (kameraAwal?.takeIf { !sudahDiatur }
        ?: floatArrayOf(kamera.pusatX, kamera.pusatY, kamera.skala)) + permainan.simpan()

    fun pulihkan(data: FloatArray) {
        if (data.size < 3) return
        kameraAwal = data.copyOfRange(0, 3)
        permainan.pulihkan(data.copyOfRange(3, data.size))
    }

    private fun layarX(w: Warga) = kamera.keLayarX(w.x, w.y)

    /** Tengah badan warga di layar, sedikit di atas titik kakinya. */
    private fun badanY(w: Warga) = kamera.keLayarY(w.x, w.y) - kamera.skala * 0.22f

    private fun wargaDi(x: Float, y: Float): Warga? =
        permainan.warga.filter { !it.tidur && !it.pegawai }
            .minByOrNull { hypot(layarX(it) - x, badanY(it) - y) }
            ?.takeIf { hypot(layarX(it) - x, badanY(it) - y) < 24 * dp }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (permainan.hasil != null) {
            removeCallbacks(tahan)
            sentuhan = Sentuhan.TIDAK
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                if (tombolLagi.contains(e.x, e.y)) mainLagi() else if (tombolKePeta.contains(e.x, e.y)) keluar()
            }
            return true
        }
        cubit.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                awalX = e.x; awalY = e.y; kiniX = e.x; kiniY = e.y
                val t = if (hud.tombolMenu.contains(e.x, e.y) || hud.tombolKecepatan.any { it.contains(e.x, e.y) }) namaTombol.size
                else tombol.indexOfFirst { it.contains(e.x, e.y) }
                aksiDitekan = aksi.firstOrNull { it.kotak.contains(e.x, e.y) }
                if (t < 0 && aksiDitekan == null && minimap.kotak.contains(e.x, e.y)) {
                    sentuhan = Sentuhan.MINIMAP
                    minimap.pindah(e.x, e.y, kamera)
                } else if (t >= 0 || aksiDitekan != null) {
                    sentuhan = Sentuhan.TOMBOL
                } else {
                    sentuhan = Sentuhan.TUNGGU
                    postDelayed(tahan, 300L)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(tahan)
                sentuhan = Sentuhan.DUA
                kiniX = tengahX(e, -1); kiniY = tengahY(e, -1)
            }
            MotionEvent.ACTION_POINTER_UP -> {
                kiniX = tengahX(e, e.actionIndex); kiniY = tengahY(e, e.actionIndex)
            }
            MotionEvent.ACTION_MOVE -> {
                val x = tengahX(e, -1)
                val y = tengahY(e, -1)
                if (sentuhan == Sentuhan.TUNGGU && hypot(x - awalX, y - awalY) > geserMin) {
                    removeCallbacks(tahan)
                    sentuhan = when {
                        rencana != null -> Sentuhan.GESER
                        wargaDi(awalX, awalY)?.terpilih == true -> Sentuhan.TARIK
                        modeBlok -> Sentuhan.KOTAK
                        else -> Sentuhan.GESER
                    }
                }
                if (sentuhan == Sentuhan.GESER || sentuhan == Sentuhan.DUA) kamera.geser(x - kiniX, y - kiniY)
                if (sentuhan == Sentuhan.MINIMAP) minimap.pindah(x, y, kamera)
                kiniX = x; kiniY = y
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(tahan)
                selesai(e.x, e.y)
                sentuhan = Sentuhan.TIDAK
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(tahan)
                sentuhan = Sentuhan.TIDAK
            }
        }
        mulaiGerak()
        invalidate()
        return true
    }

    private fun tengahX(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getX(i); n++ }
        return j / n
    }

    private fun tengahY(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getY(i); n++ }
        return j / n
    }

    private fun selesai(x: Float, y: Float) {
        when (sentuhan) {
            Sentuhan.TOMBOL -> {
                val a = aksiDitekan
                if (a != null) {
                    if (a.kotak.contains(x, y)) a.jalankan()
                } else if (hud.tombolMenu.contains(x, y) && hud.tombolMenu.contains(awalX, awalY)) {
                    menu()
                } else if (hud.tombolKecepatan.any { it.contains(x, y) && it.contains(awalX, awalY) }) {
                    val k = hud.tombolKecepatan.indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }
                    kecepatan = k
                    pesan = when (k) {
                        0 -> "Permainan dijeda"
                        1 -> "Kecepatan normal (1×)"
                        else -> "Kecepatan ${k}×"
                    }
                } else when (tombol.indexOfFirst { it.contains(x, y) && it.contains(awalX, awalY) }) {
                    0 -> { bersihkan(); permainan.pilihSemua(); pesanPilihan() }
                    1 -> { bersihkan(); permainan.pilihJenis(prajurit = false); pesanPilihan() }
                    2 -> { bersihkan(); permainan.pilihJenis(prajurit = true); pesanPilihan() }
                    3 -> {
                        modeBlok = !modeBlok
                        pesan = if (modeBlok) "Mode Blok: seret satu jari untuk memilih" else "Mode Blok mati"
                    }
                    4 -> { bersihkan(); permainan.batalPilih(); pesan = "Pilihan dibatalkan" }
                }
            }
            Sentuhan.TUNGGU -> ketuk(x, y)
            Sentuhan.KOTAK -> if (hypot(x - awalX, y - awalY) <= geserMin) ketuk(x, y) else {
                val kiri = minOf(awalX, x); val kanan = maxOf(awalX, x)
                val atas = minOf(awalY, y); val bawah = maxOf(awalY, y)
                bersihkan()
                permainan.pilihYang { layarX(it) in kiri..kanan && badanY(it) in atas..bawah }
                pesanPilihan()
            }
            Sentuhan.TARIK -> if (!serangDi(x, y)) jalan(x, y)
            else -> {}
        }
    }

    private fun bersihkan() {
        rencana = null
        pilihKandang = false
        gedungPilihan = null
        tunggulPilihan = null
        aturTitik = null
    }

    init {
        LapisTanah.diLatar(gambar::siapkanAlam)
    }

    private fun petakDi(x: Float, y: Float) =
        floor(kamera.kePetaX(x, y)).toInt() to floor(kamera.kePetaY(x, y)).toInt()

    /** Bangunan sendiri yang kena ketuk; gambarnya menjulang di atas petaknya. */
    private fun gedungKena(x: Float, y: Float, cari: (Int, Int) -> Bangunan? = permainan::bangunanDi): Bangunan? {
        for (turun in floatArrayOf(0f, 0.7f, 1.4f, 2.1f, 2.8f)) {
            val (px, py) = petakDi(x, y + turun * kamera.skala)
            val b = cari(px, py)
            // Ladang rendah, jadi hanya kena bila diketuk dekat tapaknya.
            val batas = if (b != null && b.jenis.panen > 0f) 0.7f else 1.4f
            if (b != null && (turun <= batas || b.jenis == JenisBangunan.CANDI)) return b
            // Sumber tepat di titik ketuk didahulukan daripada bangunan di bawahnya.
            if (turun == 0f && peta.sumberDi(px, py) != null) return null
        }
        return null
    }

    private fun musuhDi(x: Float, y: Float): Warga? =
        permainan.musuh.filter { !it.tidur } // yang tidur di rumah tidak tampak
            .minByOrNull { hypot(layarX(it) - x, badanY(it) - y) }
            ?.takeIf { hypot(layarX(it) - x, badanY(it) - y) < 24 * dp }

    /** Perintah serang bila (x, y) kena lawan. false bila di situ tidak ada lawan. */
    private fun serangDi(x: Float, y: Float): Boolean {
        if (permainan.kesulitan.tanpaMusuh) return false
        val nama = permainan.kerajaanLawan.nama
        val w = musuhDi(x, y)
        val b = if (w == null) gedungKena(x, y, permainan::bangunanMusuhDi) else null
        if (w == null && b == null) return false
        gedungPilihan = null
        val n = if (w != null) permainan.serang(w) else permainan.serang(b!!)
        val sasaran = when {
            w == null -> "${b!!.jenis.nama} $nama"
            w.prajurit -> "Prajurit $nama"
            else -> "Warga $nama"
        }
        pesan = if (n > 0) "$n orang menyerang: $sasaran"
        else "$sasaran: ${w?.nyawa ?: b!!.nyawa}/${w?.nyawaPenuh ?: b!!.jenis.nyawa}"
        return true
    }

    /** Tunggul atau bekas semak yang diketuk, menunggu pilihan "Bersihkan" atau "Biarkan". */
    private var tunggulPilihan: Pair<Int, Int>? = null

    private fun pilihTunggul(x: Float, y: Float): Boolean {
        val (px, py) = petakDi(x, y)
        val jenis = peta.tunasDi(px, py) ?: return false
        if (peta.adaBangunan(px, py) || permainan.warga.none { it.terpilih && !it.prajurit }) return false
        tunggulPilihan = px to py
        gedungPilihan = null
        pesan = "${if (jenis == Sumber.KAYU) "Tunggul pohon" else "Bekas semak"}: bersihkan atau biarkan?"
        return true
    }

    private fun ketuk(x: Float, y: Float) {
        tunggulPilihan = null
        if (rencana != null) {
            val (px, py) = petakDi(x, y)
            rencanaX = px; rencanaY = py
            pesan = if (permainan.bisaBangun(rencana!!, px, py)) "Tekan Letakkan" else "Tidak bisa dibangun di sini"
            return
        }
        if (kartu.contains(x, y)) return
        val pindah = dipindah
        if (pindah != null) {
            val (px, py) = petakDi(x, y)
            dipindah = null
            if (permainan.pindahkan(pindah, px, py)) { gedungPilihan = null; pesan = "${pindah.jenis.nama} dipindahkan" }
            else pesan = "Tidak bisa dipindahkan ke situ"
            return
        }
        // Ketukan di bar atas atau deret tombol kecepatan tidak diteruskan ke peta.
        if (y < hud.bawah && x >= hud.kiri && x <= hud.kanan) return
        if (y < hud.bawahKecepatan && x >= hud.kiri && x <= hud.kananKecepatan) return
        if (hud.diJam(x, y)) return
        val barak = aturTitik
        if (barak != null) {
            val (px, py) = petakDi(x, y)
            if (permainan.aturTitikKumpul(barak, px, py)) {
                aturTitik = null
                pesan = "Titik kumpul diatur: prajurit baru akan ke sana"
            } else pesan = "Tidak bisa di situ, pilih tanah yang kosong"
            return
        }
        val w = wargaDi(x, y)
        if (w != null) {
            gedungPilihan = null
            if (beruntun.ketuk(w.prajurit, SystemClock.uptimeMillis())) {
                permainan.pilihJenis(w.prajurit) { !it.tidur && layarX(it) in 0f..width.toFloat() && badanY(it) in 0f..height.toFloat() }
            } else permainan.pilih(w)
            suara.ketukPilih()
            pesanPilihan()
            return
        }
        beruntun.putus()
        if (serangDi(x, y)) return
        val b = gedungKena(x, y)
        if (b == null) {
            if (!pilihTunggul(x, y)) jalan(x, y)
        } else if ((!b.selesai || b.rusak) && permainan.lanjutkanBangun(b) > 0) {
            pesan = "${if (b.selesai) "Memperbaiki" else "Melanjutkan"} ${b.jenis.nama.lowercase()}"
        } else if (!garap(b)) {
            permainan.batalPilih()
            gedungPilihan = b
                mauBongkar = null
            pesan = when {
                !b.selesai -> "${b.jenis.nama}: ${(b.kemajuan / b.jenis.lamaBangun * 100).toInt()}% (pilih warga untuk melanjutkan)"
                b.rusak -> "${b.jenis.nama} rusak ${b.nyawa}/${b.jenis.nyawa}: pilih warga untuk memperbaiki"
                b.jenis == JenisBangunan.RUMAH -> "Rumah: menambah ${Permainan.PER_RUMAH} penduduk"
                b.jenis == JenisBangunan.ISTANA -> "Istana: kerja +${(permainan.zaman.bonusIstana * 100).roundToInt()}%, penduduk +${permainan.zaman.pendudukIstana}, pegawai ${permainan.zaman.pegawai}, tukang ${permainan.zaman.tukang}"
                b.jenis == JenisBangunan.LUMBUNG -> "Lumbung: tempat mengantar hasil"
                b.sedangDiisi -> "${b.jenis.nama} sedang diisi ulang"
                b.kosong -> "${b.jenis.nama} kosong: pilih warga, ketuk untuk mengisi ulang"
                b.jenis.panen > 0f -> "${b.jenis.nama}: isi ${b.isi}/${b.jenis.isi}"
                else -> b.jenis.nama
            }
        }
    }

    /** Suruh warga terpilih menggarap [b]. false bila perintahnya bukan untuk ladang itu. */
    private fun garap(b: Bangunan): Boolean {
        val n = permainan.garap(b)
        if (n > 0) pesan = "$n warga menggarap ${b.jenis.nama.lowercase()}"
        return n > 0
    }

    private fun pilihRencana(jenis: JenisBangunan) {
        // Keterangannya tetap ditampilkan walau bahannya belum cukup.
        rencana = jenis
        // Mulai dari letak sah terdekat dengan tengah layar.
        val (tx, ty) = petakDi(width / 2f, height / 2f)
        rencanaX = tx; rencanaY = ty
        cari@ for (r in 0..6) for (dy in -r..r) for (dx in -r..r) {
            if (maxOf(abs(dx), abs(dy)) == r && permainan.bisaBangun(jenis, tx + dx, ty + dy)) {
                rencanaX = tx + dx; rencanaY = ty + dy
                break@cari
            }
        }
        pesan = permainan.alasanTidakBisaBangun(jenis) ?: "Ketuk tanah untuk memindah, lalu tekan Letakkan"
    }

    private fun letakkan() {
        val jenis = rencana ?: return
        if (permainan.bangun(jenis, rencanaX, rencanaY) != null) {
            rencana = null
            pilihKandang = false
            pesan = "${jenis.nama} mulai dibangun"
        } else {
            pesan = permainan.alasanTidakBisaBangun(jenis) ?: "Tidak bisa dibangun di sini"
        }
    }

    private fun latih(b: Bangunan) {
        val alasan = permainan.alasanTidakBisaLatih(b)
        pesan = if (permainan.latih(b)) "Melatih ${b.latihan!!.nama} (antrean ${b.antrean})" else alasan!!
    }

    private fun naikZaman() {
        val z = permainan.zamanBerikutnya ?: return
        val alasan = permainan.alasanTidakBisaNaik()
        pesan = if (permainan.naikZaman()) "Menuju Zaman ${z.nama}: unit lebih kuat dan warga lebih cepat" else alasan!!
    }

    private fun ikonHewan(hewan: Ternak, x: Float, y: Float): List<Lapis> {
        val deret = when (hewan) {
            Ternak.KERBAU -> gambar.kerbauMakan
            Ternak.AYAM -> gambar.ayamMakan
            Ternak.DOMBA -> gambar.dombaMakan
        }
        // Dua ekor supaya jelas terbaca sebagai peternakan.
        return listOf(Lapis(deret[0][0], x, y), Lapis(deret[0][3], x - 0.5f, y + 0.5f))
    }

    private fun ikon(j: JenisBangunan): List<Lapis> {
        val dasar = listOf(Lapis(gambarJadi(j, PEMAIN, 0)))
        val hewan = j.ternak ?: return dasar
        return dasar + listOfNotNull(teduhan(j)?.let { Lapis(it) }) + ikonHewan(hewan, 0.6f, 0.1f)
    }

    /** Bagian gambar yang berisi (tanpa bayangan tipis), supaya ikon tidak mengecil karena tepi kosong. */
    private val tepiIsi = HashMap<Gambar.Sprite, Rect>()

    private fun isiSprite(s: Gambar.Sprite) = tepiIsi.getOrPut(s) {
        val b = s.bitmap
        val piksel = IntArray(b.width * b.height)
        b.getPixels(piksel, 0, b.width, 0, 0, b.width, b.height)
        val r = Rect(b.width, b.height, 0, 0)
        for (y in 0 until b.height) for (x in 0 until b.width) if (piksel[y * b.width + x] ushr 24 > 120) {
            r.left = minOf(r.left, x); r.top = minOf(r.top, y)
            r.right = maxOf(r.right, x + 1); r.bottom = maxOf(r.bottom, y + 1)
        }
        r
    }

    /** Gambar ikon (lapis demi lapis) sebesar mungkin di dalam [ruang]. */
    private fun gambarIkon(c: Canvas, ikon: List<Lapis>, ruang: RectF) {
        fun letak(l: Lapis): RectF {
            val s = l.gambar
            val isi = isiSprite(s)
            val skalaX = s.lebar.toFloat() / s.bitmap.width
            val skalaY = s.tinggi.toFloat() / s.bitmap.height
            val x = (l.x - l.y) * Gambar.PETAK / 2 - s.jangkarX
            val y = (l.x + l.y) * Gambar.PETAK / 4 - s.jangkarY
            return RectF(x + isi.left * skalaX, y + isi.top * skalaY, x + isi.right * skalaX, y + isi.bottom * skalaY)
        }
        val letak = ikon.map(::letak)
        val semua = RectF(letak[0])
        for (r in letak) semua.union(r)
        val skala = minOf(ruang.width() / semua.width(), ruang.height() / semua.height())
        for ((l, r) in ikon.zip(letak)) {
            val kiri = ruang.centerX() + (r.left - semua.centerX()) * skala
            val atas = ruang.centerY() + (r.top - semua.centerY()) * skala
            kotak.set(kiri, atas, kiri + r.width() * skala, atas + r.height() * skala)
            c.drawBitmap(l.gambar.bitmap, isiSprite(l.gambar), kotak, catGambar)
        }
    }

    private fun susunAksi(): List<Aksi> {
        val jenis = rencana
        if (jenis != null) return listOf(
            Aksi(
                "Letakkan", jenis.nama,
                permainan.bisaBangun(jenis, rencanaX, rencanaY) && permainan.alasanTidakBisaBangun(jenis) == null,
            ) { letakkan() },
            Aksi("Urung", "tidak jadi", true) { rencana = null; pesan = "Batal membangun" },
        )
        val tunggul = tunggulPilihan
        if (tunggul != null) {
            val (tx, ty) = tunggul
            if (peta.tunasDi(tx, ty) != null) return listOf(
                Aksi("Bersihkan", "tidak tumbuh lagi", true) {
                    tunggulPilihan = null
                    val n = permainan.suruhBersihkan(tx, ty)
                    pesan = if (n > 0) "$n warga membersihkan" else "Tidak bisa dicapai"
                },
                Aksi("Biarkan", "warga ke sana", true) {
                    tunggulPilihan = null
                    val n = permainan.perintahkan(tx + 0.5f, ty + 0.5f)
                    if (n > 0) pesan = "$n orang berjalan"
                },
            )
            tunggulPilihan = null
        }
        val b = gedungPilihan
        val l = b?.latihan
        if (b != null && b.jenis == JenisBangunan.PASAR && b.selesai) {
            val barang = listOf(Sumber.KAYU to "kayu", Sumber.MAKANAN to "makanan", Sumber.BATU to "batu")
            val daftar = barang.map { (s, nama) ->
                if (pasarBeli) Aksi("Beli $nama", "${Permainan.BELI_PASAR} emas", permainan.stok(Sumber.EMAS) >= Permainan.BELI_PASAR) { permainan.beli(s) }
                else Aksi("Jual $nama", "+${Permainan.JUAL_PASAR} emas", permainan.stok(s) >= Permainan.PAKET_PASAR) { permainan.jual(s) }
            }
            return daftar + Aksi(if (pasarBeli) "Mode jual" else "Mode beli", "ganti", true) { pasarBeli = !pasarBeli } + aksiPindah(b) + aksiBongkar(b) + aksiPekerja(b)
        }
        if (b != null && l == null && b.kawanan == null) return aksiPekerja(b) + aksiPindah(b) + aksiBongkar(b)
        if (b != null && b.kawanan != null) {
            val tutup = b.kawanan?.pintu == Pintu.TERBUKA
            return aksiPekerja(b) + listOf(
                aksiPindah(b),
                aksiBongkar(b),
                Aksi(if (tutup) "Tutup pintu" else "Buka pintu", "warga ke pintu", true) {
                    pesan = if (permainan.suruhPintu(b)) "Warga menuju pintu kandang" else "Tidak ada warga yang bisa ke pintu"
                },
            )
        }
        if (b != null && aturTitik === b) return listOf(Aksi("Urung", "tidak jadi", true) { aturTitik = null; pesan = "Titik kumpul tidak diubah" })
        if (b != null && l != null && b.selesai) {
            val biaya = "${l.makanan} makanan" + if (l.emas > 0) ", ${l.emas} emas" else ""
            val daftar = mutableListOf(
                Aksi("Latih ${l.nama}", biaya, permainan.alasanTidakBisaLatih(b) == null) { latih(b) },
            )
            if (b.jenis == JenisBangunan.BARAK) {
                daftar.add(Aksi("Titik kumpul", "ketuk tanah", true) {
                    aturTitik = b
                    pesan = "Ketuk tanah tempat prajurit baru berkumpul"
                })
                if (b.titikKumpul >= 0) daftar.add(Aksi("Hapus titik", "diam di barak", true) {
                    permainan.hapusTitikKumpul(b)
                    pesan = "Titik kumpul dihapus"
                })
            }
            val z = permainan.zamanBerikutnya
            if (b.jenis == JenisBangunan.CANDI && z != null) {
                daftar.add(
                    if (permainan.sedangNaikZaman) {
                        Aksi("Zaman ${z.nama}", "${(permainan.kemajuanZaman * 100).toInt()}%", false) {
                            pesan = permainan.alasanTidakBisaNaik() ?: pesan
                        }
                    } else {
                        Aksi("Zaman ${z.nama}", "${z.makanan} makanan, ${z.emas} emas", permainan.alasanTidakBisaNaik() == null) {
                            naikZaman()
                        }
                    },
                )
            }
            return daftar + aksiPekerja(b)
        }
        if (b != null && permainan.butuhPekerja(b)) return aksiPekerja(b)
        if (permainan.warga.none { it.terpilih && !it.prajurit }) { pilihKandang = false; return emptyList() }
        val daftar = JenisBangunan.values().filter { it != JenisBangunan.CANDI && (it.ternak != null) == pilihKandang }.map { j ->
            Aksi(j.nama.removePrefix("Kandang "), "", permainan.alasanTidakBisaBangun(j) == null, ikon(j)) { pilihRencana(j) }
        }
        return daftar + if (pilihKandang) Aksi("Kembali", "bangunan lain", true) { pilihKandang = false }
        else Aksi("Peternakan", "", true, ikonHewan(Ternak.KERBAU, 0f, 0f)) { pilihKandang = true; pesan = "Pilih kandang" }
    }

    /** Tombol menempatkan warga di bangunan [b]: yang menganggur atau yang sudah bertugas. */
    private fun aksiPekerja(b: Bangunan): List<Aksi> {
        if (!permainan.butuhPekerja(b)) return emptyList()
        return listOf(true to "Menganggur", false to "Bertugas").map { (menganggur, nama) ->
            val n = permainan.calonPekerja(b, menganggur).size
            Aksi("+ $nama", "$n warga", n > 0) {
                pesan = if (permainan.tempatkan(b, menganggur)) "Satu warga menuju ${b.jenis.nama.lowercase()} (kini ${permainan.pekerjaDi(b)} pekerja)"
                else if (menganggur) "Tidak ada warga menganggur yang bisa ke sana" else "Tidak ada warga bertugas yang bisa dipindahkan"
            }
        }
    }

    /**
     * Petak sumber yang kena ketuk. Gambarnya berdiri di atas petaknya, jadi petak di bawah
     * titik ketuk juga diperiksa (pohon lebih tinggi daripada semak dan batu).
     */
    private fun sumberKena(x: Float, y: Float): Pair<Int, Int>? {
        for (turun in floatArrayOf(0f, 0.3f, 0.7f, 1.2f, 1.8f, 2.5f)) {
            val py = y + turun * kamera.skala
            val px = floor(kamera.kePetaX(x, py)).toInt()
            val ppy = floor(kamera.kePetaY(x, py)).toInt()
            val s = peta.sumberDi(px, ppy) ?: continue
            val gunung = peta.medan(px, ppy) == Medan.GUNUNG
            if (turun <= 0.3f || (s == Sumber.KAYU && turun <= 1.8f) || gunung) return px to ppy
        }
        return null
    }

    private fun jalan(x: Float, y: Float) {
        gedungPilihan = null
        val sumber = sumberKena(x, y)
        if (sumber == null) gedungKena(x, y)?.let { if (garap(it)) return }
        if (sumber != null) {
            val (sx, sy) = sumber
            val jenis = peta.sumberDi(sx, sy)!!
            if (permainan.warga.none { it.terpilih && !it.prajurit }) {
                if (permainan.jumlahTerpilih > 0) {
                    permainan.perintahkan(kamera.kePetaX(x, y), kamera.kePetaY(x, y))
                    return
                }
                pesan = "${namaSumber(jenis)}: ${peta.sisaDi(sx, sy)} tersisa"
                return
            }
            val n = permainan.kumpulkan(sx, sy)
            pesan = if (n > 0) "$n warga mengumpulkan ${namaSumber(jenis).lowercase()}" else "Tidak bisa dicapai"
            return
        }
        val n = permainan.perintahkan(kamera.kePetaX(x, y), kamera.kePetaY(x, y))
        if (n > 0) {
            pesan = "$n orang berjalan"
        }
    }

    private fun namaSumber(s: Sumber) = when (s) {
        Sumber.KAYU -> "Kayu"
        Sumber.MAKANAN -> "Makanan"
        Sumber.EMAS -> "Emas"
        Sumber.BATU -> "Batu"
    }

    private fun pesanPilihan() {
        val prajurit = permainan.warga.count { it.terpilih && it.prajurit }
        val warga = permainan.jumlahTerpilih - prajurit
        val siapa = listOfNotNull(
            "$warga warga".takeIf { warga > 0 },
            "$prajurit prajurit".takeIf { prajurit > 0 },
        ).joinToString(", ")
        pesan = if (siapa.isEmpty()) "Tidak ada yang terpilih" else "$siapa terpilih"
    }

    override fun onDraw(c: Canvas) {
        gedungPilihan?.let { if (it.runtuh) gedungPilihan = null }
        gambarDunia(c)

        if (sentuhan == Sentuhan.KOTAK) {
            lukis.cat.color = Color.argb(60, 255, 255, 255)
            c.drawRect(minOf(awalX, kiniX), minOf(awalY, kiniY), maxOf(awalX, kiniX), maxOf(awalY, kiniY), lukis.cat)
            lukis.cat.style = Paint.Style.STROKE
            lukis.cat.strokeWidth = 2 * dp
            lukis.cat.color = Color.WHITE
            c.drawRect(minOf(awalX, kiniX), minOf(awalY, kiniY), maxOf(awalX, kiniX), maxOf(awalY, kiniY), lukis.cat)
            lukis.cat.style = Paint.Style.FILL
        }
        if (sentuhan == Sentuhan.TARIK) {
            lukis.cat.color = Color.rgb(255, 230, 120)
            lukis.cat.strokeWidth = 2 * dp
            for (w in permainan.warga) if (w.terpilih) {
                c.drawLine(layarX(w), badanY(w), kiniX, kiniY, lukis.cat)
            }
            c.drawCircle(kiniX, kiniY, 8 * dp, lukis.cat)
        }

        gambarKehidupan(c)
        gambarTitikKumpul(c)
        gambarAtas(c)
        val pemenang = permainan.hasil
        if (pemenang != null) {
            gambarHasil(c, pemenang == PEMAIN)
            return
        }
        // Di layar lebar minimap muat di samping bar; selain itu di bawah deret kecepatan dan pesan.
        val atasMini = if (width - hud.kanan >= minimap.lebarnya + 10 * dp) atasAman + 6 * dp else hud.bawah + 40 * dp
        minimap.atur(width - 6 * dp, atasMini)
        minimap.gambar(c, kamera, width, height)
        var atasKabar = hud.bawahKecepatan + 6 * dp
        if (permainan.diserang > 0f) {
            gambarKabar(c, "Kita diserang!", Color.argb(225, 170, 40, 30), atasKabar)
            atasKabar += 32 * dp
        }
        if (SystemClock.uptimeMillis() < dewasaSampai) {
            gambarKabar(c, "Anak telah dewasa!", Color.argb(225, 40, 120, 60), atasKabar)
            atasKabar += 32 * dp
        }
        if (SystemClock.uptimeMillis() < diamSampai) {
            gambarKabar(c, diamTulisan, Color.argb(225, 165, 105, 20), atasKabar)
        }
        gambarTombol(c)
        gambarKartu(c)
    }

    /** Keterangan bangunan yang dipilih atau sedang direncanakan, di atas tombol aksi. */
    private fun gambarKartu(c: Canvas) {
        kartu.setEmpty()
        val b = gedungPilihan
        val jenis = rencana ?: b?.jenis ?: return
        val baris = ArrayList(jenis.keterangan)
        baris[1] = "Manfaat: ${baris[1]}"
        rencana?.let { r -> permainan.alasanTidakBisaBangun(r)?.let { baris.add("Belum bisa: $it") } }
        if (rencana == null && b != null && b.selesai && jenis.panen > 0f) {
            val pintu = when (b.kawanan?.pintu) {
                Pintu.TERBUKA -> " · pintu terbuka"
                Pintu.PULANG -> " · hewan sedang pulang"
                Pintu.TERTUTUP -> " · pintu tertutup"
                null -> ""
            }
            baris.add(if (b.kosong) "Sekarang kosong: pilih warga, ketuk untuk mengisi" else "Sisa ${b.isi} makanan$pintu")
        }
        if (rencana == null && b != null && permainan.butuhPekerja(b)) baris.add("Pekerja: ${permainan.pekerjaDi(b)}")
        val lebar = minOf(width - 16 * dp, 360 * dp)
        val tinggi = (30 + baris.size * 16) * dp
        val bawah = (aksi.minOfOrNull { it.kotak.top } ?: tombol[0].top) - 8 * dp
        kartu.set((width - lebar) / 2, bawah - tinggi, (width + lebar) / 2, bawah)
        Gaya.panel(c, lukis.cat, kartu, 10 * dp, dp)
        hud.tulis(c, jenis.nama, kartu.centerX(), kartu.top + 19 * dp, 14f, Gaya.EMAS, tebal = true)
        for ((i, isi) in baris.withIndex()) {
            hud.tulis(c, isi, kartu.centerX(), kartu.top + (36 + i * 16) * dp, 11f, Gaya.TEKS, lebar = lebar - 16 * dp)
        }
    }

    /** Tulisan kabar penting di kiri atas. */
    private fun gambarKabar(c: Canvas, isi: String, warna: Int, atas: Float) {
        lukis.cat.color = warna
        c.drawRoundRect(6 * dp, atas, 146 * dp, atas + 26 * dp, 13 * dp, 13 * dp, lukis.cat)
        hud.tulis(c, isi, 76 * dp, atas + 17 * dp, 12f, Color.WHITE, tebal = true)
    }

    private fun gambarHasil(c: Canvas, menang: Boolean) {
        lukis.cat.color = Color.argb(150, 0, 0, 0)
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), lukis.cat)
        val x = width / 2f
        val y = height / 2f
        val setengah = minOf(width / 2f - 16 * dp, 160 * dp)
        catHasil.set(x - setengah, y - 90 * dp, x + setengah, y + 90 * dp)
        Gaya.panel(c, lukis.cat, catHasil, 14 * dp, dp, Gaya.DASAR)
        lukis.tulisan.textSize = 28 * dp
        lukis.tulisan.color = if (menang) Color.rgb(233, 196, 106) else Color.rgb(235, 80, 60)
        c.drawText(if (menang) "MENANG!" else "KALAH", x, y - 42 * dp, lukis.tulisan)
        lukis.tulisan.textSize = 13 * dp
        lukis.tulisan.color = Color.WHITE
        val roboh = if (menang) permainan.kerajaanLawan.nama else permainan.kerajaan.nama
        c.drawText("Candi $roboh telah roboh · ${lamaMain(permainan.waktu)}", x, y - 12 * dp, lukis.tulisan)
        tombolLagi.set(x - setengah + 16 * dp, y + 16 * dp, x - 6 * dp, y + 66 * dp)
        tombolKePeta.set(x + 6 * dp, y + 16 * dp, x + setengah - 16 * dp, y + 66 * dp)
        for ((t, judul) in listOf(tombolLagi to "Main lagi", tombolKePeta to "Ke peta")) {
            hud.gambarTombol(c, t, Gaya.UTAMA)
            lukis.tulisan.textSize = 14 * dp
            c.drawText(judul, t.centerX(), t.centerY() + 5 * dp, lukis.tulisan)
        }
    }

    /** Belah ketupat tapak bangunan berpusat di petak (x, y). */
    private fun tapak(c: Canvas, x: Int, y: Int, r: Int, warna: Int, isi: Boolean) {
        val x0 = (x - r).toFloat(); val x1 = (x + r + 1).toFloat()
        val y0 = (y - r).toFloat(); val y1 = (y + r + 1).toFloat()
        jalurTapak.rewind()
        jalurTapak.moveTo(kamera.keLayarX(x0, y0), kamera.keLayarY(x0, y0))
        jalurTapak.lineTo(kamera.keLayarX(x1, y0), kamera.keLayarY(x1, y0))
        jalurTapak.lineTo(kamera.keLayarX(x1, y1), kamera.keLayarY(x1, y1))
        jalurTapak.lineTo(kamera.keLayarX(x0, y1), kamera.keLayarY(x0, y1))
        jalurTapak.close()
        lukis.cat.color = warna
        lukis.cat.style = if (isi) Paint.Style.FILL else Paint.Style.STROKE
        lukis.cat.strokeWidth = 2 * dp
        c.drawPath(jalurTapak, lukis.cat)
        lukis.cat.style = Paint.Style.FILL
    }

    private fun bilah(
        c: Canvas, x: Float, y: Float, bagian: Float,
        warna: Int = Color.rgb(120, 220, 90), setengah: Float = 24 * dp,
    ) {
        lukis.cat.color = Color.argb(180, 0, 0, 0)
        c.drawRect(x - setengah, y, x + setengah, y + 6 * dp, lukis.cat)
        lukis.cat.color = warna
        val kiri = x - setengah + dp
        c.drawRect(kiri, y + dp, kiri + 2 * (setengah - dp) * bagian.coerceIn(0f, 1f), y + 5 * dp, lukis.cat)
    }

    /** Sprite bangunan yang didirikan selama permainan. */
    private fun gambarGedung(b: Bangunan) = when {
        !b.selesai -> (b.kemajuan / b.jenis.lamaBangun * 3).toInt().coerceIn(0, 2).let {
            if (b.jenis.panen > 0f) gambar.lahan[it] else gambar.fondasi[it]
        }
        b.kosong -> gambar["${b.jenis.name.lowercase()}_kosong"]
        else -> gambarJadi(b.jenis, b.pihak, (b.x + b.y) and 1)
    }

    /** Bangunan kecil di sudut belakang kandang; null = bukan kandang. */
    private fun teduhan(jenis: JenisBangunan) = when (jenis.ternak) {
        Ternak.KERBAU -> gambar["teduhan"]
        Ternak.AYAM -> gambar["rumah_unggas"]
        Ternak.DOMBA -> gambar["teduh_domba"]
        null -> null
    }

    private fun gambarPasar(b: Bangunan, bagian: String): Gambar.Sprite {
        val kerajaan = (if (b.pihak == PEMAIN) permainan.kerajaan else permainan.kerajaanLawan).nama.lowercase()
        val zaman = if (b.pihak == PEMAIN) permainan.zaman else permainan.zamanLawan
        return gambar["pasar_${bagian}_${kerajaan}_${zaman.ordinal}"]
    }

    private fun gambarJadi(jenis: JenisBangunan, pihak: Int, ragam: Int): Gambar.Sprite {
        val kerajaan = (if (pihak == PEMAIN) permainan.kerajaan else permainan.kerajaanLawan).nama.lowercase()
        return when (jenis) {
            JenisBangunan.RUMAH -> gambar["rumah_${kerajaan}_$ragam"]
            JenisBangunan.LUMBUNG, JenisBangunan.BARAK ->
                gambar[jenis.name.lowercase() + if (kerajaan == "sriwijaya") "" else "_$kerajaan"]
            JenisBangunan.ISTANA -> {
                val zaman = if (pihak == PEMAIN) permainan.zaman else permainan.zamanLawan
                gambar["istana_${kerajaan}_${zaman.ordinal}"]
            }
            JenisBangunan.PASAR -> {
                val zaman = if (pihak == PEMAIN) permainan.zaman else permainan.zamanLawan
                gambar["pasar_${kerajaan}_${zaman.ordinal}"]
            }
            else -> gambar[jenis.name.lowercase()] // kebun, sawah, kandang
        }
    }

    /**
     * Digambar per diagonal dari belakang ke depan (x + y naik), sehingga benda
     * di depan menutupi yang di belakangnya.
     */
    private fun gambarDunia(c: Canvas) {
        c.drawColor(Color.rgb(38, 104, 142))
        val sk = kamera.skala
        val zoom = sk * 2 / Gambar.PETAK // dari piksel gambar ke layar
        tanah.gambar(c, kamera)

        // Rentang diagonal (x+y) dan selisih (x-y) yang terlihat, dengan ruang untuk benda tinggi.
        val tengahD = kamera.pusatX + kamera.pusatY
        val tengahS = kamera.pusatX - kamera.pusatY
        val dAwal = (tengahD - height / sk - 5).toInt().coerceAtLeast(0)
        val dAkhir = (tengahD + height / sk + 11).toInt().coerceAtMost(peta.lebar + peta.tinggi - 2)
        val sAwal = tengahS - width / 2f / sk - 5
        val sAkhir = tengahS + width / 2f / sk + 5

        // Riak di laut dan sungai.
        val jam = SystemClock.uptimeMillis()
        for (d in dAwal..dAkhir) {
            val xAwal = maxOf(0, d - peta.tinggi + 1, ((d + sAwal) / 2).toInt())
            val xAkhir = minOf(peta.lebar - 1, d, ((d + sAkhir) / 2).toInt() + 1)
            for (x in xAwal..xAkhir) {
                val y = d - x
                val m = peta.medan(x, y)
                if (m != Medan.LAUT && m != Medan.SUNGAI) continue
                val acak = Peta.acak(x + 3, y + 5)
                if (m == Medan.LAUT && acak % 3 != 0) continue
                val dx = 0.3f + (acak / 100 % 5) * 0.1f
                riak.tambah(
                    kamera.keLayarX(x + dx, y + 0.5f), kamera.keLayarY(x + dx, y + 0.5f),
                    acak, jam, sk * 0.22f, sk * 0.35f,
                )
            }
        }
        riak.gambar(c)

        gambarAlun(c, zoom)
        gambarJembatan(c, zoom)

        // Ladang rata dengan tanah: digambar paling dulu agar warga tampak di dalamnya.
        val semuaGedung = permainan.bangunan + permainan.bangunanMusuh
        // Yang didirikan selama permainan; bangunan awal digambar bersama benda peta.
        val didirikan = semuaGedung.filter { it.gambar == null && !it.runtuh }
        for (b in didirikan) if (b.jenis.panen > 0f) {
            sprite(c, gambarGedung(b), b.x + 0.5f, b.y + 0.5f, zoom)
        }

        // Lingkaran pilihan dan tapak bangunan digambar di tanah.
        for (w in permainan.warga) if (w.terpilih && !w.tidur) {
            val px = layarX(w)
            val py = kamera.keLayarY(w.x, w.y)
            lukis.cat.style = Paint.Style.STROKE
            lukis.cat.strokeWidth = 2 * dp
            lukis.cat.color = Color.rgb(255, 230, 120)
            c.drawOval(px - sk * 0.25f, py - sk * 0.12f, px + sk * 0.25f, py + sk * 0.12f, lukis.cat)
            lukis.cat.style = Paint.Style.FILL
        }
        gedungPilihan?.let { tapak(c, it.x, it.y, it.jenis.setengah, Color.rgb(255, 230, 120), false) }
        // Lingkaran merah pada sasaran unit terpilih.
        for (w in permainan.warga) if (w.terpilih) {
            val merah = Color.rgb(240, 80, 60)
            val u = w.incaran
            if (u != null) {
                val px = layarX(u)
                val py = kamera.keLayarY(u.x, u.y)
                lukis.cat.style = Paint.Style.STROKE
                lukis.cat.strokeWidth = 2 * dp
                lukis.cat.color = merah
                c.drawOval(px - sk * 0.25f, py - sk * 0.12f, px + sk * 0.25f, py + sk * 0.12f, lukis.cat)
                lukis.cat.style = Paint.Style.FILL
            } else w.incaranGedung?.let { tapak(c, it.x, it.y, it.setengahX, merah, false) }
        }

        // Puing dan jasad rata dengan tanah, jadi digambar sebelum yang berdiri.
        for (b in semuaGedung) if (b.runtuh) {
            // Puing hilang bila petaknya sudah dibangun lagi.
            if (permainan.bangunanDi(b.x, b.y) != null || permainan.bangunanMusuhDi(b.x, b.y) != null) continue
            val puing = gambar[if (b.jenis == JenisBangunan.CANDI) "puing" else "puing_rumah"]
            sprite(c, puing, b.x + 0.5f, b.y + 0.5f, zoom)
        }
        for (j in permainan.jenazah) {
            val r = if (j.pihak == PEMAIN) rupaSaya else rupaLawan
            val bingkai = ((Permainan.DETIK_JENAZAH - j.sisa) / 0.12f).toInt()
            // Memudar pada detik terakhir.
            catGambar.alpha = (j.sisa * 255).toInt().coerceIn(0, 255)
            val rebah = if (j.prajurit) r.rebahPrajurit else r.rebah
            val jasad = if (j.prajurit) r.jasadPrajurit else r.jasad
            sprite(c, if (bingkai < 3) rebah[bingkai.coerceAtLeast(0)][j.arah] else jasad[j.arah], j.x, j.y, zoom)
        }
        catGambar.alpha = 255

        urutanUnit.clear()
        urutanUnit.addAll(permainan.warga.filter { !it.tidur })
        urutanUnit.addAll(permainan.musuh.filter { !it.tidur })
        urutanUnit.sortWith(menurutLetak)

        urutanBenda.clear()
        // Bangunan awal yang sudah runtuh diganti puing.
        for (b in peta.benda) if (semuaGedung.none { it.runtuh && it.gambar == b.gambar }) {
            urutanBenda.add((b.x + b.y) to { sprite(c, gambar[b.gambar], b.x + 0.5f, b.y + 0.5f, zoom) })
        }
        for (b in didirikan) {
            if (b.jenis == JenisBangunan.PASAR && b.selesai) {
                // Hanya lantainya; lapak diurutkan bersama orang supaya pengunjung tampak di dalam.
                urutanBenda.add((b.x + b.y - 2) to { sprite(c, gambarPasar(b, "lantai"), b.x + 0.5f, b.y + 0.5f, zoom) })
            } else if (b.jenis.panen <= 0f) {
                urutanBenda.add((b.x + b.y) to { sprite(c, gambarGedung(b), b.x + 0.5f, b.y + 0.5f, zoom) })
            } else if (b.selesai) teduhan(b.jenis)?.let { s ->
                urutanBenda.add((b.x + b.y - 2) to { sprite(c, s, b.x + 0.5f, b.y + 0.5f, zoom) })
            }
        }
        urutanBenda.sortBy { it.first }

        urutanSela.clear()
        for (b in didirikan) if (b.selesai && b.jenis.berpagar) {
            pagarDepan(b.x, b.y, permainan.pintuTampak(b)) { s, x, y -> urutanSela.add((x + y) to { sprite(c, s, x, y, zoom) }) }
            if (!b.kosong) b.jenis.ternak?.let { ternak(c, b, it, zoom) }
        }
        for (b in didirikan) if (b.jenis == JenisBangunan.PASAR && b.selesai) for ((k, letak) in BAGIAN_PASAR.withIndex()) {
            val s = gambarPasar(b, "$k")
            val x = b.x + 0.5f + letak.first
            val y = b.y + 0.5f + letak.second
            urutanSela.add((x + y) to { sprite(c, s, x, y, zoom) })
        }
        // Sumur, obor batu, perempuan, dan anak-anak ikut diurutkan menurut letaknya.
        for (u in permainan.sumur) urutanSela.add((u.x + u.y + 1f) to { sprite(c, gambar[if (u.kotor) "sumur_kotor" else "sumur"], u.x + 0.5f, u.y + 0.5f, zoom) })
        for (o in permainan.obor) urutanSela.add((o.x + o.y) to { sprite(c, gambar[if (o.kecil) "obor_alun" else "obor_batu"], o.x, o.y, zoom) })
        // Tugu di tengah alun-alun dan hiasan di tepi serta sudutnya, berganti tiap zaman.
        for (a in permainan.alun) {
            val kerajaan = (if (a.pihak == PEMAIN) permainan.kerajaan else permainan.kerajaanLawan).nama.lowercase()
            if (a.pihak != PEMAIN && permainan.kesulitan.tanpaMusuh) continue
            val zaman = permainan.zamanPihak(a.pihak).ordinal
            // Letak dihitung dari tengah lapangan.
            fun hias(nama: String, dx: Float, dy: Float) {
                val s = gambar[nama]
                val x = a.x + a.lebar / 2f + dx
                val y = a.y + a.tinggi / 2f + dy
                urutanSela.add((x + y) to { sprite(c, s, x, y, zoom) })
            }
            // Candi di sisi -x (belakang lapangan); gapura di sisi +x.
            hias("tugu_${kerajaan}_$zaman", 0.5f, 0f)
            hias("beringin_alun", -1.45f, -2.05f)
            hias("balai_alun_${kerajaan}_$zaman", 1.45f, -2.0f)
            hias("tabuh_alun_$zaman", -1.35f, 2.05f)
            hias("payung_alun_${kerajaan}_$zaman", 1.35f, 2.05f)
            hias("gapura_alun_$zaman", 1.95f, -0.68f)
            hias("gapura_alun_$zaman", 1.95f, 0.68f)
            for (dy in floatArrayOf(-2.4f, 2.4f)) hias("panji_alun_${kerajaan}_$zaman", 0f, dy)
        }
        for (i in permainan.insan) if (!i.tidur) urutanSela.add(
            (i.x + i.y) to { orang(c, rupaInsan(i), i.x, i.y, zoom, if (i.jenis == Jiwa.ANAK) 0.17f else 0.28f, i.arah) },
        )
        urutanSela.sortBy { it.first }
        var sela = 0

        var iu = 0
        var ib = 0
        for (d in 0..peta.lebar + peta.tinggi - 2) {
            while (ib < urutanBenda.size && urutanBenda[ib].first == d) urutanBenda[ib++].second()
            if (d in dAwal..dAkhir) {
                val xAwal = maxOf(0, d - peta.tinggi + 1, ((d + sAwal) / 2).toInt())
                val xAkhir = minOf(peta.lebar - 1, d, ((d + sAkhir) / 2).toInt() + 1)
                for (x in xAwal..xAkhir) tumbuhan(c, x, d - x, zoom)
            }
            while (true) {
                val unit = if (iu < urutanUnit.size) urutanUnit[iu].x + urutanUnit[iu].y else Float.MAX_VALUE
                val lain = if (sela < urutanSela.size) urutanSela[sela].first else Float.MAX_VALUE
                if (minOf(unit, lain) >= d + 2f) break
                if (lain < unit) {
                    urutanSela[sela++].second()
                    continue
                }
                val w = urutanUnit[iu++]
                if (w.kena > 0f) catGambar.colorFilter = kedip
                orang(c, rupa(w), w.x, w.y, zoom, TENGGELAM, w.arah)
                catGambar.colorFilter = null
            }
        }

        // Bayangan tembus: unit sendiri tetap terlihat di balik pohon, gunung, atau bangunan.
        catGambar.alpha = 100
        for (w in permainan.warga) if (!w.tidur) orang(c, rupa(w), w.x, w.y, zoom, TENGGELAM, w.arah)
        catGambar.alpha = 255

        // Malam: dunia diredupkan; tulisan dan bilah di atasnya tetap terang.
        val gelap = permainan.gelap
        if (gelap > 0f) c.drawColor(Color.argb((gelap * 125).toInt(), 8, 16, 58))
        gambarApi(c)

        // Letak bangunan yang sedang direncanakan.
        rencana?.let { j ->
            val boleh = permainan.bisaBangun(j, rencanaX, rencanaY)
            tapak(c, rencanaX, rencanaY, j.setengah, if (boleh) Color.argb(110, 90, 230, 90) else Color.argb(130, 230, 70, 60), true)
            catGambar.alpha = 150
            val s = gambarJadi(j, PEMAIN, 0)
            sprite(c, s, rencanaX + 0.5f, rencanaY + 0.5f, zoom)
            teduhan(j)?.let { sprite(c, it, rencanaX + 0.5f, rencanaY + 0.5f, zoom) }
            if (j.berpagar) pagarDepan(rencanaX, rencanaY, true) { p, x, y -> sprite(c, p, x, y, zoom) }
            catGambar.alpha = 255
        }

        // Kemajuan bangun dan latih.
        for (b in permainan.bangunan) {
            val px = kamera.keLayarX(b.x + 0.5f, b.y + 0.5f)
            val py = kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * 2f
            if (!b.selesai) bilah(c, px, py, b.kemajuan / b.jenis.lamaBangun)
            if (b.sedangDiisi) bilah(c, px, py, b.kemajuanIsi / b.jenis.lamaIsiUlang)
            else if (b.selesai && b.kosong) teks(c, "Kosong", px, py, Color.rgb(255, 230, 120))
            val l = b.latihan
            if (l != null && b.antrean > 0) {
                bilah(c, px, py, b.lamaLatih / l.lama)
                teks(c, "${b.antrean} ${l.nama}", px, py - 4 * dp, Color.WHITE)
            }
        }

        // Penelitian zaman tampak di atas candi.
        if (permainan.sedangNaikZaman) {
            val c0 = permainan.candi
            val px = kamera.keLayarX(c0.x + 0.5f, c0.y + 0.5f)
            val py = kamera.keLayarY(c0.x + 0.5f, c0.y + 0.5f) - sk * 2f - 28 * dp
            bilah(c, px, py, permainan.kemajuanZaman, Color.rgb(255, 210, 90))
            teks(c, "Zaman ${permainan.zamanBerikutnya?.nama}", px, py - 4 * dp, Color.rgb(255, 230, 120))
        }

        // Kemajuan bangunan lawan yang sedang didirikan.
        for (b in permainan.bangunanMusuh) if (!b.selesai && !b.runtuh) {
            bilah(c, kamera.keLayarX(b.x + 0.5f, b.y + 0.5f), kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * 2f,
                b.kemajuan / b.jenis.lamaBangun, Color.rgb(235, 140, 60))
        }

        // Bilah nyawa: unit yang terluka atau terpilih, dan bangunan yang rusak.
        val hijau = Color.rgb(120, 220, 90)
        val merahLawan = Color.rgb(235, 80, 60)
        for (w in urutanUnit) if (!w.tidur && (w.nyawa < w.nyawaPenuh || w.terpilih)) {
            bilah(c, layarX(w), kamera.keLayarY(w.x, w.y) - sk * 0.68f - 12 * dp,
                w.nyawa.toFloat() / w.nyawaPenuh, if (w.pihak == PEMAIN) hijau else merahLawan, 11 * dp)
        }
        for (b in semuaGedung) if (!b.runtuh && b.nyawa < b.jenis.nyawa) {
            val tinggi = when (b.jenis) { JenisBangunan.CANDI -> 3.2f; JenisBangunan.ISTANA -> 2.8f; else -> 1.8f }
            bilah(c, kamera.keLayarX(b.x + 0.5f, b.y + 0.5f), kamera.keLayarY(b.x + 0.5f, b.y + 0.5f) - sk * tinggi,
                b.nyawa.toFloat() / b.jenis.nyawa, if (b.pihak == PEMAIN) hijau else merahLawan, 24 * dp)
        }

        // Tulisan hasil yang naik saat muatan ditaruh.
        for (w in permainan.warga) if (w.lamaTaruh > 0f) {
            val jenis = w.jenisMuatan ?: continue
            val naik = 0.9f + w.lamaTaruh / Permainan.DETIK_TARUH * 0.7f
            teks(c, "+${w.muatan} ${when (asal(w)?.ternak) { null -> namaSumber(jenis); Ternak.AYAM -> "Telur"; else -> "Daging" }}", layarX(w), kamera.keLayarY(w.x, w.y) - sk * naik, Color.rgb(255, 230, 120))
        }

        // Penanda kecil di atas unit terpilih.
        lukis.cat.color = Color.rgb(255, 230, 120)
        for (w in permainan.warga) if (w.terpilih && !w.tidur) {
            val px = layarX(w)
            val py = kamera.keLayarY(w.x, w.y) - sk * 0.68f
            lukis.segitiga(c, px - 4 * dp, py - 6 * dp, px + 4 * dp, py - 6 * dp, px, py)
        }
        for (k in peta.kerajaan) {
            if (permainan.kesulitan.tanpaMusuh && k.nama != permainan.kerajaan.nama) continue
            teks(c, k.nama, kamera.keLayarX(k.x, k.y), kamera.keLayarY(k.x, k.y) - sk * 3.8f, Color.WHITE)
        }
    }

    private fun rupaInsan(i: Insan): Gambar.Sprite {
        val r = if (i.pihak == PEMAIN) rupaSaya else rupaLawan
        val jalan = if (i.berjalan) 1 + (i.tempuh * 14f).toInt() % 8 else 0
        val kerja = (i.lama * 6f).toInt() % 4
        return when {
            i.jenis == Jiwa.ANAK -> if (permainan.insan.indexOf(i) % 2 == 1) {
                if (i.kegiatan == Kegiatan.BERMAIN) r.mainPutri[kerja][i.arah] else r.anakPutri[jalan][i.arah]
            } else if (i.kegiatan == Kegiatan.BERMAIN) r.main[kerja][i.arah] else r.anak[jalan][i.arah]
            i.membawaAir -> r.air[jalan][i.arah]
            i.kegiatan == Kegiatan.MENIMBA -> r.timba[kerja][i.arah]
            i.kegiatan == Kegiatan.MENCUCI -> r.cuci[kerja][i.arah]
            i.kegiatan == Kegiatan.MENYAPU -> r.sapu[kerja][i.arah]
            else -> r.perempuan[jalan][i.arah]
        }
    }

    /** Lantai alun-alun menurut zaman, digambar paling bawah. */
    private fun gambarAlun(c: Canvas, zoom: Float) {
        for (a in permainan.alun) {
            if (a.pihak != PEMAIN && permainan.kesulitan.tanpaMusuh) continue
            val zaman = permainan.zamanPihak(a.pihak).ordinal
            sprite(c, gambar["lantai_alun_$zaman"], a.x + a.lebar / 2f, a.y + a.tinggi / 2f, zoom)
        }
    }

    /**
     * Jembatan kayu di petak jalan yang berada di sungai, dari yang paling belakang: petak yang
     * tersambung ke dua arah memakai satu gambar melengkung, selain itu disusun dari separuh ruas.
     * Jalan di darat sudah tergambar di [tanah].
     */
    /** Bendera titik kumpul barak yang sedang dipilih. */
    private fun gambarTitikKumpul(c: Canvas) {
        val t = gedungPilihan?.titikKumpul ?: return
        if (t < 0) return
        val sk = kamera.skala
        val x = kamera.keLayarX(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f)
        val y = kamera.keLayarY(t % peta.lebar + 0.5f, t / peta.lebar + 0.5f)
        lukis.cat.color = Color.rgb(90, 60, 35)
        c.drawRect(x - sk * 0.03f, y - sk * 1.1f, x + sk * 0.03f, y, lukis.cat)
        lukis.cat.color = Color.rgb(233, 196, 106)
        lintasanBendera.rewind()
        lintasanBendera.moveTo(x, y - sk * 1.1f)
        lintasanBendera.lineTo(x + sk * 0.55f, y - sk * 0.92f)
        lintasanBendera.lineTo(x, y - sk * 0.74f)
        lintasanBendera.close()
        c.drawPath(lintasanBendera, lukis.cat)
    }

    /** Sapu di tangan tukang yang sedang menyapu, dan balon obrolan di atas yang mengobrol. */
    private fun gambarKehidupan(c: Canvas) {
        val sk = kamera.skala
        val jam = SystemClock.uptimeMillis()
        for (w in permainan.warga + permainan.musuh) if (w.menyapu && !w.tidur) {
            val x = layarX(w)
            val y = kamera.keLayarY(w.x, w.y)
            val ayun = kotlin.math.sin(jam / 160f) * sk * 0.14f
            lukis.cat.strokeWidth = sk * 0.035f
            lukis.cat.color = Color.rgb(120, 84, 46)
            c.drawLine(x + sk * 0.05f, y - sk * 0.3f, x + sk * 0.2f + ayun, y - sk * 0.02f, lukis.cat)
            lukis.cat.color = Color.rgb(196, 164, 96)
            for (k in -2..2) c.drawLine(x + sk * 0.2f + ayun, y - sk * 0.02f, x + sk * (0.2f + k * 0.045f) + ayun, y + sk * 0.09f, lukis.cat)
        }
        for ((n, o) in permainan.yangMengobrol().withIndex()) {
            // Bergantian bicara.
            if ((jam / 900 + n) % 2 != 0L) continue
            val x = kamera.keLayarX(o.first, o.second)
            val y = kamera.keLayarY(o.first, o.second) - sk * 0.72f
            lukis.cat.color = Color.argb(225, 250, 246, 232)
            c.drawRoundRect(x - sk * 0.16f, y - sk * 0.09f, x + sk * 0.16f, y + sk * 0.09f, sk * 0.09f, sk * 0.09f, lukis.cat)
            lukis.cat.color = Color.rgb(90, 70, 50)
            for (k in -1..1) c.drawCircle(x + k * sk * 0.08f, y, sk * 0.024f, lukis.cat)
        }
    }

    private fun gambarJembatan(c: Canvas, zoom: Float) {
        val potret = tanah.potret
        for (t in potret.jembatan) {
            val x = t % peta.lebar
            val y = t / peta.lebar
            val arah = potret.arah(x, y)
            val utuh = if (arah.size == 2) gambar.jembatanLengkung[arah[0]][arah[1]] else null
            if (utuh != null) {
                sprite(c, utuh, x + 0.5f, y + 0.5f, zoom)
                continue
            }
            for (d in URUTAN_JEMBATAN) if (d in arah) sprite(c, gambar.jembatan[d], x + 0.5f, y + 0.5f, zoom)
        }
    }

    /** Api obor batu dan obor peronda, digambar sesudah gelap supaya menyala. */
    private fun gambarApi(c: Canvas) {
        val sk = kamera.skala
        val jam = SystemClock.uptimeMillis()
        fun api(x: Float, y: Float, tinggi: Float, benih: Int) {
            val px = kamera.keLayarX(x, y)
            val py = kamera.keLayarY(x, y) - sk * 1.22f * tinggi
            if (px < -sk * 2 || px > width + sk * 2 || py < -sk * 2 || py > height + sk * 2) return
            val kedipan = 1f + 0.12f * kotlin.math.sin(jam / 90f + benih * 2.3f)
            c.save()
            c.translate(px, py)
            c.scale(sk * 0.6f * kedipan, sk * 0.6f * kedipan)
            catCahaya.alpha = (20 + 35 * permainan.gelap).toInt()
            c.drawCircle(0f, 0f, 1f, catCahaya)
            c.restore()
            lukis.cat.color = Color.rgb(222, 118, 40)
            c.drawOval(px - sk * 0.05f, py - sk * 0.12f * kedipan, px + sk * 0.05f, py + sk * 0.02f, lukis.cat)
            lukis.cat.color = Color.rgb(240, 196, 92)
            c.drawOval(px - sk * 0.024f, py - sk * 0.06f * kedipan, px + sk * 0.024f, py + sk * 0.01f, lukis.cat)
        }
        for ((i, o) in permainan.obor.withIndex()) if (o.nyala) api(o.x, o.y, if (o.kecil) 0.19f else 0.3f, i)
        for ((i, w) in (permainan.warga + permainan.musuh).withIndex()) if (w.meronda && !w.tidur) {
            // Ujung obor di tangan kanan, ikut arah hadap.
            val sudut = w.arah * (Math.PI / 4).toFloat()
            val cs = kotlin.math.cos(sudut)
            val sn = kotlin.math.sin(sudut)
            // Yang berenang lebih rendah, apinya ikut turun.
            val tinggi = if (diSungai(w.x, w.y)) 0.53f - TENGGELAM / 1.22f else 0.53f
            api(w.x + 0.12f * cs + 0.13f * sn, w.y + 0.12f * sn - 0.13f * cs, tinggi, i + 7)
        }
    }

    private fun teks(c: Canvas, isi: String, x: Float, y: Float, warna: Int) {
        lukis.tulisan.textSize = 13 * dp
        lukis.tulisan.color = warna
        lukis.tulisan.setShadowLayer(3 * dp, 0f, 0f, Color.BLACK)
        c.drawText(isi, x, y, lukis.tulisan)
        lukis.tulisan.clearShadowLayer()
    }

    /** Asal muatan makanan; muatan dari simpanan lama dikira dari ladang yang digarap. */
    private fun asal(w: Warga) =
        if (w.jenisMuatan == Sumber.MAKANAN) w.asalMuatan ?: w.ladang?.jenis else null

    /** Gambar unit menurut yang sedang dilakukannya. */
    /** Potongan pagar di sisi depan ladang; pintunya di tengah sisi +x. */
    private inline fun pagarDepan(bx: Int, by: Int, terbuka: Boolean, aksi: (Gambar.Sprite, Float, Float) -> Unit) {
        for (i in -1..1) {
            aksi(gambar[if (i != 0) "pagar_kx" else if (terbuka) "pagar_pintu" else "pagar_pintu_tutup"], bx + 0.5f + 1.45f, by + 0.5f + i * 0.967f)
            aksi(gambar["pagar_ky"], bx + 0.5f + i * 0.967f, by + 0.5f + 1.45f)
        }
    }

    private fun ternak(c: Canvas, b: Bangunan, hewan: Ternak, zoom: Float) {
        val (jalan, makan) = when (hewan) {
            Ternak.KERBAU -> gambar.kerbauJalan to gambar.kerbauMakan
            Ternak.AYAM -> gambar.ayamJalan to gambar.ayamMakan
            Ternak.DOMBA -> gambar.dombaJalan to gambar.dombaMakan
        }
        // Ayam mematuk lebih cepat daripada kerbau dan domba mengunyah.
        val langkah = if (hewan == Ternak.AYAM) 10f else 7f
        val suap = if (hewan == Ternak.AYAM) 7f else 3f
        for (k in b.kawanan?.ekor ?: return) {
            val x = b.x + 0.5f + k.dx
            val y = b.y + 0.5f + k.dy
            val deret = if (k.berjalan) jalan else makan
            val s = deret[(k.lama * if (k.berjalan) langkah else suap).toInt() % deret.size][k.arah]
            urutanSela.add((x + y) to { sprite(c, s, x, y, zoom) })
        }
    }

    private fun rupa(w: Warga): Gambar.Sprite {
        val r = if (w.pihak == PEMAIN) rupaSaya else rupaLawan
        val jalan = if (w.berjalan) 1 + (w.tempuh * 14f).toInt() % 8 else 0
        if (w.menyerang) {
            // Bingkai 0 = hantaman, tepat saat lamaSerang kembali ke nol dan lawan terluka.
            val f = (w.lamaSerang / Permainan.JEDA_SERANG * 12).toInt().coerceIn(0, 11)
            return (if (w.prajurit) r.serang else if (w.pegawai) r.pegawaiPukul else r.pukul)[f][w.arah]
        }
        if (w.prajurit) return r.prajurit[jalan][w.arah]
        if (w.tukang) {
            return if (w.membangun) r.gali[(w.lamaKerja * 10f).toInt() % 8][w.arah] else r.tukang[jalan][w.arah]
        }
        // Buku catatan hanya dibuka saat menagih pajak.
        if (w.pegawai && w.lamaTagih > 0f && !w.siaga && !w.berjalan) return r.tagih[w.arah]
        // Pedang dicabut saat menghadang lawan; selain itu obor di malam hari.
        if (w.pegawai) return (if (w.siaga) r.siaga else if (w.meronda) r.pegawaiObor else r.pegawai)[jalan][w.arah]
        val muatan = w.jenisMuatan?.takeIf { w.muatan > 0 }
        val kerja = (w.lamaKerja * 12f).toInt() % 8
        if (w.meronda) return r.ronda[jalan][w.arah]
        if (w.urusPintu != null && !w.inginBuka) {
            return if (w.berjalan) r.gembala[jalan][w.arah]
            else r.halau[(SystemClock.uptimeMillis() / 170 % 4).toInt()][w.arah]
        }
        // Isi keranjang mengikuti asal muatannya.
        val ternak = asal(w)?.ternak
        val bawa = if (ternak == null) muatan?.let { r.bawa[it.ordinal] }
        else if (ternak == Ternak.AYAM) r.bawaTelur else r.bawaDaging
        val taruh = if (ternak == null) muatan?.let { r.taruh[it.ordinal] }
        else if (ternak == Ternak.AYAM) r.taruhTelur else r.taruhDaging
        return when {
            muatan != null && w.lamaTaruh > 0f ->
                taruh!![(w.lamaTaruh / Permainan.DETIK_TARUH * 3).toInt().coerceIn(0, 2)][w.arah]
            // Mengisi ulang: mencangkul kebun dan sawah, memberi pakan di kandang.
            w.membangun && w.ladang?.kosong == true ->
                (if (w.ladang?.jenis?.ternak != null) r.petik else r.tambang)[kerja][w.arah]
            w.membangun -> r.bangun[kerja][w.arah]
            w.bekerja -> when (
                if (w.bersihkan < 0) w.tugas
                else peta.tunasDi(w.bersihkan % peta.lebar, w.bersihkan / peta.lebar)?.let {
                    if (it == Sumber.KAYU) Sumber.KAYU else Sumber.MAKANAN
                }
            ) {
                Sumber.KAYU -> r.tebang
                Sumber.MAKANAN -> r.petik
                else -> r.tambang
            }[kerja][w.arah]
            muatan != null -> bawa!![jalan][w.arah]
            else -> r.warga[jalan][w.arah]
        }
    }

    private fun tumbuhan(c: Canvas, x: Int, y: Int, zoom: Float) {
        val medan = peta.medan(x, y)
        val sumber = peta.sumberDi(x, y)
        if (sumber == null) {
            // Di jalan tidak ada tunggul, semak, atau kelapa.
            if (y * peta.lebar + x in permainan.jalanTanah) return
            val tunas = peta.tunasDi(x, y)
            if (tunas != null) {
                if (!peta.adaBangunan(x, y)) {
                    sprite(c, gambar[if (tunas == Sumber.KAYU) "tunas" else "semak_kosong"], x + 0.5f, y + 0.5f, zoom)
                }
                return
            }
            if (medan != Medan.PANTAI) return
        }
        val acak = Peta.acak(x + 7, y + 13)
        val ragam = acak / 100
        val s = when {
            // Tiap petak gunung tampak sebagai sumber: puncak besar berselang-seling bongkahan.
            medan == Medan.GUNUNG -> {
                val emas = sumber == Sumber.EMAS
                if ((x + y) % 2 == 0 && acak % 100 < 80) {
                    (if (emas) gambar.gunungEmas else gambar.gunung).let { it[ragam % it.size] }
                } else (if (emas) gambar.emas else gambar.batu)[ragam % 3]
            }
            sumber == Sumber.MAKANAN -> gambar.semak[ragam % gambar.semak.size]
            sumber == Sumber.EMAS -> gambar.emas[ragam % gambar.emas.size]
            sumber == Sumber.BATU -> gambar.batu[ragam % gambar.batu.size]
            sumber == Sumber.KAYU -> gambar.pohon[ragam % gambar.pohon.size]
            acak % 100 < 18 -> gambar.kelapa[ragam % gambar.kelapa.size]
            else -> return
        }
        // Digeser sedikit dari tengah petak (tetap untuk petak yang sama) supaya tidak berbaris kaku.
        val gx = if (medan == Medan.GUNUNG) 0f else (acak / 7 % 25 - 12) / 100f
        val gy = if (medan == Medan.GUNUNG) 0f else (acak / 181 % 25 - 12) / 100f
        sprite(c, s, x + 0.5f + gx, y + 0.5f + gy, zoom)
    }

    private fun diSungai(x: Float, y: Float) = peta.medan(x.toInt(), y.toInt()) == Medan.SUNGAI &&
        y.toInt() * peta.lebar + x.toInt() !in permainan.jalanTanah

    /** Sprite orang; di sungai hanya bagian atas badan yang tampak, dengan riak dan cipratan kayuhan. */
    private fun orang(c: Canvas, s: Gambar.Sprite, x: Float, y: Float, zoom: Float, tenggelam: Float, benih: Int) {
        if (!diSungai(x, y)) return sprite(c, s, x, y, zoom)
        val sk = kamera.skala
        val px = kamera.keLayarX(x, y)
        val muka = kamera.keLayarY(x, y) - sk * 0.04f
        val ayun = kotlin.math.sin(SystemClock.uptimeMillis() / 180f + benih)
        c.save()
        c.clipRect(0f, 0f, width.toFloat(), muka)
        c.translate(0f, sk * (tenggelam + 0.015f * ayun))
        sprite(c, s, x, y, zoom)
        c.restore()
        catRiak.strokeWidth = sk * 0.025f
        for ((jari, pekat) in listOf(0.16f to 190, 0.27f to 90)) {
            val r = sk * (jari + 0.02f * ayun)
            catRiak.alpha = pekat
            c.drawOval(px - r, muka - r * 0.42f, px + r, muka + r * 0.42f, catRiak)
        }
        // Cipratan bergantian kiri dan kanan mengikuti kayuhan.
        val sisi = if (ayun > 0f) 1f else -1f
        catRiak.alpha = (220 * abs(ayun)).toInt()
        c.drawCircle(px + sisi * sk * 0.17f, muka - sk * 0.04f, sk * 0.022f, catRiak)
        c.drawCircle(px + sisi * sk * 0.23f, muka, sk * 0.014f, catRiak)
    }

    private fun sprite(c: Canvas, s: Gambar.Sprite, x: Float, y: Float, zoom: Float) {
        val kiri = kamera.keLayarX(x, y) - s.jangkarX * zoom
        val atas = kamera.keLayarY(x, y) - s.jangkarY * zoom
        kotak.set(kiri, atas, kiri + s.lebar * zoom, atas + s.tinggi * zoom)
        if (kotak.right < 0 || kotak.left > width || kotak.bottom < 0 || kotak.top > height) return
        val bitmap = s.bitmap
        val isi = s.isi
        val skalaX = s.lebar * zoom / bitmap.width
        val skalaY = s.tinggi * zoom / bitmap.height
        kotak.set(kiri + isi.left * skalaX, atas + isi.top * skalaY, kiri + isi.right * skalaX, atas + isi.bottom * skalaY)
        c.drawBitmap(bitmap, isi, kotak, catGambar)
    }

    private fun gambarAtas(c: Canvas) {
        val stok = Sumber.values().map { if (permainan.sumberTakTerbatas) "∞" else permainan.stok(it).toString() } +
            "${permainan.penduduknya}/${permainan.kapasitas}"
        val paruh = if (permainan.malam) "malam" else "siang"
        hud.gambarAtas(
            c, width.toFloat(), atasAman,
            Hud.Isi(
                stok, jamHari(permainan.waktu), paruh,
                permainan.kerajaan.nama, permainan.zaman.nama, permainan.kekuatan(PEMAIN),
                if (permainan.kesulitan.tanpaMusuh) "" else permainan.kerajaanLawan.nama,
                permainan.zamanLawan.nama, permainan.kekuatan(MUSUH),
            ),
        )
        hud.gambarKecepatan(c, kecepatan, lamaMain(permainan.waktu))
        // Pesan memudar sesudah beberapa detik, kecuali selagi menaruh bangunan.
        val umur = SystemClock.uptimeMillis() - pesanSejak
        val pekat = if (rencana != null) 1f else ((4500 - umur) / 500f).coerceIn(0f, 1f)
        hud.gambarPesan(c, width.toFloat(), pesan, pekat)
    }

    private fun gambarTombol(c: Canvas) {
        // Saat tombol sedang ditekan, daftar lama dipertahankan supaya lepasnya kena tombol yang sama.
        if (sentuhan != Sentuhan.TOMBOL) aksi = susunAksi()
        val bergambar = aksi.any { it.ikon.isNotEmpty() }
        hud.tataTombol(width.toFloat(), height.toFloat(), tombol, aksi.map { it.kotak }, bergambar)
        for (i in namaTombol.indices) {
            val t = tombol[i]
            hud.gambarTombol(c, t, if (i == 3 && modeBlok) Gaya.UTAMA else Gaya.PANEL)
            hud.tulis(c, namaTombol[i], t.centerX(), t.centerY() + 4.5f * dp, 13f, Gaya.TEKS, lebar = t.width() - 4 * dp)
        }
        for (a in aksi) {
            val r = a.kotak
            val lebar = r.width() - 6 * dp
            hud.gambarTombol(c, r, if (a.aktif) (if (bergambar) Gaya.TOMBOL else Gaya.UTAMA) else Gaya.MATI)
            if (bergambar) {
                // Pudar = bahannya belum cukup.
                catGambar.alpha = if (a.aktif) 255 else 110
                if (a.ikon.isNotEmpty()) {
                    gambarIkon(c, a.ikon, RectF(r.left + 4 * dp, r.top + 3 * dp, r.right - 4 * dp, r.bottom - 15 * dp))
                }
                catGambar.alpha = 255
                val y = if (a.ikon.isEmpty()) r.centerY() + 4 * dp else r.bottom - 5 * dp
                hud.tulis(c, a.judul, r.centerX(), y, 10f, if (a.aktif) Gaya.TEKS else Gaya.REDUP, lebar = lebar)
            } else {
                hud.tulis(c, a.judul, r.centerX(), r.centerY() - 2 * dp, 13f, Gaya.TEKS, lebar = lebar, tebal = true)
                hud.tulis(c, a.rincian, r.centerX(), r.centerY() + 14 * dp, 10f, Gaya.TEKS, lebar = lebar)
            }
        }
    }

    private companion object {
        /** Titik urut bagian pasar, sama dengan BAGIAN_PASAR di tools/buat_gambar.py. */
        private val BAGIAN_PASAR = listOf(
            -0.6f to -1.0f, 0.8f to -1.0f, -1.0f to 0.2f, 0.1f to 0.85f, 0.92f to 0.15f,
            -0.85f to 1.1f, 1.05f to 1.0f, -0.5f to -0.55f, -0.55f to 0.2f, 0.08f to 0.35f,
        )
        /** Lama kabar di kiri atas tampak, dalam milidetik. */
        const val LAMA_KABAR = 6000L
        /** Bagian badan yang terendam saat berenang, dalam satuan setengah lebar petak. */
        const val TENGGELAM = 0.3f
        /** Urutan menggambar ruas jembatan: arah yang di belakang dulu. */
        val URUTAN_JEMBATAN = PotretJalan.ARAH.indices.sortedBy { PotretJalan.ARAH[it].first + PotretJalan.ARAH[it].second }
    }
}
