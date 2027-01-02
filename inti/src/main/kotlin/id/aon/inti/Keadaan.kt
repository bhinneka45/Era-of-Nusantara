package id.aon.inti

import java.io.EOFException

/**
 * Menulis dan membaca seluruh keadaan [Permainan]. Setiap nilai yang memengaruhi langkah berikutnya
 * harus ikut di sini; `KeadaanTest` memeriksa bahwa permainan yang dipulihkan berjalan sama persis.
 */
internal class Keadaan(private val p: Permainan) {
    /** Versi berkas yang sedang dibaca. */
    private var versi = VERSI
    /** Petak sumur yang sedang dikuras tiap tukang, sampai sumurnya selesai dibaca. */
    private val sumurKotor = HashMap<Warga, Int>()

    /** [layar] = ikut menulis pilihan dan regu pemain, yang tidak memengaruhi hitungan. */
    fun tulis(k: Penulis, layar: Boolean) {
        k.bulat(VERSI)
        k.bulat(p.peta.lebar); k.bulat(p.peta.tinggi)
        k.bulat(p.pihak.size)
        for (s in p.pihak) k.teks(s.kerajaan.kode)
        k.pecahan(p.waktu); k.bulat(p.hasil ?: -1); k.bulat(p.idBerikut); k.bulat(p.acakPintu.keadaan)
        p.peta.tulis(k)

        // Yang sudah gugur atau dibongkar bisa masih ditunjuk panah atau penyerangnya.
        val gedungLain = LinkedHashMap<Int, Bangunan>()
        val unitLain = LinkedHashMap<Int, Warga>()
        val gedungAda = HashSet<Int>()
        val unitAda = HashSet<Int>()
        for (s in p.pihak) { s.gedung.mapTo(gedungAda) { it.id }; s.unit.mapTo(unitAda) { it.id } }
        fun catat(b: Bangunan?) { if (b != null && b.id !in gedungAda) gedungLain[b.id] = b }
        fun catat(w: Warga?) { if (w != null && w.id !in unitAda) unitLain[w.id] = w }
        for (s in p.pihak) for (w in s.unit) {
            catat(w.incaran); catat(w.incaranGedung); catat(w.incaranAsal); catat(w.proyek); catat(w.depot); catat(w.ladang)
            catat(w.pajakDari); catat(w.urusPintu); catat(w.masukKe); catat(w.didalam)
            catat(w.naikKe); catat(w.racunDari)
        }
        for (a in p.terbang) { catat(a.penyerang); catat(a.sasaran); catat(a.gedung); catat(a.menara) }

        for (s in p.pihak) {
            k.bulat(s.kendali.ordinal); k.bulat(s.kesulitan.kode); k.benar(s.kalah); k.benar(s.takTerbatas); k.benar(s.bangunGratis)
            for (n in s.stok) k.bulat(n)
            for (n in s.harga) k.pecahan(n)
            k.bulat(s.zaman.ordinal); k.pecahan(s.naik)
            for (n in s.ilmu) k.bulat(n)
            k.bulat(s.tempa?.ordinal ?: -1); k.pecahan(s.lamaTempa)
            k.bulat(s.hariPajak); k.bulat(s.giliranPajak); k.pecahan(s.jedaPegawai); k.pecahan(s.jedaTukang)
            k.pecahan(s.terancam); k.benar(s.berlindung)
            k.bulat(s.gedung.size)
            for (b in s.gedung) gedung(k, b, layar)
            k.bulat(s.unit.size)
            for (w in s.unit) unit(k, w, layar)
            k.daftar(s.pajakHariIni.map { it.id })
            s.komputer?.let { c -> k.pecahan(c.jeda); k.pecahan(c.saatKentongan); k.bulat(c.besarGelombang); k.bulat(c.incaran); k.bulat(c.armada.tahap.ordinal); k.pecahan(c.armada.sejak); k.bulat(c.armada.tujuan) }
        }
        k.bulat(gedungLain.size)
        for (b in gedungLain.values) gedung(k, b, layar)
        k.bulat(unitLain.size)
        for (w in unitLain.values) unit(k, w, layar)
        for (s in p.pihak) for (w in s.unit) rujukan(k, w)
        k.bulat(p.terbang.size)
        for (a in p.terbang) {
            k.pecahan(a.x0); k.pecahan(a.y0); k.pecahan(a.x1); k.pecahan(a.y1); k.pecahan(a.terbang); k.pecahan(a.lama)
            k.bulat(a.penyerang?.id ?: 0); k.bulat(a.sasaran?.id ?: 0); k.bulat(a.gedung?.id ?: 0); k.bulat(a.menara?.id ?: 0)
        }
        p.kota.tulis(k)
        for (s in p.pihak) {
            k.benar(s.kabut != null)
            s.kabut?.tulis(k)
        }
        k.bulat(p.urutanVasal)
        k.bulat(p.peta.kampung.size)
        for (i in p.peta.kampung.indices) p.statusKampung(i).let { s ->
            k.teks(s.kampung.kode); k.bulat(s.tuan); s.darah.forEach { k.pecahan(it) }; k.bulat(s.urutan); k.pecahan(s.tenang)
            for (n in 0 until StatusKampung.PENJAGA) { k.pecahan(s.letakX[n]); k.pecahan(s.letakY[n]); k.bulat(s.ronda[n]); k.pecahan(s.jedaPukul[n]) }
            k.pecahan(s.umur); k.bulat(s.kampung.rumahBaru.size); for (b in s.kampung.rumahBaru) { k.bulat(b.x); k.bulat(b.y) }
            k.daftar(s.rute); k.bulat(s.dibuat); k.pecahan(s.lamaBuat)
        }
        k.daftar(p.jalanRusak); k.pecahan(p.lamaRusak)
        val penyerbu = p.pihak.flatMap { s -> s.unit.filter { it.serbuKampung >= 0 } }
        k.bulat(penyerbu.size)
        for (w in penyerbu) { k.bulat(w.id); k.teks(p.peta.kampung[w.serbuKampung].kode); k.bulat(w.incarPenjaga) }
        k.bulat(p.urutanPedagang)
        k.bulat(p.daftarPedagang.size)
        for (d in p.daftarPedagang) {
            k.bulat(d.id); k.bulat(d.pihak); k.benar(d.laut); k.bulat(d.asal); k.pecahan(d.x); k.pecahan(d.y)
            k.teks(if (d.tujuan < 0) "" else p.peta.kampung[d.tujuan].kode); k.benar(d.pulang); k.bulat(d.upah); k.pecahan(d.tunda)
            k.daftar(d.jalur); k.bulat(d.langkah); k.bulat(d.arah)
        }
        k.bulat(p.urutanKapalAsing)
        k.bulat(p.daftarKapalAsing.size)
        for (a in p.daftarKapalAsing) {
            k.bulat(a.id); k.bulat(a.asal.ordinal); k.bulat(a.tuju); k.teks(if (a.kampung < 0) "" else p.peta.kampung[a.kampung].kode)
            k.bulat(a.muncul); k.bulat(a.pantai); k.bulat(a.tahap); k.benar(a.pulang); k.pecahan(a.lama); k.pecahan(a.tawar)
            pejalan(k, a)
            k.benar(a.saudagar != null)
            a.saudagar?.let { pejalan(k, it) }
        }
    }

