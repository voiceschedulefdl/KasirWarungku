package com.fdl.kasirwarungku

// Data class untuk item di keranjang/struk
data class ItemKeranjang(
    val barang: BarangModel,
    var jumlah: Int,
    var hargaJualAktif: Int
)