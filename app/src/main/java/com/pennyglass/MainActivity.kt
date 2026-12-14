@file:OptIn(ExperimentalMaterial3Api::class)
package com.pennyglass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pennyglass.data.*
import com.pennyglass.ui.*
import kotlinx.coroutines.launch

sealed class Screen {
    data class Expense(val id: Long = 0, val amount: Double = 0.0, val title: String = "", val cat: String = "OTHER", val fromCart: Boolean = false) : Screen()
    object Grocery : Screen()
    object Items : Screen()
    object Bill : Screen()
    data class Split(val amount: Double = 0.0, val title: String = "") : Screen()
    data class FriendDetail(val id: Long) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Appearance.init(this)
        val dao = AppDb.get(this).dao()
        setContent {
            PennyTheme {
                GlassBackground { Box(Modifier.fillMaxSize().statusBarsPadding().imePadding()) { App(dao) } }
            }
        }
    }
}

@Composable
fun App(dao: LedgerDao) {
    val p = LocalPalette.current
    val txns by dao.txns().collectAsState(initial = emptyList())
    val friends by dao.friends().collectAsState(initial = emptyList())
    val products by dao.products().collectAsState(initial = emptyList())
    val budgets by dao.budgets().collectAsState(initial = emptyList())
    val names = remember(friends) { friends.associate { it.id to it.name } }
    val scope = rememberCoroutineScope()
    val stack = remember { mutableStateListOf<Screen>() }
    val cart = remember { mutableStateListOf<CartLine>() }
    var tab by rememberSaveable { mutableStateOf(0) }
    var sheet by remember { mutableStateOf(false) }; var addMoney by remember { mutableStateOf(false) }; var detail by remember { mutableStateOf<Txn?>(null) }
    fun push(s: Screen) { stack.add(s) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
    BackHandler(stack.isNotEmpty()) { pop() }
    BackHandler(stack.isEmpty() && tab != 0) { tab = 0 }
    fun open(t: Txn) {
        when (t.type) { "EXPENSE" -> push(Screen.Expense(id = t.id)); "ADD" -> detail = t; else -> if (t.friendId != 0L) push(Screen.FriendDetail(t.friendId)) }
    }

    when (val top = stack.lastOrNull()) {
        is Screen.Expense -> ExpenseEditor(txns.firstOrNull { it.id == top.id }, top.amount, top.title, top.cat,
            onSave = { t -> scope.launch { if (t.id == 0L) dao.insertTxn(t) else dao.updateTxn(t) }; if (top.fromCart) { cart.clear(); pop() }; pop() },
            onDelete = if (top.id != 0L) ({ txns.firstOrNull { it.id == top.id }?.let { scope.launch { dao.deleteTxn(it) } }; pop() }) else null, onBack = { pop() })
        Screen.Grocery -> GroceryScreen(cart, { dao.productByCode(it) }, { dao.saveProduct(it) }, { push(Screen.Items) },
            { total, summary -> push(Screen.Expense(amount = total, title = "Grocery: $summary", cat = "GROCERY", fromCart = true)) }, { pop() })
        Screen.Items -> ItemsScreen(products, { dao.productByCode(it) }, { dao.saveProduct(it) }, { dao.deleteProduct(it) }, { pop() })
        Screen.Bill -> BillScanScreen({ pop() }, { t -> scope.launch { dao.insertTxn(t) }; pop() }, { a, title -> stack[stack.lastIndex] = Screen.Split(a, title) })
        is Screen.Split -> SplitBillScreen(top.amount, top.title, friends, { n -> dao.insertFriend(Friend(name = n)) }, { list -> scope.launch { list.forEach { dao.insertTxn(it) } }; pop() }, { pop() })
        is Screen.FriendDetail -> {
            val f = friends.firstOrNull { it.id == top.id }
            if (f == null) pop() else FriendScreen(f, txns, { amt -> scope.launch { dao.insertTxn(Txn(type = "RECEIVED", amount = amt, friendId = f.id, title = "Paid back")) } },
                { scope.launch { dao.deleteFriendTxns(f.id); dao.deleteFriend(f) }; pop() }, { pop() })
        }
        null -> {
            val tabs: List<Pair<String, ImageVector>> = listOf("Home" to Icons.Filled.Home, "Activity" to Icons.Filled.Receipt, "Split" to Icons.Filled.Groups, "Budget" to Icons.Filled.PieChart, "Settings" to Icons.Filled.Settings)
            val owed = friends.sumOf { owedBy(txns, it.id).coerceAtLeast(0.0) }
            Scaffold(
                containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = { GlassNav(tabs, tab) { tab = it } },
                floatingActionButton = { if (tab <= 2) FloatingActionButton({ sheet = true }, containerColor = p.primary, contentColor = Color.White, shape = CircleShape) { Icon(Icons.Filled.Add, "Add") } }
            ) { pad ->
                Box(Modifier.padding(pad)) {
                    when (tab) {
                        0 -> HomeScreen(txns, budgets, names, owed, { addMoney = true }, { c -> push(Screen.Expense(cat = c)) }, { push(Screen.Bill) }, { push(Screen.Grocery) }, { push(Screen.Split()) }, { tab = 3 }, { tab = 1 }, { open(it) })
                        1 -> ActivityScreen(txns, names) { open(it) }
                        2 -> SplitTab(friends, txns, { push(Screen.Split()) }, { push(Screen.FriendDetail(it)) }) { n -> dao.insertFriend(Friend(name = n)) }
                        3 -> BudgetScreen(txns, budgets, { k, v -> scope.launch { dao.saveBudget(Budget(k, v)) } }, { k -> scope.launch { dao.deleteBudget(k) } })
                        else -> SettingsScreen()
                    }
                }
            }
        }
    }

    if (sheet) ModalBottomSheet(onDismissRequest = { sheet = false }) {
        Column(Modifier.padding(bottom = 24.dp)) {
            SheetRow(Icons.Filled.Add, "Add expense") { sheet = false; push(Screen.Expense()) }
            SheetRow(Icons.Filled.DocumentScanner, "Scan a bill") { sheet = false; push(Screen.Bill) }
            SheetRow(Icons.Filled.ShoppingCart, "Grocery cart") { sheet = false; push(Screen.Grocery) }
            SheetRow(Icons.Filled.CallSplit, "Split a bill") { sheet = false; push(Screen.Split()) }
            SheetRow(Icons.Filled.AccountBalanceWallet, "Add money to fund") { sheet = false; addMoney = true }
        }
    }
    if (addMoney) {
        var a by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { addMoney = false }, title = { Text("Add money") }, text = {
            OutlinedTextField(a, { a = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("Amount (₹)") }, singleLine = true, prefix = { Text("₹ ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }, confirmButton = { Button({ val v = a.toDoubleOrNull() ?: 0.0; if (v > 0) { scope.launch { dao.insertTxn(Txn(type = "ADD", amount = v, title = "Money added")) }; addMoney = false } }) { Text("Add") } },
            dismissButton = { TextButton({ addMoney = false }) { Text("Cancel") } })
    }
    detail?.let { t -> AlertDialog(onDismissRequest = { detail = null }, title = { Text("Money added") }, text = { Text("${money(t.amount)} on ${dstr(t.ts)}") },
        confirmButton = { TextButton({ scope.launch { dao.deleteTxn(t) }; detail = null }) { Text("Delete", color = p.bad) } }, dismissButton = { TextButton({ detail = null }) { Text("Close") } }) }
}

@Composable
private fun SheetRow(icon: ImageVector, label: String, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(20.dp, 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconBox(icon, LocalPalette.current.primary); Text(label, style = MaterialTheme.typography.titleMedium)
    }
