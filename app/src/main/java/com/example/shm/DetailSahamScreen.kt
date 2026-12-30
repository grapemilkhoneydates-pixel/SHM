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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.KeyboardType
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
    val saham = viewModel.daftarSaham.find { it.kode == kodeSaham }
    val jumlahLot = viewModel.keranjangLot[kodeSaham] ?: 0
    val hargaPasar = viewModel.hargaPasarAktif[kodeSaham] ?: (saham?.hargaPerLembar ?: 0)
    val targetJual = viewModel.targetJualMap[kodeSaham] ?: hargaPasar
    val nilaiTick = SahamHelper.hitungTick(targetJual)
    val statusHit = viewModel.dapatkanTeksStatusHit(kodeSaham)
    val sudahHit = viewModel.waktuKenaTargetMap.containsKey(kodeSaham)
    val riwayatHarga = viewModel.riwayatHargaMap[kodeSaham] ?: emptyList()

    var teksTargetManual by remember(kodeSaham, targetJual) {
        mutableStateOf(targetJual.toString())
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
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
        // 1. HEADER LAYAR KEDUA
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
                        text = kodeSaham,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (saham != null) {
                        Text(
                            text = saham.namaPerusahaan,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                    }
                }
            }

            IconButton(onClick = { viewModel.perbaruiSemuaHargaLive(context) }) {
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

        Spacer(modifier = Modifier.height(10.dp))

        if (saham != null) {
            // 2. PANEL CHART TEKNIKAL TRADINGVIEW
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "Chart Teknikal: IDX:$kodeSaham",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    TradingViewChart(
                        kodeSaham = kodeSaham,
                        viewModel = viewModel
                    )

                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. TABEL RINGKAS: PRICE | TARGET | HIT
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Price",
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Target",
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Hit",
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = viewModel.formatRupiah(hargaPasar),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = viewModel.formatRupiah(targetJual),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = warnaHijau,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = statusHit,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = if (sudahHit) warnaHijau else Color.Gray,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. KONTROL TARGET MANUAL, TICK IDX, & LOT
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Ubah Target Manual atau Tick (Rp $nilaiTick)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = teksTargetManual,
                            onValueChange = { teksBaru ->
                                if (teksBaru.all { it.isDigit() }) {
                                    teksTargetManual = teksBaru
                                }
                            },
                            label = { Text("Target Manual (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val angkaManual = teksTargetManual.toIntOrNull()
                                if (angkaManual != null && angkaManual > 0) {
                                    viewModel.aturTargetJual(kodeSaham, angkaManual)
                                }
                            }
                        ) {
                            Text("Set")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.ubahTargetSesuaiTick(kodeSaham, naik = false) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaMerah),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "- TICK (Rp $nilaiTick)")
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { viewModel.ubahTargetSesuaiTick(kodeSaham, naik = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaHijau),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "+ TICK (Rp $nilaiTick)")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val modalTotal = jumlahLot * hargaPasar * 100
                    Text(
                        text = "Lot: $jumlahLot  •  Subtotal: ${viewModel.formatRupiah(modalTotal)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.kurangiLot(kodeSaham) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaMerah),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "- Lot")
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { viewModel.tambahLot(kodeSaham) },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaHijau),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "+ Lot")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. POTENSI UNTUNG/RUGI DI TARGET & PREDIKSI TREN
            val modalTotal = jumlahLot * hargaPasar * 100
            val nilaiTargetTotal = jumlahLot * targetJual * 100
            val potensiTarget = nilaiTargetTotal - modalTotal
            val persenTarget = if (modalTotal > 0) {
                (potensiTarget.toDouble() / modalTotal.toDouble()) * 100.0
            } else {
                0.0
            }

            val hargaPrediksi = SahamHelper.hitungPrediksiHarga(riwayatHarga, hargaPasar)
            val selisihPrediksi = hargaPrediksi - hargaPasar
            val arahTren = when {
                selisihPrediksi > 0 -> "BULLISH (Potensi Naik)"
                selisihPrediksi < 0 -> "BEARISH (Potensi Turun)"
                else -> "SIDEWAYS (Stabil)"
            }
            val warnaTren = when {
                selisihPrediksi > 0 -> warnaHijau
                selisihPrediksi < 0 -> warnaMerah
                else -> Color.Gray
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    if (jumlahLot > 0) {
                        val warnaTarget = if (potensiTarget >= 0) warnaHijau else warnaMerah
                        val tandaPlus = if (potensiTarget > 0) "+" else ""
                        val teksPersen = String.format(Locale.US, "%.2f", persenTarget)

                        Text(
                            text = "Potensi Untung/Rugi di Target",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$tandaPlus${viewModel.formatRupiah(potensiTarget)} ($tandaPlus$teksPersen%)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = warnaTarget
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                    }

                    Text(
                        text = "Prediksi Tren Sesi Berikutnya",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Estimasi: ${viewModel.formatRupiah(hargaPrediksi)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = warnaTren
                    )
                    Text(
                        text = "Sinyal: $arahTren",
                        style = MaterialTheme.typography.bodySmall,
                        color = warnaTren
                    )

                    if (jumlahLot > 0) {
                        val potensiDariPrediksi = (jumlahLot * hargaPrediksi * 100) - modalTotal
                        Text(
                            text = "Proyeksi: ${viewModel.formatRupiah(potensiDariPrediksi)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. TOMBOL SIMULASI TES HIT & NOTIFIKASI
            Button(
                onClick = { viewModel.simulasiHargaPasarNaik(context, kodeSaham) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Simulasi Harga Naik +1 Tick (Tes Hit & Notif)")
            }
        }
    }
}
