package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.ui.i18n.AppStrings

data class AppColorPalette(
    val swatch: Color,
    val lightColors: ColorScheme,
    val darkColors: ColorScheme,
    val heroGradient: List<Color>,
    val moodEn: String,
    val moodTa: String,
    val moodHi: String
)

enum class AppColorTheme(val code: String) {
    RED("red"),
    GREEN("green"),
    BLUE("blue"),
    YELLOW("yellow"),
    PURPLE("purple"),
    BROWN("brown"),
    ORANGE("orange"),
    PINK("pink"),
    BLACK("black"),
    GRAY("gray");

    fun label(strings: AppStrings): String = when (this) {
        RED -> strings.colorRed
        GREEN -> strings.colorGreen
        BLUE -> strings.colorBlue
        YELLOW -> strings.colorYellow
        PURPLE -> strings.colorPurple
        BROWN -> strings.colorBrown
        ORANGE -> strings.colorOrange
        PINK -> strings.colorPink
        BLACK -> strings.colorBlack
        GRAY -> strings.colorGray
    }

    fun mood(languageCode: String): String = when (languageCode) {
        "ta" -> palette.moodTa
        "hi" -> palette.moodHi
        else -> palette.moodEn
    }

    val palette: AppColorPalette
        get() = when (this) {
            RED -> RedPalette
            GREEN -> GreenPalette
            BLUE -> BluePalette
            YELLOW -> YellowPalette
            PURPLE -> PurplePalette
            BROWN -> BrownPalette
            ORANGE -> OrangePalette
            PINK -> PinkPalette
            BLACK -> BlackPalette
            GRAY -> GrayPalette
        }

    companion object {
        val DEFAULT = PINK

        fun fromCode(code: String): AppColorTheme =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: DEFAULT
    }
}

val LocalHeroGradient = staticCompositionLocalOf {
    PinkPalette.heroGradient
}

