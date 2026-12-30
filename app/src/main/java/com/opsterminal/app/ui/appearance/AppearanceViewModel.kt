package com.opsterminal.app.ui.appearance

import androidx.lifecycle.ViewModel
import com.opsterminal.app.ui.theme.Appearance
import com.opsterminal.app.ui.theme.AppearanceStore
import com.opsterminal.app.ui.theme.OpsPalette
import com.opsterminal.app.ui.theme.OpsStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val store: AppearanceStore,
) : ViewModel() {

    private val _appearance = MutableStateFlow(store.load())
    val appearance: StateFlow<Appearance> = _appearance.asStateFlow()

    fun setPalette(palette: OpsPalette) = change(_appearance.value.copy(palette = palette))

    fun setStyle(style: OpsStyle) = change(_appearance.value.copy(style = style))

    private fun change(appearance: Appearance) {
        _appearance.value = appearance
        store.save(appearance)
    }
}