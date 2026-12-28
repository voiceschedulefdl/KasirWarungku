package com.fdl.kasirwarungku

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BarangModel(val id: Int, val nama: String, val hargaModal: Int, val stok: Int, val hargaJual: Int)
data class TransaksiModel(val id: Int, val tanggal: String, val detail: String, val total: Int)
data class KasbonModel(
    val id: Int, val namaPembeli: String, val nomorHP: String, val detail: String,
    val total: Int, val sisaHutang: Int, val tanggal: String, val jam: String, val status: String
)
data class BelanjaModel(val id: Int, val namaBarang: String, val jumlah: String, val tanggal: String)
data class ImportPreviewItem(
    val nama: String, val modal: Int, val jual: Int, val stok: Int,
    val isExisting: Boolean, val existingId: Int? = null, val warning: String? = null
)
data class BarangImportRow(
    val nama: String,
    val modal: Int,
    val jual: Int,
    val stok: Int
)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    companion object {
        private const val DATABASE_NAME = "KasirWarung.db"
        private const val DATABASE_VERSION = 6

        private const val TABLE_BARANG = "tb_barang"
        private const val KEY_ID = "id"; private const val KEY_NAMA = "nama"
        private const val KEY_MODAL = "harga_modal"; private const val KEY_STOK = "stok"; private const val KEY_JUAL = "harga_jual"

        private const val TABLE_TRANSAKSI = "tb_transaksi"
        private const val KEY_TRX_ID = "id"; private const val KEY_TRX_TGL = "tanggal"
        private const val KEY_TRX_DETAIL = "detail"; private const val KEY_TRX_TOTAL = "total"

        private const val TABLE_KASBON = "tb_kasbon"
        private const val KEY_BON_ID = "id"; private const val KEY_BON_NAMA = "nama_pembeli"
        private const val KEY_BON_NOMOR_HP = "nomor_hp"; private const val KEY_BON_DETAIL = "detail"
        private const val KEY_BON_TOTAL = "total"; private const val KEY_BON_SISA = "sisa_hutang"
        private const val KEY_BON_TGL = "tanggal"; private const val KEY_BON_JAM = "jam"; private const val KEY_BON_STATUS = "status"

        private const val TABLE_PEMBAYARAN = "tb_pembayaran"
        private const val KEY_PAY_ID = "id"; private const val KEY_PAY_KASBON_ID = "kasbon_id"
        private const val KEY_PAY_JUMLAH = "jumlah_bayar"; private const val KEY_PAY_TGL = "tanggal_bayar"
        private const val KEY_PAY_KETERANGAN = "keterangan"

        private const val TABLE_BELANJA = "tb_belanja"
        private const val KEY_BL_ID = "id"; private const val KEY_BL_NAMA = "nama_barang"
        private const val KEY_BL_JUMLAH = "jumlah"; private const val KEY_BL_TGL = "tanggal"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL("CREATE TABLE $TABLE_BARANG ($KEY_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_NAMA TEXT, $KEY_MODAL INTEGER, $KEY_STOK INTEGER, $KEY_JUAL INTEGER)")
        db?.execSQL("CREATE TABLE $TABLE_TRANSAKSI ($KEY_TRX_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_TRX_TGL TEXT, $KEY_TRX_DETAIL TEXT, $KEY_TRX_TOTAL INTEGER)")
        db?.execSQL("CREATE TABLE $TABLE_KASBON ($KEY_BON_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_BON_NAMA TEXT, $KEY_BON_NOMOR_HP TEXT, $KEY_BON_DETAIL TEXT, $KEY_BON_TOTAL INTEGER, $KEY_BON_SISA INTEGER, $KEY_BON_TGL TEXT, $KEY_BON_JAM TEXT, $KEY_BON_STATUS TEXT)")
        db?.execSQL("CREATE TABLE $TABLE_PEMBAYARAN ($KEY_PAY_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_PAY_KASBON_ID INTEGER, $KEY_PAY_JUMLAH INTEGER, $KEY_PAY_TGL TEXT, $KEY_PAY_KETERANGAN TEXT)")
        db?.execSQL("CREATE TABLE $TABLE_BELANJA ($KEY_BL_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_BL_NAMA TEXT, $KEY_BL_JUMLAH TEXT, $KEY_BL_TGL TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            db?.execSQL("ALTER TABLE $TABLE_KASBON ADD COLUMN $KEY_BON_NOMOR_HP TEXT DEFAULT ''")
            db?.execSQL("ALTER TABLE $TABLE_KASBON ADD COLUMN $KEY_BON_SISA INTEGER DEFAULT 0")
            db?.execSQL("CREATE TABLE IF NOT EXISTS $TABLE_PEMBAYARAN ($KEY_PAY_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_PAY_KASBON_ID INTEGER, $KEY_PAY_JUMLAH INTEGER, $KEY_PAY_TGL TEXT, $KEY_PAY_KETERANGAN TEXT)")
        }
        if (oldVersion < 4) db?.execSQL("ALTER TABLE $TABLE_KASBON ADD COLUMN $KEY_BON_JAM TEXT DEFAULT ''")
        if (oldVersion < 6) {
            db?.execSQL("DROP TABLE IF EXISTS $TABLE_BELANJA")
            db?.execSQL("CREATE TABLE $TABLE_BELANJA ($KEY_BL_ID INTEGER PRIMARY KEY AUTOINCREMENT, $KEY_BL_NAMA TEXT, $KEY_BL_JUMLAH TEXT, $KEY_BL_TGL TEXT)")
        }
    }

    // === FITUR BARANG ===
    fun tambahBarang(nama: String, modal: Int, stok: Int, jual: Int): Long {
        val db = writableDatabase
        val v = ContentValues().apply { put(KEY_NAMA, nama); put(KEY_MODAL, modal); put(KEY_STOK, stok); put(KEY_JUAL, jual) }
        val id = db.insert(TABLE_BARANG, null, v)
        return id
    }

    fun getAllBarang(): List<BarangModel> {
        val list = mutableListOf<BarangModel>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM $TABLE_BARANG ORDER BY $KEY_ID DESC", null)
        if (c.moveToFirst()) do {
            list.add(BarangModel(c.getInt(0), c.getString(1) ?: "Unknown", c.getInt(2), c.getInt(3), c.getInt(4)))
        } while (c.moveToNext())
        c.close()
        return list
    }

    fun updateBarang(id: Int, nama: String, modal: Int, jual: Int, stok: Int): Int {
        val db = writableDatabase
        val v = ContentValues().apply { put(KEY_NAMA, nama); put(KEY_MODAL, modal); put(KEY_JUAL, jual); put(KEY_STOK, stok) }
        return db.update(TABLE_BARANG, v, "$KEY_ID=?", arrayOf(id.toString()))
    }

    fun updateHargaJualBarang(barangId: Int, hargaJualBaru: Int) {
        val db = writableDatabase
        val cv = ContentValues().apply { put(KEY_JUAL, hargaJualBaru) }
        db.update(TABLE_BARANG, cv, "$KEY_ID=?", arrayOf(barangId.toString()))
    }

    fun hapusBarang(id: Int) {
        val db = writableDatabase
        db.delete(TABLE_BARANG, "$KEY_ID=?", arrayOf(id.toString()))
    }

    // === FITUR IMPORT ===
    fun parseImportText(aiText: String): List<ImportPreviewItem> {
        val db = readableDatabase
        val existingMap = mutableMapOf<String, Int>()
        val existingCursor = db.rawQuery("SELECT $KEY_ID, LOWER(TRIM($KEY_NAMA)) FROM $TABLE_BARANG", null)
        if (existingCursor.moveToFirst()) {
            do {
                val id = existingCursor.getInt(0)
                val key = existingCursor.getString(1)
                if (!key.isNullOrBlank() && key !in existingMap) existingMap[key] = id
            } while (existingCursor.moveToNext())
        }
        existingCursor.close()

        val result = mutableListOf<ImportPreviewItem>()
        val lines = aiText.split("\n")
        for (line in lines) {
            val trimmedLine = line.trim()
            if (trimmedLine.isEmpty()) continue
            val lowerLine = trimmedLine.lowercase()
            if (lowerLine.startsWith("nama") || lowerLine.startsWith("no.") || lowerLine.startsWith("-")) continue
            val parts = trimmedLine.split(",", ";").map { it.trim() }
            if (parts.size >= 3) {
                val nama = parts[0]
                    .replace(Regex("^\\d+[\\.\\)]?\\s*"), "")
                    .replace(Regex("[\\-•*]"), "")
                    .replace(Regex("(?i)(modal|harga|jual|beli|stok|qty|jumlah|rp|idr)"), "")
                    .trim()
                if (nama.length < 2) continue
                val modal = parts[1].replace(Regex("[^\\d]"), "").toIntOrNull() ?: 0
                val (jual, stok) = if (parts.size >= 4) {
                    Pair(
                        parts[2].replace(Regex("[^\\d]"), "").toIntOrNull() ?: 0,
                        parts[3].replace(Regex("[^\\d]"), "").toIntOrNull() ?: 0
                    )
                } else {
                    Pair(0, parts[2].replace(Regex("[^\\d]"), "").toIntOrNull() ?: 0)
                }
                if (modal == 0 && stok == 0) continue

                val existingId = existingMap[nama.lowercase()]
                val isExisting = existingId != null
                var warning: String? = null
                if (jual > 0 && modal > jual) warning = "Modal > Jual"
                if (jual == 0) warning = "Harga jual kosong"
                result.add(ImportPreviewItem(nama, modal, jual, stok, isExisting, existingId, warning))
            }
        }
        return result
    }

    fun executeImport(items: List<ImportPreviewItem>): Pair<Int, Int> {
        val db = writableDatabase
        var sukses = 0
        var warningCount = 0
        db.beginTransaction()
        try {
            for (item in items) {
                if (item.warning != null) warningCount++
                val v = ContentValues().apply {
                    put(KEY_NAMA, item.nama)
                    put(KEY_MODAL, item.modal)
                    put(KEY_JUAL, item.jual)
                    put(KEY_STOK, item.stok)
                }
                if (item.isExisting && item.existingId != null) {
                    db.update(TABLE_BARANG, v, "$KEY_ID=?", arrayOf(item.existingId.toString()))
                } else {
                    db.insert(TABLE_BARANG, null, v)
                }
                sukses++
            }
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            db.endTransaction()
        }
        return Pair(sukses, warningCount)
    }

    fun importBarangBatch(items: List<BarangImportRow>): Int {
        if (items.isEmpty()) return 0
        val db = writableDatabase
        var berhasil = 0

        db.beginTransaction()
        try {
            val sql = """
                INSERT INTO $TABLE_BARANG (
                    $KEY_NAMA, $KEY_MODAL, $KEY_STOK, $KEY_JUAL
                ) VALUES (?, ?, ?, ?)
            """.trimIndent()
            val stmt = db.compileStatement(sql)

            for (item in items) {
                val namaClean = item.nama.trim()
                if (namaClean.isEmpty()) continue

                stmt.clearBindings()
                stmt.bindString(1, namaClean)
                stmt.bindLong(2, item.modal.coerceAtLeast(0).toLong())
                stmt.bindLong(3, item.stok.coerceAtLeast(0).toLong())
                stmt.bindLong(4, item.jual.coerceAtLeast(0).toLong())

                if (stmt.executeInsert() != -1L) berhasil++
            }
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            db.endTransaction()
        }
        return berhasil
    }

    // === FITUR TRANSAKSI ===
    fun simpanTransaksi(tgl: String, detail: String, total: Int): Long {
        val db = writableDatabase
        val v = ContentValues().apply { put(KEY_TRX_TGL, tgl); put(KEY_TRX_DETAIL, detail); put(KEY_TRX_TOTAL, total) }
        return db.insert(TABLE_TRANSAKSI, null, v)
    }

    fun getAllTransaksi(): List<TransaksiModel> {
        val list = mutableListOf<TransaksiModel>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM $TABLE_TRANSAKSI ORDER BY $KEY_TRX_ID DESC", null)
        if (c.moveToFirst()) do {
            list.add(TransaksiModel(c.getInt(0), c.getString(1) ?: "", c.getString(2) ?: "", c.getInt(3)))
        } while (c.moveToNext())
        c.close()
        return list
    }

    // === FITUR KASBON ===
    fun tambahKasbon(namaPembeli: String, nomorHP: String, detail: String, total: Int, tgl: String, jam: String): Long {
        val db = writableDatabase
        val v = ContentValues().apply {
            put(KEY_BON_NAMA, namaPembeli); put(KEY_BON_NOMOR_HP, nomorHP); put(KEY_BON_DETAIL, detail)
            put(KEY_BON_TOTAL, total); put(KEY_BON_SISA, total); put(KEY_BON_TGL, tgl); put(KEY_BON_JAM, jam)
            put(KEY_BON_STATUS, "BELUM LUNAS")
        }
        return db.insert(TABLE_KASBON, null, v)
    }

    fun tambahKasbonDenganDP(
        namaPembeli: String,
        nomorHP: String,
        detail: String,
        total: Int,
        dp: Int,
        tgl: String,
        jam: String,
        forceHutang: Boolean = true
    ): Long {
        val db = writableDatabase
        val totalAman = total.coerceAtLeast(0)
        val dpAman = dp.coerceIn(0, totalAman)
        val sisa = (totalAman - dpAman).coerceAtLeast(0)
        val status = if (!forceHutang && sisa == 0) "LUNAS" else "BELUM LUNAS"

        db.beginTransaction()
        var kasbonId = -1L
        try {
            val v = ContentValues().apply {
                put(KEY_BON_NAMA, namaPembeli)
                put(KEY_BON_NOMOR_HP, nomorHP)
                put(KEY_BON_DETAIL, detail)
                put(KEY_BON_TOTAL, totalAman)
                put(KEY_BON_SISA, sisa)
                put(KEY_BON_TGL, tgl)
                put(KEY_BON_JAM, jam)
                put(KEY_BON_STATUS, status)
            }
            kasbonId = db.insert(TABLE_KASBON, null, v)

            if (kasbonId != -1L && dpAman > 0) {
                val pay = ContentValues().apply {
                    put(KEY_PAY_KASBON_ID, kasbonId)
                    put(KEY_PAY_JUMLAH, dpAman)
                    put(KEY_PAY_TGL, "$tgl $jam")
                    put(KEY_PAY_KETERANGAN, "Titip bayar / Cicilan awal")
                }
                db.insert(TABLE_PEMBAYARAN, null, pay)
            }
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            e.printStackTrace()
            kasbonId = -1L
        } finally {
            db.endTransaction()
        }
        return kasbonId
    }

    fun bayarCicilanKasbon(
        kasbonId: Int,
        jumlahBayar: Int,
        keterangan: String = "Titip bayar / Cicilan"
    ): Boolean {
        if (jumlahBayar <= 0) return false
        val db = writableDatabase
        db.beginTransaction()
        var sukses = false
        try {
            val c = db.rawQuery(
                "SELECT $KEY_BON_SISA FROM $TABLE_KASBON WHERE $KEY_BON_ID=?",
                arrayOf(kasbonId.toString())
            )
            if (!c.moveToFirst()) {
                c.close()
                return false
            }
            val sisaLama = c.getInt(0).coerceAtLeast(0)
            c.close()

            val bayarAman = jumlahBayar.coerceAtMost(sisaLama)
            val sisaBaru = (sisaLama - bayarAman).coerceAtLeast(0)
            val statusBaru = if (sisaBaru == 0) "LUNAS" else "BELUM LUNAS"

            val v = ContentValues().apply {
                put(KEY_BON_SISA, sisaBaru)
                put(KEY_BON_STATUS, statusBaru)
            }
            db.update(TABLE_KASBON, v, "$KEY_BON_ID=?", arrayOf(kasbonId.toString()))

            val tglBayar = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val pay = ContentValues().apply {
                put(KEY_PAY_KASBON_ID, kasbonId)
                put(KEY_PAY_JUMLAH, bayarAman)
                put(KEY_PAY_TGL, tglBayar)
                put(KEY_PAY_KETERANGAN, keterangan)
            }
            db.insert(TABLE_PEMBAYARAN, null, pay)

            db.setTransactionSuccessful()
            sukses = true
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            db.endTransaction()
        }
        return sukses
    }

    fun updateKasbon(id: Int, namaPembeli: String, nomorHP: String, detail: String, total: Int, sisaHutang: Int) {
        val db = writableDatabase
        val totalAman = total.coerceAtLeast(0)
        val sisaAman = sisaHutang.coerceIn(0, totalAman)
        val status = if (sisaAman == 0) "LUNAS" else "BELUM LUNAS"
        val v = ContentValues().apply {
            put(KEY_BON_NAMA, namaPembeli)
            put(KEY_BON_NOMOR_HP, nomorHP)
            put(KEY_BON_DETAIL, detail)
            put(KEY_BON_TOTAL, totalAman)
            put(KEY_BON_SISA, sisaAman)
            put(KEY_BON_STATUS, status)
        }
        db.update(TABLE_KASBON, v, "$KEY_BON_ID=?", arrayOf(id.toString()))
    }

    fun getSemuaKasbon(): List<KasbonModel> {
        val list = mutableListOf<KasbonModel>()
        val db = readableDatabase
        val c = db.rawQuery("SELECT * FROM $TABLE_KASBON ORDER BY $KEY_BON_ID DESC", null)
        if (c.moveToFirst()) do {
            list.add(KasbonModel(c.getInt(0), c.getString(1) ?: "", c.getString(2) ?: "", c.getString(3) ?: "", c.getInt(4), c.getInt(5), c.getString(6) ?: "", c.getString(7) ?: "", c.getString(8) ?: ""))
        } while (c.moveToNext())
        c.close()
        return list
    }

    fun lunasiKasbon(id: Int) {
        val db = writableDatabase
        val v = ContentValues().apply { put(KEY_BON_STATUS, "LUNAS"); put(KEY_BON_SISA, 0) }
        db.update(TABLE_KASBON, v, "$KEY_BON_ID=?", arrayOf(id.toString()))
    }

    fun hapusKasbon(id: Int) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_PEMBAYARAN, "$KEY_PAY_KASBON_ID=?", arrayOf(id.toString()))
            db.delete(TABLE_KASBON, "$KEY_BON_ID=?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // === FITUR BELANJA ===
    fun tambahBelanja(nama: String, jumlah: String): Long {
        val db = writableDatabase
        val tgl = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        val v = ContentValues().apply { put(KEY_BL_NAMA, nama); put(KEY_BL_JUMLAH, jumlah); put(KEY_BL_TGL, tgl) }
        return db.insert(TABLE_BELANJA, null, v)
    }

    fun getSemuaBelanja(): List<BelanjaModel> {
        val list = mutableListOf<BelanjaModel>()
        val db = readableDatabase
        try {
            val c = db.rawQuery("SELECT * FROM $TABLE_BELANJA ORDER BY $KEY_BL_ID DESC", null)
            if (c.moveToFirst()) do {
                list.add(BelanjaModel(c.getInt(0), c.getString(1) ?: "Barang", c.getString(2) ?: "0", c.getString(3) ?: SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())))
            } while (c.moveToNext())
            c.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun hapusBelanja(id: Int) {
        val db = writableDatabase
        db.delete(TABLE_BELANJA, "$KEY_BL_ID=?", arrayOf(id.toString()))
    }

    fun getBarangStokMenipis(): List<BarangModel> {
        val list = mutableListOf<BarangModel>()
        val db = readableDatabase
        try {
            val c = db.rawQuery("SELECT * FROM $TABLE_BARANG WHERE $KEY_STOK <= 5 ORDER BY $KEY_STOK ASC", null)
            if (c.moveToFirst()) do {
                list.add(BarangModel(c.getInt(0), c.getString(1) ?: "Unknown", c.getInt(2), c.getInt(3), c.getInt(4)))
            } while (c.moveToNext())
            c.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    fun sinkronkanBelanjaStokMenipis(): Int {
        val db = writableDatabase
        val tgl = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
        var added = 0

        db.beginTransaction()
        try {
            val lowStock = mutableListOf<BarangModel>()
            val c = db.rawQuery("SELECT * FROM $TABLE_BARANG WHERE $KEY_STOK <= 5 ORDER BY $KEY_STOK ASC", null)
            if (c.moveToFirst()) {
                do { lowStock.add(BarangModel(c.getInt(0), c.getString(1) ?: "Unknown", c.getInt(2), c.getInt(3), c.getInt(4))) } while (c.moveToNext())
            }
            c.close()

            val existingNames = mutableSetOf<String>()
            val cb = db.rawQuery("SELECT LOWER(TRIM($KEY_BL_NAMA)) FROM $TABLE_BELANJA", null)
            if (cb.moveToFirst()) {
                do { val n = cb.getString(0); if (!n.isNullOrBlank()) existingNames.add(n) } while (cb.moveToNext())
            }
            cb.close()

            for (b in lowStock) {
                val key = b.nama.trim().lowercase()
                if (key !in existingNames) {
                    val v = ContentValues().apply { put(KEY_BL_NAMA, b.nama); put(KEY_BL_JUMLAH, "Sisa: ${b.stok} (Perlu restock)"); put(KEY_BL_TGL, tgl) }
                    db.insert(TABLE_BELANJA, null, v); existingNames.add(key); added++
                }
            }

            val allBarang = mutableMapOf<String, Int>()
            val ca = db.rawQuery("SELECT LOWER(TRIM($KEY_NAMA)), $KEY_STOK FROM $TABLE_BARANG", null)
            if (ca.moveToFirst()) {
                do { val k = ca.getString(0); if (!k.isNullOrBlank()) allBarang[k] = ca.getInt(1) } while (ca.moveToNext())
            }
            ca.close()

            val cBel = db.rawQuery("SELECT $KEY_BL_ID, LOWER(TRIM($KEY_BL_NAMA)), $KEY_BL_JUMLAH FROM $TABLE_BELANJA", null)
            if (cBel.moveToFirst()) {
                do {
                    val id = cBel.getInt(0); val namaKey = cBel.getString(1) ?: ""; val jml = cBel.getString(2) ?: ""
                    val stokSekarang = allBarang[namaKey]
                    if (jml.contains("Perlu restock", ignoreCase = true) && stokSekarang != null && stokSekarang > 5) {
                        db.delete(TABLE_BELANJA, "$KEY_BL_ID=?", arrayOf(id.toString()))
                    }
                } while (cBel.moveToNext())
            }
            cBel.close()

            db.setTransactionSuccessful()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            db.endTransaction()
        }
        return added
    }

    // === RESET PABRIK ===
    fun resetPabrik() {
        val db = writableDatabase
        db.delete(TABLE_PEMBAYARAN, null, null); db.delete(TABLE_KASBON, null, null)
        db.delete(TABLE_TRANSAKSI, null, null); db.delete(TABLE_BARANG, null, null)
        db.delete(TABLE_BELANJA, null, null)
        db.execSQL("DELETE FROM sqlite_sequence WHERE name='$TABLE_BARANG'")
        db.execSQL("DELETE FROM sqlite_sequence WHERE name='$TABLE_TRANSAKSI'")
        db.execSQL("DELETE FROM sqlite_sequence WHERE name='$TABLE_KASBON'")
        db.execSQL("DELETE FROM sqlite_sequence WHERE name='$TABLE_PEMBAYARAN'")
        db.execSQL("DELETE FROM sqlite_sequence WHERE name='$TABLE_BELANJA'")
    }

    fun resetPabrik(context: Context) {
        try {
            val allTransaksi = getAllTransaksi(); val allBarang = getAllBarang(); val allKasbon = getSemuaKasbon()
            val sb = StringBuilder(); val df = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            sb.append("=== BACKUP DATA ===\nTanggal: ${df.format(Date())}\n\n")
            sb.append("--- BARANG ---\n"); allBarang.forEach { b -> sb.append("${b.nama}|${b.hargaModal}|${b.hargaJual}|${b.stok}\n") }
            sb.append("\n--- TRANSAKSI ---\n"); allTransaksi.forEach { t -> sb.append("${t.tanggal}|${t.total}|${t.detail}\n") }
            sb.append("\n--- KASBON ---\n"); allKasbon.forEach { k -> sb.append("${k.namaPembeli}|${k.nomorHP}|${k.total}|${k.sisaHutang}|${k.status}\n") }
            val file = File(context.cacheDir, "BACKUP_${System.currentTimeMillis()}.txt")
            FileOutputStream(file).use { it.write(sb.toString().toByteArray()) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            context.startActivity(Intent.createChooser(intent, "Simpan Backup Sebelum Reset!"))
            resetPabrik()
        } catch (e: Exception) {
            e.printStackTrace()
            resetPabrik()
        }
    }
}
