@file:OptIn(ExperimentalMaterial3Api::class)
package com.pennyglass.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.Product
import kotlinx.coroutines.launch

class CartLine(val name: String, val price: Double, val barcode: String?, q: Int) { var qty by mutableIntStateOf(q) }

private val dec = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** Grocery cart: scan barcodes (known items are added with their saved price), or add items by hand. */
@Composable
fun GroceryScreen(cart: SnapshotStateList<CartLine>, find: suspend (String) -> Product?, save: suspend (Product) -> Long,
                  onItems: () -> Unit, onCheckout: (Double, String) -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    var scanning by remember { mutableStateOf(false) }; var msg by remember { mutableStateOf<String?>(null) }
    var unknown by remember { mutableStateOf<String?>(null) }; var manual by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    BackHandler(scanning) { scanning = false }
    fun add(name: String, price: Double, code: String?) {
        val ex = if (code != null) cart.firstOrNull { it.barcode == code } else cart.firstOrNull { it.barcode == null && it.name.equals(name, true) && it.price == price }
        if (ex != null) ex.qty++ else cart.add(CartLine(name, price, code, 1))
    }
    val total = cart.sumOf { it.price * it.qty }; val count = cart.sumOf { it.qty }

    if (scanning) {
        Box(Modifier.fillMaxSize()) {
            BarcodeScanner("Scan each item's barcode. Known items are added automatically.", Modifier.fillMaxSize()) { code ->
                scope.launch {
                    val found = find(code)
                    if (found != null) { add(found.name, found.price, code); msg = "Added ${found.name} · ${money(found.price)}" } else { scanning = false; unknown = code }
                }
            }
            Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { GlassIconButton(Icons.Filled.Close, "Close") { scanning = false } }
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 100.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                msg?.let { Surface(shape = RoundedCornerShape(50), color = p.primary) { Text(it, Modifier.padding(16.dp, 8.dp), color = Color.White, fontWeight = FontWeight.SemiBold) } }
                Spacer(Modifier.height(10.dp)); Text("${cart.sumOf { it.qty }} in cart · ${money(total)}", color = Color.White)
                Button({ scanning = false }, Modifier.padding(top = 8.dp)) { Text("Done scanning") }
            }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            ScreenBar("Grocery cart", onBack) { TextButton(onItems) { Text("My items") } }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GButton("Scan barcode", Modifier.weight(1f), Icons.Filled.QrCodeScanner) { msg = null; scanning = true }
                        OutlinedButton({ manual = true }, Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("No barcode") }
                    }
                }
                if (cart.isEmpty()) item { Empty("Your cart is empty. Scan an item's barcode, or tap No barcode to type its name and price.") }
                items(cart.toList()) { l ->
                    Glass(Modifier.fillMaxWidth().padding(16.dp, 5.dp)) {
                        Row(Modifier.padding(14.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text(l.name, fontWeight = FontWeight.SemiBold, color = p.text); Text("${money(l.price)} × ${l.qty} = ${money(l.price * l.qty)}", fontSize = 12.sp, color = p.sub) }
                            IconButton({ if (l.qty > 1) l.qty-- else cart.remove(l) }) { Icon(if (l.qty > 1) Icons.Filled.Remove else Icons.Filled.Delete, null, tint = p.text) }
                            Text("${l.qty}", fontWeight = FontWeight.Bold, color = p.text, modifier = Modifier.width(24.dp))
                            IconButton({ l.qty++ }) { Icon(Icons.Filled.Add, null, tint = p.text) }
                        }
                    }
                }
                if (cart.isNotEmpty()) item { TextButton({ cart.clear() }, Modifier.padding(horizontal = 8.dp)) { Text("Clear cart", color = p.bad) } }
            }
            if (cart.isNotEmpty()) Glass(Modifier.fillMaxWidth().padding(16.dp, 0.dp, 16.dp, 12.dp).navigationBarsPadding(), strong = true) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Text("$count item${if (count == 1) "" else "s"}", color = p.sub); Text(money(total), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = p.text) }
                    GButton("Add to expenses", Modifier.fillMaxWidth().padding(top = 10.dp)) { onCheckout(total, cart.joinToString(", ") { "${it.name}×${it.qty}" }.take(180)) }
                }
            }
        }
    }
    unknown?.let { code ->
        ProductDialog(title = "New item", code = code, name = "", price = "", onScan = null, onSave = { n, pr, c -> scope.launch { save(Product(barcode = c, name = n, price = pr)); add(n, pr, c); unknown = null; scanning = true; msg = "Saved and added $n" } }, onDismiss = { unknown = null })
    }
    if (manual) ProductDialog(title = "Add item without barcode", code = null, name = "", price = "", onScan = null, showCode = false,
        onSave = { n, pr, _ -> add(n, pr, null); manual = false }, onDismiss = { manual = false })
}

