package org.mirrorlibrary.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableFloatStateOf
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

    var readerSize by mutableIntStateOf(prefs.getInt("r_size", 19))
        private set
    var readerLine by mutableFloatStateOf(prefs.getFloat("r_line", 1.55f))
        private set
    var readerFont by mutableStateOf(prefs.getString("r_font", "serif") ?: "serif")
        private set
    var readerBg by mutableStateOf(prefs.getString("r_bg", "theme") ?: "theme")
        private set
    var readerMargin by mutableIntStateOf(prefs.getInt("r_margin", 20))
        private set

    fun updateReader(
        size: Int = readerSize,
        line: Float = readerLine,
        font: String = readerFont,
        bg: String = readerBg,
        margin: Int = readerMargin,
    ) {
        readerSize = size
        readerLine = line
        readerFont = font
        readerBg = bg
        readerMargin = margin
        prefs.edit().putInt("r_size", size).putFloat("r_line", line).putString("r_font", font)
            .putString("r_bg", bg).putInt("r_margin", margin).apply()
    }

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

    private val display = mutableStateMapOf<String, Boolean>().apply {
        for ((key, _, def) in displayOptions) put(key, prefs.getBoolean("show_$key", def))
    }

    fun displayOn(key: String): Boolean = display[key] ?: true

    fun updateDisplay(key: String, value: Boolean) {
        display[key] = value
        prefs.edit().putBoolean("show_$key", value).apply()
    }

    companion object {
        /** key, label, default */
        val displayOptions: List<Triple<String, String, Boolean>> = listOf(
            Triple("cover", "Cover", true),
            Triple("author", "Author", true),
            Triple("summary", "Summary", false),
            Triple("category", "Category", false),
            Triple("progress", "Reading progress", true),
            Triple("format", "File type", false),
            Triple("grid", "Grid view (off = list)", true),
        )
    }
}
