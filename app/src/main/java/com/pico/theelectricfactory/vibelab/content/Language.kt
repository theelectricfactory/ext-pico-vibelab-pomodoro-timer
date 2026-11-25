package com.pico.theelectricfactory.vibelab.content

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.pico.theelectricfactory.vibelab.R
import com.pico.theelectricfactory.vibelab.theme.ChineseTypography
import java.util.Locale

/**
 * The languages the interface is translated into. English is the default (`res/values`); Chinese is
 * Simplified Chinese (`res/values-zh`), shown for any Chinese locale. [nameRes] is the language's name
 * in itself, for the picker.
 */
internal enum class AppLanguage(val locale: Locale, @StringRes val nameRes: Int) {
    English(Locale.ENGLISH, R.string.language_english),
    Chinese(Locale.SIMPLIFIED_CHINESE, R.string.language_chinese);

    companion object {
        /** What the app shows before the user picks: Chinese on a Chinese device, English on any other. */
        fun ofDevice(): AppLanguage = if (Locale.getDefault().language == Locale.CHINESE.language) Chinese else English
    }
}

/**
 * Shows everything inside in [language]: its strings, and for Chinese its typography (see
 * [ChineseTypography]). Changing [language] re-renders the content in place, with no restart.
 *
 * It works by handing the content a context and a configuration set to the language's locale, which
 * is what `stringResource` reads from, so the rest of the app keeps using `stringResource` as usual.
 * Only strings and type change: images, 3D assets and audio do not depend on the locale.
 *
 * Each attachment panel is its own composition, so each wraps its content in this.
 */
@Composable
internal fun ProvideLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val configuration =
        remember(baseConfiguration, language) {
            Configuration(baseConfiguration).apply { setLocale(language.locale) }
        }
    val context = remember(baseContext, configuration) { baseContext.createConfigurationContext(configuration) }
    CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides configuration) {
        ChineseTypography(chinese = language == AppLanguage.Chinese, content = content)
    }
}
