package com.alex.gestor3d.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.alex.gestor3d.domain.model.IdiomaApp

object LocaleHelper {
    fun applyLanguage(idioma: IdiomaApp) {
        val localeList = if (idioma == IdiomaApp.SISTEMA || idioma.tag.isBlank()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(idioma.tag)
        }
        AppCompatDelegate.setApplicationLocales(localeList)
    }
}
