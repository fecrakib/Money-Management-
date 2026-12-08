package com.mytracker.expense

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Tile(emoji: String, label: String, value: String, color: Color, modifier: Modifier, valueColor: Color = Color.Unspecified) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = 0.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 26.sp)
        Spacer(Modifier.width(8.dp))
        Column {
            Mu(label)
            Text(value, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = valueColor)
        }
    }
}

@Composable
fun MonthBar(title: String, onShift: (Int) -> Unit) = Row(
    Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically
) {
    TextButton(onClick = { onShift(-1) }) { Text("‹", fontSize = 28.sp) }
    Text(title, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    TextButton(onClick = { onShift(1) }) { Text("›", fontSize = 28.sp) }
}

@Composable
fun Pills(opts: List<String>, sel: Int, onSel: (Int) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant).padding(3.dp)
) {
    opts.forEachIndexed { i, t ->
        val on = i == sel
        Box(
            Modifier.weight(1f).clip(RoundedCornerShape(21.dp))
                .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                .clickable { onSel(i) }.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(t, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun Donut(parts: List<Pair<Color, Double>>, total: Double, dia: Dp = 150.dp) {
    Box(Modifier.size(dia), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = 24.dp.toPx()
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(size.width - sw, size.height - sw)
            var a = -90f
            parts.forEach { (c, v) ->
                val sweep = if (total > 0) (v / total * 360).toFloat() else 0f
                drawArc(c, a, sweep, false, topLeft = tl, size = sz, style = Stroke(sw))
                a += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(money(total), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Mu("মোট খরচ")
        }
    }
}

@Composable
fun Tip(lines: List<String>) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Amber.copy(alpha = 0.15f)).padding(12.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Text("💡", fontSize = 26.sp)
    Spacer(Modifier.width(10.dp))
    Column {
        Text("স্মার্ট পরামর্শ", fontWeight = FontWeight.Bold)
        lines.forEach { Text(it, fontSize = 13.sp) }
    }
}

@Composable
fun SettingRow(emoji: String, title: String, trailing: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, fontSize = 22.sp)
        Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f))
        if (trailing != null) { Chip(trailing); Spacer(Modifier.width(8.dp)) }
        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun CatTile(c: Cat, modifier: Modifier, onClick: (() -> Unit)?) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(catColor(c).copy(alpha = 0.15f))
            .let { if (onClick != null) it.clickable { onClick() } else it }.padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(c.icon, fontSize = 30.sp)
        Text(c.name, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun CatDialog(init: Cat, onSave: (Cat) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val isNew = init.id.isEmpty()
    var emoji by remember { mutableStateOf(init.icon) }
    var name by remember { mutableStateOf(init.name) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew && init.parent.isNotEmpty()) "নতুন সাব ক্যাটাগরি" else if (isNew) "নতুন মূল ক্যাটাগরি" else "ক্যাটাগরি সম্পাদনা") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = emoji, onValueChange = { emoji = it }, label = { Text("আইকন (ইমোজি)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!isNew && !init.def) TextButton(onClick = onDelete) {
                    Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) Toast.makeText(ctx, "নাম লিখুন", Toast.LENGTH_SHORT).show()
                else onSave(init.copy(icon = emoji.ifBlank { "📦" }, name = name.trim()))
            }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun DropPick(label: String, opts: List<Cat>, selected: String, empty: String? = null, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val c = opts.find { it.id == selected }
    Column(Modifier.padding(top = 8.dp)) {
        Mu(label)
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (c != null) "${c.icon} ${c.name}" else (empty ?: "নির্বাচন করুন"))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                if (empty != null) DropdownMenuItem(text = { Text(empty) }, onClick = { onPick(""); open = false })
                opts.forEach { k ->
                    DropdownMenuItem(text = { Text("${k.icon} ${k.name}") }, onClick = { onPick(k.id); open = false })
                }
            }
        }
    }
}