    private fun pejalan(k: Penulis, a: Pejalan) {
        k.pecahan(a.x); k.pecahan(a.y); k.daftar(a.jalur); k.bulat(a.langkah); k.bulat(a.arah)
    }

    private fun bacaPejalan(k: Pembaca, a: Pejalan) {
        a.x = k.pecahan(); a.y = k.pecahan(); a.jalur = k.daftar(); a.langkah = k.bulat(); a.arah = k.bulat()
    }

    private fun gedung(k: Penulis, b: Bangunan, layar: Boolean) {
        k.bulat(b.jenis.ordinal); k.bulat(b.x); k.bulat(b.y); k.bulat(b.pihak); k.bulat(b.setengahX); k.bulat(b.setengahY)
        k.teks(b.gambar.orEmpty()); k.bulat(b.id); k.bulat(b.nyawa); k.pecahan(b.kemajuan); k.pecahan(b.sisaPerbaikan)
        k.daftar(b.daftarLatih.map { it.ordinal }); k.pecahan(b.lamaLatih); k.bulat(b.kumpul)
        k.bulat(b.isi); k.benar(b.sedangDiisi); k.pecahan(b.kemajuanIsi); k.benar(b.diurus); k.pecahan(b.lamaTembak)
        k.daftar(b.orangDalam.map { it.id })
        k.bulat(b.puingDi); k.benar(b.puingBersih); k.bulat(b.sikap.ordinal)
        k.pecahan(b.api); k.pecahan(b.sisaApi)
        val c = b.kawanan
        k.benar(c != null)
        if (c == null) return
        k.bulat(c.acak.keadaan); k.bulat(c.pintu.ordinal); k.benar(c.malam); k.benar(c.ditunggu)
        k.bulat(c.hariBuka); k.bulat(c.fasePerintah); k.pecahan(c.tunda)
        for (h in c.ekor) {
            k.pecahan(h.dx); k.pecahan(h.dy); k.bulat(h.arah); k.benar(h.berjalan); k.pecahan(h.lama); k.benar(h.diLuar)
            k.jalur(h.antrean); k.jalur(h.jejak); k.pecahan(h.rehat); k.bulat(h.ke); k.bulat(h.singgah); k.benar(h.pulang)
        }
    }

