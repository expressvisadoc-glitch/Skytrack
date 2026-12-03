package com.skypass.skytrack.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.skypass.skytrack.R

/** Inter (variable font, SIL Open Font License — assets/licenses/inter-OFL.txt), the typeface of the design */
@OptIn(ExperimentalTextApi::class)
val Inter = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(
            R.font.inter_variable,
            weight = FontWeight(w),
            variationSettings = FontVariation.Settings(FontVariation.weight(w))
        )
    }
)

private fun inter(size: TextUnit, weight: FontWeight, tracking: TextUnit = 0.sp, lineHeight: TextUnit = TextUnit.Unspecified) =
    TextStyle(fontFamily = Inter, fontSize = size, fontWeight = weight, letterSpacing = tracking, lineHeight = lineHeight)

/** Text styles used across the Figma screens (size / weight / tracking as designed) */
object SkyType {
    val clock = inter(46.sp, FontWeight.Bold, (-0.02).em)
    val amount = inter(34.sp, FontWeight.Bold, (-0.02).em)
    val bigNumber = inter(30.sp, FontWeight.Bold, (-0.02).em)
    val screenTitle = inter(26.sp, FontWeight.Bold, (-0.01).em)
    val greetingName = inter(22.sp, FontWeight.Bold, (-0.01).em)
    val number20 = inter(20.sp, FontWeight.Bold)
    val stat = inter(18.sp, FontWeight.Bold)
    val button17 = inter(17.sp, FontWeight.SemiBold)
    val sectionTitle = inter(16.sp, FontWeight.Bold)
    val button16 = inter(16.sp, FontWeight.SemiBold)
    val cardTitle = inter(15.sp, FontWeight.Bold, (-0.01).em)
    val rowTitle = inter(15.sp, FontWeight.SemiBold)
    val body = inter(14.sp, FontWeight.Normal, lineHeight = 20.sp)
    val bodyMedium = inter(14.sp, FontWeight.Medium)
    val button14 = inter(14.sp, FontWeight.SemiBold)
    val subtitle = inter(13.sp, FontWeight.Normal)
    val subtitleMedium = inter(13.sp, FontWeight.Medium, lineHeight = 18.sp)
    val caption = inter(12.sp, FontWeight.Normal, lineHeight = 17.sp)
    val captionMedium = inter(12.sp, FontWeight.Medium)
    val badge = inter(12.sp, FontWeight.SemiBold)
    val tab = inter(10.sp, FontWeight.Medium)
    val micro = inter(10.sp, FontWeight.SemiBold)
}

/** Material components (text fields, dialogs, menus) also use Inter */
val Typography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Inter),
        displayMedium = base.displayMedium.copy(fontFamily = Inter),
        displaySmall = base.displaySmall.copy(fontFamily = Inter),
        headlineLarge = base.headlineLarge.copy(fontFamily = Inter),
        headlineMedium = base.headlineMedium.copy(fontFamily = Inter),
        headlineSmall = base.headlineSmall.copy(fontFamily = Inter),
        titleLarge = base.titleLarge.copy(fontFamily = Inter),
        titleMedium = base.titleMedium.copy(fontFamily = Inter),
        titleSmall = base.titleSmall.copy(fontFamily = Inter),
        bodyLarge = base.bodyLarge.copy(fontFamily = Inter),
        bodyMedium = base.bodyMedium.copy(fontFamily = Inter),
        bodySmall = base.bodySmall.copy(fontFamily = Inter),
        labelLarge = base.labelLarge.copy(fontFamily = Inter),
        labelMedium = base.labelMedium.copy(fontFamily = Inter),
        labelSmall = base.labelSmall.copy(fontFamily = Inter)
    )
}
