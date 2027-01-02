package id.aon.inti

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Satu pokok di dalam bab: judul, beberapa kalimat pendek, dan gambar kecil bila ada. */
class Butir(val judul: String, val isi: List<String>, val contoh: Contoh? = null) {
    constructor(judul: String, vararg isi: String, contoh: Contoh? = null) : this(judul, isi.toList(), contoh)
}

/** Kelompok bab di daftar isi, urut seperti tampil. */
enum class Kelompok(val nama: String) { DASAR("Dasar"), KOTA("Membangun kota"), PERANG("Pasukan dan perang"), LAINNYA("Lainnya") }

/** [sampul] = gambar yang mewakili bab itu di daftar isi. */
class Bab(val judul: String, val ringkas: String, val kelompok: Kelompok, val sampul: Contoh, val butir: List<Butir>)

/**
 * Isi layar "Cara bermain".
 *
 * Menambah fitur: tulis penjelasannya di bab yang cocok, atau buat fungsi bab baru dan daftarkan di
 * [bab]. Bangunan, satuan, tempaan, zaman, dan tingkat lawan muncul sendiri dari enumnya masing-masing.
 * Angka diambil dari kode, jangan diketik ulang. Hanya jelaskan yang sudah bisa dimainkan.
 */
object Panduan {
    /** Saran di layar pilihan tingkat kesulitan. */
    const val SARAN_PEMULA = "Baru pertama bermain? Pakai satu lawan bertingkat Mudah, atau tanpa lawan (Sandbox) untuk belajar tanpa diserang."

    /** Bab pertama sengaja tentang menang dan kalah: itu yang paling dulu ditanyakan pemain baru. */
    val bab: List<Bab> by lazy {
        listOf(
            menangKalah(), langkahAwal(), kerajaan(), kendali(), layar(),
            sumberDaya(), bangunan(), zaman(), kehidupanKota(),
            pasukan(), satuanKhas(), kapal(), bertahan(), menyerang(), tingkatLawan(),
            mainBersama(), kalauBingung(), istilah(),
        )
    }

    private fun menangKalah() = Bab(
        "Menang dan kalah", "Robohkan candi lawan, lindungi candimu", Kelompok.DASAR, Contoh.Gedung(JenisBangunan.CANDI),
        listOf(
            Butir(
                "Kamu MENANG bila candi lawan roboh",
                "Bila lawannya lebih dari satu, kerajaan terakhir yang candinya masih berdiri menjadi pemenang.",
                "Cukup candinya. Bangunan, warga, dan pasukan lawan yang lain tidak perlu dihabiskan.",
                "Candi punya ${ribuan(JenisBangunan.CANDI.nyawa)} nyawa, dan bertambah tiap naik zaman, jadi bawalah pasukan yang cukup banyak.",
                contoh = Contoh.Gedung(JenisBangunan.CANDI),
            ),
            Butir(
                "Kamu KALAH bila candimu roboh",
                "Walaupun pasukan dan bangunanmu yang lain masih banyak, permainanmu langsung berakhir.",
                "Bila kerajaan lain masih bertarung, kamu boleh terus melihat dengan tombol Tonton.",
                "Candi yang rusak bisa diperbaiki gratis: pilih warga, lalu ketuk candi.",
            ),
            Butir(
                "Selama candi berdiri, kamu belum kalah",
                "Kehilangan rumah, warga, atau seluruh pasukan belum berarti kalah. Latih lagi warga dari candi, lalu bangun kembali.",
            ),
            Butir(
                "Yang tidak menentukan menang",
                "Angka di sebelah gambar pedang hanya perbandingan kekuatan, bukan nilai akhir.",
                "Tidak ada batas waktu dan tidak ada seri.",
                "Keluar saat main sendiri bukan berarti kalah: permainanmu tersimpan dan bisa dilanjutkan.",
            ),
            Butir(
                "Bangunan pusat tiap kerajaan bernama sendiri",
                "Ada yang memakai candi, keraton, puri, kedaton, atau rumah adat. Di panduan ini semuanya disebut candi.",
                "Bila candi sebuah kerajaan roboh, seluruh kotanya ikut runtuh dan kerajaan itu keluar dari permainan.",
            ),
            Butir(
                "Tanpa lawan (Sandbox)",
                "Bila tidak ada kerajaan lain yang ikut, tidak ada menang atau kalah. Cocok untuk belajar membangun kota.",
            ),
        ),
    )

    private fun kerajaan() = Bab(
        "Kerajaan dan kelebihannya", "${DaftarKerajaan.semua.size} kerajaan di seluruh Nusantara", Kelompok.DASAR, Contoh.Gedung(JenisBangunan.ISTANA),
        listOf(
            Butir(
                "Kerajaan menentukan letak dan cara bermain",
                "Kotamu berada di pulau tempat kerajaan itu dulu berdiri. Ukuran pulau di peta tidak sama dengan aslinya, supaya semua kota muat.",
                "Kerajaan di pulau yang sama bisa saling mendatangi lewat darat. Yang di pulau lain didatangi dengan kapal, dan mereka pun bisa datang kepadamu.",
            ),
        ) + DaftarKerajaan.semua.map { k ->
            Butir("${k.nama}, ${k.pulau}", k.kelebihan.teks + k.sejarah)
        },
    )

    private fun langkahAwal() = Bab(
        "Langkah awal", "Urutan yang aman untuk permainan pertama", Kelompok.DASAR, Contoh.Orang(JenisUnit.WARGA),
        listOf(
            Butir(
                "Sebelum mulai",
                "Di layar sebelum bermain, ketuk sebuah kerajaan di peta untuk membaca kelebihannya, lalu tekan Mainkan kerajaan ini atau Jadikan lawan.",
                "Lawan bisa dipilih sekaligus: Sepulau, Semua kerajaan, atau Tanpa lawan. Yang sepulau berjalan kaki kepadamu; yang di pulau lain harus menyeberang dengan kapal.",
                "Tiap lawan punya tingkatnya sendiri; ketuk tingkatnya di daftar untuk mengganti. Pakai ${Kesulitan.MUDAH.nama} untuk pertama kali, atau tanpa lawan supaya bisa belajar tanpa diserang.",
                "Pilihanmu diingat untuk permainan berikutnya.",
                "Di dalam permainan, kartu petunjuk menuntunmu melewati langkah-langkah di bawah ini.",
            ),
        ) + Langkah.values().mapIndexed { i, l -> Butir("${i + 1}. ${l.judul}", l.petunjuk(), contoh = l.contoh) },
    )