    private fun gedung(k: Pembaca): Pair<Bangunan, List<Int>> {
        val jenis = JenisBangunan.values()[k.bulat()]
        val b = Bangunan(jenis, k.bulat(), k.bulat(), k.bulat(), k.bulat(), k.bulat(), k.teks().ifEmpty { null })
        b.id = k.bulat()
        b.nyawaPenuh = p.nyawaPenuh(b)
        b.nyawa = k.bulat()
        // Nyawa bangunan versi 8 jauh lebih kecil; dianggap utuh supaya kotanya tidak tampak rusak.
        if (versi < 9 && b.nyawa > 0) b.nyawa = b.nyawaPenuh
        b.kemajuan = k.pecahan(); b.sisaPerbaikan = k.pecahan()
        k.daftar().mapTo(b.daftarLatih) { Latihan.values()[it] }
        b.lamaLatih = k.pecahan(); b.kumpul = k.bulat()
        b.isi = k.bulat(); b.sedangDiisi = k.benar(); b.kemajuanIsi = k.pecahan(); b.diurus = k.benar(); b.lamaTembak = k.pecahan()
        val dalam = k.daftar()
        if (versi >= ALUN) { b.puingDi = k.bulat(); b.puingBersih = k.benar() }
        if (versi >= SIKAP) b.sikap = Sikap.values()[k.bulat()]
        if (versi >= BALAI_SANDI) { b.api = k.pecahan(); b.sisaApi = k.pecahan() }
        b.gambar?.let { p.peta.geserBenda(it, b.x, b.y) }
        if (k.benar()) {
            val c = Kawanan(jenis.ternak!!, 0)
            c.acak.keadaan = k.bulat(); c.pintu = Pintu.values()[k.bulat()]; c.malam = k.benar(); c.ditunggu = k.benar()
            c.hariBuka = k.bulat(); c.fasePerintah = k.bulat(); c.tunda = k.pecahan()
            for (h in c.ekor) {
                h.dx = k.pecahan(); h.dy = k.pecahan(); h.arah = k.bulat(); h.berjalan = k.benar(); h.lama = k.pecahan(); h.diLuar = k.benar()
                k.jalur(h.antrean)
                val jejak = ArrayDeque<Pair<Float, Float>>().also { k.jalur(it) }
                h.jejak.clear(); h.jejak.addAll(jejak)
                h.rehat = k.pecahan(); h.ke = k.bulat(); h.singgah = k.bulat(); h.pulang = k.benar()
            }
            b.kawanan = c
        }
        return b to dalam
    }

