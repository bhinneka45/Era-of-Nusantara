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
import id.aon.inti.Saluran
import java.io.FileNotFoundException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Pengaturan, sama di layar awal dan di dalam permainan: audio dan cheat. Pembaruan aplikasi
 * (memeriksa, lalu membuka APK di browser, dari saluran Stabil, Beta, atau Alpha) hanya di layar awal ([diAwal]).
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
        const val RILIS = "https://github.com/bhinneka45/Era-of-Nusantara/releases/download"
        const val KUNCI_SALURAN = "saluran"
        const val KREDIT = "Alat musik dan efek suara: rekaman CC0 (VCSL, Kenney, dan kawan-kawan). Lagu menu, persiapan, dan obrolan dari pemilik proyek."
        // Kode cheat permintaan pemilik; bukan rahasia keamanan.
        const val SANDI_CHEAT = "1234"
    }

    private val terpasang: Long = layar.packageManager.getPackageInfo(layar.packageName, 0).let {
        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT >= 28) it.longVersionCode else it.versionCode.toLong()
    }
    private var sibuk = false
    private val simpanan = layar.getSharedPreferences("pembaruan", Activity.MODE_PRIVATE)
    /** Pilihan pemain; null = belum memilih: Stabil, atau Beta selama Stabil belum ada. */
    private var pilihan: Saluran? = Saluran.values().firstOrNull { it.name == simpanan.getString(KUNCI_SALURAN, null) }
    private var saluran = pilihan ?: Saluran.STABIL
    private val tombolSaluran = HashMap<Saluran, Button>()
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
            val baris = LinearLayout(layar)
            panel.isi.addView(baris)
            for (s in Saluran.values()) {
                val wadah = LinearLayout(layar).apply { orientation = LinearLayout.VERTICAL }
                baris.addView(wadah, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                tombolSaluran[s] = panel.tombol(s.label, wadah = wadah) { pilih(s) }
            }
            tombolBaru = panel.tombol("Periksa pembaruan") { periksa() }
            tandai()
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

    private fun pilih(s: Saluran) {
        if (sibuk) return
        pilihan = s
        saluran = s
        simpanan.edit().putString(KUNCI_SALURAN, s.name).apply()
        tandai()
        tulis("Saluran ${s.label}: ${s.keterangan}")
        tombol("Periksa pembaruan") { periksa() }
    }

    private fun tandai() {
        for ((s, t) in tombolSaluran) {
            t.text = if (s == saluran) "✓ ${s.label}" else s.label
            t.alpha = if (s == saluran) 1f else 0.55f
        }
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

    private fun buka(s: Saluran, nama: String) = (URL("$RILIS/${s.tag}/$nama").openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        useCaches = false
    }

    /** Isi rilis satu saluran; [nomor] null bila rilisnya ada tetapi tanpa versi.txt. */
    private class Rilis(val saluran: Saluran, val ada: Boolean, val nomor: Int?, val catatan: String?)

    private fun baca(s: Saluran): Rilis {
        val isi = try {
            buka(s, "versi.txt").inputStream.bufferedReader().use { it.readText() }
        } catch (e: FileNotFoundException) {
            val apk = buka(s, "AgeOfNusantara.apk").apply { requestMethod = "HEAD" }
            return Rilis(s, apk.responseCode == HttpURLConnection.HTTP_OK, null, null).also { apk.disconnect() }
        }
        val nomor = Pembaruan.nomor(isi) ?: error("versi.txt tidak terbaca")
        // Rilis lama tidak punya catatan, jadi kegagalannya diabaikan.
        val catatan = runCatching {
            buka(s, "catatan.txt").inputStream.bufferedReader().use { it.readText() }.trim()
        }.getOrNull()
        return Rilis(s, true, nomor, catatan)
    }

    private fun periksa(): Unit = latar("Memeriksa...", {
        val hasil = baca(saluran)
        if (!hasil.ada && pilihan == null && hasil.saluran == Saluran.STABIL) baca(Saluran.BETA) else hasil
    }) { rilis ->
        saluran = rilis.saluran
        tandai()
        val nama = rilis.saluran.label
        val nomor = rilis.nomor
        when {
            !rilis.ada -> {
                tulis("Rilis $nama belum tersedia.")
                tombol("Periksa lagi") { periksa() }
            }
            nomor == null || Pembaruan.adaBaru(terpasang, nomor) -> {
                val apa = if (nomor == null) "Rilis $nama tersedia." else "Tersedia $nama build $nomor."
                tulis(
                    "$apa\nSetelah terunduh di browser, buka berkasnya untuk memasang." +
                        (rilis.catatan?.let { "\n\n$it" } ?: ""),
                )
                tombol("Unduh di browser") { unduh() }
            }
            else -> {
                tulis(
                    if (nomor.toLong() == terpasang) "Sudah versi $nama terbaru."
                    else "$nama masih build $nomor, lebih lama dari yang terpasang. Android tidak bisa " +
                        "memasang versi lama di atasnya; tunggu build $nama yang lebih baru.",
                )
                tombol("Periksa lagi") { periksa() }
            }
        }
    }

    /** Browser yang mengunduh; pemasangannya dikonfirmasi pemain dari unduhan itu. */
    private fun unduh() {
        try {
            layar.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$RILIS/${saluran.tag}/AgeOfNusantara.apk")))
        } catch (e: ActivityNotFoundException) {
            tulis("Tidak ada browser di HP ini.")
        }
    }
}
