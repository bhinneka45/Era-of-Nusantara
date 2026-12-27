package id.aon.inti

import kotlin.math.hypot

/** Yang digambar di samping satu butir panduan atau satu langkah petunjuk. */
sealed interface Contoh {
    class Gedung(val jenis: JenisBangunan) : Contoh
    class Orang(val jenis: JenisUnit) : Contoh
    class Hasil(val jenis: Sumber) : Contoh
}

/**
 * Langkah pertama pemain baru, berurutan. Dipakai kartu petunjuk di dalam permainan dan bab
 * "Langkah awal" di [Panduan]. Kalimatnya singkat: harus muat di kartu selebar HP.
 */
enum class Langkah(val judul: String, private val isi: String, val contoh: Contoh) {
    PILIH(
        "Pilih seorang warga",
        "Ketuk seorang warga di dekat {pusat}. Tanda kuning di atas kepalanya berarti ia siap diperintah.",
        Contoh.Orang(JenisUnit.WARGA),
    ),
    MAKANAN(
        "Kumpulkan makanan",
        "Selagi warga terpilih, ketuk semak berbuah. Ia memetik lalu mengantarnya sendiri ke {pusat}.",
        Contoh.Hasil(Sumber.MAKANAN),
    ),
    KAYU(
        "Tebang pohon",
        "Pilih warga lain, lalu ketuk pohon. Hampir semua bangunan memerlukan kayu.",
        Contoh.Hasil(Sumber.KAYU),
    ),
    LATIH(
        "Latih warga baru",
        "Ketuk {pusat}, lalu gambar Warga di bawah (${Latihan.WARGA.makanan} makanan). Makin banyak warga, makin cepat kotamu tumbuh.",
        Contoh.Gedung(JenisBangunan.CANDI),
    ),
    RUMAH(
        "Dirikan rumah",
        "Pilih warga, ketuk gambar Rumah (${JenisBangunan.RUMAH.kayu} kayu), lalu Letakkan. Tiap rumah menampung ${Permainan.PER_RUMAH} orang lagi.",
        Contoh.Gedung(JenisBangunan.RUMAH),
    ),
    LADANG(
        "Buat kebun",
        "Semak lama tumbuhnya. Pilih warga dan dirikan Kebun (${JenisBangunan.KEBUN.kayu} kayu) supaya makanan terus ada.",
        Contoh.Gedung(JenisBangunan.KEBUN),
    ),
    TAMBANG(
        "Tambang batu dan emas",
        "Kirim warga ke batu dan ke emas. Batu untuk mendirikan barak, emas untuk melatih pasukan.",
        Contoh.Hasil(Sumber.EMAS),
    ),
    BARAK(
        "Dirikan barak",
        "Pilih warga, lalu dirikan Barak (${JenisBangunan.BARAK.kayu} kayu, ${JenisBangunan.BARAK.batu} batu). Di sinilah pasukan dilatih.",
        Contoh.Gedung(JenisBangunan.BARAK),
    ),
    PASUKAN(
        "Latih prajurit",
        "Ketuk barak, lalu Prajurit (${Latihan.PRAJURIT.makanan} makanan, ${Latihan.PRAJURIT.emas} emas). Siapkan beberapa untuk menjaga {pusat}.",
        Contoh.Orang(JenisUnit.PRAJURIT),
    ),
    ZAMAN(
        "Naik zaman",
        "Ketuk {pusat}, lalu Zaman ${Zaman.KEDATUAN.nama} (${Zaman.KEDATUAN.makanan} makanan, ${Zaman.KEDATUAN.emas} emas). Pasukan dan bangunan baru terbuka.",
        Contoh.Gedung(JenisBangunan.ISTANA),
    ),
    SERBU(
        "Robohkan pusat kota lawan",
        "Kumpulkan pasukan, lalu ketuk bangunan pusat kota lawan. Itulah cara menang. Jaga {pusat}: bila roboh, kamu kalah.",
        Contoh.Gedung(JenisBangunan.CANDI),
    );

    /** Kalimatnya, dengan nama bangunan pusat kerajaan yang dimainkan. */
    fun petunjuk(pusat: String = "candi") = isi.replace("{pusat}", pusat)

    /** Butir terakhir hanya berlaku bila ada lawan yang bisa didatangi. */
    internal fun berlaku(p: Permainan) = this != SERBU || p.lawanSedaratan().isNotEmpty()
}

/**
 * Pemandu pemain baru: menunjukkan satu [Langkah] pada satu waktu dan maju sendiri begitu langkah
 * itu dikerjakan. Hanya mengamati [p]; tidak mengubah permainan. [nomor] disimpan oleh tampilan.
 */