    private fun unit(k: Penulis, w: Warga, layar: Boolean) {
        k.bulat(w.jenis.ordinal); k.bulat(w.pihak); k.benar(w.pegawai); k.benar(w.tukang); k.bulat(w.id)
        k.pecahan(w.x); k.pecahan(w.y); k.bulat(w.kalahkan); k.bulat(w.tingkat); k.bulat(w.nyawa)
        if (layar) { k.bulat(w.regu); k.benar(w.terpilih); k.bulat(w.alasanDiam.ordinal); k.pecahan(w.lamaNganggur); k.benar(w.sudahDikabari) }
        k.bulat(w.tujuanSergap); k.pecahan(w.sergapX); k.pecahan(w.sergapY); k.pecahan(w.jedaTengok); k.pecahan(w.lamaTenang)
        k.pecahan(w.sisaPulih); k.benar(w.pulih); k.bulat(w.garapJalan); k.bulat(w.bongkarJalan); k.pecahan(w.lamaTagih)
        val u = w.garapSumur
        k.benar(u != null)
        if (u != null) { k.bulat(u.x); k.bulat(u.y) }
        k.bulat(w.bersihSumur?.let { it.y * p.peta.lebar + it.x } ?: -1); k.benar(w.menyapu); k.pecahan(w.lamaSapu)
        k.benar(w.mengobrol); k.pecahan(w.mulaiNgobrol); k.benar(w.berisyarat)
        k.pecahan(w.kena); k.benar(w.menyerang); k.pecahan(w.lamaSerang); k.pecahan(w.pulihSerang); k.bulat(w.petakKejar); k.pecahan(w.tunda)
        k.pecahan(w.posX); k.pecahan(w.posY); k.benar(w.menyerbu); k.benar(w.mundur); k.benar(w.lelap); k.benar(w.lindung); k.bulat(w.asalLindung)
        k.benar(w.meronda); k.benar(w.pulangTidur); k.bulat(w.bersihkan); k.benar(w.baru); k.pecahan(w.lamaDiam); k.daftar(w.singgahan)
        k.bulat(w.begadang); k.benar(w.inginBuka); k.bulat(w.asalMuatan?.ordinal ?: -1); k.benar(w.membangun)
        k.bulat(w.arah); k.pecahan(w.tempuh); k.jalur(w.jalur)
        k.bulat(w.tugas?.ordinal ?: -1); k.bulat(w.muatan); k.bulat(w.jenisMuatan?.ordinal ?: -1); k.benar(w.bekerja)
        k.pecahan(w.lamaKerja); k.pecahan(w.lamaTaruh); k.bulat(w.sasaran); k.benar(w.mengantar)
        if (w.jenis.laut) { k.bulat(w.mendarat); k.bulat(w.titikDarat); k.pecahan(w.lamaTurun) }
        k.pecahan(w.racun); k.bulat(w.dayaRacun); k.pecahan(w.tertahan); k.pecahan(w.lari); k.bulat(w.tabuh); k.bulat(w.tangkisan); k.benar(w.jelajah); k.benar(w.patroli)
        k.bulat(w.semulaTugas?.ordinal ?: -1); k.bulat(w.semulaSasaran); k.bulat(w.sikap.ordinal)
    }

