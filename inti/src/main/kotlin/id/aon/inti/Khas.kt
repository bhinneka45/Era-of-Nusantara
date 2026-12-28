package id.aon.inti

/**
 * Kemampuan satuan khas milik satu [kerajaan]. Pengali 1 dan tambahan 0 berarti tidak ada, dan tiap
 * satuan cukup punya satu kemampuan. [teks] = kemampuannya bagi pemain dalam satu baris, [asal] =
 * keterangan singkat tentang satuannya. Angka di [teks] diperiksa `KhasTest`.
 */
class Khas internal constructor(
    val kerajaan: String,
    val teks: String,
    val asal: String,
    /** Menunggang kuda: tidak masuk menara. */
    val berkuda: Boolean = false,
    /** Emas tiap lawan bersenjata yang dikalahkannya. */
    internal val upeti: Int = 0,
    /** Bagian nyawa penuhnya yang pulih tiap mengalahkan lawan bersenjata. */
    internal val pulihMenang: Float = 0f,

    // ---------- pengali serangannya ----------
    /** Terhadap lawan yang belum terluka. */
    internal val utuh: Float = 1f,
    /** Terhadap lawan yang nyawanya tinggal separuh atau kurang. */
    internal val sekarat: Float = 1f,
    /** Pada serangan pertama sesudah berlari sejauh [JARAK_TERJANG]. */
    internal val terjang: Float = 1f,
    /** Tambahan serangan saat nyawanya hampir habis; bertambah perlahan sejak terluka. */
    internal val amuk: Float = 0f,
    /** Tambahan kecepatan menyerang sesudah [TABUH_PENUH] serangan beruntun. */
    internal val giat: Float = 0f,
    /** Bagian kerusakan bagi lawan lain di sebelah sasarannya. */
    internal val ayun: Float = 0f,
    /** Terhadap orang dan hewan, bagi alat pendobrak. */
    internal val keOrang: Float = 1f,
    /** Senjatanya menembus lambung kapal. */
    internal val tembusLambung: Boolean = false,
    /** Pengganti pengali [JenisUnit.gempur] golongannya. */
    internal val gempur: Float? = null,

    // ---------- pengali kerusakan yang diterimanya ----------
    /** Dari anak panah, lembing, dan menara. */
    internal val tahanPanah: Float = 1f,
    /** Di dekat bangunan kerajaannya sendiri. */
    internal val tahanKota: Float = 1f,
    /** Di dalam hutan; di sana ia juga pulih sendiri. */
    internal val tahanHutan: Float = 1f,
    /** Tiap pukulan jarak dekat yang ke sekian ditangkis; 0 = tidak menangkis. */
    internal val tangkis: Int = 0,

    // ---------- pengaruhnya pada yang di sekitarnya, tidak bertumpuk ----------
    /** Pengali kerusakan yang diterima kawan. */
    internal val lindungi: Float = 1f,
    /** Pengali serangan kawan. */
    internal val semangat: Float = 1f,
    /** Pengali serangan lawan. */
    internal val gentar: Float = 1f,

    // ---------- akibat serangannya ----------
    /** Kerusakan tiap detik selama [LAMA_RACUN], ditambah satu di zaman Kemaharajaan. */
    internal val racun: Int = 0,
    /** Lawan yang kena melambat sampai [LAJU_TERTAHAN] selama [LAMA_TERTAHAN]. */
    internal val menahan: Boolean = false,

    /** Berenang secepat berjalan. */
    internal val perenang: Boolean = false,
) {
    companion object {
        /** Sejauh ini pengaruh [lindungi], [semangat], dan [gentar], dalam petak. */
        const val JARI_PENGARUH = 3f
        const val JARI_AYUN = 1.1f
        const val JARI_KOTA = 5f
        const val JARAK_TERJANG = 4f
        const val TABUH_PENUH = 5
        /** Detik tanpa bertarung sebelum semangat [giat] hilang. */
        const val LAMA_GIAT = 3f
        const val LAMA_RACUN = 5f
        const val LAMA_TERTAHAN = 2.5f
        const val LAJU_TERTAHAN = 0.5f
    }
}