/** মূল ক্যাটাগরি (কার জন্য) অনুযায়ী মোট খরচ, তার নিচে সাব ক্যাটাগরির হিসাব। */
@Composable
fun RootDetail(s: AppState, list: List<Expense>) {
    val tot = list.sumOf { it.amt }
    var detail by remember { mutableStateOf<Pair<String, List<Expense>>?>(null) }
    val roots = list.groupBy { rootOf(s.cats, it.cat).id }.toList().sortedByDescending { g -> g.second.sumOf { x -> x.amt } }
    roots.forEach { (rid, items) ->
        val rc = catOf(s.cats, rid)
        val rt = items.sumOf { it.amt }
        Column(Modifier.padding(top = 14.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { detail = "${rc.icon} ${rc.name}" to items },
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBox(rc.icon, catColor(rc).copy(alpha = 0.15f))
                Spacer(Modifier.width(10.dp))
                Text(rc.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(money(rt), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Bar(if (tot > 0) (rt / tot).toFloat() else 0f, catColor(rc))
            items.groupBy { it.cat }.map { Triple(it.key, it.value.sumOf { x -> x.amt }, it.value) }
                .sortedByDescending { it.second }.forEach { (k, v, sub) ->
                    val c = catOf(s.cats, k)
                    val label = if (k == rid) "সাধারণ" else "${c.icon} ${c.name}"
                    Row(
                        Modifier.fillMaxWidth().clickable { detail = label to sub }
                            .padding(start = 48.dp, top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, Modifier.weight(1f), fontSize = 13.sp)
                        Text(money(v), fontSize = 13.sp)
                        Text("  ›", fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
        }
    }
    detail?.let { (title, items) ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(title) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Mu("${bnNum(items.size)}টি খরচ · মোট ${money(items.sumOf { it.amt })}")
                    items.sortedByDescending { it.date }.forEach { e ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(bnDate(e.date), fontWeight = FontWeight.SemiBold)
                                if (e.note.isNotBlank()) Mu(e.note)
                            }
                            Text(money(e.amt), fontWeight = FontWeight.Bold)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { detail = null }) { Text("বন্ধ করুন") } }
        )
    }
}

@Composable
fun BudgetDialog(mon: String, cur: Double, onSave: (Double) -> Unit, onDismiss: () -> Unit) {
    var v by remember { mutableStateOf(num(cur)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${bnMonth(mon)}-এর বাজেট (৳)") },
        text = {
            Column {
                OutlinedTextField(
                    value = v, onValueChange = { v = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(8.dp))
                Mu("এই মাসের খরচ এই বাজেট থেকে বাদ যাবে। পরের মাসগুলোতেও এটাই থাকবে; বদলাতে চাইলে সেই মাসে গিয়ে নতুন বাজেট দিন। ব্যাংকের টাকা এর সাথে যুক্ত নয়।")
            }
        },
        confirmButton = {
            TextButton(onClick = { v.toDoubleOrNull()?.takeIf { it >= 0 }?.let { b -> onSave(b) } }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun BankDialog(init: BankAcc, onSave: (BankAcc) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val isNew = init.id.isEmpty()
    var name by remember { mutableStateOf(init.name) }
    var bal by remember { mutableStateOf(if (isNew) "" else num(init.bal)) }
    var note by remember { mutableStateOf(init.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "নতুন ব্যাংক অ্যাকাউন্ট" else "ব্যাংক অ্যাকাউন্ট সম্পাদনা") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ব্যাংকের নাম") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bal, onValueChange = { bal = it }, label = { Text("বর্তমান জমা (৳)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("নোট (সঞ্চয়, চলতি, FDR...)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!isNew) TextButton(onClick = onDelete) { Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val b = bal.toDoubleOrNull()
                if (name.isBlank() || b == null) Toast.makeText(ctx, "ব্যাংকের নাম ও টাকার পরিমাণ লিখুন", Toast.LENGTH_SHORT).show()
                else onSave(BankAcc(init.id.ifEmpty { uid() }, name.trim(), b, note.trim()))
            }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}
