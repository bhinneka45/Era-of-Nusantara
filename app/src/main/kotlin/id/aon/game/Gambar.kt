package id.aon.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.util.LruCache
import id.aon.inti.Hijauan
import id.aon.inti.Tanaman
import id.aon.inti.JenisBangunan
import id.aon.inti.JenisUnit
import id.aon.inti.Medan
import id.aon.inti.Sumber

/**
 * Sprite dari assets/gambar (dibuat oleh tools/buat_gambar.py).
 * Jumlahnya ribuan, jadi tiap berkas baru dimuat saat pertama kali digambar.
 */
class Gambar(private val aset: AssetManager) {
    /** [lebar], [tinggi], dan jangkar dalam piksel gambar (petak selebar [PETAK]). */
    inner class Sprite(
        private val nama: String, val jangkarX: Int, val jangkarY: Int, val lebar: Int, val tinggi: Int,
        /** Pengganti warna kain, dan kode kerajaan yang memakainya. */
        private val pewarna: Pewarna? = null, private val kode: String = "",
    ) {
        private val kunci = nama + kode
        val bitmap: Bitmap get() = tembolok[kunci] ?: muat(nama).let { asal ->
            if (pewarna == null) asal else pewarna.ubah(asal).apply { setHasMipMap(true) }
        }.also { tembolok.put(kunci, it) }

        /** Gambar yang sama dengan warna kain kerajaan [rupa]. */
        fun warnai(rupa: RupaKerajaan) = if (rupa.pewarna == null) this else Sprite(nama, jangkarX, jangkarY, lebar, tinggi, rupa.pewarna, rupa.kode)

        /**
         * Bagian bitmap yang tidak tembus pandang. Hanya ini yang perlu digambar: tepi kosong tetap
         * membebani HP, terutama saat ratusan pohon tampil sekaligus. Dihitung sekali per sprite.
         */
        val isi: Rect by lazy { batasIsi(bitmap) }
    }

    companion object {
        /** Lebar satu petak dalam piksel gambar. */
        const val PETAK = 256f
    }