    private fun kendali() = Bab(
        "Tombol dan gerakan jari", "Memilih, memerintah, membangun, melatih", Kelompok.DASAR, Contoh.Orang(JenisUnit.PRAJURIT),
        listOf(
            Butir(
                "Memilih orang",
                "Ketuk satu orang untuk memilihnya. Ketuk dua kali untuk memilih semua yang sejenis di layar.",
                "Tahan jari sebentar lalu seret untuk memilih banyak orang. Bisa juga dengan tombol Blok (gambar kotak putus-putus), lalu seret.",
                "Tombol bergambar di bawah layar memilih sekaligus: tiga orang = semua, satu orang = warga, perisai dan tombak = pasukan. Tanda silang melepas pilihan.",
                contoh = Contoh.Orang(JenisUnit.WARGA),
            ),
            Butir(
                "Memberi perintah",
                "Pilih orangnya dulu, lalu ketuk tujuannya:",
                "• tanah: berjalan ke sana",
                "• pohon, tanaman pangan, batu, atau emas: warga mengumpulkannya",
                "• kebun, sawah, atau kandang: warga menggarapnya",
                "• bangunan yang belum jadi atau rusak: warga membangun atau memperbaikinya",
                "• orang atau bangunan lawan: menyerang",
            ),
            Butir(
                "Menggeser dan memperbesar peta",
                "Seret satu jari di tanah untuk menggeser. Cubit dengan dua jari untuk memperbesar atau memperkecil.",
                "Ketuk peta kecil di kanan atas untuk melompat ke tempat itu. Untuk pergi jauh, tekan tombol Peta di bawahnya, lalu ketuk sebuah tempat atau nama kerajaan.",
            ),
            Butir(
                "Membangun",
                "Pilih warga, lalu ketuk gambar bangunan di bawah layar. Deretnya bisa digeser. Seret rancangannya atau ketuk tanah untuk memindah letaknya, lalu tekan Letakkan.",
                "Kotak hijau di sekelilingnya boleh menjadi tengah bangunan, yang merah tidak.",
                "Gambar yang pudar berarti bahannya belum cukup atau zamannya belum tiba. Ketuk saja untuk membaca syaratnya.",
                "Makin banyak warga yang membangun, makin cepat jadinya.",
                contoh = Contoh.Gedung(JenisBangunan.RUMAH),
            ),
            Butir(
                "Mengatur bangunan yang sudah berdiri",
                "Ketuk bangunannya tanpa memilih orang. Tombolnya muncul di bawah layar.",
                "Kirim warga menyuruh seorang yang menganggur ke sana untuk membangun, memperbaiki, atau menggarap ladangnya. Alihkan warga mengambil yang sedang bekerja di tempat lain.",
                "Pindah membangun ulang bangunan itu di tempat lain, 30% lebih murah daripada mendirikannya. Selagi dibangun ulang, manfaatnya berhenti dulu.",
                "Bongkar mengembalikan separuh bahannya, atau kurang bila bangunannya rusak.",
                contoh = Contoh.Gedung(JenisBangunan.LUMBUNG),
            ),
            Butir(
                "Melatih orang",
                "Ketuk candi untuk melatih warga, atau barak untuk melatih pasukan, lalu ketuk gambar orangnya.",
                "Satu bangunan bisa mengantrekan ${Permainan.ANTREAN_MAKS} orang.",
                "Tombol Kumpul menentukan ke mana yang baru dilatih langsung pergi. Bila kamu memilih pohon atau tambang, warga baru langsung bekerja di sana.",
                contoh = Contoh.Gedung(JenisBangunan.BARAK),
            ),
            Butir(
                "Jeda dan kecepatan",
                "Tombol jeda, normal, 2×, dan 3× ada di kiri atas, atau di kanan bawah bila layar mendatar. Selagi dijeda kamu tetap bisa memilih orang dan memberi perintah.",
            ),
            Butir(
                "Menyimpan dan keluar",
                "Ketuk tanda tiga garis di kanan atas untuk menyimpan, membuka pengaturan, membaca panduan ini, atau keluar.",
                "Permainan juga tersimpan sendiri secara berkala dan saat kamu meninggalkan aplikasi.",
            ),
        ),
    )

