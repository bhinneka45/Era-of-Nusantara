package id.aon.inti

/** [gambar] hanya untuk bangunan yang sudah ada di peta sejak awal. */
class Bangunan(
    val jenis: JenisBangunan,
    x: Int,
    y: Int,
    val pihak: Int = PEMAIN,
    val setengahX: Int = jenis.setengah,
    val setengahY: Int = jenis.setengah,
    val gambar: String? = null,
) {
    var x = x
        internal set
    var y = y
        internal set
    /** Petak lamanya selama dibangun ulang sesudah dipindahkan; -1 bila tidak ada. */
    var puingDi = -1
        internal set
    /** Puing bangunan runtuh ini sudah dipungut: tidak digambar lagi. */
    var puingBersih = false
        internal set
    /** Nomor tetap sepanjang permainan, tidak pernah dipakai dua kali. */
    var id = 0
        internal set
    /** Nyawa saat utuh; kelebihan kerajaannya sudah dihitung. */
    var nyawaPenuh = jenis.nyawa
        internal set
    var nyawa = jenis.nyawa
        internal set
    val runtuh get() = nyawa <= 0
    var kemajuan = jenis.lamaBangun
        internal set
    val selesai get() = kemajuan >= jenis.lamaBangun
    /** Sudah berdiri, pernah kena serang, dan belum runtuh: bisa diperbaiki warga. */
    val rusak get() = selesai && !runtuh && nyawa < nyawaPenuh
    /** Pecahan nyawa hasil perbaikan yang belum genap satu. */
    internal var sisaPerbaikan = 0f
    /** Sisa detik kebakaran bangunan akibat penyusup. */
    var api = 0f
        internal set
    val terbakar get() = api > 0f && !runtuh
    /** Pecahan nyawa kerusakan akibat api yang belum genap satu. */
    internal var sisaApi = 0f
    /** Yang menunggu dilatih; yang pertama sedang dikerjakan. */
    internal val daftarLatih = ArrayDeque<Latihan>()
    val antrean get() = daftarLatih.size
    /** Yang sedang dilatih; null bila antreannya kosong. */
    val dilatih: Latihan? get() = daftarLatih.firstOrNull()
    /** Petak tujuan yang baru dilatih; -1 = menunggu di dekat bangunan. */
    var kumpul = -1
        internal set
    /** Sikap bawaan pasukan yang dilatih di sini. */
    var sikap = Sikap.NETRAL
        internal set
    /** Sisa makanan di ladang. */
    var isi = jenis.isi
        internal set
    var sedangDiisi = false
        internal set
    var kemajuanIsi = 0f
        internal set
    val kosong get() = jenis.panen > 0f && isi <= 0
    /** Hewan dan pintu kandang; null selama belum jadi, kosong, atau bukan kandang. */
    var kawanan: Kawanan? = null
        internal set
    /** Ada warga yang sedang mengurus isi ulang pada bingkai ini. */
    internal var diurus = false
    var lamaLatih = 0f
        internal set
    /** Yang sedang berada di dalamnya: berlindung, atau mengisi menara. */
    internal val orangDalam = ArrayList<Warga>()
    val penghuni get() = orangDalam.size
    /** Waktu sejak menara terakhir memanah. */
    internal var lamaTembak = 0f
    /** Satuan yang bisa dilatih di sini, termasuk yang zamannya belum tiba. */
    /** Yang bisa dilatih di sini oleh semua kerajaan; lihat juga [Permainan.latihan]. */
    val latihan get() = Latihan.values().filter { it.tempat == jenis && it.unit.khas == null }
}
