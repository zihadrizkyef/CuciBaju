package com.zihadrizkyef.cucibaju

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Step(val title: String, val minutes: Int, val group: String)

/** Rencana cuci + status proses yang sedang berjalan, disimpan di SharedPreferences. */
object Store {
    const val FILL = "Isi air"
    const val DRAIN = "Buang air"
    const val DEFAULT_FILL = 4
    const val DEFAULT_DRAIN = 15

    val defaultPlan = listOf(
        Step(FILL, DEFAULT_FILL, "Cuci"),
        Step("Cuci", 15, "Cuci"),
        Step(DRAIN, DEFAULT_DRAIN, "Cuci"),
        Step(FILL, DEFAULT_FILL, "Bilas"),
        Step("Bilas", 5, "Bilas"),
        Step(DRAIN, DEFAULT_DRAIN, "Bilas"),
        Step(FILL, DEFAULT_FILL, "Pewangi"),
        Step("Pewangi", 5, "Pewangi"),
        Step(DRAIN, DEFAULT_DRAIN, "Pewangi"),
        Step("Kering 1", 5, "Kering"),
        Step("Kering 2", 5, "Kering"),
    )

    /** Nama bawaan versi lama, diganti saat dibaca supaya menit yang sudah diatur tidak hilang. */
    private val oldNames = mapOf(
        "Isi air cuci, tunggu penuh" to "Isi air",
        "Isi air cuci" to "Isi air",
        "Putar tuas cuci" to "Cuci",
        "Buang air cuci" to "Buang air",
        "Isi air bilas, tunggu penuh" to "Isi air",
        "Isi air bilas" to "Isi air",
        "Putar tuas bilas" to "Bilas",
        "Buang air bilas" to "Buang air",
        "Isi air pewangi, tunggu penuh" to "Isi air",
        "Isi air pewangi" to "Isi air",
        "Putar tuas pewangi" to "Pewangi",
        "Keringkan bagian 1" to "Kering 1",
        "Keringkan bagian 2" to "Kering 2",
    )

    private fun prefs(c: Context) = c.getSharedPreferences("cucibaju", Context.MODE_PRIVATE)

    fun plan(c: Context): List<Step> {
        val p = prefs(c)
        var plan = p.getString("plan", null)?.let(::decode) ?: defaultPlan
        if (!p.contains("v")) {
            // Rencana v1.1 belum punya buang air di tahap Pewangi.
            val last = plan.indexOfLast { it.group == "Pewangi" }
            if (last >= 0 && plan.none { it.group == "Pewangi" && it.title == DRAIN }) {
                plan = plan.toMutableList().apply { add(last + 1, Step(DRAIN, DEFAULT_DRAIN, "Pewangi")) }
            }
            p.edit().putString("plan", encode(plan)).putInt("v", 2).apply()
        }
        return plan.map { withWater(c, it) }
    }

    fun isWater(step: Step) = step.title == FILL || step.title == DRAIN

    /** Isi air dan buang air sama lamanya di semua tahap, jadi menitnya diambil dari satu tempat. */
    fun withWater(c: Context, step: Step) = when (step.title) {
        FILL -> step.copy(minutes = c.fill)
        DRAIN -> step.copy(minutes = c.drain)
        else -> step
    }

    fun savePlan(c: Context, plan: List<Step>) = prefs(c).edit().putString("plan", encode(plan)).apply()

    private fun encode(plan: List<Step>): String {
        val arr = JSONArray()
        plan.forEach { arr.put(JSONObject().put("t", it.title).put("m", it.minutes).put("g", it.group)) }
        return arr.toString()
    }

    private fun decode(raw: String): List<Step> {
        val arr = JSONArray(raw)
        var group = "Cuci"
        return List(arr.length()) {
            val o = arr.getJSONObject(it)
            val title = o.getString("t")
            // Data versi lama belum punya tahap: tebak dari nama, selain itu ikut langkah sebelumnya.
            group = o.optString("g").ifEmpty {
                listOf("Bilas", "Pewangi", "Kering").firstOrNull { g -> title.contains(g, ignoreCase = true) } ?: group
            }
            Step(oldNames[title] ?: title, o.getInt("m"), group)
        }
    }

    var Context.fill: Int
        get() = prefs(this).getInt("fill", DEFAULT_FILL)
        set(v) = prefs(this).edit().putInt("fill", v).apply()

    var Context.drain: Int
        get() = prefs(this).getInt("drain", DEFAULT_DRAIN)
        set(v) = prefs(this).edit().putInt("drain", v).apply()

    /** URI nada alarm pilihan pengguna; null = nada alarm bawaan HP. */
    var Context.sound: String?
        get() = prefs(this).getString("sound", null)
        set(v) = prefs(this).edit().putString("sound", v).apply()

    /** Indeks langkah yang sedang jalan; -1 = tidak ada proses. */
    var Context.index: Int
        get() = prefs(this).getInt("index", -1)
        set(v) = prefs(this).edit().putInt("index", v).apply()

    /** Waktu (epoch ms) timer langkah ini habis. */
    var Context.endAt: Long
        get() = prefs(this).getLong("endAt", 0L)
        set(v) = prefs(this).edit().putLong("endAt", v).apply()

    /** True kalau timer sudah habis dan alarm berbunyi menunggu dikonfirmasi. */
    var Context.ringing: Boolean
        get() = prefs(this).getBoolean("ringing", false)
        set(v) = prefs(this).edit().putBoolean("ringing", v).apply()

    /** True kalau alarm sudah dimatikan tapi belum lanjut ke langkah berikutnya. */
    var Context.silenced: Boolean
        get() = prefs(this).getBoolean("silenced", false)
        set(v) = prefs(this).edit().putBoolean("silenced", v).apply()

    /** Salinan rencana yang dibekukan saat proses dimulai, supaya edit tidak mengacaukan proses berjalan. */
    var Context.runPlan: List<Step>
        get() = prefs(this).getString("runPlan", null)?.let(::decode) ?: emptyList()
        set(v) = prefs(this).edit().putString("runPlan", encode(v)).apply()
}
