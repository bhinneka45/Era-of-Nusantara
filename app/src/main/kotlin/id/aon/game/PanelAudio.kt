package id.aon.game

import android.content.Context
import android.content.res.ColorStateList
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/** Bagian audio: hidup/mati dan slider volume untuk musik latar dan efek suara. */
fun panelAudio(konteks: Context, suara: Suara) = LinearLayout(konteks).apply {
    orientation = LinearLayout.VERTICAL

    fun atur(nama: String, hidup: Boolean, volume: Int, ubahHidup: (Boolean) -> Unit, ubahVolume: (Int) -> Unit, dilepas: () -> Unit) {
        val label = TextView(konteks).apply {
            text = "Volume ${nama.lowercase()}: $volume%"
            setTextColor(Gaya.REDUP)
        }
        val slider = SeekBar(konteks).apply {
            max = 100
            progress = volume
            isEnabled = hidup
            progressTintList = ColorStateList.valueOf(Gaya.EMAS)
            thumbTintList = ColorStateList.valueOf(Gaya.EMAS)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, nilai: Int, dariPemain: Boolean) {
                    ubahVolume(nilai)
                    label.text = "Volume ${nama.lowercase()}: $nilai%"
                }

                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) = dilepas()
            })
        }
        addView(CheckBox(konteks).apply {
            text = nama
            setTextColor(Gaya.TEKS)
            buttonTintList = ColorStateList.valueOf(Gaya.EMAS)
            isChecked = hidup
            setOnCheckedChangeListener { _, v ->
                ubahHidup(v)
                slider.isEnabled = v
            }
        })
        addView(label)
        addView(slider)
    }

    atur("Musik latar", suara.musikHidup, suara.volumeMusik, { suara.musikHidup = it }, { suara.volumeMusik = it }) {}
    // Contoh bunyi saat slider dilepas, supaya volumenya bisa dikira-kira.
    atur("Efek suara", suara.efekHidup, suara.volumeEfek, { suara.efekHidup = it }, { suara.volumeEfek = it }) { suara.ketukPilih() }
}