    private fun layar() = Bab(
        "Membaca layar", "Arti angka, warna, dan tombol di tepi layar", Kelompok.DASAR, Contoh.Gedung(JenisBangunan.MENARA),
        listOf(
            Butir(
                "Kabut wilayah",
                "Tanah yang belum pernah didatangi orangmu gelap. Yang sudah pernah dilihat tetapi sekarang tidak terpantau berkabut tipis.",
                "Orang lawan hanya tampak di tanah yang terpantau oleh orang atau bangunanmu. Bangunan lawan tetap tampak sesudah pernah dilihat.",
                "Menara dan candi melihat paling jauh. Saat kamu kalah atau permainan usai, semua kabut hilang.",
            ),
            Butir(
                "Wilayah vasal",
                "Di seluruh Nusantara ada wilayah vasal: permukiman kecil yang mula-mula merdeka, tampak setelah daerahnya dijelajahi.",
                "Di peta kecil dan peta besar ia bertitik cokelat muda. Ketuk bangunannya untuk tahu nama dan hasilnya.",
                "Tanah wilayah vasal tidak bisa dibangun.",
            ),
            Butir(
                "Menjadikan vasal",
                "Ketuk wilayah yang merdeka tanpa memilih siapa pun, lalu tekan Upeti: ${Vasal.UPETI} emas, tanpa perang.",
                "Atau pilih pasukan lalu ketuk bangunan wilayah: habisi penjaganya. Ketuk seorang penjaga untuk menguncinya. Vasal kerajaan lain direbut dengan cara yang sama.",
                "Wilayahnya berkembang pelan sampai tiga tahap: rumah dan penduduknya bertambah. Vasal tumbuh dua kali lebih cepat.",
                "Warganya mengumpulkan kayu, makanan, batu, atau emas, menurut hasil wilayahnya.",
                "Penjaganya meronda. Penyerang didatanginya, lalu ditusuk dengan tombak dari dekat.",
                "Nama lokasinya tertulis di atasnya. Bangunan tiap wilayah mengikuti daerahnya. Penduduknya masuk rumah di malam hari dan saat diserang.",
                "Tiap pagi vasal mengirim peti: ${Vasal.PETI_EMAS} emas, atau ${Vasal.PETI_LAIN} kayu, makanan, atau batu.",
                "Hanya ${Vasal.PETI_PENUH} vasal pertama yang petinya penuh; selebihnya separuh. Lawan juga bisa merebut vasalmu.",
            ),
            Butir(
                "Lawan dan vasal",
                "Lawan komputer tingkat sedang ke atas juga memberi upeti, membuat jalan, dan mengirim pedagang ke vasalnya.",
                "Yang lebih tangguh merebut wilayah merdeka dengan pasukan. Bergegaslah bila ada vasal yang kamu incar.",
            ),
            Butir(
                "Jelajah otomatis",
                "Pilih pasukan, kapal, atau warga, lalu tekan Jelajah: mereka berjalan sendiri, mendahulukan tanah yang belum dikenal.",
                "Tekan lagi, atau beri perintah lain, untuk menghentikannya. Pasukan tetap melawan musuh yang ditemuinya.",
            ),
            Butir(
                "Pedagang dan kapal dagang",
                "Punya vasal sedaratan: ketuk pasar, lalu tekan Pedagang. Ia berjalan sendiri pulang pergi dan membawa ${Dagang.UPAH_MIN} sampai ${Dagang.UPAH_MAKS} emas; makin jauh, makin banyak. Lewat jalan lebih cepat.",
                "Punya vasal di seberang laut: ketuk dermaga, lalu tekan Kapal dagang.",
                "Tiap vasal hanya dilayani satu pedagang atau satu kapal dagang. Pasukan atau kapal lawan yang mendekat merampasnya.",
                "Pedagang dan kapal dagang tidak menempati jatah penduduk, jadi tidak perlu rumah tambahan.",
            ),
            Butir(
                "Kapal dagang negeri asing",
                "Tiap ${Singgah.SELANG_HARI} pagi kapal dari Arab, India, Tiongkok, Siam, Ryukyu, atau Portugis singgah ke tiap kerajaan di pesisir; wilayah vasal di pesisir juga disinggahi bergiliran. Portugis hanya datang sesudah Zaman Kemaharajaan.",
                "Kapal yang berlabuh membayar ${Singgah.BIAYA_LABUH} emas. Tanpa dermaga hanya separuh.",
                "Sebagian hanya menginap. Yang berdagang mengirim saudagar ke pasar (tanpa pasar: ke pusat kota) untuk membeli ${Singgah.MUATAN} barang.",
                "Pilih barang yang dijual di sisi kiri layar, atau tolak. Tidak ada yang terjual tanpa persetujuanmu.",
                "Di wilayah vasalmu saudagar langsung memberi emas.",
                "Kapal asing netral: tidak bisa diserang.",
            ),
            Butir(
                "Balai Sandi: Telik, Jagabaya, Penyusup",
                "Balai Sandi bisa dibangun sejak Wanua. Telik bisa langsung dilatih; Jagabaya dan Penyusup sejak Zaman Kedatuan. Telik (paling banyak ${Intai.MAKS}), Jagabaya (paling banyak ${Intai.MAKS_JAGABAYA}), dan Penyusup (paling banyak ${Intai.MAKS_PENYUSUP}).",
                "Telik dan Penyusup sulit terlihat lawan. Penyusup juga menyamar sebagai warga sampai ia beraksi atau didekati Jagabaya. Penyusup bisa membakar bangunan lawan; Jagabaya melihat mereka dari jauh dan memadamkan api.",
                "Jagabaya meronda kota sendiri dan mendahulukan memburu Telik atau Penyusup yang diendusnya. Suruh ia ke tempat jauh, maka ia meronda di sana.",
                "Malam hari Jagabaya membawa obor. Kentongannya berbunyi lain untuk Penyusup, Telik, dan pasukan musuh.",
                "Penjaga istana juga ikut memadamkan api, sedangkan tukang istana memperbaiki bangunan yang rusak terbakar.",
            ),
            Butir(
                "Jalan ke vasal",
                "Ketuk vasalmu, lalu tekan Bangun jalan: regu warganya berjalan dan memasangnya petak demi petak sampai ke jalan kotamu.",
                "Biayanya 1 batu tiap ${Vasal.PETAK_PER_BATU} petak. Hanya bisa bila ada jalan darat dan tidak terlalu jauh.",
                "Bila vasalnya lepas, jalan itu rusak sedikit demi sedikit.",
            ),
            Butir(
                "Baris paling atas",
                "Persediaanmu, dari kiri: kayu, makanan, emas, batu, lalu penduduk.",
                "Penduduk 6/${Permainan.KAPASITAS_AWAL} berarti ada 6 orang dan tempat tinggal untuk ${Permainan.KAPASITAS_AWAL} orang.",
            ),
            Butir(
                "Baris kedua",
                "Biru di kiri adalah kerajaanmu, merah di kanan adalah lawan. Angka di sebelah gambar pedang menunjukkan kekuatannya.",
                "Bila lawannya lebih dari satu, ketuk nama lawan untuk melihat lawan berikutnya.",
                "Di tengah ada jam di dalam permainan. Di bawahnya, di kanan, ada lama kamu bermain.",
            ),
            Butir(
                "Peta kecil",
                "Menampilkan daerah di sekitar tempat yang sedang kamu lihat. Kotak biru dan titik putih milikmu; yang merah milik lawan.",
                "Kuning berarti emas, kelabu berarti batu, merah muda berarti tanaman pangan.",
                "Lingkaran merah yang berdenyut menunjukkan tempat kamu diserang.",
            ),
            Butir(
                "Tombol Peta",
                "Membuka peta seluruh Nusantara beserta daftar kerajaan yang ikut bermain, zamannya, dan kekuatannya.",
                "Ketuk sebuah kerajaan untuk melihat kotanya. Tanda silang merah berarti kerajaan itu sudah runtuh.",
            ),
            Butir(
                "Tombol di tepi kanan",
                "Kentongan: semua warga berlindung. Ketuk lagi bila sudah aman.",
                "Gambar warga dengan angka: banyaknya warga yang menganggur. Ketuk untuk menemukannya. Di layar tegak tombol ini ada di deret bawah.",
                "Angka 1, 2, 3: regu. Pilih pasukan lalu tahan tombolnya untuk menyimpan; ketuk untuk memanggilnya; ketuk dua kali untuk melihat ke sana.",
            ),
            Butir(
                "Pesan singkat",
                "Bila perintahmu tidak bisa dilakukan, alasannya muncul di bawah tombol kecepatan, misalnya \"Kayu kurang\".",
            ),
        ),
    )

