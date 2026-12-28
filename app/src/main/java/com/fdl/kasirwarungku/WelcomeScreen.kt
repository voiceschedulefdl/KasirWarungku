package com.fdl.kasirwarungku

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeScreen(
    onSetupComplete: () -> Unit,
    onEnterApp: () -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val screenWidthDp = config.screenWidthDp
    val sharedPref = remember { context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE) }

    val isSmallScreen = screenWidthDp < 360

    val cardPaddingTop = if (isSmallScreen) 16.dp else 20.dp
    val cardPaddingBottom = if (isSmallScreen) 12.dp else 16.dp

    val titleFontSize = if (isSmallScreen) 20.sp else 24.sp
    val subFontSize = if (isSmallScreen) 11.sp else 12.sp
    val descFontSize = if (isSmallScreen) 12.sp else 13.sp
    val labelFontSize = if (isSmallScreen) 11.sp else 12.sp
    val inputFontSize = if (isSmallScreen) 12.sp else 13.sp
    val btnFontSize = if (isSmallScreen) 13.sp else 15.sp

    var namaTokoInput by remember { mutableStateOf(sharedPref.getString("nama_toko", "") ?: "") }
    var nomorTokoInput by remember { mutableStateOf(sharedPref.getString("nomor_toko", "") ?: "") }

    var clickCount by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }

    fun handleTitleClick() {
        clickCount++
        if (clickCount >= 5) {
            clickCount = 0
            showResetDialog = true
        }
    }

    val bgGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFE8EEF5), Color(0xFFF5F7FA))
    )

    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
    ) {
        val minScreenHeight = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minScreenHeight - 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. KARTU UTAMA
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = cardPaddingTop, bottom = cardPaddingBottom),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        var isAnimated by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { isAnimated = true }
                        val scale by animateFloatAsState(
                            targetValue = if (isAnimated) 1f else 0.5f,
                            animationSpec = tween(durationMillis = 800),
                            label = "logoScale"
                        )

                        // 🛒 IKON APLIKASI
                        AppLogo(
                            ukuran = if (isSmallScreen) 64.dp else 76.dp,
                            modifier = Modifier.scale(scale)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(1.5.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF27AE60), Color(0xFF2ECC71))
                                    )
                                )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = stringResource(R.string.app_name),
                            fontSize = titleFontSize,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B4F72),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.clickable { handleTitleClick() }
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = stringResource(R.string.welcome_subtitle),
                            fontSize = subFontSize,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF7F8C8D),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.welcome_description),
                            fontSize = descFontSize,
                            color = Color(0xFF34495E),
                            textAlign = TextAlign.Center,
                            lineHeight = (descFontSize.value * 1.4).sp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        val inputColors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedBorderColor = Color(0xFF27AE60),
                            unfocusedContainerColor = Color(0xFFF8F9FA),
                            focusedContainerColor = Color(0xFFF8F9FA),
                            focusedTextColor = Color(0xFF2C3E50),
                            unfocusedTextColor = Color(0xFF2C3E50)
                        )

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.shop_name_label),
                                    fontSize = labelFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2C3E50),
                                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                )
                                OutlinedTextField(
                                    value = namaTokoInput,
                                    onValueChange = { namaTokoInput = it },
                                    placeholder = {
                                        Text(
                                            stringResource(R.string.shop_name_placeholder),
                                            fontSize = inputFontSize,
                                            color = Color.Gray
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = inputColors,
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = inputFontSize)
                                )
                            }

                            Column {
                                Text(
                                    text = stringResource(R.string.shop_phone_label),
                                    fontSize = labelFontSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2C3E50),
                                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                )
                                OutlinedTextField(
                                    value = nomorTokoInput,
                                    onValueChange = { nomorTokoInput = it },
                                    placeholder = {
                                        Text(
                                            stringResource(R.string.shop_phone_placeholder),
                                            fontSize = inputFontSize,
                                            color = Color.Gray
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = inputColors,
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(fontSize = inputFontSize),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        var isPressed by remember { mutableStateOf(false) }
                        val btnScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.97f else 1f,
                            animationSpec = tween(100),
                            label = "btnScale"
                        )

                        val btnGradient = Brush.horizontalGradient(
                            colors = if (isPressed) listOf(Color(0xFF5B4A8A), Color(0xFF6750A4))
                            else listOf(Color(0xFF6750A4), Color(0xFF7B68AE))
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(btnScale)
                                .clip(RoundedCornerShape(25.dp))
                                .background(btnGradient)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isPressed = true
                                            tryAwaitRelease()
                                            isPressed = false
                                        },
                                        onTap = {
                                            if (namaTokoInput.isNotBlank()) {
                                                sharedPref.edit().apply {
                                                    putString("nama_toko", namaTokoInput.trim())
                                                    putString("nomor_toko", nomorTokoInput.trim())
                                                    putBoolean("is_setup_complete", true)
                                                    apply()
                                                }
                                                onSetupComplete()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    R.string.shop_name_required,
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.save_and_enter),
                                fontSize = btnFontSize,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 2. FOOTER DI PALING BAWAH
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.designed_by),
                        fontSize = if (isSmallScreen) 10.sp else 11.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = stringResource(R.string.developer_name),
                        fontSize = if (isSmallScreen) 11.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF27AE60),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(vertical = 2.dp)
                            .clickable {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://devpaijo-voice.carrd.co/")
                                )
                                context.startActivity(intent)
                            }
                    )

                    Text(
                        text = stringResource(R.string.developer_email),
                        fontSize = if (isSmallScreen) 10.sp else 11.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = stringResource(R.string.privacy_policy),
                        fontSize = if (isSmallScreen) 11.sp else 12.sp,
                        color = Color(0xFF3498DB),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .clickable {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://devpaijo-privacy.carrd.co/")
                                )
                                context.startActivity(intent)
                            }
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.demo_reset_title)) },
            text = {
                Column {
                    Text(text = stringResource(R.string.demo_reset_desc), fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(
                        onClick = {
                            LicenseManager.resetLicense(context)
                            Toast.makeText(context, R.string.license_reset, Toast.LENGTH_LONG).show()
                            showResetDialog = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(stringResource(R.string.reset_license))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}