package id.aon.inti

import kotlin.math.roundToInt

// Jenis bangunan, latihan, dan nomor pihak.

/** Bangunan yang bisa berdiri di permainan. [setengah] 1 = menutup 3 x 3 petak. */
enum class JenisBangunan(val nama: String, val kayu: Int, val batu: Int, val lamaBangun: Float, val nyawa: Int) {
    CANDI("Candi", 0, 0, 0f, 1500),
    RUMAH("Rumah", 30, 0, 20f, 150),
    LUMBUNG("Lumbung", 60, 0, 25f, 150),
    BARAK("Barak", 100, 50, 40f, 250),
    KEBUN("Kebun", 40, 0, 15f, 100),
    SAWAH("Sawah", 70, 0, 25f, 100),
    PETERNAKAN("Kandang Kerbau", 100, 20, 30f, 150),
    // Ditambahkan di akhir: simpanan lama memakai nomor urut.
    KANDANG_AYAM("Kandang Ayam", 50, 0, 20f, 100),
    KANDANG_DOMBA("Kandang Domba", 80, 10, 25f, 120),
    ISTANA("Istana", 200, 100, 60f, 800),
    PASAR("Pasar", 80, 20, 30f, 200);

    /**
     * Setengah lebar tapak. Rumah, lumbung, dan barak gambarnya jauh lebih kecil dari 3 x 3
     * petak, jadi hanya petak tengahnya yang terpakai supaya bisa dibangun berdempetan.
     */
    val setengah get() = if (this == RUMAH || this == LUMBUNG || this == BARAK) 0 else 1
    /** Setengah lebar penanda searah y. Rumah memanjang searah x, penandanya 1 x 3 petak. */
    val penandaY get() = if (this == RUMAH) 0 else 1
    internal val bisaRapat get() = this == RUMAH || this == LUMBUNG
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
    /** Baris keterangan untuk pemain: biaya, lama mendirikan, dan hasilnya. */
    val keterangan: List<String>
        get() {
            val biaya = if (this == CANDI) "Ibu kota: sudah ada sejak awal"
            else "Biaya: $kayu kayu" + (if (batu > 0) ", $batu batu" else "") + " · dibangun ${lamaBangun.toInt()} detik"
            val guna = when (this) {
                CANDI -> listOf(
                    "Melatih warga (${Latihan.WARGA.makanan} makanan) dan meneliti zaman",
                    "Tempat mengantar hasil; menampung ${Permainan.KAPASITAS_AWAL} penduduk",
                )
                RUMAH -> listOf("Menambah ${Permainan.PER_RUMAH} penduduk")
                ISTANA -> listOf(
                    "Wibawa raja: kerja lebih cepat dan penduduk bertambah, naik tiap zaman",
                    "Pegawai (2/4/6): pajak, obor, patroli, perbaikan, jalan, dan jembatan",
                    Zaman.values().joinToString(" · ") { "${it.nama} +${(it.bonusIstana * 100).roundToInt()}% +${it.pendudukIstana}" },
                )
                PASAR -> listOf(
                    "Jual beli kayu, makanan, batu dengan emas",
                    "Jual ${Permainan.PAKET_PASAR} dapat ${Permainan.JUAL_PASAR} emas · beli ${Permainan.PAKET_PASAR} seharga ${Permainan.BELI_PASAR} emas",
                )
                LUMBUNG -> listOf("Tempat warga mengantar kayu, makanan, emas, batu")
                BARAK -> listOf(
                    "Melatih prajurit: ${Latihan.PRAJURIT.makanan} makanan, ${Latihan.PRAJURIT.emas} emas, ${Latihan.PRAJURIT.lama.toInt()} detik",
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

/** Unit yang bisa dilatih, di bangunan [tempat]. */
enum class Latihan(val nama: String, val tempat: JenisBangunan, val makanan: Int, val emas: Int, val lama: Float) {
    WARGA("warga", JenisBangunan.CANDI, 50, 0, 10f),
    PRAJURIT("prajurit", JenisBangunan.BARAK, 60, 20, 15f),
}

const val PEMAIN = 0
const val MUSUH = 1
