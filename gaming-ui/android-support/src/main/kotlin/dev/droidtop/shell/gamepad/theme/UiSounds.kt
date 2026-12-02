package dev.droidtop.shell.gamepad.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import dev.droidtop.library.settings.CatalogPrefs
import dev.droidtop.library.settings.GamingSettingsCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn

/**
 * Keeps the interface sounds current while the Gaming shell is composed: the bundled set loaded
 * ([EsDeNavigationSounds.attachPack]) and the Navigation sounds volume observed, so a change in Settings or the
 * Audio controls reaches the next cue without a restart. The preference is read off the main thread.
 */
@Composable
fun SoundSync() {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(context) {
        EsDeNavigationSounds.attachPack(context)
        callbackFlow {
            val prefs = CatalogPrefs.prefs(context)
            val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == null || key == GamingSettingsCatalog.ID_NAVIGATION_SOUNDS) trySend(GamingSettingsCatalog.navigationSoundsVolume(context))
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            trySend(GamingSettingsCatalog.navigationSoundsVolume(context))
            awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }.conflate().flowOn(Dispatchers.IO).collect { EsDeNavigationSounds.volume = it / GamingSettingsCatalog.NAVIGATION_SOUNDS_MAX.toFloat() }
    }
}
