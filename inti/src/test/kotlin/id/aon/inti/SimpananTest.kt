package id.aon.inti

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SimpananTest {
    private val kamera = floatArrayOf(10f, 20f, 40f)
    private fun baru() = Permainan(Sumatera.buat(), pilihan = 1, cerdas = true)

    @Test fun berkasBisaDibacaKembali() {
        val p = baru()
        repeat(300) { p.perbarui(0.1f) }
        val isi = Simpanan.baca(Simpanan.tulis(kamera, p))!!
        assertEquals(kamera.toList(), isi.kamera.toList())
        assertEquals(p.simpan().toList(), isi.data.toList())
        assertEquals(listOf("melayu", "sriwijaya"), isi.susunan.peserta.map { it.kerajaan })
        assertEquals(0, isi.susunan.saya)
        assertEquals(p.waktu, isi.waktu)
    }

    @Test fun berkasRusakAtauVersiLainDitolak() {
        val utuh = Simpanan.tulis(kamera, baru())
        assertEquals(null, Simpanan.baca(ByteArray(0)))
        assertEquals(null, Simpanan.baca(ByteArray(200)))
        assertEquals(null, Simpanan.baca(utuh.copyOf(utuh.size - 4)))
        assertEquals(null, Simpanan.baca(utuh.copyOf().also { it[0] = 0 }))
    }

    @Test fun simpananVersi8MasihBisaDibuka() {
        val berkas = java.util.zip.GZIPInputStream(java.util.Base64.getDecoder().decode(VERSI_8).inputStream()).readBytes()
        val isi = Simpanan.baca(berkas)!!
        val q = Permainan(Sumatera.buat(), isi.susunan)
        assertTrue(q.pulihkan(isi.data))
        assertEquals(isi.waktu, q.waktu)
        assertTrue(q.waktu > 89f && q.warga.isNotEmpty() && q.musuh.isNotEmpty())
        // Nyawa bangunan versi 8 jauh lebih kecil; semuanya dianggap utuh.
        assertEquals(q.candi.nyawaPenuh, q.candi.nyawa)
        assertTrue(q.bangunan.none { it.rusak })
        // Permainannya berlanjut, dan sekali disimpan memakai versi yang sekarang.
        repeat(600) { q.perbarui(0.1f) }
        val r = Permainan(Sumatera.buat(), isi.susunan)
        assertTrue(r.pulihkan(q.simpan()))
        assertEquals(q.cap(), r.cap())
        // Versi yang lebih lama lagi, atau yang belum dikenal, ditolak. Nomornya sesudah tanda berkas yang lima bita.
        for (v in listOf(7, Keadaan.VERSI + 1)) assertEquals(null, Simpanan.baca(berkas.copyOf().also { it[5] = (v * 2).toByte() }))
    }

    @Test fun sisaWaktuTunasTidakDiulangDariAwal() {
        val p = Permainan(Sumatera.buat())
        val semak = (0 until p.peta.tinggi).flatMap { y -> (0 until p.peta.lebar).map { it to y } }
            .first { p.peta.sumberDi(it.first, it.second) == Sumber.MAKANAN }
        repeat(p.peta.sisaDi(semak.first, semak.second)) { p.peta.ambil(semak.first, semak.second) }
        p.perbarui(Sumber.MAKANAN.tumbuh - 10f)
        val q = Permainan(Sumatera.buat())
        q.pulihkan(p.simpan())
        q.perbarui(11f)
        assertEquals(Sumber.MAKANAN, q.peta.sumberDi(semak.first, semak.second))
    }

    private companion object {
        /** Simpanan sungguhan dari build 234, detik ke-90 di peta Sumatera (gzip, base64). */
        const val VERSI_8 = "H4sIAAAAAAAC/6VXb0wURxSfnVk267Kex3F3UmpNa5UaYqgBa01skJttTZogadJ+sX9iQ+OpTZv6waqJVq+WqtjrRS1VOGiPkNYaQm0ricVY1KJBSw6hiHAF0ppKFcUarIjI2do3s3tw" +
            "d5wI3F5m37t5b97vN2/e7M521wwVyWYJobUUoXJofdBEtUNoEAJCnfCPcE1AyHJZ6BZahBvQWnlnnYDR/vvVtEMz9+AeHOkfw5v5CguaBg/+kKg2VxBvQo+HIP8e0i2UF5Iecs1DnC43" +
            "WY+h++W0Rg3VN2Isws+fwMVlHC4u6qI73bqvkIjDNwvvbcHj7/09AiSArdu8YA7d1An0Sry3PNF6rxI6QrfLeOz/SCouJAVe8h+o7DornBW44joBN66yG1uZPgc3SKgV8okwTqmHrHaB" +
            "f4twXAhPPq6ZjsIvIeIfbhOuw3A0oxtcO2BIc9Tw48KbYhWGSnA8KMI5YeAhEfKlMSOo7CYjdAGmdRdaJnc4uTVkZ7WiD4scFx4qNJZ3CCET4xXSIi8FofY44NonCAdTPB8H3PkJwpn0" +
            "hATjSGZwAnBmfcidOODuTADOouc/GMfajXt2vHPucxtfGmsTmtABXI7hmhm+CUc/9KwjWxGjz0qO5kTtpIPYC0HQrPCdNDoK7Ej72DuyHH81rjj5KWPGkcvwPjYrlMaeQmvD3IpxBN73" +
            "hl/62OGKcQV3y4gOVx8RTq7Ah7hfZrTfbhJZBjAsFbls2m46TZtULbiSNd5G1YL63dJ3qMxiI5cJmtWQyYa06JL5tjzCUeCNxatlRvP7IeNkCFljEpKRXJqwm6rIlWQQMEObZjSz0cds" +
            "U8OkWcMw9kkU4CmElysnOFMuSNLkgqmTJGh5AEFFathKlXBw5FINmWgQDUmVE9vhPOcY2WWPs7Drs+1xLKQ1xkKKR2Y/xRaS2e3GAk43FjAk7ZyOlKVxFDiNcEKz5gTN2pygGgchS6w8" +
            "WVZ/SKUH5YcR6fWfDsvL7I1FzMUWRz3Fyguq/nkVNevLZTPyYDPyE5Kx8pVk9Jv1vEkYOZ12Gl5fc5c9Ns2okWjCL5T4HkrYpoOM3gB56zazhYyxC8MKn+Wvqu4kz1+PsSPn6UFjLeSr" +
            "JbvGRcgSI4PK8hcXUCSpEr7p7+KAcHLlgPPZoJxdSTEAtzgrHZPLADyTDudtd5iH7VwapcGr5yHPqlCWINIzyqkcDuUGwif9udlw0qxTUPyXdUTLGNbShrXMMfsyYkTRxY/t175NeByy" +
            "t6ENlusSlX1HCEWd/gIHe3mcwMHen2rhJMwPEpeoflz6C9qv0K7Q0AHqDpWbAnMo2lcyxRiX3frsEv3V00m7Uq9QsdnT4UDd/nUOhIW+ozhY80WtKDErQlepLnsN+TfFqHRnE125oY9K" +
            "z1fmUbQ0az+LizYtqqqVRISawOsmtEZotyjDYXxuU7G0N59KAnItYd4b5NtLZH7MYP73qfQx3UGl1c4D3Lp5Z1aOwq0X6OwTV6n4nvIaRfOzPsph1nWOV2pVRZ8349VuyN/CeI7wRbh0" +
            "m1kr3aZoSq4sML5vAV888C/elFHD8serSTGqaopRVbKG8BPLTNofh22aKW9GEkVvO9P4PPvn4Vos6rUVqkGoPdyYyypQ1OTcRSaKf/HnMq71t/GKladyRPhS0SsTtuOalneptDDrFp/p" +
            "3vyMHIlbFe3ppcma+mnSGxS97hzgMy0/8+cxWdXZWQyWSWFslVFvGCZZtFRuVc9eXEWlu/e38mhbPvFnKxzLorXcUjTxG+cailY467l1sb2BZZXjJBp4atTrNbSfAIvP59jiZE38oO6o" +
            "A/n9Vp6doYrPa03y8Akj9CDmzWZIO2f4KMcxWXwLqWRkC30ZrMk2s8IURdnVhr3n8eFm3NCIJRX+9QRwcyc+14n9nbihE4uiZAETOICbbm7gNvAAv57ibAlLWdUB6i3ph0LIqu4A7QbX" +
            "WkAbZBtEtcuV+8npItK1h/R7SIoK//Z6yVAZGSwjA2Wkv4ykmcHgdpNdbrLTTba7SVkh8RYS+GBNN4FlwEMGPWTIQ+55SJGbVBWSDDOM6vKRDh8J+Eibj7T6yPUy9nmbqUB3fQU59DXZ" +
            "d5B97Kr2lLT0jExazENCYBi+neMAGmBCwCgI4AlsgSWEA6LXOcUBThdIt3K8AMeOgirrPRNQTdjkXW7TGnPZc9a73A6aiWsW0JK5ZgZN5VrqsGYCzcK1ZNBSQPsfxsGP3y0RAAA="
    }
}
