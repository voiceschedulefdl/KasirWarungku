package com.fdl.kasirwarungku

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private fun normalizeWaNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("62") -> digits
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.isNotEmpty() -> "62$digits"
        else -> ""
    }
}

private fun loadSavedWaNumbers(prefs: android.content.SharedPreferences): List<String> {
    val raw = prefs.getString("daftar_wa_grosir", "") ?: ""
    return raw.split("\n", ",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BelanjaScreen(dbHelper: DatabaseHelper) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val outerPadding = when {
        screenWidthDp < 360 -> 8.dp
        screenWidthDp in 360..400 -> 12.dp
        screenWidthDp in 401..600 -> 16.dp
        else -> 20.dp
    }

    val cardPadding = when {
        screenWidthDp < 360 -> 10.dp
        screenWidthDp in 360..400 -> 12.dp
        else -> 14.dp
    }

    val titleFontSize = when {
        screenWidthDp < 360 -> 16.sp
        screenWidthDp in 360..400 -> 17.sp
        else -> 18.sp
    }

    val buttonHeight = when {
        screenWidthDp < 360 -> 38.dp
        screenWidthDp in 360..400 -> 40.dp
        else -> 42.dp
    }

    val sharedPreferences = remember {
        context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
    }

    var listBelanja by remember {
        mutableStateOf<List<BelanjaModel>>(
            try { dbHelper.getSemuaBelanja() } catch (_: Exception) { emptyList() }
        )
    }

    var inputNama by remember { mutableStateOf("") }
    var inputJumlah by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<BelanjaModel?>(null) }

    var showShareDialog by remember { mutableStateOf(false) }
    val savedWaNumbers = remember(showShareDialog) { loadSavedWaNumbers(sharedPreferences) }

    var adminClickCount by remember { mutableIntStateOf(0) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var lastClickTime by remember { mutableLongStateOf(0L) }

    fun handleTitleClick() {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime > 2000) {
            adminClickCount = 1
        } else {
            adminClickCount++
        }
        lastClickTime = currentTime

        if (adminClickCount >= 5) {
            showAdminDialog = true
            adminClickCount = 0
        }
    }

    fun refreshData() {
        listBelanja = try { dbHelper.getSemuaBelanja() } catch (_: Exception) { emptyList() }
    }

    fun tambahAtauUpdateItem() {
        if (inputNama.isBlank() || inputJumlah.isBlank()) {
            Toast.makeText(context, context.getString(R.string.belanja_fields_required), Toast.LENGTH_SHORT).show()
            return
        }

        try {
            if (editingItem == null) {
                dbHelper.tambahBelanja(inputNama.trim(), inputJumlah.trim())
                Toast.makeText(context, context.getString(R.string.belanja_added_success), Toast.LENGTH_SHORT).show()
            } else {
                dbHelper.hapusBelanja(editingItem!!.id)
                dbHelper.tambahBelanja(inputNama.trim(), inputJumlah.trim())
                Toast.makeText(context, context.getString(R.string.kasbon_update_success), Toast.LENGTH_SHORT).show()
            }
            inputNama = ""
            inputJumlah = ""
            editingItem = null
            refreshData()
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.belanja_error_format, e.message ?: ""), Toast.LENGTH_LONG).show()
        }
    }

    fun tarikStokMenipis() {
        try {
            val barangMenipis = dbHelper.getBarangStokMenipis()
            if (barangMenipis.isEmpty()) {
                Toast.makeText(context, context.getString(R.string.no_low_stock), Toast.LENGTH_SHORT).show()
                return
            }

            val existingNames = listBelanja.map { it.namaBarang.trim().lowercase() }.toSet()
            var addedCount = 0
            barangMenipis.forEach { barang ->
                val key = barang.nama.trim().lowercase()
                if (key !in existingNames) {
                    val qtyLabel = context.getString(R.string.belanja_low_stock_qty, barang.stok)
                    dbHelper.tambahBelanja(barang.nama, qtyLabel)
                    addedCount++
                }
            }
            refreshData()
            val msg = if (addedCount > 0) {
                "$addedCount ${context.getString(R.string.belanja_auto_added)}"
            } else {
                context.getString(R.string.belanja_all_low_stock_exists)
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, context.getString(R.string.belanja_error_format, e.message ?: ""), Toast.LENGTH_LONG).show()
        }
    }

    fun buildBelanjaText(): String {
        val defaultShop = context.getString(R.string.default_shop_name)
        val namaToko = sharedPreferences.getString("nama_toko", defaultShop) ?: defaultShop
        val nomorToko = sharedPreferences.getString("nomor_toko", "-") ?: "-"

        return buildString {
            appendLine("*${context.getString(R.string.rencana_belanja)}*")
            appendLine("${context.getString(R.string.belanja_wa_shop_origin)}: *$namaToko*")
            appendLine("${context.getString(R.string.belanja_wa_phone)}: $nomorToko\n")
            appendLine("${context.getString(R.string.belanja_wa_item_list)}:")
            listBelanja.forEachIndexed { idx, item ->
                appendLine("${idx + 1}. ${item.namaBarang} - *${item.jumlah}*")
            }
            appendLine("\n${context.getString(R.string.belanja_wa_closing)}")
        }
    }

    fun shareViaWa(nomorTujuan: String? = null) {
        if (listBelanja.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.belanja_empty_share), Toast.LENGTH_SHORT).show()
            return
        }

        val text = buildBelanjaText()
        val cleanPhone = normalizeWaNumber(nomorTujuan.orEmpty())
        val url = if (cleanPhone.isNotEmpty()) {
            "https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(text)}"
        } else {
            "https://api.whatsapp.com/send?text=${Uri.encode(text)}"
        }

        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.belanja_wa_not_installed), Toast.LENGTH_SHORT).show()
        }
    }

    fun shareUmum() {
        if (listBelanja.isEmpty()) {
            Toast.makeText(context, context.getString(R.string.belanja_empty_share), Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildBelanjaText())
        }
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.kirim_wa)))
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = outerPadding, vertical = outerPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ShopHeader()
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.rencana_belanja),
                fontSize = titleFontSize,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { handleTitleClick() }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = { tarikStokMenipis() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(buttonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                Icon(Icons.Default.Warning, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.barang_stok_menipis), fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                Column(modifier = Modifier.padding(cardPadding)) {
                    Text(
                        text = if (editingItem == null) stringResource(R.string.tambah_barang) else stringResource(R.string.edit_barang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = inputNama,
                        onValueChange = { inputNama = it },
                        label = { Text(stringResource(R.string.nama_barang)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(color = Color.Black)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = inputJumlah,
                        onValueChange = { inputJumlah = it },
                        label = { Text(stringResource(R.string.jumlah_porsi)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(color = Color.Black),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { tambahAtauUpdateItem() },
                            modifier = Modifier
                                .weight(1f)
                                .height(buttonHeight)
                        ) {
                            Text(
                                if (editingItem == null) stringResource(R.string.masukkan) else stringResource(R.string.update),
                                fontSize = 13.sp
                            )
                        }

                        if (editingItem != null) {
                            OutlinedButton(
                                onClick = {
                                    editingItem = null
                                    inputNama = ""
                                    inputJumlah = ""
                                },
                                modifier = Modifier.height(buttonHeight)
                            ) {
                                Text(stringResource(R.string.batal), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${stringResource(R.string.daftar_belanjaan)} (${listBelanja.size} ${stringResource(R.string.item)}):",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                if (listBelanja.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showShareDialog = true },
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp), tint = Color(0xFF25D366))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.kirim_wa), fontSize = 11.sp)
                    }
                }
            }
        }

        if (listBelanja.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.belum_ada_barang), fontSize = 12.sp, color = Color.Gray)
                }
            }
        } else {
            items(listBelanja, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.namaBarang, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                stringResource(R.string.belanja_qty_label, item.jumlah),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(item.tanggal, fontSize = 10.sp, color = Color.Gray)
                        }

                        Row {
                            IconButton(
                                onClick = {
                                    editingItem = item
                                    inputNama = item.namaBarang
                                    inputJumlah = item.jumlah
                                    coroutineScope.launch { listState.animateScrollToItem(0) }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit), tint = MaterialTheme.colorScheme.primary)
                            }

                            IconButton(
                                onClick = {
                                    try {
                                        dbHelper.hapusBelanja(item.id)
                                        refreshData()
                                        Toast.makeText(context, context.getString(R.string.belanja_deleted), Toast.LENGTH_SHORT).show()
                                    } catch (e: Exception) {
                                        Toast.makeText(context, context.getString(R.string.belanja_error_format, e.message ?: ""), Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareDialog) {
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text(stringResource(R.string.kirim_wa)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (savedWaNumbers.isNotEmpty()) {
                        Text(stringResource(R.string.belanja_saved_numbers), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        savedWaNumbers.forEach { nomor ->
                            OutlinedButton(
                                onClick = {
                                    showShareDialog = false
                                    shareViaWa(nomor)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(nomor)
                            }
                        }
                        HorizontalDivider()
                    }

                    Button(
                        onClick = {
                            showShareDialog = false
                            shareViaWa(null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.belanja_open_wa_pick_contact))
                    }

                    OutlinedButton(
                        onClick = {
                            showShareDialog = false
                            shareUmum()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.belanja_share_other_app))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showShareDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showAdminDialog) {
        AlertDialog(
            onDismissRequest = { showAdminDialog = false; adminClickCount = 0 },
            title = { Text(stringResource(R.string.admin_panel)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.pilih_aksi), fontSize = 14.sp, fontWeight = FontWeight.Medium)

                    OutlinedButton(
                        onClick = {
                            sharedPreferences.edit().remove("nama_toko").remove("nomor_toko").remove("is_setup_complete").apply()
                            showAdminDialog = false
                            adminClickCount = 0
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.reset_welcome)) }

                    OutlinedButton(
                        onClick = {
                            dbHelper.resetPabrik(context)
                            showAdminDialog = false
                            adminClickCount = 0
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text(stringResource(R.string.factory_reset_data)) }

                    OutlinedButton(
                        onClick = {
                            val isActive = sharedPreferences.getBoolean("is_licensed", false)
                            sharedPreferences.edit().putBoolean("is_licensed", !isActive).apply()
                            showAdminDialog = false
                            adminClickCount = 0
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.toggle_license)) }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showAdminDialog = false; adminClickCount = 0 }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }
}
