package com.example.shm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DetailSahamScreen(
    kodeSaham: String,
    viewModel: SahamViewModel,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    val daftarRiwayat by viewModel.riwayatOrderList.collectAsState()
    var tampilkanKonfirmasiHapus by remember { mutableStateOf(false) }

    val warnaHijau = Color(0xFF1B873F)
    val warnaMerah = Color(0xFFC62828)
    val formatterWaktu = remember {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
    }

    val totalBuy = daftarRiwayat.filter { it.jenisOrder == "BUY" }.sumOf { it.totalNilai }
    val totalSell = daftarRiwayat.filter { it.jenisOrder == "SELL" }.sumOf { it.totalNilai }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // 1. HEADER HALAMAN RIWAYAT ORDER
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = onKembali) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
                Column {
                    Text(
                        text = "Riwayat Order (${daftarRiwayat.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Catatan transaksi BUY & SELL (SQLite)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }

            if (daftarRiwayat.isNotEmpty()) {
                IconButton(onClick = { tampilkanKonfirmasiHapus = true }) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Bersihkan Semua Riwayat",
                        tint = warnaMerah
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. KARTU RINGKASAN TOTAL BUY & TOTAL SELL
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Pembelian (BUY)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Text(
                        text = viewModel.formatRupiahLong(totalBuy),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = warnaHijau
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Penjualan (SELL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                    Text(
                        text = viewModel.formatRupiahLong(totalSell),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = warnaMerah
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 3. DAFTAR LENGKAP RIWAYAT TRANSAKSI
        if (daftarRiwayat.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Belum Ada Riwayat Transaksi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Setiap order BUY atau SELL yang Anda konfirmasi akan otomatis tercatat di sini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(daftarRiwayat) { order ->
                    val isBuy = order.jenisOrder == "BUY"
                    val warnaOrder = if (isBuy) warnaHijau else warnaMerah
                    val waktuTeks = formatterWaktu.format(Date(order.waktuTransaksi))

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${order.jenisOrder} ${order.kodeSaham} • ${order.jumlahLot} Lot",
                                    fontWeight = FontWeight.Bold,
                                    color = warnaOrder,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Harga: ${viewModel.formatRupiah(order.hargaEksekusi)} / lbr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                                Text(
                                    text = waktuTeks,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = viewModel.formatRupiahLong(order.totalNilai),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = warnaOrder
                                )
                                Text(
                                    text = "Bersih (incl. fee)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray
                                )
                            }
                        }
                    }
                }
            }
        }

        // DIALOG KONFIRMASI HAPUS SEMUA RIWAYAT
        if (tampilkanKonfirmasiHapus) {
            AlertDialog(
                onDismissRequest = { tampilkanKonfirmasiHapus = false },
                title = { Text(text = "Bersihkan Riwayat Order") },
                text = { Text(text = "Yakin ingin menghapus seluruh catatan transaksi BUY dan SELL?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.hapusSemuaRiwayatOrder()
                            tampilkanKonfirmasiHapus = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = warnaMerah)
                    ) {
                        Text("Hapus Semua")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { tampilkanKonfirmasiHapus = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}
