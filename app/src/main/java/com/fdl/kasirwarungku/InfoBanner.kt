package com.fdl.kasirwarungku

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Data class untuk banner
data class BannerInfo(
    val titleRes: Int,         // ✅ String resource ID (multi-bahasa)
    val message: String,       // Pesan yang sudah di-format
    val backgroundColor: Color,
    val textColor: Color
)

// Komponen Banner yang reusable
@Composable
fun InfoBanner(
    bannerInfo: BannerInfo,
    onClick: (() -> Unit)? = null
) {
    val config = LocalConfiguration.current
    val screenWidthDp = config.screenWidthDp
    
    // ✅ RESPONSIVE sizing
    val iconSize = when {
        screenWidthDp < 360 -> 20.sp
        screenWidthDp <= 400 -> 22.sp
        screenWidthDp <= 600 -> 24.sp
        else -> 28.sp
    }
    
    val titleFontSize = when {
        screenWidthDp < 360 -> 11.sp
        screenWidthDp <= 400 -> 12.sp
        screenWidthDp <= 600 -> 13.sp
        else -> 14.sp
    }
    
    val messageFontSize = when {
        screenWidthDp < 360 -> 10.sp
        screenWidthDp <= 400 -> 11.sp
        screenWidthDp <= 600 -> 12.sp
        else -> 13.sp
    }
    
    val cardPadding = when {
        screenWidthDp < 360 -> 8.dp
        screenWidthDp <= 400 -> 10.dp
        screenWidthDp <= 600 -> 12.dp
        else -> 14.dp
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = bannerInfo.backgroundColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = { onClick?.invoke() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // ✅ Title dari string resource (multi-bahasa)
                Text(
                    text = stringResource(bannerInfo.titleRes),
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Bold,
                    color = bannerInfo.textColor
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = bannerInfo.message,
                    fontSize = messageFontSize,
                    color = bannerInfo.textColor.copy(alpha = 0.85f)
                )
            }
        }
    }
}

// ✅ Factory functions dengan string resource (multi-bahasa)
object BannerFactory {
    
    fun stokMenipis(jumlahBarang: Int): BannerInfo {
        val message = if (jumlahBarang == 0) {
            "✅"  // Akan di-override di UI
        } else {
            String.format("%d", jumlahBarang)
        }
        return BannerInfo(
            titleRes = R.string.low_stock_title,
            message = message,
            backgroundColor = Color(0xFFFFF3E0),
            textColor = Color(0xFFE65100)
        )
    }
    
    fun penjualanHariIni(totalPenjualan: Int, jumlahTransaksi: Int): BannerInfo {
        val formattedTotal = String.format("%,d", totalPenjualan).replace(",", ".")
        return BannerInfo(
            titleRes = R.string.today_sales_title,
            message = "Rp $formattedTotal ($jumlahTransaksi transaksi)",
            backgroundColor = Color(0xFFE8F5E9),
            textColor = Color(0xFF2E7D32)
        )
    }
    
    fun totalHutang(totalHutang: Int, jumlahKasbon: Int): BannerInfo {
        val formattedTotal = String.format("%,d", totalHutang).replace(",", ".")
        return BannerInfo(
            titleRes = R.string.total_debt_title,
            message = "Rp $formattedTotal ($jumlahKasbon kasbon)",
            backgroundColor = Color(0xFFFFEBEE),
            textColor = Color(0xFFC62828)
        )
    }
    
    fun daftarBelanja(jumlahItem: Int): BannerInfo {
        return BannerInfo(
            titleRes = R.string.shopping_list_title,
            message = "$jumlahItem item perlu dibeli",
            backgroundColor = Color(0xFFE3F2FD),
            textColor = Color(0xFF1565C0)
        )
    }
}