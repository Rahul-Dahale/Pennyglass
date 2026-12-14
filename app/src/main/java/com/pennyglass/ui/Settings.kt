@file:OptIn(ExperimentalLayoutApi::class)
package com.pennyglass.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pennyglass.data.ACCENTS
import com.pennyglass.data.Appearance

const val APP_NAME = "Pennyglass"
const val REPO_URL = "https://github.com/Rahul-Dahale/Pennyglass"

@Composable
fun SettingsScreen() {
    val p = LocalPalette.current; val ctx = LocalContext.current; val uri = LocalUriHandler.current
    val ver = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0" }
    LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
        item { ScreenBar("Settings") }
        item { SectionTitle("Appearance") }
        item {
            Panel {
                Text("Mode", fontWeight = FontWeight.Bold, color = p.text)
                Row(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(18.dp)).background(p.text.copy(alpha = .07f)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(Triple("system", "System", Icons.Filled.PhoneAndroid), Triple("light", "Light", Icons.Filled.LightMode), Triple("dark", "Dark", Icons.Filled.DarkMode)).forEach { (k, label, icon) ->
                        ModeButton(label, icon, Appearance.mode == k, Modifier.weight(1f)) { Appearance.chooseMode(k) }
                    }
                }
            }
        }
        item {
            Panel {
                Text("Theme colour", fontWeight = FontWeight.Bold, color = p.text)
                Text("The whole app, its icons and charts use shades of this colour. Your home-screen icon changes to match.", fontSize = 12.sp, color = p.sub, modifier = Modifier.padding(top = 2.dp, bottom = 12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ACCENTS.forEachIndexed { i, a ->
                        val c = Color.hsl(a.hue, .85f, if (p.dark) .62f else .46f); val on = Appearance.accent == i
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { Appearance.chooseAccent(ctx, i) }) {
                            Box(Modifier.size(50.dp).clip(CircleShape).background(c).border(if (on) 3.dp else 0.dp, p.text, CircleShape), Alignment.Center) { if (on) Icon(Icons.Filled.Check, null, tint = Color.White) }
                            Text(a.label, fontSize = 11.sp, color = if (on) p.text else p.sub, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
        item { SectionTitle("About app") }
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(logoRes(Appearance.accent)), null, Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)))
                    Spacer(Modifier.width(16.dp))
                    Column { Text(APP_NAME, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = p.text); Text("Version $ver", color = p.sub, fontSize = 13.sp) }
                }
                Text("A glass-style expense tracker. Track spending, scan bills and barcodes, split costs with friends and stay inside your budget. Everything is saved on your phone.", fontSize = 13.sp, color = p.sub, modifier = Modifier.padding(top = 14.dp))
                Spacer(Modifier.height(10.dp)); InfoRow("App name", APP_NAME); InfoRow("Version", ver); InfoRow("Created by", "Rahul Dahale")
                Row(Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(p.primary.copy(alpha = .16f)).clickable { uri.openUri(REPO_URL) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Code, null, tint = p.primary); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Source code on GitHub", fontWeight = FontWeight.SemiBold, color = p.text); Text("github.com/Rahul-Dahale/$APP_NAME", fontSize = 12.sp, color = p.sub) }
                    Icon(Icons.Filled.OpenInNew, null, tint = p.primary)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(k: String, v: String) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), Arrangement.SpaceBetween) { Text(k, color = p.sub); Text(v, fontWeight = FontWeight.SemiBold, color = p.text) }
}

@Composable
private fun ModeButton(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) p.primary else Color.Transparent).clickable(onClick = onClick).padding(vertical = 11.dp), Arrangement.Center, Alignment.CenterVertically) {
        Icon(icon, null, tint = if (selected) Color.White else p.sub, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
        Text(label, color = if (selected) Color.White else p.sub, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}