private fun makeLight(
    primary: Color,
    onPrimary: Color = Color.White,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outline: Color,
    outlineVariant: Color
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = Color.White,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onPrimaryContainer,
    tertiary = AmberAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    background = background,
    onBackground = onSurface,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    outline = outline,
    outlineVariant = outlineVariant,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private fun makeDark(
    primary: Color,
    onPrimary: Color,
    primaryContainer: Color,
    onPrimaryContainer: Color,
    secondary: Color,
    secondaryContainer: Color,
    onSecondaryContainer: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outline: Color,
    outlineVariant: Color
): ColorScheme = darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onPrimary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = AmberAccentLight,
    onTertiary = Color(0xFF3A1A00),
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = background,
    onBackground = onSurface,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    outline = outline,
    outlineVariant = outlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val RedPalette = AppColorPalette(
    swatch = Color(0xFFC62828),
    lightColors = makeLight(
        primary = Color(0xFFB71C1C),
        primaryContainer = Color(0xFFFBD5D5),
        onPrimaryContainer = Color(0xFF4A0D0D),
        secondary = Color(0xFFD32F2F),
        secondaryContainer = Color(0xFFFCE2E2),
        background = Color(0xFFF4E4E4),
        surface = Color(0xFFFCF7F7),
        surfaceVariant = Color(0xFFEDD6D6),
        onSurface = Color(0xFF231010),
        onSurfaceVariant = Color(0xFF5A3333),
        outline = Color(0xFF9E6B6B),
        outlineVariant = Color(0xFFD3AFAF)
    ),
    darkColors = makeDark(
        primary = Color(0xFFFCA5A5),
        onPrimary = Color(0xFF450A0A),
        primaryContainer = Color(0xFF7F1D1D),
        onPrimaryContainer = Color(0xFFFEE2E2),
        secondary = Color(0xFFF87171),
        secondaryContainer = Color(0xFF5C1919),
        onSecondaryContainer = Color(0xFFFECACA),
        background = Color(0xFF180C0C),
        surface = Color(0xFF241313),
        surfaceVariant = Color(0xFF341C1C),
        onSurface = Color(0xFFF9EFEF),
        onSurfaceVariant = Color(0xFFCBA5A5),
        outline = Color(0xFF6B3E3E),
        outlineVariant = Color(0xFF472727)
    ),
    heroGradient = listOf(Color(0xFF5A0E14), Color(0xFF991B1B), Color(0xFFC2410C)),
    moodEn = "Energy • Focus",
    moodTa = "ஆற்றல் • கவனம்",
    moodHi = "ऊर्जा • एकाग्रता"
)

private val GreenPalette = AppColorPalette(
    swatch = Color(0xFF15803D),
    lightColors = makeLight(
        primary = Color(0xFF166534),
        primaryContainer = Color(0xFFC8EBD5),
        onPrimaryContainer = Color(0xFF0A301A),
        secondary = Color(0xFF0F766E),
        secondaryContainer = Color(0xFFCDEBE6),
        background = Color(0xFFDEEBE3),
        surface = Color(0xFFF5FAF7),
        surfaceVariant = Color(0xFFCFE2D6),
        onSurface = Color(0xFF0F2117),
        onSurfaceVariant = Color(0xFF314D3D),
        outline = Color(0xFF5C826C),
        outlineVariant = Color(0xFF9CBAA8)
    ),
    darkColors = makeDark(
        primary = Color(0xFF86EFAC),
        onPrimary = Color(0xFF052E16),
        primaryContainer = Color(0xFF14532D),
        onPrimaryContainer = Color(0xFFDCFCE7),
        secondary = Color(0xFF5EEAD4),
        secondaryContainer = Color(0xFF114B4B),
        onSecondaryContainer = Color(0xFFCCFBF1),
        background = Color(0xFF09160E),
        surface = Color(0xFF112419),
        surfaceVariant = Color(0xFF1A3525),
        onSurface = Color(0xFFECF7F0),
        onSurfaceVariant = Color(0xFF98BCA6),
        outline = Color(0xFF376048),
        outlineVariant = Color(0xFF23402F)
    ),
    heroGradient = listOf(Color(0xFF083526), Color(0xFF14532D), Color(0xFF0F766E)),
    moodEn = "Calm • Growth",
    moodTa = "அமைதி • வளர்ச்சி",
    moodHi = "शांति • विकास"
)

private val BluePalette = AppColorPalette(
    swatch = Color(0xFF1D4ED8),
    lightColors = makeLight(
        primary = Color(0xFF1E3A8A),
        primaryContainer = Color(0xFFCADCFE),
        onPrimaryContainer = Color(0xFF0B1F54),
        secondary = Color(0xFF0284C7),
        secondaryContainer = Color(0xFFCEE8F8),
        background = Color(0xFFDCE6F4),
        surface = Color(0xFFF4F8FD),
        surfaceVariant = Color(0xFFCDE0F5),
        onSurface = Color(0xFF0D1B2F),
        onSurfaceVariant = Color(0xFF2E4466),
        outline = Color(0xFF5B769E),
        outlineVariant = Color(0xFF9BB2D1)
    ),
    darkColors = makeDark(
        primary = Color(0xFF93C5FD),
        onPrimary = Color(0xFF0B1F4D),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF7DD3FC),
        secondaryContainer = Color(0xFF0C4A6E),
        onSecondaryContainer = Color(0xFFE0F2FE),
        background = Color(0xFF091221),
        surface = Color(0xFF111F36),
        surfaceVariant = Color(0xFF1B2E4D),
        onSurface = Color(0xFFEFF5FC),
        onSurfaceVariant = Color(0xFF97B0D1),
        outline = Color(0xFF35507A),
        outlineVariant = Color(0xFF233859)
    ),
    heroGradient = listOf(Color(0xFF0B2559), Color(0xFF1E40AF), Color(0xFF0369A1)),
    moodEn = "Trust • Clarity",
    moodTa = "நம்பிக்கை • தெளிவு",
    moodHi = "विश्वास • स्पष्टता"
)

