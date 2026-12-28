package com.fdl.kasirwarungku

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

class MainActivity : ComponentActivity() {

    private lateinit var dbHelper: DatabaseHelper

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.setLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dbHelper = DatabaseHelper(this)

        setContent {
            MaterialTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val sharedPref = remember {
                    context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
                }

                val isSetupComplete = remember {
                    sharedPref.getBoolean("is_setup_complete", false) &&
                        sharedPref.getString("nama_toko", "")?.isNotBlank() == true
                }

                var showWelcomeScreen by remember { mutableStateOf(!isSetupComplete) }
                var selectedTab by remember { mutableIntStateOf(0) }

                fun computeAccess(): Boolean {
                    return LicenseManager.isActivated(context) || LicenseManager.isTrialActive(context)
                }

                var hasAppAccess by remember { mutableStateOf(computeAccess()) }
                var backPressedTime by remember { mutableLongStateOf(0L) }

                DisposableEffect(lifecycleOwner, context) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasAppAccess = computeAccess()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val backAgainText = stringResource(R.string.press_back_again)
                val permissionWarningText = stringResource(R.string.permission_warning)

                BackHandler(enabled = !showWelcomeScreen) {
                    val now = System.currentTimeMillis()
                    if (backPressedTime + 2000 > now) {
                        finishAffinity()
                    } else {
                        Toast.makeText(context, backAgainText, Toast.LENGTH_SHORT).show()
                        backPressedTime = now
                    }
                }

                var showPermissionDialog by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val permissionsNeeded = checkPermissionsNeeded(context)
                    if (permissionsNeeded.isNotEmpty()) {
                        showPermissionDialog = true
                    }
                }

                if (showPermissionDialog) {
                    AlertDialog(
                        onDismissRequest = {
                            showPermissionDialog = false
                            Toast.makeText(context, permissionWarningText, Toast.LENGTH_LONG).show()
                        },
                        title = { Text(text = stringResource(R.string.permission_location_title)) },
                        text = {
                            Text(
                                text = stringResource(R.string.permission_location_message),
                                fontSize = 14.sp
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val permissionsNeeded = checkPermissionsNeeded(context)
                                    if (permissionsNeeded.isNotEmpty()) {
                                        ActivityCompat.requestPermissions(
                                            this@MainActivity,
                                            permissionsNeeded.toTypedArray(),
                                            100
                                        )
                                    }
                                    showPermissionDialog = false
                                }
                            ) {
                                Text(stringResource(R.string.permission_allow))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showPermissionDialog = false
                                    Toast.makeText(context, permissionWarningText, Toast.LENGTH_LONG).show()
                                }
                            ) {
                                Text(stringResource(R.string.permission_later))
                            }
                        }
                    )
                }

                if (showWelcomeScreen) {
                    WelcomeScreen(
                        onSetupComplete = { showWelcomeScreen = false },
                        onEnterApp = { showWelcomeScreen = false }
                    )
                } else {
                    MainScreenContent(
                        dbHelper = dbHelper,
                        selectedTab = selectedTab,
                        onTabChange = { selectedTab = it },
                        isAppActive = hasAppAccess,
                        onActivateApp = { hasAppAccess = computeAccess() }
                    )
                }
            }
        }
    }

    private fun checkPermissionsNeeded(context: Context): List<String> {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
        } else {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }

        return permissionsToRequest
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    dbHelper: DatabaseHelper,
    selectedTab: Int,
    onTabChange: (Int) -> Unit,
    isAppActive: Boolean,
    onActivateApp: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            AppBottomNavigation(
                selectedTab = selectedTab,
                onTabChange = onTabChange
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> KasirScreen(dbHelper)
                1 -> BarangScreen(dbHelper)
                2 -> if (isAppActive) KasbonScreen(dbHelper) else AktivasiRequiredScreen(onActivateApp)
                3 -> if (isAppActive) LaporanScreen(dbHelper) else AktivasiRequiredScreen(onActivateApp)
                4 -> if (isAppActive) BelanjaScreen(dbHelper) else AktivasiRequiredScreen(onActivateApp)
            }
        }
    }
}
