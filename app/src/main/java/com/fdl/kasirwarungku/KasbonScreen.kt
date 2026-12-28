package com.fdl.kasirwarungku

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun simpanKasbonDariStruk(
    context: Context,
    dbHelper: DatabaseHelper,
    namaPembeli: String,
    nomorHP: String = "",
    items: List<ItemKeranjang>,
    total: Int,
    dp: Int = 0
): Boolean {
    val namaClean = namaPembeli.trim()
    if (namaClean.isEmpty() || total <= 0) return false

    return try {
        val now = Date()
        val tgl = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(now)
        val jam = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)

        val ringkasanItem = items.joinToString(", ") { "${it.barang.nama} x${it.jumlah}" }
        val dpAman = dp.coerceIn(0, total)
        val detailLengkap = if (dpAman > 0) {
            "$ringkasanItem (DP: ${CurrencyHelper.formatAuto(dpAman)})"
        } else {
            ringkasanItem
        }

        val idBaru = dbHelper.tambahKasbonDenganDP(
            namaPembeli = namaClean,
            nomorHP = nomorHP.trim(),
            detail = detailLengkap,
            total = total,
            dp = dpAman,
            tgl = tgl,
            jam = jam
        )
        if (idBaru == -1L) return false

        Toast.makeText(context, context.getString(R.string.debt_saved_toast), Toast.LENGTH_SHORT).show()
        true
    } catch (e: Exception) {
        Toast.makeText(
            context,
            "${context.getString(R.string.kasbon_failed)}: ${e.message}",
            Toast.LENGTH_LONG
        ).show()
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasbonScreen(
    dbHelper: DatabaseHelper,
    refreshTrigger: Int = 0
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp

    val isSmallScreen = screenWidthDp < 360
    val isMediumScreen = screenWidthDp in 360..400
    val isLargeScreen = screenWidthDp in 401..600

    val outerPadding = when {
        isSmallScreen -> 8.dp
        isMediumScreen -> 12.dp
        isLargeScreen -> 16.dp
        else -> 20.dp
    }

    val cardPadding = when {
        isSmallScreen -> 10.dp
        isMediumScreen -> 12.dp
        isLargeScreen -> 14.dp
        else -> 16.dp
    }

    val titleFontSize = when {
        isSmallScreen -> 14.sp
        isMediumScreen -> 15.sp
        isLargeScreen -> 16.sp
        else -> 18.sp
    }

    val subtitleFontSize = when {
        isSmallScreen -> 11.sp
        isMediumScreen -> 12.sp
        isLargeScreen -> 13.sp
        else -> 14.sp
    }

    val totalFontSize = when {
        isSmallScreen -> 16.sp
        isMediumScreen -> 18.sp
        isLargeScreen -> 20.sp
        else -> 22.sp
    }

    val iconSize = when {
        isSmallScreen -> 18.dp
        isMediumScreen -> 20.dp
        isLargeScreen -> 22.dp
        else -> 24.dp
    }

    val buttonSize = when {
        isSmallScreen -> 36.dp
        isMediumScreen -> 38.dp
        isLargeScreen -> 40.dp
        else -> 42.dp
    }

    var listKasbon by remember {
        mutableStateOf(
            try { dbHelper.getSemuaKasbon() }
            catch (_: Exception) { emptyList() }
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingKasbon by remember { mutableStateOf<KasbonModel?>(null) }
    var inputNama by remember { mutableStateOf("") }
    var inputHp by remember { mutableStateOf("") }
    var inputDetail by remember { mutableStateOf("") }
    var inputTotal by remember { mutableStateOf("") }

    fun refreshData() {
        listKasbon = try { dbHelper.getSemuaKasbon() } catch (_: Exception) { emptyList() }
    }

    LaunchedEffect(refreshTrigger) {
        refreshData()
    }

    val totalBelumDibayar = remember(listKasbon) {
        listKasbon
            .filter { it.status != "LUNAS" }
            .sumOf { it.sisaHutang }
    }

    val filteredKasbon = remember(listKasbon, searchQuery) {
        listKasbon.filter {
            it.namaPembeli.contains(searchQuery, ignoreCase = true) ||
                it.detail.contains(searchQuery, ignoreCase = true)
        }
    }

    fun resetForm() {
        inputNama = ""
        inputHp = ""
        inputDetail = ""
        inputTotal = ""
        editingKasbon = null
    }

    fun shareKasbonWA(kasbon: KasbonModel) {
        val pesan = buildString {
            appendLine("*PENGINGAT PEMBAYARAN KASBON*")
            appendLine("Kepada Yth. Bapak/Ibu *${kasbon.namaPembeli}*")
            appendLine()
            appendLine("Berikut detail kasbon Anda:")
            appendLine("📅 Tanggal: ${kasbon.tanggal}")
            appendLine("📝 Keterangan: ${kasbon.detail.ifBlank { "-" }}")
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine("💰 Total: *${CurrencyHelper.formatAuto(kasbon.total)}*")
            appendLine("⏳ Sisa: *${CurrencyHelper.formatAuto(kasbon.sisaHutang)}*")
            appendLine("━━━━━━━━━━━━━━━━━━")
            appendLine()
            appendLine("Mohon segera diselesaikan pembayarannya ya.")
            appendLine("Terima kasih!")
        }

        val intent = Intent(Intent.ACTION_VIEW).apply {
            val phoneParam = if (kasbon.nomorHP.isNotBlank()) {
                kasbon.nomorHP.replace("+", "").replace(" ", "")
            } else {
                ""
            }
            data = Uri.parse("https://api.whatsapp.com/send?phone=$phoneParam&text=${Uri.encode(pesan)}")
        }

        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.kasbon_failed), Toast.LENGTH_SHORT).show()
        }
    }

    fun simpanKasbon() {
        if (inputNama.isBlank() || inputTotal.isBlank()) {
            Toast.makeText(context, context.getString(R.string.kasbon_name_total_required), Toast.LENGTH_SHORT).show()
            return
        }

        val total = inputTotal.toIntOrNull() ?: 0
        if (total <= 0) {
            Toast.makeText(context, context.getString(R.string.kasbon_total_must_be_positive), Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val tgl = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
            val jam = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

            val existing = editingKasbon
            if (existing == null) {
                dbHelper.tambahKasbon(inputNama.trim(), inputHp.trim(), inputDetail.trim(), total, tgl, jam)
                Toast.makeText(context, context.getString(R.string.kasbon_add_success), Toast.LENGTH_SHORT).show()
            } else {
                val selisihTotal = total - existing.total
                val sisaBaru = (existing.sisaHutang + selisihTotal).coerceIn(0, total)
                dbHelper.updateKasbon(
                    id = existing.id,
                    namaPembeli = inputNama.trim(),
                    nomorHP = inputHp.trim(),
                    detail = inputDetail.trim(),
                    total = total,
                    sisaHutang = sisaBaru
                )
                Toast.makeText(context, context.getString(R.string.kasbon_update_success), Toast.LENGTH_SHORT).show()
            }

            refreshData()
            showAddEditDialog = false
            resetForm()
        } catch (e: Exception) {
            Toast.makeText(context, "${context.getString(R.string.kasbon_failed)}: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = outerPadding,
                top = outerPadding,
                end = outerPadding,
                bottom = outerPadding + 76.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "header") { ShopHeader() }
            item(key = "title") {
                Text(
                    text = stringResource(R.string.kasbon_list),
                    fontWeight = FontWeight.Bold,
                    fontSize = titleFontSize,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            item(key = "summary_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(cardPadding)) {
                        Text(text = stringResource(R.string.total_unpaid), fontSize = subtitleFontSize, color = Color.Gray)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = CurrencyHelper.formatAuto(totalBelumDibayar),
                            fontSize = totalFontSize,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(R.string.kasbon_search_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel), modifier = Modifier.size(iconSize))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            if (filteredKasbon.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(if (isSmallScreen) 48.dp else 64.dp), tint = Color.Gray)
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.no_kasbon_records), color = Color.Gray)
                            if (searchQuery.isNotEmpty()) {
                                Text(stringResource(R.string.try_other_keyword), fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
            } else {
                items(filteredKasbon, key = { it.id }) { kasbon ->
                    val isLunas = kasbon.status == "LUNAS"
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLunas) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = cardPadding, vertical = 8.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                                Text(kasbon.namaPembeli, fontWeight = FontWeight.Bold, fontSize = titleFontSize, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(2.dp))
                                if (kasbon.detail.isNotBlank()) {
                                    Text(kasbon.detail, fontSize = subtitleFontSize, color = Color.Gray, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                }
                                Text(
                                    text = "${stringResource(R.string.total)}: ${CurrencyHelper.formatAuto(kasbon.total)} | ${stringResource(R.string.remaining)}: ${CurrencyHelper.formatAuto(kasbon.sisaHutang)}",
                                    fontSize = subtitleFontSize,
                                    color = if (isLunas) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text("${kasbon.tanggal} • ${kasbon.jam}", fontSize = 10.sp, color = Color.Gray)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { shareKasbonWA(kasbon) }, modifier = Modifier.size(buttonSize)) {
                                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share_wa), tint = Color(0xFF25D366), modifier = Modifier.size(iconSize))
                                }
                                if (!isLunas) {
                                    IconButton(
                                        onClick = {
                                            try {
                                                dbHelper.lunasiKasbon(kasbon.id)
                                                refreshData()
                                                Toast.makeText(context, context.getString(R.string.kasbon_lunas_success), Toast.LENGTH_SHORT).show()
                                            } catch (e: Exception) {
                                                Toast.makeText(context, "${context.getString(R.string.kasbon_failed)}: ${e.message}", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        modifier = Modifier.size(buttonSize)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.pay_off), tint = Color(0xFF2E7D32), modifier = Modifier.size(iconSize))
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        try {
                                            dbHelper.hapusKasbon(kasbon.id)
                                            refreshData()
                                            Toast.makeText(context, context.getString(R.string.kasbon_delete_success), Toast.LENGTH_SHORT).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "${context.getString(R.string.kasbon_failed)}: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.size(buttonSize)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(iconSize))
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { resetForm(); showAddEditDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(outerPadding)
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
        }
    }

    if (showAddEditDialog) {
        AlertDialog(
            onDismissRequest = { showAddEditDialog = false; resetForm() },
            title = {
                Text(if (editingKasbon == null) stringResource(R.string.add_new_kasbon_dialog) else stringResource(R.string.edit_kasbon))
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputNama, onValueChange = { inputNama = it },
                        label = { Text(stringResource(R.string.buyer_name)) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = TextStyle(color = Color.Black)
                    )
                    OutlinedTextField(
                        value = inputHp, onValueChange = { inputHp = it },
                        label = { Text(stringResource(R.string.buyer_phone)) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        textStyle = TextStyle(color = Color.Black)
                    )
                    OutlinedTextField(
                        value = inputDetail, onValueChange = { inputDetail = it },
                        label = { Text(stringResource(R.string.description)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp),
                        textStyle = TextStyle(color = Color.Black)
                    )
                    OutlinedTextField(
                        value = inputTotal, onValueChange = { if (it.all(Char::isDigit)) inputTotal = it },
                        label = { Text(stringResource(R.string.bon_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = TextStyle(color = Color.Black)
                    )
                }
            },
            confirmButton = {
                Button(onClick = { simpanKasbon() }) {
                    Text(if (editingKasbon == null) stringResource(R.string.save) else stringResource(R.string.update))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEditDialog = false; resetForm() }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