private val YellowPalette = AppColorPalette(
    swatch = Color(0xFFD9A207),
    lightColors = makeLight(
        primary = Color(0xFF8A5A00),
        primaryContainer = Color(0xFFFDE6A0),
        onPrimaryContainer = Color(0xFF3F2600),
        secondary = Color(0xFFB45309),
        secondaryContainer = Color(0xFFFCE2BA),
        background = Color(0xFFF4EED9),
        surface = Color(0xFFFDFAF0),
        surfaceVariant = Color(0xFFECE2BE),
        onSurface = Color(0xFF261C06),
        onSurfaceVariant = Color(0xFF5A4820),
        outline = Color(0xFF9E8444),
        outlineVariant = Color(0xFFD2BE8A)
    ),
    darkColors = makeDark(
        primary = Color(0xFFFCD34D),
        onPrimary = Color(0xFF3A2500),
        primaryContainer = Color(0xFF714A00),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFFBBF24),
        secondaryContainer = Color(0xFF5C3404),
        onSecondaryContainer = Color(0xFFFDE68A),
        background = Color(0xFF171307),
        surface = Color(0xFF231D0C),
        surfaceVariant = Color(0xFF332A12),
        onSurface = Color(0xFFFBF7EB),
        onSurfaceVariant = Color(0xFFCBB987),
        outline = Color(0xFF6B5929),
        outlineVariant = Color(0xFF473A1A)
    ),
    heroGradient = listOf(Color(0xFF5E3B00), Color(0xFF9A6700), Color(0xFFB45309)),
    moodEn = "Warmth • Optimism",
    moodTa = "உற்சாகம் • நம்பிக்கை",
    moodHi = "उत्साह • सकारात्मकता"
)

private val PurplePalette = AppColorPalette(
    swatch = Color(0xFF6D28D9),
    lightColors = makeLight(
        primary = Color(0xFF5B21B6),
        primaryContainer = Color(0xFFE0D4FC),
        onPrimaryContainer = Color(0xFF280D57),
        secondary = Color(0xFF7E22CE),
        secondaryContainer = Color(0xFFEBDCFC),
        background = Color(0xFFE7E1F2),
        surface = Color(0xFFF9F7FC),
        surfaceVariant = Color(0xFFDAD0EB),
        onSurface = Color(0xFF1B102E),
        onSurfaceVariant = Color(0xFF473466),
        outline = Color(0xFF786299),
        outlineVariant = Color(0xFFB3A1CF)
    ),
    darkColors = makeDark(
        primary = Color(0xFFC4B5FD),
        onPrimary = Color(0xFF2E1065),
        primaryContainer = Color(0xFF4C1D95),
        onPrimaryContainer = Color(0xFFEDE9FE),
        secondary = Color(0xFFD8B4FE),
        secondaryContainer = Color(0xFF581C87),
        onSecondaryContainer = Color(0xFFF3E8FF),
        background = Color(0xFF110B1C),
        surface = Color(0xFF1B132C),
        surfaceVariant = Color(0xFF281D40),
        onSurface = Color(0xFFF4F0FA),
        onSurfaceVariant = Color(0xFFB2A1CC),
        outline = Color(0xFF4F3E70),
        outlineVariant = Color(0xFF35284D)
    ),
    heroGradient = listOf(Color(0xFF2E1065), Color(0xFF5B21B6), Color(0xFF7E22CE)),
    moodEn = "Luxury • Depth",
    moodTa = "கற்பனை • சிறப்பு",
    moodHi = "कल्पना • भव्यता"
)

