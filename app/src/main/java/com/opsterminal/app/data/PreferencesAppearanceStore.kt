package com.opsterminal.app.data

import android.content.Context
import androidx.core.content.edit
import com.opsterminal.app.ui.theme.Appearance
import com.opsterminal.app.ui.theme.AppearanceStore
import com.opsterminal.app.ui.theme.appearanceFrom
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class PreferencesAppearanceStore @Inject constructor(
    @ApplicationContext context: Context,
) : AppearanceStore {

    private val preferences = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)

    override fun load(): Appearance = appearanceFrom(
        paletteName = preferences.getString(KEY_PALETTE, null),
        styleName = preferences.getString(KEY_STYLE, null),
    )

    override fun save(appearance: Appearance) = preferences.edit {
        putString(KEY_PALETTE, appearance.palette.name)
        putString(KEY_STYLE, appearance.style.name)
    }

    private companion object {
        const val KEY_PALETTE = "palette"
        const val KEY_STYLE = "style"
    }
}