    private fun sumberDaya() = Bab(
        "Sumber daya dan makanan", "Kayu, makanan, emas, batu", Kelompok.KOTA, Contoh.Hasil(Sumber.EMAS),
        listOf(
            Butir(
                "Kayu", "Dari pohon. Dipakai untuk hampir semua bangunan dan untuk melatih pemanah.",
                contoh = Contoh.Hasil(Sumber.KAYU),
            ),
            Butir(
                "Makanan", "Dari semak buah, pohon buah (pisang, durian, nangka, dan lainnya), sagu, umbi, kebun, sawah, dan kandang. Dipakai untuk melatih orang dan naik zaman.",
                contoh = Contoh.Hasil(Sumber.MAKANAN),
            ),
            Butir("Emas", "Dari tambang emas dan pajak istana. Dipakai untuk pasukan, tempaan, dan naik zaman.", contoh = Contoh.Hasil(Sumber.EMAS)),
            Butir("Batu", "Dari tambang batu. Dipakai untuk barak, istana, menara, dan benteng.", contoh = Contoh.Hasil(Sumber.BATU)),
            Butir(
                "Mengantar hasil",
                "Seorang warga membawa ${Permainan.MUATAN_MAKS} sekali jalan ke candi atau lumbung terdekat, lalu kembali bekerja sendiri.",
                "Tanpa memilih warga, ketuk ikon sumber daya di bar atas atau sumbernya di peta, lalu kirim warga yang menganggur atau alihkan yang sedang bekerja.",
                "Dirikan lumbung di dekat tempat kerja supaya jalannya pendek dan hasilnya lebih cepat terkumpul.",
                contoh = Contoh.Gedung(JenisBangunan.LUMBUNG),
            ),
            Butir(
                "Habis dan tumbuh lagi",
                "Pohon dan semak tumbuh lagi sesudah sekitar ${menit(Sumber.KAYU.tumbuh)} menit. Emas dan batu tidak tumbuh lagi, tetapi isi gunung sangat banyak.",
                "Tunggul pohon dan puing bangunan bisa dibersihkan: pilih warga, ketuk tunggul atau puingnya, lalu Bersihkan.",
            ),
            Butir(
                "Ladang dan kandang",
                "Pilih warga, lalu ketuk ladangnya. Satu ladang bisa digarap beberapa warga.",
                "Bila isinya habis, penggarapnya mengisi ulang sendiri dan gratis.",
                contoh = Contoh.Gedung(JenisBangunan.SAWAH),
            ),
            Butir(
                "Jual beli di pasar",
                "Ketuk pasarmu untuk menukar kayu, makanan, atau batu dengan emas, tiap ${Dagang.PAKET} satuan. Berguna bila satu bahan berlebih dan yang lain kurang.",
                "Harga wajarnya ${Dagang.JUAL} emas saat menjual dan ${Dagang.BELI} emas saat membeli. Harga turun bila sering kamu jual, naik bila sering kamu beli, dan mendekati wajar lagi tiap hari.",
                "Pasar tutup di malam hari.",
                contoh = Contoh.Gedung(JenisBangunan.PASAR),
            ),
            Butir(
                "Warga menganggur",
                "Bila seorang warga berhenti bekerja, sebabnya muncul sebagai pesan singkat, misalnya karena sumbernya habis.",
                "Warga yang diam sekitar ${menit(Permainan.DETIK_DIAM)} menit di siang hari akan membantu sendiri: membangun, atau mengumpulkan yang terdekat.",
                "Warga pengumpul atau penggarap yang kamu suruh membangun melanjutkan ke bangunan lain yang belum jadi, lalu kembali ke pekerjaan semulanya. Yang membangun ladang langsung menggarapnya.",
            ),
        ),
    )

    private fun bangunan(): Bab {
        fun kelompok(j: JenisBangunan) = if (j.pertahanan) 3 else if (j.pesisir) 2 else if (j.panen > 0f) 1 else 0
        return Bab(
            "Bangunan", "Biaya dan kegunaan tiap bangunan", Kelompok.KOTA, Contoh.Gedung(JenisBangunan.RUMAH),
            listOf(
                Butir(
                    "Aturan membangun",
                    "Hanya warga yang bisa membangun.",
                    "Tanah kotamu terbentang ${Permainan.JARI_KAWASAN.toInt()} petak dari candi. Batasnya bergaris emas saat kamu memilih letak; pagar, menara, dan dermaga boleh ${Permainan.LEBIH_PAGAR.toInt()} petak di luarnya.",
                    "Tiap bangunan yang sudah jadi, selain pagar dan menara, menambah ${Permainan.JARI_LUAS.toInt()} petak di sekelilingnya. Jadi kota bisa diluaskan sampai ke tambang yang jauh.",
                    "Tanah kerajaan lain tidak bisa dibangun selama kerajaannya masih berdiri.",
                    "Tiap naik zaman, semua bangunan bertambah kokoh ${persen(Zaman.KEDATUAN.kokoh - 1f)}.",
                ),
            ) + JenisBangunan.values().sortedBy(::kelompok).map { j ->
                Butir(j.nama + sejak(j.zaman), j.keterangan, Contoh.Gedung(j))
            },
        )
    }

