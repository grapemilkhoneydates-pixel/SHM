package com.example.shm
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DetailSahamScreen(
    kodeSaham: String,
    viewModel: SahamViewModel,
    onKembali: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Mencari data saham yang sesuai dengan kode yang dikirim dari layar pertama
    val saham = viewModel.daftarSaham.find { it.kode == kodeSaham }
    val jumlahLot = viewModel.keranjangLot[kodeSaham] ?: 0
    val hargaPasar = viewModel.hargaPasarAktif[kodeSaham] ?: (saham?.hargaPerLembar ?: 0)
    val targetJual = viewModel.targetJualMap[kodeSaham] ?: hargaPasar
    val nilaiTick = SahamHelper.hitungTick(targetJual)

    // Peluncur permintaan izin notifikasi untuk Android 13+
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val warnaHijau = Color(0xFF1B873F)
    val warnaMerah = Color(0xFFC62828)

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
                text = "Target Jual & Alert: $kodeSaham",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (saham != null) {
            val modalTotal = jumlahLot * saham.hargaPerLembar * 100

            // Kartu Info Harga Pasar & Lot
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = saham.namaPerusahaan,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Harga Modal: ${viewModel.formatRupiah(saham.hargaPerLembar)}")
                    Text(
                        text = "Harga Pasar Sekarang: ${viewModel.formatRupiah(hargaPasar)}",
                        fontWeight = FontWeight.Bold,
                        color = warnaHijau
                    )
                    Text(text = "Kepemilikan: $jumlahLot lot (${viewModel.formatRupiah(modalTotal)})")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Kartu Pengatur Target Jual Sesuai Tick
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Atur Target Harga Jual",
                        style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Fraksi harga (1 Tick) saham ini: Rp $nilaiTick",
                        style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tombol Naik/Turun sesuai Tick
                    Row {
                        Button(
                            onClick = { viewModel.ubahTargetSesuaiTick(kodeSaham, naik = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaMerah)
                        ) {
                            Text(text = "- 1 Tick (Rp $nilaiTick)")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { viewModel.ubahTargetSesuaiTick(kodeSaham, naik = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaHijau)
                        ) {
                            Text(text = "+ 1 Tick (Rp $nilaiTick)")
                        }
                    }

                    // Hitung Potensi Untung/Rugi di Target Tersebut
                    if (jumlahLot > 0) {
                        val potensiHasil = (jumlahLot * targetJual * 100) - modalTotal
                        val warnaPotensi = if (potensiHasil >= 0) warnaHijau else warnaMerah
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Estimasi Selisih: ${viewModel.formatRupiah(potensiHasil)}",
                            color = warnaPotensi
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tombol Uji Coba Kenaikan Harga Pasar untuk Memicu Notifikasi
            Button(
                onClick = { viewModel.simulasiHargaPasarNaik(context, kodeSaham) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Simulasi Harga Pasar Naik +1 Tick (Tes Notifikasi)")
            }
        }
    }
}