    private fun unit(k: Pembaca): Warga {
        val jenis = JenisUnit.values()[k.bulat()]
        val nomor = k.bulat()
        val pegawai = k.benar()
        val tukang = k.benar()
        val id = k.bulat()
        val w = Warga(k.pecahan(), k.pecahan(), jenis, nomor, pegawai, tukang)
        w.id = id
        w.sifat = p.pihak[nomor].kelebihan
        w.kalahkan = k.bulat(); w.tingkat = k.bulat(); w.nyawa = k.bulat()
        w.regu = k.bulat(); w.terpilih = k.benar()
        if (versi >= ALUN) { w.alasanDiam = AlasanDiam.values()[k.bulat()]; w.lamaNganggur = k.pecahan(); w.sudahDikabari = k.benar() }
        w.tujuanSergap = k.bulat(); w.sergapX = k.pecahan(); w.sergapY = k.pecahan(); w.jedaTengok = k.pecahan(); w.lamaTenang = k.pecahan()
        w.sisaPulih = k.pecahan(); w.pulih = k.benar(); w.garapJalan = k.bulat(); w.bongkarJalan = k.bulat(); w.lamaTagih = k.pecahan()
        if (k.benar()) w.garapSumur = Sumur(k.bulat(), k.bulat(), nomor)
        if (versi >= ALUN) {
            val kotor = k.bulat()
            if (kotor >= 0) sumurKotor[w] = kotor
            w.menyapu = k.benar(); w.lamaSapu = k.pecahan(); w.mengobrol = k.benar(); w.mulaiNgobrol = k.pecahan(); w.berisyarat = k.benar()
        }
        w.kena = k.pecahan(); w.menyerang = k.benar(); w.lamaSerang = k.pecahan(); w.pulihSerang = k.pecahan(); w.petakKejar = k.bulat(); w.tunda = k.pecahan()
        w.posX = k.pecahan(); w.posY = k.pecahan(); w.menyerbu = k.benar(); w.mundur = k.benar(); w.lelap = k.benar(); w.lindung = k.benar(); w.asalLindung = k.bulat()
        w.meronda = k.benar(); w.pulangTidur = k.benar(); w.bersihkan = k.bulat(); w.baru = k.benar(); w.lamaDiam = k.pecahan(); w.singgahan.addAll(k.daftar())
        w.begadang = k.bulat(); w.inginBuka = k.benar(); w.asalMuatan = JenisBangunan.values().getOrNull(k.bulat()); w.membangun = k.benar()
        w.arah = k.bulat(); w.tempuh = k.pecahan(); k.jalur(w.jalur)
        w.tugas = Sumber.values().getOrNull(k.bulat()); w.muatan = k.bulat(); w.jenisMuatan = Sumber.values().getOrNull(k.bulat()); w.bekerja = k.benar()
        w.lamaKerja = k.pecahan(); w.lamaTaruh = k.pecahan(); w.sasaran = k.bulat(); w.mengantar = k.benar()
        if (jenis.laut) { w.mendarat = k.bulat(); w.titikDarat = k.bulat(); w.lamaTurun = k.pecahan() }
        if (versi >= KHAS) { w.racun = k.pecahan(); w.dayaRacun = k.bulat(); w.tertahan = k.pecahan(); w.lari = k.pecahan(); w.tabuh = k.bulat(); w.tangkisan = k.bulat() }
        if (versi >= JELAJAH) w.jelajah = k.benar()
        if (versi >= RONDA) w.patroli = k.benar()
        if (versi >= SEMULA) { w.semulaTugas = Sumber.values().getOrNull(k.bulat()); w.semulaSasaran = k.bulat() }
        if (versi >= SIKAP) w.sikap = Sikap.values()[k.bulat()]
        return w
    }

    /** Yang ditunjuk [w], ditulis sesudah semua orang dan bangunan dikenal. */
    private fun rujukan(k: Penulis, w: Warga) {
        k.bulat(w.incaran?.id ?: 0); k.bulat(w.naikKe?.id ?: 0); k.bulat(w.racunDari?.id ?: 0)
        if (w.jenis.muat > 0) k.daftar(w.dalamKapal.map { it.id })
        for (b in arrayOf(w.incaranGedung, w.incaranAsal, w.proyek, w.depot, w.ladang, w.pajakDari, w.urusPintu, w.masukKe, w.didalam, w.semulaLadang)) k.bulat(b?.id ?: 0)
    }

