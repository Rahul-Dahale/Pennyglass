@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
package com.pennyglass.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.pennyglass.data.CATS
import com.pennyglass.data.Txn
import java.io.File

class BillResult(val amount: Double?, val merchant: String, val raw: String)

private val NUM = Regex("""\d{1,3}(?:,\d{2,3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?""")
private val STRONG = listOf("grand total", "net payable", "amount payable", "total payable", "amount due", "total amount", "net amount", "bill amount", "balance due")

/** Reads the total and shop name out of the text found on a bill. */
fun parseBill(text: String): BillResult {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    fun nums(s: String) = NUM.findAll(s).mapNotNull { it.value.replace(",", "").toDoubleOrNull() }.filter { it in 0.5..1_000_000.0 }.toList()
    var best: Double? = null; var rank = 0
    lines.forEachIndexed { i, l ->
        val low = l.lowercase()
        val r = when { STRONG.any { low.contains(it) } -> 3; Regex("""\btotal\b""").containsMatchIn(low) && !low.contains("sub") && !low.contains("tax") -> 2; low.contains("amount") || low.contains("payable") -> 1; else -> 0 }
        if (r > 0) {
            val n = nums(l).ifEmpty { if (i + 1 < lines.size) nums(lines[i + 1]) else emptyList() }
            val v = n.lastOrNull()
            if (v != null && (r > rank || (r == rank && v > (best ?: 0.0)))) { best = v; rank = r }
        }
    }
    if (best == null) best = lines.flatMap { l -> NUM.findAll(l).filter { it.value.contains('.') }.mapNotNull { it.value.replace(",", "").toDoubleOrNull() } }.filter { it in 1.0..1_000_000.0 }.maxOrNull()
    val merchant = lines.firstOrNull { l -> l.count { it.isLetter() } >= 3 && l.length <= 32 && !l.lowercase().contains("invoice") && !l.lowercase().contains("receipt") } ?: ""
    return BillResult(best, merchant, text)
}

/** Take a photo of a bill (or pick one), read the total, then save it as an expense or split it. */
@Composable
fun BillScanScreen(onBack: () -> Unit, onSave: (Txn) -> Unit, onSplit: (Double, String) -> Unit) {
    val ctx = LocalContext.current
    var uri by remember { mutableStateOf<Uri?>(null) }; var busy by remember { mutableStateOf(false) }; var err by remember { mutableStateOf<String?>(null) }
    var raw by remember { mutableStateOf<String?>(null) }; var amount by remember { mutableStateOf("") }; var title by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf("OTHER") }; var showRaw by remember { mutableStateOf(false) }
    val camUri = remember { mutableStateOf<Uri?>(null) }

    fun read(u: Uri) {
        uri = u; busy = true; err = null; raw = null
        try {
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(InputImage.fromFilePath(ctx, u))
                .addOnSuccessListener { t -> val r = parseBill(t.text); raw = t.text; amount = r.amount?.let { plain(it) } ?: ""; title = r.merchant; busy = false
                    if (r.amount == null) err = "I couldn't find the total. Type it below." }
                .addOnFailureListener { err = "Could not read this bill. Try a clearer photo."; busy = false }
        } catch (e: Exception) { err = "Could not open that image."; busy = false }
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) camUri.value?.let { read(it) } }
    fun launchCamera() {
        val f = File(ctx.cacheDir, "bills").apply { mkdirs() }.let { File(it, "bill_${System.currentTimeMillis()}.jpg") }
        val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f); camUri.value = u; takePhoto.launch(u)
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) launchCamera() else err = "Camera permission is needed to take a photo." }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) read(u) }
    val bmp = remember(uri) { uri?.let { u -> runCatching { ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 }) } }.getOrNull() } }

    val p = LocalPalette.current
    Column(Modifier.fillMaxSize()) {
        ScreenBar("Scan bill", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp, 4.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GButton("Take photo", Modifier.weight(1f), Icons.Filled.CameraAlt) { if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) launchCamera() else perm.launch(Manifest.permission.CAMERA) }
                OutlinedButton({ gallery.launch("image/*") }, Modifier.weight(1f).height(54.dp), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Filled.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text("Gallery") }
            }
            if (raw == null && !busy && uri == null) Glass(Modifier.fillMaxWidth()) { Text("Take a clear, flat photo of the bill. Pennyglass reads the total for you, and you can correct it before saving.", Modifier.padding(18.dp), color = p.sub) }
            bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(20.dp)), contentScale = ContentScale.Fit) }
            if (busy) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp); Spacer(Modifier.width(12.dp)); Text("Reading the bill…", color = p.text) }
            err?.let { Text(it, color = p.warn) }
            if (raw != null) Glass(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' }.take(10) }, label = { Text("Total (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(16.dp))
                    OutlinedTextField(title, { title = it.take(60) }, label = { Text("Shop or note") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
                    Text("Category", color = p.sub, fontSize = 12.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { CATS.forEach { c -> FilterChip(selected = cat == c.key, onClick = { cat = c.key }, label = { Text(c.label) }, shape = RoundedCornerShape(50)) } }
                    val a = amount.toDoubleOrNull() ?: 0.0
                    GButton("Save as expense", Modifier.fillMaxWidth(), enabled = a > 0) { onSave(Txn(type = "EXPENSE", amount = a, category = cat, title = title.trim())) }
                    OutlinedButton({ onSplit(a, title.trim()) }, Modifier.fillMaxWidth().height(54.dp), enabled = a > 0, shape = RoundedCornerShape(18.dp)) { Text("Split this bill with friends") }
                    TextButton({ showRaw = !showRaw }) { Text(if (showRaw) "Hide text I found" else "Show text I found") }
                    if (showRaw) Text(raw ?: "", fontSize = 12.sp, color = p.sub)
                }
            }
        }
    }
}
