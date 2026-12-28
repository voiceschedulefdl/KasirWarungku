package com.fdl.kasirwarungku

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

private fun formatTransactionDetail(rawDetail: String, debtPrefix: String): String {
    var result = rawDetail
    if (result.startsWith("KASBON - ", ignoreCase = true)) {
        result = "$debtPrefix - " + result.removeRange(0, "KASBON - ".length)
    }
    return Regex("""@Rp\s*([0-9.,]+)""").replace(result) { match ->
        val digits = match.groupValues[1].filter { it.isDigit() }.toIntOrNull()
        if (digits != null) "@${CurrencyHelper.formatAuto(digits)}" else match.value
    }
}

@Composable
fun LaporanScreen(dbHelper: DatabaseHelper) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp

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

    val titleFontSize = when {
        isSmallScreen -> 15.sp
        isMediumScreen -> 16.sp
        else -> 18.sp
    }

    val summaryFontSize = when {
        isSmallScreen -> 12.sp
        isMediumScreen -> 13.sp
        else -> 14.sp
    }

    val omsetFontSize = when {
        isSmallScreen -> 19.sp
        isMediumScreen -> 21.sp
        else -> 22.sp
    }

    var listTransaksi by remember { mutableStateOf(listOf<TransaksiModel>()) }
    var filterPeriode by remember { mutableStateOf("Semua") }

    fun refreshLaporan() {
        listTransaksi = dbHelper.getAllTransaksi()
    }

    LaunchedEffect(Unit) {
        refreshLaporan()
    }

    val semuaText = stringResource(R.string.semua)
    val hariIniText = stringResource(R.string.hari_ini)
    val bulanIniText = stringResource(R.string.bulan_ini)
    val debtPrefixText = stringResource(R.string.tab_debt).uppercase(Locale.getDefault())

    val periodeLabel = when (filterPeriode) {
        "Hari Ini" -> hariIniText
        "Bulan Ini" -> bulanIniText
        else -> semuaText
    }

    val filteredTransaksi = remember(listTransaksi, filterPeriode) {
        val dateFormatDB = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateFormatUI = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val monthFormatDB = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val monthFormatUI = SimpleDateFormat("MM/yyyy", Locale.getDefault())

        val now = Date()
        val todayStrDB = dateFormatDB.format(now)
        val todayStrUI = dateFormatUI.format(now)
        val currentMonthDB = monthFormatDB.format(now)
        val currentMonthUI = monthFormatUI.format(now)

        when (filterPeriode) {
            "Hari Ini" -> listTransaksi.filter { trx ->
                trx.tanggal.startsWith(todayStrDB) || trx.tanggal == todayStrUI
            }
            "Bulan Ini" -> listTransaksi.filter { trx ->
                trx.tanggal.startsWith(currentMonthDB) || trx.tanggal.contains(currentMonthUI)
            }
            else -> listTransaksi
        }
    }

    val totalOmset = remember(filteredTransaksi) {
        filteredTransaksi.sumOf { it.total }
    }

    val topProduct = remember(filteredTransaksi) {
        val productCounts = mutableMapOf<String, Int>()
        filteredTransaksi.forEach { trx ->
            val itemsDetail = trx.detail.split(";", ",")
            itemsDetail.forEach { item ->
                val cleaned = item.substringAfter("|", item).trim()
                val parts = cleaned.split(" x")
                if (parts.isNotEmpty()) {
                    val namaBarang = parts[0].trim()
                    val qtyPart = if (parts.size > 1) parts[1].split(" ")[0].toIntOrNull() ?: 1 else 1
                    if (namaBarang.isNotEmpty()) {
                        productCounts[namaBarang] = (productCounts[namaBarang] ?: 0) + qtyPart
                    }
                }
            }
        }
        productCounts.maxByOrNull { it.value }?.key ?: "-"
    }

    fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.kasbon_failed), Toast.LENGTH_SHORT).show()
        }
    }

    fun shareLaporan() {
        val stringBuilder = StringBuilder()
        stringBuilder.append("=== ${context.getString(R.string.laporan_penjualan).uppercase(Locale.getDefault())} ===\n")
        stringBuilder.append("${context.getString(R.string.report_period_label)}: $periodeLabel\n")
        stringBuilder.append("${context.getString(R.string.total_pendapatan)}: ${CurrencyHelper.formatAuto(totalOmset)}\n")
        stringBuilder.append("${context.getString(R.string.total_transaksi)}: ${filteredTransaksi.size}\n")
        stringBuilder.append("${context.getString(R.string.produk_terlaris)}: $topProduct\n\n")
        stringBuilder.append("--- ${context.getString(R.string.riwayat_transaksi).uppercase(Locale.getDefault())} ---\n")

        filteredTransaksi.forEach { t ->
            val formattedDetail = formatTransactionDetail(t.detail, debtPrefixText)
            stringBuilder.append("${t.tanggal} | ${CurrencyHelper.formatAuto(t.total)}\n")
            stringBuilder.append("${context.getString(R.string.report_detail_label)}: $formattedDetail\n\n")
        }

        try {
            val fileName = "Laporan_Kasir_${System.currentTimeMillis()}.txt"
            val file = File(context.cacheDir, fileName)
            FileOutputStream(file).use {
                it.write(stringBuilder.toString().toByteArray())
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(Intent.createChooser(intent, context.getString(R.string.export)))
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, context.getString(R.string.kasbon_failed), Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = outerPadding,
            top = outerPadding,
            end = outerPadding,
            bottom = outerPadding + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "header") {
            ShopHeader()
        }

        item(key = "title_export") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.laporan_penjualan),
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                Button(
                    onClick = { shareLaporan() },
                    modifier = Modifier.heightIn(min = 36.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.export),
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        item(key = "filter_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Semua" to semuaText,
                    "Hari Ini" to hariIniText,
                    "Bulan Ini" to bulanIniText
                ).forEach { (periodeKey, periodeText) ->
                    OutlinedButton(
                        onClick = { filterPeriode = periodeKey },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (filterPeriode == periodeKey) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = periodeText,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false
                        )
                    }
                }
            }
        }

        item(key = "summary_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(cardPadding)) {
                    Text(
                        text = "${stringResource(R.string.total_pendapatan)} ($periodeLabel)",
                        fontSize = summaryFontSize,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = CurrencyHelper.formatAuto(totalOmset),
                        fontSize = omsetFontSize,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${stringResource(R.string.total_transaksi)}: ${filteredTransaksi.size}",
                        fontSize = 11.sp
                    )
                    Text(
                        text = "🏆 ${stringResource(R.string.produk_terlaris)}: $topProduct",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(key = "history_title") {
            Text(
                text = stringResource(R.string.riwayat_transaksi),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (filteredTransaksi.isEmpty()) {
            item(key = "empty_history") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.belum_ada_transaksi),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filteredTransaksi, key = { it.id }) { trx ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = trx.tanggal,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = CurrencyHelper.formatAuto(trx.total),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatTransactionDetail(trx.detail, debtPrefixText),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        item(key = "footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 12.dp),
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
                        .clickable { openUrl("https://devpaijo-voice.carrd.co/") }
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
                    modifier = Modifier.clickable { openUrl("https://devpaijo-privacy.carrd.co/") }
                )
            }
        }
    }
}
