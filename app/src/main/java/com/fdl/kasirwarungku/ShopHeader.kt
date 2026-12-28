package com.fdl.kasirwarungku

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val ADMIN_WA_PHONE = "6282226154898"
private const val ADMIN_WA_DISPLAY = "082226154898"

private data class ShopProfile(
    val namaToko: String,
    val nomorWa: String
)

private data class LicenseBadgeUi(
    val label: String,
    val statusTitle: String,
    val detailText: String,
    val bgColor: Color,
    val textColor: Color
)

private fun readShopProfile(context: Context): ShopProfile {
    val defaultName = context.getString(R.string.default_shop_name)
    return try {
        val sharedPref = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        val nama = sharedPref.getString("nama_toko", null)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: defaultName
        val nomor = (sharedPref.getString("nomor_toko", "") ?: "").trim()
        ShopProfile(nama, nomor)
    } catch (_: Exception) {
        ShopProfile(defaultName, "")
    }
}

private fun readLicenseBadge(context: Context): LicenseBadgeUi {
    return try {
        val prefs = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        val active = LicenseManager.isActivated(context)
        val plan = prefs.getString("license_plan", "") ?: ""
        val expiryMs = prefs.getLong("license_expiry_ms", 0L)
        val nowMs = System.currentTimeMillis()

        if (active) {
            if (plan == "LIFETIME" || expiryMs == Long.MAX_VALUE) {
                return LicenseBadgeUi(
                    label = context.getString(R.string.license_lifetime_badge),
                    statusTitle = context.getString(R.string.license_lifetime_title),
                    detailText = context.getString(R.string.license_lifetime_desc),
                    bgColor = Color(0xFF1B5E20).copy(alpha = 0.88f),
                    textColor = Color(0xFFB9F6CA)
                )
            }

            if (expiryMs <= 0L) {
                return LicenseBadgeUi(
                    label = context.getString(R.string.license_active_badge),
                    statusTitle = context.getString(R.string.license_active_title),
                    detailText = context.getString(R.string.license_active_desc_missing_expiry),
                    bgColor = Color(0xFF0D47A1).copy(alpha = 0.82f),
                    textColor = Color(0xFFE3F2FD)
                )
            }

            val sisaHari = ((expiryMs - nowMs) / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(0L)
            val shortPlan = when (plan) {
                "1MONTH" -> context.getString(R.string.license_plan_1m_short)
                "6MONTH" -> context.getString(R.string.license_plan_6m_short)
                "1YEAR" -> context.getString(R.string.license_plan_1y_short)
                else -> context.getString(R.string.license_plan_active_short)
            }
            val planLabel = when (plan) {
                "1MONTH" -> context.getString(R.string.license_plan_1m)
                "6MONTH" -> context.getString(R.string.license_plan_6m)
                "1YEAR" -> context.getString(R.string.license_plan_1y)
                else -> context.getString(R.string.license_plan_active)
            }
            val locale = context.resources.configuration.locales[0] ?: Locale.getDefault()
            val tglExp = SimpleDateFormat("dd/MM/yyyy", locale).format(Date(expiryMs))
            val label = if (sisaHari == 0L) {
                context.getString(R.string.license_badge_today, shortPlan)
            } else {
                context.getString(R.string.license_badge_days, shortPlan, sisaHari.toInt())
            }
            val expiringSoon = sisaHari <= 7L

            return LicenseBadgeUi(
                label = label,
                statusTitle = "${context.getString(R.string.license_active_title)}: $planLabel",
                detailText = context.getString(R.string.license_active_detail, sisaHari.toInt(), tglExp),
                bgColor = if (expiringSoon) Color(0xFFE65100).copy(alpha = 0.92f) else Color(0xFF0D47A1).copy(alpha = 0.78f),
                textColor = if (expiringSoon) Color(0xFFFFE0B2) else Color(0xFFE3F2FD)
            )
        }

        val trialDays = LicenseManager.getRemainingTrialDays(context)
        if (trialDays > 0) {
            LicenseBadgeUi(
                label = context.getString(R.string.trial_badge, trialDays),
                statusTitle = context.getString(R.string.trial_title),
                detailText = context.getString(R.string.trial_desc, trialDays),
                bgColor = Color(0xFFFF8F00).copy(alpha = 0.92f),
                textColor = Color.White
            )
        } else {
            LicenseBadgeUi(
                label = context.getString(R.string.activation_required_badge),
                statusTitle = context.getString(R.string.activation_expired_title),
                detailText = context.getString(R.string.activation_expired_desc),
                bgColor = Color(0xFFB71C1C).copy(alpha = 0.94f),
                textColor = Color.White
            )
        }
    } catch (_: Exception) {
        LicenseBadgeUi(
            label = context.getString(R.string.license_check),
            statusTitle = context.getString(R.string.license_status_title),
            detailText = context.getString(R.string.license_read_error),
            bgColor = Color.White.copy(alpha = 0.18f),
            textColor = Color.White
        )
    }
}

private fun kirimWaAktivasi(
    context: Context,
    namaToko: String,
    deviceId: String,
    statusLabel: String
) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Device ID", deviceId))

    val pesan = context.getString(
        R.string.wa_activation_message,
        namaToko,
        deviceId,
        statusLabel
    )
    val uri = Uri.parse(
        "https://api.whatsapp.com/send?phone=$ADMIN_WA_PHONE&text=${Uri.encode(pesan)}"
    )
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            context.getString(R.string.wa_not_installed_with_id, deviceId),
            Toast.LENGTH_LONG
        ).show()
    }
}

