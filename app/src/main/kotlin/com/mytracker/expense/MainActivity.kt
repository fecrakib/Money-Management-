package com.mytracker.expense

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private lateinit var store: Store

    private val saveJson = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { write(it, store.s.toJson().toString()) } }

    private val saveCsv = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let { write(it, csv(store.s)) } }

    private val openJson = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = contentResolver.openInputStream(uri)!!.bufferedReader().use { r -> r.readText() }
                store.replace(parseState(JSONObject(text)))
                toast("রিস্টোর সম্পন্ন ✓")
            } catch (e: Exception) {
                toast("ফাইলটি পড়া যায়নি")
            }
        }
    }

    private fun toast(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    private fun write(uri: Uri, text: String) {
        try {
            contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { w -> w.write(text) }
            toast("ফাইল সংরক্ষিত ✓")
        } catch (e: Exception) {
            toast("সংরক্ষণ ব্যর্থ")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(applicationContext)
        setContent {
            App(
                store = store,
                onExportJson = { saveJson.launch("expense-backup.json") },
                onExportCsv = { saveCsv.launch("expenses.csv") },
                onImport = { openJson.launch(arrayOf("application/json", "*/*")) }
            )
        }
    }
}
