package com.example.shm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DetailSahamScreen(
    kodeSaham: String,
    viewModel: SahamViewModel,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Mencari data saham yang sesuai dengan kode yang dikirim dari layar pertama
    val saham = viewModel.daftarSaham.find { it.kode == kodeSaham }
    val jumlahLot = viewModel.keranjangLot[kodeSaham] ?: 0

    // State untuk simulasi target harga jual
    var inputTargetHarga by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onKembali) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali"
                )
            }
            Text(
                text = "Detail & Simulasi Saham",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (saham != null) {
            val modalTotal = jumlahLot * saham.hargaPerLembar * 100

            // Kartu Informasi Emiten & Kepemilikan saat ini
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${saham.kode} - ${saham.namaPerusahaan}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Harga Saat Ini: ${viewModel.formatRupiah(saham.hargaPerLembar)} / lembar")
                    Text(text = "Lot Dimiliki: $jumlahLot lot")
                    Text(
                        text = "Total Modal: ${viewModel.formatRupiah(modalTotal)}",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Bagian Kalkulator Simulasi Harga Jual
            Text(
                text = "Simulasi Target Jual",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = inputTargetHarga,
                onValueChange = { inputTargetHarga = it },
                label = { Text("Masukkan target harga per lembar (angka)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            val targetHarga = inputTargetHarga.toIntOrNull() ?: 0
            if (targetHarga > 0 && jumlahLot > 0) {
                val nilaiJual = jumlahLot * targetHarga * 100
                val selisih = nilaiJual - modalTotal
                val warnaHasil = if (selisih >= 0) Color(0xFF1B873F) else Color(0xFFC62828)
                val labelStatus = if (selisih >= 0) "Potensi Untung" else "Potensi Rugi"

                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = labelStatus, fontWeight = FontWeight.Bold)
                        Text(
                            text = viewModel.formatRupiah(selisih),
                            fontWeight = FontWeight.Bold,
                            color = warnaHasil
                        )
                    }
                }
            }
        } else if (jumlahLot == 0) {
            Text(
                text = "Tambah minimal 1 lot di halaman utama untuk menghitung simulasi untung/rugi",
                color = Color.Gray,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}




