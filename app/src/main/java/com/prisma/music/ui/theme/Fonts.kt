package com.prisma.music.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.prisma.music.R

/**
 * Categorías visibles en Ajustes > Apariencia > Fuente.
 * El `label` se muestra agrupando la lista.
 */
enum class FontCategory(val label: String) {
    MODERNAS("Modernas"),
    ELEGANTES("Elegantes"),
    REDONDEADAS("Redondeadas"),
    TITULOS("Títulos"),
    MANUSCRITAS("Manuscritas"),
    TECNOLOGICAS("Tecnológicas")
}

/** Una fuente seleccionable por el usuario. */
class AppFont(
    val id: String,
    val displayName: String,
    val category: FontCategory,
    val family: FontFamily
)

/**
 * Catálogo de fuentes de la app. Los `.ttf` viven en `res/font/` con el
 * patrón `<base>_regular.ttf` y (si aplica) `<base>_bold.ttf`.
 *
 * `system` va al inicio de `all` y es el valor por defecto.
 */
object AppFonts {

    val system = AppFont(
        id = "sistema",
        displayName = "Sistema (predeterminada)",
        category = FontCategory.MODERNAS,
        family = FontFamily.Default
    )

    /** Construye una `FontFamily` con o sin variante bold. */
    private fun f(regular: Int, bold: Int? = null): FontFamily =
        if (bold != null) {
            FontFamily(
                Font(regular, FontWeight.Normal),
                Font(bold, FontWeight.Bold)
            )
        } else {
            FontFamily(Font(regular, FontWeight.Normal))
        }

    private val modernas: List<AppFont> = listOf(
        AppFont("poppins", "Poppins", FontCategory.MODERNAS, f(R.font.poppins_regular, R.font.poppins_bold)),
        AppFont("montserrat", "Montserrat", FontCategory.MODERNAS, f(R.font.montserrat_regular, R.font.montserrat_bold)),
        AppFont("inter", "Inter", FontCategory.MODERNAS, f(R.font.inter_regular, R.font.inter_bold)),
        AppFont("lato", "Lato", FontCategory.MODERNAS, f(R.font.lato_regular, R.font.lato_bold)),
        AppFont("raleway", "Raleway", FontCategory.MODERNAS, f(R.font.raleway_regular, R.font.raleway_bold)),
        AppFont("work_sans", "Work Sans", FontCategory.MODERNAS, f(R.font.work_sans_regular, R.font.work_sans_bold)),
        AppFont("dm_sans", "DM Sans", FontCategory.MODERNAS, f(R.font.dm_sans_regular, R.font.dm_sans_bold)),
        AppFont("manrope", "Manrope", FontCategory.MODERNAS, f(R.font.manrope_regular, R.font.manrope_bold)),
        AppFont("outfit", "Outfit", FontCategory.MODERNAS, f(R.font.outfit_regular, R.font.outfit_bold)),
        AppFont("sora", "Sora", FontCategory.MODERNAS, f(R.font.sora_regular, R.font.sora_bold)),
        AppFont("urbanist", "Urbanist", FontCategory.MODERNAS, f(R.font.urbanist_regular, R.font.urbanist_bold)),
        AppFont("lexend", "Lexend", FontCategory.MODERNAS, f(R.font.lexend_regular, R.font.lexend_bold)),
        AppFont("plus_jakarta_sans", "Plus Jakarta Sans", FontCategory.MODERNAS, f(R.font.plus_jakarta_sans_regular, R.font.plus_jakarta_sans_bold)),
        AppFont("open_sans", "Open Sans", FontCategory.MODERNAS, f(R.font.open_sans_regular, R.font.open_sans_bold))
    )

    private val elegantes: List<AppFont> = listOf(
        AppFont("playfair_display", "Playfair Display", FontCategory.ELEGANTES, f(R.font.playfair_display_regular, R.font.playfair_display_bold)),
        AppFont("lora", "Lora", FontCategory.ELEGANTES, f(R.font.lora_regular, R.font.lora_bold)),
        AppFont("cinzel", "Cinzel", FontCategory.ELEGANTES, f(R.font.cinzel_regular, R.font.cinzel_bold)),
        AppFont("cormorant_garamond", "Cormorant Garamond", FontCategory.ELEGANTES, f(R.font.cormorant_garamond_regular, R.font.cormorant_garamond_bold)),
        AppFont("libre_baskerville", "Libre Baskerville", FontCategory.ELEGANTES, f(R.font.libre_baskerville_regular, R.font.libre_baskerville_bold)),
        AppFont("dm_serif_display", "DM Serif Display", FontCategory.ELEGANTES, f(R.font.dm_serif_display_regular)),
        AppFont("crimson_text", "Crimson Text", FontCategory.ELEGANTES, f(R.font.crimson_text_regular, R.font.crimson_text_bold))
    )

