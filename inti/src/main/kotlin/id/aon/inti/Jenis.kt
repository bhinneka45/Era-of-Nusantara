package id.aon.inti

import kotlin.math.roundToInt

/**
 * Bangunan yang bisa berdiri di permainan. [setengah] 1 = menutup 3 x 3 petak. [nyawa] = saat Wanua;
 * tiap zaman bertambah menurut [Zaman.kokoh].
 */
enum class JenisBangunan(val nama: String, val kayu: Int, val batu: Int, val lamaBangun: Float, val nyawa: Int) {
    CANDI("Candi", 0, 0, 0f, 3500),
    RUMAH("Rumah", 30, 0, 20f, 400),
    LUMBUNG("Lumbung", 60, 0, 25f, 400),
    BARAK("Barak", 100, 50, 40f, 750),
    KEBUN("Kebun", 40, 0, 15f, 180),
    SAWAH("Sawah", 70, 0, 25f, 220),
    PETERNAKAN("Kandang Kerbau", 100, 20, 30f, 350),
    // Ditambahkan di akhir: simpanan lama memakai nomor urut.
    KANDANG_AYAM("Kandang Ayam", 50, 0, 20f, 250),
    KANDANG_DOMBA("Kandang Domba", 80, 10, 25f, 300),
    ISTANA("Istana", 200, 100, 60f, 1800),
    BENGKEL("Bengkel", 120, 40, 35f, 650),
    MENARA("Menara jaga", 80, 20, 25f, 300),
    PAGAR("Pagar kayu", 4, 0, 2.5f, 200),
    GERBANG_KAYU("Gerbang kayu", 20, 0, 6f, 260),
    BENTENG("Benteng bata", 0, 5, 5f, 500),
    GERBANG_BATA("Gerbang bata", 10, 15, 9f, 600),
    BALAI_TABIB("Balai tabib", 100, 30, 35f, 550),
    DERMAGA("Dermaga", 120, 0, 30f, 550),
    PASAR("Pasar", 80, 20, 30f, 400),
    BALAI_SANDI("Balai sandi", 40, 0, 25f, 600);

    /** Ruas pagar atau benteng, termasuk gerbangnya: ditarik dari titik ke titik. */
    val dinding get() = this == PAGAR || this == BENTENG || gerbang
    val gerbang get() = this == GERBANG_KAYU || this == GERBANG_BATA
    val bahanKayu get() = this == PAGAR || this == GERBANG_KAYU
    /** Hanya menempati satu petak dan boleh berdampingan dengan bangunan lain; tidak disambung jalan. */
    val pertahanan get() = dinding || this == MENARA
    /** Berdiri di air di tepi pantai, bukan di darat. */
    val pesisir get() = this == DERMAGA
    /** Boleh berdiri [Permainan.LEBIH_PAGAR] petak di luar tanah kota. */
    val longgar get() = pertahanan || pesisir
    internal val versiGerbang get() = if (bahanKayu) GERBANG_KAYU else GERBANG_BATA
    /** Banyak orang yang bisa berlindung di dalamnya. */
    val tampung get() = when (this) { CANDI -> 99; ISTANA -> 10; RUMAH -> 5; MENARA -> 4; else -> 0 }
    /** Bagian serangan yang masih terasa; gajah tidak terhalang ketebalan dinding. */
    internal val tahan get() = when (this) { PAGAR, GERBANG_KAYU -> 0.7f; BENTENG, GERBANG_BATA -> 0.35f; else -> 1f }