    private fun pasukan() = Bab(
        "Pasukan", "Siapa kuat melawan siapa", Kelompok.PERANG, Contoh.Orang(JenisUnit.PEMANAH),
        listOf(
            Butir(
                "Saling mengalahkan",
                "Prajurit unggul atas pemanah dan gajah perang.",
                "Pemanah unggul atas pendekar.",
                "Pendekar unggul atas prajurit.",
                "Gajah perang kuat melawan kerumunan dan bangunan.",
                "Lihat dulu pasukan lawan, lalu latih yang unggul atasnya. Pasukan campuran paling aman.",
            ),
        ) + Latihan.values().filter { !it.unit.laut && it.unit.khas == null }.map(::satuan) + listOf(
            Butir(
                "Naik pangkat",
                Pangkat.values().filter { it.perlu > 0 }.map {
                    "Mengalahkan ${it.perlu} lawan bersenjata: ${it.nama}, ${persen(it.bonus)} lebih kuat."
                } + "Tandanya emas di atas kepala. Pasukan lama lebih berharga, jangan asal dikorbankan.",
            ),
            Butir(
                "Memulihkan yang terluka",
                "Pasukan pulih perlahan bila beristirahat di dekat candi atau istana, dan lebih cepat di dekat balai tabib.",
                contoh = Contoh.Gedung(JenisBangunan.BALAI_TABIB),
            ),
        ),
    )

    private fun satuanKhas() = Bab(
        "Satuan khas", "Yang hanya dimiliki satu kerajaan", Kelompok.PERANG, Contoh.Orang(JenisUnit.PENDEKAR),
        listOf(
            Butir(
                "Satu untuk tiap kerajaan",
                "Sejak Zaman ${Zaman.KEDATUAN.nama} tiap kerajaan bisa melatih satu satuan yang tidak dimiliki kerajaan lain, di barak atau di dermaga. Tombolnya bertanda bintang.",
                "Tiap satuan khas termasuk satu golongan. Yang bergolongan pendekar, misalnya, unggul atas prajurit dan kalah oleh pemanah seperti pendekar biasa.",
                "Kelebihan kerajaanmu untuk suatu golongan berlaku juga bagi satuan khasnya.",
                "Kemampuan yang berpengaruh pada orang di dekatnya berlaku sejauh ${Khas.JARI_PENGARUH.toInt()} petak dan tidak bertumpuk, jadi sebarkan mereka di antara pasukanmu.",
            ),
        ) + DaftarKerajaan.semua.mapNotNull { k -> Latihan.khas(k.kode)?.let { satuan(it, k.nama) } },
    )

    /** [kerajaan] = nama pemiliknya bila khas. */
    private fun satuan(l: Latihan, kerajaan: String? = null): Butir {
        val u = l.unit
        return Butir(
            if (kerajaan != null) "$kerajaan: ${l.nama}" else besar(l.nama) + sejak(l.zaman),
            listOfNotNull(
                u.khas?.asal,
                besar(u.keunggulan) + ".",
                "Golongan ${u.golongan.nama}.".takeIf { u.khas != null },
                "Dilatih di ${l.tempat.nama.lowercase()}: ${biaya(l.biaya)}, ${l.lama.roundToInt()} detik.",
                "Nyawa ${u.nyawa}" + if (u.daya > 0) ", daya serang ${u.daya}; bertambah tiap naik zaman." else "; bertambah tiap naik zaman.",
                "${if (u == JenisUnit.JUNG_PERANG) "Menembak" else if (u.khas != null) "Menyerang" else "Memanah"} sejauh ${u.jangkau.roundToInt()} petak.".takeIf { u.jarakJauh },
                "Memakan ${u.tempat} tempat tinggal.".takeIf { u.tempat > 1 },
            ),
            Contoh.Orang(u),
        )
    }

    private fun kapal() = Bab(
        "Laut dan kapal", "Menyeberang, menangkap ikan, dan perang laut", Kelompok.PERANG, Contoh.Orang(JenisUnit.JUNG),
        listOf(
            Butir(
                "Dermaga",
                "Pilih warga, pilih Dermaga, lalu letakkan di air yang menempel ke pantai. Di sinilah semua kapal dibuat.",
                "Kapal yang rusak pulih sendiri bila berlabuh di dekat dermaga.",
                contoh = Contoh.Gedung(JenisBangunan.DERMAGA),
            ),
            Butir(
                "Menaikkan pasukan ke jung",
                "Pilih pasukan atau warga, lalu ketuk jungmu. Jung merapat ke pantai terdekat dan mereka naik sendiri.",
                "Satu jung memuat ${JenisUnit.JUNG.muat} orang; gajah perang memakan ${JenisUnit.GAJAH.tempat} tempat. Angka di atas jung menunjukkan muatannya.",
                contoh = Contoh.Orang(JenisUnit.JUNG),
            ),
            Butir(
                "Mendarat di pulau lain",
                "Pilih jung yang berisi, lalu ketuk daratan tujuannya. Jung merapat, lalu semua turun dan berjalan ke tempat yang kamu ketuk.",
                "Ketuk laut bila hanya ingin berlayar. Tombol Turunkan menurunkan semuanya di pantai terdekat.",
                "Kawal jung dengan kapal perang. Jung yang karam jauh dari pantai menenggelamkan isinya; di dekat pantai mereka masih bisa berenang, tetapi terluka.",
            ),
            Butir(
                "Menangkap ikan",
                "Perahu nelayan yang baru jadi langsung mencari kawanan ikan. Untuk memilih tempatnya, pilih perahunya lalu ketuk ikan di laut.",
                "Sekali jalan ia membawa ${Permainan.MUATAN_PERAHU} makanan ke dermaga. Ikan berkembang lagi sesudah habis.",
                contoh = Contoh.Orang(JenisUnit.PERAHU),
            ),
            Butir(
                "Perang laut",
                "Lancaran cepat dan unggul atas jung perang serta kapal angkut. Jung perang menang atas bangunan di tepi pantai dan kapal yang bergerombol.",
                "Pemanah dan menara di pantai bisa mengenai kapal. Prajurit hanya bisa menyerang kapal yang merapat.",
            ),
        ) + Latihan.values().filter { it.unit.laut && it.unit.khas == null }.map(::satuan),
    )

