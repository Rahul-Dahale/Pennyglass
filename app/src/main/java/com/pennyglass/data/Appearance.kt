package com.pennyglass.data

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Accent(val id: String, val label: String, val hue: Float)

val ACCENTS = listOf(
    Accent("blue", "Ocean", 212f), Accent("indigo", "Indigo", 242f), Accent("violet", "Violet", 272f), Accent("pink", "Rose", 328f),
    Accent("red", "Coral", 2f), Accent("amber", "Amber", 34f), Accent("green", "Emerald", 146f), Accent("teal", "Lagoon", 176f)
)

/** Theme mode ("system", "light", "dark") and theme colour. Saved on the phone. */
object Appearance {
    private lateinit var sp: SharedPreferences
    var mode by mutableStateOf("system"); private set
    var accent by mutableIntStateOf(0); private set

    fun init(c: Context) {
        sp = c.getSharedPreferences("pennyglass_prefs", Context.MODE_PRIVATE)
        mode = sp.getString("mode", "system") ?: "system"
        accent = sp.getInt("accent", 0).coerceIn(0, ACCENTS.lastIndex)
    }
    fun chooseMode(m: String) { mode = m; sp.edit().putString("mode", m).apply() }

    /** Saves the colour and switches the home-screen icon to the matching colour. */
    fun chooseAccent(c: Context, i: Int) {
        accent = i; sp.edit().putInt("accent", i).apply()
        val pm = c.packageManager
        ACCENTS.forEachIndexed { k, a ->
            val cn = ComponentName(c.packageName, "com.pennyglass.Icon" + a.id.replaceFirstChar { it.uppercase() })
            if (k == i) pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        }
        ACCENTS.forEachIndexed { k, a ->
            val cn = ComponentName(c.packageName, "com.pennyglass.Icon" + a.id.replaceFirstChar { it.uppercase() })
            if (k != i) pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}