    private val redondeadas: List<AppFont> = listOf(
        AppFont("nunito", "Nunito", FontCategory.REDONDEADAS, f(R.font.nunito_regular, R.font.nunito_bold)),
        AppFont("quicksand", "Quicksand", FontCategory.REDONDEADAS, f(R.font.quicksand_regular, R.font.quicksand_bold)),
        AppFont("comfortaa", "Comfortaa", FontCategory.REDONDEADAS, f(R.font.comfortaa_regular, R.font.comfortaa_bold)),
        AppFont("varela_round", "Varela Round", FontCategory.REDONDEADAS, f(R.font.varela_round_regular)),
        AppFont("fredoka", "Fredoka", FontCategory.REDONDEADAS, f(R.font.fredoka_regular, R.font.fredoka_bold)),
        AppFont("baloo_2", "Baloo 2", FontCategory.REDONDEADAS, f(R.font.baloo_2_regular, R.font.baloo_2_bold)),
        AppFont("rubik", "Rubik", FontCategory.REDONDEADAS, f(R.font.rubik_regular, R.font.rubik_bold)),
        AppFont("mulish", "Mulish", FontCategory.REDONDEADAS, f(R.font.mulish_regular, R.font.mulish_bold))
    )

    private val titulos: List<AppFont> = listOf(
        AppFont("oswald", "Oswald", FontCategory.TITULOS, f(R.font.oswald_regular, R.font.oswald_bold)),
        AppFont("bebas_neue", "Bebas Neue", FontCategory.TITULOS, f(R.font.bebas_neue_regular)),
        AppFont("anton", "Anton", FontCategory.TITULOS, f(R.font.anton_regular)),
        AppFont("abril_fatface", "Abril Fatface", FontCategory.TITULOS, f(R.font.abril_fatface_regular)),
        AppFont("archivo_black", "Archivo Black", FontCategory.TITULOS, f(R.font.archivo_black_regular)),
        AppFont("righteous", "Righteous", FontCategory.TITULOS, f(R.font.righteous_regular)),
        AppFont("bungee", "Bungee", FontCategory.TITULOS, f(R.font.bungee_regular)),
        AppFont("staatliches", "Staatliches", FontCategory.TITULOS, f(R.font.staatliches_regular))
    )

    private val manuscritas: List<AppFont> = listOf(
        AppFont("pacifico", "Pacifico", FontCategory.MANUSCRITAS, f(R.font.pacifico_regular)),
        AppFont("dancing_script", "Dancing Script", FontCategory.MANUSCRITAS, f(R.font.dancing_script_regular, R.font.dancing_script_bold)),
        AppFont("caveat", "Caveat", FontCategory.MANUSCRITAS, f(R.font.caveat_regular, R.font.caveat_bold)),
        AppFont("lobster", "Lobster", FontCategory.MANUSCRITAS, f(R.font.lobster_regular)),
        AppFont("kaushan_script", "Kaushan Script", FontCategory.MANUSCRITAS, f(R.font.kaushan_script_regular)),
        AppFont("great_vibes", "Great Vibes", FontCategory.MANUSCRITAS, f(R.font.great_vibes_regular))
    )

    private val tecnologias: List<AppFont> = listOf(
        AppFont("orbitron", "Orbitron", FontCategory.TECNOLOGICAS, f(R.font.orbitron_regular, R.font.orbitron_bold)),
        AppFont("space_grotesk", "Space Grotesk", FontCategory.TECNOLOGICAS, f(R.font.space_grotesk_regular, R.font.space_grotesk_bold)),
        AppFont("jetbrains_mono", "JetBrains Mono", FontCategory.TECNOLOGICAS, f(R.font.jetbrains_mono_regular, R.font.jetbrains_mono_bold)),
        AppFont("exo_2", "Exo 2", FontCategory.TECNOLOGICAS, f(R.font.exo_2_regular, R.font.exo_2_bold)),
        AppFont("audiowide", "Audiowide", FontCategory.TECNOLOGICAS, f(R.font.audiowide_regular)),
        AppFont("rajdhani", "Rajdhani", FontCategory.TECNOLOGICAS, f(R.font.rajdhani_regular, R.font.rajdhani_bold)),
        AppFont("michroma", "Michroma", FontCategory.TECNOLOGICAS, f(R.font.michroma_regular)),
        AppFont("russo_one", "Russo One", FontCategory.TECNOLOGICAS, f(R.font.russo_one_regular))
    )

    /** Sistema primero, luego las 51 fuentes agrupadas por categoría. */
    val all: List<AppFont> =
        listOf(system) + modernas + elegantes + redondeadas + titulos + manuscritas + tecnologias

    /** Devuelve la fuente pedida o la del sistema si no existe. */
    fun byId(id: String): AppFont = all.firstOrNull { it.id == id } ?: system
}

/**
 * Tipografía Material3 con la familia indicada en los 15 estilos.
 * Se pasa a `MaterialTheme(typography = ...)`.
 */
fun appTypography(family: FontFamily): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family)
    )
}