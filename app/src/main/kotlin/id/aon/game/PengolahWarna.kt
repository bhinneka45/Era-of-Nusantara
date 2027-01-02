package id.aon.game

import android.annotation.TargetApi
import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.util.Log
import id.aon.inti.SuasanaHari

/**
 * Pengolah warna Android 13 ke atas: dunia direkam ke satu [RenderNode], lalu shader mewarnainya menurut
 * jam, melandaikan bagian yang terlalu terang, dan memunculkan lagi warna asli di sekitar obor.
 */
@TargetApi(33)
class PengolahWarna private constructor(private val shader: RuntimeShader) {
    private val simpul = RenderNode("dunia")

    fun rekam(lebar: Int, tinggi: Int): Canvas {
        simpul.setPosition(0, 0, lebar, tinggi)
        return simpul.beginRecording()
    }

    /** [lampu] berisi empat angka tiap cahaya: x, y, jari-jari, dan kekuatannya. */
    fun gambar(c: Canvas, s: SuasanaHari, lampu: FloatArray) {
        simpul.endRecording()
        shader.setFloatUniform("kali", s.merah, s.hijau, s.biru)
        shader.setFloatUniform("pekat", s.pekat)
        shader.setFloatUniform("kontras", s.kontras)
        shader.setFloatUniform("bayang", s.bayangMerah / 255f, s.bayangHijau / 255f, s.bayangBiru / 255f)
        shader.setFloatUniform("sorot", s.sorotMerah / 255f, s.sorotHijau / 255f, s.sorotBiru / 255f)
        shader.setFloatUniform("malam", s.malam)
        shader.setFloatUniform("lampu", lampu)
        // Efek menyalin nilai shader saat dibuat, jadi dibuat ulang tiap bingkai.
        simpul.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "isi"))
        c.drawRenderNode(simpul)
    }

    companion object {
        const val LAMPU = 48

        /** Null bila shader ditolak HP; pemanggil memakai cara lama. */
        fun buat(): PengolahWarna? = try {
            PengolahWarna(RuntimeShader(KODE))
        } catch (e: Exception) {
            Log.w("AoN", "Shader warna tidak bisa dipakai", e)
            null
        }

        private const val KODE = """
            uniform shader isi;
            uniform float3 kali;
            uniform float pekat;
            uniform float kontras;
            uniform float3 bayang;
            uniform float3 sorot;
            uniform float malam;
            uniform float4 lampu[48];

            half4 main(float2 p) {
                half4 w = isi.eval(p);
                float3 asli = float3(w.rgb);
                float3 terangMata = float3(0.213, 0.715, 0.072);
                float3 c = asli * kali;
                c = mix(float3(dot(c, terangMata)), c, pekat);
                c = (c - 0.45) * kontras + 0.45;
                float l = clamp(dot(c, terangMata), 0.0, 1.0);
                c += bayang * (1.0 - l) * (1.0 - l) + sorot * l * l;
                float3 lebih = max(c - 0.78, 0.0);
                c = min(c, float3(0.78)) + 0.22 * (1.0 - exp(-lebih / 0.22));
                float nyala = 0.0;
                for (int i = 0; i < 48; i++) {
                    float4 q = lampu[i];
                    if (q.w > 0.0) {
                        float2 d = (p - q.xy) / float2(q.z, q.z * 0.62);
                        float m = clamp(1.0 - length(d), 0.0, 1.0);
                        nyala = max(nyala, m * m * (3.0 - 2.0 * m) * q.w);
                    }
                }
                float3 hangat = asli * float3(1.12, 0.90, 0.62) + float3(0.05, 0.02, 0.0);
                c = mix(c, hangat, nyala * malam * 0.85);
                return half4(half3(clamp(c, 0.0, 1.0)), 1.0) * w.a;
            }
        """
    }
}
