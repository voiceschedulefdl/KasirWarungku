package com.fdl.kasirwarungku

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

object CurrencyHelper {

    private val idrFormat: NumberFormat by lazy {
        NumberFormat.getInstance(Locale.forLanguageTag("id-ID")).apply {
            maximumFractionDigits = 0
        }
    }

    private val usdFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            currency = Currency.getInstance("USD")
            maximumFractionDigits = 0
        }
    }

    private val eurFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-ES")).apply {
            currency = Currency.getInstance("EUR")
            maximumFractionDigits = 0
        }
    }

    private val jpyFormat: NumberFormat by lazy {
        NumberFormat.getInstance(Locale.JAPAN).apply {
            maximumFractionDigits = 0
        }
    }

    private val sarFormat: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(Locale.forLanguageTag("ar-SA")).apply {
            currency = Currency.getInstance("SAR")
            maximumFractionDigits = 0
        }
    }

    fun formatAuto(amount: Int): String = format(amount, Locale.getDefault())

    fun format(amount: Int, locale: Locale): String {
        return when (locale.language.lowercase(Locale.ROOT)) {
            "in", "id" -> "Rp ${idrFormat.format(amount)}"
            "es" -> eurFormat.format(amount)
            "en" -> usdFormat.format(amount)
            "ja" -> "¥${jpyFormat.format(amount)}"
            "ar" -> sarFormat.format(amount)
            else -> usdFormat.format(amount)
        }
    }
}
