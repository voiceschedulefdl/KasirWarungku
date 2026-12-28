package com.fdl.kasirwarungku

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.os.Build
import android.util.Log
import android.widget.Toast
import java.io.IOException
import java.io.OutputStream
import java.util.UUID

class BluetoothPrinterManager(private val context: Context) {

    @Suppress("DEPRECATION")
    private val bluetoothAdapter: BluetoothAdapter? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
        } else {
            BluetoothAdapter.getDefaultAdapter()
        }

    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    private var isConnected = false

    private val PRINTER_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val CMD_INIT = byteArrayOf(0x1B, 0x40)
    private val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val CMD_ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02)
    private val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val CMD_DOUBLE_HEIGHT = byteArrayOf(0x1B, 0x21, 0x10)
    private val CMD_NORMAL_SIZE = byteArrayOf(0x1B, 0x21, 0x00)
    private val CMD_FEED_PAPER = byteArrayOf(0x0A, 0x0A, 0x0A)
    private val CMD_CUT_PAPER = byteArrayOf(0x1D, 0x56, 0x00)

    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): Set<BluetoothDevice>? = bluetoothAdapter?.bondedDevices

    fun isConnected(): Boolean = isConnected

    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice): Boolean {
        return try {
            bluetoothSocket = device.createRfcommSocketToServiceRecord(PRINTER_UUID)
            bluetoothSocket?.connect()
            outputStream = bluetoothSocket?.outputStream
            isConnected = true
            true
        } catch (e: IOException) {
            Log.e("BluetoothPrinter", "Gagal connect: ${e.message}")
            isConnected = false
            false
        }
    }

    fun disconnect() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
            isConnected = false
        } catch (e: IOException) {
            Log.e("BluetoothPrinter", "Gagal disconnect: ${e.message}")
        }
    }

    fun autoConnect(macAddress: String): Boolean {
        if (macAddress.isBlank()) return false
        if (!isBluetoothEnabled()) return false

        val pairedDevices = getPairedDevices() ?: return false
        val targetDevice = pairedDevices.firstOrNull { it.address == macAddress } ?: return false

        return connect(targetDevice)
    }

    fun getLastConnectedMac(context: Context): String {
        val prefs = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        return prefs.getString("last_printer_mac", "") ?: ""
    }

    fun saveLastConnectedMac(context: Context, macAddress: String) {
        val prefs = context.getSharedPreferences("AppPreferences", Context.MODE_PRIVATE)
        prefs.edit().putString("last_printer_mac", macAddress).apply()
    }

    private fun sendData(data: ByteArray) {
        if (isConnected && outputStream != null) {
            try {
                outputStream?.write(data)
                outputStream?.flush()
            } catch (e: IOException) {
                Log.e("BluetoothPrinter", "Gagal kirim: ${e.message}")
                isConnected = false
            }
        }
    }

    fun printReceipt(
        namaToko: String,
        nomorToko: String,
        items: List<ItemKeranjang>,
        total: Int,
        bayar: Int,
        kembalian: Int
    ) {
        if (!isConnected) {
            Toast.makeText(context, context.getString(R.string.printer_not_connected), Toast.LENGTH_LONG).show()
            return
        }

        try {
            val labelTotal = context.getString(R.string.cashier_receipt_total).uppercase()
            val labelBayar = context.getString(R.string.cashier_receipt_cash)
            val labelKembali = context.getString(R.string.cashier_receipt_change)
            val labelTerimaKasih = context.getString(R.string.cashier_thank_you)

            sendData(CMD_INIT)
            sendData(CMD_ALIGN_CENTER)
            sendData(CMD_BOLD_ON)
            sendData(CMD_DOUBLE_HEIGHT)
            sendData("$namaToko\n".toByteArray(Charsets.UTF_8))
            sendData(CMD_NORMAL_SIZE)
            sendData(CMD_BOLD_OFF)
            if (nomorToko.isNotBlank()) sendData("WA: $nomorToko\n".toByteArray(Charsets.UTF_8))
            sendData("--------------------------------\n".toByteArray(Charsets.UTF_8))

            sendData(CMD_ALIGN_LEFT)
            for (item in items) {
                val subtotal = item.hargaJualAktif * item.jumlah
                val namaBarang = item.barang.nama
                val hargaFmt = CurrencyHelper.formatAuto(item.hargaJualAktif)
                val subtotalFmt = CurrencyHelper.formatAuto(subtotal)
                sendData("$namaBarang\n".toByteArray(Charsets.UTF_8))
                sendData("  ${item.jumlah} x $hargaFmt = $subtotalFmt\n".toByteArray(Charsets.UTF_8))
            }

            sendData("--------------------------------\n".toByteArray(Charsets.UTF_8))
            sendData(CMD_ALIGN_RIGHT)
            sendData(CMD_BOLD_ON)
            sendData("$labelTotal: ${CurrencyHelper.formatAuto(total)}\n".toByteArray(Charsets.UTF_8))
            sendData(CMD_BOLD_OFF)
            sendData("$labelBayar: ${CurrencyHelper.formatAuto(bayar)}\n".toByteArray(Charsets.UTF_8))
            sendData("$labelKembali: ${CurrencyHelper.formatAuto(kembalian)}\n".toByteArray(Charsets.UTF_8))
            sendData("--------------------------------\n".toByteArray(Charsets.UTF_8))
            sendData(CMD_ALIGN_CENTER)
            sendData("$labelTerimaKasih\n".toByteArray(Charsets.UTF_8))
            sendData(CMD_FEED_PAPER)
            sendData(CMD_CUT_PAPER)

            Toast.makeText(context, context.getString(R.string.printer_print_success), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.belanja_error_format, e.message ?: ""),
                Toast.LENGTH_LONG
            ).show()
            Log.e("BluetoothPrinter", "Error: ${e.message}")
        }
    }
}