    private fun zaman() = Bab(
        "Zaman dan bengkel", "Cara menjadi lebih kuat", Kelompok.KOTA, Contoh.Gedung(JenisBangunan.BENGKEL),
        listOf(
            Butir(
                "Naik zaman",
                "Ketuk candi, lalu gambar zaman berikutnya. Warga bekerja lebih cepat, semua orang lebih kuat, dan pilihan baru terbuka.",
            ),
        ) + Zaman.values().filter { it != Zaman.WANUA }.map { z ->
            val baru = Latihan.values().filter { it.zaman == z && it.unit.khas == null }.map { it.nama } +
                listOfNotNull("satuan khas kerajaanmu".takeIf { z == Zaman.KEDATUAN }) +
                JenisBangunan.values().filter { it.zaman == z && !it.gerbang }.map { it.nama.lowercase() }
            Butir(
                "Zaman ${z.nama}",
                "Biaya: ${biaya(listOf(Sumber.MAKANAN to z.makanan, Sumber.EMAS to z.emas))}, ${z.lama.roundToInt()} detik.",
                "Terbuka: ${baru.joinToString(", ")}.",
            )
        } + Butir(
            "Bengkel",
            listOf("Menempa untuk seluruh kerajaan, satu per satu, masing-masing ${Ilmu.TINGKAT_MAKS} tingkat:") +
                Ilmu.values().map { "• ${it.nama}: ${it.manfaat} tiap tingkat" } +
                "Tingkat 2 memerlukan Zaman ${Ilmu.BILAH.zaman(2).nama}.",
            Contoh.Gedung(JenisBangunan.BENGKEL),
        ),
    )

    private fun kehidupanKota() = Bab(
        "Kota, siang, dan malam", "Istana, pegawai, dan kehidupan warga", Kelompok.KOTA, Contoh.Gedung(JenisBangunan.PASAR),
        listOf(
            Butir(
                "Siang dan malam",
                "Siang berlangsung ${menit(Permainan.DETIK_SIANG)} menit, malam ${menit(Permainan.DETIK_MALAM)} menit.",
                "Cahayanya berganti sedikit demi sedikit: fajar, pagi, siang, sore, petang, lalu malam. Nama bagian harinya tertulis di bawah jam.",
                "Malam hari warga pulang dan tidur, lalu bekerja lagi saat pagi. Warga yang kamu perintah di malam hari tetap bekerja malam itu.",
                "Pasukan tidak tidur dan tetap berjaga.",
            ),
            Butir(
                "Penduduk",
                "Candi menampung ${Permainan.KAPASITAS_AWAL} orang dan tiap rumah ${Permainan.PER_RUMAH} orang, sampai ${Permainan.KAPASITAS_MAKS}. Istana menambah sedikit lagi.",
                "Tiap ${menit(Permainan.DETIK_TUMBUH)} menit seorang anak tumbuh menjadi warga, selama masih ada tempat tinggal.",
                "Perempuan dan anak-anak menghidupkan kota. Mereka tidak bisa diperintah dan tidak memakan tempat.",
            ),
            Butir(
                "Alun-alun",
                "Lapangan di dekat candi. Warga yang baru dilatih menunggu di sana, kecuali kamu mengatur tempatnya dengan tombol Kumpul.",
                "Lantai dan hiasannya berganti tiap naik zaman, menurut adat kerajaannya. Alun-alun tidak bisa ditempati bangunan.",
            ),
            Butir(
                "Istana dan pegawainya",
                "Istana mempercepat kerja dan menambah tempat tinggal. Pegawainya datang sendiri tanpa biaya: menarik pajak emas, menyalakan obor, berpatroli, dan memperbaiki bangunan.",
                "Pegawai tukang membuat jalan, jembatan, dan sumur. Bila senggang ia memungut puing, menguras sumur yang kotor, dan menyapu alun-alun.",
                "Jalur yang sering dilewati orang dijadikan jalan, dan sungai yang sering direnangi diberi jembatan. Yang lama sepi dibongkar lagi.",
                "Orang berjalan lebih cepat di jalan, dan lebih pelan saat berenang di sungai.",
                contoh = Contoh.Gedung(JenisBangunan.ISTANA),
            ),
        ),
    )

    private fun bertahan() = Bab(
        "Bertahan dari serangan", "Supaya candimu tidak roboh", Kelompok.PERANG, Contoh.Gedung(JenisBangunan.BENTENG),
        listOf(
            Butir(
                "Saat muncul \"Kita diserang!\"",
                "Ketuk kentongan di tepi kanan. Warga berlindung di candi, istana, rumah, atau menara.",
                "Ketuk tombol Pasukan (perisai dan tombak), lalu ketuk lawan yang datang.",
                "Sesudah aman, ketuk kentongan lagi supaya warga kembali bekerja.",
            ),
            Butir(
                "Tanda dan musik perang",
                "Trompet tanduk berbunyi saat bangunan, warga, atau prajuritmu mulai diserang.",
                "Selagi kamu diserang atau menyerang, musik berganti menjadi musik perang kerajaanmu, lalu kembali sesudah keadaan tenang.",
            ),
            Butir(
                "Menara jaga",
                "Memanah lawan yang mendekat. Pilih orang lalu ketuk menara untuk mengisinya: panahnya bertambah dan lebih jauh.",
                "Untuk mengeluarkan mereka, ketuk menaranya, lalu Keluarkan.",
                contoh = Contoh.Gedung(JenisBangunan.MENARA),
            ),
            Butir(
                "Pagar dan benteng",
                "Pilih warga, buka Pertahanan, pilih pagarnya, lalu tarik dengan satu jari dari titik ke titik dan tekan Letakkan. Dua jari menggeser peta.",
                "Pagar yang memotong jalan menjadi gerbang. Gerbang terbuka sendiri untuk orangmu dan tertutup bagi lawan.",
                "Ketuk satu petak pagar untuk menjadikannya gerbang atau membongkarnya.",
                contoh = Contoh.Gedung(JenisBangunan.PAGAR),
            ),
            Butir(
                "Memperbaiki",
                "Pilih warga, lalu ketuk bangunan yang rusak. Gratis, paling banyak ${Permainan.TUKANG_PERBAIKAN} warga untuk satu bangunan.",
            ),
            Butir(
                "Kiat",
                "Jangan menunggu diserang: siapkan barak dan beberapa prajurit lebih awal, dan letakkan menara di dekat candi.",
                "Simpan pasukan di sekitar candi. Pasukan yang diam menyerang sendiri lawan yang mendekat.",
            ),
        ),
    )

