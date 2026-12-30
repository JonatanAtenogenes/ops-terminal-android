package com.opsterminal.app.ui.theme

/** The colors of the app. The style decides letters, shapes and layout. */
enum class OpsPalette(
    val label: String,
    private val clean: OpsColors,
    private val terminal: OpsColors,
    val isLight: Boolean = false,
) {
    Phosphor("Phosphor", PhosphorClean, PhosphorTerminal),
    Mojave("Mojave", MojaveClean, MojaveTerminal),
    Lcd("LCD (light)", LcdClean, LcdTerminal, isLight = true),
    Bone("Bone", BoneClean, BoneTerminal);

    fun colors(style: OpsStyle): OpsColors = when (style) {
        OpsStyle.Clean -> clean
        OpsStyle.Terminal -> terminal
    }
}

data class Appearance(
    val palette: OpsPalette = OpsPalette.Mojave,
    val style: OpsStyle = OpsStyle.Clean,
)

/** A missing or unknown name falls back to the default. */
fun appearanceFrom(paletteName: String?, styleName: String?): Appearance {
    val default = Appearance()
    return Appearance(
        palette = OpsPalette.entries.find { it.name == paletteName } ?: default.palette,
        style = OpsStyle.entries.find { it.name == styleName } ?: default.style,
    )
}

interface AppearanceStore {
    fun load(): Appearance
    fun save(appearance: Appearance)
}