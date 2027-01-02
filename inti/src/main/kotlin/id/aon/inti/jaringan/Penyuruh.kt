package id.aon.inti.jaringan

import id.aon.inti.KapalAsing
import id.aon.inti.alasanTidakBisaJualAsing
import id.aon.inti.alasanTidakBisaPedagang
import id.aon.inti.rencanaJalanVasal
import id.aon.inti.alasanTidakBisaUpeti
import id.aon.inti.statusKampung
import id.aon.inti.Sikap
import id.aon.inti.alasanTidakBisaGerbang
import id.aon.inti.bisaDiserbu
import id.aon.inti.bisaMelawan
import id.aon.inti.panen
import id.aon.inti.Bangunan
import id.aon.inti.Ilmu
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Latihan
import id.aon.inti.Permainan
import id.aon.inti.Sumber
import id.aon.inti.Warga
import id.aon.inti.alasanTidakBisaBeli
import id.aon.inti.alasanTidakBisaJual
import id.aon.inti.alasanTidakBisaPindah
import id.aon.inti.butuhPekerja
import id.aon.inti.calonPekerja
import id.aon.inti.puingDekat

/**
 * Semua yang bisa disuruh pemain dari layar, untuk unit yang sedang dipilihnya. Saat bermain
 * sendiri perintahnya langsung dijalankan. Saat bermain bersama ([kirim] diisi) perintahnya dikirim
 * ke server dan baru terjadi pada giliran yang sama di semua HP, sehingga jumlah yang dikembalikan
 * hanya perkiraan. Penonton tidak bisa menyuruh siapa pun.
 */
class Penyuruh(private val p: Permainan, private val kirim: ((String) -> Unit)? = null) {
    private val terpilih get() = p.warga.filter { it.terpilih }
    private val wargaTerpilih get() = terpilih.filter { !it.prajurit }

    private fun suruh(jenis: Perintah.Jenis, regu: List<Warga>, vararg angka: Int, perkiraan: Int = regu.size): Int {
        if (p.penonton || p.hasil != null || p.kalah(p.sudut) || jenis.perluUnit && regu.isEmpty()) return 0
        val isi = Perintah(jenis, regu.map { it.id }, *angka)
        if (kirim == null) return isi.jalankan(p, p.sudut)
        kirim.invoke(isi.tulis())
        return perkiraan
    }

    private fun suruh(jenis: Perintah.Jenis, vararg angka: Int) = suruh(jenis, emptyList(), *angka, perkiraan = 1) > 0

    private fun milikku(b: Bangunan) = b.pihak == p.sudut && !b.runtuh

    fun jalan(x: Int, y: Int) = suruh(Perintah.Jenis.JALAN, terpilih, x, y)
    /** Yang tidak bersenjata, atau kapal yang tidak bisa mencapai sasarannya, tidak ikut. */
    fun serang(w: Warga) = if (w.pihak == p.sudut || w.tidur) 0
    else suruh(Perintah.Jenis.SERANG_UNIT, terpilih.filter { it.jenis.daya > 0 && (it.jenis.laut == w.jenis.laut || p.bisaMelawan(it, w)) }, w.id)
    fun serang(b: Bangunan) = if (b.pihak == p.sudut || b.runtuh) 0
    else suruh(Perintah.Jenis.SERANG_GEDUNG, terpilih.filter { it.jenis.daya > 0 && (!it.jenis.laut || p.bisaDiserbu(it, b)) }, b.id)
    fun kumpulkan(x: Int, y: Int) = when {
        p.peta.ikanDi(x, y) -> suruh(Perintah.Jenis.KUMPULKAN, terpilih.filter { it.jenis == JenisUnit.PERAHU }, x, y)
        p.peta.sumberDi(x, y) == null -> 0
        else -> suruh(Perintah.Jenis.KUMPULKAN, wargaTerpilih, x, y)
    }
    /** Tunggul, bekas semak, atau puing. */
    fun bersihkan(x: Int, y: Int) = if (p.peta.tunasDi(x, y) == null && p.puingDekat(x, y) == null) 0 else suruh(Perintah.Jenis.BERSIHKAN, wargaTerpilih, x, y)
    fun garap(b: Bangunan) =
        if (!milikku(b) || !b.selesai || b.jenis.panen <= 0f) 0 else suruh(Perintah.Jenis.GARAP, wargaTerpilih, b.id)

    fun lanjutkanBangun(b: Bangunan) =
        if (!milikku(b) || b.selesai && !b.rusak) 0 else suruh(Perintah.Jenis.LANJUTKAN, wargaTerpilih, b.id)

    fun bangun(jenis: JenisBangunan, x: Int, y: Int) =
        p.alasanTidakBisaBangun(jenis) == null && p.bisaBangun(jenis, x, y) &&
            suruh(Perintah.Jenis.BANGUN, wargaTerpilih, jenis.ordinal, x, y) > 0

    /** Pagar atau benteng dari titik ke titik. Alasannya bila tidak bisa: [Permainan.alasanTidakBisaPagar]. */
    fun pagar(jenis: JenisBangunan, x0: Int, y0: Int, x1: Int, y1: Int) =
        p.alasanTidakBisaPagar(p.rencanaPagar(jenis, x0, y0, x1, y1)) == null &&
            suruh(Perintah.Jenis.PAGAR, wargaTerpilih, jenis.ordinal, x0, y0, x1, y1) > 0

    fun upeti(i: Int) = p.alasanTidakBisaUpeti(i) == null && suruh(Perintah.Jenis.UPETI, i)
    fun serbuKampung(i: Int, kunci: Int = -1) = p.statusKampung(i).let { s ->
        if (s.tuan == p.sudut) 0 else suruh(Perintah.Jenis.SERBU, terpilih.filter { it.tempur && !it.jenis.laut && it.jenis.daya > 0 }, i, kunci)
    }

