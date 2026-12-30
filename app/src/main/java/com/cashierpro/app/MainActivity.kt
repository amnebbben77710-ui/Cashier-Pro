package com.cashierpro.app

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

private val Navy = Color(0xFF101B2D)
private val Panel = Color(0xFF1B2A40)
private val Emerald = Color(0xFF16A085)
private val Gold = Color(0xFFE2B65D)
private val Ink = Color(0xFFF4F7FB)
private val Muted = Color(0xFF9EADBF)

data class Product(val name: String, val price: Double, val cost: Double, val stock: Int)
data class Sale(val title: String, val total: Double, val paid: Double, val time: String)
data class Customer(val name: String, val phone: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CashierProApp() }
    }
}

@Composable
fun CashierProApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cashier_pro_data", Context.MODE_PRIVATE) }
    val products = remember { mutableStateListOf<Product>().apply {
        val arr = runCatching { JSONArray(prefs.getString("products", "[]")) }.getOrDefault(JSONArray())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(Product(o.optString("name"), o.optDouble("price"), o.optDouble("cost"), o.optInt("stock")))
        }
    } }
    val sales = remember { mutableStateListOf<Sale>().apply {
        val arr = runCatching { JSONArray(prefs.getString("sales", "[]")) }.getOrDefault(JSONArray())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(Sale(o.optString("title"), o.optDouble("total"), o.optDouble("paid"), o.optString("time")))
        }
    } }
    val customers = remember { mutableStateListOf<Customer>().apply {
        val arr = runCatching { JSONArray(prefs.getString("customers", "[]")) }.getOrDefault(JSONArray())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(Customer(o.optString("name"), o.optString("phone")))
        }
    } }
    var activated by remember { mutableStateOf(prefs.getBoolean("activation_completed", false)) }
    var tab by remember { mutableStateOf("الرئيسية") }
    var shop by remember { mutableStateOf(prefs.getString("shop", "كاشير برو") ?: "كاشير برو") }
    var currency by remember { mutableStateOf(prefs.getString("currency", "ل.س") ?: "ل.س") }

    fun saveProducts() {
        val arr = JSONArray()
        products.forEach { p -> arr.put(JSONObject().put("name", p.name).put("price", p.price).put("cost", p.cost).put("stock", p.stock)) }
        prefs.edit().putString("products", arr.toString()).apply()
    }
    fun saveSales() {
        val arr = JSONArray()
        sales.forEach { s -> arr.put(JSONObject().put("title", s.title).put("total", s.total).put("paid", s.paid).put("time", s.time)) }
        prefs.edit().putString("sales", arr.toString()).apply()
    }

    fun saveCustomers() {
        val arr = JSONArray()
        customers.forEach { c -> arr.put(JSONObject().put("name", c.name).put("phone", c.phone)) }
        prefs.edit().putString("customers", arr.toString()).apply()
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Emerald, secondary = Gold, background = Navy, surface = Panel)) {
        if (!activated) {
            ActivationScreen { enteredCode ->
                prefs.edit().putString("activation_code", enteredCode.trim()).putBoolean("activation_completed", true).apply()
                activated = true
            }
        } else Scaffold(
            containerColor = Navy,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Ink) {
                    listOf("الرئيسية", "المبيعات", "المنتجات", "العملاء", "الديون", "التقارير", "الإعدادات").forEach { item ->
                        NavigationBarItem(
                            selected = tab == item,
                            onClick = { tab = item },
                            icon = { Text(when (item) { "الرئيسية" -> "⌂"; "المبيعات" -> "＋"; "المنتجات" -> "▦"; "العملاء" -> "♙"; "الديون" -> "＄"; "الإعدادات" -> "⚙"; else -> "▤" }, fontSize = 19.sp) },
                            label = { Text(item, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Gold, selectedTextColor = Gold, indicatorColor = Emerald.copy(alpha = .22f), unselectedIconColor = Muted, unselectedTextColor = Muted)
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(shop, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("نظام إدارة المبيعات والمخزون", color = Muted, fontSize = 12.sp)
                    }
                    Box(Modifier.background(Emerald.copy(alpha = .18f), RoundedCornerShape(12.dp)).padding(12.dp)) {
                        Text("CP", color = Gold, fontWeight = FontWeight.ExtraBold)
                    }
                }
                when (tab) {
                    "الرئيسية" -> Dashboard(products, sales, currency)
                    "المبيعات" -> SalesScreen(products, sales, currency, ::saveProducts, ::saveSales)
                    "المنتجات" -> ProductsScreen(products, currency, ::saveProducts)
                    "العملاء" -> CustomersScreen(customers, ::saveCustomers)
                    "الديون" -> DebtsScreen(sales, currency, ::saveSales)
                    "التقارير" -> ReportsScreen(sales, currency)
                    "الإعدادات" -> SettingsScreen(shop, currency) { newShop, newCurrency ->
                        shop = newShop
                        currency = newCurrency
                        prefs.edit().putString("shop", newShop).putString("currency", newCurrency).apply()
                    }
                    else -> Dashboard(products, sales, currency)
                }
            }
        }
    }
}