    /**
     * Setengah lebar tapak. Rumah, lumbung, dan barak gambarnya jauh lebih kecil dari 3 x 3 petak,
     * jadi hanya petak tengahnya yang terpakai supaya bisa dibangun berdempetan.
     */
    val setengah get() = if (pertahanan || this == RUMAH || this == LUMBUNG || this == BARAK) 0 else 1
    /** Setengah lebar penanda searah y. Rumah memanjang searah x, penandanya 1 x 3 petak. */
    val penandaY get() = if (this == RUMAH || pertahanan) 0 else 1
    /** Zaman sejak bangunan ini boleh didirikan. */
    val zaman get() = when (this) { BENGKEL, BENTENG, GERBANG_BATA, BALAI_TABIB -> Zaman.KEDATUAN; else -> Zaman.WANUA }
    /** Hewan yang dipelihara di sini; null = bukan kandang. */
    val ternak get() = when (this) {
        PETERNAKAN -> Ternak.KERBAU
        KANDANG_AYAM -> Ternak.AYAM
        KANDANG_DOMBA -> Ternak.DOMBA
        else -> null
    }
    /** Ladang berpagar: dimasuki dan ditinggalkan hanya lewat pintunya. */
    val berpagar get() = this == KEBUN || ternak != null
    /**
     * Makanan yang bisa dipanen sebelum ladang harus diisi ulang. Hasil kandang lebih lama didapat,
     * jadi totalnya diberi bonus: ayam 20% (dari 250), domba 35% (dari 400), kerbau 50% (dari 500).
     */
    val isi get() = when (this) { KEBUN -> 200; SAWAH -> 350; PETERNAKAN -> 750; KANDANG_AYAM -> 300; KANDANG_DOMBA -> 540; else -> 0 }
    val lamaIsiUlang get() = when (this) { KEBUN -> 20f; SAWAH -> 25f; PETERNAKAN -> 30f; KANDANG_AYAM -> 20f; KANDANG_DOMBA -> 25f; else -> 0f }
    /** Satu baris tiap satuan yang dilatih di sini; yang khas satu kerajaan tidak ikut. */
    private val satuan get() = Latihan.values().filter { it.tempat == this && it.unit.khas == null }.map { l ->
        "${l.nama.replaceFirstChar(Char::uppercase)}: ${l.unit.keunggulan}" + if (l.zaman == Zaman.WANUA) "" else " (${l.zaman.nama})"
    }
    /** Baris keterangan untuk pemain: biaya, lama mendirikan, dan hasilnya. */
    val keterangan: List<String>
        get() {
            val biaya = if (this == CANDI) "Ibu kota: sudah ada sejak awal"
            else "Biaya: " + listOfNotNull("$kayu kayu".takeIf { kayu > 0 }, "$batu batu".takeIf { batu > 0 }).joinToString(", ") +
                if (this == PAGAR || this == BENTENG) " tiap petak" else " · dibangun ${lamaBangun.toInt()} detik"
            val guna = when (this) {
                CANDI -> listOf(
                    "Melatih warga (${Latihan.WARGA.makanan} makanan) dan meneliti zaman",
                    "Tempat mengantar hasil; menampung ${Permainan.KAPASITAS_AWAL} penduduk",
                    "Tanah kota: ${Permainan.JARI_KAWASAN.toInt()} petak dari sini, dan ${Permainan.JARI_LUAS.toInt()} petak di sekitar tiap bangunan lain",
                )
                RUMAH -> listOf("Menambah ${Permainan.PER_RUMAH} penduduk")
                ISTANA -> listOf(
                    "Wibawa raja: kerja lebih cepat dan penduduk bertambah, naik tiap zaman",
                    "Pegawai (2/4/6): pajak, obor, patroli, perbaikan, jalan, dan jembatan",
                    Zaman.values().joinToString(" · ") { "${it.nama} +${(it.bonusIstana * 100).roundToInt()}% +${it.pendudukIstana}" },
                )
                LUMBUNG -> listOf("Tempat warga mengantar kayu, makanan, emas, batu")
                BARAK -> listOf("Melatih pasukan; satuan baru terbuka saat naik zaman") +
                    satuan
                DERMAGA -> listOf("Di air, di tepi pantai kota. Tempat mengantar ikan dan memperbaiki kapal") +
                    satuan
                BENGKEL -> listOf("Pandai besi: menempa untuk seluruh kerajaan, dua tingkat") +
                    Ilmu.values().map { "${it.nama}: ${it.manfaat} tiap tingkat" }
                MENARA -> listOf(
                    "Memanah lawan yang mendekat; makin kuat tiap zaman",
                    "Muat $tampung orang: panahnya bertambah dan lebih jauh",
                )
                PAGAR -> listOf("Menahan lawan; gajah cepat merobohkannya", "Di atas jalan jadi gerbang; ketuk satu petak untuk gerbang lain")
                BENTENG -> listOf("Jauh lebih kuat daripada pagar kayu", "Tarik di atas pagar kayu untuk menggantinya")
                GERBANG_KAYU, GERBANG_BATA -> listOf("Terbuka sendiri untuk orang sendiri, tertutup bagi lawan")
                BALAI_TABIB -> listOf("Menyembuhkan orang sendiri di sekitarnya, dua kali lebih cepat daripada candi")
                BALAI_SANDI -> listOf("Markas telik sandi: melatih Telik, Jagabaya, dan Penyusup") +
                    satuan
                PASAR -> listOf(
                    "Menukar kayu, makanan, dan batu dengan emas, tiap ${Dagang.PAKET} satuan",
                    "Harga wajar: jual ${Dagang.JUAL} emas, beli ${Dagang.BELI} emas; berubah mengikuti jual beli",
                    "Buka siang hari saja",
                )
                else -> listOf(
                    "Hasil: $isi makanan per isi (panen ${"$panen".removeSuffix(".0")}x)",
                    "Habis: diisi ulang warga, gratis, ${lamaIsiUlang.toInt()} detik",
                )
            }
            return listOf(biaya) + guna
        }
    /** Kecepatan panen dibanding memetik semak; 0 = bukan penghasil makanan. */
    val panen get() = when (this) { KEBUN -> 1f; SAWAH -> 1.4f; PETERNAKAN -> 1.8f; KANDANG_AYAM -> 1.2f; KANDANG_DOMBA -> 1.5f; else -> 0f }
}

