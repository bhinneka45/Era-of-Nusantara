package id.aon.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import id.aon.inti.Bunyi
import java.io.IOException

/** Efek suara dan musik latar dari assets/suara (rekaman asli, dirakit oleh tools/buat_suara.py). */
class Suara(private val konteks: Context) {
    private val pilihan = konteks.getSharedPreferences("suara", Context.MODE_PRIVATE)
    private val atribut = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val kolam = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(atribut).build()
    // Tiap bunyi punya beberapa rekaman (nama_0, nama_1, ...) yang dipakai bergantian.
    private val berkas = konteks.assets.list("suara").orEmpty()
    private val efek: Map<Bunyi, IntArray> = Bunyi.values().associateWith { ragam(it.name.lowercase()) }
    private val pilih = ragam("pilih")
    private val terakhir = LongArray(Bunyi.values().size)
    private var musik: MediaPlayer? = null
    /** Kerajaan yang musiknya diminta; null = hening. */
    private var diinginkan: String? = null
    private var diputar: String? = null

    private fun ragam(nama: String): IntArray {
        val pola = Regex("${nama}_\\d+\\.ogg")
        return berkas.filter(pola::matches).sorted()
            .map { konteks.assets.openFd("suara/$it").use { isi -> kolam.load(isi, 1) } }
            .toIntArray()
    }

    private fun mainkan(ragam: IntArray, keras: Float, nada: Float) {
        if (ragam.isNotEmpty()) kolam.play(ragam.random(), keras, keras, 1, 0, nada)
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
        if (!efekHidup) return
        val kini = SystemClock.uptimeMillis()
        if (kini - terakhir[b.ordinal] < jeda(b)) return
        terakhir[b.ordinal] = kini
        val keras = when (b) {
            Bunyi.TEBANG, Bunyi.TAMBANG, Bunyi.PETIK, Bunyi.TERNAK, Bunyi.BANGUN -> 0.5f
            Bunyi.PUKUL, Bunyi.GUGUR, Bunyi.UNIT_JADI -> 0.7f
            else -> 1f
        }
        // Nada sedikit diacak agar ulangan tidak terdengar sama persis.
        val nada = if (b <= Bunyi.PUKUL) 0.94f + Math.random().toFloat() * 0.12f else 1f
        mainkan(efek.getValue(b), keras, nada)
    }

    fun ketukPilih() {
        if (efekHidup) mainkan(pilih, 0.6f, 1f)
    }

    private fun jeda(b: Bunyi) = when (b) {
        Bunyi.TEBANG, Bunyi.TAMBANG, Bunyi.PETIK, Bunyi.BANGUN -> 300L
        // Suara hewan panjang: sesekali saja.
        Bunyi.TERNAK -> 4000L
        Bunyi.PUKUL -> 140L
        Bunyi.GUGUR, Bunyi.ROBOH -> 250L
        else -> 0L
    }

    /** Musik menurut kerajaan pemain selama layar permainan tampak; null = berhenti. */
    fun putarMusik(kerajaan: String?) {
        diinginkan = kerajaan?.lowercase()
        aturMusik()
    }

    private fun aturMusik() {
        val mau = diinginkan?.takeIf { musikHidup }
        if (mau == null) {
            musik?.takeIf { it.isPlaying }?.pause()
            return
        }
        if (mau != diputar) {
            musik?.release()
            musik = buatMusik(mau)
            diputar = mau.takeIf { musik != null }
        }
        musik?.takeIf { !it.isPlaying }?.start()
    }

    private fun buatMusik(kerajaan: String): MediaPlayer? = try {
        MediaPlayer().apply {
            setAudioAttributes(atribut)
            konteks.assets.openFd("suara/musik_$kerajaan.ogg").use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            isLooping = true
            setVolume(0.4f, 0.4f)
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
}
