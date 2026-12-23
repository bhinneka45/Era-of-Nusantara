package id.aon.game

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import id.aon.inti.Bunyi
import java.io.IOException

/** Efek suara dan musik latar dari assets/suara (dibuat oleh tools/buat_suara.py). */
class Suara(private val konteks: Context) {
    private val pilihan = konteks.getSharedPreferences("suara", Context.MODE_PRIVATE)
    private val atribut = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val kolam = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(atribut).build()
    private val efek: Map<Bunyi, Int> = Bunyi.values().associateWith { muat(it.name.lowercase()) }
    private val pilih = muat("pilih")
    private val terakhir = LongArray(Bunyi.values().size)
    private var musik: MediaPlayer? = null
    private var diinginkan = false

    private fun muat(nama: String) = konteks.assets.openFd("suara/$nama.ogg").use { kolam.load(it, 1) }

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
            Bunyi.TEBANG, Bunyi.TAMBANG, Bunyi.PETIK, Bunyi.BANGUN -> 0.45f
            Bunyi.PUKUL, Bunyi.GUGUR, Bunyi.UNIT_JADI -> 0.7f
            else -> 1f
        }
        // Nada sedikit diacak agar ulangan tidak terdengar sama persis.
        val nada = if (b <= Bunyi.PUKUL) 0.9f + Math.random().toFloat() * 0.2f else 1f
        kolam.play(efek.getValue(b), keras, keras, 1, 0, nada)
    }

    fun ketukPilih() {
        if (efekHidup) kolam.play(pilih, 0.6f, 0.6f, 1, 0, 1f)
    }

    private fun jeda(b: Bunyi) = when (b) {
        Bunyi.TEBANG, Bunyi.TAMBANG, Bunyi.PETIK, Bunyi.BANGUN -> 220L
        Bunyi.PUKUL -> 110L
        Bunyi.GUGUR, Bunyi.ROBOH -> 250L
        else -> 0L
    }

    /** Musik berbunyi selama layar permainan tampak. */
    fun putarMusik(ya: Boolean) {
        diinginkan = ya
        aturMusik()
    }

    private fun aturMusik() {
        if (diinginkan && musikHidup) {
            val m = musik ?: buatMusik() ?: return
            musik = m
            if (!m.isPlaying) m.start()
        } else musik?.takeIf { it.isPlaying }?.pause()
    }

    private fun buatMusik(): MediaPlayer? = try {
        MediaPlayer().apply {
            setAudioAttributes(atribut)
            konteks.assets.openFd("suara/musik.ogg").use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            isLooping = true
            setVolume(0.35f, 0.35f)
            prepare()
        }
    } catch (e: IOException) {
        null
    }

    fun lepas() {
        musik?.release()
        musik = null
        kolam.release()
    }
}
