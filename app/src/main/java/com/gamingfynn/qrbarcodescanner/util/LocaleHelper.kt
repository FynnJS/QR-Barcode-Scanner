package com.gamingfynn.qrbarcodescanner.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleHelper {
    fun applyLocale(languageCode: String) {
        val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(appLocale)
    }

    fun getLocale(): String {
        return AppCompatDelegate.getApplicationLocales().toLanguageTags() ?: "en"
    }
}