private val BrownPalette = AppColorPalette(
    swatch = Color(0xFF795548),
    lightColors = makeLight(
        primary = Color(0xFF5D4037),
        primaryContainer = Color(0xFFE5D4CB),
        onPrimaryContainer = Color(0xFF2B1A14),
        secondary = Color(0xFF8D6E63),
        secondaryContainer = Color(0xFFEDE0D9),
        background = Color(0xFFEBE2DC),
        surface = Color(0xFFFAF6F3),
        surfaceVariant = Color(0xFFDFD2CA),
        onSurface = Color(0xFF241712),
        onSurfaceVariant = Color(0xFF543C33),
        outline = Color(0xFF8A6E63),
        outlineVariant = Color(0xFFC4ACA1)
    ),
    darkColors = makeDark(
        primary = Color(0xFFD7B7A8),
        onPrimary = Color(0xFF2D1912),
        primaryContainer = Color(0xFF4E342E),
        onPrimaryContainer = Color(0xFFF3E5DC),
        secondary = Color(0xFFBCAAA4),
        secondaryContainer = Color(0xFF3E2723),
        onSecondaryContainer = Color(0xFFEFEBE9),
        background = Color(0xFF160F0D),
        surface = Color(0xFF221815),
        surfaceVariant = Color(0xFF31231E),
        onSurface = Color(0xFFF7F1EE),
        onSurfaceVariant = Color(0xFFC0ABA3),
        outline = Color(0xFF614A42),
        outlineVariant = Color(0xFF42312B)
    ),
    heroGradient = listOf(Color(0xFF352019), Color(0xFF5D4037), Color(0xFF8D5524)),
    moodEn = "Comfort • Warmth",
    moodTa = "உறுதி • அமைதி",
    moodHi = "स्थिरता • सहजता"
)

private val OrangePalette = AppColorPalette(
    swatch = Color(0xFFEA580C),
    lightColors = makeLight(
        primary = Color(0xFFC2410C),
        primaryContainer = Color(0xFFFDD9C2),
        onPrimaryContainer = Color(0xFF4A1804),
        secondary = Color(0xFFEA580C),
        secondaryContainer = Color(0xFFFDE5D4),
        background = Color(0xFFF4E6DC),
        surface = Color(0xFFFCF7F3),
        surfaceVariant = Color(0xFFECDBCF),
        onSurface = Color(0xFF261208),
        onSurfaceVariant = Color(0xFF5F3A26),
        outline = Color(0xFFA07055),
        outlineVariant = Color(0xFFD6B39F)
    ),
    darkColors = makeDark(
        primary = Color(0xFFFDBA74),
        onPrimary = Color(0xFF431407),
        primaryContainer = Color(0xFF7C2D12),
        onPrimaryContainer = Color(0xFFFFEDD5),
        secondary = Color(0xFFFB923C),
        secondaryContainer = Color(0xFF61240C),
        onSecondaryContainer = Color(0xFFFED7AA),
        background = Color(0xFF170D07),
        surface = Color(0xFF24150C),
        surfaceVariant = Color(0xFF331F12),
        onSurface = Color(0xFFFAF1EB),
        onSurfaceVariant = Color(0xFFCFA992),
        outline = Color(0xFF6B432C),
        outlineVariant = Color(0xFF4A2C1B)
    ),
    heroGradient = listOf(Color(0xFF6A1F04), Color(0xFFC2410C), Color(0xFFD97706)),
    moodEn = "Playful • Energy",
    moodTa = "உற்சாகம் • தோழமை",
    moodHi = "उमंग • ऊर्जा"
)

private val PinkPalette = AppColorPalette(
    swatch = Color(0xFFDB2777),
    lightColors = makeLight(
        primary = Color(0xFF9D174D),
        primaryContainer = Color(0xFFFBCFE0),
        onPrimaryContainer = Color(0xFF470922),
        secondary = Color(0xFFBE185D),
        secondaryContainer = Color(0xFFFCE0EC),
        background = Color(0xFFF2E2E9),
        surface = Color(0xFFFCF6F9),
        surfaceVariant = Color(0xFFEAD4DE),
        onSurface = Color(0xFF240D17),
        onSurfaceVariant = Color(0xFF5A3143),
        outline = Color(0xFF99677E),
        outlineVariant = Color(0xFFD0A9BA)
    ),
    darkColors = makeDark(
        primary = Color(0xFFF9A8D4),
        onPrimary = Color(0xFF500724),
        primaryContainer = Color(0xFF831843),
        onPrimaryContainer = Color(0xFFFCE7F3),
        secondary = Color(0xFFF472B6),
        secondaryContainer = Color(0xFF611433),
        onSecondaryContainer = Color(0xFFFBCFE8),
        background = Color(0xFF170B11),
        surface = Color(0xFF24121B),
        surfaceVariant = Color(0xFF341B27),
        onSurface = Color(0xFFFAF0F5),
        onSurfaceVariant = Color(0xFFCB9FB3),
        outline = Color(0xFF6B3E52),
        outlineVariant = Color(0xFF472836)
    ),
    heroGradient = listOf(Color(0xFF500724), Color(0xFF9D174D), Color(0xFFBE185D)),
    moodEn = "Softness • Care",
    moodTa = "மென்மை • அக்கறை",
    moodHi = "सौम्यता • स्नेह"
)

