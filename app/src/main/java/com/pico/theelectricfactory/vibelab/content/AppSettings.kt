package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.pico.theelectricfactory.vibelab.R

/**
 * The 3D timer models the user can pick from.
 *
 * [nodePrefix] is how the model's node in the scene authored in Spatial Editor (`MyScene.usda`) starts:
 * the model is the node whose name begins with it. Matching the start and not the whole name is
 * deliberate, so a new version of a model — `Pumpkin_Timer_v2`, then `_v3` — needs no change here. It
 * is the contract with the scene: renaming the nodes so they no longer start this way breaks it. Each model carries its
 * own dial (see [TimerDial]), so they are looked up by this node first and then searched for their parts.
 *
 * [accent] is the colour of the glows and selections while this model is showing.
 */
internal enum class TimerModelChoice(
    @StringRes val labelRes: Int,
    val nodePrefix: String,
    @DrawableRes val thumbnail: Int,
    val accent: AccentColors,
) {
    Tomato(R.string.model_tomato, "Tomato", R.drawable.img_model_tomato, TomatoAccent),
    Pumpkin(R.string.model_pumpkin, "Pumpkin", R.drawable.img_model_pumpkin, PumpkinAccent),
    Egg(R.string.model_egg, "Egg", R.drawable.img_model_egg, EggAccent),
}

/**
 * What the user chose and where the UI is — shared by the panels, the chip and the 3D scene.
 *
 * The model, the alarm sound, the language and whether the Customize panel is open are saved as they
 * change, so they are the same next session; there is no Save button. Whether the UI is hidden (minimal mode) is not
 * saved: the app always starts with its panels showing.
 */
internal class AppSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var model by mutableStateOf(readModel())
        private set

    var soundIndex by mutableIntStateOf(prefs.getInt(KEY_SOUND, 0).coerceIn(ALARM_SOUNDS.indices))
        private set

    var customizeOpen by mutableStateOf(prefs.getBoolean(KEY_CUSTOMIZE_OPEN, true))
        private set

    /**
     * The language the user picked, or null if they never did — then the app follows the device
     * ([AppLanguage.ofDevice]). Read [language] for the one to show.
     */
    private var chosenLanguage by mutableStateOf(readLanguage())

    /** The language the interface is shown in. */
    val language: AppLanguage
        get() = chosenLanguage ?: AppLanguage.ofDevice()

    /** The intro card ("What is a Pomodoro?") has been closed; it stays closed until the info button reopens it. */
    var introDismissed by mutableStateOf(prefs.getBoolean(KEY_INTRO_DISMISSED, false))
        private set

    /** Minimal mode: both panels hidden, only the 3D timer and the chip showing. */
    var uiHidden by mutableStateOf(false)
        private set

    fun selectModel(choice: TimerModelChoice) {
        model = choice
        prefs.edit().putString(KEY_MODEL, choice.name).apply()
    }

    fun selectSound(index: Int) {
        soundIndex = index.coerceIn(ALARM_SOUNDS.indices)
        prefs.edit().putInt(KEY_SOUND, soundIndex).apply()
    }

    fun openCustomize(open: Boolean) {
        customizeOpen = open
        prefs.edit().putBoolean(KEY_CUSTOMIZE_OPEN, open).apply()
    }

    fun toggleCustomize() = openCustomize(!customizeOpen)

    fun selectLanguage(language: AppLanguage) {
        chosenLanguage = language
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun hideUi() {
        uiHidden = true
    }

    fun dismissIntro() = changeIntroDismissed(true)

    /** The header's info button: brings the intro card back, or puts it away if it is showing. */
    fun toggleIntro() = changeIntroDismissed(!introDismissed)

    private fun changeIntroDismissed(dismissed: Boolean) {
        introDismissed = dismissed
        prefs.edit().putBoolean(KEY_INTRO_DISMISSED, dismissed).apply()
    }

    fun showUi() {
        uiHidden = false
    }

    private fun readLanguage(): AppLanguage? =
        AppLanguage.entries.firstOrNull { it.name == prefs.getString(KEY_LANGUAGE, null) }

    private fun readModel(): TimerModelChoice =
        TimerModelChoice.entries.firstOrNull { it.name == prefs.getString(KEY_MODEL, null) } ?: TimerModelChoice.Tomato
}

@Composable
internal fun rememberAppSettings(): AppSettings {
    val context = LocalContext.current.applicationContext
    return remember { AppSettings(context) }
}

private const val PREFS_NAME = "pomodoro_settings"
private const val KEY_MODEL = "model"
private const val KEY_SOUND = "sound"
private const val KEY_CUSTOMIZE_OPEN = "customize_open"
private const val KEY_INTRO_DISMISSED = "intro_dismissed"
private const val KEY_LANGUAGE = "language"
