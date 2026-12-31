package com.gamingfynn.qrbarcodescanner.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleHelper {
    const val SYSTEM_LANGUAGE = "system"

    fun applyLocale(languageCode: String) {
        val appLocale: LocaleListCompat = if (languageCode.isBlank() || languageCode == SYSTEM_LANGUAGE) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(languageCode)
        }
        AppCompatDelegate.setApplicationLocales(appLocale)
    }

    fun getLocale(): String {
        val languageTags = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        return languageTags.ifBlank { SYSTEM_LANGUAGE }
    }
}
