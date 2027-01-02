package id.aon.inti

/** Satu kubu: unit, bangunan, dan persediaannya. Bangunan pusatnya selalu yang pertama. */
internal class Pihak(val nomor: Int, val kerajaan: Kerajaan, var kendali: Kendali, var kesulitan: Kesulitan) {
    /** Sisa detik sebelum Jagabaya memukul kentongan lagi untuk Penyusup, Telik, dan pasukan musuh. */
    val jagaSunyi = FloatArray(3)

    val profil = DaftarKerajaan.dari(kerajaan.kode)
    /** Satuan yang hanya dimiliki kerajaan ini. */
    val satuanKhas = JenisUnit.khas(kerajaan.kode)
    val kelebihan = profil?.kelebihan ?: Kelebihan.BIASA
    val manusia get() = kendali == Kendali.MANUSIA
    /** Yang memutuskan bila [kendali] = KOMPUTER. */
    var komputer: Komputer? = null
    /** Hanya pihak yang dimainkan orang. */
    var kabut: Kabut? = null
    /** Bangunan pusatnya sudah roboh. */
    var kalah = false
    /** Cheat: semua biaya tidak memotong stok, dan bangunan tanpa biaya. */
    var takTerbatas = false
    var bangunGratis = false
    val unit = ArrayList<Warga>()
    val gedung = ArrayList<Bangunan>()
    val stok = IntArray(Sumber.values().size)
    /** Pengali harga tiap sumber di pasarnya, lihat [Dagang]. */
    val harga = FloatArray(Sumber.values().size) { 1f }
    val candi get() = gedung[0]
    var zaman = Zaman.WANUA
    /** Detik penelitian zaman berikutnya; kurang dari nol bila tidak sedang diteliti. */
    var naik = -1f
    /** Tingkat tiap [Ilmu], yang sedang ditempa, dan detik pengerjaannya. */
    val ilmu = IntArray(Ilmu.values().size)
    var tempa: Ilmu? = null
    var lamaTempa = 0f
    val berbengkel get() = gedung.any { it.jenis == JenisBangunan.BENGKEL && it.selesai && !it.runtuh }

    /** Istana yang sudah jadi memberi buff; hanya boleh satu. */
    val berIstana get() = gedung.any { it.jenis == JenisBangunan.ISTANA && it.selesai && !it.runtuh }
    /** Pengali kecepatan kerja: zaman, ditambah wibawa istana dan perkakas dari bengkel. */
    val lajuKerja get() = zaman.lajuKerja * (if (berIstana) 1f + zaman.bonusIstana else 1f) *
        (1f + Ilmu.PERKAKAS_PER_TINGKAT * ilmu[Ilmu.PERKAKAS.ordinal])
    /** Ibu kota menampung [Permainan.KAPASITAS_AWAL], tiap rumah menambah. Tambahan istana berlaku juga di atas batas rumah. */
    val kapasitas get() = (if (berIstana) zaman.pendudukIstana else 0) + kelebihan.kapasitas + minOf(
        Permainan.KAPASITAS_MAKS,
        Permainan.KAPASITAS_AWAL + gedung.count {
            it.jenis == JenisBangunan.RUMAH && it.gambar == null && it.selesai && !it.runtuh
        } * Permainan.PER_RUMAH,
    )
    val penduduk get() = unit.sumOf { if (it.pegawai) 0 else it.jenis.tempat }
    /** Unit hidup ditambah yang sedang dilatih. */
    val terisi get() = penduduk + gedung.sumOf { b -> b.daftarLatih.sumOf { it.unit.tempat } }
    val istana get() = gedung.firstOrNull { it.jenis == JenisBangunan.ISTANA && it.selesai && !it.runtuh }
    /** Rumah giliran ditarik pajak hari ini, hari penetapannya, dan urutan gilirannya. Tidak disimpan. */
    val pajakHariIni = ArrayDeque<Bangunan>()
    var hariPajak = -1
    var giliranPajak = 0
    /** Jeda sebelum pegawai baru datang. */
    var jedaPegawai = Permainan.DETIK_PEGAWAI
    var jedaTukang = Permainan.DETIK_TUKANG
    /** Sisa waktu tukang menganggap keadaan belum aman. */
    var terancam = 0f
    /** Kentongan sudah dipukul: warga berlindung di dalam bangunan. */
    var berlindung = false
}