class Pemandu(private val p: Permainan, nomor: Int = 0) {
    /** Banyak langkah di permainan ini. */
    val banyak = Langkah.values().count { it.berlaku(p) }
    var nomor = nomor.coerceIn(0, banyak)
        private set
    /** Langkah yang sedang ditunjukkan; null bila semuanya sudah dikerjakan. */
    val kini: Langkah? get() = Langkah.values().getOrNull(nomor)?.takeIf { nomor < banyak }

    private var sumberDicari: Sumber? = null
    private var letakSumber: Pair<Int, Int>? = null

    /** Lewati semua langkah yang sudah dikerjakan. true bila langkahnya berganti. */
    fun perbarui(): Boolean {
        val tadi = nomor
        while (true) {
            if (!sudah(kini ?: break)) break
            nomor++
        }
        return nomor != tadi
    }

    private fun mengambil(s: Sumber) = p.stok(s) > 0 || p.warga.any { it.tugas == s || it.jenisMuatan == s }

    private fun berdiri(syarat: (Bangunan) -> Boolean) = p.bangunan.any { it.gambar == null && !it.runtuh && syarat(it) }

    private fun sudah(l: Langkah): Boolean = when (l) {
        Langkah.PILIH -> p.warga.any { !it.prajurit && (it.terpilih || it.tugas != null || it.proyek != null) }
        Langkah.MAKANAN -> p.warga.any { it.tugas == Sumber.MAKANAN || it.jenisMuatan == Sumber.MAKANAN }
        Langkah.KAYU -> p.warga.any { it.tugas == Sumber.KAYU || it.jenisMuatan == Sumber.KAYU }
        Langkah.LATIH -> p.candi.antrean > 0 || p.penduduknya > WARGA_AWAL
        Langkah.RUMAH -> berdiri { it.jenis == JenisBangunan.RUMAH }
        Langkah.LADANG -> berdiri { it.jenis.panen > 0f }
        Langkah.TAMBANG -> mengambil(Sumber.BATU) && mengambil(Sumber.EMAS)
        Langkah.BARAK -> berdiri { it.jenis == JenisBangunan.BARAK }
        Langkah.PASUKAN -> p.warga.any { it.prajurit } || berdiri { it.jenis == JenisBangunan.BARAK && it.antrean > 0 }
        Langkah.ZAMAN -> p.sedangNaikZaman || p.zaman != Zaman.WANUA
        Langkah.SERBU -> p.hasil != null
    }

    /** Tempat di peta yang perlu diketuk pada langkah sekarang; null bila tidak ada tempat tertentu. */
    fun letak(): Pair<Float, Float>? = when (kini) {
        Langkah.PILIH -> p.warga.filter { !it.prajurit && !it.pegawai && !it.tidur }
            .minByOrNull { hypot(it.x - p.candi.x, it.y - p.candi.y) }?.let { it.x to it.y }
        Langkah.MAKANAN -> sumber(Sumber.MAKANAN)
        Langkah.KAYU -> sumber(Sumber.KAYU)
        Langkah.TAMBANG -> sumber(if (mengambil(Sumber.BATU)) Sumber.EMAS else Sumber.BATU)
        Langkah.LATIH, Langkah.ZAMAN -> tengah(p.candi)
        Langkah.PASUKAN -> p.bangunan.firstOrNull { it.jenis == JenisBangunan.BARAK && !it.runtuh }?.let(::tengah)
        Langkah.SERBU -> p.lawanSedaratan().filter { !p.kalah(it) }.map { p.pihak[it].candi }
            .minByOrNull { hypot((it.x - p.candi.x).toFloat(), (it.y - p.candi.y).toFloat()) }?.let(::tengah)
        Langkah.RUMAH, Langkah.LADANG, Langkah.BARAK, null -> null
    }

    private fun tengah(b: Bangunan) = b.x + 0.5f to b.y + 0.5f

    /** Sumber [s] terdekat dari candi; dicari lagi hanya bila yang lama sudah habis. */
    private fun sumber(s: Sumber): Pair<Float, Float>? {
        val lama = letakSumber
        if (s != sumberDicari || lama != null && p.peta.sumberDi(lama.first, lama.second) != s) {
            val x = p.candi.x
            val y = p.candi.y
            sumberDicari = s
            letakSumber = (y - JARI..y + JARI).flatMap { ty -> (x - JARI..x + JARI).map { tx -> tx to ty } }
                .filter { (tx, ty) -> p.peta.sumberDi(tx, ty) == s }
                .minByOrNull { (tx, ty) -> hypot(tx - x + 0f, ty - y + 0f) }
        }
        return letakSumber?.let { (tx, ty) -> tx + 0.5f to ty + 0.5f }
    }

    internal companion object {
        /** Banyak warga saat permainan baru dimulai. */
        const val WARGA_AWAL = 6
        /** Sumber dicari sejauh ini dari candi, dalam petak. */
        private const val JARI = 24
    }
}