    private fun menyerang() = Bab(
        "Menyerang lawan", "Dari kota sendiri sampai candi lawan", Kelompok.PERANG, Contoh.Orang(JenisUnit.GAJAH),
        listOf(
            Butir(
                "Berangkat",
                "Kumpulkan pasukan dulu, jangan mengirim satu per satu. Simpan sebagai regu supaya mudah dipanggil.",
                "Cari kota lawan dengan tombol Peta, atau lewat kotak merah di peta kecil.",
                "Lawan sepulau didatangi dengan berjalan kaki. Untuk lawan di pulau lain, naikkan pasukan ke jung; baca bab Laut dan kapal.",
                "Pasukan yang berjalan ke tanah kosong akan melawan musuh yang ditemui di jalan.",
            ),
            Butir(
                "Merobohkan bangunan",
                "Ketuk bangunannya. Untuk daya serang yang sama, gajah perang merusak bangunan ${(JenisUnit.GAJAH.gempur / JenisUnit.PRAJURIT.gempur).roundToInt()} kali lebih kuat daripada prajurit, sedangkan pemanah hampir tidak berpengaruh.",
                "Bangunan tidak roboh dalam sekejap: seekor gajah perlu sekitar $hantamanRumah hantaman untuk sebuah rumah, jadi bawalah beberapa dan lindungi mereka.",
                contoh = Contoh.Orang(JenisUnit.GAJAH),
            ),
            Butir(
                "Mundur",
                "Pilih pasukan yang sedang bertempur, lalu ketuk tanah yang aman. Pulihkan di dekat candi, lalu serang lagi.",
            ),
            Butir(
                "Sikap pasukan",
                "Pilih pasukan, lalu ketuk salah satu ikon sikap di bawah layar. Lewat tombol Sikap pada barak atau dermaga, pilihannya berlaku bagi pasukan yang baru dilatih di sana.",
                *Sikap.URUTAN.map { "${it.nama}: ${it.keterangan}." }.toTypedArray(),
                "Perintah serang darimu selalu dituruti, apa pun sikapnya.",
            ),
            Butir(
                "Penentu kemenangan",
                "Arahkan pasukan ke candi lawan. Begitu candi itu roboh, kamu menang.",
                contoh = Contoh.Gedung(JenisBangunan.CANDI),
            ),
        ),
    )

    private fun tingkatLawan() = Bab(
        "Tingkat lawan", "Dari ${Kesulitan.values().first().nama} sampai ${Kesulitan.values().last().nama}", Kelompok.PERANG, Contoh.Gedung(JenisBangunan.BARAK),
        listOf(
            Butir("Adil di semua tingkat", "Modal dan kecepatan kerja lawan selalu sama denganmu. Yang berbeda hanya kecerdasannya."),
        ) + Kesulitan.values().sortedBy { -it.seranganPertama }.map { k ->
            Butir(
                k.nama,
                listOfNotNull(
                    "Serangan pertama paling cepat ${menit(k.seranganPertama)} menit sesudah mulai, dengan ${k.gelombangPertama} orang.",
                    "Tiap serangan membesar, sampai ${k.gelombangTerbesar} orang.",
                    "Pasukannya pulang membela kotanya bila diserang.".takeIf { k.membela },
                    "Menyesuaikan jumlah dan jenis pasukannya dengan pasukanmu.".takeIf { k.imbangi },
                    "Langsung mengincar candimu, menyerang saat kamu lengah, dan mundur bila kalah jumlah.".takeIf { k.cerdik },
                    "Mengeroyok prajuritmu yang paling lemah satu per satu, dan menyambut serangan dari jarak lebih jauh.".takeIf { k.brutal },
                ),
            )
        },
    )

    private fun mainBersama() = Bab(
        "Main bersama", "Bermain dengan orang lain lewat internet", Kelompok.LAINNYA, Contoh.Gedung(JenisBangunan.DERMAGA),
        listOf(
            Butir(
                "Masuk ke room",
                "Tekan \"Main bersama\" di layar Permainan baru, lalu isi namamu. Pilih room yang tersedia, atau buat room baru dan beri nama.",
                "Di bawah namamu tertulis keadaan server: online (hijau) atau offline (merah). Saat offline, game mencoba menyambung lagi sendiri.",
                "Pilih \"Ikut bermain\" atau \"Menonton\". Room yang sudah berjalan hanya bisa ditonton.",
                "Semua pemain harus memakai versi game yang sama.",
            ),
            Butir(
                "Membuat room",
                "Pembuatnya menjadi pemilik room. Ia mengatur banyaknya slot pemain, kerajaan yang boleh dipilih, kerajaan yang dimainkan komputer (bot), dan tingkat bot.",
                "Ketuk sebuah kerajaan di peta untuk mengaturnya: boleh dipilih, bot, atau tidak ikut.",
                "Pemilik room bisa mengeluarkan orang dengan tombol ✕ di samping namanya. Bila pemiliknya pergi, orang lain di room menggantikannya.",
            ),
            Butir(
                "Memilih kerajaan dan mulai",
                "Tiap pemain memilih sendiri kerajaannya di peta atau di daftar, lalu menekan \"Siap\". Sesudah semuanya siap, pemilik room menekan \"Mulai bermain\".",
                "Penonton bisa mengisi slot pemain yang kosong, dan pemain bisa pindah menjadi penonton, selama permainan belum mulai.",
            ),
            Butir(
                "Obrolan",
                "Ketuk baris obrolan di room, atau tombol balon percakapan saat bermain (kiri atas, atau kanan bawah bila layar mendatar). Permainan tetap berjalan selama kamu menulis, dan kalimat siap pakai cukup diketuk sekali.",
                "Pesan yang datang selama bermain tampil utuh di kiri atas untuk beberapa saat, jadi obrolannya tidak perlu dibuka. Ketuk pesannya untuk membalas.",
                "Semua orang di room membacanya, termasuk lawan dan penonton. Jangan menulis kata sandi atau data pribadi.",
            ),
            Butir(
                "Yang berbeda dari main sendiri",
                "Permainan tidak bisa dijeda, dipercepat, atau disimpan. Membuka menu tidak menghentikan pemain lain.",
                "Perintahmu dijalankan sekejap kemudian, sebab harus terjadi bersamaan di semua HP.",
                "Aturan menang dan kalah tetap sama: kerajaan terakhir yang candinya berdiri menjadi pemenang.",
            ),
            Butir(
                "Bila sambungan terputus",
                "Biarkan game terbuka, nanti menyambung lagi sendiri. Pemain lain menunggumu paling lama 20 detik.",
                "Bila terlalu lama, kerajaanmu dijalankan komputer dulu dan kembali kepadamu begitu kamu tersambung.",
                "Bila kamu keluar dari permainan, kerajaanmu diteruskan komputer dan tidak bisa diambil lagi.",
            ),
            Butir(
                "Menonton",
                "Penonton melihat seluruh peta tanpa bisa memerintah. Ketuk nama kerajaan di bar atas untuk melihat kerajaan lain.",
                "Pemain yang sudah kalah boleh terus menonton sampai ada pemenang.",
            ),
        ),
    )