private val BlackPalette = AppColorPalette(
    swatch = Color(0xFF18181B),
    lightColors = makeLight(
        primary = Color(0xFF18181B),
        primaryContainer = Color(0xFFD4D4D8),
        onPrimaryContainer = Color(0xFF09090B),
        secondary = Color(0xFF3F3F46),
        secondaryContainer = Color(0xFFE4E4E7),
        background = Color(0xFFDCDCE0),
        surface = Color(0xFFF5F5F7),
        surfaceVariant = Color(0xFFCFCFD5),
        onSurface = Color(0xFF0A0A0C),
        onSurfaceVariant = Color(0xFF34343A),
        outline = Color(0xFF63636B),
        outlineVariant = Color(0xFFA0A0A9)
    ),
    darkColors = makeDark(
        primary = Color(0xFFE4E4E7),
        onPrimary = Color(0xFF09090B),
        primaryContainer = Color(0xFF27272A),
        onPrimaryContainer = Color(0xFFFAFAFA),
        secondary = Color(0xFFA1A1AA),
        secondaryContainer = Color(0xFF1F1F23),
        onSecondaryContainer = Color(0xFFE4E4E7),
        background = Color(0xFF050506),
        surface = Color(0xFF111114),
        surfaceVariant = Color(0xFF1D1D22),
        onSurface = Color(0xFFF4F4F5),
        onSurfaceVariant = Color(0xFFA1A1AA),
        outline = Color(0xFF3F3F46),
        outlineVariant = Color(0xFF27272A)
    ),
    heroGradient = listOf(Color(0xFF09090B), Color(0xFF27272A), Color(0xFF3F3F46)),
    moodEn = "Power • Luxury",
    moodTa = "வலிமை • நவீனம்",
    moodHi = "शक्ति • प्रतिष्ठा"
)

private val GrayPalette = AppColorPalette(
    swatch = Color(0xFF64748B),
    lightColors = makeLight(
        primary = Color(0xFF334155),
        primaryContainer = Color(0xFFD1DAE5),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF475569),
        secondaryContainer = Color(0xFFE0E6EE),
        background = Color(0xFFDFE4EA),
        surface = Color(0xFFF5F7F9),
        surfaceVariant = Color(0xFFD2DAE3),
        onSurface = Color(0xFF111827),
        onSurfaceVariant = Color(0xFF374151),
        outline = Color(0xFF64748B),
        outlineVariant = Color(0xFFA6B2C0)
    ),
    darkColors = makeDark(
        primary = Color(0xFFCBD5E1),
        onPrimary = Color(0xFF0F172A),
        primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF1F5F9),
        secondary = Color(0xFF94A3B8),
        secondaryContainer = Color(0xFF1E293B),
        onSecondaryContainer = Color(0xFFE2E8F0),
        background = Color(0xFF0E1116),
        surface = Color(0xFF181D25),
        surfaceVariant = Color(0xFF252C38),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF9AA5B4),
        outline = Color(0xFF475569),
        outlineVariant = Color(0xFF2E3847)
    ),
    heroGradient = listOf(Color(0xFF1E293B), Color(0xFF334155), Color(0xFF475569)),
    moodEn = "Balance • Calm",
    moodTa = "சமநிலை • அமைதி",
    moodHi = "संतुलन • शांति"
)
