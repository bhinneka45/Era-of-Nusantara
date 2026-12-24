package id.aon.game

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import id.aon.inti.Pembaruan
import id.aon.inti.Permainan
import java.io.File
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/** Dialog Pengaturan: memeriksa, mengunduh, dan memasang APK terbaru dari rilis uji di GitHub. */
class Pengaturan(
    private val layar: Activity,
    private val suara: Suara,
    private val permainan: () -> Permainan?,
) {
    private companion object {
        const val RILIS = "https://github.com/bhinneka45/Era-of-Nusantara/releases/download/uji"
        const val KREDIT = "Alat musik dan efek suara: rekaman CC0 (VCSL, Kenney, dan kawan-kawan)."
        // Kode cheat permintaan pemilik; bukan rahasia keamanan.
        const val SANDI_CHEAT = "1234"
    }

    private val terpasang: Long = layar.packageManager.getPackageInfo(layar.packageName, 0).let {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong()
    }
    private var sibuk = false
    /** Catatan rilis yang dibawa APK ini. */
    private val catatan: String by lazy {
        layar.assets.open("catatan_rilis.txt").bufferedReader().use { it.readText() }.trim()
    }
    private lateinit var dialog: AlertDialog
    private lateinit var keterangan: TextView

    fun tampilkan() {
        // Audio dan keterangan berada dalam satu gulungan, supaya muat juga di layar mendatar.
        val tepi = (20 * layar.resources.displayMetrics.density).toInt()
        keterangan = TextView(layar).apply { setPadding(0, tepi, 0, 0) }
        val isi = LinearLayout(layar).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(tepi, tepi / 2, tepi, 0)
            addView(TextView(layar).apply { text = "Audio" })
            addView(panelAudio(layar, suara))
            addView(keterangan)
        }
        keterangan.text = "Versi terpasang: build $terpasang\n\n$catatan\n\n$KREDIT"
        dialog = AlertDialog.Builder(layar)
            .setTitle("Pengaturan")
            .setView(ScrollView(layar).apply { addView(isi) })
            .setPositiveButton("Periksa pembaruan", null)
            .setNegativeButton("Tutup", null)
            .setNeutralButton("Cheat") { _, _ -> mintaSandi() }
            .show()
        // Dipasang setelah show() supaya tombol tidak menutup dialog.
        tombol("Periksa pembaruan") { periksa() }
    }

    private fun mintaSandi() {
        val isian = EditText(layar).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Kata sandi"
        }
        AlertDialog.Builder(layar)
            .setTitle("Cheat")
            .setView(isian)
            .setPositiveButton("Masuk") { _, _ ->
                if (isian.text.toString() == SANDI_CHEAT) menuCheat()
                else Toast.makeText(layar, "Kata sandi salah", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun menuCheat() {
        val p = permainan() ?: run {
            Toast.makeText(layar, "Mulai permainan dulu", Toast.LENGTH_SHORT).show()
            return
        }
        val isi = LinearLayout(layar).apply {
            orientation = LinearLayout.VERTICAL
            val tepi = (20 * resources.displayMetrics.density).toInt()
            setPadding(tepi, tepi / 2, tepi, 0)
        }
        fun saklar(teks: String, nyala: Boolean, ubah: (Boolean) -> Unit) = isi.addView(
            CheckBox(layar).apply {
                text = teks
                isChecked = nyala
                setOnCheckedChangeListener { _, v -> ubah(v) }
            },
        )
        fun tambah(teks: String, prajurit: Boolean) = isi.addView(
            Button(layar).apply {
                text = teks
                setOnClickListener {
                    val n = p.tambahPasukan(prajurit, 5)
                    val apa = if (prajurit) "prajurit" else "warga"
                    val pesan = if (n > 0) "+$n $apa (total ${p.penduduknya} unit)" else "Sudah maksimum"
                    Toast.makeText(layar, pesan, Toast.LENGTH_SHORT).show()
                }
            },
        )
        saklar("Sumber daya tak terbatas", p.sumberTakTerbatas) { p.sumberTakTerbatas = it }
        saklar("Bangun gratis", p.bangunGratis) { p.bangunGratis = it }
        tambah("Tambah 5 warga", false)
        tambah("Tambah 5 prajurit", true)
        AlertDialog.Builder(layar)
            .setTitle("Cheat")
            .setView(ScrollView(layar).apply { addView(isi) })
            .setPositiveButton("Selesai", null)
            .show()
    }

    private fun tombol(teks: String, aksi: () -> Unit) {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).apply {
            text = teks
            isEnabled = true
            setOnClickListener { aksi() }
        }
    }

    private fun tulis(pesan: String) {
        keterangan.text = "Versi terpasang: build $terpasang\n\n$pesan"
    }

    /** Jalankan [kerja] di utas latar; hasilnya diolah di utas tampilan. */
    private fun <T> latar(pesan: String, kerja: () -> T, selesai: (T) -> Unit) {
        if (sibuk) return
        sibuk = true
        tulis(pesan)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = false
        thread {
            val hasil = runCatching(kerja)
            layar.runOnUiThread {
                sibuk = false
                if (layar.isDestroyed) return@runOnUiThread
                hasil.onSuccess(selesai).onFailure {
                    tulis(
                        if (it is FileNotFoundException) "Info versi belum tersedia di rilis."
                        else "Gagal. Periksa koneksi internet, lalu coba lagi.",
                    )
                    tombol("Coba lagi") { periksa() }
                }
            }
        }
    }

    private fun buka(nama: String) = (URL("$RILIS/$nama").openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        useCaches = false
    }

    private fun periksa(): Unit = latar("Memeriksa...", {
        val isi = buka("versi.txt").inputStream.bufferedReader().use { it.readText() }
        val nomor = Pembaruan.nomor(isi) ?: error("versi.txt tidak terbaca")
        // Rilis lama tidak punya catatan, jadi kegagalannya diabaikan.
        nomor to runCatching {
            buka("catatan.txt").inputStream.bufferedReader().use { it.readText() }.trim()
        }.getOrNull()
    }) { (rilis, baru) ->
        if (Pembaruan.adaBaru(terpasang, rilis)) {
            tulis(
                "Tersedia build $rilis.\nAplikasi akan ditutup saat dipasang, tetapi permainanmu disimpan dan bisa dilanjutkan." +
                    (baru?.let { "\n\n$it" } ?: ""),
            )
            tombol("Unduh dan pasang") { unduh() }
        } else {
            tulis("Sudah versi terbaru.\n\n$catatan")
            tombol("Periksa lagi") { periksa() }
        }
    }

    private fun unduh() {
        // Android mewajibkan izin "pasang aplikasi tidak dikenal" untuk aplikasi ini.
        if (!layar.packageManager.canRequestPackageInstalls()) {
            tulis("Izinkan dulu pemasangan dari aplikasi ini, kembali ke game, lalu tekan Unduh lagi.")
            tombol("Unduh dan pasang") { unduh() }
            layar.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${layar.packageName}")),
            )
            return
        }
        latar("Mengunduh...", {
            val berkas = File(layar.cacheDir, "pembaruan.apk")
            val sambungan = buka("AgeOfNusantara.apk")
            sambungan.inputStream.use { masuk -> berkas.outputStream().use { masuk.copyTo(it) } }
            val panjang = sambungan.contentLength
            check(panjang < 0 || berkas.length() == panjang.toLong()) { "unduhan terpotong" }
            pasang(berkas)
        }) {
            tulis("Ikuti konfirmasi pemasangan dari Android.")
            tombol("Unduh ulang") { unduh() }
        }
    }

    private fun pasang(berkas: File) {
        val pemasang = layar.packageManager.packageInstaller
        val parameter = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        parameter.setAppPackageName(layar.packageName)
        val nomor = pemasang.createSession(parameter)
        pemasang.openSession(nomor).use { sesi ->
            sesi.openWrite("apk", 0, berkas.length()).use { keluar ->
                berkas.inputStream().use { it.copyTo(keluar) }
                sesi.fsync(keluar)
            }
            // Harus mutable: sistem menambahkan status pemasangan ke intent ini.
            val bendera = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val balasan = PendingIntent.getBroadcast(layar, nomor, Intent(layar, HasilPasang::class.java), bendera)
            sesi.commit(balasan.intentSender)
        }
        berkas.delete()
    }
}

/** Menerima status dari pemasang Android. */
class HasilPasang : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val konfirmasi = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT) ?: return
                context.startActivity(konfirmasi.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> {}
            else -> Toast.makeText(context, "Pemasangan gagal", Toast.LENGTH_LONG).show()
        }
    }
}
