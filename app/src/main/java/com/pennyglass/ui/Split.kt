@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.pennyglass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.CATS
import com.pennyglass.data.Friend
import com.pennyglass.data.Txn
import kotlinx.coroutines.launch

/** Split tab: who owes you, and a button to split a new bill. */
@Composable
fun SplitTab(friends: List<Friend>, txns: List<Txn>, onSplit: () -> Unit, onFriend: (Long) -> Unit, onAddFriend: suspend (String) -> Long) {
    val p = LocalPalette.current
    var adding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val owed = friends.sumOf { owedBy(txns, it.id).coerceAtLeast(0.0) }
    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
        item { ScreenBar("Split") }
        item {
            Panel {
                Text("Friends owe you", color = p.sub, fontSize = 13.sp)
                Text(money(owed), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = p.text)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GButton("Split a bill", Modifier.weight(1f), Icons.Filled.CallSplit, onClick = onSplit)
                    OutlinedButton({ adding = true }, Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Filled.PersonAdd, null); Spacer(Modifier.width(6.dp)); Text("Add friend") }
                }
            }
        }
        item { SectionTitle("Friends") }
        if (friends.isEmpty()) item { Empty("No friends yet. Add a name, then split a bill. Friends don't need an account, just a name.") }
        items(friends) { f ->
            val o = owedBy(txns, f.id)
            Glass(Modifier.fillMaxWidth().padding(16.dp, 5.dp), onClick = { onFriend(f.id) }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(p.primary.copy(alpha = .22f)), Alignment.Center) { Text(f.name.take(1).uppercase(), fontWeight = FontWeight.Bold, color = p.primary) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(f.name, fontWeight = FontWeight.SemiBold, color = p.text); Text(if (o > .005) "owes you" else "all settled", fontSize = 12.sp, color = p.sub) }
                    Text(if (o > .005) money(o) else "₹0.00", fontWeight = FontWeight.Bold, color = if (o > .005) p.text else p.sub)
                }
            }
        }
    }
    if (adding) NameDialog("Add friend", "Friend's name", { n -> scope.launch { onAddFriend(n) }; adding = false }, { adding = false })
}

@Composable
fun NameDialog(title: String, label: String, onOk: (String) -> Unit, onDismiss: () -> Unit) {
    var n by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { OutlinedTextField(n, { n = it.take(30) }, label = { Text(label) }, singleLine = true) },
        confirmButton = { Button({ if (n.isNotBlank()) onOk(n.trim()) }) { Text("Add") } }, dismissButton = { TextButton(onDismiss) { Text("Cancel") } })
}

