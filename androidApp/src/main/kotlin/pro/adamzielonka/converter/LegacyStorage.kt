package pro.adamzielonka.converter

import android.content.Context
import pro.adamzielonka.converter.core.legacy.LegacyPreferences
import pro.adamzielonka.converter.platform.MAX_IMPORT_BYTES
import java.io.IOException

/**
 * Reads what Unit Converter 1.x stored on the device: one `user_*.json` file per converter
 * in the app's files directory and a few values in the default shared preferences.
 * Nothing is deleted, so the data stays available should the import ever need to be repeated.
 */
internal object LegacyStorage {

    fun read(context: Context): LegacyData? {
        val preferences = try {
            context.getSharedPreferences(context.packageName + "_preferences", Context.MODE_PRIVATE).all
        } catch (_: RuntimeException) {
            emptyMap<String, Any?>()
        }
        val files = context.filesDir.listFiles { file -> file.isFile && file.name.startsWith(USER_FILE_PREFIX) }.orEmpty()
        if (files.isEmpty() && preferences.isEmpty()) return null

        val contents = files.sortedBy { it.name }.mapNotNull { file ->
            try {
                if (file.length() <= MAX_IMPORT_BYTES) file.readText() else null
            } catch (_: IOException) {
                null
            }
        }
        return LegacyData(
            measureFiles = contents,
            preferences = LegacyPreferences(
                theme = preferences[KEY_THEME] as? Int,
                decimalSeparator = preferences[KEY_DECIMAL_SEPARATOR] as? String,
                language = preferences[KEY_LANGUAGE] as? String,
            ),
        )
    }

    private const val USER_FILE_PREFIX = "user_"
    private const val KEY_THEME = "theme"
    private const val KEY_DECIMAL_SEPARATOR = "decimal_separator"
    private const val KEY_LANGUAGE = "language"
}
