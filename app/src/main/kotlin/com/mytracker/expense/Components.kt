package com.mytracker.expense

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast
import java.time.LocalDate

@Composable
fun Mu(t: String, modifier: Modifier = Modifier) =
    Text(t, modifier = modifier, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) { Column(Modifier.padding(14.dp), content = content) }
}

@Composable
fun IconBox(t: String, bg: Color = MaterialTheme.colorScheme.surfaceVariant) = Box(
    Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(bg),
    contentAlignment = Alignment.Center
) { Text(t, fontSize = 19.sp) }

@Composable
fun Chip(t: String, red: Boolean = false) {
    val c = if (red) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Text(
        t, color = c, fontSize = 12.sp,
        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(c.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
fun Bar(f: Float, color: Color = MaterialTheme.colorScheme.primary) = LinearProgressIndicator(
    progress = { f.coerceIn(0f, 1f) },
    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(9.dp)),
    color = color,
    trackColor = MaterialTheme.colorScheme.outlineVariant
)

@Composable
fun ExpRow(e: Expense, cats: List<Cat>, onClick: () -> Unit) {
    val c = catOf(cats, e.cat)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBox(c.icon, catColor(c).copy(alpha = 0.15f))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontWeight = FontWeight.SemiBold)
            val r = rootOf(cats, e.cat)
            Mu((if (r.id.isNotEmpty() && r.id != c.id) r.name + " · " else "") + e.note.ifBlank { bnDate(e.date) })
        }
        Text(money(e.amt), fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun CatBreakdown(rows: List<Pair<String, Double>>, cats: List<Cat>, tot: Double) {
    rows.forEach { (k, v) ->
        val c = catOf(cats, k)
        Column(Modifier.padding(top = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${c.icon} ${c.name}", modifier = Modifier.weight(1f))
                Text(money(v), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
            Bar(if (tot > 0) (v / tot).toFloat() else 0f, catColor(c))
        }
    }
}

@Composable
fun DateField(label: String, value: String, clearable: Boolean = false, onChange: (String) -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.padding(top = 8.dp)) {
        Mu(label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    val d = try { LocalDate.parse(value) } catch (e: Exception) { LocalDate.now() }
                    DatePickerDialog(
                        ctx,
                        { _, y, m, dd -> onChange(LocalDate.of(y, m + 1, dd).toString()) },
                        d.year, d.monthValue - 1, d.dayOfMonth
                    ).show()
                },
                modifier = Modifier.weight(1f)
            ) { Text(if (value.isBlank()) "তারিখ নির্বাচন করুন" else bnDate(value)) }
            if (clearable && value.isNotBlank()) TextButton(onClick = { onChange("") }) { Text("✕") }
        }
    }
}

@Composable
fun CatPicker(cats: List<Cat>, selected: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val c = catOf(cats, selected)
    Column(Modifier.padding(top = 8.dp)) {
        Mu("ক্যাটাগরি")
        Box {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                Text("${c.icon} ${c.name}")
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                cats.forEach { k ->
                    DropdownMenuItem(
                        text = { Text("${k.icon} ${k.name}") },
                        onClick = { onPick(k.id); open = false }
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseDialog(
    init: Expense, cats: List<Cat>,
    onSave: (Expense) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val isNew = init.id.isEmpty()
    var amt by remember { mutableStateOf(if (init.amt > 0) num(init.amt) else "") }
    var main by remember { mutableStateOf(rootOf(cats, init.cat).id.ifEmpty { cats.first().id }) }
    var sub by remember { mutableStateOf(if (init.cat != main && cats.any { it.id == init.cat }) init.cat else "") }
    var date by remember { mutableStateOf(init.date) }
    var note by remember { mutableStateOf(init.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "নতুন খরচ" else "খরচ সম্পাদনা") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = amt, onValueChange = { amt = it }, label = { Text("পরিমাণ (৳)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                DropPick("কার জন্য খরচ (মূল ক্যাটাগরি)", cats.filter { it.parent.isEmpty() }, main) { main = it; sub = "" }
                val subs = cats.filter { it.parent == main }
                if (subs.isNotEmpty()) DropPick("কী খরচ (সাব ক্যাটাগরি)", subs, sub, "— সাধারণ —") { sub = it }
                DateField("তারিখ", date) { date = it }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it }, label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                if (!isNew) TextButton(onClick = onDelete) {
                    Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amt.toDoubleOrNull()
                if (a == null || a <= 0) Toast.makeText(ctx, "সঠিক পরিমাণ লিখুন", Toast.LENGTH_SHORT).show()
                else onSave(Expense(init.id.ifEmpty { uid() }, a, sub.ifEmpty { main }, date.ifBlank { today() }, note.trim()))
            }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun DebtDialog(
    init: Debt, onSave: (Debt) -> Unit, onTogglePaid: () -> Unit,
    onDelete: () -> Unit, onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val isNew = init.id.isEmpty()
    var name by remember { mutableStateOf(init.name) }
    var amt by remember { mutableStateOf(if (init.amt > 0) num(init.amt) else "") }
    var date by remember { mutableStateOf(init.date) }
    var due by remember { mutableStateOf(init.due) }
    var note by remember { mutableStateOf(init.note) }
    val given = init.type == "given"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (!isNew) "সম্পাদনা" else if (given) "ধার দেওয়া" else "ধার নেওয়া") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it }, label = { Text("ব্যক্তির নাম") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amt, onValueChange = { amt = it }, label = { Text("টাকার পরিমাণ") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                DateField(if (given) "দেওয়ার তারিখ" else "নেওয়ার তারিখ", date) { date = it }
                DateField(if (given) "সে কবে ফেরত দেবে (তারিখ)" else "আমি কবে ফেরত দেব (তারিখ)", due, clearable = true) { due = it }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = note, onValueChange = { note = it }, label = { Text("নোট") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                if (!isNew) {
                    TextButton(onClick = onTogglePaid) { Text(if (init.paid) "অপরিশোধিত করুন" else "পরিশোধ হয়েছে") }
                    TextButton(onClick = onDelete) { Text("মুছে ফেলুন", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amt.toDoubleOrNull()
                if (name.isBlank() || a == null || a <= 0)
                    Toast.makeText(ctx, "নাম ও পরিমাণ লিখুন", Toast.LENGTH_SHORT).show()
                else onSave(init.copy(id = init.id.ifEmpty { uid() }, name = name.trim(), amt = a,
                    date = date.ifBlank { today() }, due = due, note = note.trim()))
            }) { Text("সংরক্ষণ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } }
    )
}

@Composable
fun ConfirmDialog(text: String, onYes: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onYes) { Text("হ্যাঁ") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("না") } }
)
