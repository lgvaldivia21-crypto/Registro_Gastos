package com.luisgvaldivia.controldegastos

import android.os.Bundle
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import java.io.ByteArrayOutputStream

private val Navy = Color(0xFF101827)
private val Blue = Color(0xFF3978F6)
private val Bg = Color(0xFFF4F6FB)
private val categories = listOf("Mercado", "Pasaje", "Educación", "Servicio", "Otros")
private val categoryColors = listOf(Color(0xFF3997E8), Color(0xFFFFB547), Color(0xFF9274E8), Color(0xFF35B98A), Color(0xFFE87991))

data class Expense(val id: Long, val description: String, val date: String, val category: String, val amount: Double)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
        setContent { ExpenseApp() }
    }
}

@Composable
fun ExpenseApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("expenses_local", 0) }
    var expenses by remember {
        mutableStateOf(loadExpenses(prefs.getString("data", "[]") ?: "[]"))
    }
    var tab by remember { mutableIntStateOf(0) }
    var showForm by remember { mutableStateOf(false) }

    fun persist(list: List<Expense>) {
        expenses = list
        prefs.edit().putString("data", saveExpenses(list)).apply()
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Blue, background = Bg)) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Inicio") })
                    NavigationBarItem(selected = tab == 1, onClick = { showForm = true }, icon = { Icon(Icons.Default.AddCircle, null) }, label = { Text("Registrar") })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.BarChart, null) }, label = { Text("Reportes") })
                    NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.ReceiptLong, null) }, label = { Text("Historial") })
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Header()
                when (tab) {
                    0 -> Dashboard(expenses, onAdd = { showForm = true })
                    2 -> Reports(expenses)
                    3 -> History(expenses, onDelete = { id -> persist(expenses.filterNot { it.id == id }) })
                    else -> Dashboard(expenses, onAdd = { showForm = true })
                }
            }
        }
        if (showForm) {
            AddExpenseDialog(onDismiss = { showForm = false }, onSave = {
                persist(listOf(it) + expenses)
                showForm = false
                tab = 3
            })
        }
    }
}

@Composable
fun Header() {
    Column(Modifier.fillMaxWidth().background(Navy).padding(horizontal = 20.dp, vertical = 18.dp)) {
        Text("CONTROL DE GASTOS", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Text("luisgvaldivia", color = Color(0xFFB8C7E4), fontSize = 12.sp)
    }
}

@Composable
fun Dashboard(expenses: List<Expense>, onAdd: () -> Unit) {
    val today = todayString()
    val month = today.take(7)
    val daily = expenses.filter { it.date == today }.sumOf { it.amount }
    val monthly = expenses.filter { it.date.startsWith(month) }.sumOf { it.amount }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Navy), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp)) {
                    Text("GASTO TOTAL DEL MES", color = Color(0xFFB8C7E4), fontSize = 12.sp)
                    Text(money(monthly), color = Color.White, fontSize = 31.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Metric("HOY", money(daily), Modifier.weight(1f))
                        Metric("REGISTROS", expenses.size.toString(), Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Gastos por categoría", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy)
                Text("Este mes", color = Blue, fontSize = 12.sp)
            }
        }
        item { CategoryBreakdown(expenses.filter { it.date.startsWith(month) }) }
        item {
            Button(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Registrar nuevo gasto")
            }
        }
        item { Text("Movimientos recientes", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Navy) }
        items(expenses.take(4)) { ExpenseRow(it) }
        if (expenses.isEmpty()) item { EmptyState() }
    }
}

@Composable
fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Color(0xFF26354D), RoundedCornerShape(12.dp)).padding(12.dp)) {
        Text(label, color = Color(0xFFB8C7E4), fontSize = 10.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
fun CategoryBreakdown(expenses: List<Expense>) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            categories.forEachIndexed { index, category ->
                val amount = expenses.filter { it.category == category }.sumOf { it.amount }
                val total = expenses.sumOf { it.amount }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(categoryColors[index]))
                    Spacer(Modifier.width(9.dp))
                    Text(category, modifier = Modifier.weight(1f), color = Navy, fontSize = 13.sp)
                    Text(money(amount), fontWeight = FontWeight.SemiBold, color = Navy, fontSize = 13.sp)
                }
                Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(Color(0xFFE9EDF5))) {
                    Box(Modifier.fillMaxWidth(if (total == 0.0) 0f else (amount / total).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(categoryColors[index]))
                }
            }
        }
    }
}