/** Name + price (+ barcode) form used when registering or editing an item. */
@Composable
fun ProductDialog(title: String, code: String?, name: String, price: String, onScan: ((String, String) -> Unit)?, showCode: Boolean = true,
                  onSave: (String, Double, String?) -> Unit, onDismiss: () -> Unit) {
    var n by remember { mutableStateOf(name) }; var pr by remember { mutableStateOf(price) }; var c by remember { mutableStateOf(code ?: "") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showCode) Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(c, { c = it.trim().take(40) }, label = { Text("Barcode") }, singleLine = true, modifier = Modifier.weight(1f))
                if (onScan != null) IconButton({ onScan(n, pr) }) { Icon(Icons.Filled.QrCodeScanner, "Scan") }
            }
            OutlinedTextField(n, { n = it.take(40) }, label = { Text("Item name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pr, { pr = it.filter { ch -> ch.isDigit() || ch == '.' }.take(9) }, label = { Text("Price (₹)") }, singleLine = true, keyboardOptions = dec, modifier = Modifier.fillMaxWidth())
            err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        }
    }, confirmButton = { Button({
        val v = pr.toDoubleOrNull()
        if (n.isBlank()) err = "Enter the item name" else if (v == null || v <= 0) err = "Enter a price" else onSave(n.trim(), v, c.ifBlank { null })
    }) { Text("Save") } }, dismissButton = { TextButton(onDismiss) { Text("Cancel") } })
}

/** All registered items: add, edit (name, price, barcode) and delete. */
@Composable
fun ItemsScreen(products: List<Product>, find: suspend (String) -> Product?, save: suspend (Product) -> Long, delete: suspend (Product) -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    var edit by remember { mutableStateOf<Product?>(null) }; var scanning by remember { mutableStateOf(false) }
    var scanned by remember { mutableStateOf<String?>(null) }
    var delete0 by remember { mutableStateOf<Product?>(null) }; var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    BackHandler(scanning) { scanning = false }
    if (scanning) {
        Box(Modifier.fillMaxSize()) {
            BarcodeScanner("Scan the item's barcode", Modifier.fillMaxSize()) { code -> scanned = code; scanning = false }
            Box(Modifier.align(Alignment.TopStart).padding(8.dp)) { GlassIconButton(Icons.Filled.Close, "Close") { scanning = false } }
        }
    } else Column(Modifier.fillMaxSize()) {
        ScreenBar("My items", onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (products.isEmpty()) item { Empty("No items registered yet. Register an item once, and scanning its barcode will add it to your cart with its price.") }
            items(products) { pd ->
                Glass(Modifier.fillMaxWidth().padding(16.dp, 5.dp)) {
                    Row(Modifier.padding(14.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(pd.name, fontWeight = FontWeight.SemiBold, color = p.text); Text(pd.barcode?.let { "Barcode $it" } ?: "No barcode", fontSize = 12.sp, color = p.sub) }
                        Text(money(pd.price), fontWeight = FontWeight.Bold, color = p.text)
                        IconButton({ scanned = null; edit = pd }) { Icon(Icons.Filled.Edit, "Edit", tint = p.primary) }
                        IconButton({ delete0 = pd }) { Icon(Icons.Filled.Delete, "Delete", tint = p.bad) }
                    }
                }
            }
        }
        GButton("Register item", Modifier.fillMaxWidth().padding(16.dp, 4.dp, 16.dp, 12.dp).navigationBarsPadding(), Icons.Filled.Add) { scanned = null; edit = Product(0, null, "", 0.0) }
    }
    if (!scanning) edit?.let { pd ->
        key(pd.id, scanned) {
            ProductDialog(title = if (pd.id == 0L) "Register item" else "Edit item", code = scanned ?: pd.barcode, name = pd.name, price = if (pd.price > 0) plain(pd.price) else "",
                onScan = { nm, pr -> scanning = true; edit = pd.copy(name = nm, price = pr.toDoubleOrNull() ?: 0.0) }, onSave = { n, pr, c ->
                    scope.launch {
                        val other = c?.let { find(it) }
                        if (other != null && other.id != pd.id) err = "That barcode already belongs to ${other.name}" else { save(pd.copy(name = n, price = pr, barcode = c)); edit = null; scanned = null }
                    }
                }, onDismiss = { edit = null; scanned = null })
        }
    }
    err?.let { AlertDialog(onDismissRequest = { err = null }, text = { Text(it) }, confirmButton = { TextButton({ err = null }) { Text("OK") } }) }
    delete0?.let { pd -> AlertDialog(onDismissRequest = { delete0 = null }, title = { Text("Delete ${pd.name}?") }, text = { Text("You can register it again later.") },
        confirmButton = { TextButton({ scope.launch { delete(pd) }; delete0 = null }) { Text("Delete", color = p.bad) } }, dismissButton = { TextButton({ delete0 = null }) { Text("Cancel") } }) }
}
