package com.fdl.kasirwarungku

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LocaleHelper {
    fun setLocale(context: Context): Context {
        val locale = Locale.getDefault()
        val langCode = locale.language
        
        // Jika bahasa HP Indonesia, paksa pakai values-id
        val targetLang = if (langCode == "in" || langCode == "id") {
            "id"
        } else {
            "en" // Default ke Inggris untuk bahasa lain
        }
        
        val localeObj = Locale(targetLang)
        Locale.setDefault(localeObj)
        
        val config = Configuration(context.resources.configuration)
        config.setLocale(localeObj)
        
        return context.createConfigurationContext(config)
    }
}