package com.mytracker.expense

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

val Green = Color(0xFF0F9D58)
val Amber = Color(0xFFE8A100)
val cBlue = Color(0xFF1E88E5)
val cPurple = Color(0xFF8E24AA)
val cRed = Color(0xFFE53935)
val cGreen = Color(0xFF43A047)

private val Pal = listOf(
    0xFFF57C00, 0xFF1E88E5, 0xFFE53935, 0xFF43A047, 0xFF8E24AA, 0xFFFFB300,
    0xFF00897B, 0xFFD81B60, 0xFF3949AB, 0xFF6D4C41, 0xFF039BE5, 0xFF7CB342
).map { Color(it) }

fun catColor(c: Cat): Color = Pal[Math.floorMod(c.ci, Pal.size)]

val LightC = lightColorScheme(
    primary = Green, onPrimary = Color.White,
    background = Color(0xFFF2F6F3), surface = Color.White, onSurface = Color(0xFF17251C),
    surfaceVariant = Color(0xFFE6F5EC), onSurfaceVariant = Color(0xFF6B7C72),
    outlineVariant = Color(0xFFE2E9E4), error = Color(0xFFD93025)
)
val DarkC = darkColorScheme(
    primary = Color(0xFF34C77B), onPrimary = Color(0xFF07140D),
    background = Color(0xFF0F1713), surface = Color(0xFF18231D), onSurface = Color(0xFFE8F0EA),
    surfaceVariant = Color(0xFF1D3327), onSurfaceVariant = Color(0xFF93A89B),
    outlineVariant = Color(0xFF26362D), error = Color(0xFFF28B82)
)

private val bn = Locale("bn", "BD")

fun money(n: Double): String =
    "৳" + NumberFormat.getIntegerInstance(Locale("en", "IN")).format(Math.round(n))

fun today(): String = LocalDate.now().toString()

fun bnDate(d: String): String =
    if (d.isBlank()) "—" else LocalDate.parse(d).format(DateTimeFormatter.ofPattern("d MMMM yyyy", bn))

fun bnMonth(m: String): String = YearMonth.parse(m).format(DateTimeFormatter.ofPattern("MMMM yyyy", bn))

fun bnMonthShort(m: String): String = YearMonth.parse(m).format(DateTimeFormatter.ofPattern("MMMM", bn))

fun bnNum(n: Int, group: Boolean = false): String =
    NumberFormat.getIntegerInstance(bn).apply { isGroupingUsed = group }.format(n)

/** সাব ক্যাটাগরি হলে তার মূল ক্যাটাগরি, নইলে নিজেই। */
fun rootOf(cats: List<Cat>, id: String): Cat {
    val c = cats.find { it.id == id } ?: return Cat("", "📦", "অন্যান্য", false)
    return if (c.parent.isNotEmpty()) cats.find { it.id == c.parent } ?: c else c
}

fun fullName(cats: List<Cat>, id: String): String {
    val c = cats.find { it.id == id } ?: return "অন্যান্য"
    val p = cats.find { it.id == c.parent }
    return if (p != null) "${p.name} › ${c.name}" else c.name
}

fun catOf(cats: List<Cat>, id: String): Cat = cats.find { it.id == id } ?: Cat("", "📦", "অন্যান্য", false)

/** স্মার্ট পরামর্শ: কোন খাতে বেশি খরচ, গত মাসের তুলনা, বাজেট সতর্কতা। */
fun insights(s: AppState, mon: String): List<String> {
    val e = s.exp.filter { it.date.startsWith(mon) }
    val tot = e.sumOf { it.amt }
    if (tot <= 0) return listOf("এই মাসে এখনো কোনো খরচ যোগ করা হয়নি।")
    val out = mutableListOf<String>()
    val top = e.groupBy { rootOf(s.cats, it.cat).id }.map { it.key to it.value.sumOf { x -> x.amt } }.maxByOrNull { it.second }!!
    val c = catOf(s.cats, top.first)
    out += "এই মাসে ${c.name} খাতে সবচেয়ে বেশি খরচ হয়েছে (${Math.round(top.second / tot * 100)}%)।"
    val prev = YearMonth.parse(mon).minusMonths(1).toString()
    val pt = s.exp.filter { it.date.startsWith(prev) }.sumOf { it.amt }
    if (pt > 0) {
        val d = Math.round((tot - pt) / pt * 100)
        out += when {
            d > 0 -> "গত মাসের চেয়ে ${d}% বেশি খরচ হয়েছে।"
            d < 0 -> "গত মাসের চেয়ে ${-d}% কম খরচ হয়েছে। 👍"
            else -> "গত মাসের সমান খরচ হয়েছে।"
        }
    }
    if (s.budgetFor(mon) > 0 && tot > s.budgetFor(mon)) out += "পরের মাসে ${c.name} খাতে একটু কমানোর চেষ্টা করুন।"
    return out
}
