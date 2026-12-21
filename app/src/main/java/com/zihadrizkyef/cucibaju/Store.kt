package com.zihadrizkyef.cucibaju

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Step(val title: String, val minutes: Int)

/** Rencana cuci + status proses yang sedang berjalan, disimpan di SharedPreferences. */
object Store {
    val defaultPlan = listOf(
        Step("Isi air cuci, tunggu penuh", 5),
        Step("Putar tuas cuci", 15),
        Step("Buang air cuci", 3),
        Step("Isi air bilas, tunggu penuh", 5),
        Step("Putar tuas bilas", 5),
        Step("Buang air bilas", 3),
        Step("Isi air pewangi, tunggu penuh", 5),
        Step("Putar tuas pewangi", 5),
        Step("Keringkan bagian 1", 5),
        Step("Keringkan bagian 2", 5),
    )

    private fun prefs(c: Context) = c.getSharedPreferences("cucibaju", Context.MODE_PRIVATE)

    fun plan(c: Context): List<Step> {
        val raw = prefs(c).getString("plan", null) ?: return defaultPlan
        val arr = JSONArray(raw)
        return List(arr.length()) {
            val o = arr.getJSONObject(it)
            Step(o.getString("t"), o.getInt("m"))
        }
    }

    fun savePlan(c: Context, plan: List<Step>) {
        val arr = JSONArray()
        plan.forEach { arr.put(JSONObject().put("t", it.title).put("m", it.minutes)) }
        prefs(c).edit().putString("plan", arr.toString()).apply()
    }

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

    /** Salinan rencana yang dibekukan saat proses dimulai, supaya edit tidak mengacaukan proses berjalan. */
    var Context.runPlan: List<Step>
        get() {
            val raw = prefs(this).getString("runPlan", null) ?: return emptyList()
            val arr = JSONArray(raw)
            return List(arr.length()) {
                val o = arr.getJSONObject(it)
                Step(o.getString("t"), o.getInt("m"))
            }
        }
        set(v) {
            val arr = JSONArray()
            v.forEach { arr.put(JSONObject().put("t", it.title).put("m", it.minutes)) }
            prefs(this).edit().putString("runPlan", arr.toString()).apply()
        }
}
