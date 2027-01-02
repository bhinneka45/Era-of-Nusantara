package id.aon.game

import id.aon.inti.Bayangan
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuff
import android.graphics.Matrix
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import id.aon.inti.RencanaJalan
import id.aon.inti.Gulir
import id.aon.inti.lamaMain
import id.aon.inti.AlasanDiam
import id.aon.inti.Bangunan
import id.aon.inti.Bunyi
import id.aon.inti.JenisBangunan
import id.aon.inti.KameraIso
import id.aon.inti.Kejadian
import id.aon.inti.Kendali
import id.aon.inti.Latihan
import id.aon.inti.Permainan
import id.aon.inti.PotretJalan
import id.aon.inti.RencanaPagar
import id.aon.inti.Simpanan
import id.aon.inti.Sumber
import id.aon.inti.Warga
import id.aon.inti.jaringan.Penyuruh
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Layar permainan. Ketuk warga = pilih satu. Tahan lalu seret (atau mode Blok) = pilih banyak.
 * Ketuk tanah, atau seret dari warga terpilih = suruh berjalan. Ke pohon, semak, atau tambang =
 * suruh mengumpulkan; ke kebun, sawah, atau peternakan = suruh menggarap. Dua jari = geser dan zoom. Saat warga terpilih, tombol bangunan muncul:
 * seret gambarnya atau ketuk tanah untuk memindah letaknya, lalu "Letakkan". Ketuk candi atau barak untuk melatih.
 * Ketuk bangunan lain untuk memindahkan, membongkar, atau mengirim warga ke sana; di pasar juga jual beli.
 * Dengan unit terpilih, ketuk unit atau bangunan lawan untuk menyerang. Ketuk dua kali satu unit =
 * pilih semua yang sejenis di layar. Tombol 1-3 di tepi kanan = regu: tahan untuk menyimpan
 * pilihan, ketuk untuk memanggilnya, ketuk dua kali untuk melihat ke sana. Tombol kentongan di
 * bawahnya = semua warga berlindung, ketuk lagi untuk kembali bekerja. Pagar dan benteng ditarik
 * dengan satu jari dari titik ke titik.
 * [bersama] diisi bila bermain dengan pemain lain: waktunya mengikuti server dan tidak bisa dijeda.
 */
