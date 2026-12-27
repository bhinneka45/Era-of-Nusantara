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
import id.aon.inti.pulihkan
import id.aon.inti.simpan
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
    internal val gambar: Gambar,
    internal val suara: Suara,
    pilihan: Int,
    kesulitan: Kesulitan,
    internal val menu: () -> Unit,
    internal val keluar: () -> Unit,
    internal val mainLagi: () -> Unit,
) : View(context) {
    internal enum class Sentuhan { TIDAK, TUNGGU, GESER, KOTAK, TARIK, DUA, TOMBOL, MINIMAP, SERET }

    val permainan = Permainan(Sumatera.buat(), pilihan = pilihan, cerdas = true, kesulitan = kesulitan, bantuOtomatis = true)
    internal val peta = permainan.peta
    internal val kamera = KameraIso(peta.lebar, peta.tinggi)
    internal val rupaSaya = gambar.rupa(permainan.kerajaan.nama)
    internal val rupaLawan = gambar.rupa(permainan.kerajaanLawan.nama)
    internal val catHasil = RectF()
    internal val tombolLagi = RectF()
    internal val tombolKePeta = RectF()
    internal val tanah = LapisTanah(peta, gambar, permainan::potretJalan) { postInvalidateOnAnimation() }
    internal val lintasanBendera = Path()
    internal val catGambar = Paint(Paint.FILTER_BITMAP_FLAG)
    /** Kilatan pada unit yang baru terkena pukulan. */
    internal val kedip = LightingColorFilter(Color.WHITE, Color.rgb(90, 40, 30))
    internal val kotak = RectF()
    internal val jalurTapak = Path()
    internal val dp = resources.displayMetrics.density
    internal val lukis = Lukis(dp)
    internal val minimap = Minimap(permainan, dp, lukis)
    internal val riak = Riak(dp)
    internal val geserMin = ViewConfiguration.get(context).scaledTouchSlop

    internal var sentuhan = Sentuhan.TIDAK
    internal var awalX = 0f
    internal var awalY = 0f
    internal var kiniX = 0f
    internal var kiniY = 0f
    internal var modeBlok = false
    internal var sudahDiatur = false
    internal var kameraAwal: FloatArray? = null
    internal var waktu = 0L
    internal var atasAman = 0f
    internal var dewasaSampai = 0L
    internal var diamSampai = 0L
    internal var diamTulisan = ""
    internal var pesanSejak = SystemClock.uptimeMillis()
    internal var pesan = "Ketuk warga, atau tahan lalu seret untuk memilih banyak"
        set(nilai) {
            field = nilai
            pesanSejak = SystemClock.uptimeMillis()
        }

    internal val hud = Hud(dp, lukis)
    internal val namaTombol = listOf("Semua", "Warga", "Prajurit", "Blok", "Batal")
    internal val beruntun = KetukBeruntun()
    /** Barak yang menunggu pemain mengetuk letak titik kumpulnya. */
    internal var aturTitik: Bangunan? = null
    internal val tombol = List(namaTombol.size) { RectF() }

    /** Tombol baris atas, isinya mengikuti yang sedang dipilih. */
    /** Satu gambar penyusun ikon, digeser [x], [y] petak dari pusat bangunan. */
    internal class Lapis(val gambar: Gambar.Sprite, val x: Float = 0f, val y: Float = 0f)

    /** [ikon] tidak kosong = tombol bergambar: hanya gambar dan [judul]. */
    internal class Aksi(
        val judul: String,
        val rincian: String,
        val aktif: Boolean,
        val ikon: List<Lapis> = emptyList(),
        val jalankan: () -> Unit,
    ) {
        val kotak = RectF()
    }
    internal var aksi = emptyList<Aksi>()
    internal var aksiDitekan: Aksi? = null

    internal var rencana: JenisBangunan? = null
    /** Tombol Peternakan sedang terbuka: tampilkan pilihan kandang. */
    internal var pilihKandang = false
    internal var rencanaX = 0
    internal var rencanaY = 0
    internal var gedungPilihan: Bangunan? = null
    internal var pasarBeli = false
    /** Bangunan yang tombol bongkarnya sudah ditekan sekali. */
    internal var mauBongkar: Bangunan? = null

    /** Bangunan yang sedang dicarikan letak baru. */
    internal var dipindah: Bangunan? = null
    /** Jenis pada rancangan yang sedang tampil: bangunan baru atau yang dipindahkan. */
    internal val jenisRancangan get() = dipindah?.jenis ?: rencana
    /** Sentuhan ini dimulai di atas rancangan, jadi gerakannya menyeret rancangan. */
    internal var bisaSeret = false
    private var seretX = 0f
    private var seretY = 0f

    internal fun aksiPindah(b: Bangunan) =
        Aksi("Pindah", biayaPindah(b.jenis), b.selesai && b.jenis != JenisBangunan.CANDI) {
            val alasan = permainan.alasanTidakBisaPindah(b.jenis)
            if (alasan != null) pesan = alasan
            else {
                rencana = null
                dipindah = b
                rencanaX = b.x
                rencanaY = b.y
                pesan = "Seret ${b.jenis.nama.lowercase()} ke tempat baru, lalu tekan Pindahkan"
            }
        }

    private fun biayaPindah(jenis: JenisBangunan): String {
        val (kayu, batu) = permainan.biayaPindah(jenis)
        return listOfNotNull("$kayu kayu".takeIf { kayu > 0 }, "$batu batu".takeIf { batu > 0 })
            .joinToString(" ").ifEmpty { "gratis" }
    }

    internal fun aksiBongkar(b: Bangunan) =
        Aksi(if (mauBongkar === b) "Yakin?" else "Bongkar", "separuh kembali", b.jenis != JenisBangunan.CANDI) {
            if (mauBongkar !== b) {
                mauBongkar = b
                pesan = "Ketuk sekali lagi untuk membongkar ${b.jenis.nama}"
            } else {
                mauBongkar = null
                if (permainan.bongkar(b)) { gedungPilihan = null; pesan = "${b.jenis.nama} dibongkar" }
            }
        }
    internal val kartu = RectF()

    // Urutan gambar; daftar dipakai ulang tiap bingkai.
    internal val urutanUnit = ArrayList<Warga>()
    internal val urutanBenda = DaftarAntre()
    internal val menurutLetak = Comparator<Warga> { a, b -> (a.x + a.y).compareTo(b.x + b.y) }
    /** Pagar depan dan kerbau, diurutkan bersama unit menurut x + y. */
    internal val urutanSela = DaftarAntre()
    /** Bangunan yang sudah tergambar di bingkai ini, untuk menutupi api di belakangnya. */
    internal val penutup = ArrayList<Antre>()
    /** Hasil [Permainan.petakSah] terakhir untuk rancangan, beserta keadaan saat dihitung. */
    internal var kotakSah = BooleanArray(0)
    internal var kunciKotak = emptyList<Any?>()
    internal var jamKotak = 0L
    internal val semuaGedung = ArrayList<Bangunan>()
    internal val didirikan = ArrayList<Bangunan>()
    /** Tajuk pohon yang tergambar di bingkai ini: kiri, atas, kanan, bawah, letak. */
    internal var kotakPohon = FloatArray(5 * 256)
    internal var jumlahPohon = 0

    // Permainan dimajukan seirama layar (vsync), bukan saat menggambar.
    internal var berputar = false
    internal val catRiak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(214, 238, 242)
    }
    internal val catCahaya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, Color.argb(255, 255, 170, 60), Color.argb(0, 255, 140, 40), Shader.TileMode.CLAMP)
    }
    internal var santai = false
    internal val putaran = object : Choreographer.FrameCallback {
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
    internal fun kabariDiam(sebab: List<AlasanDiam>) {
        val n = permainan.jumlahMenganggur
        val utama = sebab.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: return
        diamTulisan = "$n warga menganggur"
        diamSampai = SystemClock.uptimeMillis() + LAMA_KABAR
        pesan = "$n warga menganggur: ${utama.teks}"
    }

    /** Bunyi kerja dan tempur hanya yang tampak di layar; kabar penting selalu terdengar. */
    internal fun dengar(k: Kejadian) {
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

    internal fun mulaiGerak() {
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

    internal fun hentikanGerak() {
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

    internal val tahan = Runnable {
        if (sentuhan == Sentuhan.TUNGGU && jenisRancangan == null && wargaDi(awalX, awalY)?.terpilih != true) {
            sentuhan = Sentuhan.KOTAK
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            invalidate()
        }
    }

    internal val cubit = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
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

    private fun diRancangan(x: Float, y: Float): Boolean {
        if (jenisRancangan == null || kartu.contains(x, y)) return false
        val sk = kamera.skala
        val px = kamera.keLayarX(rencanaX + 0.5f, rencanaY + 0.5f)
        val py = kamera.keLayarY(rencanaX + 0.5f, rencanaY + 0.5f)
        // Gambarnya menjulang di atas petaknya.
        return abs(x - px) <= maxOf(sk * 1.5f, 40 * dp) && y - py in -maxOf(sk * 2f, 56 * dp)..maxOf(sk, 32 * dp)
    }

    private fun taruhRancangan(x: Int, y: Int) {
        val jenis = jenisRancangan ?: return
        rencanaX = x.coerceIn(0, peta.lebar - 1)
        rencanaY = y.coerceIn(0, peta.tinggi - 1)
        pesan = if (!permainan.bisaDitaruh(jenis, rencanaX, rencanaY, dipindah)) "Tidak bisa di sini"
        else if (dipindah != null) "Tekan Pindahkan" else "Tekan Letakkan"
    }

    internal fun layarX(w: Warga) = kamera.keLayarX(w.x, w.y)

    /** Tengah badan warga di layar, sedikit di atas titik kakinya. */
    internal fun badanY(w: Warga) = kamera.keLayarY(w.x, w.y) - kamera.skala * 0.22f

    internal fun wargaDi(x: Float, y: Float): Warga? =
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
                    bisaSeret = diRancangan(e.x, e.y)
                    if (bisaSeret) {
                        // Selisih jari ke tengah rancangan dijaga, supaya tidak meloncat saat mulai diseret.
                        seretX = kamera.kePetaX(e.x, e.y) - (rencanaX + 0.5f)
                        seretY = kamera.kePetaY(e.x, e.y) - (rencanaY + 0.5f)
                    }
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
                        bisaSeret && jenisRancangan != null -> Sentuhan.SERET
                        jenisRancangan != null -> Sentuhan.GESER
                        wargaDi(awalX, awalY)?.terpilih == true -> Sentuhan.TARIK
                        modeBlok -> Sentuhan.KOTAK
                        else -> Sentuhan.GESER
                    }
                }
                if (sentuhan == Sentuhan.GESER || sentuhan == Sentuhan.DUA) kamera.geser(x - kiniX, y - kiniY)
                if (sentuhan == Sentuhan.MINIMAP) minimap.pindah(x, y, kamera)
                if (sentuhan == Sentuhan.SERET) {
                    val tx = floor(kamera.kePetaX(x, y) - seretX).toInt()
                    val ty = floor(kamera.kePetaY(x, y) - seretY).toInt()
                    if (tx != rencanaX || ty != rencanaY) taruhRancangan(tx, ty)
                }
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

    internal fun tengahX(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getX(i); n++ }
        return j / n
    }

    internal fun tengahY(e: MotionEvent, kecuali: Int): Float {
        var j = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != kecuali) { j += e.getY(i); n++ }
        return j / n
    }

    internal fun selesai(x: Float, y: Float) {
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
            // Ketukan pada rancangannya sendiri tidak memindahkannya ke petak di belakang gambarnya.
            Sentuhan.TUNGGU -> if (!bisaSeret) ketuk(x, y)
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

    internal fun bersihkan() {
        rencana = null
        dipindah = null
        pilihKandang = false
        gedungPilihan = null
        tunggulPilihan = null
        aturTitik = null
    }

    init {
        LapisTanah.diLatar(gambar::siapkanAlam)
    }

    internal fun petakDi(x: Float, y: Float) =
        floor(kamera.kePetaX(x, y)).toInt() to floor(kamera.kePetaY(x, y)).toInt()

    /** Bangunan sendiri yang kena ketuk; gambarnya menjulang di atas petaknya. */
    internal fun gedungKena(x: Float, y: Float, cari: (Int, Int) -> Bangunan? = permainan::bangunanDi): Bangunan? {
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

    internal fun musuhDi(x: Float, y: Float): Warga? =
        permainan.musuh.filter { !it.tidur } // yang tidur di rumah tidak tampak
            .minByOrNull { hypot(layarX(it) - x, badanY(it) - y) }
            ?.takeIf { hypot(layarX(it) - x, badanY(it) - y) < 24 * dp }

    /** Perintah serang bila (x, y) kena lawan. false bila di situ tidak ada lawan. */
    internal fun serangDi(x: Float, y: Float): Boolean {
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
    internal var tunggulPilihan: Pair<Int, Int>? = null

    internal fun pilihTunggul(x: Float, y: Float): Boolean {
        val (px, py) = petakDi(x, y)
        if (permainan.warga.none { it.terpilih && !it.prajurit }) return false
        val jenis = peta.tunasDi(px, py)?.takeIf { !peta.adaBangunan(px, py) }
        val puing = if (jenis == null) permainan.puingDekat(px, py) ?: return false else null
        tunggulPilihan = puing ?: (px to py)
        gedungPilihan = null
        val nama = if (jenis == null) "Puing" else if (jenis == Sumber.KAYU) "Tunggul pohon" else "Bekas semak"
        pesan = "$nama: bersihkan atau biarkan?"
        return true
    }

    internal fun ketuk(x: Float, y: Float) {
        tunggulPilihan = null
        if (jenisRancangan != null) {
            if (kartu.contains(x, y)) return
            val (px, py) = petakDi(x, y)
            taruhRancangan(px, py)
            return
        }
        if (kartu.contains(x, y)) return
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
    internal fun garap(b: Bangunan): Boolean {
        val n = permainan.garap(b)
        if (n > 0) pesan = "$n warga menggarap ${b.jenis.nama.lowercase()}"
        return n > 0
    }

    internal fun pilihRencana(jenis: JenisBangunan) {
        // Keterangannya tetap ditampilkan walau bahannya belum cukup.
        dipindah = null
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
        pesan = permainan.alasanTidakBisaBangun(jenis) ?: "Seret bangunannya atau ketuk tanah, lalu tekan Letakkan"
    }

    internal fun letakkan() {
        val jenis = rencana ?: return
        if (permainan.bangun(jenis, rencanaX, rencanaY) != null) {
            rencana = null
            pilihKandang = false
            pesan = "${jenis.nama} mulai dibangun"
        } else {
            pesan = permainan.alasanTidakBisaBangun(jenis) ?: "Tidak bisa dibangun di sini"
        }
    }

    internal fun latih(b: Bangunan) {
        val alasan = permainan.alasanTidakBisaLatih(b)
        pesan = if (permainan.latih(b)) "Melatih ${b.latihan!!.nama} (antrean ${b.antrean})" else alasan!!
    }

    internal fun naikZaman() {
        val z = permainan.zamanBerikutnya ?: return
        val alasan = permainan.alasanTidakBisaNaik()
        pesan = if (permainan.naikZaman()) "Menuju Zaman ${z.nama}: unit lebih kuat dan warga lebih cepat" else alasan!!
    }

    /** Bagian gambar yang berisi (tanpa bayangan tipis), supaya ikon tidak mengecil karena tepi kosong. */
    internal val tepiIsi = HashMap<Gambar.Sprite, Rect>()

    internal fun sumberKena(x: Float, y: Float): Pair<Int, Int>? {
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

    internal fun jalan(x: Float, y: Float) {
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

    internal fun namaSumber(s: Sumber) = when (s) {
        Sumber.KAYU -> "Kayu"
        Sumber.MAKANAN -> "Makanan"
        Sumber.EMAS -> "Emas"
        Sumber.BATU -> "Batu"
    }

    internal fun pesanPilihan() {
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
        val atasMini = if (width - hud.kanan >= minimap.lebarnya + 10 * dp) atasAman + 6 * dp else hud.bawahPesan + 6 * dp
        minimap.atur(width - 6 * dp, atasMini)
        minimap.gambar(c, kamera, width, height)
        // Kabar berderet di bawah baris pesan supaya tidak saling menimpa.
        var atasKabar = maxOf(hud.bawahKecepatan, hud.bawahPesan) + 6 * dp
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
    internal fun gambarKartu(c: Canvas) {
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
    internal fun gambarKabar(c: Canvas, isi: String, warna: Int, atas: Float) {
        lukis.cat.color = warna
        c.drawRoundRect(6 * dp, atas, 146 * dp, atas + 26 * dp, 13 * dp, 13 * dp, lukis.cat)
        hud.tulis(c, isi, 76 * dp, atas + 17 * dp, 12f, Color.WHITE, tebal = true)
    }

    internal fun gambarHasil(c: Canvas, menang: Boolean) {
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
    internal fun tapak(c: Canvas, x: Int, y: Int, r: Int, warna: Int, isi: Boolean, ry: Int = r) {
        val x0 = (x - r).toFloat(); val x1 = (x + r + 1).toFloat()
        val y0 = (y - ry).toFloat(); val y1 = (y + ry + 1).toFloat()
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

    internal fun bilah(
        c: Canvas, x: Float, y: Float, bagian: Float,
        warna: Int = Color.rgb(120, 220, 90), setengah: Float = 24 * dp,
    ) {
        lukis.cat.color = Color.argb(180, 0, 0, 0)
        c.drawRect(x - setengah, y, x + setengah, y + 6 * dp, lukis.cat)
        lukis.cat.color = warna
        val kiri = x - setengah + dp
        c.drawRect(kiri, y + dp, kiri + 2 * (setengah - dp) * bagian.coerceIn(0f, 1f), y + 5 * dp, lukis.cat)
    }

    /** Gambar unit menurut yang sedang dilakukannya. */
    /** Potongan pagar di sisi depan ladang; pintunya di tengah sisi +x. */
    internal inline fun pagarDepan(bx: Int, by: Int, terbuka: Boolean, aksi: (Gambar.Sprite, Float, Float) -> Unit) {
        for (i in -1..1) {
            aksi(gambar[if (i != 0) "pagar_kx" else if (terbuka) "pagar_pintu" else "pagar_pintu_tutup"], bx + 0.5f + 1.45f, by + 0.5f + i * 0.967f)
            aksi(gambar["pagar_ky"], bx + 0.5f + i * 0.967f, by + 0.5f + 1.45f)
        }
    }

    internal fun gambarAtas(c: Canvas) {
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
        val pekat = if (jenisRancangan != null) 1f else ((4500 - umur) / 500f).coerceIn(0f, 1f)
        hud.gambarPesan(c, width.toFloat(), pesan, pekat)
    }

    internal companion object {
        /** Titik urut bagian pasar, sama dengan BAGIAN_PASAR di tools/buat_gambar.py. */
        internal val BAGIAN_PASAR = listOf(
            -0.6f to -1.0f, 0.8f to -1.0f, -1.0f to 0.2f, 0.1f to 0.85f, 0.92f to 0.15f,
            -0.85f to 1.1f, 1.05f to 1.0f, -0.5f to -0.55f, -0.55f to 0.2f, 0.08f to 0.35f,
        )
        /** Letak pedagang dari tengah pasar, sama dengan PENJUAL di tools/buat_gambar.py. */
        internal val PENJUAL = listOf(-0.5f to -0.55f, -0.55f to 0.2f, 0.08f to 0.35f, 0.5f to 0.02f)
        internal val IRAMA_PENJUAL = intArrayOf(0, 0, 0, 1, 0, 0, 2, 2, 0, 0, 0, 3, 0, 1, 0)
        /** Lama kabar di kiri atas tampak, dalam milidetik. */
        const val LAMA_KABAR = 6000L
        /** Bagian badan yang terendam saat berenang, dalam satuan setengah lebar petak. */
        const val TENGGELAM = 0.3f
        /** Urutan menggambar ruas jembatan: arah yang di belakang dulu. */
        val URUTAN_JEMBATAN = PotretJalan.ARAH.indices.sortedBy { PotretJalan.ARAH[it].first + PotretJalan.ARAH[it].second }
    }
}
