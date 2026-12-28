package com.fdl.kasirwarungku

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.widget.Toast
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object CetakStrukHelper {

    private val PRINTER_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    fun getPairedPrinters(context: Context): List<BluetoothDevice> {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        @Suppress("DEPRECATION")
        val bluetoothAdapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()

        return try {
            val devices = bluetoothAdapter?.bondedDevices
            devices?.toList() ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun buatTeksStruk(
        context: Context,
        items: List<ItemStruk>,
        total: Int,
        bayar: Int,
        kembali: Int,
        labelTotal: String = context.getString(R.string.wa_receipt_total),
        labelBayar: String = context.getString(R.string.wa_receipt_paid),
        labelKembali: String = context.getString(R.string.wa_receipt_change),
        labelTerimaKasih: String = context.getString(R.string.wa_receipt_thanks)
    ): String {
        val sharedPref = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        val defaultShop = context.getString(R.string.default_shop_name)
        val namaToko = sharedPref.getString("nama_toko", defaultShop) ?: defaultShop
        val nomorToko = sharedPref.getString("nomor_toko", "") ?: ""

        val sb = StringBuilder()
        sb.append("================================\n")

        val barisNamaToko = namaToko.chunked(32)
        for (baris in barisNamaToko) {
            val spasi = (32 - baris.length) / 2
            val pad = " ".repeat(if (spasi > 0) spasi else 0)
            sb.append("$pad$baris\n")
        }

        if (nomorToko.isNotBlank()) {
            val teksNomor = "HP/WA: $nomorToko"
            val barisNomor = teksNomor.chunked(32)
            for (baris in barisNomor) {
                val spasi = (32 - baris.length) / 2
                val pad = " ".repeat(if (spasi > 0) spasi else 0)
                sb.append("$pad$baris\n")
            }
        }

        sb.append("================================\n\n")

        for (item in items) {
            val totalItem = item.harga * item.jumlah
            sb.append("${item.nama}\n")
            sb.append(
                "${item.jumlah} x ${CurrencyHelper.formatAuto(item.harga)} = ${CurrencyHelper.formatAuto(totalItem)}\n"
            )
        }

        sb.append("--------------------------------\n")
        sb.append("$labelTotal   : ${CurrencyHelper.formatAuto(total)}\n")
        sb.append("$labelBayar   : ${CurrencyHelper.formatAuto(bayar)}\n")
        sb.append("$labelKembali : ${CurrencyHelper.formatAuto(kembali)}\n")
        sb.append("================================\n")
        sb.append("  $labelTerimaKasih\n")
        sb.append("================================\n\n\n")

        return sb.toString()
    }

    fun buatPesanStrukWA(
        namaToko: String,
        nomorToko: String,
        tanggal: String,
        items: List<ItemKeranjang>,
        total: Int,
        bayar: Int,
        kembali: Int,
        labelTotal: String,
        labelBayar: String,
        labelKembali: String,
        labelTerimaKasih: String
    ): String {
        return buildString {
            appendLine("*${namaToko.uppercase(Locale.getDefault())}*")
            if (nomorToko.isNotBlank()) appendLine("WA: $nomorToko")
            appendLine("==========================")
            appendLine(tanggal)
            appendLine("------------------------------")
            items.forEach { item ->
                val subtotal = item.jumlah * item.hargaJualAktif
                appendLine("*${item.barang.nama}*")
                appendLine(
                    "${item.jumlah} x ${CurrencyHelper.formatAuto(item.hargaJualAktif)} = ${CurrencyHelper.formatAuto(subtotal)}"
                )
            }
            appendLine("------------------------------")
            appendLine("$labelTotal   : *${CurrencyHelper.formatAuto(total)}*")
            appendLine("$labelBayar   : ${CurrencyHelper.formatAuto(bayar)}")
            appendLine("$labelKembali : *${CurrencyHelper.formatAuto(kembali)}*")
            appendLine("==========================")
            appendLine(labelTerimaKasih)
        }
    }

    fun shareStrukWA(
        context: Context,
        items: List<ItemKeranjang>,
        total: Int,
        bayar: Int,
        kembali: Int,
        nomorTujuan: String = "",
        labelTotal: String = context.getString(R.string.wa_receipt_total),
        labelBayar: String = context.getString(R.string.wa_receipt_paid),
        labelKembali: String = context.getString(R.string.wa_receipt_change),
        labelTerimaKasih: String = context.getString(R.string.wa_receipt_thanks)
    ) {
        val sharedPref = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        val defaultShop = context.getString(R.string.default_shop_name)
        val namaToko = sharedPref.getString("nama_toko", defaultShop) ?: defaultShop
        val nomorToko = sharedPref.getString("nomor_toko", "") ?: ""
        val tanggal = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

        val pesan = buatPesanStrukWA(
            namaToko = namaToko,
            nomorToko = nomorToko,
            tanggal = tanggal,
            items = items,
            total = total,
            bayar = bayar,
            kembali = kembali,
            labelTotal = labelTotal,
            labelBayar = labelBayar,
            labelKembali = labelKembali,
            labelTerimaKasih = labelTerimaKasih
        )

        val phoneClean = nomorTujuan.replace(Regex("[^0-9]"), "")
        val uri = Uri.parse("https://api.whatsapp.com/send?phone=$phoneClean&text=${Uri.encode(pesan)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)

        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, context.getString(R.string.kasbon_failed), Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan(context: Context, receiver: BroadcastReceiver): Boolean {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        @Suppress("DEPRECATION")
        val adapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()

        if (adapter == null || !adapter.isEnabled) return false

        val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)
        context.registerReceiver(receiver, filter)

        if (adapter.isDiscovering) {
            adapter.cancelDiscovery()
        }
        return adapter.startDiscovery()
    }

    @SuppressLint("MissingPermission")
    fun stopScan(context: Context, receiver: BroadcastReceiver) {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        @Suppress("DEPRECATION")
        val adapter = bluetoothManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()

        if (adapter?.isDiscovering == true) {
            adapter.cancelDiscovery()
        }
        try {
            context.unregisterReceiver(receiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @SuppressLint("MissingPermission")
    fun cetakKeBluetooth(context: Context, device: BluetoothDevice, teksStruk: String) {
        Thread {
            var socket: BluetoothSocket? = null
            var outputStream: OutputStream? = null
            try {
                socket = device.createRfcommSocketToServiceRecord(PRINTER_UUID)
                socket.connect()
                outputStream = socket.outputStream

                outputStream.write(byteArrayOf(0x1B, 0x40))
                outputStream.write(byteArrayOf(0x1B, 0x45, 0x01))
                outputStream.write(teksStruk.toByteArray(Charsets.UTF_8))
                outputStream.write(byteArrayOf(0x1B, 0x45, 0x00))
                outputStream.write(byteArrayOf(0x0A, 0x0A, 0x0A))
                outputStream.flush()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                try {
                    outputStream?.close()
                    socket?.close()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }.start()
    }
}
