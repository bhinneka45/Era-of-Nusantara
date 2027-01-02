package id.aon.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import id.aon.inti.Bunyi
import java.io.IOException

/** Efek suara dan musik latar dari assets/suara (dirakit oleh tools/buat_suara.py, musik kerajaan lain oleh tools/buat_musik.py). */
class Suara(private val konteks: Context) {
    private val pilihan = konteks.getSharedPreferences("suara", Context.MODE_PRIVATE)
    private val atribut = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val kolam = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(atribut).build()
    // Tiap bunyi punya beberapa rekaman (nama_0, nama_1, ...) yang dipakai bergantian.
    private val berkas = konteks.assets.list("suara").orEmpty()
    // Bunyi kerja dan tempur dipakai bersama; tanda bunyi (kabar) berbeda tiap kerajaan.
    private val efek: Map<Bunyi, IntArray> = Bunyi.values().associateWith { ragam(it.name.lowercase()) }
    private val tanda: Map<String, Map<Bunyi, IntArray>> = listOf("sriwijaya", "melayu").associateWith { kerajaan ->
        Bunyi.values().associateWith { ragam("${it.name.lowercase()}_$kerajaan") }
    }
    /** Kerajaan pemain, penentu tanda bunyi; tetap diingat saat musik berhenti. */
    private var kerajaanPemain = "sriwijaya"
    private val pilih = ragam("pilih")
    private val terakhir = LongArray(Bunyi.values().size)
    private var musik: MediaPlayer? = null
    /** Lagu yang diminta (kode kerajaan, "menu", "room", atau "chat"); null = hening. */
    private var diinginkan: String? = null
    private var diputar: String? = null
    private val posisi = HashMap<String, Int>()
    /** Tanda serangan (trompet tanduk) tiap kerajaan, dimuat saat kerajaannya dimainkan. */
    private val tandaSerang = HashMap<String, Int>()
    private var kodePemain: String? = null
    private var sedangPerang = false

    private fun ragam(nama: String): IntArray {
        val pola = Regex("${nama}_\\d+\\.ogg")
        return berkas.filter(pola::matches).sorted()
            .map { konteks.assets.openFd("suara/$it").use { isi -> kolam.load(isi, 1) } }
            .toIntArray()
    }

    private fun mainkan(ragam: IntArray, keras: Float, nada: Float, utama: Int = 1) {
        val v = keras * volumeEfek / 100f
        if (ragam.isNotEmpty()) kolam.play(ragam.random(), v, v, utama, 0, nada)
    }

    var volumeMusik = pilihan.getInt("volumeMusik", 100)
        set(v) {
            field = v
            pilihan.edit().putInt("volumeMusik", v).apply()
            musik?.let(::aturVolume)
        }

    var volumeEfek = pilihan.getInt("volumeEfek", 100)
        set(v) {
            field = v
            pilihan.edit().putInt("volumeEfek", v).apply()
        }

    private fun aturVolume(m: MediaPlayer) {
        val v = VOLUME_MUSIK * volumeMusik / 100f
        m.setVolume(v, v)
    }

    var efekHidup = pilihan.getBoolean("efek", true)
        set(v) {
            field = v
            pilihan.edit().putBoolean("efek", v).apply()
        }

    var musikHidup = pilihan.getBoolean("musik", true)
        set(v) {
            field = v
            pilihan.edit().putBoolean("musik", v).apply()
            aturMusik()
        }

    /** Banyak unit bekerja serentak: tiap jenis bunyi diberi jarak supaya tidak jadi bising. */
    fun bunyikan(b: Bunyi) {
        // Permainan tamat: musik latar berhenti supaya bunyi menang atau kalah terdengar jelas.
        if (b == Bunyi.MENANG || b == Bunyi.KALAH) hentikanMusik()
        if (!efekHidup) return
        val kini = SystemClock.uptimeMillis()
        if (kini - terakhir[b.ordinal] < jeda(b)) return
        terakhir[b.ordinal] = kini
        if (b == Bunyi.DISERANG) tandaSerang[kodePemain]?.let { return mainkan(intArrayOf(it), 1f, 1f, utama = 2) }
        val keras = when (b) {
            Bunyi.TEBANG, Bunyi.TAMBANG, Bunyi.PETIK, Bunyi.TERNAK, Bunyi.TERNAK_AYAM, Bunyi.TERNAK_DOMBA, Bunyi.BANGUN -> 0.5f
            Bunyi.PUKUL, Bunyi.GUGUR, Bunyi.UNIT_JADI, Bunyi.DEWASA, Bunyi.PANGKAT -> 0.7f
            Bunyi.PANAH -> 0.6f
            Bunyi.JARING -> 0.45f
            Bunyi.CETBANG -> 0.9f
            Bunyi.KENTONGAN, Bunyi.KENTONGAN_AMAN, Bunyi.KENTONGAN_PENYUSUP, Bunyi.KENTONGAN_TELIK, Bunyi.KENTONGAN_MUSUH -> 0.9f
            else -> 1f
        }
        // Nada sedikit diacak agar ulangan tidak terdengar sama persis.
        val nada = if (b <= Bunyi.PUKUL || b == Bunyi.PANAH || b == Bunyi.CETBANG || b == Bunyi.JARING) 0.94f + Math.random().toFloat() * 0.12f else 1f
        val khas = tanda.getValue(kerajaanPemain).getValue(b)
        // Kabar yang tidak punya rekaman sendiri memakai tanda bunyi yang serupa.
        val pengganti = when (b) {
            Bunyi.DEWASA, Bunyi.PANGKAT -> Bunyi.UNIT_JADI
            Bunyi.KERAJAAN_RUNTUH -> Bunyi.ZAMAN
            Bunyi.TEMPA -> Bunyi.BANGUNAN_SELESAI
            else -> null
        }
        if (pengganti != null) return mainkan(tanda.getValue(kerajaanPemain).getValue(pengganti), keras, 1f, utama = 2)
        if (khas.isNotEmpty()) mainkan(khas, keras, nada, utama = 2) else mainkan(efek.getValue(b), keras, nada)
    }

