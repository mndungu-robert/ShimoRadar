package com.example.shimoradar.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object AppSettings {
    private var prefs: SharedPreferences? = null

    var userName by mutableStateOf("Citizen")
        private set

    var showUpdateBadge by mutableStateOf(true)
        private set

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs = p
        userName = p.getString("name", "Citizen") ?: "Citizen"
        showUpdateBadge = p.getBoolean("badge", true)
    }

    fun saveName(name: String) {
        val clean = name.trim().ifEmpty { "Citizen" }
        userName = clean
        prefs?.edit()?.putString("name", clean)?.apply()
    }

    fun saveBadge(on: Boolean) {
        showUpdateBadge = on
        prefs?.edit()?.putBoolean("badge", on)?.apply()
    }
}
