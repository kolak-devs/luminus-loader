package com.luminus.dsuloaderres.localization

import java.util.Locale

enum class AppLanguage(val preferenceValue: String) {
    AUTO("auto"),
    PORTUGUESE("pt"),
    ENGLISH("en"),
    SPANISH("es"),
    INDONESIAN("id"),
}

object LanguageResolver {
    fun resolve(preference: String?, systemLanguage: String = Locale.getDefault().language): String {
        when (preference?.lowercase(Locale.ROOT)) {
            "pt", "en", "es", "id" -> return preference.lowercase(Locale.ROOT)
        }
        return when (systemLanguage.lowercase(Locale.ROOT).substringBefore('-').substringBefore('_')) {
            "en" -> "en"
            "es" -> "es"
            "pt" -> "pt"
            "id", "in" -> "id"
            else -> "en"
        }
    }
}
