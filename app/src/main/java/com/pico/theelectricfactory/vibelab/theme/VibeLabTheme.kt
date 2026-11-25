package com.pico.theelectricfactory.vibelab.theme

import androidx.annotation.FontRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Typography
import com.pico.theelectricfactory.vibelab.R

/** The app's Latin font. Also used on its own, whatever the language, for the countdown's digits. */
internal val OnestFontFamily = variableFontFamily(R.font.onest)

/**
 * The Chinese font: Noto Sans SC, cut down to the characters the app's strings use (about 80 KB
 * instead of 18 MB). It has Latin letters and digits too, so a Chinese panel uses it throughout.
 * After changing any text, cut it again from the full Noto Sans SC (fontTools' pyftsubset, keeping
 * the weight axis and every name record, which carry its OFL licence), or new characters fall back
 * to the system font.
 */
private val NotoSansScFontFamily = variableFontFamily(R.font.noto_sans_sc)

/** All nine weights of a variable font with a weight axis. */
private fun variableFontFamily(@FontRes resId: Int): FontFamily =
    FontFamily(
        weightVariant(resId, FontWeight.Thin, 100),
        weightVariant(resId, FontWeight.ExtraLight, 200),
        weightVariant(resId, FontWeight.Light, 300),
        weightVariant(resId, FontWeight.Normal, 400),
        weightVariant(resId, FontWeight.Medium, 500),
        weightVariant(resId, FontWeight.SemiBold, 600),
        weightVariant(resId, FontWeight.Bold, 700),
        weightVariant(resId, FontWeight.ExtraBold, 800),
        weightVariant(resId, FontWeight.Black, 900),
    )

@OptIn(ExperimentalTextApi::class)
private fun weightVariant(@FontRes resId: Int, weight: FontWeight, wght: Int): Font =
    Font(
        resId = resId,
        weight = weight,
        variationSettings = FontVariation.Settings(FontVariation.weight(wght)),
    )

@Composable
fun VibeLabTheme(content: @Composable () -> Unit) {
    PicoTheme(
        colorScheme =
            PicoTheme.colorScheme.copy(
                labelPrimary = PicoTheme.colorScheme.labelPrimaryLight,
                labelSecondary = PicoTheme.colorScheme.labelPrimaryLight.copy(alpha = 0.80f),
            ),
        typography = PicoTheme.typography.withFontFamily(OnestFontFamily),
        content = content,
    )
}

/**
 * Swaps the typography to Chinese for everything inside when [chinese] is true, and changes nothing
 * otherwise. Each panel is its own composition, so each wraps its content in this.
 *
 * Chinese text gets the Chinese font, no letter spacing (the tracking that suits Latin capitals
 * breaks up Chinese characters), and the reading sizes — the body styles — one step up: a Chinese
 * character packs far more detail into the same height as a Latin letter, and at the small sizes it
 * blurs on a headset first. Titles and headlines are big enough already and keep their size.
 */
@Composable
fun ChineseTypography(chinese: Boolean, content: @Composable () -> Unit) {
    if (!chinese) {
        content()
        return
    }
    PicoTheme(
        colorScheme = PicoTheme.colorScheme,
        typography = PicoTheme.typography.forChinese(),
        content = content,
    )
}

private fun Typography.forChinese(): Typography =
    copy(
        bodyLarge = bodyLarge.chinese(CHINESE_BODY_STEP),
        bodyLargeMultiline = bodyLargeMultiline.chinese(CHINESE_BODY_STEP),
        bodyMedium = bodyMedium.chinese(CHINESE_BODY_STEP),
        bodyMediumMultiline = bodyMediumMultiline.chinese(CHINESE_BODY_STEP),
        bodySmall = bodySmall.chinese(CHINESE_BODY_STEP),
        bodyTiny = bodyTiny.chinese(CHINESE_BODY_STEP),
        displayLarge = displayLarge.chinese(),
        displayMedium = displayMedium.chinese(),
        displaySmall = displaySmall.chinese(),
        headlineLarge = headlineLarge.chinese(),
        headlineMedium = headlineMedium.chinese(),
        headlineSmall = headlineSmall.chinese(),
        labelLarge = labelLarge.chinese(CHINESE_BODY_STEP),
        labelMedium = labelMedium.chinese(CHINESE_BODY_STEP),
        labelSmall = labelSmall.chinese(CHINESE_BODY_STEP),
        titleLarge = titleLarge.chinese(),
        titleMedium = titleMedium.chinese(),
        titleSmall = titleSmall.chinese(),
    )

private fun TextStyle.chinese(sizeStep: Float = 0f): TextStyle =
    copy(
        fontFamily = NotoSansScFontFamily,
        letterSpacing = 0.sp,
        fontSize = if (sizeStep != 0f && fontSize.isSp) (fontSize.value + sizeStep).sp else fontSize,
    )

/** How many sp the reading sizes grow by in Chinese. */
private const val CHINESE_BODY_STEP = 1f

private fun Typography.withFontFamily(fontFamily: FontFamily): Typography =
    copy(
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyLargeMultiline = bodyLargeMultiline.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodyMediumMultiline = bodyMediumMultiline.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        bodyTiny = bodyTiny.copy(fontFamily = fontFamily),
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
    )
