package com.example.core.i18n

import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    AR("ar", true),
    EN("en", false);

    companion object {
        fun fromCode(code: String): AppLanguage = entries.firstOrNull { it.code == code } ?: AR
    }
}

enum class AppThemeMode(val code: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromCode(code: String): AppThemeMode = entries.firstOrNull { it.code == code } ?: DARK
    }
}

val LocalAppStrings = compositionLocalOf { ArabicStrings }
val LocalAppLanguage = compositionLocalOf { AppLanguage.AR }
