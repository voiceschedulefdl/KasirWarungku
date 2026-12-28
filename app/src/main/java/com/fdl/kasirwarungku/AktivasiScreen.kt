package com.fdl.kasirwarungku

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AktivasiScreen(onAktivasiBerhasil: () -> Unit = {}) {
    AktivasiRequiredScreen(onAktivasiBerhasil = onAktivasiBerhasil)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AktivasiRequiredScreen(onAktivasiBerhasil: () -> Unit) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scrollState = rememberScrollState()
    val sharedPrefs = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)

    val deviceId = remember { LicenseManager.getDeviceId(context) }
    val namaToko = sharedPrefs.getString("nama_toko", "Warung Tanpa Nama") ?: "Warung Tanpa Nama"
    val remainingDays = remember { LicenseManager.getRemainingTrialDays(context) }

    var pinInput by remember { mutableStateOf("") }
    var pesanError by remember { mutableStateOf("") }

    val trialActiveMessage = stringResource(R.string.trial_active_message, remainingDays)
    val trialExpiredMessage = stringResource(R.string.trial_expired_message)
    val premiumLockedTitle = stringResource(R.string.premium_locked_title)
    val premiumLockedMessage = stringResource(R.string.premium_locked_message, namaToko)
    val deviceIdLabel = stringResource(R.string.device_id_label)
    val enterActivationPin = stringResource(R.string.enter_activation_pin)
    val activateNow = stringResource(R.string.activate_now)
    val requestPin = stringResource(R.string.request_pin)
    val pinIncorrect = stringResource(R.string.pin_incorrect)
    val copiedToClipboard = context.getString(R.string.copied_to_clipboard)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (remainingDays > 0)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (remainingDays > 0) trialActiveMessage else trialExpiredMessage,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (remainingDays > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = premiumLockedTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = premiumLockedMessage,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = deviceIdLabel, fontSize = 12.sp)
                Text(
                    text = deviceId,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = pinInput,
            onValueChange = {
                pinInput = it.uppercase()
                pesanError = ""
            },
            label = { Text(enterActivationPin) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = pesanError.isNotEmpty()
        )

        if (pesanError.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = pesanError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                if (LicenseManager.activateApp(context, pinInput)) {
                    Toast.makeText(context, "Aktivasi berhasil!", Toast.LENGTH_SHORT).show()
                    onAktivasiBerhasil()
                } else {
                    pesanError = pinIncorrect
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(text = activateNow, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                clipboardManager.setText(AnnotatedString(deviceId))
                Toast.makeText(context, copiedToClipboard, Toast.LENGTH_SHORT).show()

                val nomorDeveloper = "6282226154898"
                val pesan = "Halo Admin, saya mau aktivasi aplikasi Warung saya nih.\n\nNama Toko: $namaToko\nID Perangkat: $deviceId\n\nMohon info cara transfernya."
                val intent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://api.whatsapp.com/send?phone=$nomorDeveloper&text=${Uri.encode(pesan)}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "WhatsApp tidak terinstall", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(text = requestPin, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
