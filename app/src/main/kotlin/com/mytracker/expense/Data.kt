package com.mytracker.expense

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Expense(val id: String, val amt: Double, val cat: String, val date: String, val note: String)
data class Debt(
    val id: String, val type: String, val name: String, val amt: Double,
    val date: String, val due: String, val note: String, val paid: Boolean
)
data class Cat(val id: String, val icon: String, val name: String, val def: Boolean, val ci: Int = 0, val parent: String = "")
data class BankAcc(val id: String, val name: String, val bal: Double, val note: String)
data class Cfg(val url: String, val key: String, val auto: Boolean, val last: String)
data class AppState(
    val exp: List<Expense>, val debts: List<Debt>, val cats: List<Cat>,
    val budget: Double, val dark: Boolean, val name: String = "",
    val banks: List<BankAcc> = emptyList(), val budgets: Map<String, Double> = emptyMap()
)

/** নির্দিষ্ট মাসের বাজেট; সেই মাসে না দিলে আগের সর্বশেষ দেওয়া বাজেটই চলে। */
fun AppState.budgetFor(mon: String): Double =
    budgets.filterKeys { it <= mon }.maxByOrNull { it.key }?.value ?: budget

fun uid(): String = UUID.randomUUID().toString().take(8)

private val tree = listOf(
    Triple("👤", "নিজের খরচ", listOf("🚌" to "যাতায়াত", "🍽️" to "খাবার", "📱" to "মোবাইল", "🛍️" to "কেনাকাটা", "💊" to "ওষুধ", "🎬" to "বিনোদন")),
    Triple("👨‍👩‍👦", "বাবা-মায়ের খরচ", listOf("💊" to "ওষুধ", "💵" to "হাত খরচ", "👕" to "কাপড়", "🎁" to "উপহার")),
    Triple("👦", "ছেলে-মেয়ের খরচ", listOf("💊" to "ওষুধ", "🎓" to "স্কুল ফি", "🧸" to "খেলনা", "🍽️" to "খাবার")),
    Triple("👩", "স্ত্রীর খরচ", listOf("👗" to "কাপড়", "💵" to "হাত খরচ", "💊" to "ওষুধ", "🧾" to "অন্য খরচ")),
    Triple("🏠", "সংসার খরচ", listOf("🛒" to "বাজার", "🏠" to "বাসা-ভাড়া", "⚡" to "বিদ্যুৎ বিল", "💧" to "পানি বিল", "🔥" to "গ্যাস বিল", "🌐" to "ইন্টারনেট"))
)

/** মূল ক্যাটাগরি (কার জন্য খরচ) + তার সাব ক্যাটাগরি (কী খরচ) */
val defaultCats: List<Cat> = tree.flatMapIndexed { i, t ->
    listOf(Cat("d$i", t.first, t.second, true, i)) +
        t.third.mapIndexed { j, c -> Cat("d${i}s$j", c.first, c.second, false, i, "d$i") }
}

fun emptyState() = AppState(emptyList(), emptyList(), defaultCats, 25000.0, false)