    fun pedagang(b: Bangunan) = milikku(b) && p.alasanTidakBisaPedagang(b) == null && suruh(Perintah.Jenis.PEDAGANG, b.id)

    fun jalanVasal(i: Int) = p.rencanaJalanVasal(i).halangan == null && suruh(Perintah.Jenis.JALAN_VASAL, i)

    fun isiMenara(b: Bangunan): Int {
        if (!milikku(b) || b.jenis != JenisBangunan.MENARA || !b.selesai) return 0
        val regu = terpilih.filter { it.jenis.muatMenara }
        val muat = maxOf(0, b.jenis.tampung - b.penghuni)
        return if (muat == 0) 0 else suruh(Perintah.Jenis.ISI_MENARA, regu, b.id, perkiraan = minOf(regu.size, muat))
    }

    /** Yang darat dari unit terpilih naik ke [kapal]; keduanya bertemu di pantai terdekat. */
    fun naikKapal(kapal: Warga): Int {
        if (kapal.pihak != p.sudut || kapal.jenis.muat == 0) return 0
        val regu = terpilih.filter { !it.jenis.laut }
        return if (kapal.isiKapal >= kapal.jenis.muat) 0 else suruh(Perintah.Jenis.NAIK_KAPAL, regu, kapal.id)
    }

    fun turunkanPenumpang() = suruh(Perintah.Jenis.TURUN_KAPAL, terpilih.filter { it.penumpang.isNotEmpty() })

    fun kosongkanMenara(b: Bangunan) = milikku(b) && suruh(Perintah.Jenis.KOSONGKAN_MENARA, b.id)
    fun gerbang(b: Bangunan) = p.alasanTidakBisaGerbang(b) == null && suruh(Perintah.Jenis.GERBANG, b.id)
    fun bongkar(b: Bangunan) = milikku(b) && b.jenis != JenisBangunan.CANDI && suruh(Perintah.Jenis.BONGKAR, b.id)
    /** Alasannya bila tidak bisa: [alasanTidakBisaPindah], atau letaknya tidak sah. */
    fun pindah(b: Bangunan, x: Int, y: Int) = milikku(b) && p.alasanTidakBisaPindah(b) == null &&
        p.bisaBangun(b.jenis, x, y, kecuali = b) && suruh(Perintah.Jenis.PINDAH, b.id, x, y)
    /** Kirim satu warga lagi ke [b]: yang menganggur, atau yang sudah bertugas di tempat lain. */
    fun tempatkan(b: Bangunan, menganggur: Boolean) = milikku(b) && p.butuhPekerja(b) &&
        p.calonPekerja(b, menganggur).isNotEmpty() && suruh(Perintah.Jenis.TEMPATKAN, b.id, if (menganggur) 1 else 0)
    /** Kirim satu warga lagi ke sumber atau ladang di (x, y). */
    fun kerahkan(x: Int, y: Int, menganggur: Boolean) = suruh(Perintah.Jenis.KERAHKAN, x, y, if (menganggur) 1 else 0)
    /** Semua yang terpilih mulai menjelajah; bila sudah semua, berhenti. */
    fun jelajah(): Int {
        val regu = terpilih.filter { !it.pegawai }
        return if (regu.isEmpty()) 0 else suruh(Perintah.Jenis.JELAJAH, regu, if (regu.any { !it.jelajah }) 1 else 0)
    }
    /** Sikap pasukan terpilih. */
    fun sikap(s: Sikap) = suruh(Perintah.Jenis.SIKAP, terpilih.filter { it.tempur }, s.ordinal)
    fun sikapBarak(b: Bangunan, s: Sikap) = milikku(b) && suruh(Perintah.Jenis.SIKAP_BARAK, b.id, s.ordinal)
    fun jual(jenis: Sumber) = p.alasanTidakBisaJual(jenis) == null && suruh(Perintah.Jenis.JUAL, jenis.ordinal)
    fun beli(jenis: Sumber) = p.alasanTidakBisaBeli(jenis) == null && suruh(Perintah.Jenis.BELI, jenis.ordinal)
    /** Jawab saudagar asing: jual satu muatan [jenis], atau tolak bila null. */
    fun jawabTawaran(k: KapalAsing, jenis: Sumber?) =
        (jenis == null || p.alasanTidakBisaJualAsing(k, jenis) == null) && suruh(Perintah.Jenis.TAWARAN, k.id, jenis?.ordinal ?: -1)
    fun pintu(b: Bangunan) = milikku(b) && b.kawanan != null && suruh(Perintah.Jenis.PINTU, b.id)
    fun latih(b: Bangunan, l: Latihan) =
        milikku(b) && p.alasanTidakBisaLatih(b, l) == null && suruh(Perintah.Jenis.LATIH, b.id, l.ordinal)

    /** Petak bangunan itu sendiri = hapus titik kumpulnya. */
    fun titikKumpul(b: Bangunan, x: Int, y: Int) =
        milikku(b) && b.latihan.isNotEmpty() && suruh(Perintah.Jenis.TITIK_KUMPUL, b.id, x, y)

    fun naikZaman() = p.alasanTidakBisaNaik() == null && suruh(Perintah.Jenis.NAIK_ZAMAN)
    fun tempa(i: Ilmu) = p.alasanTidakBisaTempa(i) == null && suruh(Perintah.Jenis.TEMPA, i.ordinal)
    fun kentongan() = suruh(Perintah.Jenis.KENTONGAN, if (p.berlindung) 0 else 1)
}