@Composable
fun ShopHeader(
    modifier: Modifier = Modifier,
    printerConnected: Boolean? = null,
    onLicenseClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val config = LocalConfiguration.current
    val isSmall = config.screenWidthDp < 360

    var shopProfile by remember { mutableStateOf(readShopProfile(context)) }
    var licenseBadge by remember { mutableStateOf(readLicenseBadge(context)) }
    var showLicenseDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                shopProfile = readShopProfile(context)
                licenseBadge = readLicenseBadge(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tanggalSingkat = remember(config.locales) {
        val locale = config.locales[0] ?: Locale.getDefault()
        try {
            SimpleDateFormat("EEE, dd MMM", locale).format(Date())
        } catch (_: Exception) {
            Date().toString()
        }
    }

    val inisial = remember(shopProfile.namaToko) {
        shopProfile.namaToko
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "W" }
    }

    val gradient = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF4F378B),
            Color(0xFF6750A4),
            Color(0xFF7D67B8)
        )
    )

    if (showLicenseDialog) {
        val deviceId = remember { LicenseManager.getDeviceId(context) }
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text(licenseBadge.statusTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(licenseBadge.detailText, fontSize = 13.sp)
                    Text(
                        text = stringResource(R.string.device_id_format, deviceId),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = stringResource(R.string.admin_wa_format, ADMIN_WA_DISPLAY),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            pinInput = it.uppercase()
                            pinError = ""
                        },
                        label = { Text(stringResource(R.string.enter_activation_pin)) },
                        placeholder = { Text(stringResource(R.string.enter_activation_pin_hint)) },
                        singleLine = true,
                        isError = pinError.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (pinError.isNotEmpty()) {
                        Text(
                            text = pinError,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp
                        )
                    }

                    Button(
                        onClick = {
                            if (pinInput.isBlank()) {
                                pinError = context.getString(R.string.pin_empty_error)
                            } else if (LicenseManager.activateApp(context, pinInput)) {
                                licenseBadge = readLicenseBadge(context)
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.activation_success),
                                    Toast.LENGTH_SHORT
                                ).show()
                                showLicenseDialog = false
                                onLicenseClick?.invoke()
                            } else {
                                pinError = context.getString(R.string.pin_invalid_or_used)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.activate_now_short))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        kirimWaAktivasi(
                            context = context,
                            namaToko = shopProfile.namaToko,
                            deviceId = deviceId,
                            statusLabel = licenseBadge.label
                        )
                    }
                ) {
                    Text(stringResource(R.string.send_wa_admin))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Device ID", deviceId))
                            Toast.makeText(
                                context,
                                context.getString(R.string.device_id_copied),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    ) {
                        Text(stringResource(R.string.copy_id))
                    }
                    TextButton(onClick = { showLicenseDialog = false }) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(gradient)
                .padding(
                    horizontal = if (isSmall) 12.dp else 14.dp,
                    vertical = if (isSmall) 12.dp else 14.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isSmall) 38.dp else 44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = inisial,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isSmall) 13.sp else 15.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = shopProfile.namaToko,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isSmall) 14.sp else 15.5.sp,
                        lineHeight = if (isSmall) 17.sp else 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (shopProfile.nomorWa.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = shopProfile.nomorWa,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = if (isSmall) 11.sp else 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (printerConnected != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (printerConnected) Color(0xFF69F0AE)
                                        else Color(0xFFFFD180)
                                    )
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (printerConnected) {
                                    stringResource(R.string.printer_ready)
                                } else {
                                    stringResource(R.string.printer_not_connected)
                                },
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = tanggalSingkat,
                        color = Color.White,
                        fontSize = if (isSmall) 10.sp else 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(99.dp))
                        .background(licenseBadge.bgColor)
                        .clickable { showLicenseDialog = true }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = licenseBadge.label,
                        color = licenseBadge.textColor,
                        fontSize = if (isSmall) 9.sp else 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
