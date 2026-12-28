package com.fdl.kasirwarungku

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KasirInputForm(
    inputNama: String,
    onNamaChange: (String) -> Unit,
    expandedNama: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    daftarSaranNama: List<String>,
    onPilihSaran: (String) -> Unit,
    inputHarga: String,
    onHargaChange: (String) -> Unit,
    inputJumlah: Int,
    onJumlahChange: (Int) -> Unit,
    onTambahClick: () -> Unit
) {
    val config = LocalConfiguration.current
    val isSmall = config.screenWidthDp < 360
    val fontSizeLabel = if (isSmall) 11.sp else 12.sp
    val fontSizeInput = if (isSmall) 13.sp else 14.sp
    val btnHeight = if (isSmall) 38.dp else 42.dp

    Column(modifier = Modifier.fillMaxWidth()) {
        ExposedDropdownMenuBox(
            expanded = expandedNama,
            onExpandedChange = onExpandedChange
        ) {
            OutlinedTextField(
                value = inputNama,
                onValueChange = {
                    onNamaChange(it)
                    onExpandedChange(it.isNotBlank())
                },
                label = { Text(stringResource(R.string.cashier_item_name), fontSize = fontSizeLabel) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, true)
                    .fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                textStyle = LocalTextStyle.current.copy(fontSize = fontSizeInput),
                trailingIcon = {
                    if (expandedNama) Icon(Icons.Default.ArrowDropDown, null) else null
                }
            )

            ExposedDropdownMenu(
                expanded = expandedNama,
                onDismissRequest = { onExpandedChange(false) }
            ) {
                daftarSaranNama.forEach { saran ->
                    DropdownMenuItem(
                        text = { Text(saran, fontSize = fontSizeInput) },
                        onClick = { onPilihSaran(saran) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = inputHarga,
            onValueChange = { if (it.all { c -> c.isDigit() }) onHargaChange(it) },
            label = { Text(stringResource(R.string.cashier_sell_price), fontSize = fontSizeLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            textStyle = LocalTextStyle.current.copy(fontSize = fontSizeInput)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.cashier_quantity), fontSize = fontSizeInput, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (inputJumlah > 1) onJumlahChange(inputJumlah - 1) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Text("-", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Text("$inputJumlah", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp))
                IconButton(
                    onClick = { onJumlahChange(inputJumlah + 1) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = onTambahClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = btnHeight),
            shape = RoundedCornerShape(21.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
        ) {
            Text(stringResource(R.string.cashier_add_to_receipt), fontSize = fontSizeInput, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun KasirCartList(
    listKeranjang: List<ItemKeranjang>,
    onHapusClick: (Int) -> Unit
) {
    val config = LocalConfiguration.current
    val isSmall = config.screenWidthDp < 360
    val screenHeightDp = config.screenHeightDp
    val cartHeight = if (screenHeightDp < 640) 150.dp else 200.dp
    val fontSizeName = if (isSmall) 12.sp else 13.sp
    val fontSizeDetail = if (isSmall) 10.sp else 11.sp

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp, max = cartHeight),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F0F7)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            if (listKeranjang.isEmpty()) {
                Text(
                    stringResource(R.string.cashier_empty_receipt),
                    fontSize = fontSizeDetail,
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(listKeranjang, key = { it.barang.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(
                                    text = item.barang.nama,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fontSizeName,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.jumlah} x ${CurrencyHelper.formatAuto(item.hargaJualAktif)}",
                                    fontSize = fontSizeDetail,
                                    color = Color.Gray
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = CurrencyHelper.formatAuto(item.jumlah * item.hargaJualAktif),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fontSizeName,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                IconButton(
                                    onClick = { onHapusClick(item.barang.id) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = stringResource(R.string.delete),
                                        tint = Color(0xFFB00020)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Color.LightGray, thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun KasirPaymentSection(
    totalBayar: Int,
    nominalUang: String,
    onNominalUangChange: (String) -> Unit,
    onNominalCepatClick: (String) -> Unit
) {
    val config = LocalConfiguration.current
    val isSmall = config.screenWidthDp < 360
    val fontSizeLabel = if (isSmall) 11.sp else 12.sp
    val fontSizeInput = if (isSmall) 13.sp else 14.sp
    val fontSizeTotal = if (isSmall) 15.sp else 16.sp
    val btnHeight = if (isSmall) 32.dp else 36.dp
    val fontSizeBtn = if (isSmall) 10.sp else 11.sp

    Column(modifier = Modifier.fillMaxWidth()) {
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.cashier_total), fontSize = fontSizeTotal, fontWeight = FontWeight.ExtraBold, color = Color.Black)
            Text(CurrencyHelper.formatAuto(totalBayar), fontSize = fontSizeTotal, fontWeight = FontWeight.ExtraBold, color = Color(0xFF6750A4))
        }

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = nominalUang,
            onValueChange = { if (it.all { c -> c.isDigit() }) onNominalUangChange(it) },
            label = { Text(stringResource(R.string.cashier_cash_received), fontSize = fontSizeLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(8.dp),
            textStyle = LocalTextStyle.current.copy(fontSize = fontSizeInput)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "10000" to stringResource(R.string.cashier_quick_10k),
                "20000" to stringResource(R.string.cashier_quick_20k),
                "50000" to stringResource(R.string.cashier_quick_50k),
                "100000" to stringResource(R.string.cashier_quick_100k)
            ).forEach { (nilai, label) ->
                OutlinedButton(
                    onClick = { onNominalCepatClick(nilai) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = btnHeight),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = label,
                        fontSize = fontSizeBtn,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KasirScreen(
    dbHelper: DatabaseHelper,
    onKasbonSaved: () -> Unit = {}
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isSmall = config.screenWidthDp < 360
    val isMedium = config.screenWidthDp in 360..400

    val paddingH = if (isSmall) 8.dp else if (isMedium) 10.dp else 12.dp
    val paddingV = if (isSmall) 4.dp else 6.dp
    val fontSizeBtn = if (isSmall) 13.sp else 14.sp
    val btnHeight = if (isSmall) 38.dp else 42.dp

    val printerManager = remember { BluetoothPrinterManager(context) }

    LaunchedEffect(Unit) {
        val lastMac = printerManager.getLastConnectedMac(context)
        if (lastMac.isNotBlank() && !printerManager.isConnected()) {
            if (printerManager.autoConnect(lastMac)) {
                Toast.makeText(context, context.getString(R.string.cashier_printer_auto_connected), Toast.LENGTH_SHORT).show()
            }
        }
    }

    var inputNama by remember { mutableStateOf("") }
    var inputHarga by remember { mutableStateOf("") }
    var inputJumlah by remember { mutableIntStateOf(1) }

    var expandedNama by remember { mutableStateOf(false) }
    var daftarSaranNama by remember { mutableStateOf(listOf<String>()) }

    var listKeranjang by remember { mutableStateOf(listOf<ItemKeranjang>()) }
    var nominalUang by remember { mutableStateOf("") }

    var showPreviewStruk by remember { mutableStateOf(false) }
    var showPrinterDialog by remember { mutableStateOf(false) }
    var showUpdatePriceDialog by remember { mutableStateOf(false) }
    var pendingUpdates by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }

    val totalBayar = listKeranjang.sumOf { it.hargaJualAktif * it.jumlah }
    val uangBayar = nominalUang.toIntOrNull() ?: 0
    val kembalian = if (uangBayar >= totalBayar) uangBayar - totalBayar else 0

    fun cariSaranNama(kataKunci: String) {
        if (kataKunci.isBlank()) {
            daftarSaranNama = emptyList()
            return
        }
        daftarSaranNama = dbHelper.getAllBarang()
            .filter { it.nama.contains(kataKunci, ignoreCase = true) }
            .map { it.nama }
            .distinct()
            .take(7)
    }

    fun pilihSaranNama(namaDipilih: String) {
        inputNama = namaDipilih
        expandedNama = false
        dbHelper.getAllBarang().firstOrNull { it.nama == namaDipilih }?.let {
            inputHarga = it.hargaJual.toString()
        }
    }

    fun tambahKeStruk() {
        if (inputNama.isBlank()) {
            Toast.makeText(context, context.getString(R.string.cashier_name_required), Toast.LENGTH_SHORT).show()
            return
        }
        val harga = inputHarga.toIntOrNull() ?: 0
        if (harga <= 0) {
            Toast.makeText(context, context.getString(R.string.cashier_price_invalid), Toast.LENGTH_SHORT).show()
            return
        }

        val idx = listKeranjang.indexOfFirst { it.barang.nama == inputNama.trim() }
        if (idx != -1) {
            val updated = listKeranjang.toMutableList()
            val itemLama = updated[idx]
            updated[idx] = itemLama.copy(jumlah = itemLama.jumlah + inputJumlah)
            listKeranjang = updated
        } else {
            val dummyBarang = BarangModel(
                id = System.currentTimeMillis().toInt(),
                nama = inputNama.trim(),
                hargaModal = 0,
                hargaJual = harga,
                stok = 9999
            )
            listKeranjang = listKeranjang + ItemKeranjang(dummyBarang, inputJumlah, harga)
        }

        inputNama = ""
        inputHarga = ""
        inputJumlah = 1
    }

    fun hapusItem(barangId: Int) {
        listKeranjang = listKeranjang.filter { it.barang.id != barangId }
    }

    fun simpanTransaksiDanStok(prefixDetail: String = "") {
        val tglDb = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val itemsStr = listKeranjang.joinToString("; ") {
            "${it.barang.nama} x${it.jumlah} (@${CurrencyHelper.formatAuto(it.hargaJualAktif)})"
        }
        val detailStr = if (prefixDetail.isNotBlank()) "$prefixDetail | $itemsStr" else itemsStr
        dbHelper.simpanTransaksi(tglDb, detailStr, totalBayar)

        val allDbBarang = dbHelper.getAllBarang()
        val updatesToConfirm = mutableListOf<Pair<Int, Int>>()

        for (item in listKeranjang) {
            val dbItem = allDbBarang.firstOrNull { it.nama == item.barang.nama }
            if (dbItem != null) {
                val stokBaru = (dbItem.stok - item.jumlah).coerceAtLeast(0)
                dbHelper.updateBarang(
                    id = dbItem.id,
                    nama = dbItem.nama,
                    modal = dbItem.hargaModal,
                    jual = dbItem.hargaJual,
                    stok = stokBaru
                )

                if (dbItem.hargaJual != item.hargaJualAktif) {
                    updatesToConfirm.add(Pair(dbItem.id, item.hargaJualAktif))
                }
            }
        }

        if (updatesToConfirm.isNotEmpty()) {
            pendingUpdates = updatesToConfirm
            showUpdatePriceDialog = true
        } else {
            Toast.makeText(context, context.getString(R.string.cashier_transaction_success), Toast.LENGTH_SHORT).show()
            listKeranjang = emptyList()
            nominalUang = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = paddingH, vertical = paddingV)
    ) {
        ShopHeader()
        Spacer(modifier = Modifier.height(8.dp))

        KasirInputForm(
            inputNama = inputNama,
            onNamaChange = {
                inputNama = it
                cariSaranNama(it)
                expandedNama = it.isNotBlank()
            },
            expandedNama = expandedNama,
            onExpandedChange = { expandedNama = it },
            daftarSaranNama = daftarSaranNama,
            onPilihSaran = { pilihSaranNama(it) },
            inputHarga = inputHarga,
            onHargaChange = { inputHarga = it },
            inputJumlah = inputJumlah,
            onJumlahChange = { inputJumlah = it },
            onTambahClick = { tambahKeStruk() }
        )

        Spacer(modifier = Modifier.height(10.dp))

        KasirCartList(
            listKeranjang = listKeranjang,
            onHapusClick = { hapusItem(it) }
        )

        Spacer(modifier = Modifier.height(8.dp))

        KasirPaymentSection(
            totalBayar = totalBayar,
            nominalUang = nominalUang,
            onNominalUangChange = { nominalUang = it },
            onNominalCepatClick = { nominalUang = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = {
                    if (listKeranjang.isEmpty()) Toast.makeText(context, context.getString(R.string.cashier_empty_receipt_error), Toast.LENGTH_SHORT).show()
                    else showPreviewStruk = true
                },
                modifier = Modifier.weight(1f).heightIn(min = btnHeight),
                shape = RoundedCornerShape(21.dp)
            ) {
                Text(stringResource(R.string.cashier_print), fontWeight = FontWeight.Bold, fontSize = fontSizeBtn)
            }

            Button(
                onClick = {
                    when {
                        listKeranjang.isEmpty() -> Toast.makeText(context, context.getString(R.string.cashier_empty_cart_error), Toast.LENGTH_SHORT).show()
                        uangBayar < totalBayar -> Toast.makeText(context, context.getString(R.string.cashier_insufficient_cash), Toast.LENGTH_SHORT).show()
                        else -> showPreviewStruk = true
                    }
                },
                modifier = Modifier.weight(1f).heightIn(min = btnHeight),
                shape = RoundedCornerShape(21.dp),
                enabled = uangBayar >= totalBayar && totalBayar > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (uangBayar >= totalBayar && totalBayar > 0) Color(0xFF6750A4) else Color.LightGray
                )
            ) {
                Text(stringResource(R.string.cashier_pay), fontWeight = FontWeight.Bold, fontSize = fontSizeBtn)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    // DIALOG: PILIH PRINTER
    if (showPrinterDialog) {
        val pairedDevices = printerManager.getPairedDevices()
        AlertDialog(
            onDismissRequest = { showPrinterDialog = false },
            title = { Text(stringResource(R.string.cashier_select_printer)) },
            text = {
                if (pairedDevices == null || pairedDevices.isEmpty()) {
                    Text(stringResource(R.string.cashier_no_paired_devices))
                } else {
                    val deviceList = pairedDevices.toList()
                    LazyColumn {
                        items(deviceList.size) { index: Int ->
                            val device = deviceList[index]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (printerManager.connect(device)) {
                                            printerManager.saveLastConnectedMac(context, device.address)
                                            Toast.makeText(context, context.getString(R.string.cashier_connected, device.name), Toast.LENGTH_SHORT).show()
                                            showPrinterDialog = false
                                        } else {
                                            Toast.makeText(context, context.getString(R.string.cashier_connect_failed), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(vertical = 12.dp)
                            ) {
                                Text(device.name ?: "Unknown", fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (printerManager.isConnected()) {
                        printerManager.disconnect()
                        Toast.makeText(context, context.getString(R.string.cashier_disconnected), Toast.LENGTH_SHORT).show()
                    }
                    showPrinterDialog = false
                }) { Text(stringResource(R.string.cashier_cancel)) }
            }
        )
    }

    // DIALOG: PREVIEW STRUK + CETAK + KASBON + SHARE WA
    if (showPreviewStruk) {
        val tanggal = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val sharedPref = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        val namaToko = sharedPref.getString("nama_toko", context.getString(R.string.default_shop_name))
            ?: context.getString(R.string.default_shop_name)
        val nomorToko = sharedPref.getString("nomor_toko", "") ?: ""

        var showKasbonDialog by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPreviewStruk = false },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(text = namaToko.uppercase(), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, textAlign = TextAlign.Center)
                    if (nomorToko.isNotEmpty()) {
                        Text(text = "WA: $nomorToko", fontSize = 12.sp, color = Color.Gray, textAlign = TextAlign.Center)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "================================", fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 10.sp)
                    Text(text = stringResource(R.string.cashier_welcome), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(text = stringResource(R.string.cashier_happy_shopping), fontSize = 11.sp, textAlign = TextAlign.Center)
                    Text(text = tanggal, fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(top = 2.dp))
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "--------------------------------", fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 10.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listKeranjang.forEach { item ->
                        val subtotal = item.jumlah * item.hargaJualAktif
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = item.barang.nama, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${item.jumlah} x @${CurrencyHelper.formatAuto(item.hargaJualAktif)}",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                text = CurrencyHelper.formatAuto(subtotal),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "--------------------------------", fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 10.sp)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.cashier_receipt_total), fontSize = 14.sp)
                        Text(CurrencyHelper.formatAuto(totalBayar), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.cashier_receipt_cash), fontSize = 13.sp)
                        Text(CurrencyHelper.formatAuto(uangBayar), fontSize = 13.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.cashier_receipt_change), fontSize = 13.sp)
                        Text(
                            text = CurrencyHelper.formatAuto(kembalian),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "================================", fontSize = 14.sp, textAlign = TextAlign.Center, lineHeight = 10.sp)
                    Text(text = stringResource(R.string.cashier_thank_you), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text(text = stringResource(R.string.cashier_visit_again), fontSize = 11.sp, textAlign = TextAlign.Center, color = Color.Gray)

                    Spacer(modifier = Modifier.height(10.dp))

                    StrukActionButtons(
                        onPrintClick = {
                            printerManager.printReceipt(namaToko, nomorToko, listKeranjang, totalBayar, uangBayar, kembalian)
                            if (uangBayar >= totalBayar && totalBayar > 0) {
                                simpanTransaksiDanStok()
                            }
                            showPreviewStruk = false
                        },
                        onSaveDebtClick = {
                            if (listKeranjang.isEmpty() || totalBayar <= 0) {
                                Toast.makeText(context, context.getString(R.string.cashier_empty_cart_error), Toast.LENGTH_SHORT).show()
                            } else {
                                showKasbonDialog = true
                            }
                        },
                        onShareWaClick = {
                            CetakStrukHelper.shareStrukWA(
                                context = context,
                                items = listKeranjang,
                                total = totalBayar,
                                bayar = uangBayar,
                                kembali = kembalian,
                                labelTotal = context.getString(R.string.wa_receipt_total),
                                labelBayar = context.getString(R.string.wa_receipt_paid),
                                labelKembali = context.getString(R.string.wa_receipt_change),
                                labelTerimaKasih = context.getString(R.string.wa_receipt_thanks)
                            )
                            if (uangBayar >= totalBayar && totalBayar > 0) {
                                simpanTransaksiDanStok()
                            }
                            showPreviewStruk = false
                        },
                        onDismiss = { showPreviewStruk = false }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {}
        )

        if (showKasbonDialog) {
            var namaPelanggan by remember { mutableStateOf("") }
            var nomorHpPelanggan by remember { mutableStateOf("") }
            var dpText by remember { mutableStateOf(if (uangBayar in 1 until totalBayar) uangBayar.toString() else "") }
            var errorMsg by remember { mutableStateOf("") }

            val dpValue = dpText.filter { it.isDigit() }.toIntOrNull() ?: 0
            val sisaHutang = (totalBayar - dpValue).coerceAtLeast(0)

            AlertDialog(
                onDismissRequest = { showKasbonDialog = false },
                title = { Text(stringResource(R.string.debt_dialog_title), fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${stringResource(R.string.cashier_receipt_total)}: ${CurrencyHelper.formatAuto(totalBayar)}",
                            fontWeight = FontWeight.SemiBold
                        )

                        OutlinedTextField(
                            value = namaPelanggan,
                            onValueChange = {
                                namaPelanggan = it
                                errorMsg = ""
                            },
                            label = { Text(stringResource(R.string.customer_name_label)) },
                            singleLine = true,
                            isError = errorMsg.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = nomorHpPelanggan,
                            onValueChange = { nomorHpPelanggan = it },
                            label = { Text(stringResource(R.string.buyer_phone)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = dpText,
                            onValueChange = { dpText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(stringResource(R.string.dp_optional)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = stringResource(
                                R.string.remaining_amount,
                                CurrencyHelper.formatAuto(sisaHutang)
                            ),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )

                        if (errorMsg.isNotEmpty()) {
                            Text(errorMsg, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val namaClean = namaPelanggan.trim()
                            if (namaClean.isEmpty()) {
                                errorMsg = context.getString(R.string.customer_name_required)
                                return@Button
                            }

                            val berhasil = simpanKasbonDariStruk(
                                context = context,
                                dbHelper = dbHelper,
                                namaPembeli = namaClean,
                                nomorHP = nomorHpPelanggan,
                                items = listKeranjang,
                                total = totalBayar,
                                dp = dpValue
                            )

                            if (berhasil) {
                                simpanTransaksiDanStok(prefixDetail = "KASBON - $namaClean")
                                onKasbonSaved()
                                showKasbonDialog = false
                                showPreviewStruk = false
                            }
                        }
                    ) {
                        Text(stringResource(R.string.save_as_debt))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showKasbonDialog = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            )
        }
    }

    // DIALOG: UPDATE HARGA
    if (showUpdatePriceDialog) {
        AlertDialog(
            onDismissRequest = {
                showUpdatePriceDialog = false
                Toast.makeText(context, context.getString(R.string.cashier_transaction_success), Toast.LENGTH_SHORT).show()
                listKeranjang = emptyList()
                nominalUang = ""
            },
            title = { Text(stringResource(R.string.cashier_update_price_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.cashier_new_prices_found, pendingUpdates.size))
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(pendingUpdates.size) { i: Int ->
                            val (id, newPrice) = pendingUpdates[i]
                            val barang = dbHelper.getAllBarang().firstOrNull { it.id == id }
                            if (barang != null) {
                                Text(
                                    "- ${barang.nama}: ${CurrencyHelper.formatAuto(barang.hargaJual)} → ${CurrencyHelper.formatAuto(newPrice)}",
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.cashier_update_price_prompt), fontSize = 12.sp, color = Color.Gray)
                }
            },
            confirmButton = {
                Button(onClick = {
                    pendingUpdates.forEach { (id, newPrice) ->
                        dbHelper.updateHargaJualBarang(id, newPrice)
                    }
                    showUpdatePriceDialog = false
                    Toast.makeText(context, context.getString(R.string.cashier_transaction_price_updated), Toast.LENGTH_SHORT).show()
                    listKeranjang = emptyList()
                    nominalUang = ""
                }) {
                    Text(stringResource(R.string.cashier_yes_update))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showUpdatePriceDialog = false
                    Toast.makeText(context, context.getString(R.string.cashier_transaction_success), Toast.LENGTH_SHORT).show()
                    listKeranjang = emptyList()
                    nominalUang = ""
                }) {
                    Text(stringResource(R.string.cashier_no))
                }
            }
        )
    }
}