class TampilanWilayah(
    context: Context,
    internal val gambar: Gambar,
    internal val suara: Suara,
    val permainan: Permainan,
    internal val menu: () -> Unit,
    internal val keluar: () -> Unit,
    internal val mainLagi: () -> Unit,
    internal val bersama: Bersama? = null,
    internal val obrolan: () -> Unit = {},
) : View(context) {
    internal enum class Sentuhan { TIDAK, TUNGGU, GESER, KOTAK, TARIK, PAGAR, RANCANGAN, DUA, TOMBOL, SAMPING, MINIMAP, GULIR }

    /** Semua perintah pemain lewat sini, supaya sama saat bermain sendiri dan bersama. */
    internal val suruh = Penyuruh(permainan, bersama?.let { b -> { isi -> b.perintah(isi) } })
    internal val peta = permainan.peta
    internal val kamera = KameraIso(peta.lebar, peta.tinggi)
    /** Pihak yang dimainkan di HP ini. */
    internal val saya get() = permainan.sudut
    internal val rupa = List(permainan.banyakPihak) { RupaKerajaan.dari(permainan.kerajaanDari(it).kode) }
    internal fun rupaOrang(pihak: Int) = gambar.rupa(rupa[pihak])
    /** Penonton, atau pemain yang kerajaannya sudah runtuh: boleh melihat-lihat, tidak bisa memerintah. */
    internal val hanyaLihat get() = permainan.penonton || permainan.kalah(saya)
    /** Meneruskan menonton sesudah kerajaan sendiri runtuh. */
    internal var menonton = permainan.penonton
    /** Permainan sudah berakhir bagi pemain di HP ini. */
    val tamat get() = permainan.hasil != null || permainan.kalah(saya) && !menonton
    /** Tidak ada lagi yang perlu dihitung. HP pemain yang kalah tetap ditunggu pemain lain sampai ada pemenang. */
    internal val berhenti get() = if (bersama != null) permainan.hasil != null else tamat
    /** Lawan yang ditampilkan di bar atas; -1 = yang terkuat di pulau yang sama. */
    internal var lawanDipilih = -1
    internal val catHasil = RectF()
    internal val tombolLagi = RectF()
    internal val tombolKePeta = RectF()
    internal val tombolTonton = RectF()
    internal val tanah = LapisTanah(peta, gambar, permainan::potretJalan) { postInvalidateOnAnimation() }
    internal val catGambar = Paint(Paint.FILTER_BITMAP_FLAG)
    /** Kilatan pada unit yang baru terkena pukulan. */
    internal val kedip = LightingColorFilter(Color.WHITE, Color.rgb(90, 40, 30))
    internal val kotak = RectF()
    internal val jalurTapak = Path()
    internal val batasKawasan = BatasKawasan(permainan)
    internal val dp = resources.displayMetrics.density
    internal val lukis = Lukis(dp)
    internal val minimap = Minimap(permainan, rupa, dp, lukis)
    internal val laut = LukisLaut(context)
    internal val suasana = LukisSuasana(context)
    /** Terisi selagi lapisan bayangan digambar: [sprite] merebahkan siluetnya. */
    internal var bayanganKini: Bayangan? = null
    internal val matriksBayang = Matrix()
    internal val catBayang = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = PorterDuffColorFilter(Color.rgb(10, 18, 40), PorterDuff.Mode.SRC_IN)
    }
    internal val burung = LukisBurung()
    internal val kapal by lazy { LukisKapal(kamera, gambar, ::rupaOrang, this::sprite) { catGambar.alpha = it } }
    internal val kota = LukisKota(permainan, gambar, rupa, this::sprite)
    internal val penutup = Penutup(kamera)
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
    internal var bawahPesan = 0f
    internal var pesanSejak = SystemClock.uptimeMillis()
    internal var pesan = "Ketuk warga, atau tahan lalu seret untuk memilih banyak"
        set(nilai) {
            field = nilai
            pesanSejak = SystemClock.uptimeMillis()
        }

    internal val hud = Hud(dp, lukis) { Hiasan.ikon(context, it) }.also {
        it.hurufJudul = Hiasan.huruf(context)
        Gaya.kayu = Hiasan.kayu(context)
    }
    internal val petaBesar = PetaBesar(permainan, rupa, dp, lukis, hud)
    internal val petunjuk = KartuPemandu(context, permainan, dp, lukis, hud, aktif = bersama == null)
    internal val namaTombol = listOf("Semua", "Warga", "Pasukan", "Blok", "Batal")
    internal val tombol = List(namaTombol.size) { RectF() }
    /** Di tepi kanan, di bawah minimap: 0 = warga menganggur, 1..3 = regu, 4 = kentongan. Kosong = sedang tidak tampil. */
    internal val tombolSamping = List(5) { RectF() }
    internal var sampingDitekan = -1
    internal var ketukTerakhir: Any? = null
    internal var saatKetuk = 0L

    /** Satu gambar penyusun ikon, digeser [x], [y] petak dari pusat bangunan. */
    internal class Lapis(val gambar: Gambar.Sprite, val x: Float = 0f, val y: Float = 0f)

    /**
     * Tombol di atas baris bawah, isinya mengikuti yang sedang dipilih. [ikon] tidak kosong =
     * tombol bergambar: hanya gambar, [judul], dan [biaya].
     */
    internal class Aksi(
        val judul: String,
        val rincian: String,
        val aktif: Boolean,
        val ikon: List<Lapis> = emptyList(),
        val biaya: List<Pair<Sumber, Int>> = emptyList(),
        val bendera: Boolean = false,
        /** Satuan khas kerajaan sendiri. */
        val bintang: Boolean = false,
        /** [biaya] adalah yang didapat, bukan yang dibayar. */
        val untung: Boolean = false,
        /** Nama ikon di `antarmuka/` (tanpa "ikon_"), dan apakah sedang dipakai. */
        val lencana: String? = null,
        val nyala: Boolean = false,
        val jalankan: () -> Unit,
    ) {
        val kotak = RectF()
    }
    internal var aksi = emptyList<Aksi>()
    internal var aksiDitekan: Aksi? = null
    /** Tawaran saudagar asing di sisi kiri (lihat [gambarTawaran]). */
    internal var tombolTawaran = emptyList<TombolTawaran>()
    internal var tawaranDitekan: TombolTawaran? = null
    internal var judulTawaran = ""
    internal var isiTawaran = emptyList<Triple<String, String, Boolean>>()
    /** Tulisan hasil yang sedang melayang di peta. */
    internal val melayang = ArrayList<Melayang>()
    internal val matriksKabut = Matrix()
    internal val catKabut = Paint(Paint.FILTER_BITMAP_FLAG)
    /** Daftar yang tampil adalah pilihan bangunan; di layar mendatar deretnya bisa digulir. */
    internal var menuBangun = false
    internal val gulirBangun = Gulir()
    internal var kelompokDigulir: Kelompok? = null

    internal var rencana: JenisBangunan? = null
    /** Kelompok bangunan yang sedang ditampilkan. */
    internal enum class Kelompok { UTAMA, KANDANG, PERTAHANAN }
    internal var kelompok = Kelompok.UTAMA
    internal var rencanaX = 0
    internal var rencanaY = 0
    /** Bangunan yang sedang dipindahkan; [rencana] berisi jenisnya. null = [rencana] mendirikan yang baru. */
    internal var pindahan: Bangunan? = null
    /** Jarak jari ke tengah rancangan yang sedang diseret. */
    internal var pegangX = 0
    internal var pegangY = 0
    /** Kedua ujung garis pagar yang sedang ditarik, dan yang akan didirikan di sepanjangnya. */
    internal var pangkal: Pair<Int, Int>? = null
    internal var ujung: Pair<Int, Int>? = null
    internal var garis: RencanaPagar? = null
    /** Sumber daya yang sedang hendak diberi warga: jenis dan petaknya. */
    internal class PilihanSumber(val jenis: Sumber, val x: Int, val y: Int)
    internal var sumberPilihan: PilihanSumber? = null
    internal var gedungPilihan: Bangunan? = null
    /** Kampung yang sedang dilihat tombol-tombolnya (nomor di peta); -1 = tidak ada. */
    internal var kampungPilihan = -1
    /** Rencana jalan ke [kampungPilihan], dihitung sekali saat diketuk; null bila bukan vasal sendiri. */
    internal var rencanaJalan: RencanaJalan? = null
        set(nilai) {
            field = nilai
            if (nilai != null) sumberPilihan = null
            aturKumpul = false
            yakinBongkar = false
            pilihSikap = false
        }
    /** Tombol Bongkar sudah ditekan sekali: menunggu kepastian. */
    internal var yakinBongkar = false
    /** Tombol Sikap pada barak sudah ditekan: menampilkan pilihan sikap bawaannya. */
    internal var pilihSikap = false
    /** Ketukan berikutnya di peta menjadi titik kumpul [gedungPilihan]. */
    internal var aturKumpul = false
    internal val kartu = RectF()

    // Urutan gambar; daftar dipakai ulang tiap bingkai.
    internal val urutanUnit = ArrayList<Warga>()
    /** Bangunan semua kerajaan yang tampak di layar. */
    internal val semuaGedung = ArrayList<Bangunan>()
    internal val urutanBenda = ArrayList<Pair<Int, () -> Unit>>()
    internal val menurutLetak = Comparator<Warga> { a, b -> (a.x + a.y).compareTo(b.x + b.y) }
    /** Pagar depan dan kerbau, diurutkan bersama unit menurut x + y. */
    internal val urutanSela = ArrayList<Pair<Float, () -> Unit>>()

    // Permainan dimajukan seirama layar (vsync), bukan saat menggambar.
    internal var berputar = false
    internal val catRiak = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.rgb(214, 238, 242)
    }
    internal val lukisApi = LukisApi()
    internal val catCahaya = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(0f, 0f, 1f, Color.argb(255, 255, 170, 60), Color.argb(0, 255, 140, 40), Shader.TileMode.CLAMP)
    }
    internal var santai = false
    internal val putaran = object : Choreographer.FrameCallback {
        override fun doFrame(nanos: Long) {
            if (!berputar) return
            // Main bersama harus mengejar waktu sesungguhnya, jadi bingkai yang lama tidak dipendekkan.
            val maks = if (bersama != null) 1f else if (santai) 0.3f else 0.1f
            val dt = if (waktu == 0L) 0f else ((nanos - waktu) / 1e9f).coerceIn(0f, maks)
            waktu = nanos
            if (bersama != null) {
                bersama.main.majukan(dt) {
                    permainan.kejadian.forEach(::dengar)
                    baruDiam.addAll(permainan.kabarDiam)
                    kabariVasal()
                }
                periksaPemain()
                // Selama peta dimuat ulang tidak ada yang bergerak; tenaganya untuk memuat.
                santai = !bersama.main.siap
            } else {
                // Pada 2x/3x, pecah menjadi langkah normal agar gerak, tempur, dan AI tetap stabil.
                repeat(kecepatan) {
                    permainan.perbarui(dt)
                    permainan.kejadian.forEach(::dengar)
                    baruDiam.addAll(permainan.kabarDiam)
                    kabariVasal()
                }
                // Tanpa kegiatan, jam siang-malam tetap berjalan dengan bingkai jarang.
                santai = !permainan.adaKegiatan && permainan.insan.all { it.tidur }
            }
            suara.perang(permainan.perang > 0f && permainan.hasil == null)
            kabariMenganggur()
            invalidate()
            if (berhenti) berputar = false
            else Choreographer.getInstance().postFrameCallbackDelayed(this, if (santai) 200L else 0L)
        }
    }

    /** Sebab warga yang baru berhenti bekerja, menunggu giliran dikabarkan. */
    internal val baruDiam = ArrayList<AlasanDiam>()

    /** Peti yang datang, vasal baru, dan vasal yang direbut. */
    internal fun kabariVasal() {
        val kabar = permainan.kabarVasal.filter { it.pihak == permainan.sudut }
        kabar.forEach(::catatMelayang)
        if (kabar.isNotEmpty()) pesan = kabar.joinToString(". ") { it.teks }
    }

    /** Kabarkan sekaligus, sesudah pesan sebelumnya sempat dibaca; selagi menaruh bangunan ditunda. */
    internal fun kabariMenganggur() {
        if (hanyaLihat) baruDiam.clear()
        if (baruDiam.isEmpty() || rencana != null || SystemClock.uptimeMillis() - pesanSejak < LAMA_BACA) return
        val (sebab, n) = baruDiam.groupingBy { it }.eachCount().maxByOrNull { it.value }!!
        val lain = baruDiam.size - n
        pesan = "${if (n == 1) "Seorang" else "$n"} warga menganggur: ${sebab.teks}" + if (lain > 0) " (dan $lain warga lain)" else ""
        baruDiam.clear()
    }

    /** Pengali kecepatan permainan: 0 = jeda, 1 = normal, 2 = 2x, 3 = 3x. */
    var kecepatan = 1
        set(nilai) {
            field = nilai.coerceIn(0, 3)
            if (field == 0) hentikanGerak() else mulaiGerak()
        }

    /** Permainan berhenti selama menu terbuka, kecuali saat bermain bersama. */
    var dijeda = false
        set(nilai) {
            field = nilai
            if (nilai && bersama == null) hentikanGerak() else mulaiGerak()
        }

    /** Kerajaan pemain yang sedang dijalankan komputer karena pemainnya terputus atau keluar. */
    internal val digantikan = BooleanArray(permainan.banyakPihak) { diganti(it) }

    internal fun diganti(n: Int) = bersama?.namaPemain(n) != null && permainan.kendali(n) == Kendali.KOMPUTER

    internal fun periksaPemain() {
        for (n in digantikan.indices) {
            val kini = diganti(n)
            if (kini == digantikan[n]) continue
            digantikan[n] = kini
            if (n == saya && !permainan.penonton || permainan.kalah(n)) continue
            val siapa = "${bersama?.namaPemain(n)} (${permainan.kerajaanDari(n).nama})"
            pesan = if (kini) "$siapa pergi, kerajaannya dimainkan komputer" else "$siapa kembali bermain"
        }
    }

    /** Keadaan permainan bersama, di tempat tombol kecepatan. */
    internal fun statusBersama(b: Bersama) = when {
        permainan.hasil != null -> "Permainan selesai"
        !b.tersambung -> "Terputus, menyambung lagi…"
        !b.main.siap -> "Menyamakan permainan…"
        b.main.ditunggu.isNotEmpty() -> "Menunggu ${b.main.ditunggu.joinToString()}…"
        b.main.tersendat -> "Sambungan tersendat…"
        b.main.mengejar -> "Menyusul ${(b.main.kemajuan * 100).toInt()}%…"
        permainan.penonton || permainan.kalah(saya) -> "Menonton"
        else -> "Main bersama"
    }

    /** Tombol kembali HP: true bila yang ditutup hanya peta Nusantara. */
    fun tutupPeta() = petaBesar.terbuka.also {
        petaBesar.terbuka = false
        invalidate()
    }

    fun beriTahu(teks: String) {
        pesan = teks
        invalidate()
    }

    /** Bunyi kerja dan tempur hanya yang tampak di layar; kabar penting selalu terdengar. */
    internal fun dengar(k: Kejadian) {
        val milikku = k.pihak == saya
        when (k.bunyi) {
            Bunyi.DISERANG -> {
                suara.bunyikan(k.bunyi)
                minimap.diserang(k.x, k.y)
            }
            Bunyi.MENANG, Bunyi.KALAH, Bunyi.KOKOK -> suara.bunyikan(k.bunyi)
            Bunyi.DEWASA -> if (milikku) {
                suara.bunyikan(k.bunyi)
                dewasaSampai = SystemClock.uptimeMillis() + LAMA_KABAR
                pesan = "Seorang anak telah dewasa dan siap bekerja di pusat kota"
            }
            Bunyi.BANGUNAN_SELESAI, Bunyi.UNIT_JADI -> if (milikku) suara.bunyikan(k.bunyi)
            Bunyi.PANGKAT -> if (milikku) {
                suara.bunyikan(k.bunyi)
                pesan = "Pasukanmu naik pangkat karena berjaya di medan laga"
            }
            Bunyi.KENTONGAN, Bunyi.KENTONGAN_AMAN -> if (milikku || tampak(k)) suara.bunyikan(k.bunyi)
            // Kentongan Jagabaya hanya kabar bagi tuannya.
            Bunyi.KENTONGAN_PENYUSUP, Bunyi.KENTONGAN_TELIK, Bunyi.KENTONGAN_MUSUH -> if (milikku) {
                suara.bunyikan(k.bunyi)
                pesan = "Jagabaya memukul kentongan: " + when (k.bunyi) {
                    Bunyi.KENTONGAN_PENYUSUP -> "ada Penyusup!"
                    Bunyi.KENTONGAN_TELIK -> "ada Telik lawan!"
                    else -> "pasukan musuh datang!"
                }
            }
            Bunyi.TEMPA -> if (milikku) {
                suara.bunyikan(k.bunyi)
                pesan = "Tempaan di bengkel selesai"
            }
            Bunyi.ZAMAN -> {
                suara.bunyikan(k.bunyi)
                pesan = if (milikku) "Zaman ${permainan.zaman.nama} tiba, terbuka: ${terbuka()}"
                else "${permainan.kerajaanDari(k.pihak).nama} memasuki Zaman ${permainan.zaman(k.pihak).nama}"
            }
            Bunyi.KERAJAAN_RUNTUH -> {
                suara.bunyikan(k.bunyi)
                val sisa = (0 until permainan.banyakPihak).filter { it != saya && !permainan.kalah(it) }
                pesan = "Kerajaan ${permainan.kerajaanDari(k.pihak).nama} telah runtuh" + when {
                    permainan.kalah(saya) || sisa.isEmpty() -> ""
                    sisa.none { it in permainan.lawanSedaratan() } -> ", tersisa ${sisa.size} lawan di seberang laut"
                    else -> ", tersisa ${sisa.size} lawan"
                }
            }
            else -> if (tampak(k)) suara.bunyikan(k.bunyi)
        }
    }

    internal fun tampak(k: Kejadian) =
        kamera.keLayarX(k.x, k.y) in 0f..width.toFloat() && kamera.keLayarY(k.x, k.y) in 0f..height.toFloat()

    /** Yang baru bisa dilatih atau didirikan di zaman sekarang. */
    internal fun terbuka() = (
        Latihan.values().filter { it.zaman == permainan.zaman && it.milik(permainan.kerajaan.kode) }.map { it.nama } +
            JenisBangunan.values().filter { it.zaman == permainan.zaman && !it.gerbang }.map { it.nama.lowercase() }
        ).joinToString(", ")

    internal fun mulaiGerak() {
        if (bersama == null && (dijeda || kecepatan == 0) || !isAttachedToWindow || windowVisibility != VISIBLE || berhenti) return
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
        if (sentuhan == Sentuhan.TUNGGU && rencana == null && wargaDi(awalX, awalY)?.terpilih != true) {
            sentuhan = Sentuhan.KOTAK
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            invalidate()
        }
    }

    /** Tombol regu yang ditahan menyimpan pilihan sekarang. */
    internal val tahanRegu = Runnable {
        if (sentuhan == Sentuhan.SAMPING && sampingDitekan in 1 until KENTONGAN) {
            simpanRegu(sampingDitekan)
            sampingDitekan = -1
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
    val letakKamera get() = kameraAwal?.takeIf { !sudahDiatur } ?: floatArrayOf(kamera.pusatX, kamera.pusatY, kamera.skala)

    /** Permainan yang sama dimuat ulang dari server: tempat yang dilihat tidak berpindah. */
    fun teruskan(lama: TampilanWilayah) {
        kameraAwal = lama.letakKamera
        menonton = lama.menonton
        if (!permainan.penonton) return
        permainan.sudut = lama.permainan.sudut
        sepulau = permainan.lawanSedaratan()
    }

    /** false bila isinya tidak cocok dengan permainan ini. */
    fun pulihkan(isi: Simpanan.Isi): Boolean {
        if (!permainan.pulihkan(isi.data)) return false
        kameraAwal = isi.kamera.takeIf { it.size == 3 }
        petunjuk.lanjutkan()
        // Hanya permainan yang belum tamat yang tersimpan, jadi yang sudah kalah sedang menonton.
        menonton = permainan.penonton || permainan.kalah(saya)
        return true
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (tamat) {
            removeCallbacks(tahan)
            sentuhan = Sentuhan.TIDAK
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                if (hud.tombolObrolan.contains(e.x, e.y) || hud.kotakUcapan.contains(e.x, e.y)) obrolan()
                else if (tombolLagi.contains(e.x, e.y)) mainLagi()
                else if (tombolKePeta.contains(e.x, e.y)) keluar()
                else if (tombolTonton.contains(e.x, e.y)) {
                    menonton = true
                    pesan = "Menonton kerajaan lain. Buka menu untuk keluar"
                    mulaiGerak()
                }
            }
            return true
        }
        if (petaBesar.terbuka) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                if (hud.kotakUcapan.contains(e.x, e.y)) obrolan() else petaBesar.ketuk(e.x, e.y, kamera)
            }
            invalidate()
            return true
        }
        cubit.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                petunjuk.disentuh()
                awalX = e.x; awalY = e.y; kiniX = e.x; kiniY = e.y
                val t = if (hud.tombolMenu.contains(e.x, e.y) || hud.tombolObrolan.contains(e.x, e.y) || hud.tombolKecepatan.any { it.contains(e.x, e.y) }) namaTombol.size
                else tombol.indexOfFirst { it.contains(e.x, e.y) }
                val jendela = hud.jendelaGulir
                // Tombol yang tergulir keluar jendela tidak boleh kena ketuk.
                tawaranDitekan = if (hanyaLihat || petaBesar.terbuka) null else tombolTawaran.firstOrNull { it.kotak.contains(e.x, e.y) }
                if (tawaranDitekan != null) {
                    aksiDitekan = null
                    sampingDitekan = -1
                    sentuhan = Sentuhan.TOMBOL
                    return true
                }
                aksiDitekan = aksi.firstOrNull { it.kotak.contains(e.x, e.y) && (jendela.isEmpty || jendela.contains(e.x, e.y)) }
                val diGulir = jendela.contains(e.x, e.y) || hud.panahKiri.contains(e.x, e.y) || hud.panahKanan.contains(e.x, e.y)
                sampingDitekan = if (t >= 0 || aksiDitekan != null || diGulir) -1 else tombolSamping.indexOfFirst { it.contains(e.x, e.y) }
                if (sampingDitekan >= 0) {
                    sentuhan = Sentuhan.SAMPING
                    postDelayed(tahanRegu, 450L)
                } else if (diGulir) {
                    sentuhan = Sentuhan.TOMBOL
                } else if (t < 0 && aksiDitekan == null && minimap.tombolPeta.contains(e.x, e.y)) {
                    sentuhan = Sentuhan.TIDAK
                    petaBesar.terbuka = true
                } else if (t < 0 && aksiDitekan == null && minimap.kotak.contains(e.x, e.y)) {
                    sentuhan = Sentuhan.MINIMAP
                    minimap.pegang()
                    minimap.pindah(e.x, e.y, kamera)
                } else if (t >= 0 || aksiDitekan != null) {
                    sentuhan = Sentuhan.TOMBOL
                } else {
                    sentuhan = Sentuhan.TUNGGU
                    if (!hanyaLihat) postDelayed(tahan, 300L)
                }
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                removeCallbacks(tahan)
                removeCallbacks(tahanRegu)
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
                        hanyaLihat -> Sentuhan.GESER
                        rencana?.dinding == true -> { mulaiGaris(awalX, awalY); Sentuhan.PAGAR }
                        pegangRancangan(awalX, awalY) -> Sentuhan.RANCANGAN
                        rencana != null -> Sentuhan.GESER
                        wargaDi(awalX, awalY)?.terpilih == true -> Sentuhan.TARIK
                        modeBlok -> Sentuhan.KOTAK
                        else -> Sentuhan.GESER
                    }
                }
                if (sentuhan == Sentuhan.TOMBOL && hud.jendelaGulir.contains(awalX, awalY) && abs(x - awalX) > geserMin) {
                    aksiDitekan = null
                    sentuhan = Sentuhan.GULIR
                }
                if (sentuhan == Sentuhan.GULIR) gulirBangun.geser(kiniX - x)
                if (sentuhan == Sentuhan.GESER || sentuhan == Sentuhan.DUA) kamera.geser(x - kiniX, y - kiniY)
                if (sentuhan == Sentuhan.MINIMAP) minimap.pindah(x, y, kamera)
                if (sentuhan == Sentuhan.PAGAR) tarikGaris(x, y)
                if (sentuhan == Sentuhan.RANCANGAN) seretRancangan(x, y)
                kiniX = x; kiniY = y
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(tahan)
                removeCallbacks(tahanRegu)
                selesai(e.x, e.y)
                sentuhan = Sentuhan.TIDAK
            }
            MotionEvent.ACTION_CANCEL -> {
                tawaranDitekan = null
                removeCallbacks(tahan)
                removeCallbacks(tahanRegu)
                sentuhan = Sentuhan.TIDAK
            }
        }
        if (sentuhan != Sentuhan.MINIMAP) minimap.lepas()
        mulaiGerak()
        invalidate()
        return true
    }

    init {
        LapisTanah.diLatar(gambar::siapkanAlam)
        // Layar yang padam membuat pemain lain menunggu.
        keepScreenOn = bersama != null
        if (permainan.penonton) pesan = "Menonton. Ketuk nama kerajaan di atas untuk berganti kerajaan"
    }

    /** Tunggul, bekas semak, atau puing yang diketuk, menunggu pilihan "Bersihkan" atau "Biarkan". */
    internal var tunggulPilihan: Pair<Int, Int>? = null

    /** Bagian gambar yang berisi (tanpa bayangan tipis), supaya ikon tidak mengecil karena tepi kosong. */
    internal val tepiIsi = HashMap<Gambar.Sprite, Rect>()

    override fun onDraw(c: Canvas) {
        geserTepi()
        gedungPilihan?.let { if (it.runtuh) gedungPilihan = null }
        pindahan?.let { if (it.runtuh || !it.selesai) urungRencana() }
        if (hanyaLihat) lepasPerintah()
        gambarDunia(c)
        if (rencana == null) petunjuk.gambarPenanda(c, kamera)
        gambarMelayang(c)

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

        gambarAtas(c)
        val pemenang = permainan.hasil
        if (tamat) {
            gambarHasil(c, pemenang == saya)
            return
        }
        // Di layar lebar minimap muat di samping bar; selain itu di bawah deret kecepatan dan pesan.
        val atasMini = if (width - hud.kanan >= minimap.lebarnya + 10 * dp) atasAman + 6 * dp else hud.bawah + 40 * dp
        minimap.atur(width - 6 * dp, atasMini)
        minimap.gambar(c, kamera, width, height)
        hud.gambarLamaDiPeta(c, lamaMain(permainan.waktu), minimap.tombolPeta)
        val atasTombol = aksi.minOfOrNull { it.kotak.top } ?: tombol[0].top.takeIf { !hanyaLihat } ?: height.toFloat()
        if (petunjuk.gambar(c, kamera, atasAman, minimap.kotak.left, atasTombol)) postInvalidateOnAnimation()
        var atasKabar = maxOf(bawahPesan, petunjuk.bawah) + 6 * dp
        if (permainan.diserang > 0f) {
            gambarKabar(c, "Kita diserang!", Color.argb(225, 170, 40, 30), atasKabar)
            atasKabar += 32 * dp
        }
        if (SystemClock.uptimeMillis() < dewasaSampai) {
            gambarKabar(c, "Anak telah dewasa!", Color.argb(225, 40, 120, 60), atasKabar)
            atasKabar += 32 * dp
        }
        if (!hanyaLihat) {
            gambarSamping(c)
            gambarTombol(c)
            gambarKartu(c)
            gambarTawaran(c)
        }
        petaBesar.gambar(c, kamera, minimap, atasAman)
        // Paling atas, supaya ucapan teman tetap terbaca selagi peta besar terbuka; di sana letaknya di bawah petanya.
        if (petaBesar.terbuka) ucapanBaru(c, height - 14 * dp, dariBawah = true) else ucapanBaru(c, atasKabar)
    }

    /** Pertahanan yang sudah berdiri menurut petak dan pihaknya, untuk menyambung ruas pagar. */
    internal val petakDinding = HashMap<Int, Bangunan>()

    internal var kotakSah = BooleanArray(0)
    internal var kunciKotak = emptyList<Any?>()
    internal var saatKotak = 0L

    internal val jejakBintang = Path()

    internal var sepulau = permainan.lawanSedaratan()

    internal companion object {
        /** Lama kabar di kiri atas tampak, dalam milidetik. */
        const val LAMA_KABAR = 6000L
        /** Pesan paling tidak tampil selama ini sebelum diganti kabar warga menganggur. */
        const val LAMA_BACA = 2500L
        /** Kotak hijau dan merah tampil sejauh ini dari tengah rancangan, dalam petak. */
        const val JARI_KOTAK = 7
        /** Bagian badan yang terendam saat berenang, dalam satuan setengah lebar petak. */
        const val TENGGELAM = 0.3f
        /** Letak kentongan di antara tombol samping. */
        const val KENTONGAN = 4
        /** Tinggi lantai menara, tempat panahnya dilepas, dalam satuan setengah lebar petak. */
        const val TINGGI_MENARA = 2f
        /** Urutan menggambar ruas jembatan: arah yang di belakang dulu. */
        val URUTAN_JEMBATAN = PotretJalan.ARAH.indices.sortedBy { PotretJalan.ARAH[it].first + PotretJalan.ARAH[it].second }
    }
}