    private val tembolok = object : LruCache<String, Bitmap>(160 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun batasIsi(b: Bitmap): Rect {
        val baris = IntArray(b.width)
        val r = Rect(b.width, b.height, 0, 0)
        for (y in 0 until b.height) {
            b.getPixels(baris, 0, b.width, 0, y, b.width, 1)
            var kiri = 0
            while (kiri < b.width && baris[kiri] ushr 24 == 0) kiri++
            if (kiri == b.width) continue
            var kanan = b.width
            while (baris[kanan - 1] ushr 24 == 0) kanan--
            r.left = minOf(r.left, kiri)
            r.right = maxOf(r.right, kanan)
            r.top = minOf(r.top, y)
            r.bottom = y + 1
        }
        if (r.isEmpty) r.set(0, 0, b.width, b.height)
        // Satu piksel tambahan supaya tepinya tetap halus saat diperkecil.
        r.inset(-1, -1)
        r.intersect(0, 0, b.width, b.height)
        return r
    }

    /** Ubin tanah berkerikil untuk mengisi jalan. */
    fun teksturJalan() = muat("jalan")

    private fun muat(nama: String) = aset.open("gambar/$nama.webp").use { BitmapFactory.decodeStream(it)!! }
        // Supaya tetap halus saat diperkecil jauh.
        .apply { setHasMipMap(true) }

    private val sprite: Map<String, Sprite> =
        aset.open("gambar/jangkar.txt").bufferedReader().useLines { baris ->
            baris.filter { it.isNotBlank() }.associate {
                val (nama, x, y, l, t) = it.split(' ')
                nama to Sprite(nama, x.toInt(), y.toInt(), l.toInt(), t.toInt())
            }
        }

    operator fun get(nama: String) = sprite.getValue(nama)

    // Animasi disusun sekali di awal, supaya tidak merangkai nama berkas tiap bingkai.
    private fun deret(bingkai: Int, nama: (Int, Int) -> String) =
        Array(bingkai) { fase -> Array(8) { arah -> this[nama(fase, arah)] } }

    private val berwarna = HashMap<String, Sprite>()
    /** Gambar [nama] dengan warna kain kerajaan [rupa]. */
    fun berwarna(nama: String, rupa: RupaKerajaan) =
        if (rupa.pewarna == null) this[nama] else berwarna.getOrPut("$nama ${rupa.kode}") { this[nama].warnai(rupa) }

    /** Bangunan [jenis] yang sudah jadi milik kerajaan [rupa]. */
    fun gedung(jenis: JenisBangunan, rupa: RupaKerajaan, ragam: Int = 0) =
        rupa.gedung(jenis, ragam).let { if (rupa.warnaGedung(jenis) == null) this[it] else berwarna(it, rupa) }

    /** Gerak satu satuan tempur. Indeks luar = bingkai (jalan: 0 = diam), dalam = arah hadap. */
    class Pasukan(
        val jalan: Array<Array<Sprite>>, val serang: Array<Array<Sprite>>,
        val rebah: Array<Array<Sprite>>, val jasad: Array<Sprite>,
    )

    /** Sprite satu kerajaan. Indeks luar = bingkai, dalam = arah hadap. */
    inner class Rupa(private val rupa: RupaKerajaan) {
        private val kerajaan = rupa.rumpun
        // Sprite kerja Sriwijaya tidak berakhiran nama kerajaan.
        private val akhiran = if (kerajaan == "sriwijaya") "" else "_$kerajaan"

        private fun ambil(nama: String) = this@Gambar[nama].warnai(rupa)
        private fun deret(bingkai: Int, nama: (Int, Int) -> String) =
            Array(bingkai) { fase -> Array(8) { arah -> ambil(nama(fase, arah)) } }

        /** Bingkai 0 = diam, 1..8 = melangkah. */
        val warga = deret(9) { f, a -> "warga_${kerajaan}_${a}_$f" }
        /** Satuan tempur menurut [JenisUnit]; [Pasukan.serang] bingkai 0 = saat menghantam atau melepas panah. */
        val pasukan = mapOf(
            JenisUnit.PRAJURIT to Pasukan(
                deret(9) { f, a -> "prajurit${akhiran}_${f}_$a" },
                deret(12) { f, a -> "serang_${kerajaan}_${f}_$a" },
                deret(3) { f, a -> "rebah_prajurit_${kerajaan}_${f}_$a" },
                Array(8) { ambil("jasad_prajurit_${kerajaan}_$it") },
            ),
            JenisUnit.PEMANAH to pasukan("pemanah", 12),
            JenisUnit.PENDEKAR to pasukan("pendekar", 12),
            JenisUnit.TELIK to pasukan("telik", 12),
            JenisUnit.JAGABAYA to pasukan("jagabaya", 12),
            JenisUnit.PENYUSUP to pasukan("penyusup", 12),
            JenisUnit.GAJAH to pasukan("gajah", 8),
        ) + khas(laut = false) { k, j ->
            Pasukan(
                asli(9) { f, a -> "${k}_${f}_$a" }, asli(if (Postur.dari(j) == Postur.ORANG) 12 else 8) { f, a -> "serang_${k}_${f}_$a" },
                asli(3) { f, a -> "rebah_${k}_${f}_$a" }, Array(8) { this@Gambar["jasad_${k}_$it"] },
            )
        }

        /** Satuan khas kerajaan ini; gambarnya sudah berwarna kerajaannya, jadi tidak diwarnai lagi. */
        private fun <T> khas(laut: Boolean, buat: (String, JenisUnit) -> T): Map<JenisUnit, T> =
            JenisUnit.khas(rupa.kode)?.takeIf { it.laut == laut }?.let { mapOf(it to buat("khas_${rupa.kode}", it)) } ?: emptyMap()
        private fun asli(bingkai: Int, nama: (Int, Int) -> String) = this@Gambar.deret(bingkai, nama)

        private fun pasukan(nama: String, serang: Int) = Pasukan(
            deret(9) { f, a -> "${nama}_${kerajaan}_${f}_$a" },
            deret(serang) { f, a -> "serang_${nama}_${kerajaan}_${f}_$a" },
            deret(3) { f, a -> "rebah_${nama}_${kerajaan}_${f}_$a" },
            Array(8) { ambil("jasad_${nama}_${kerajaan}_$it") },
        )

        /** Kapal: jung 0 = layar digulung, 1 = terkembang; perahu dan lancaran 0 = diam, 1..8 = mendayung. */
        val kapal = mapOf(JenisUnit.PERAHU to 9, JenisUnit.JUNG to 2, JenisUnit.LANCARAN to 9, JenisUnit.JUNG_PERANG to 2)
            .mapValues { (j, n) -> deret(n) { f, a -> "${j.name.lowercase()}_${kerajaan}_${f}_$a" } } +
            khas(laut = true) { k, _ -> asli(9) { f, a -> "${k}_${f}_$a" } }
        /** Perahu nelayan menebar lalu menarik jala. */
        val jala = deret(4) { f, a -> "jala_${kerajaan}_${f}_$a" }

        /** Satu pukulan warga; bingkai 0 = saat menghantam. */
        val pukul = deret(12) { f, a -> "pukul_${kerajaan}_${f}_$a" }
        val rebah = deret(3) { f, a -> "rebah_${kerajaan}_${f}_$a" }
        val jasad = Array(8) { ambil("jasad_${kerajaan}_$it") }
        /** Menurut urutan [Sumber]. */
        val bawa = Sumber.values().map { s -> deret(9) { f, a -> "bawa_${s.name.lowercase()}${akhiran}_${f}_$a" } }
        val taruh = Sumber.values().map { s -> deret(3) { f, a -> "taruh_${s.name.lowercase()}${akhiran}_${f}_$a" } }
        val bawaTelur = deret(9) { f, a -> "bawa_telur${akhiran}_${f}_$a" }
        val taruhTelur = deret(3) { f, a -> "taruh_telur${akhiran}_${f}_$a" }
        val bawaDaging = deret(9) { f, a -> "bawa_daging${akhiran}_${f}_$a" }
        val taruhDaging = deret(3) { f, a -> "taruh_daging${akhiran}_${f}_$a" }
        /** Penggembala bertongkat: berjalan (bingkai seperti [warga]) dan menghalau. */
        val gembala = deret(9) { f, a -> "gembala_${kerajaan}_${f}_$a" }
        val halau = deret(4) { f, a -> "halau_${kerajaan}_${f}_$a" }
        val pegawai = deret(9) { f, a -> "pegawai_${kerajaan}_${f}_$a" }
        val siaga = deret(9) { f, a -> "siaga_${kerajaan}_${f}_$a" }
        val pegawaiObor = deret(9) { f, a -> "obor_pegawai_${kerajaan}_${f}_$a" }
        val pegawaiPukul = deret(12) { f, a -> "tindak_${kerajaan}_${f}_$a" }
        /** Pegawai membuka buku catatan saat menagih pajak. */
        val tagih = Array(8) { ambil("tagih_${kerajaan}_$it") }
        /** Tukang bercaping: berjalan memanggul cangkul, dan mengayunkannya. */
        val tukang = deret(9) { f, a -> "tukang_${kerajaan}_${f}_$a" }
        val gali = deret(8) { f, a -> "gali_${kerajaan}_${f}_$a" }
        val tukangObor = deret(9) { f, a -> "obor_tukang_${kerajaan}_${f}_$a" }
        val tukangSapu = deret(4) { f, a -> "sapu_tukang_${kerajaan}_${f}_$a" }
        /** Tukang menguras sumur dengan ember bertali. */
        val kuras = deret(4) { f, a -> "kuras_${kerajaan}_${f}_$a" }
        val ronda = deret(9) { f, a -> "ronda_${kerajaan}_${f}_$a" }
        val perempuan = deret(9) { f, a -> "perempuan_${kerajaan}_${f}_$a" }
        val air = deret(9) { f, a -> "air_${kerajaan}_${f}_$a" }
        val timba = deret(4) { f, a -> "timba_${kerajaan}_${f}_$a" }
        val anak = deret(9) { f, a -> "anak_${kerajaan}_${f}_$a" }
        val cuci = deret(4) { f, a -> "cuci_${kerajaan}_${f}_$a" }
        val sapu = deret(4) { f, a -> "sapu_${kerajaan}_${f}_$a" }
        val main = deret(4) { f, a -> "main_${kerajaan}_${f}_$a" }
        /** Anak perempuan: berjalan dan bermain. */
        val putri = deret(9) { f, a -> "putri_${kerajaan}_${f}_$a" }
        val mainPutri = deret(4) { f, a -> "lompat_${kerajaan}_${f}_$a" }
        /** Bercakap sambil menggerakkan tangan; bingkainya dari [LukisKota.isyarat]. */
        val isyarat = deret(LukisKota.ISYARAT) { f, a -> "isyarat_${kerajaan}_${f}_$a" }
        val bicara = deret(LukisKota.ISYARAT) { f, a -> "bicara_${kerajaan}_${f}_$a" }
        val pegawaiBicara = deret(LukisKota.ISYARAT) { f, a -> "bicara_pegawai_${kerajaan}_${f}_$a" }
        val tebang = deret(8) { f, a -> "kerja_tebang${akhiran}_${f}_$a" }
        val petik = deret(8) { f, a -> "kerja_petik${akhiran}_${f}_$a" }
        val tambang = deret(8) { f, a -> "kerja_tambang${akhiran}_${f}_$a" }
        val bangun = deret(8) { f, a -> "kerja_bangun${akhiran}_${f}_$a" }

        /** Jagabaya berjaga malam dengan obor. */
        val jagaObor = deret(9) { f, a -> "obor_jagabaya_${kerajaan}_${f}_$a" }

        private val berobor = (ronda + pegawaiObor + tukangObor + jagaObor).flatMapTo(HashSet()) { it.asList() }
        /** Di gambar [s] orangnya memegang obor, jadi apinya perlu digambar. */
        fun memegangObor(s: Sprite) = s in berobor
    }

    private val rupa = HashMap<String, Rupa>()
    fun rupa(kerajaan: RupaKerajaan) = rupa.getOrPut(kerajaan.kode) { Rupa(kerajaan) }

    /** Separuh ruas jembatan dari tengah petak (ujung jembatan), menurut arah [id.aon.inti.PotretJalan.ARAH]. */
    val jembatan = Array(8) { this["jembatan_$it"] }
    /** Seperti [jembatan], untuk persimpangan: tanpa pagar di dekat tengah petak. */
    val jembatanCabang = Array(8) { this["jembatan_cabang_$it"] }
    private val jembatanBelok = Array(64) { sprite["jembatan_${it / 8}_${it % 8}"] }
    /** Satu petak jembatan utuh yang melengkung dari arah [a] ke arah [b] ([a] < [b]). */
    fun jembatanBelok(a: Int, b: Int) = jembatanBelok[a * 8 + b]

    /** Pagar atau benteng satu petak: tiang tengah, dan separuh ruas menurut [id.aon.inti.PotretJalan.ARAH]. */
    inner class Dinding(nama: String, gerbang: String) {
        val tiang = this@Gambar[nama]
        val ruas = Array(8) { this@Gambar["${nama}_$it"] }
        /** Menurut arah garisnya (0..3), tertutup lalu terbuka. */
        val gerbang = Array(4) { a -> Array(2) { this@Gambar["gerbang_${gerbang}_${a}_$it"] } }
    }

    private val pagarKayu = Dinding("pagar_kayu", "kayu")
    private val benteng = listOf("sriwijaya", "melayu").associateWith { Dinding("benteng_$it", it) }
    fun dinding(kayu: Boolean, rupa: RupaKerajaan) = if (kayu) pagarKayu else benteng.getValue(rupa.rumpun)

    /** Pohon dan tanaman pangan (tools/gambar_flora.py). */
    private val flora = Tanaman.values().map { t -> Array(t.ragam) { this["flora_${t.berkas}_$it"] } }
    fun tanaman(t: Tanaman, ragam: Int = 0) = flora[t.ordinal].let { it[ragam % it.size] }
    val gunung = Array(4) { this["gunung_$it"] }
    val gunungEmas = Array(4) { this["gunung_emas_$it"] }
    val semak = Array(3) { this["semak_$it"] }
    val emas = Array(3) { this["emas_$it"] }
    val batu = Array(3) { this["batu_$it"] }

    /** Dataran dan hutan punya 16 potongan yang menyambung (4 x 4), medan lain 3 ragam. */
    val petak = Medan.values().map { m ->
        val banyak = if (m == Medan.DATARAN || m == Medan.HUTAN) 16 else 3
        Array(banyak) { muat("petak_${m.name.lowercase()}_$it") }
    }
    /** Indeks luar = bingkai, dalam = arah hadap. */
    val kerbauJalan = deret(8) { f, a -> "kerbau_jalan_${f}_$a" }
    /** Pedagang jalan kaki (tools/gambar_pedagang.py): pikulan, kuda beban, pedati. */
    val pedagang = listOf("pikul", "kuda", "pedati").map { jenis -> deret(9) { f, a -> "pedagang_${jenis}_${f}_$a" } }
    val kerbauMakan = deret(4) { f, a -> "kerbau_makan_${f}_$a" }
    val ayamJalan = deret(4) { f, a -> "ayam_jalan_${f}_$a" }
    val ayamMakan = deret(4) { f, a -> "ayam_makan_${f}_$a" }
    val dombaJalan = deret(4) { f, a -> "domba_jalan_${f}_$a" }
    val dombaMakan = deret(4) { f, a -> "domba_makan_${f}_$a" }
    /** Kawanan ikan di laut: tiga ragam, enam belas bingkai. */
    val ikan = Array(3) { r -> Array(16) { this["ikan_${r}_$it"] } }
    /** Tahap mendirikan dermaga, menurut sisi yang menghadap daratan. */
    val fondasiDermaga = Array(3) { t -> Array(4) { this["fondasi_dermaga_${t}_$it"] } }
    /** Tiga tahap pembangunan: gedung, dan ladang. */
    val fondasi = Array(3) { this["fondasi_$it"] }
    /** Untuk bangunan bertapak satu petak, supaya tidak menindih tetangganya. */
    val fondasiKecil = Array(3) { this["fondasi_kecil_$it"] }
    val lahan = Array(3) { this["lahan_$it"] }

    /** Muat gambar alam lebih dulu (di utas latar), supaya menggeser peta tidak tersendat. */
    fun siapkanAlam() {
        for (deret in arrayOf(*flora.toTypedArray(), gunung, gunungEmas, semak, emas, batu, jembatan, *ikan)) for (s in deret) {
            s.isi
            s.bitmap.prepareToDraw()
        }
    }

    /** Rumput di tepi jalan. */
    val rumput = Array(6) { this["rumput_$it"] }
    private val hijau = Hijauan.values().map { h -> Array(h.ragam) { this["hijau_${h.berkas}_$it"] } }
    /** Hiasan tanah (tools/gambar_flora.py). */
    fun hijauan(h: Hijauan, ragam: Int) = hijau[h.ordinal].let { it[ragam % it.size] }
    val kerikil = Array(3) { this["kerikil_$it"] }

    val tepi = Medan.values().map { m ->
        listOf("xm", "xp", "ym", "yp").map { muat("tepi_${m.name.lowercase()}_$it") }.toTypedArray()
    }
}
