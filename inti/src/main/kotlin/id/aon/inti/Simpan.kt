package id.aon.inti

import id.aon.inti.Permainan.Companion.KODE_KESULITAN
import id.aon.inti.Permainan.Companion.TANDA_JALAN
import id.aon.inti.Permainan.Companion.TANDA_JALUR
import id.aon.inti.Permainan.Companion.TANDA_HARGA
import kotlin.math.roundToInt
import id.aon.inti.Permainan.Companion.TANDA_KUMPUL
import id.aon.inti.Permainan.Companion.TANDA_PEGAWAI
import id.aon.inti.Permainan.Companion.TANDA_PUING
import id.aon.inti.Permainan.Companion.TANDA_PUING_BERSIH
import id.aon.inti.Permainan.Companion.TANDA_SUMUR
import id.aon.inti.Permainan.Companion.TANDA_TUKANG
import id.aon.inti.Permainan.Companion.VERSI_SIMPAN
// Menyimpan dan memulihkan keadaan permainan.

/** Seluruh keadaan permainan, untuk saat aplikasi dihentikan sistem. */
fun Permainan.simpan(): FloatArray {
    val data = mutableListOf<Float>()
    fun tulis(vararg nilai: Number) = nilai.forEach { data.add(it.toFloat()) }
    tulis(
        VERSI_SIMPAN, pilihan, waktu, hasil ?: -1, kesulitan.kode * KODE_KESULITAN + (komputer?.besarGelombang ?: 0),
        if (sumberTakTerbatas) 1 else 0, if (bangunGratis) 1 else 0,
    )
    for (s in pihak) {
        val lawan = pihak[1 - s.nomor]
        s.stok.forEach { tulis(it) }
        tulis(s.zaman.ordinal, s.naik)
        tulis(s.gedung.size)
        for (b in s.gedung) tulis(
            b.jenis.ordinal, b.x, b.y, b.kemajuan, b.antrean, b.lamaLatih,
            b.isi, if (b.sedangDiisi) 1 else 0, b.kemajuanIsi, b.nyawa,
        )
        // Pegawai tidak disimpan: datang lagi dari istana.
        val warga = s.unit.filter { !it.pegawai }
        tulis(warga.size)
        for (w in warga) tulis(
            if (w.prajurit) 1 else 0, w.x, w.y, w.muatan, w.jenisMuatan?.ordinal ?: -1,
            w.tugas?.ordinal ?: -1, w.sasaran, if (w.mengantar) 1 else 0,
            w.proyek?.let { s.gedung.indexOf(it) } ?: -1, w.depot?.let { s.gedung.indexOf(it) } ?: -1,
            w.nyawa, lawan.unit.filter { !it.pegawai }.indexOf(w.incaran), lawan.gedung.indexOf(w.incaranGedung),
            w.ladang?.let { s.gedung.indexOf(it) } ?: -1, w.posX, w.posY, if (w.menyerbu) 1 else 0,
        )
    }
    val perubahan = peta.perubahan()
    tulis(perubahan.size)
    for ((p, n) in perubahan) tulis(p, n)
    for ((p, detik) in peta.waktuTunas()) tulis(p, detik)
    // Petak jalan, ditandai nilai -1 di tempat waktu tunas.
    for (p in kota.jalan) tulis(p, TANDA_JALAN)
    for ((n, r) in kota.ramai.withIndex()) for (p in r) tulis(p * 10 + n, TANDA_JALUR)
    // Banyak pegawai per pihak, supaya sesudah dimuat tidak menunggu dari nol.
    for (s in pihak) tulis(s.nomor * 100 + s.unit.count { it.pegawai && !it.tukang }, TANDA_PEGAWAI)
    for (s in pihak) tulis(s.nomor * 100 + s.unit.count { it.tukang }, TANDA_TUKANG)
    for (u in kota.sumur) tulis((u.y * peta.lebar + u.x) * 10 + u.pihak, TANDA_SUMUR)
    for ((i, b) in saya.gedung.withIndex()) if (b.titikKumpul >= 0) tulis(b.titikKumpul, TANDA_KUMPUL - i)
    for ((i, b) in saya.gedung.withIndex()) if (b.puingDi >= 0 && !b.selesai) tulis(b.puingDi, TANDA_PUING - i)
    for (s in pihak) for (b in s.gedung) if (b.runtuh && b.puingBersih) tulis(b.y * peta.lebar + b.x, TANDA_PUING_BERSIH)
    for ((i, h) in hargaPasar.withIndex()) if (h != 1f) tulis(i * 1000 + (h * 100).roundToInt(), TANDA_HARGA)
    return data.toFloatArray()
}

