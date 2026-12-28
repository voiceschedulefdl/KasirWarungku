package com.fdl.kasirwarungku

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest
import java.util.Locale

object Utility {

    private const val tagA = "com.fdl.kasirwarungku"
    private const val k1 = 0x3D

    private val tbl = intArrayOf(
        187, 73, 217, 134, 49, 250, 128, 32, 31, 69, 98, 250, 81, 214, 210, 200,
        151, 232, 240, 217, 29, 92, 165, 29, 205, 89, 249, 108, 121, 90, 231, 201
    )

    private fun mix(src: String): IntArray {
        val v = src.trim().uppercase(Locale.ROOT)
        if (v.length != 64) return intArrayOf()
        return IntArray(32) { i ->
            val n = v.substring(i * 2, i * 2 + 2).toInt(16)
            val m = ((n * 7 + 19 + (i % 11)) % 251)
            (m xor k1) + (i * 13)
        }
    }

    fun readDigest(ctx: Context): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ctx.packageManager.getPackageInfo(
                    ctx.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
            } else {
                @Suppress("DEPRECATION")
                ctx.packageManager.getPackageInfo(
                    ctx.packageName,
                    PackageManager.GET_SIGNATURES
                )
            }

            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val s = info.signingInfo ?: return ""
                val list = if (s.hasMultipleSigners()) s.apkContentsSigners else s.signingCertificateHistory
                list?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            } ?: return ""

            MessageDigest.getInstance("SHA-256").digest(raw)
                .joinToString("") { "%02x".format(it) }
                .uppercase(Locale.ROOT)
        } catch (_: Exception) {
            ""
        }
    }

    fun checkEnv(ctx: Context): Boolean {
        if (ctx.packageName != tagA) return false
        val cur = readDigest(ctx)
        if (cur.length != 64) return false
        val out = mix(cur)
        return out.isNotEmpty() && out.contentEquals(tbl)
    }

    fun makeTag(ctx: Context, id: String): String {
        val cert = readDigest(ctx)
        val raw = "${ctx.packageName}|$cert|${id.trim().uppercase(Locale.ROOT)}"
        return MessageDigest.getInstance("SHA-256")
            .digest(raw.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .uppercase(Locale.ROOT)
    }
}