@Composable
private fun Dashboard(products: List<Product>, sales: List<Sale>, currency: String) {
    val total = sales.sumOf { it.total }
    val paid = sales.sumOf { it.paid }
    Text("ملخص النشاط", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("إجمالي المبيعات", money(total, currency), Modifier.weight(1f))
        StatCard("المبالغ المستلمة", money(paid, currency), Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("الديون المتبقية", money((total - paid).coerceAtLeast(0.0), currency), Modifier.weight(1f))
        StatCard("عدد المنتجات", products.size.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(18.dp))
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text("الدعم والمساعدة", color = Gold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(5.dp))
            Text("الهاتف: 05378306760", color = Ink, fontSize = 13.sp)
            Text("البريد الاحتياطي: amnebbben77710@gmail.com", color = Muted, fontSize = 12.sp)
        }
    }
    Spacer(Modifier.height(18.dp))
    Text("آخر الفواتير", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    if (sales.isEmpty()) EmptyState("لا توجد فواتير بعد", "ابدأ بإضافة عملية بيع من قسم المبيعات")
    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(sales.takeLast(8).reversed()) { sale ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(sale.title, color = Ink, fontWeight = FontWeight.SemiBold); Text(sale.time, color = Muted, fontSize = 11.sp) }
                    Column(horizontalAlignment = Alignment.End) { Text(money(sale.total, currency), color = Gold, fontWeight = FontWeight.Bold); Text("مدفوع: " + money(sale.paid, currency), color = Muted, fontSize = 11.sp) }
                }
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = Muted, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(value, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SalesScreen(products: MutableList<Product>, sales: MutableList<Sale>, currency: String, saveProducts: () -> Unit, saveSales: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("") }
    Text("إنشاء فاتورة بيع", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Field("اسم المنتج أو وصف البيع", title) { title = it }
    Field("إجمالي الفاتورة", amount) { amount = it }
    Field("المبلغ المدفوع", paid) { paid = it }
    Button(
        onClick = {
            val total = amount.toDoubleOrNull()
            val p = paid.toDoubleOrNull() ?: 0.0
            if (title.isNotBlank() && total != null && total > 0 && p >= 0) {
                val now = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(java.util.Date())
                sales.add(Sale(title.trim(), total, p.coerceAtMost(total), now))
                saveSales()
                title = ""; amount = ""; paid = ""
            }
        },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
        shape = RoundedCornerShape(12.dp)
    ) { Text("حفظ الفاتورة", color = Color.White, fontWeight = FontWeight.Bold) }
    Spacer(Modifier.height(12.dp))
    Text("ملاحظة: هذه النسخة الأولية تسجل الفواتير يدويًا؛ ربطها بالمخزون والباركود قيد التطوير.", color = Muted, fontSize = 11.sp)
    Spacer(Modifier.height(16.dp))
    Text("الفواتير المسجلة: ${sales.size}", color = Ink, fontWeight = FontWeight.Bold)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(sales.reversed()) { s ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.title, color = Ink); Text(money(s.total, currency), color = Gold)
                }
            }
        }
    }
}