    /** false bila isinya untuk versi, peta, atau kerajaan lain; permainannya belum diubah. */
    fun baca(k: Pembaca): Boolean {
        try {
            versi = k.bulat()
            if (!terbaca(versi) || k.bulat() != p.peta.lebar || k.bulat() != p.peta.tinggi || k.bulat() != p.pihak.size) return false
            for (s in p.pihak) if (k.teks() != s.kerajaan.kode) return false
        } catch (e: EOFException) {
            return false
        }
        p.waktu = k.pecahan(); p.hasil = k.bulat().takeIf { it >= 0 }; p.idBerikut = k.bulat(); p.acakPintu.keadaan = k.bulat()
        p.peta.baca(k, versi >= ALUN)
        val gedung = HashMap<Int, Bangunan>()
        val unit = HashMap<Int, Warga>()
        val dalam = ArrayList<Pair<Bangunan, List<Int>>>()
        fun bacaGedung(): Bangunan = gedung(k).let { (b, isi) -> gedung[b.id] = b; if (isi.isNotEmpty()) dalam.add(b to isi); b }
        fun bacaUnit(): Warga = unit(k).also { unit[it.id] = it }
        for (s in p.pihak) {
            val kendali = Kendali.values()[k.bulat()]
            val kode = k.bulat()
            p.ubahKendali(s.nomor, kendali, Kesulitan.values().firstOrNull { it.kode == kode } ?: Kesulitan.SEDANG)
            s.kalah = k.benar(); s.takTerbatas = k.benar(); s.bangunGratis = k.benar()
            for (i in s.stok.indices) s.stok[i] = k.bulat()
            if (versi >= ALUN) for (i in s.harga.indices) s.harga[i] = k.pecahan()
            s.zaman = Zaman.values()[k.bulat()]; s.naik = k.pecahan()
            for (i in s.ilmu.indices) s.ilmu[i] = k.bulat()
            s.tempa = Ilmu.values().getOrNull(k.bulat()); s.lamaTempa = k.pecahan()
            s.hariPajak = k.bulat(); s.giliranPajak = k.bulat(); s.jedaPegawai = k.pecahan(); s.jedaTukang = k.pecahan()
            s.terancam = k.pecahan(); s.berlindung = k.benar()
            s.gedung.clear()
            repeat(k.bulat()) { s.gedung.add(bacaGedung()) }
            s.unit.clear()
            repeat(k.bulat()) { s.unit.add(bacaUnit()) }
            s.pajakHariIni.clear()
            k.daftar().mapNotNullTo(s.pajakHariIni) { gedung[it] }
            s.komputer?.let { c ->
                c.jeda = k.pecahan(); c.saatKentongan = k.pecahan(); c.besarGelombang = k.bulat(); c.incaran = k.bulat()
                if (versi >= KAPAL) { c.armada.tahap = Armada.Tahap.values()[k.bulat()]; c.armada.sejak = k.pecahan(); c.armada.tujuan = k.bulat() }
            }
        }
        repeat(k.bulat()) { bacaGedung() }
        repeat(k.bulat()) { bacaUnit() }
        for ((b, isi) in dalam) isi.mapNotNullTo(b.orangDalam) { unit[it] }
        for (s in p.pihak) for (w in s.unit) {
            w.incaran = unit[k.bulat()]
            if (versi >= KAPAL) w.naikKe = unit[k.bulat()]
            if (versi >= KHAS) w.racunDari = unit[k.bulat()]
            if (w.jenis.muat > 0) for (n in k.daftar()) unit[n]?.let { w.dalamKapal.add(it); it.diKapal = w }
            w.incaranGedung = gedung[k.bulat()]; w.incaranAsal = gedung[k.bulat()]; w.proyek = gedung[k.bulat()]; w.depot = gedung[k.bulat()]
            w.ladang = gedung[k.bulat()]; w.pajakDari = gedung[k.bulat()]; w.urusPintu = gedung[k.bulat()]; w.masukKe = gedung[k.bulat()]; w.didalam = gedung[k.bulat()]
            if (versi >= SEMULA) w.semulaLadang = gedung[k.bulat()]
        }
        p.terbang.clear()
        repeat(k.bulat()) {
            val x0 = k.pecahan(); val y0 = k.pecahan(); val x1 = k.pecahan(); val y1 = k.pecahan(); val terbang = k.pecahan(); val lama = k.pecahan()
            p.terbang.add(Panah(x0, y0, unit[k.bulat()], unit[k.bulat()], gedung[k.bulat()], x1, y1, gedung[k.bulat()]).also { it.terbang = terbang; it.lama = lama })
        }
        p.kota.baca(k, versi < ALUN) { gedung[it] }
        for ((w, t) in sumurKotor) w.bersihSumur = p.kota.sumur.firstOrNull { it.y * p.peta.lebar + it.x == t }
        if (versi >= KABUT) for (s in p.pihak) if (k.benar()) (s.kabut ?: Kabut(p.peta.lebar, p.peta.tinggi).also { s.kabut = it }).baca(k)
        if (versi >= VASAL) {
            p.urutanVasal = k.bulat()
            repeat(k.bulat()) {
                val kode = k.teks()
                val tuan = k.bulat()
                // Simpanan lama hanya menyimpan jumlah nyawa seluruh penjaga.
                var sisa = if (versi < PENJAGA_SATUAN) k.pecahan() else 0f
                val darah = FloatArray(StatusKampung.PENJAGA) {
                    if (versi >= PENJAGA_SATUAN) k.pecahan() else minOf(StatusKampung.NYAWA_ORANG, sisa).also { d -> sisa -= d }
                }
                val urutan = k.bulat(); val tenang = k.pecahan()
                // Dulu seluruh penjaga berbagi satu jeda pukul.
                if (versi < PENJAGA_RONDA) k.pecahan()
                val i = p.peta.kampung.indexOfFirst { it.kode == kode }
                if (i >= 0) p.statusKampung(i).let { it.tuan = tuan; darah.copyInto(it.darah); it.urutan = urutan; it.tenang = tenang }
                if (versi >= PENJAGA_RONDA) for (n in 0 until StatusKampung.PENJAGA) {
                    val x = k.pecahan(); val y = k.pecahan(); val ke = k.bulat(); val jeda = k.pecahan()
                    if (i >= 0) p.statusKampung(i).let { it.letakX[n] = x; it.letakY[n] = y; it.ronda[n] = ke; it.jedaPukul[n] = jeda }
                }
                if (versi >= TUMBUH) {
                    val umur = k.pecahan()
                    val rumah = List(k.bulat()) { k.bulat() to k.bulat() }
                    if (i >= 0) p.statusKampung(i).let { s ->
                        s.umur = umur
                        s.kampung.lupakanRumahBaru()
                        for ((x, y) in rumah) { s.kampung.dirikanRumah(x, y); p.peta.tutup(x, y, 1, 0) }
                    }
                }
                if (versi >= JALAN_VASAL) {
                    val rute = k.daftar(); val dibuat = k.bulat(); val lama = k.pecahan()
                    if (i >= 0) p.statusKampung(i).let { it.rute = rute; it.dibuat = dibuat; it.lamaBuat = lama }
                }
            }
            p.jalanRusak.clear()
            if (versi >= JALAN_VASAL) { p.jalanRusak.addAll(k.daftar()); p.lamaRusak = k.pecahan() }
            repeat(k.bulat()) {
                val id = k.bulat()
                val kode = k.teks()
                val kunci = if (versi >= PENJAGA_SATUAN) k.bulat() else -1
                unit[id]?.let { it.serbuKampung = p.peta.kampung.indexOfFirst { v -> v.kode == kode }; it.incarPenjaga = kunci }
            }
        }
        if (versi >= PEDAGANG) {
            p.urutanPedagang = k.bulat()
            p.daftarPedagang.clear()
            repeat(k.bulat()) {
                val d = Pedagang(k.bulat(), k.bulat(), k.benar(), k.bulat(), k.pecahan(), k.pecahan())
                val kode = k.teks()
                d.tujuan = p.peta.kampung.indexOfFirst { it.kode == kode }
                d.pulang = k.benar(); d.upah = k.bulat(); d.tunda = k.pecahan()
                d.jalur = k.daftar(); d.langkah = k.bulat(); d.arah = k.bulat()
                p.daftarPedagang.add(d)
            }
        }
        if (versi >= KAPAL_ASING) {
            p.urutanKapalAsing = k.bulat()
            p.daftarKapalAsing.clear()
            repeat(k.bulat()) {
                val id = k.bulat(); val asal = AsalKapal.values()[k.bulat()]; val tuju = k.bulat(); val kode = k.teks()
                val muncul = k.bulat(); val pantai = k.bulat()
                val a = KapalAsing(id, asal, tuju, p.peta.kampung.indexOfFirst { it.kode == kode }, muncul, pantai, 0f, 0f)
                a.tahap = k.bulat(); a.pulang = k.benar(); a.lama = k.pecahan()
                if (versi >= TAWARAN) a.tawar = k.pecahan()
                bacaPejalan(k, a)
                if (k.benar()) a.saudagar = Saudagar(0f, 0f).also { bacaPejalan(k, it) }
                p.daftarKapalAsing.add(a)
            }
        }
        if (versi < ALUN) sesuaikanAlun()
        // Simpanan lama belum punya jelajah: dimulai dari yang sekarang terlihat.
        p.segarkanKabut(tandai = versi < KABUT)
        return true
    }