@Composable
fun AddExpenseDialog(onDismiss: () -> Unit, onSave: (Expense) -> Unit) {
    var description by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayString()) }
    var category by remember { mutableStateOf(categories[0]) }
    var amount by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar gasto", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(description, { description = it }, label = { Text("Descripción del producto") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("Fecha (AAAA-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedTextField(category, {}, readOnly = true, label = { Text("Detalle / categoría") }, trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) }, modifier = Modifier.fillMaxWidth().clickable { expanded = true })
                    Box(Modifier.matchParentSize().clickable { expanded = true })
                    DropdownMenu(expanded, { expanded = false }) {
                        categories.forEach { DropdownMenuItem(text = { Text(it) }, onClick = { category = it; expanded = false }) }
                    }
                }
                OutlinedTextField(amount, { amount = it }, label = { Text("Precio (S/)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (error) Text("Completa la descripción, fecha válida y un precio mayor que cero.", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val value = amount.replace(",", ".").toDoubleOrNull()
                val validDate = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }.parse(date) != null }.getOrDefault(false)
                if (description.isNotBlank() && validDate && value != null && value > 0) {
                    onSave(Expense(System.currentTimeMillis(), description.trim(), date, category, value))
                } else error = true
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun Reports(expenses: List<Expense>) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri: Uri? ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(createExcelWorkbook(expenses)) }
        }
    }
    val total = expenses.sumOf { it.amount }
    val month = todayString().take(7)
    val monthTotal = expenses.filter { it.date.startsWith(month) }.sumOf { it.amount }
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("Reportes", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Navy) }
        item { ReportCard("Total acumulado", money(total)) }
        item { ReportCard("Total del mes", money(monthTotal)) }
        item {
            Button(onClick = { launcher.launch("Gastos_luisgvaldivia.xlsx") }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(8.dp)); Text("Exportar gastos a Excel")
            }
        }
        item { Text("Comparativo de gastos por mes", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Navy) }
        item { MonthlyComparison(expenses) }
        item { Text("Distribución por categoría", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Navy) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Canvas(Modifier.fillMaxWidth().height(190.dp)) {
                        var start = -90f
                        val sum = expenses.sumOf { it.amount }
                        if (sum > 0) categories.forEachIndexed { index, cat ->
                            val amount = expenses.filter { it.category == cat }.sumOf { it.amount }
                            val sweep = (amount / sum * 360).toFloat()
                            drawArc(categoryColors[index], start, sweep, false, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 34.dp.toPx(), cap = StrokeCap.Butt))
                            start += sweep
                        }
                    }
                    categories.forEachIndexed { index, cat ->
                        val amount = expenses.filter { it.category == cat }.sumOf { it.amount }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            Box(Modifier.size(9.dp).background(categoryColors[index], CircleShape))
                            Spacer(Modifier.width(8.dp)); Text(cat, Modifier.weight(1f), color = Navy)
                            Text(money(amount), color = Navy, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item { Text("Los reportes se actualizan automáticamente con cada registro.", color = Color.Gray, fontSize = 12.sp) }
    }
}

