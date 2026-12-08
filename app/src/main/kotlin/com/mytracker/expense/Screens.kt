package com.mytracker.expense

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(
    s: AppState, mon: String, onShift: (Int) -> Unit, onEdit: (Expense) -> Unit,
    onDebts: () -> Unit, onReport: () -> Unit, onBudget: () -> Unit, onBank: () -> Unit
) {
    val bud = s.budgetFor(mon)
    val e = s.exp.filter { it.date.startsWith(mon) }
    val tot = e.sumOf { it.amt }
    val td = s.exp.filter { it.date == today() }.sumOf { it.amt }
    val rem = bud - tot
    val p = if (bud > 0) minOf(999, Math.round(tot / bud * 100).toInt()) else 0
    val red = MaterialTheme.colorScheme.error
    val col = if (p >= 100) red else if (p >= 80) Amber else MaterialTheme.colorScheme.primary
    val by = e.groupBy { rootOf(s.cats, it.cat).id }.map { it.key to it.value.sumOf { x -> x.amt } }.sortedByDescending { it.second }
    val overdue = s.debts.count { !it.paid && it.due.isNotBlank() && it.due < today() }
    val isNow = mon == today().take(7)
    val left = YearMonth.parse(mon).lengthOfMonth() - LocalDate.now().dayOfMonth + 1
    val track = MaterialTheme.colorScheme.outlineVariant
    val prim = MaterialTheme.colorScheme.primary

    if (s.name.isNotBlank()) Text("আসসালামু আলাইকুম, ${s.name} 😊", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    MonthBar(bnMonth(mon), onShift)
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0B8F4D), Color(0xFF1DB954)))).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.wallet), contentDescription = null, modifier = Modifier.size(96.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("মোট খরচ", color = Color.White.copy(alpha = 0.9f))
                Text(money(tot), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("📅 এ মাস (${bnMonth(mon)})", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Tile("📆", "আজকের খরচ", money(td), cBlue, Modifier.weight(1f))
        Tile("🧾", "এই মাসে মোট", money(tot), cPurple, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Tile("💼", "মাসিক বাজেট ✏️", money(bud), cRed, Modifier.weight(1f).clickable { onBudget() })
        Tile("🎯", "অবশিষ্ট", money(rem), cGreen, Modifier.weight(1f), if (rem < 0) red else Color.Unspecified)
    }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val sw = 11.dp.toPx()
                    val tl = Offset(sw / 2, sw / 2)
                    val sz = Size(size.width - sw, size.height - sw)
                    if (p > 100) {
                        val g = 360f * 100f / p
                        drawArc(prim, -90f, g, false, topLeft = tl, size = sz, style = Stroke(sw))
                        drawArc(red, -90f + g, 360f - g, false, topLeft = tl, size = sz, style = Stroke(sw))
                    } else {
                        drawArc(track, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(sw))
                        drawArc(col, -90f, p * 3.6f, false, topLeft = tl, size = sz,
                            style = Stroke(sw, cap = StrokeCap.Round))
                    }
                }
                Text("$p%", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("বাজেট ব্যবহার", fontWeight = FontWeight.Bold)
                Mu("${money(tot)} / ${money(bud)}")
                if (isNow && rem > 0) Mu("দিনে গড়ে ${money(rem / left)} খরচ করা যাবে")
            }
        }
        if (rem < 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                "❗ বাজেট ${money(-rem)} ছাড়িয়েছে!", color = red, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(red.copy(alpha = 0.12f)).padding(10.dp)
            )
        }
    }
    Panel(Modifier.clickable { onBank() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🏦", fontSize = 26.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("ব্যাংকে জমা (আলাদা হিসাব)", fontWeight = FontWeight.Bold)
                Mu("মাসিক বাজেটের সাথে যুক্ত নয়")
            }
            Text(money(s.banks.sumOf { it.bal }), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
    if (overdue > 0) Panel(Modifier.clickable { onDebts() }) {
        Text("${bnNum(overdue)}টি দেনা-পাওনার তারিখ পেরিয়েছে", fontWeight = FontWeight.Bold, color = red)
        Mu("দেখতে ট্যাপ করুন")
    }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("👥 কার জন্য কত খরচ", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onReport) { Text("বিস্তারিত দেখুন →", fontSize = 12.sp) }
        }
        if (by.isEmpty()) Mu("এই মাসে কোনো খরচ নেই")
        else Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            by.forEach { (k, v) ->
                val c = catOf(s.cats, k)
                Column(
                    Modifier.width(82.dp).clip(RoundedCornerShape(14.dp)).background(catColor(c).copy(alpha = 0.15f))
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(c.icon, fontSize = 24.sp)
                    Text(c.name, fontSize = 12.sp, maxLines = 1)
                    Text(money(v), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    Tip(insights(s, mon))
    Panel {
        Text("সাম্প্রতিক খরচ", fontWeight = FontWeight.Bold)
        val recent = s.exp.sortedByDescending { it.date }.take(6)
        if (recent.isEmpty()) Mu("+ বাটনে ট্যাপ করে প্রথম খরচ যোগ করুন")
        recent.forEach { x -> ExpRow(x, s.cats) { onEdit(x) } }
    }
}

@Composable
fun CalendarScreen(
    s: AppState, mon: String, sel: String, onShift: (Int) -> Unit,
    onSel: (String) -> Unit, onEdit: (Expense) -> Unit, onAdd: () -> Unit
) {
    val ym = YearMonth.parse(mon)
    val off = ym.atDay(1).dayOfWeek.value % 7 // রবিবার = 0
    val n = ym.lengthOfMonth()
    val inMonth = s.exp.filter { it.date.startsWith(mon) }
    val dotCol = inMonth.groupBy { it.date }.mapValues { (_, l) ->
        catColor(catOf(s.cats, l.groupBy { it.cat }.maxByOrNull { g -> g.value.sumOf { x -> x.amt } }!!.key))
    }
    val cells = (List(off) { 0 } + (1..n)).let { it + List((7 - it.size % 7) % 7) { 0 } }
    val dayList = s.exp.filter { it.date == sel }
    MonthBar(bnMonth(mon), onShift)
    Panel {
        Row {
            listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি").forEach {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Mu(it) }
            }
        }
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { d ->
                    if (d == 0) Spacer(Modifier.weight(1f).aspectRatio(1f))
                    else {
                        val k = "$mon-${d.toString().padStart(2, '0')}"
                        val on = k == sel
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(CircleShape)
                                .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { onSel(k) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(bnNum(d), fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            dotCol[k]?.let { c ->
                                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                                    .size(5.dp).clip(CircleShape).background(c))
                            }
                        }
                    }
                }
            }
        }
    }
    Panel {
        Row {
            Text(bnDate(sel) + if (sel == today()) " (আজ)" else "", fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            Text("মোট: ${money(dayList.sumOf { it.amt })}", fontWeight = FontWeight.Bold)
        }
        if (dayList.isEmpty()) Mu("এই দিনে কোনো খরচ নেই", Modifier.padding(vertical = 10.dp))
        dayList.forEach { x -> ExpRow(x, s.cats) { onEdit(x) } }
        Spacer(Modifier.height(10.dp))
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("📝 নতুন খরচ যোগ করুন") }
    }
}