/** Hanya untuk permainan yang baru dibuat dengan [pilihan] yang sama. */
fun Permainan.pulihkan(data: FloatArray) {
    if (data.size < 7 || data[0] != VERSI_SIMPAN.toFloat() || data[1].toInt() != pilihan) return
    var i = 2
    fun baca() = data[i++]
    fun angka() = data[i++].toInt()
    val lama = baca()
    val pemenang = angka()
    val gelombang = angka()
    sumberTakTerbatas = angka() == 1
    bangunGratis = angka() == 1
    kesulitan = Kesulitan.values().firstOrNull { it.kode == gelombang / KODE_KESULITAN } ?: Kesulitan.SEDANG
    if (kesulitan.tanpaMusuh) {
        hapusLawan()
        bangunanAwal = listOf(bangunanAwal[PEMAIN], 0)
    }
    val sumber = Sumber.values()
    val jenisBangunan = JenisBangunan.values()
    // Sasaran serang menunjuk pihak lawan, jadi disambung setelah keduanya dibaca.
    val sasaran = ArrayList<Triple<Warga, Int, Int>>()
    for (s in pihak) {
        for (k in s.stok.indices) s.stok[k] = angka()
        s.zaman = Zaman.values()[angka()]
        s.naik = baca()
        val jumlahGedung = angka()
        for (k in 0 until jumlahGedung) {
            val jenis = jenisBangunan[angka()]
            val x = angka()
            val y = angka()
            val awal = if (k < bangunanAwal[s.nomor]) s.gedung[k] else null
            val b = if (awal?.jenis == jenis) awal else Bangunan(jenis, x, y, s.nomor).also { baru ->
                if (awal == null) s.gedung.add(baru)
                else {
                    // Simpanan build-164: urutannya teracak sesudah rumah awal dipindahkan.
                    peta.lepas(awal.x, awal.y, awal.setengahX, awal.setengahY)
                    peta.benda.firstOrNull { it.gambar == awal.gambar }?.let { peta.singkirkan(it) }
                    s.gedung[k] = baru
                }
            }
            // Bangunan awal yang pernah dipindahkan pemain.
            if (b.x != x || b.y != y) {
                peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
                geser(b, x, y)
            }
            b.kemajuan = baca()
            b.antrean = angka()
            b.lamaLatih = baca()
            b.isi = angka()
            b.sedangDiisi = angka() == 1
            b.kemajuanIsi = baca()
            b.nyawa = angka()
        }
        s.unit.clear()
        repeat(angka()) {
            val prajurit = angka() == 1
            val w = Warga(baca(), baca(), prajurit, s.nomor)
            w.tingkat = s.zaman.ordinal
            w.muatan = angka()
            w.jenisMuatan = sumber.getOrNull(angka())
            w.tugas = sumber.getOrNull(angka())
            w.sasaran = angka()
            w.mengantar = angka() == 1
            w.proyek = s.gedung.getOrNull(angka())
            w.depot = s.gedung.getOrNull(angka())
            w.nyawa = angka()
            sasaran.add(Triple(w, angka(), angka()))
            w.ladang = s.gedung.getOrNull(angka())
            w.posX = baca()
            w.posY = baca()
            w.menyerbu = angka() == 1
            s.unit.add(w)
        }
    }
    for ((w, u, g) in sasaran) {
        w.incaran = pihak[1 - w.pihak].unit.getOrNull(u)
        w.incaranGedung = pihak[1 - w.pihak].gedung.getOrNull(g)
    }
    repeat(angka()) { peta.aturSisa(angka(), angka()) }
    val jalanSimpanan = ArrayList<Int>()
    val pegawaiSimpanan = ArrayList<Int>()
    val tukangSimpanan = ArrayList<Int>()
    val sumurSimpanan = ArrayList<Sumur>()
    val puingBersih = HashSet<Int>()
    while (i + 1 < data.size) {
        val p = angka()
        val v = baca()
        if (v <= TANDA_PUING) {
            saya.gedung.getOrNull((TANDA_PUING - v).toInt())?.puingDi = p
            continue
        }
        if (v <= TANDA_KUMPUL) {
            saya.gedung.getOrNull((TANDA_KUMPUL - v).toInt())?.titikKumpul = p
            continue
        }
        when (v) {
            TANDA_JALAN -> jalanSimpanan.add(p)
            TANDA_HARGA -> hargaPasar[p / 1000] = p % 1000 / 100f
            TANDA_JALUR -> kota.ramai[p % 10].add(p / 10)
            TANDA_PUING_BERSIH -> puingBersih.add(p)
            TANDA_PEGAWAI -> pegawaiSimpanan.add(p)
            TANDA_TUKANG -> tukangSimpanan.add(p)
            TANDA_SUMUR -> sumurSimpanan.add(Sumur((p / 10) % peta.lebar, (p / 10) / peta.lebar, p % 10))
            else -> peta.aturWaktuTunas(p, v)
        }
    }
    // Yang runtuh membuka petaknya dulu; yang masih berdiri (bisa di atas puing) menutupnya lagi.
    val semua = pihak.flatMap { it.gedung }
    for (b in semua) if (b.runtuh) {
        peta.lepas(b.x, b.y, b.setengahX, b.setengahY)
        b.puingBersih = b.y * peta.lebar + b.x in puingBersih
    }
    for (b in semua) if (!b.runtuh) tempati(b)
    pencari.hitungDaratan()
    waktu = lama
    hariPasar = hari
    hasil = pemenang.takeIf { it >= 0 }
    komputer?.besarGelombang = gelombang % KODE_KESULITAN
    kota.seketika(berpenghuni, jalanSimpanan, sumurSimpanan)
    for (p in pegawaiSimpanan) repeat(p % 100) { datangkanPegawai(pihak[p / 100]) }
    for (p in tukangSimpanan) repeat(p % 100) { datangkanPegawai(pihak[p / 100], tukang = true) }
}
