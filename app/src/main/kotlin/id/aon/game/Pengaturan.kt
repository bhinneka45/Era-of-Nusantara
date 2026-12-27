package id.aon.game

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import id.aon.inti.JenisUnit
import id.aon.inti.Pembaruan
import id.aon.inti.Permainan
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Pengaturan, sama di layar awal dan di dalam permainan: audio dan cheat. Pembaruan aplikasi
 * (memeriksa, lalu membuka APK rilis uji di browser) hanya di layar awal ([diAwal]).
 */
class Pengaturan(
    private val layar: Activity,
    private val suara: Suara,
    private val diAwal: Boolean,
    private val permainan: () -> Permainan?,
    private val ditutup: () -> Unit = {},
    /** false saat bermain bersama: cheat di satu HP akan membuat permainannya berbeda dari yang lain. */
    private val bolehCheat: Boolean = true,
) {
    private companion object {
        const val RILIS = "https://github.com/yourbestregard/Era-of-Nusantara/releases/download/uji"
        const val KREDIT = "Alat musik dan efek suara: rekaman CC0 (VCSL, Kenney, dan kawan-kawan)."
        // Kode cheat permintaan pemilik; bukan rahasia keamanan.
        const val SANDI_CHEAT = "1234"
    }

    private val terpasang: Long = layar.packageManager.getPackageInfo(layar.packageName, 0).let {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong()
    }
    private var sibuk = false
    private val panel = Panel(layar, "Pengaturan")
    private lateinit var keterangan: TextView
    private lateinit var tombolBaru: Button

    fun tampilkan() {
        panel.bagian("Audio")
        panel.isi.addView(panelAudio(layar, suara))
        if (bolehCheat) {
            panel.bagian("Cheat")
            val cheat = LinearLayout(layar).apply { orientation = LinearLayout.VERTICAL }
            panel.isi.addView(cheat)
            panel.tombol("Buka cheat", wadah = cheat) { mintaSandi(cheat) }
        }
        if (diAwal) {
            panel.bagian("Pembaruan")
            keterangan = panel.teks("", 12f, Gaya.REDUP)
            keterangan.text = "Versi terpasang: build $terpasang"
            panel.isi.addView(keterangan)
            tombolBaru = panel.tombol("Periksa pembaruan") { periksa() }
            panel.isi.addView(panel.teks(KREDIT, 11f, Gaya.REDUP))
        }
        panel.tombol(if (diAwal) "Tutup" else "Kembali", utama = true) {
            panel.tutup()
            ditutup()
        }
        panel.dialog.setOnCancelListener { ditutup() }
        panel.tampil()
    }

    private fun mintaSandi(wadah: LinearLayout) {
        if (permainan() == null) {
            Toast.makeText(layar, "Mulai permainan dulu", Toast.LENGTH_SHORT).show()
            return
        }
        wadah.removeAllViews()
        val isian = EditText(layar).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Kata sandi"
            setTextColor(Gaya.TEKS)
            setHintTextColor(Gaya.REDUP)
        }
        wadah.addView(isian)
        panel.tombol("Masuk", wadah = wadah) {
            if (isian.text.toString() == SANDI_CHEAT) menuCheat(wadah)
            else Toast.makeText(layar, "Kata sandi salah", Toast.LENGTH_SHORT).show()
        }
    }

    private fun menuCheat(wadah: LinearLayout) {
        val p = permainan() ?: return
        wadah.removeAllViews()
        fun saklar(teks: String, nyala: Boolean, ubah: (Boolean) -> Unit) = wadah.addView(
            CheckBox(layar).apply {
                text = teks
                isChecked = nyala
                setTextColor(Gaya.TEKS)
                buttonTintList = ColorStateList.valueOf(Gaya.EMAS)
                setOnCheckedChangeListener { _, v -> ubah(v) }
            },
        )
        fun tambah(jenis: JenisUnit, banyak: Int) = panel.tombol("Tambah $banyak ${jenis.nama}", wadah = wadah) {
            val n = p.tambahPasukan(jenis, banyak)
            val pesan = if (n > 0) "+$n ${jenis.nama} (penduduk ${p.penduduknya})" else "Sudah maksimum"
            Toast.makeText(layar, pesan, Toast.LENGTH_SHORT).show()
        }
        saklar("Sumber daya tak terbatas", p.sumberTakTerbatas) { p.sumberTakTerbatas = it }
        saklar("Bangun gratis", p.bangunGratis) { p.bangunGratis = it }
        for (j in JenisUnit.values()) if (j.khas == null || j.khas?.kerajaan == p.kerajaan.kode) tambah(j, if (j.tempat > 1 || j.laut) 2 else 5)
    }

    private fun tombol(teks: String, aksi: () -> Unit) {
        tombolBaru.apply {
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
        tombolBaru.isEnabled = false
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
                "Tersedia build $rilis.\nSetelah terunduh di browser, buka berkasnya untuk memasang." +
                    (baru?.let { "\n\n$it" } ?: ""),
            )
            tombol("Unduh di browser") { unduh() }
        } else {
            tulis("Sudah versi terbaru.")
            tombol("Periksa lagi") { periksa() }
        }
    }

    /** Browser yang mengunduh; pemasangannya dikonfirmasi pemain dari unduhan itu. */
    private fun unduh() {
        try {
            layar.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$RILIS/AgeOfNusantara.apk")))
        } catch (e: ActivityNotFoundException) {
            tulis("Tidak ada browser di HP ini.")
        }
    }
}