@Composable
fun MonthlyComparison(expenses: List<Expense>) {
    val calendar = Calendar.getInstance()
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val months = (5 downTo 0).map { offset ->
        val c = calendar.clone() as Calendar
        c.add(Calendar.MONTH, -offset)
        SimpleDateFormat("yyyy-MM", Locale.US).format(c.time)
    }
    val totals = months.map { key -> expenses.filter { it.date.startsWith(key) }.sumOf { it.amount } }
    val max = (totals.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Últimos 6 meses", color = Color.Gray, fontSize = 12.sp)
            Canvas(Modifier.fillMaxWidth().height(170.dp)) {
                val slot = size.width / months.size
                val barWidth = slot * 0.48f
                totals.forEachIndexed { index, value ->
                    val h = (value / max * (size.height - 8.dp.toPx())).toFloat()
                    val left = index * slot + (slot - barWidth) / 2
                    drawRoundRect(Blue, androidx.compose.ui.geometry.Offset(left, size.height - h), androidx.compose.ui.geometry.Size(barWidth, h), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                months.forEach { key ->
                    val parts = key.split("-")
                    val label = if (parts.size == 2) parts[1] + "/" + parts[0].takeLast(2) else key
                    Text(label, color = Color.Gray, fontSize = 9.sp)
                }
            }
            months.zip(totals).forEach { (key, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(key, color = Navy, fontSize = 11.sp)
                    Text(money(value), color = Navy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun ReportCard(title: String, amount: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, color = Color.Gray, fontSize = 12.sp)
            Text(amount, color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun History(expenses: List<Expense>, onDelete: (Long) -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Todos") }
    val filtered = expenses.filter { it.description.contains(query, true) && (filter == "Todos" || it.category == filter) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("Historial de gastos", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.padding(top = 16.dp, bottom = 10.dp))
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Buscar descripción") }, leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
        var expanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { expanded = true }) { Text(filter); Icon(Icons.Default.ArrowDropDown, null) }
            DropdownMenu(expanded, { expanded = false }) {
                (listOf("Todos") + categories).forEach { DropdownMenuItem(text = { Text(it) }, onClick = { filter = it; expanded = false }) }
            }
        }
        if (filtered.isEmpty()) EmptyState()
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(filtered, key = { it.id }) { expense ->
                Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(expense.description, fontWeight = FontWeight.SemiBold, color = Navy)
                            Text("${expense.category} • ${expense.date}", color = Color.Gray, fontSize = 11.sp)
                        }
                        Text(money(expense.amount), fontWeight = FontWeight.Bold, color = Navy)
                        IconButton(onClick = { onDelete(expense.id) }) { Icon(Icons.Default.DeleteOutline, null, tint = Color(0xFFE06C75)) }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpenseRow(expense: Expense) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.ShoppingBag, null, tint = Blue)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(expense.description, color = Navy, fontWeight = FontWeight.SemiBold)
                Text("${expense.category} • ${expense.date}", color = Color.Gray, fontSize = 11.sp)
            }
            Text(money(expense.amount), color = Navy, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun EmptyState() {
    Column(Modifier.fillMaxWidth().padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.ReceiptLong, null, tint = Color.LightGray, modifier = Modifier.size(42.dp))
        Text("Todavía no hay gastos registrados", color = Color.Gray, fontSize = 13.sp)
    }
}

fun todayString() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
fun money(value: Double) = "S/ " + String.format(Locale.US, "%,.2f", value)

fun saveExpenses(list: List<Expense>): String {
    val array = JSONArray()
    list.forEach {
        array.put(JSONObject().put("id", it.id).put("description", it.description).put("date", it.date).put("category", it.category).put("amount", it.amount))
    }
    return array.toString()
}
fun loadExpenses(raw: String): List<Expense> = runCatching {
    val array = JSONArray(raw)
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        Expense(o.getLong("id"), o.getString("description"), o.getString("date"), o.getString("category"), o.getDouble("amount"))
    }
}.getOrDefault(emptyList())


// Crea un libro XLSX sin dependencias externas y funciona completamente sin Internet.
fun createExcelWorkbook(expenses: List<Expense>): ByteArray {
    val monthly = expenses.groupBy { it.date.take(7) }.toSortedMap()
    val detailRows = buildList {
        add(listOf("Fecha", "Descripción", "Categoría", "Importe (S/)"))
        expenses.sortedBy { it.date }.forEach { add(listOf(it.date, it.description, it.category, String.format(Locale.US, "%.2f", it.amount))) }
        add(listOf("", "", "TOTAL", String.format(Locale.US, "%.2f", expenses.sumOf { it.amount })))
    }
    val summaryRows = buildList {
        add(listOf("Mes", "Total de gastos (S/)", "Cantidad de movimientos"))
        monthly.forEach { (key, list) -> add(listOf(key, String.format(Locale.US, "%.2f", list.sumOf { it.amount }), list.size.toString())) }
    }
    fun cell(value: String, row: Int, col: Int): String {
        val ref = colName(col) + row
        val numeric = value.toDoubleOrNull()
        return if (numeric != null && (col > 0 || row == 1)) "<c r=\"$ref\"><v>$value</v></c>"
        else "<c r=\"$ref\" t=\"inlineStr\"><is><t>${xmlEscape(value)}</t></is></c>"
    }
    fun sheet(rows: List<List<String>>): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        rows.forEachIndexed { ri, row -> append("<row r=\"${ri + 1}\">"); row.forEachIndexed { ci, v -> append(cell(v, ri + 1, ci)) }; append("</row>") }
        append("</sheetData></worksheet>")
    }
    val files = linkedMapOf(
        "[Content_Types].xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/><Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>",
        "_rels/.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>",
        "xl/workbook.xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets><sheet name=\"Gastos\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"Resumen mensual\" sheetId=\"2\" r:id=\"rId2\"/></sheets></workbook>",
        "xl/_rels/workbook.xml.rels" to "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/><Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/></Relationships>",
        "xl/worksheets/sheet1.xml" to sheet(detailRows),
        "xl/worksheets/sheet2.xml" to sheet(summaryRows)
    )
    val output = ByteArrayOutputStream()
    ZipOutputStream(output).use { zip -> files.forEach { (name, content) -> zip.putNextEntry(ZipEntry(name)); zip.write(content.toByteArray(Charsets.UTF_8)); zip.closeEntry() } }
    return output.toByteArray()
}

fun colName(index: Int): String = when (index) { 0 -> "A"; 1 -> "B"; 2 -> "C"; else -> "D" }
fun xmlEscape(value: String) = value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