/** Split one bill. You paid it all; friends' shares are added to what they already owe you. */
@Composable
fun SplitBillScreen(preAmount: Double, preTitle: String, friends: List<Friend>, onAddFriend: suspend (String) -> Long,
                    onSave: (List<Txn>) -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    var amount by remember { mutableStateOf(if (preAmount > 0) plain(preAmount) else "") }; var title by remember { mutableStateOf(preTitle) }
    var cat by remember { mutableStateOf("FOOD") }; var includeMe by remember { mutableStateOf(true) }
    val picked = remember { mutableStateListOf<Long>() }; var newName by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val total = amount.toDoubleOrNull() ?: 0.0
    val people = picked.size + if (includeMe) 1 else 0
    val share = if (people > 0) Math.floor(total / people * 100) / 100 else 0.0
    Column(Modifier.fillMaxSize()) {
        ScreenBar("Split a bill", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Panel {
                OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("Total bill (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(16.dp))
                OutlinedTextField(title, { title = it.take(40) }, label = { Text("What was it for? (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), shape = RoundedCornerShape(16.dp))
                Text("Category", color = p.sub, fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { CATS.forEach { c -> FilterChip(selected = cat == c.key, onClick = { cat = c.key }, label = { Text(c.label) }, shape = RoundedCornerShape(50)) } }
            }
            Panel {
                Text("Who shared it?", fontWeight = FontWeight.Bold, color = p.text)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    friends.forEach { f -> FilterChip(selected = f.id in picked, onClick = { if (f.id in picked) picked.remove(f.id) else picked.add(f.id) }, label = { Text(f.name) }, shape = RoundedCornerShape(50)) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedTextField(newName, { newName = it.take(30) }, label = { Text("Add a friend by name") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp))
                    IconButton({ val n = newName.trim(); if (n.isNotEmpty()) scope.launch { val id = onAddFriend(n); picked.add(id); newName = "" } }) { Icon(Icons.Filled.PersonAdd, "Add", tint = p.primary) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text("Include me in the split", color = p.text); Switch(includeMe, { includeMe = it }) }
            }
            if (picked.isNotEmpty() && total > 0) Panel {
                Text("Each person pays ${money(share)}", fontWeight = FontWeight.Bold, color = p.text)
                Text(buildString { append("You paid ${money(total)}. "); if (includeMe) append("Your share ${money(total - share * picked.size)}. "); append("Friends owe you ${money(share * picked.size)}.") }, fontSize = 13.sp, color = p.sub)
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp, 4.dp, 16.dp, 12.dp)) {
            err?.let { Text(it, color = p.bad, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp)) }
            GButton("Save split", Modifier.fillMaxWidth(), Icons.Filled.Check) {
                if (total <= 0) err = "Enter the bill amount" else if (picked.isEmpty()) err = "Pick at least one friend"
                else {
                    val now = System.currentTimeMillis(); val list = ArrayList<Txn>()
                    val friendsTotal = share * picked.size; val mine = total - friendsTotal
                    if (includeMe && mine > 0.004) list.add(Txn(type = "EXPENSE", amount = Math.round(mine * 100) / 100.0, category = cat, title = title.ifBlank { "Split bill" }, ts = now))
                    picked.forEach { id -> list.add(Txn(type = "LENT", amount = share, category = cat, title = title.ifBlank { "Split bill" }, friendId = id, ts = now)) }
                    onSave(list)
                }
            }
        }
    }
}

/** One friend: how much they owe, history, and a way to record money received. */
@Composable
fun FriendScreen(friend: Friend, txns: List<Txn>, onReceive: (Double) -> Unit, onRemove: () -> Unit, onBack: () -> Unit) {
    val p = LocalPalette.current
    val mine = txns.filter { it.friendId == friend.id }
    val owed = owedBy(txns, friend.id)
    var receive by remember { mutableStateOf(false) }; var remove by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        ScreenBar(friend.name, onBack)
        LazyColumn(contentPadding = PaddingValues(bottom = 40.dp)) {
            item {
                Panel {
                    Text(if (owed > .005) "${friend.name} owes you" else "All settled", color = p.sub, fontSize = 13.sp)
                    Text(money(owed.coerceAtLeast(0.0)), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = p.text)
                    GButton("Money received", Modifier.fillMaxWidth().padding(top = 12.dp), Icons.Filled.CallReceived, enabled = owed > .005) { receive = true }
                }
            }
            item { SectionTitle("History") }
            if (mine.isEmpty()) item { Empty("No splits with ${friend.name} yet.") }
            items(mine) { t ->
                Row(Modifier.fillMaxWidth().padding(20.dp, 8.dp), Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) { Text(if (t.type == "LENT") "Share of ${t.title.ifBlank { "bill" }}" else "Paid you back", fontWeight = FontWeight.SemiBold, color = p.text); Text(dstr(t.ts), fontSize = 12.sp, color = p.sub) }
                    Text((if (t.type == "LENT") "+" else "-") + money(t.amount), fontWeight = FontWeight.Bold, color = if (t.type == "LENT") p.text else p.primary)
                }
            }
            item { TextButton({ remove = true }, Modifier.padding(8.dp), enabled = owed < .005) { Text(if (owed < .005) "Remove friend" else "Settle up before removing", color = if (owed < .005) p.bad else p.sub) } }
        }
    }
    if (receive) {
        var a by remember { mutableStateOf(plain(owed)) }; var e by remember { mutableStateOf<String?>(null) }
        AlertDialog(onDismissRequest = { receive = false }, title = { Text("Money received from ${friend.name}") }, text = {
            Column { OutlinedTextField(a, { a = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("Amount (₹)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Text("Part payments are fine. What's left stays on their balance.", fontSize = 12.sp, color = p.sub); e?.let { Text(it, color = p.bad) } } },
            confirmButton = { Button({ val v = a.toDoubleOrNull() ?: 0.0; if (v <= 0) e = "Enter an amount" else if (v > owed + .005) e = "That is more than ${friend.name} owes (${money(owed)})" else { onReceive(v); receive = false } }) { Text("Save") } },
            dismissButton = { TextButton({ receive = false }) { Text("Cancel") } })
    }
    if (remove) AlertDialog(onDismissRequest = { remove = false }, title = { Text("Remove ${friend.name}?") }, text = { Text("Their history will be removed. Your balance does not change because they are fully settled.") },
        confirmButton = { TextButton({ remove = false; onRemove() }) { Text("Remove", color = p.bad) } }, dismissButton = { TextButton({ remove = false }) { Text("Cancel") } })
}
