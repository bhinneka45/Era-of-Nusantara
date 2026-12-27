package id.aon.inti

/**
 * Keterangan tetap satu kerajaan. [kode] dipakai di [Susunan], simpanan, dan nama gambar, jadi tidak
 * boleh diubah. [bujur] dan [lintang] = letak ibu kotanya menurut sejarah; di peta permainan letaknya
 * sedikit bergeser supaya kota-kota yang berdekatan muat (lihat [Nusantara]).
 */
class ProfilKerajaan internal constructor(
    val kode: String, val nama: String, val pulau: String,
    val bujur: Float, val lintang: Float,
    /** Nama bangunan pusatnya; roboh berarti kalah. */
    val pusat: String,
    val masa: String,
    val sejarah: String,
    val kelebihan: Kelebihan,
)

/** Semua kerajaan yang bisa dimainkan, dari barat ke timur. */
object DaftarKerajaan {
    /** Paling banyak kerajaan dalam satu permainan. 21 komputer sekaligus masih sekitar 0,3 md tiap langkah di komputer. */
    const val MAKS_PESERTA = 21

    private val SATUAN = listOf(JenisUnit.PRAJURIT, JenisUnit.PEMANAH, JenisUnit.PENDEKAR, JenisUnit.GAJAH)
    private fun semuaSatuan(n: Float) = SATUAN.associateWith { n }
    private val KANDANG = listOf(JenisBangunan.PETERNAKAN, JenisBangunan.KANDANG_AYAM, JenisBangunan.KANDANG_DOMBA)