@Composable
fun ReportScreen(
    s: AppState, mon: String, yr: Int, onShift: (Int) -> Unit,
    onYear: (Int) -> Unit, onMonth: (String) -> Unit
) {
    var rt by rememberSaveable { mutableStateOf(0) }
    Pills(listOf("মাসিক", "বার্ষিক", "তুলনা"), rt) { rt = it }
    when (rt) {
        0 -> {
            val e = s.exp.filter { it.date.startsWith(mon) }
            val tot = e.sumOf { it.amt }
            val by = e.groupBy { rootOf(s.cats, it.cat).id }.map { it.key to it.value.sumOf { x -> x.amt } }.sortedByDescending { it.second }
            MonthBar(bnMonth(mon), onShift)
            Panel {
                if (by.isEmpty()) Mu("এই মাসে কোনো খরচ নেই")
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Donut(by.map { catColor(catOf(s.cats, it.first)) to it.second }, tot)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        by.take(6).forEach { (k, v) ->
                            val c = catOf(s.cats, k)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(catColor(c)))
                                Spacer(Modifier.width(6.dp))
                                Text(c.name, fontSize = 13.sp, maxLines = 1, modifier = Modifier.weight(1f))
                                Text("%.1f%%".format(v / tot * 100), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            Tip(insights(s, mon))
            Panel {
                Text("খাত অনুযায়ী বিস্তারিত", fontWeight = FontWeight.Bold)
                if (e.isEmpty()) Mu("এই মাসে কোনো খরচ নেই") else RootDetail(s, e)
            }
        }
        1 -> {
            val ms = (1..12).map { i ->
                val k = "%d-%02d".format(yr, i)
                k to s.exp.filter { it.date.startsWith(k) }.sumOf { it.amt }
            }
            val mx = maxOf(ms.maxOf { it.second }, 1.0)
            val tot = ms.sumOf { it.second }
            val nz = ms.filter { it.second > 0 }
            val hi = nz.maxByOrNull { it.second }
            val by = s.exp.filter { it.date.startsWith(yr.toString()) }.groupBy { rootOf(s.cats, it.cat).id }
                .map { it.key to it.value.sumOf { x -> x.amt } }.sortedByDescending { it.second }
            MonthBar(bnNum(yr), onYear)
            Panel {
                Text("মাসভিত্তিক খরচ", fontWeight = FontWeight.Bold)
                ms.forEach { (k, v) ->
                    Row(Modifier.padding(top = 10.dp).clickable { onMonth(k) }, verticalAlignment = Alignment.CenterVertically) {
                        Text(bnMonthShort(k), modifier = Modifier.width(88.dp))
                        Box(Modifier.weight(1f)) {
                            Bar((v / mx).toFloat(), if (v > s.budgetFor(k)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        }
                        Text(money(v), fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(84.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Mu("বাজেট ছাড়ালে বার লাল হয়। মাসে ট্যাপ করলে সেই মাসের হিসাব খুলবে।")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile("🗓️", "বছরের মোট", money(tot), cBlue, Modifier.weight(1f))
                Tile("📈", "মাসে গড়", money(if (nz.isEmpty()) 0.0 else tot / nz.size), cPurple, Modifier.weight(1f))
            }
            if (hi != null) Panel {
                Row {
                    Text("সবচেয়ে বেশি খরচ", modifier = Modifier.weight(1f))
                    Text("${bnMonthShort(hi.first)} · ${money(hi.second)}", fontWeight = FontWeight.Bold)
                }
            }
            Panel {
                Text("বছরের খাত অনুযায়ী (কার জন্য কত)", fontWeight = FontWeight.Bold)
                if (by.isEmpty()) Mu("এই বছরে কোনো খরচ নেই") else RootDetail(s, s.exp.filter { it.date.startsWith(yr.toString()) })
            }
        }
        else -> {
            val prev = YearMonth.parse(mon).minusMonths(1).toString()
            fun group(m: String) = s.exp.filter { it.date.startsWith(m) }.groupBy { rootOf(s.cats, it.cat).id }
                .mapValues { it.value.sumOf { x -> x.amt } }
            val cur = group(mon)
            val old = group(prev)
            val keys = (cur.keys + old.keys).sortedByDescending { cur[it] ?: 0.0 }
            MonthBar(bnMonth(mon), onShift)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile("⏮️", bnMonthShort(prev), money(old.values.sum()), cBlue, Modifier.weight(1f))
                Tile("⏭️", bnMonthShort(mon), money(cur.values.sum()), cPurple, Modifier.weight(1f))
            }
            Panel {
                Text("ক্যাটাগরি তুলনা", fontWeight = FontWeight.Bold)
                if (keys.isEmpty()) Mu("তুলনার মতো খরচ নেই")
                keys.forEach { k ->
                    val c = catOf(s.cats, k)
                    val a = old[k] ?: 0.0
                    val b = cur[k] ?: 0.0
                    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBox(c.icon, catColor(c).copy(alpha = 0.15f))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, fontWeight = FontWeight.SemiBold)
                            Mu("${money(a)} → ${money(b)}")
                        }
                        if (b > a) Chip("▲ ${money(b - a)}", red = true)
                        else if (b < a) Chip("▼ ${money(a - b)}")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
fun DebtScreen(s: AppState, dt: String, onDt: (String) -> Unit, onEdit: (Debt) -> Unit) {
    val list = s.debts.filter { it.type == dt }
        .sortedWith(compareBy<Debt> { it.paid }.thenBy { it.due.ifBlank { "9" } })
    val open = list.filter { !it.paid }
    Pills(listOf("যে টাকা পাবো", "যে টাকা দিতে হবে"), if (dt == "given") 0 else 1) { onDt(if (it == 0) "given" else "taken") }
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (dt == "given") "মোট পাবো" else "মোট দিতে হবে", modifier = Modifier.weight(1f))
            Text(money(open.sumOf { it.amt }), fontSize = 28.sp, fontWeight = FontWeight.Bold,
                color = if (dt == "given") cGreen else cRed)
        }
    }
    Panel {
        if (list.isEmpty()) Mu("কোনো তথ্য নেই")
        list.forEach { d ->
            val k = if (d.due.isBlank()) null
                else ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(d.due)).toInt()
            Row(
                Modifier.fillMaxWidth().clickable { onEdit(d) }.padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBox("👤", cBlue.copy(alpha = 0.15f))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(d.name, fontWeight = FontWeight.SemiBold)
                    Mu(bnDate(d.date) + if (d.note.isNotBlank()) " · ${d.note}" else "")
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(money(d.amt), fontWeight = FontWeight.Bold)
                    when {
                        d.paid -> Chip("পরিশোধিত")
                        k == null -> {}
                        k < 0 -> Chip("${bnNum(-k)} দিন বকেয়া", red = true)
                        else -> Chip("বাকি: ${bnNum(k)} দিন")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onEdit(Debt("", dt, "", 0.0, today(), "", "", false)) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("+ যোগ করুন") }
    }
}

@Composable
fun SettingsScreen(
    store: Store, sub: String, onSub: (String) -> Unit, onConfirm: (String, () -> Unit) -> Unit,
    onExportJson: () -> Unit, onExportCsv: () -> Unit, onImport: () -> Unit, onCatEdit: (Cat) -> Unit,
    mon: String, onBudget: () -> Unit
) {
    val s = store.s
    val cfg = store.cfg
    var dlg by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }

    when (sub) {
        "cats" -> {
            Mu("মূল ক্যাটাগরি = কার জন্য খরচ (নিজের, বাবা-মা, ছেলে-মেয়ে, স্ত্রী, সংসার)। সাব ক্যাটাগরি = কী খরচ (ওষুধ, হাত খরচ, স্কুল ফি...)। যেকোনোটায় ট্যাপ করে সম্পাদনা করুন।")
            s.cats.filter { it.parent.isEmpty() }.forEach { m ->
                Panel {
                    Row(Modifier.fillMaxWidth().clickable { onCatEdit(m) }, verticalAlignment = Alignment.CenterVertically) {
                        IconBox(m.icon, catColor(m).copy(alpha = 0.15f))
                        Spacer(Modifier.width(10.dp))
                        Text(m.name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                        Text("✏️")
                    }
                    s.cats.filter { it.parent == m.id }.forEach { c ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onCatEdit(c) }.padding(start = 48.dp, top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${c.icon} ${c.name}", Modifier.weight(1f))
                            Mu("সম্পাদনা")
                        }
                    }
                    TextButton(onClick = { onCatEdit(Cat("", "📦", "", false, m.ci, m.id)) }) { Text("+ সাব ক্যাটাগরি যোগ করুন") }
                }
            }
            Button(
                onClick = { onCatEdit(Cat("", "📦", "", false, s.cats.size)) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("+ নতুন মূল ক্যাটাগরি") }
        }
        "backup" -> {
            Panel {
                Text("📁 ফাইল ব্যাকআপ (গুগল ড্রাইভ / ফোন)", fontWeight = FontWeight.Bold)
                Mu("সংরক্ষণের সময় ফাইল-পিকারে \"Drive\" বেছে নিলে ব্যাকআপ সরাসরি আপনার গুগল ড্রাইভে জমা হবে।")
                Spacer(Modifier.height(10.dp))
                Button(onClick = onExportJson, modifier = Modifier.fillMaxWidth()) { Text("ব্যাকআপ ফাইল সংরক্ষণ (JSON)") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onConfirm("বর্তমান সব ডেটা ব্যাকআপ ফাইলের ডেটা দিয়ে প্রতিস্থাপিত হবে। এগিয়ে যাবেন?", onImport) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ফাইল থেকে রিস্টোর") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth()) { Text("CSV এক্সপোর্ট (এক্সেলের জন্য)") }
            }
            Panel {
                Text("📊 গুগল শিট ও ড্রাইভে অটো ব্যাকআপ", fontWeight = FontWeight.Bold)
                Mu("প্রতিটি পরিবর্তনের পর ডেটা আপনার গুগল শিটে (খরচ, দেনা-পাওনা) এবং ড্রাইভে (expense-tracker-backup.json) জমা হয়। সেটআপ: গুগল শিট → Extensions → Apps Script → প্রজেক্টের apps-script/Code.gs পেস্ট → KEY বদলান → Deploy → Web app (Execute as: Me, Access: Anyone) → URL এখানে দিন।")
                OutlinedTextField(
                    value = cfg.url, onValueChange = { store.saveCfg(cfg.copy(url = it.trim())) },
                    label = { Text("Apps Script Web App URL") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = cfg.key, onValueChange = { store.saveCfg(cfg.copy(key = it.trim())) },
                    label = { Text("সিক্রেট কী") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("পরিবর্তনের পর অটো ব্যাকআপ", Modifier.weight(1f))
                    Switch(checked = cfg.auto, onCheckedChange = { store.saveCfg(cfg.copy(auto = it)) })
                }
                Mu("সর্বশেষ ব্যাকআপ: ${cfg.last.ifBlank { "—" }}")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { store.sync() }, modifier = Modifier.weight(1f)) { Text("এখনই ব্যাকআপ") }
                    OutlinedButton(
                        onClick = { onConfirm("বর্তমান ডেটা গুগল শিট/ড্রাইভের ডেটা দিয়ে প্রতিস্থাপিত হবে। এগিয়ে যাবেন?") { store.restore() } },
                        modifier = Modifier.weight(1f)
                    ) { Text("রিস্টোর") }
                }
            }
        }
        else -> {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBox("👤", cBlue.copy(alpha = 0.15f))
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = s.name, onValueChange = { v -> store.update { st -> st.copy(name = v) } },
                        label = { Text("আপনার নাম") }, singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
            }
            Panel {
                SettingRow("🎯", "মাসিক বাজেট (${bnMonthShort(mon)})", money(s.budgetFor(mon))) { onBudget() }
                SettingRow("🌓", "থিম পরিবর্তন", if (s.dark) "ডার্ক" else "আলোকিত") {
                    store.update { st -> st.copy(dark = !st.dark) }
                }
                SettingRow("🧩", "ক্যাটাগরি ম্যানেজমেন্ট") { onSub("cats") }
                SettingRow("☁️", "ডেটা ব্যাকআপ ও রিস্টোর") { onSub("backup") }
                SettingRow("ℹ️", "অ্যাপ সম্পর্কে") { dlg = "about" }
                SettingRow("💬", "সহায়তা ও মতামত") { dlg = "help" }
            }
        }
    }

    if (dlg == "budget") AlertDialog(
        onDismissRequest = { dlg = "" },
        title = { Text("মাসিক বাজেট (৳)") },
        text = {
            OutlinedTextField(
                value = budget, onValueChange = { budget = it }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                budget.toDoubleOrNull()?.let { b -> store.update { st -> st.copy(budget = b) } }
                dlg = ""
            }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = { dlg = "" }) { Text("বাতিল") } }
    )
    if (dlg == "about" || dlg == "help") AlertDialog(
        onDismissRequest = { dlg = "" },
        title = { Text(if (dlg == "about") "খরচের হিসাব" else "সহায়তা") },
        text = {
            Text(
                if (dlg == "about") "স্মার্ট খরচ, স্মার্ট জীবন।\nসংস্করণ ১.০.০\nআপনার সব ডেটা আপনার ফোনেই থাকে।"
                else "• ডেটা হারানো এড়াতে নিয়মিত ব্যাকআপ নিন (সেটিংস → ডেটা ব্যাকআপ ও রিস্টোর)।\n• খরচ বা দেনা-পাওনা সম্পাদনা করতে তালিকায় ট্যাপ করুন।\n• নতুন খরচ যোগ করতে হোমের সবুজ + বাটন চাপুন।"
            )
        },
        confirmButton = { TextButton(onClick = { dlg = "" }) { Text("ঠিক আছে") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(store: Store, onExportJson: () -> Unit, onExportCsv: () -> Unit, onImport: () -> Unit) {
    val s = store.s
    MaterialTheme(colorScheme = if (s.dark) DarkC else LightC) {
        var tab by rememberSaveable { mutableStateOf("home") }
        var sub by rememberSaveable { mutableStateOf("") }
        var mon by rememberSaveable { mutableStateOf(today().take(7)) }
        var yr by rememberSaveable { mutableStateOf(LocalDate.now().year) }
        var sel by rememberSaveable { mutableStateOf(today()) }
        var dt by rememberSaveable { mutableStateOf("given") }
        var expEdit by remember { mutableStateOf<Expense?>(null) }
        var debtEdit by remember { mutableStateOf<Debt?>(null) }
        var catEdit by remember { mutableStateOf<Cat?>(null) }
        var bankEdit by remember { mutableStateOf<BankAcc?>(null) }
        var budgetDlg by remember { mutableStateOf(false) }
        var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

        BackHandler(enabled = sub.isNotEmpty()) { sub = "" }

        fun shift(d: Int) { mon = YearMonth.parse(mon).plusMonths(d.toLong()).toString() }
        fun newExp(date: String) { expEdit = Expense("", 0.0, s.cats.first().id, date, "") }

        val title = when (tab) {
            "cal" -> "ক্যালেন্ডার"
            "rep" -> "রিপোর্ট"
            "debt" -> "দেনা-পাওনা"
            "bank" -> "ব্যাংক অ্যাকাউন্ট"
            else -> when (sub) { "cats" -> "ক্যাটাগরি ম্যানেজমেন্ট"; "backup" -> "ডেটা ব্যাকআপ ও রিস্টোর"; else -> "সেটিংস" }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (tab != "home") TopAppBar(
                    title = { Text(title, fontSize = 18.sp) },
                    navigationIcon = {
                        if (tab == "set" && sub.isNotEmpty())
                            TextButton(onClick = { sub = "" }) { Text("←", fontSize = 24.sp, color = Color.White) }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Green, titleContentColor = Color.White)
                )
            },
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    listOf("home" to "🏠 হোম", "cal" to "📅 ক্যালেন্ডার", "rep" to "📊 রিপোর্ট",
                        "debt" to "🤝 দেনা-পাওনা", "bank" to "🏦 ব্যাংক", "set" to "⚙️ সেটিংস").forEach { (k, label) ->
                        NavigationBarItem(
                            selected = tab == k, onClick = { tab = k; sub = "" },
                            icon = { Text(label.substringBefore(' '), fontSize = 20.sp) },
                            label = { Text(label.substringAfter(' '), fontSize = 10.sp, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                }
            },
            floatingActionButton = {
                if (tab == "home") FloatingActionButton(
                    onClick = { newExp(today()) }, shape = CircleShape,
                    containerColor = Green, contentColor = Color.White
                ) { Text("+", fontSize = 28.sp) }
            }
        ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
                if (tab == "home") Image(
                    painterResource(R.drawable.banner), contentDescription = "খরচের হিসাব",
                    modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth
                )
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (tab) {
                        "home" -> HomeScreen(s, mon, { shift(it) }, { expEdit = it }, { tab = "debt" }, { tab = "rep" }, { budgetDlg = true }, { tab = "bank" })
                        "cal" -> CalendarScreen(s, mon, sel, { shift(it) }, { sel = it }, { expEdit = it }, { newExp(sel) })
                        "rep" -> ReportScreen(s, mon, yr, { shift(it) }, { yr += it }) { mon = it; tab = "home" }
                        "debt" -> DebtScreen(s, dt, { dt = it }, { debtEdit = it })
                        "bank" -> BankScreen(s) { bankEdit = it }
                        else -> SettingsScreen(store, sub, { sub = it }, { t, a -> confirm = t to a },
                            onExportJson, onExportCsv, onImport, { catEdit = it }, mon, { budgetDlg = true })
                    }
                    Spacer(Modifier.height(72.dp))
                }
            }
        }

        expEdit?.let { x ->
            ExpenseDialog(
                init = x, cats = s.cats,
                onSave = { o ->
                    store.update { st ->
                        st.copy(exp = if (st.exp.any { it.id == o.id }) st.exp.map { if (it.id == o.id) o else it }
                            else st.exp + o)
                    }
                    sel = o.date
                    expEdit = null
                },
                onDelete = {
                    confirm = "মুছে ফেলবেন?" to {
                        store.update { st -> st.copy(exp = st.exp.filter { it.id != x.id }) }
                        expEdit = null
                    }
                },
                onDismiss = { expEdit = null }
            )
        }
        debtEdit?.let { x ->
            DebtDialog(
                init = x,
                onSave = { o ->
                    store.update { st ->
                        st.copy(debts = if (st.debts.any { it.id == o.id }) st.debts.map { if (it.id == o.id) o else it }
                            else st.debts + o)
                    }
                    debtEdit = null
                },
                onTogglePaid = {
                    store.update { st -> st.copy(debts = st.debts.map { if (it.id == x.id) it.copy(paid = !it.paid) else it }) }
                    debtEdit = null
                },
                onDelete = {
                    confirm = "মুছে ফেলবেন?" to {
                        store.update { st -> st.copy(debts = st.debts.filter { it.id != x.id }) }
                        debtEdit = null
                    }
                },
                onDismiss = { debtEdit = null }
            )
        }
        catEdit?.let { x ->
            CatDialog(
                init = x,
                onSave = { o ->
                    store.update { st ->
                        if (o.id.isEmpty()) st.copy(cats = st.cats + o.copy(id = uid()))
                        else st.copy(cats = st.cats.map { if (it.id == o.id) o else it })
                    }
                    catEdit = null
                },
                onDelete = {
                    confirm = "ক্যাটাগরি মুছবেন? পুরনো খরচ \"অন্যান্য\" দেখাবে।" to {
                        store.update { st -> st.copy(cats = st.cats.filter { it.id != x.id && it.parent != x.id }) }
                        catEdit = null
                    }
                },
                onDismiss = { catEdit = null }
            )
        }
        if (budgetDlg) BudgetDialog(
            mon = mon, cur = s.budgetFor(mon),
            onSave = { b -> store.update { st -> st.copy(budgets = st.budgets + (mon to b)) }; budgetDlg = false },
            onDismiss = { budgetDlg = false }
        )
        bankEdit?.let { x ->
            BankDialog(
                init = x,
                onSave = { o ->
                    store.update { st ->
                        st.copy(banks = if (st.banks.any { it.id == o.id }) st.banks.map { if (it.id == o.id) o else it }
                            else st.banks + o)
                    }
                    bankEdit = null
                },
                onDelete = {
                    confirm = "এই ব্যাংক অ্যাকাউন্ট মুছে ফেলবেন?" to {
                        store.update { st -> st.copy(banks = st.banks.filter { it.id != x.id }) }
                        bankEdit = null
                    }
                },
                onDismiss = { bankEdit = null }
            )
        }
        confirm?.let { (t, a) ->
            ConfirmDialog(t, onYes = { confirm = null; a() }, onDismiss = { confirm = null })
        }
    }
}

@Composable
fun BankScreen(s: AppState, onEdit: (BankAcc) -> Unit) {
    val tot = s.banks.sumOf { it.bal }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF0D47A1), Color(0xFF1E88E5)))).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🏦", fontSize = 40.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("ব্যাংকে মোট জমা", color = Color.White.copy(alpha = 0.9f))
                Text(money(tot), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("মাসিক বাজেট থেকে আলাদা হিসাব", fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f))
            }
        }
    }
    Panel {
        Text("আমার ব্যাংক অ্যাকাউন্ট", fontWeight = FontWeight.Bold)
        if (s.banks.isEmpty()) Mu("এখনো কোনো অ্যাকাউন্ট যোগ করা হয়নি", Modifier.padding(vertical = 10.dp))
        s.banks.forEach { b ->
            Row(
                Modifier.fillMaxWidth().clickable { onEdit(b) }.padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBox("🏦", cBlue.copy(alpha = 0.15f))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.name, fontWeight = FontWeight.SemiBold)
                    if (b.note.isNotBlank()) Mu(b.note)
                }
                Text(money(b.bal), fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = { onEdit(BankAcc("", "", 0.0, "")) }, modifier = Modifier.fillMaxWidth()) {
            Text("+ ব্যাংক অ্যাকাউন্ট যোগ করুন")
        }
    }
}
