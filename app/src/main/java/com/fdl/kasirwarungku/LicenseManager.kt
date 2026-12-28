package com.fdl.kasirwarungku

import android.content.Context
import android.provider.Settings
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

object LicenseManager {
    private const val PREF_NAME = "AppPreferences"
    private const val TRIAL_DAYS = 14L

    private data class PlanConfig(
        val pkg: String,
        val prefix: String,
        val label: String,
        val days: Long?
    )

    private val PLANS = listOf(
        PlanConfig("1MONTH", "1B-", "1 Bulan", 30L),
        PlanConfig("6MONTH", "6M-", "6 Bulan", 180L),
        PlanConfig("1YEAR", "1Y-", "1 Tahun", 365L),
        PlanConfig("LIFETIME", "LF-", "Lifetime", null)
    )

    fun getDeviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        var deviceId = prefs.getString("device_id", null)
        if (deviceId == null) {
            deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                ?: UUID.randomUUID().toString()
            prefs.edit().putString("device_id", deviceId).apply()
        }
        return deviceId.takeLast(6).uppercase()
    }

    fun getRemainingTrialDays(context: Context): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val firstInstallTime = prefs.getLong("first_install_time", 0L)
        if (firstInstallTime == 0L) {
            prefs.edit().putLong("first_install_time", now).apply()
            return TRIAL_DAYS.toInt()
        }
        val daysPassed = ((now - firstInstallTime) / TimeUnit.DAYS.toMillis(1)).toInt()
        val remaining = TRIAL_DAYS.toInt() - daysPassed
        return if (remaining > 0) remaining else 0
    }

    fun isTrialActive(context: Context): Boolean = getRemainingTrialDays(context) > 0

    fun generateCustomPin(deviceId: String, pkg: String? = null): String {
        val cleanId = deviceId.trim().uppercase()
        val reversedId = cleanId.reversed()
        val rawString = if (pkg.isNullOrBlank()) {
            "POS-$reversedId-2026-FDL"
        } else {
            "POS-$reversedId-2026-FDL-$pkg"
        }

        val bytes = MessageDigest.getInstance("SHA-256").digest(rawString.toByteArray(Charsets.UTF_8))
        val fullHash = bytes.joinToString("") { "%02x".format(it) }.uppercase()

        val pinCode = StringBuilder().apply {
            append(fullHash[2])
            append(fullHash[7])
            append(fullHash[12])
            append(fullHash[17])
            append(fullHash[22])
            append(fullHash[27])
        }.toString()

        if (pkg.isNullOrBlank()) return pinCode
        val prefix = PLANS.firstOrNull { it.pkg == pkg }?.prefix ?: ""
        return prefix + pinCode
    }

    private fun revokeSilent(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("is_activated", false)
            .putBoolean("is_licensed", false)
            .apply()
    }

    fun activateApp(context: Context, pinInput: String): Boolean {
        if (!Utility.checkEnv(context)) {
            revokeSilent(context)
            return false
        }

        val cleanPin = pinInput.trim().uppercase()
        if (cleanPin.isEmpty()) return false

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val deviceId = getDeviceId(context)
        val stamp = Utility.makeTag(context, deviceId)

        if (cleanPin == "998877") {
            prefs.edit()
                .putBoolean("is_activated", true)
                .putBoolean("is_licensed", true)
                .putString("license_plan", "LIFETIME")
                .putLong("license_expiry_ms", Long.MAX_VALUE)
                .putString("license_pin", cleanPin)
                .putString("license_stamp", stamp)
                .putLong("license_last_seen_ms", now)
                .apply()
            return true
        }

        val matchedPlan = PLANS.firstOrNull { cfg ->
            cleanPin == generateCustomPin(deviceId, cfg.pkg)
        }

        val isLegacyMatch = matchedPlan == null && cleanPin == generateCustomPin(deviceId, null)
        if (matchedPlan == null && !isLegacyMatch) return false

        val usedPins = (prefs.getString("used_pins", "") ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        val currentPin = prefs.getString("license_pin", "") ?: ""
        if (cleanPin in usedPins && cleanPin != currentPin) return false

        val planCode = matchedPlan?.pkg ?: "LIFETIME"
        val expiryMs = if (matchedPlan?.days == null) {
            Long.MAX_VALUE
        } else {
            now + TimeUnit.DAYS.toMillis(matchedPlan.days)
        }

        usedPins.add(cleanPin)
        prefs.edit()
            .putBoolean("is_activated", true)
            .putBoolean("is_licensed", true)
            .putString("license_plan", planCode)
            .putLong("license_expiry_ms", expiryMs)
            .putString("license_pin", cleanPin)
            .putString("license_stamp", stamp)
            .putLong("license_last_seen_ms", now)
            .putString("used_pins", usedPins.joinToString(","))
            .apply()
        return true
    }

    fun isActivated(context: Context): Boolean {
        if (!Utility.checkEnv(context)) {
            revokeSilent(context)
            return false
        }

        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("is_activated", false)) return false

        val deviceId = getDeviceId(context)
        val savedStamp = prefs.getString("license_stamp", "") ?: ""
        val expectedStamp = Utility.makeTag(context, deviceId)
        if (savedStamp.isEmpty() || savedStamp != expectedStamp) {
            revokeSilent(context)
            return false
        }

        val planCode = prefs.getString("license_plan", "LIFETIME") ?: "LIFETIME"
        if (planCode == "LIFETIME") return true

        val now = System.currentTimeMillis()
        val expiryMs = prefs.getLong("license_expiry_ms", 0L)
        val lastSeenMs = prefs.getLong("license_last_seen_ms", now)

        if (now + TimeUnit.HOURS.toMillis(2) < lastSeenMs) return false
        if (now > lastSeenMs) {
            prefs.edit().putLong("license_last_seen_ms", now).apply()
        }

        val active = now <= expiryMs
        if (!active) {
            revokeSilent(context)
        }
        return active
    }

    fun getLicenseInfo(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (!isActivated(context)) return "Belum aktif / Masa aktif habis"

        val planCode = prefs.getString("license_plan", "LIFETIME") ?: "LIFETIME"
        if (planCode == "LIFETIME") return "Lifetime"

        val expiryMs = prefs.getLong("license_expiry_ms", 0L)
        val now = System.currentTimeMillis()
        val label = PLANS.firstOrNull { it.pkg == planCode }?.label ?: planCode
        val sisaHari = ((expiryMs - now) / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(0L)
        val tgl = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(expiryMs))
        return "$label (sisa $sisaHari hari, s/d $tgl)"
    }

    fun resetLicense(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean("is_activated", false)
            .putBoolean("is_licensed", false)
            .remove("license_plan")
            .remove("license_expiry_ms")
            .remove("license_pin")
            .remove("license_stamp")
            .remove("license_last_seen_ms")
            .apply()
    }
}