    val semua: List<ProfilKerajaan> = listOf(
        ProfilKerajaan(
            "pasai", "Samudera Pasai", "Sumatera", 97.2f, 5.1f, "Balairung", "abad ke-13 sampai ke-16",
            "Bandar lada di pesisir utara Aceh dan salah satu kesultanan Islam tertua di Nusantara. Didirikan Sultan Malik as-Saleh dan punya uang emas sendiri, dirham.",
            Kelebihan(
                listOf("Dirham emas: pajak pegawai istana 60% lebih banyak", "Menambang emas 10% lebih cepat"),
                kumpul = mapOf(Sumber.EMAS to 1.1f), pajak = 1.6f,
            ),
        ),
        ProfilKerajaan(
            "melayu", "Melayu", "Sumatera", 101.6f, -1.1f, "Candi", "abad ke-7 sampai ke-14",
            "Kerajaan di sepanjang Batanghari yang kaya emas dari hulu sungainya. Pada abad ke-13 berpusat di Dharmasraya, dan patung Amoghapasa dikirim ke sana tahun 1286.",
            Kelebihan(listOf("Tanah emas: menambang emas 25% lebih cepat"), kumpul = mapOf(Sumber.EMAS to 1.25f)),
        ),
        ProfilKerajaan(
            "sriwijaya", "Sriwijaya", "Sumatera", 104.8f, -3.0f, "Candi", "abad ke-7 sampai ke-13",
            "Penguasa jalur dagang Selat Malaka yang berpusat di Palembang, di tepi Sungai Musi. Prasasti Kedukan Bukit mencatat perjalanan pendirinya pada tahun 682.",
            Kelebihan(
                listOf("Orang sungai: berenang 80% lebih cepat", "Menebang kayu 15% lebih cepat"),
                kumpul = mapOf(Sumber.KAYU to 1.15f), lajuSungai = 1.8f,
            ),
        ),
        ProfilKerajaan(
            "pajajaran", "Pajajaran", "Jawa", 106.8f, -6.6f, "Keraton", "abad ke-15 sampai ke-16",
            "Kerajaan Sunda yang berpusat di Pakuan, Bogor sekarang. Sri Baduga Maharaja dikenang lewat Prasasti Batutulis, dan ladanya dikirim dari Sunda Kelapa.",
            Kelebihan(
                listOf("Orang gunung: tidak melambat di dalam hutan", "Pemanah menyerang 12% lebih kuat"),
                daya = mapOf(JenisUnit.PEMANAH to 1.12f), paham = true,
            ),
        ),
        ProfilKerajaan(
            "mataram", "Mataram Kuno", "Jawa", 110.4f, -7.7f, "Candi", "abad ke-8 sampai ke-11",
            "Disebut juga Medang. Dari dataran subur di kaki Merapi inilah berdiri Borobudur dan Prambanan.",
            Kelebihan(
                listOf("Pembangun candi: mendirikan bangunan 30% lebih cepat", "Panen sawah 10% lebih cepat"),
                bangun = 1.3f, panen = mapOf(JenisBangunan.SAWAH to 1.1f),
            ),
        ),
        ProfilKerajaan(
            "majapahit", "Majapahit", "Jawa", 112.4f, -7.6f, "Candi", "1293 sampai sekitar 1527",
            "Kerajaan besar yang berpusat di Trowulan. Didirikan Raden Wijaya, lalu mencapai puncaknya pada masa Hayam Wuruk dan Mahapatih Gajah Mada.",
            Kelebihan(
                listOf("Bhayangkara: prajurit bernyawa 12% lebih banyak", "Barak melatih 15% lebih cepat"),
                nyawa = mapOf(JenisUnit.PRAJURIT to 1.12f), lamaLatih = 0.85f,
            ),
        ),
        ProfilKerajaan(
            "bali", "Bali", "Bali", 115.3f, -8.5f, "Puri", "abad ke-10 sampai ke-19",
            "Kerajaan di selatan Bali, dari wangsa Warmadewa sampai Gelgel. Sawahnya diairi bersama lewat subak, yang sudah disebut dalam prasasti abad ke-11.",
            Kelebihan(listOf("Subak: panen sawah 30% lebih cepat"), panen = mapOf(JenisBangunan.SAWAH to 1.3f)),
        ),
        ProfilKerajaan(
            "selaparang", "Selaparang", "Lombok", 116.6f, -8.5f, "Balairung", "sekitar abad ke-14 sampai ke-17",
            "Kerajaan orang Sasak di timur Lombok. Lombok Mirah dan Sasak sudah disebut dalam Nagarakretagama (1365).",
            Kelebihan(listOf("Lumbung padi: menampung 5 penduduk lebih banyak sejak awal"), kapasitas = 5),
        ),
        ProfilKerajaan(
            "bima", "Bima", "Sumbawa", 118.7f, -8.5f, "Istana Asi", "sekitar abad ke-14 sampai ke-20",
            "Kerajaan orang Mbojo di timur Sumbawa, pelabuhan persinggahan kapal rempah. Menjadi kesultanan pada abad ke-17 dan terkenal akan kudanya.",
            Kelebihan(listOf("Kaki kuda: semua pasukan berjalan 12% lebih cepat"), laju = semuaSatuan(1.12f)),
        ),
        ProfilKerajaan(
            "umalulu", "Umalulu", "Sumba", 120.6f, -9.9f, "Rumah Menara", "kerajaan adat Sumba Timur",
            "Salah satu kerajaan adat di Sumba Timur yang dipimpin bangsawan maramba. Rumahnya beratap menara, dan kuda serta kerbau menjadi lambang kehormatan.",
            Kelebihan(listOf("Padang ternak: hasil semua kandang 25% lebih cepat"), panen = KANDANG.associateWith { 1.25f }),
        ),
        ProfilKerajaan(
            "larantuka", "Larantuka", "Flores", 123.0f, -8.3f, "Balai Raja", "sekitar abad ke-14 sampai ke-20",
            "Kerajaan orang Lamaholot di ujung timur Flores, di tepi selat yang dilalui kapal pencari kayu cendana.",
            Kelebihan(listOf("Pemburu Lamaholot: pemanah bernyawa 15% lebih banyak dan 8% lebih cepat"),
                nyawa = mapOf(JenisUnit.PEMANAH to 1.15f), laju = mapOf(JenisUnit.PEMANAH to 1.08f)),
        ),
        ProfilKerajaan(
            "wehali", "Wehali", "Timor", 124.9f, -9.6f, "Rumah Agung", "sekitar abad ke-14 sampai ke-20",
            "Pusat adat yang dihormati kerajaan-kerajaan kecil di Timor, dipimpin Maromak Oan. Cendana Timor dicari pedagang dari jauh.",
            Kelebihan(listOf("Hutan cendana: menebang kayu 25% lebih cepat"), kumpul = mapOf(Sumber.KAYU to 1.25f)),
        ),
        ProfilKerajaan(
            "tanjungpura", "Tanjungpura", "Kalimantan", 110.0f, -1.8f, "Keraton", "sekitar abad ke-13 sampai ke-17",
            "Kerajaan di barat daya Kalimantan, sekitar Ketapang dan Sukadana. Namanya disebut dalam Nagarakretagama sebagai salah satu daerah utama di pulau itu.",
            Kelebihan(listOf("Hasil hutan: memetik makanan 20% dan mengambil batu 20% lebih cepat"),
                kumpul = mapOf(Sumber.MAKANAN to 1.2f, Sumber.BATU to 1.2f)),
        ),
        ProfilKerajaan(
            "dipa", "Negara Dipa", "Kalimantan", 115.2f, -2.4f, "Candi Agung", "sekitar abad ke-14",
            "Pendahulu Banjar, berpusat di Amuntai. Hikayat Banjar menyebut Empu Jatmika mendirikan Candi Agung di sana.",
            Kelebihan(listOf("Kayu ulin: semua bangunan 20% lebih kuat"), nyawaBangunan = 1.2f),
        ),
        ProfilKerajaan(
            "kutai", "Kutai", "Kalimantan", 116.7f, -0.2f, "Candi", "abad ke-4 sampai ke-17",
            "Kerajaan tertua di Nusantara yang meninggalkan tulisan. Tujuh yupa di Muara Kaman memuji Raja Mulawarman yang menyedekahkan dua puluh ribu ekor sapi.",
            Kelebihan(listOf("Sedekah Mulawarman: hasil kandang kerbau 25% lebih cepat", "Pasukan pulih 50% lebih cepat"),
                panen = mapOf(JenisBangunan.PETERNAKAN to 1.25f), pulih = 1.5f),
        ),
        ProfilKerajaan(
            "gowa", "Gowa", "Sulawesi", 119.5f, -5.2f, "Balla Lompoa", "abad ke-14 sampai ke-20",
            "Kerajaan orang Makassar yang menjadi bandar bebas rempah pada abad ke-16 dan ke-17, dijaga deretan benteng seperti Somba Opu.",
            Kelebihan(listOf("Somba Opu: pagar, benteng, dan menara 25% lebih kuat", "Menara menjangkau 1 petak lebih jauh"),
                nyawaPertahanan = 1.25f, jangkauMenara = 1f),
        ),
        ProfilKerajaan(
            "luwu", "Luwu", "Sulawesi", 120.4f, -2.8f, "Langkanae", "sekitar abad ke-14 sampai ke-20",
            "Kerajaan Bugis tertua, latar kisah La Galigo. Besi berpamor dari daerahnya dicari sampai ke Jawa.",
            Kelebihan(listOf("Pamor Luwu: menempa di bengkel 35% lebih murah dan cepat", "Prajurit menyerang 8% lebih kuat"),
                daya = mapOf(JenisUnit.PRAJURIT to 1.08f), tempa = 0.65f),
        ),
        ProfilKerajaan(
            "ternate", "Ternate", "Maluku", 127.3f, 0.8f, "Kedaton", "abad ke-13 sampai sekarang",
            "Kesultanan pulau cengkih di kaki Gunung Gamalama. Pada masa Sultan Baabullah pengaruhnya menjangkau banyak pulau di timur.",
            Kelebihan(listOf("Kebun cengkih: tiap 10 makanan dari kebun juga menghasilkan 4 emas"), rempah = 4),
        ),
        ProfilKerajaan(
            "jailolo", "Jailolo", "Halmahera", 127.5f, 1.1f, "Sasadu", "abad ke-13 sampai ke-16",
            "Satu dari empat kerajaan Moloku Kie Raha, berpusat di barat Halmahera, pulau yang kaya sagu.",
            Kelebihan(listOf("Hutan sagu: memetik makanan di alam 40% lebih cepat"), kumpul = mapOf(Sumber.MAKANAN to 1.4f)),
        ),
        ProfilKerajaan(
            "sahulau", "Sahulau", "Seram", 128.9f, -3.2f, "Baileo", "sebelum abad ke-17",
            "Kerajaan orang Alifuru di Seram, di sekitar Teluk Elpaputih, yang dikenang lewat tuturan negeri-negeri di Maluku Tengah.",
            Kelebihan(listOf("Pendekar Alifuru: pendekar bernyawa 15% lebih banyak", "Tidak melambat di dalam hutan"),
                nyawa = mapOf(JenisUnit.PENDEKAR to 1.15f), paham = true),
        ),
        ProfilKerajaan(
            "onin", "Onin", "Papua", 132.3f, -2.9f, "Balai Raja", "sejak sekitar abad ke-14",
            "Negeri di Semenanjung Onin, Fakfak, yang berdagang pala dan kulit kayu masoi. Diduga inilah Wwanin yang disebut dalam Nagarakretagama (1365).",
            Kelebihan(listOf("Pemburu Papua: pemanah menyerang 12% lebih kuat", "Menebang kayu 15% lebih cepat"),
                kumpul = mapOf(Sumber.KAYU to 1.15f), daya = mapOf(JenisUnit.PEMANAH to 1.12f)),
        ),
    )

    private val menurutKode = semua.associateBy { it.kode }

    fun dari(kode: String): ProfilKerajaan? = menurutKode[kode]
    fun nama(kode: String) = menurutKode[kode]?.nama ?: kode
}