@Composable
private fun ProductsScreen(products: MutableList<Product>, currency: String, save: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    Text("إدارة المنتجات", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    Field("اسم المنتج", name) { name = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("سعر البيع", price, Modifier.weight(1f)) { price = it }
        Field("سعر الشراء", cost, Modifier.weight(1f)) { cost = it }
    }
    Field("الكمية بالمخزون", stock) { stock = it }
    Button(onClick = {
        val p = price.toDoubleOrNull(); val c = cost.toDoubleOrNull() ?: 0.0; val q = stock.toIntOrNull()
        if (name.isNotBlank() && p != null && p >= 0 && q != null && q >= 0) {
            products.add(Product(name.trim(), p, c, q)); save()
            name = ""; price = ""; cost = ""; stock = ""
        }
    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Emerald)) { Text("إضافة المنتج") }
    Spacer(Modifier.height(14.dp))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(products.reversed()) { product ->
            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text(product.name, color = Ink, fontWeight = FontWeight.SemiBold); Text("الكمية: ${product.stock}", color = Muted, fontSize = 12.sp) }
                    Text(money(product.price, currency), color = Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CustomersScreen(customers: MutableList<Customer>, save: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    Text("إدارة العملاء", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    Field("اسم العميل", name) { name = it }
    Field("رقم الهاتف", phone) { phone = it }
    Button(onClick = {
        if (name.isNotBlank()) {
            customers.add(Customer(name.trim(), phone.trim()))
            save()
            name = ""; phone = ""
        }
    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Emerald)) { Text("حفظ العميل") }
    Spacer(Modifier.height(12.dp))
    Text("عدد العملاء: ${customers.size}", color = Ink, fontWeight = FontWeight.Bold)
    if (customers.isEmpty()) EmptyState("قائمة العملاء فارغة", "أضف بيانات عملائك للبدء")
    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(customers) { c ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel)) {
                Column(Modifier.padding(12.dp)) {
                    Text(c.name, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text(c.phone.ifBlank { "لا يوجد رقم هاتف" }, color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun DebtsScreen(sales: MutableList<Sale>, currency: String, save: () -> Unit) {
    var selected by remember { mutableStateOf(-1) }
    var payment by remember { mutableStateOf("") }
    val debts = sales.withIndex().filter { it.value.total - it.value.paid > 0.009 }
    val outstanding = debts.sumOf { (it.value.total - it.value.paid).coerceAtLeast(0.0) }
    Text("إدارة الديون", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
    StatCard("إجمالي المبالغ المتبقية", money(outstanding, currency), Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    if (debts.isEmpty()) EmptyState("لا توجد ديون مستحقة", "كل الفواتير مسددة حاليًا")
    else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(debts) { entry ->
            val sale = entry.value
            val remaining = (sale.total - sale.paid).coerceAtLeast(0.0)
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Text(sale.title, color = Ink, fontWeight = FontWeight.SemiBold)
                    Text("التاريخ: ${sale.time}", color = Muted, fontSize = 11.sp)
                    Text("المتبقي: ${money(remaining, currency)}", color = Gold, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { selected = entry.index; payment = "" }) { Text("تسجيل دفعة", color = Emerald) }
                }
            }
        }
    }
    if (selected >= 0) {
        AlertDialog(
            onDismissRequest = { selected = -1 },
            title = { Text("تسجيل دفعة مالية") },
            text = { Column {
                Text("المتبقي: ${money((sales[selected].total - sales[selected].paid).coerceAtLeast(0.0), currency)}")
                Field("مبلغ الدفعة", payment) { payment = it }
            } },
            confirmButton = {
                TextButton(onClick = {
                    val amount = payment.toDoubleOrNull()
                    if (amount != null && amount > 0) {
                        val old = sales[selected]
                        val remaining = (old.total - old.paid).coerceAtLeast(0.0)
                        sales[selected] = old.copy(paid = old.paid + amount.coerceAtMost(remaining))
                        save()
                        selected = -1
                    }
                }) { Text("حفظ الدفعة") }
            },
            dismissButton = { TextButton(onClick = { selected = -1 }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SettingsScreen(shopName: String, currencyName: String, onSave: (String, String) -> Unit) {
    var name by remember { mutableStateOf(shopName) }
    var currency by remember { mutableStateOf(currencyName) }
    Text("إعدادات المحل", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    Field("اسم المحل", name) { name = it }
    Field("رمز العملة (مثال: ل.س أو ر.س أو \\$)", currency) { currency = it }
    Button(
        onClick = { if (name.isNotBlank() && currency.isNotBlank()) onSave(name.trim(), currency.trim()) },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
        shape = RoundedCornerShape(12.dp)
    ) { Text("حفظ الإعدادات", color = Color.White, fontWeight = FontWeight.Bold) }
    Spacer(Modifier.height(16.dp))
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text("معلومات الدعم", color = Gold, fontWeight = FontWeight.Bold)
            Text("الهاتف: 05378306760", color = Ink, modifier = Modifier.padding(top = 6.dp))
            Text("البريد الاحتياطي: amnebbben77710@gmail.com", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ReportsScreen(sales: List<Sale>, currency: String) {
    val total = sales.sumOf { it.total }
    val received = sales.sumOf { it.paid }
    Text("التقارير المالية", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(12.dp))
    StatCard("عدد الفواتير", sales.size.toString(), Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    StatCard("إجمالي المبيعات", money(total, currency), Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    StatCard("إجمالي المقبوضات", money(received, currency), Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    StatCard("الرصيد الآجل", money((total - received).coerceAtLeast(0.0), currency), Modifier.fillMaxWidth())
    Spacer(Modifier.height(12.dp))
    Text("الأرقام المعروضة مبنية على الفواتير المسجلة في هذا الجهاز.", color = Muted, fontSize = 11.sp)
}

@Composable
private fun Field(label: String, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Ink, unfocusedTextColor = Ink,
            focusedBorderColor = Emerald, unfocusedBorderColor = Muted.copy(alpha = .5f),
            focusedLabelColor = Gold, unfocusedLabelColor = Muted,
            cursorColor = Gold
        )
    )
}

@Composable
private fun EmptyState(title: String, subtitle: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 35.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, color = Ink, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
    }
}

private fun money(value: Double, currency: String): String =
    NumberFormat.getNumberInstance(Locale.US).format(value) + " " + currency



@Composable
private fun ActivationScreen(onActivate: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var phoneTaps by remember { mutableIntStateOf(0) }
    var showAdminLogin by remember { mutableStateOf(false) }
    var adminCode by remember { mutableStateOf("") }
    var adminError by remember { mutableStateOf(false) }
    var isAdmin by remember { mutableStateOf(false) }
    var duration by remember { mutableStateOf("شهر") }
    var generatedCode by remember { mutableStateOf("") }

    if (isAdmin) {
        Column(Modifier.fillMaxSize().background(Navy).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("لوحة إدارة التراخيص", color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text("إنشاء رمز اشتراك تجريبي", color = Ink, fontSize = 15.sp)
            Text("مدة الاشتراك", color = Muted)
            listOf("أسبوع", "شهر", "سنة", "مدى الحياة").forEach { option ->
                OutlinedButton(onClick = { duration = option }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (duration == option) "✓ $option" else option, color = if (duration == option) Gold else Ink)
                }
            }
            Button(onClick = {
                generatedCode = "CP-" + java.util.UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Emerald)) {
                Text("إنشاء رمز جديد", color = Color.White)
            }
            if (generatedCode.isNotBlank()) {
                Text("الرمز: $generatedCode", color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("المدة المختارة: $duration", color = Ink)
                Text("ملاحظة: هذا الرمز مولّد محليًا للعرض فقط، ولا يُفعّل أجهزة أخرى دون خادم تراخيص.", color = Muted, fontSize = 12.sp)
            }
            OutlinedButton(onClick = { isAdmin = false }, modifier = Modifier.fillMaxWidth()) { Text("العودة", color = Ink) }
        }
        return
    }

    Box(Modifier.fillMaxSize().background(Navy).padding(24.dp), contentAlignment = Alignment.Center) {
        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(76.dp).background(Emerald.copy(alpha = .18f), RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
                    Text("CP", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(18.dp))
                Text("تفعيل كاشير برو", color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("أدخل رمز التشغيل للمتابعة", color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(value = code, onValueChange = { code = it; error = false }, label = { Text("رمز التشغيل") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Ink, unfocusedTextColor = Ink, focusedBorderColor = Emerald, unfocusedBorderColor = Muted, focusedLabelColor = Gold, unfocusedLabelColor = Muted, cursorColor = Gold))
                if (error) {
                    Spacer(Modifier.height(6.dp))
                    Text("يرجى إدخال رمز التشغيل أولاً", color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
                Spacer(Modifier.height(14.dp))
                Button(onClick = { if (code.isBlank()) error = true else onActivate(code) }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald), shape = RoundedCornerShape(12.dp)) {
                    Text("تفعيل ومتابعة", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(14.dp))
                Text("للحصول على رمز التشغيل تواصل معنا", color = Muted, fontSize = 12.sp)
                Text("05378306760", color = Gold, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.clickable {
                        phoneTaps++
                        if (phoneTaps >= 10) { phoneTaps = 0; showAdminLogin = true }
                    }.padding(8.dp))
            }
        }
    }
    if (showAdminLogin) {
        AlertDialog(onDismissRequest = { showAdminLogin = false; adminCode = ""; adminError = false },
            title = { Text("دخول الإدارة") },
            text = { Column {
                Text("أدخل رمز المالك لفتح لوحة الإدارة")
                OutlinedTextField(value = adminCode, onValueChange = { adminCode = it; adminError = false }, label = { Text("رمز المالك") }, singleLine = true)
                if (adminError) Text("رمز المالك غير صحيح", color = Color.Red)
            } },
            confirmButton = { TextButton(onClick = {
                if (adminCode == "DEV2026") { showAdminLogin = false; isAdmin = true; adminCode = "" }
                else adminError = true
            }) { Text("دخول") } },
            dismissButton = { TextButton(onClick = { showAdminLogin = false }) { Text("إلغاء") } }
        )
    }
}
