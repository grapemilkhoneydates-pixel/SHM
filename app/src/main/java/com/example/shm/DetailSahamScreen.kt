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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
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
import java.util.Locale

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
    val riwayatHarga = viewModel.riwayatHargaMap[kodeSaham] ?: emptyList()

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Baris Judul + Tombol Kembali + Tombol Refresh Harga Live
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onKembali) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
                Text(
                    text = "Analisis: $kodeSaham",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(onClick = {viewModel.perbaruiSemuaHargaLive(context) }) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Perbarui Harga Live"
                )
            }
        }
        if (viewModel.sedangMemuatHarga) {
            Text(
                text = "Menyinkronkan harga pasar dari internet...",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (saham != null) {
            val modalTotal = jumlahLot * saham.hargaPerLembar * 100
            val nilaiPasarTotal = jumlahLot * hargaPasar * 100
            val untungRugiSekarang = nilaiPasarTotal - modalTotal
            val persenSekarang = if (modalTotal > 0) {
                (untungRugiSekarang.toDouble() / modalTotal.toDouble()) * 100.0
            } else {
                0.0
            }

            // Kartu Info Harga Pasar & Lot
            // 1. Kartu Data Harga Live & Potensi Untung/Rugi Saat Ini
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = saham.namaPerusahaan,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Harga Beli Acuan: ${viewModel.formatRupiah(saham.hargaPerLembar)}")
                    Text(
                        text = "Harga Pasar (Live): ${viewModel.formatRupiah(hargaPasar)}",
                        fontWeight = FontWeight.Bold,
                        color = warnaHijau
                    )
                    Text(text = "Kepemilikan: $jumlahLot lot (Modal: ${viewModel.formatRupiah(modalTotal)})")

                    if (jumlahLot > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val warnaPnl = if (untungRugiSekarang >= 0) warnaHijau else warnaMerah
                        val labelPnl = if (untungRugiSekarang >= 0) "Floating Profit" else "Floating Loss"
                        val teksPersen = String.format(Locale.US, "%.2f", persenSekarang)

                        Text(
                            text = "$labelPnl: ${viewModel.formatRupiah(untungRugiSekarang)} ($teksPersen%)",
                            fontWeight = FontWeight.Bold,
                            color = warnaPnl
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            //2. Kartu Prediksi Tren Harga
            val hargaPrediksi = SahamHelper.hitungPrediksiHarga(riwayatHarga, hargaPasar)
            val selisihPrediksi = hargaPrediksi - hargaPasar
            val arahTren = when {
                selisihPrediksi > 0 -> "Bullish (Potensi Naik)"
                selisihPrediksi < 0 -> "Bearish (Potensi Turun)"
                else -> "Sideways (Stabil)"
            }
            val warnaTren = when {
                selisihPrediksi > 0 -> warnaHijau
                selisihPrediksi < 0 -> warnaMerah
                else -> Color.Gray
            }

            // Kartu Pengatur Target Jual Sesuai Tick
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Prediksi Tren Sesi Berikutnya",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Estimasi Harga: ${viewModel.formatRupiah(hargaPrediksi)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = warnaTren
                    )
                    Text(
                        text = "Sinyal Tren (5 Hari): $arahTren",
                        style = MaterialTheme.typography.bodyMedium,
                        color = warnaTren
                    )
                    if (jumlahLot > 0) {
                        val potensiDariPrediksi = (jumlahLot * hargaPrediksi * 100) - modalTotal
                        Text(
                            text = "Proyeksi Untung/Rugi Prediksi: ${
                                viewModel.formatRupiah(
                                    potensiDariPrediksi
                                )
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            // 3. Kartu Target Jual Sesuai Tick Simulasi Notifikasi
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Atur Target Jual (Tick: Rp $nilaiTick)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Target Jual: ${viewModel.formatRupiah(targetJual)}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row {
                        Button(
                            onClick = { viewModel.ubahTargetSesuaiTick(kodeSaham, naik = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaMerah)
                        ) {
                           Text(text = "- 1 Tick")
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { viewModel.ubahTargetSesuaiTick(kodeSaham, naik = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaHijau)
                        ) {
                            Text(text = "+ 1 Tick")
                        }
                    }

                    if (jumlahLot > 0) {
                        val potensiTarget = (jumlahLot * targetJual * 100) - modalTotal
                        val persenTarget = (potensiTarget.toDouble() / modalTotal.toDouble()) * 100.0
                        val warnaTarget = if (potensiTarget >=0) warnaHijau else warnaMerah
                        val teksPersenTarget = String.format(Locale.US, "%.2f", persenTarget)

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Potensi Untung/Rugi di Target: ${viewModel.formatRupiah(potensiTarget)} ($teksPersenTarget%)",
                            fontWeight = FontWeight.Bold,
                            color = warnaTarget
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { viewModel.simulasiHargaPasarNaik(context, kodeSaham) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Simulasi Harga Naik +1 Tick (Tes Notifikasi")
            }
        }
    }
}