private fun JSONArray.objs(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

fun AppState.toJson(): JSONObject = JSONObject().apply {
    put("budget", budget)
    put("dark", dark)
    put("name", name)
    put("banks", JSONArray().also { a ->
        banks.forEach { a.put(JSONObject().put("id", it.id).put("name", it.name).put("bal", it.bal).put("note", it.note)) }
    })
    put("budgets", JSONObject().also { o -> budgets.forEach { (k, v) -> o.put(k, v) } })
    put("exp", JSONArray().also { a ->
        exp.forEach {
            a.put(JSONObject().put("id", it.id).put("amt", it.amt).put("cat", it.cat)
                .put("date", it.date).put("note", it.note))
        }
    })
    put("debts", JSONArray().also { a ->
        debts.forEach {
            a.put(JSONObject().put("id", it.id).put("type", it.type).put("name", it.name)
                .put("amt", it.amt).put("date", it.date).put("due", it.due)
                .put("note", it.note).put("paid", it.paid))
        }
    })
    put("cats", JSONArray().also { a ->
        cats.forEach {
            a.put(JSONObject().put("id", it.id).put("icon", it.icon).put("name", it.name).put("def", it.def).put("ci", it.ci).put("parent", it.parent))
        }
    })
}

private fun truthy(v: Any?) = v == true || (v is Number && v.toInt() != 0)

/** পুরনো ওয়েব অ্যাপের ব্যাকআপ ফরম্যাটও (i/n, paid=0/1) পড়তে পারে। */
fun parseState(j: JSONObject): AppState {
    val cats = (j.optJSONArray("cats") ?: JSONArray()).objs().map {
        Cat(it.getString("id"), it.optString("icon", it.optString("i", "📦")),
            it.optString("name", it.optString("n", "অন্যান্য")), truthy(it.opt("def")),
            it.optInt("ci", Math.abs(it.getString("id").hashCode())), it.optString("parent", ""))
    }.ifEmpty { defaultCats }
    val exp = (j.optJSONArray("exp") ?: JSONArray()).objs().map {
        Expense(it.optString("id", uid()), it.optDouble("amt", 0.0), it.optString("cat"),
            it.optString("date"), it.optString("note"))
    }
    val debts = (j.optJSONArray("debts") ?: JSONArray()).objs().map {
        Debt(it.optString("id", uid()), it.optString("type", "given"), it.optString("name"),
            it.optDouble("amt", 0.0), it.optString("date"), it.optString("due"),
            it.optString("note"), truthy(it.opt("paid")))
    }
    val banks = (j.optJSONArray("banks") ?: JSONArray()).objs().map {
        BankAcc(it.optString("id", uid()), it.optString("name"), it.optDouble("bal", 0.0), it.optString("note"))
    }
    val bj = j.optJSONObject("budgets")
    val budgets: Map<String, Double> =
        if (bj == null) emptyMap() else bj.keys().asSequence().associateWith { bj.optDouble(it, 0.0) }
    return AppState(exp, debts, cats, j.optDouble("budget", 25000.0), j.optBoolean("dark", false),
        j.optString("name", ""), banks, budgets)
}

fun num(d: Double): String = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString()

fun csv(s: AppState): String {
    fun q(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
    val rows = listOf(listOf("তারিখ", "ক্যাটাগরি", "পরিমাণ", "নোট")) +
        s.exp.sortedBy { it.date }.map { e ->
            listOf(e.date, fullName(s.cats, e.cat), num(e.amt), e.note)
        }
    return "\uFEFF" + rows.joinToString("\n") { r -> r.joinToString(",") { q(it) } }
}

/** ডেটা ফোনে (SharedPreferences) থাকে; চাইলে Apps Script দিয়ে গুগল শিট ও ড্রাইভেও ব্যাকআপ হয়। */
class Store(private val ctx: Context) {
    private val sp = ctx.getSharedPreferences("et", Context.MODE_PRIVATE)
    private val h = Handler(Looper.getMainLooper())
    private val autoRun = Runnable { sync(true) }

    var s by mutableStateOf(load())
        private set

    var cfg by mutableStateOf(
        Cfg(sp.getString("url", "") ?: "", sp.getString("key", "") ?: "",
            sp.getBoolean("auto", true), sp.getString("last", "") ?: "")
    )
        private set

    private fun load(): AppState = try {
        parseState(JSONObject(sp.getString("data", "") ?: ""))
    } catch (e: Exception) {
        emptyState()
    }

    fun update(f: (AppState) -> AppState) {
        s = f(s)
        sp.edit().putString("data", s.toJson().toString()).apply()
        if (cfg.auto && cfg.url.isNotBlank()) {
            h.removeCallbacks(autoRun)
            h.postDelayed(autoRun, 4000)
        }
    }

    fun replace(st: AppState) = update { st }

    fun saveCfg(c: Cfg) {
        cfg = c
        sp.edit().putString("url", c.url).putString("key", c.key).putBoolean("auto", c.auto)
            .putString("last", c.last).apply()
    }

    private fun toast(t: String) = h.post { Toast.makeText(ctx, t, Toast.LENGTH_SHORT).show() }

    private fun http(url: String, post: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 20000
        c.readTimeout = 40000
        if (post != null) {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "text/plain;charset=utf-8")
            c.outputStream.use { it.write(post.toByteArray(Charsets.UTF_8)) }
        }
        return c.inputStream.bufferedReader().use { it.readText() }
    }

    /** গুগল শিট + গুগল ড্রাইভে ব্যাকআপ পাঠায়। */
    fun sync(quiet: Boolean = false) {
        val c = cfg
        if (c.url.isBlank()) { if (!quiet) toast("প্রথমে Apps Script URL দিন"); return }
        val st = s
        Thread {
            try {
                val cn = JSONObject()
                st.cats.forEach { k -> cn.put(k.id, fullName(st.cats, k.id)) }
                val body = JSONObject().put("key", c.key).put("data", st.toJson()).put("cn", cn)
                val j = JSONObject(http(c.url, body.toString()))
                if (!j.optBoolean("ok")) throw Exception(j.optString("err", "অজানা ত্রুটি"))
                val now = SimpleDateFormat("d/M/yyyy HH:mm", Locale.US).format(Date())
                h.post { saveCfg(cfg.copy(last = now)) }
                if (!quiet) toast("গুগল শিট ও ড্রাইভে ব্যাকআপ সফল ✓")
            } catch (e: Exception) {
                if (!quiet) toast("ব্যাকআপ ব্যর্থ: ${e.message}")
            }
        }.start()
    }

    /** গুগল শিট/ড্রাইভের ব্যাকআপ থেকে ডেটা ফেরত আনে। */
    fun restore() {
        val c = cfg
        if (c.url.isBlank()) { toast("প্রথমে Apps Script URL দিন"); return }
        Thread {
            try {
                val sep = if (c.url.contains("?")) "&" else "?"
                val j = JSONObject(http(c.url + sep + "key=" + URLEncoder.encode(c.key, "UTF-8"), null))
                if (!j.optBoolean("ok")) throw Exception(j.optString("err", "অজানা ত্রুটি"))
                val st = parseState(j.getJSONObject("data"))
                h.post { replace(st) }
                toast("রিস্টোর সম্পন্ন ✓")
            } catch (e: Exception) {
                toast("রিস্টোর ব্যর্থ: ${e.message}")
            }
        }.start()
    }
}