    fun ketukPilih() {
        if (efekHidup) mainkan(pilih, 0.6f, 1f)
    }

    private fun jeda(b: Bunyi) = when (b) {
        Bunyi.TEBANG, Bunyi.TAMBANG, Bunyi.PETIK, Bunyi.BANGUN -> 300L
        // Suara hewan panjang: sesekali saja.
        Bunyi.TERNAK, Bunyi.TERNAK_AYAM, Bunyi.TERNAK_DOMBA -> 4000L
        Bunyi.PUKUL, Bunyi.PANAH -> 140L
        Bunyi.GUGUR, Bunyi.ROBOH, Bunyi.KARAM, Bunyi.CETBANG -> 250L
        Bunyi.JARING -> 1500L
        else -> 0L
    }

    /**
     * Lagu menurut nama: kode kerajaan selama permainan, lagu layar di luarnya; null = berhenti.
     * Tanda bunyi kabar tetap dua ragam, menurut [rumpun] ([RupaKerajaan.rumpun]).
     */
    fun putarMusik(kerajaan: String?, rumpun: String? = null) {
        diinginkan = kerajaan
        sedangPerang = false
        rumpun?.let { if (it in tanda) kerajaanPemain = it }
        if (kerajaan != null && rumpun != null) siapkanTanda(kerajaan)
        aturMusik()
        lupakanPerang()
    }

    /** Selagi [ya], musik kerajaan diganti musik perangnya; sesudahnya disambung lagi. */
    fun perang(ya: Boolean) {
        if (ya == sedangPerang) return
        sedangPerang = ya
        aturMusik()
        if (!ya) lupakanPerang()
    }

    /** Pertempuran berikutnya memulai musik perang dari awal. */
    private fun lupakanPerang() {
        posisi.keys.removeAll { it.startsWith("perang_") }
    }

    private fun siapkanTanda(kode: String) {
        kodePemain = kode
        if (kode in tandaSerang) return
        try {
            tandaSerang[kode] = konteks.assets.openFd("suara/tanda_$kode.ogg").use { kolam.load(it, 1) }
        } catch (e: IOException) {
            // Tanpa berkasnya, tanda lama yang dipakai.
        }
    }

    /** Berhenti sama sekali; permainan berikutnya memulai lagu dari awal. */
    private fun hentikanMusik() {
        diinginkan = null
        posisi.clear()
        musik?.release()
        musik = null
        diputar = null
    }

    private fun aturMusik() {
        val mau = diinginkan?.takeIf { musikHidup }?.let { if (sedangPerang && it == kodePemain) "perang_$it" else it }
        if (mau == null) {
            musik?.takeIf { it.isPlaying }?.pause()
            return
        }
        if (mau != diputar) {
            // Lagu yang ditinggalkan nanti disambung dari tempatnya, mis. sesudah obrolan ditutup.
            diputar?.let { lama -> musik?.let { posisi[lama] = it.currentPosition } }
            musik?.release()
            musik = buatMusik(mau)?.also { m -> posisi[mau]?.let(m::seekTo) }
            diputar = mau.takeIf { musik != null }
        }
        musik?.takeIf { !it.isPlaying }?.start()
    }

    private fun buatMusik(kerajaan: String): MediaPlayer? = try {
        MediaPlayer().apply {
            setAudioAttributes(atribut)
            konteks.assets.openFd("suara/musik_$kerajaan.ogg").use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            isLooping = true
            aturVolume(this)
            prepare()
        }
    } catch (e: IOException) {
        null
    }

    fun lepas() {
        musik?.release()
        musik = null
        diputar = null
        kolam.release()
    }

    private companion object {
        /** Volume musik pada slider penuh; di bawah efek supaya tanda bunyi tetap terdengar. */
        const val VOLUME_MUSIK = 0.4f
    }
}
