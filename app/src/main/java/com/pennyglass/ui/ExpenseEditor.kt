@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.pennyglass.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.*
import java.util.Calendar
import java.util.TimeZone

private val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)
private val number = KeyboardOptions(keyboardType = KeyboardType.Number)
private val phonePad = KeyboardOptions(keyboardType = KeyboardType.Phone)

/** Add or edit one expense: amount, category tiles, then details that fit the chosen category. */
@Composable
fun ExpenseEditor(existing: Txn?, preAmount: Double, preTitle: String, preCat: String, onSave: (Txn) -> Unit, onDelete: (() -> Unit)?, onBack: () -> Unit) {
    val p = LocalPalette.current
    var amount by remember { mutableStateOf(existing?.amount?.let { plain(it) } ?: if (preAmount > 0) plain(preAmount) else "") }
    var cat by remember { mutableStateOf(existing?.category ?: preCat) }
    var sub by remember { mutableStateOf(existing?.sub ?: "") }
    var title by remember { mutableStateOf(existing?.title ?: preTitle) }
    var ts by remember { mutableLongStateOf(existing?.ts ?: System.currentTimeMillis()) }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var validity by remember { mutableStateOf(existing?.validity?.takeIf { it > 0 }?.toString() ?: "") }
    var mode by remember { mutableStateOf(existing?.mode ?: "") }
    var from by remember { mutableStateOf(existing?.fromPlace ?: "") }
    var to by remember { mutableStateOf(existing?.toPlace ?: "") }
    var vType by remember { mutableStateOf(if (existing?.vehicle.isNullOrBlank()) "" else existing!!.vehicle.substringBefore(" · ")) }
    var vName by remember { mutableStateOf(existing?.vehicle?.substringAfter(" · ", "") ?: "") }
    var showDate by remember { mutableStateOf(false) }; var confirmDelete by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize()) {
        ScreenBar(if (existing == null) "New expense" else "Edit expense", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Glass(Modifier.fillMaxWidth().padding(16.dp, 6.dp), RoundedCornerShape(30.dp), strong = true) {
                Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("How much did you spend?", color = p.sub, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Text("₹", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = p.primary)
                        Spacer(Modifier.width(8.dp))
                        BasicTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }.take(9) }, Modifier.widthIn(min = 70.dp, max = 220.dp), singleLine = true,
                            textStyle = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = p.text), cursorBrush = SolidColor(p.primary), keyboardOptions = decimal,
                            decorationBox = { inner -> Box { if (amount.isEmpty()) Text("0", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = p.sub.copy(alpha = .35f)); inner() } })
                    }
                }
            }
            SectionTitle("Category")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(CATS) { c -> CatTile(c, cat == c.key, p.shade(catIndex(c.key))) { if (cat != c.key) { cat = c.key; sub = "" } } }
            }
            AnimatedContent(cat, Modifier.fillMaxWidth(), transitionSpec = { (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 10 }) togetherWith fadeOut(tween(120)) }, label = "details") { c ->
                when (c) {
                    "BILLS" -> DetailCard("Bill details") {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { catOf("BILLS").subs.forEach { s -> FilterChip(sub == s, { sub = if (sub == s) "" else s }, { Text(s) }, shape = RoundedCornerShape(50)) } }
                        AnimatedVisibility(sub == "Recharges") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                                OutlinedTextField(phone, { phone = it.filter(Char::isDigit).take(10) }, label = { Text("Mobile number") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Filled.PhoneAndroid, null) }, keyboardOptions = phonePad, shape = RoundedCornerShape(16.dp))
                                OutlinedTextField(validity, { validity = it.filter(Char::isDigit).take(4) }, label = { Text("Validity (days)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                                    leadingIcon = { Icon(Icons.Filled.Timelapse, null) }, keyboardOptions = number, shape = RoundedCornerShape(16.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf(28, 56, 84, 90, 180, 365).forEach { d -> FilterChip(validity == d.toString(), { validity = d.toString() }, { Text("$d days") }, shape = RoundedCornerShape(50)) } }
                                val vd = validity.toIntOrNull() ?: 0
                                if (vd > 0) {
                                    val end = addDays(ts, vd); val left = daysBetween(System.currentTimeMillis(), end)
                                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.primary.copy(alpha = .16f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.EventAvailable, null, tint = p.primary); Spacer(Modifier.width(12.dp))
                                        Column { Text("Recharge ends on ${dayLabel(end)}", fontWeight = FontWeight.SemiBold, color = p.text, fontSize = 14.sp)
                                            Text(if (left >= 0) "$left days from today. Counted from the recharge date." else "Expired ${-left} days ago", fontSize = 12.sp, color = p.sub) }
                                    }
                                }
                            }
                        }
                    }
                    "TRAVEL" -> DetailCard("Trip details") {
                        Text("Transport", color = p.sub, fontSize = 12.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { TRAVEL_MODES.forEach { m -> FilterChip(mode == m.label, { mode = if (mode == m.label) "" else m.label }, { Text(m.label) }, leadingIcon = { Icon(m.icon, null, Modifier.size(18.dp)) }, shape = RoundedCornerShape(50)) } }
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(from, { from = it.take(30) }, label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp))
                            IconButton({ val t = from; from = to; to = t }) { Icon(Icons.Filled.SwapHoriz, "Swap", tint = p.primary) }
                            OutlinedTextField(to, { to = it.take(30) }, label = { Text("Destination") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp))
                        }
                    }
                    "FUEL" -> DetailCard("Fuel details") {
                        Text("Fuel type", color = p.sub, fontSize = 12.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { catOf("FUEL").subs.forEach { s -> FilterChip(sub == s, { sub = if (sub == s) "" else s }, { Text(s) }, shape = RoundedCornerShape(50)) } }
                        Spacer(Modifier.height(10.dp)); Text("Vehicle", color = p.sub, fontSize = 12.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { VEHICLES.forEach { v -> FilterChip(vType == v.label, { vType = if (vType == v.label) "" else v.label }, { Text(v.label) }, leadingIcon = { Icon(v.icon, null, Modifier.size(18.dp)) }, shape = RoundedCornerShape(50)) } }
                        OutlinedTextField(vName, { vName = it.take(24) }, label = { Text("Vehicle name or number (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), shape = RoundedCornerShape(16.dp))
                    }
                    else -> Spacer(Modifier.height(2.dp))
                }
            }
            DetailCard("Date and note") {
                OutlinedTextField(title, { title = it.take(60) }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(p.glass).clickable { showDate = true }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = p.primary); Spacer(Modifier.width(12.dp)); Text(dayLabel(ts), color = p.text, modifier = Modifier.weight(1f)); Icon(Icons.Filled.ChevronRight, null, tint = p.sub)
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp, 4.dp, 16.dp, 12.dp)) {
            err?.let { Text(it, color = p.bad, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp)) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) GlassIconButton(Icons.Filled.Delete, "Delete") { confirmDelete = true }
                GButton(if (existing == null) "Save expense" else "Update expense", Modifier.weight(1f), Icons.Filled.Check) {
                    val a = amount.toDoubleOrNull()
                    val recharge = cat == "BILLS" && sub == "Recharges"
                    if (a == null || a <= 0) err = "Enter an amount greater than zero"
                    else if (recharge && phone.isNotEmpty() && phone.length != 10) err = "A mobile number has 10 digits"
                    else {
                        val vd = validity.toIntOrNull() ?: 0
                        onSave((existing ?: Txn(type = "EXPENSE", amount = a)).copy(
                            type = "EXPENSE", amount = a, category = cat, sub = if (catOf(cat).subs.isEmpty()) "" else sub, title = title.trim(), ts = ts,
                            phone = if (recharge) phone else "", validity = if (recharge) vd else 0, endDate = if (recharge && vd > 0) addDays(ts, vd) else 0L,
                            mode = if (cat == "TRAVEL") mode else "", fromPlace = if (cat == "TRAVEL") from.trim() else "", toPlace = if (cat == "TRAVEL") to.trim() else "",
                            vehicle = if (cat == "FUEL") listOf(vType, vName.trim()).filter { it.isNotBlank() }.joinToString(" · ") else ""))
                    }
                }
            }
        }
    }
    if (showDate) {
        val st = rememberDatePickerState(initialSelectedDateMillis = ts)
        DatePickerDialog(onDismissRequest = { showDate = false }, confirmButton = {
            TextButton({
                st.selectedDateMillis?.let { sel ->
                    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = sel }
                    ts = Calendar.getInstance().apply { set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH), 12, 0, 0) }.timeInMillis
                }; showDate = false
            }) { Text("OK") }
        }) { DatePicker(state = st) }
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete this expense?") }, text = { Text("It will also be removed from your charts and budget.") },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text("Delete", color = p.bad) } }, dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } })
}

@Composable
private fun DetailCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Glass(Modifier.fillMaxWidth().padding(16.dp, 8.dp)) {
        Column(Modifier.padding(18.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = LocalPalette.current.text, modifier = Modifier.padding(bottom = 10.dp))
            content()
        }
    }
}

@Composable
private fun CatTile(c: Cat, selected: Boolean, color: Color, onClick: () -> Unit) {
    val p = LocalPalette.current
    val sc by animateFloatAsState(if (selected) 1.05f else 1f, label = "tile")
    val border by animateColorAsState(if (selected) color else p.stroke.copy(alpha = .4f), label = "border")
    val shape = RoundedCornerShape(22.dp)
    Column(Modifier.width(92.dp).height(92.dp).scale(sc).clip(shape).background(if (selected) color.copy(alpha = .26f) else p.glass, shape)
        .border(if (selected) 2.dp else 1.dp, border, shape).clickable(onClick = onClick).padding(8.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Icon(c.icon, null, tint = color, modifier = Modifier.size(28.dp)); Spacer(Modifier.height(6.dp))
        Text(c.label, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, color = p.text, lineHeight = 13.sp)
    }
}
