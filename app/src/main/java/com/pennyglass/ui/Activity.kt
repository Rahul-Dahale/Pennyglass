package com.pennyglass.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.Txn

/** Every entry, grouped by day, with a month switcher and a filter. */
@Composable
fun ActivityScreen(txns: List<Txn>, friends: Map<Long, String>, onOpen: (Txn) -> Unit) {
    val p = LocalPalette.current
    var month by remember { mutableStateOf(Month.now()) }
    var filter by remember { mutableStateOf("All") }
    val list = txns.filter { month.has(it.ts) && when (filter) { "Expenses" -> it.type == "EXPENSE"; "Money added" -> it.type == "ADD"; "Split" -> it.type == "LENT" || it.type == "RECEIVED"; else -> true } }
    val groups = list.groupBy { dayLabel(it.ts) }
    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
        item { ScreenBar("Activity") }
        item {
            Row(Modifier.fillMaxWidth().padding(8.dp, 0.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                IconButton({ month = month.prev() }) { Icon(Icons.Filled.ChevronLeft, null, tint = p.text) }; Text(month.label(), fontWeight = FontWeight.Bold, color = p.text)
                IconButton({ month = month.next() }, enabled = month != Month.now()) { Icon(Icons.Filled.ChevronRight, null, tint = p.text) }
            }
        }
        item { Chips(listOf("All", "Expenses", "Money added", "Split"), filter, { it }) { filter = it } }
        if (list.isEmpty()) item { Empty("Nothing to show for this month.") }
        groups.forEach { (day, rows) ->
            item { Text(day, fontSize = 12.sp, color = p.sub, modifier = Modifier.padding(20.dp, 14.dp, 16.dp, 0.dp)) }
            item { Glass(Modifier.fillMaxWidth().padding(16.dp, 6.dp)) { rows.forEach { TxnRow(it, friends) { onOpen(it) } } } }
        }
    }
}
