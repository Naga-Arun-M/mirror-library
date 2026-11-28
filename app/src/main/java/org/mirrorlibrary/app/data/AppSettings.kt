package org.mirrorlibrary.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/** Local-only settings. Backed by SharedPreferences; exposed as Compose state so the UI updates live. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("mirror_settings", Context.MODE_PRIVATE)
    val profileImageFile = File(context.filesDir, "profile.jpg")

    var themeId by mutableStateOf(prefs.getString("theme", "blue_moon") ?: "blue_moon")
        private set
    var bright by mutableStateOf(prefs.getBoolean("bright", false))
        private set
    var profileName by mutableStateOf(prefs.getString("name", "Reader") ?: "Reader")
        private set
    var profileImageVersion by mutableIntStateOf(if (profileImageFile.exists()) 1 else 0)
        private set

    fun setTheme(id: String) {
        themeId = id
        prefs.edit().putString("theme", id).apply()
    }

    fun updateBright(value: Boolean) {
        bright = value
        prefs.edit().putBoolean("bright", value).apply()
    }

    fun updateProfileName(name: String) {
        val clean = name.trim().ifEmpty { "Reader" }
        profileName = clean
        prefs.edit().putString("name", clean).apply()
    }

    fun bumpProfileImage() {
        profileImageVersion += 1
    }
}
