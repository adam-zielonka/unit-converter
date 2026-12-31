package pro.adamzielonka.converter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pro.adamzielonka.converter.platform.SharedPreferencesStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val store = SharedPreferencesStore(getSharedPreferences(STORE_NAME, MODE_PRIVATE))
        val context = applicationContext
        setContent { App(store, legacy = { LegacyStorage.read(context) }) }
    }

    private companion object {
        const val STORE_NAME = "unit-converter"
    }
}