    /** Kota lama yang sudah memakai tempat alun-alunnya untuk bangunan atau jalan tidak diberi alun-alun. */
    private fun sesuaikanAlun() {
        for (a in p.peta.alun) {
            val terpakai = (a.y until a.y + a.tinggi).any { y -> (a.x until a.x + a.lebar).any { x ->
                p.peta.adaBangunan(x, y) || p.peta.adaSumur(x, y) || p.kota.calonJalan(y * p.peta.lebar + x)
            } }
            if (terpakai) p.peta.singkirkanAlun(a.kode) else p.pihak.firstOrNull { it.kerajaan.kode == a.kode }?.let(p.kota::segarkan)
        }
    }

    companion object {
        const val VERSI = 26
        private const val VERSI_TERTUA = 8
        /** Sejak versi ini ada kapal. */
        private const val KAPAL = 10
        /** Sejak versi ini ada satuan khas. */
        private const val KHAS = 11
        /** Sejak versi ini ada alun-alun, pasar, dan bangunan yang bisa dipindahkan. */
        private const val ALUN = 12
        /** Sejak versi ini pembangun ingat pekerjaan semulanya. */
        private const val SEMULA = 13
        /** Sejak versi ini pasukan dan barak punya sikap. */
        private const val SIKAP = 14
        /** Versi 15: kabut wilayah. */
        private const val KABUT = 15
        /** Versi 16: vasal. */
        private const val VASAL = 16
        /** Versi 17: jalan ke vasal. */
        private const val JALAN_VASAL = 17
        /** Versi 18: pedagang dan kapal dagang. */
        private const val PEDAGANG = 18
        /** Nyawa tiap penjaga wilayah vasal dan penjaga yang dikunci. */
        private const val PENJAGA_SATUAN = 19
        /** Versi 20: kapal dagang asing. */
        private const val KAPAL_ASING = 20
        /** Versi 21: api kebakaran bangunan (Balai Sandi). */
        private const val BALAI_SANDI = 21
        /** Versi 22: jelajah otomatis. */
        private const val JELAJAH = 22
        /** Versi 23: ronda Jagabaya. */
        private const val RONDA = 23
        /** Sejak versi ini penjaga wilayah vasal meronda. */
        private const val PENJAGA_RONDA = 24
        /** Sejak versi ini saudagar asing menunggu jawaban. */
        private const val TAWARAN = 25
        /** Sejak versi ini wilayah vasal berkembang. */
        private const val TUMBUH = 26

        /** Simpanan [versi] masih bisa dibuka. */
        fun terbaca(versi: Int) = versi in VERSI_TERTUA..VERSI
    }
}
