package pro.adamzielonka.converter.platform

import android.content.ClipData
import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalContext
import java.io.IOException
import java.text.DecimalFormatSymbols
import java.util.Locale

class SharedPreferencesStore(private val preferences: SharedPreferences) : KeyValueStore {
    override fun get(key: String): String? = preferences.getString(key, null)

    override fun set(key: String, value: String?) {
        preferences.edit().apply { if (value == null) remove(key) else putString(key, value) }.apply()
    }
}

actual fun systemDecimalSeparator(): Char = DecimalFormatSymbols.getInstance().decimalSeparator

actual fun systemLanguage(): String = Locale.getDefault().language

actual val dynamicColorAvailable: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
actual fun dynamicColorScheme(dark: Boolean): ColorScheme? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val context = LocalContext.current
    return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
}

@Composable
actual fun rememberFileOpener(onResult: (FileResult) -> Unit): () -> Unit {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) callback.value(readText(context, uri))
    }
    // Some file managers label JSON and YAML files as plain text or as unknown binary data.
    return { launcher.launch(arrayOf("application/json", "application/yaml", "application/x-yaml", "text/*", "application/octet-stream")) }
}

private fun readText(context: Context, uri: Uri): FileResult = try {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (bytes.size() <= MAX_IMPORT_BYTES) {
            val count = stream.read(buffer)
            if (count < 0) break
            bytes.write(buffer, 0, count)
        }
        if (bytes.size() > MAX_IMPORT_BYTES) FileResult.Failed else FileResult.Text(bytes.toString("UTF-8"))
    } ?: FileResult.Failed
} catch (_: IOException) {
    FileResult.Failed
} catch (_: SecurityException) {
    FileResult.Failed
}

@Composable
actual fun rememberFileSaver(onResult: (saved: Boolean) -> Unit): (fileName: String, content: String) -> Unit {
    val context = LocalContext.current
    val callback = rememberUpdatedState(onResult)
    val pending = remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val content = pending.value
        pending.value = null
        if (uri != null && content != null) callback.value(writeText(context, uri, content))
    }
    return { fileName, content ->
        pending.value = content
        launcher.launch(fileName)
    }
}

private fun writeText(context: Context, uri: Uri, content: String): Boolean = try {
    context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray(Charsets.UTF_8)) } != null
} catch (_: IOException) {
    false
} catch (_: SecurityException) {
    false
}

actual fun plainTextClipEntry(text: String): ClipEntry = ClipEntry(ClipData.newPlainText("", text))

@Composable
actual fun PlatformThemeEffect(dark: Boolean, background: Long) {
    val activity = androidx.activity.compose.LocalActivity.current as? androidx.activity.ComponentActivity ?: return
    androidx.compose.runtime.LaunchedEffect(activity, dark) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (dark) {
            androidx.activity.SystemBarStyle.dark(transparent)
        } else {
            androidx.activity.SystemBarStyle.light(transparent, transparent)
        }
        activity.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) =
    androidx.activity.compose.BackHandler(enabled = enabled, onBack = onBack)