const val PEMAIN = 0
const val MUSUH = 1

/** Zaman diteliti di candi; tiap naik, warga bekerja lebih cepat dan unit lebih kuat. */
enum class Zaman(val nama: String, val makanan: Int, val emas: Int, val lama: Float) {
    WANUA("Wanua", 0, 0, 0f),
    KEDATUAN("Kedatuan", 300, 100, 40f),
    KEMAHARAJAAN("Kemaharajaan", 600, 300, 60f);

    /** Pengali kecepatan mengumpulkan, bertani, dan membangun. */
    val lajuKerja get() = 1f + 0.2f * ordinal
    /** Tambahan laju kerja dan daya tampung penduduk selama istana berdiri. */
    val bonusIstana get() = 0.05f * (ordinal + 1)
    val pendudukIstana get() = 3 * (ordinal + 1)
    /** Banyak pegawai istana dan emas tiap kali menarik pajak satu rumah. */
    val pegawai get() = 2 * (ordinal + 1)
    val tukang get() = ordinal + 1
    val pajak get() = 4 + 2 * ordinal
    /** Pengali nyawa bangunan, mengimbangi pasukan yang ikut menguat. */
    val kokoh get() = 1f + 0.25f * ordinal
}

/** Hal yang baru terjadi dan perlu terdengar. */
enum class Bunyi { TEBANG, TAMBANG, PETIK, TERNAK, TERNAK_AYAM, TERNAK_DOMBA, BANGUN, PUKUL, GUGUR, ROBOH, BANGUNAN_SELESAI, UNIT_JADI, DISERANG, ZAMAN, MENANG, KALAH, KOKOK, DEWASA, PANAH, PANGKAT, TEMPA, KENTONGAN, KENTONGAN_AMAN, KERAJAAN_RUNTUH, CETBANG, KARAM, JARING, KENTONGAN_PENYUSUP, KENTONGAN_TELIK, KENTONGAN_MUSUH }

class Kejadian(val bunyi: Bunyi, val x: Float, val y: Float, val pihak: Int)

/** Unit yang gugur, tampak sebentar lalu hilang. */
class Jenazah(val x: Float, val y: Float, val pihak: Int, val arah: Int, val jenis: JenisUnit = JenisUnit.WARGA) {
    var sisa = Permainan.DETIK_JENAZAH
        internal set
}
