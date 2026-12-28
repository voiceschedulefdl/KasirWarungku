package com.fdl.kasirwarungku

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarangScreen(dbHelper: DatabaseHelper) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val screenHeightDp = configuration.screenHeightDp

    val isSmallScreen = screenWidthDp < 360
    val isMediumScreen = screenWidthDp in 360..400
    val isLargeScreen = screenWidthDp >= 600

    val outerPadding = when {
        isSmallScreen -> 8.dp
        isMediumScreen -> 12.dp
        isLargeScreen -> 20.dp
        else -> 16.dp
    }

    val cardPadding = if (isSmallScreen) 10.dp else 14.dp
    val spacingBetweenCards = if (isSmallScreen) 6.dp else 8.dp

    val titleFontSize = when {
        isSmallScreen -> 14.sp
        isMediumScreen -> 15.sp
        else -> 16.sp
    }

    val titleLineHeight = when {
        isSmallScreen -> 18.sp
        isMediumScreen -> 19.sp
        else -> 20.sp
    }

    val subtitleFontSize = when {
        isSmallScreen -> 11.sp
        isMediumScreen -> 12.sp
        else -> 13.sp
    }

    val subtitleLineHeight = when {
        isSmallScreen -> 15.sp
        isMediumScreen -> 16.sp
        else -> 17.sp
    }

    val stokFontSize = when {
        isSmallScreen -> 12.sp
        isMediumScreen -> 13.sp
        else -> 14.sp
    }

    val buttonFontSize = if (isSmallScreen) 12.sp else 13.sp

    val iconSize = when {
        isSmallScreen -> 18.dp
        isMediumScreen -> 20.dp
        else -> 22.dp
    }

    val buttonSize = if (isSmallScreen) 36.dp else 40.dp

    val maxPreviewHeight = when {
        screenHeightDp < 640 -> 180.dp
        screenHeightDp < 800 -> 240.dp
        else -> 300.dp
    }

    // State Utama
    var listBarang by remember { mutableStateOf(dbHelper.getAllBarang()) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingBarang by remember { mutableStateOf<BarangModel?>(null) }
    var deletingBarang by remember { mutableStateOf<BarangModel?>(null) }
    var inputNama by remember { mutableStateOf("") }
    var inputModal by remember { mutableStateOf("") }
    var inputJual by remember { mutableStateOf("") }
    var inputStok by remember { mutableStateOf("") }

    // State Import Preview
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var previewItems by remember { mutableStateOf<List<ImportPreviewItem>>(emptyList()) }

    // SMART SORTING LOGIC
    val filteredBarang = remember(listBarang, searchQuery) {
        listBarang
            .filter { it.nama.contains(searchQuery, ignoreCase = true) }
            .sortedWith(
                compareBy<BarangModel>(
                    { if (it.stok <= 5) 0 else 1 },
                    { if (it.stok <= 5) it.stok else it.nama.lowercase() }
                )
            )
    }

    fun refreshData() {
        listBarang = dbHelper.getAllBarang()
    }

    fun resetForm() {
        inputNama = ""
        inputModal = ""
        inputJual = ""
        inputStok = ""
        editingBarang = null
    }

    fun simpanBarang() {
        val namaClean = inputNama.trim()
        if (namaClean.isBlank() || inputModal.isBlank() || inputJual.isBlank() || inputStok.isBlank()) {
            Toast.makeText(context, R.string.all_fields_required, Toast.LENGTH_SHORT).show()
            return
        }

        val modal = inputModal.toIntOrNull() ?: 0
        val jual = inputJual.toIntOrNull() ?: 0
        val stok = inputStok.toIntOrNull() ?: 0

        if (editingBarang == null) {
            dbHelper.tambahBarang(nama = namaClean, modal = modal, stok = stok, jual = jual)
            Toast.makeText(context, R.string.item_added_success, Toast.LENGTH_SHORT).show()
        } else {
            dbHelper.updateBarang(
                id = editingBarang!!.id,
                nama = namaClean,
                modal = modal,
                jual = jual,
                stok = stok
            )
            Toast.makeText(context, R.string.item_updated_success, Toast.LENGTH_SHORT).show()
        }

        refreshData()
        showAddEditDialog = false
        resetForm()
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
            verticalArrangement = Arrangement.spacedBy(spacingBetweenCards)
        ) {
            // === HEADER IKUT SCROLL ===
            item(key = "header") {
                ShopHeader()
                Spacer(Modifier.height(4.dp))
            }

            // === TOMBOL IMPORT IKUT SCROLL ===
            item(key = "import_button") {
                Button(
                    onClick = {
                        importText = ""
                        previewItems = emptyList()
                        showImportDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text(
                        text = stringResource(R.string.import_data),
                        fontSize = buttonFontSize
                    )
                }
            }

            // === KOLOM CARI IKUT SCROLL ===
            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = {
                        Text(
                            text = stringResource(R.string.search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = stringResource(R.string.cancel),
                                    modifier = Modifier.size(iconSize)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(4.dp))
            }

            // === EMPTY STATE ATAU DAFTAR BARANG ===
            if (filteredBarang.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                modifier = Modifier.size(if (isSmallScreen) 48.dp else 64.dp),
                                tint = Color.Gray
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.no_items),
                                fontSize = titleFontSize,
                                color = Color.Gray
                            )
                            if (searchQuery.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.try_other_keyword),
                                    fontSize = subtitleFontSize,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            } else {
                items(filteredBarang, key = { it.id }) { barang ->
                    val isLowStock = barang.stok <= 5
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isLowStock) {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = cardPadding, vertical = 8.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 4.dp)
                            ) {
                                Text(
                                    text = barang.nama,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = titleFontSize,
                                    lineHeight = titleLineHeight,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.height(2.dp))

                                Text(
                                    text = "${stringResource(R.string.capital_label)} ${CurrencyHelper.formatAuto(barang.hargaModal)} | ${stringResource(R.string.sell_label)} ${CurrencyHelper.formatAuto(barang.hargaJual)}",
                                    fontSize = subtitleFontSize,
                                    lineHeight = subtitleLineHeight,
                                    color = Color.Gray,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(Modifier.height(2.dp))

                                Text(
                                    text = "${stringResource(R.string.stock_label)}: ${barang.stok}",
                                    fontSize = stokFontSize,
                                    color = if (isLowStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    fontWeight = if (isLowStock) FontWeight.Bold else FontWeight.Medium
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        editingBarang = barang
                                        inputNama = barang.nama
                                        inputModal = barang.hargaModal.toString()
                                        inputJual = barang.hargaJual.toString()
                                        inputStok = barang.stok.toString()
                                        showAddEditDialog = true
                                    },
                                    modifier = Modifier.size(buttonSize)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.edit),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                                IconButton(
                                    onClick = { deletingBarang = barang },
                                    modifier = Modifier.size(buttonSize)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                resetForm()
                showAddEditDialog = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(outerPadding)
        ) {
            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add))
        }
    }

    // DIALOG KONFIRMASI HAPUS BARANG
    deletingBarang?.let { targetBarang ->
        AlertDialog(
            onDismissRequest = { deletingBarang = null },
            title = { Text(stringResource(R.string.delete)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = targetBarang.nama,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleFontSize,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stringResource(R.string.stock_label)}: ${targetBarang.stok} | ${stringResource(R.string.sell_label)} ${CurrencyHelper.formatAuto(targetBarang.hargaJual)}",
                        fontSize = subtitleFontSize,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        dbHelper.hapusBarang(targetBarang.id)
                        refreshData()
                        Toast.makeText(context, R.string.item_deleted, Toast.LENGTH_SHORT).show()
                        deletingBarang = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingBarang = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // DIALOG TAMBAH / EDIT BARANG
    if (showAddEditDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddEditDialog = false
                resetForm()
            },
            title = {
                Text(
                    if (editingBarang == null) stringResource(R.string.add_item)
                    else stringResource(R.string.edit_item)
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputNama,
                        onValueChange = { inputNama = it },
                        label = { Text(stringResource(R.string.name)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = inputModal,
                        onValueChange = { if (it.all(Char::isDigit)) inputModal = it },
                        label = { Text(stringResource(R.string.capital_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = inputJual,
                        onValueChange = { if (it.all(Char::isDigit)) inputJual = it },
                        label = { Text(stringResource(R.string.sell_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = inputStok,
                        onValueChange = { if (it.all(Char::isDigit)) inputStok = it },
                        label = { Text(stringResource(R.string.stock_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = { simpanBarang() }) {
                    Text(
                        if (editingBarang == null) stringResource(R.string.save)
                        else stringResource(R.string.update)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddEditDialog = false
                    resetForm()
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // DIALOG PREVIEW IMPORT
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = {
                Text(
                    text = "${stringResource(R.string.import_preview_title)} (${previewItems.size})",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                if (previewItems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(stringResource(R.string.import_paste_hint), fontSize = subtitleFontSize)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = importText,
                            onValueChange = { importText = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 110.dp, max = 160.dp),
                            placeholder = { Text("Indomie, 3000, 3500, 50", fontSize = 11.sp) },
                            textStyle = TextStyle(fontSize = 12.sp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val parsed = dbHelper.parseImportText(importText)
                                if (parsed.isEmpty()) {
                                    Toast.makeText(context, R.string.import_format_error, Toast.LENGTH_SHORT).show()
                                } else {
                                    previewItems = parsed
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.process_data))
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.remove_unwanted_items),
                                fontSize = subtitleFontSize,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { previewItems = emptyList() }) {
                                Text(stringResource(R.string.edit), fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(4.dp))

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = maxPreviewHeight),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            itemsIndexed(
                                items = previewItems,
                                key = { idx, item -> "${item.nama}_${item.existingId ?: -1}_$idx" }
                            ) { index, item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (item.warning != null) {
                                            MaterialTheme.colorScheme.tertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.nama,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${stringResource(R.string.capital_label)} ${CurrencyHelper.formatAuto(item.modal)} | ${stringResource(R.string.sell_label)} ${CurrencyHelper.formatAuto(item.jual)} | ${stringResource(R.string.stock_label)}: ${item.stok}",
                                                fontSize = 11.sp
                                            )

                                            if (item.warning != null) {
                                                Text(
                                                    text = "⚠️ ${item.warning}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                            if (item.isExisting) {
                                                Text(
                                                    text = "🔄 ${stringResource(R.string.update_replace_stock)}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            } else {
                                                Text(
                                                    text = "✨ ${stringResource(R.string.new_item)}",
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                previewItems = previewItems.toMutableList().apply { removeAt(index) }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = stringResource(R.string.delete),
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(iconSize)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (previewItems.isNotEmpty()) {
                    Button(onClick = {
                        val (sukses, warningCount) = dbHelper.executeImport(previewItems)
                        refreshData()

                        var msg = context.getString(R.string.import_success_msg, sukses)
                        if (warningCount > 0) msg += "\n⚠️ " + context.getString(R.string.import_warning_msg, warningCount)

                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        showImportDialog = false
                        importText = ""
                        previewItems = emptyList()
                    }) {
                        Text("${stringResource(R.string.import_x_items)} ${previewItems.size}")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showImportDialog = false
                    importText = ""
                    previewItems = emptyList()
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
