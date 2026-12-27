package id.aon.inti.jaringan

/** Pembaca dan penulis JSON kecil: Map, List, String, Long, Double, Boolean, dan null. */
internal object Json {
    class Rusak(pesan: String) : IllegalArgumentException(pesan)

    fun tulis(v: Any?): String = StringBuilder().also { tulis(it, v) }.toString()

    private fun tulis(k: StringBuilder, v: Any?) {
        when (v) {
            null -> k.append("null")
            is Boolean, is Int, is Long -> k.append(v.toString())
            is Map<*, *> -> {
                k.append('{')
                v.entries.forEachIndexed { i, (n, isi) ->
                    if (i > 0) k.append(',')
                    teks(k, n.toString())
                    k.append(':')
                    tulis(k, isi)
                }
                k.append('}')
            }
            is List<*> -> {
                k.append('[')
                v.forEachIndexed { i, isi -> if (i > 0) k.append(','); tulis(k, isi) }
                k.append(']')
            }
            else -> teks(k, v.toString())
        }
    }

    private fun teks(k: StringBuilder, s: String) {
        k.append('"')
        for (c in s) when {
            c == '"' || c == '\\' -> k.append('\\').append(c)
            c < ' ' -> k.append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> k.append(c)
        }
        k.append('"')
    }

    /** Melempar [Rusak] bila [s] bukan JSON yang sah. */
    fun baca(s: String): Any? {
        val p = Pembaca(s)
        val v = p.nilai(0)
        p.lewati()
        if (p.i < s.length) throw Rusak("sisa di ${p.i}")
        return v
    }

    private class Pembaca(private val s: String) {
        var i = 0

        fun lewati() { while (i < s.length && s[i] <= ' ') i++ }

        private fun ambil(): Char = if (i < s.length) s[i++] else throw Rusak("terpotong")

        private fun wajib(kata: String) {
            if (!s.startsWith(kata, i)) throw Rusak("bukan $kata di $i")
            i += kata.length
        }

        fun nilai(dalam: Int): Any? {
            if (dalam > 40) throw Rusak("terlalu dalam")
            lewati()
            return when (val c = if (i < s.length) s[i] else throw Rusak("terpotong")) {
                '{' -> objek(dalam)
                '[' -> larik(dalam)
                '"' -> teks()
                't' -> { wajib("true"); true }
                'f' -> { wajib("false"); false }
                'n' -> { wajib("null"); null }
                else -> if (c == '-' || c in '0'..'9') angka() else throw Rusak("huruf $c di $i")
            }
        }

        private fun objek(dalam: Int): Map<String, Any?> {
            val hasil = LinkedHashMap<String, Any?>()
            i++
            lewati()
            if (i < s.length && s[i] == '}') { i++; return hasil }
            while (true) {
                lewati()
                val nama = teks()
                lewati()
                if (ambil() != ':') throw Rusak("titik dua di $i")
                hasil[nama] = nilai(dalam + 1)
                lewati()
                when (ambil()) { ',' -> Unit; '}' -> return hasil; else -> throw Rusak("objek di $i") }
            }
        }

        private fun larik(dalam: Int): List<Any?> {
            val hasil = ArrayList<Any?>()
            i++
            lewati()
            if (i < s.length && s[i] == ']') { i++; return hasil }
            while (true) {
                hasil.add(nilai(dalam + 1))
                lewati()
                when (ambil()) { ',' -> Unit; ']' -> return hasil; else -> throw Rusak("larik di $i") }
            }
        }

        private fun teks(): String {
            if (ambil() != '"') throw Rusak("teks di $i")
            val k = StringBuilder()
            while (true) when (val c = ambil()) {
                '"' -> return k.toString()
                '\\' -> when (val d = ambil()) {
                    'n' -> k.append('\n')
                    't' -> k.append('\t')
                    'r' -> k.append('\r')
                    'b' -> k.append('\b')
                    'f' -> k.append('\u000c')
                    'u' -> {
                        if (i + 4 > s.length) throw Rusak("terpotong")
                        k.append((s.substring(i, i + 4).toIntOrNull(16) ?: throw Rusak("kode di $i")).toChar())
                        i += 4
                    }
                    '"', '\\', '/' -> k.append(d)
                    else -> throw Rusak("lolosan di $i")
                }
                else -> k.append(c)
            }
        }

        private fun angka(): Number {
            val awal = i
            while (i < s.length && (s[i] in '0'..'9' || s[i] in "+-.eE")) i++
            val t = s.substring(awal, i)
            return t.toLongOrNull() ?: t.toDoubleOrNull() ?: throw Rusak("angka $t")
        }
    }
}

internal fun Map<*, *>.angka(nama: String, bawaan: Int = 0) = (this[nama] as? Number)?.toInt() ?: bawaan
internal fun Map<*, *>.teks(nama: String) = this[nama] as? String ?: ""
internal fun Map<*, *>.ya(nama: String) = this[nama] == true
internal fun Map<*, *>.larik(nama: String) = this[nama] as? List<*> ?: emptyList<Any?>()
internal fun Map<*, *>.objek(nama: String) = larik(nama).filterIsInstance<Map<*, *>>()