    private fun kalauBingung() = Bab(
        "Kalau bingung", "Jawaban untuk masalah yang sering muncul", Kelompok.LAINNYA, Contoh.Gedung(JenisBangunan.BALAI_TABIB),
        listOf(
            Butir(
                "Tidak bisa melatih orang",
                "\"Penduduk penuh\": dirikan rumah. \"Antrean penuh\": tunggu sebentar. Selain itu, bahannya belum cukup.",
            ),
            Butir(
                "Bangunan tidak bisa diletakkan",
                "Tapak merah berarti tempatnya tidak cocok: terlalu jauh dari candi, terlalu dekat bangunan lain, atau ada pohon, air, dan orang. Geser ke tanah lapang sampai hijau.",
                "Dermaga sebaliknya: seluruh tapaknya harus di air laut dan menempel ke pantai.",
            ),
            Butir("Gambar bangunan tidak muncul", "Pilih warga dulu. Pasukan tidak bisa membangun."),
            Butir("Warga menghilang", "Hari sudah malam dan mereka tidur, atau sedang berlindung karena kentongan."),
            Butir(
                "Makanan selalu kurang",
                "Tambah kebun, sawah, atau kandang, dan beri tiap ladang beberapa warga. Jangan hanya mengandalkan semak.",
            ),
            Butir(
                "Selalu kalah saat diserang",
                "Pilih tingkat yang lebih mudah, dirikan barak lebih awal, dan isi menara dengan orang. Baca bab Bertahan dari serangan.",
            ),
            Butir(
                "Tidak tahu harus berbuat apa",
                "Lihat tombol warga menganggur di tepi kanan dan beri mereka kerja. Lalu ikuti bab Langkah awal.",
            ),
        ),
    )

    private fun istilah() = Bab(
        "Arti istilah", "Kata-kata yang dipakai di game ini", Kelompok.LAINNYA, Contoh.Hasil(Sumber.KAYU),
        listOf(
            Butir("Candi", "Bangunan utama kerajaan. Menang dan kalah ditentukan olehnya."),
            Butir(
                Zaman.values().joinToString(", ") { it.nama },
                "Nama tiga zaman di game ini, dari permukiman kecil, pusat kekuasaan seorang datu, sampai kerajaan besar.",
            ),
            Butir("Alun-alun", "Lapangan di depan pusat kota, tempat orang berkumpul."),
            Butir("Kentongan", "Alat bunyi dari kayu atau bambu yang dipukul sebagai tanda bahaya."),
            Butir("Hulubalang dan Senapati", "Pangkat pasukan yang sudah banyak mengalahkan lawan."),
            Butir("Jung", "Kapal layar besar buatan Nusantara bertiang lebih dari satu, dipakai berdagang dan mengangkut pasukan."),
            Butir("Lancaran", "Kapal dayung berlayar yang ramping dan cepat, disebut dalam banyak hikayat Melayu dan Jawa."),
            Butir("Cetbang", "Meriam kecil dari perunggu yang dipakai kapal-kapal Majapahit."),
            Butir("Petak", "Satuan jarak di peta. Satu bangunan biasa menempati 3 × 3 petak."),
            Butir("Nyawa", "Ketahanan orang atau bangunan. Bila habis, ia gugur atau roboh."),
            Butir("Daya", "Besar luka dari satu serangan."),
            Butir("Regu", "Kelompok pasukan yang disimpan di tombol 1, 2, atau 3."),
        ),
    )

    private fun sejak(z: Zaman) = if (z == Zaman.WANUA) "" else " (sejak ${z.nama})"

    private fun biaya(daftar: List<Pair<Sumber, Int>>) = daftar.joinToString(", ") { (s, n) -> "$n ${s.name.lowercase()}" }

    private fun besar(teks: String) = teks.replaceFirstChar(Char::uppercase)

    /** Banyak hantaman seekor gajah sampai sebuah rumah roboh, di zaman tertinggi dan tanpa tempaan. */
    private val hantamanRumah: Int
        get() {
            val zaman = Zaman.KEMAHARAJAAN
            val luka = (JenisUnit.GAJAH.daya + JenisUnit.GAJAH.dayaZaman * zaman.ordinal) * JenisUnit.GAJAH.gempur
            return ceil(JenisBangunan.RUMAH.nyawa * zaman.kokoh / luka).toInt()
        }

    private fun persen(n: Float) = "${(n * 100).roundToInt()}%"

    private fun ribuan(n: Int) = n.toString().reversed().chunked(3).joinToString(".").reversed()

    /** Detik sebagai menit, mis. 150 = "2,5". */
    private fun menit(detik: Float): String {
        val m = (detik / 6f).roundToInt()
        return if (m % 10 == 0) "${m / 10}" else "${m / 10},${m % 10}"
    }
}
