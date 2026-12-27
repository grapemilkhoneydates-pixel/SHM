package com.example.shm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.shm.ui.theme.SHMTheme
import java.util.Locale


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SHMTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val navController = rememberNavController()
                    val sharedViewModel: SahamViewModel = viewModel()

                    NavHost(
                        navController = navController,
                        startDestination = "watchlist",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        // Rute 1: Halaman Utama Watchlist
                        composable("watchlist") {
                            Greeting(
                                name = "IDX LQ45",
                                viewModel = sharedViewModel,
                                onPilihSaham = { kodeSaham ->
                                    navController.navigate("detail/$kodeSaham")
                                }
                            )
                        }

                        // Rute 2: Halaman Detail Saham
                        composable("detail/{kodeSaham}") { backStackEntry ->
                            val kode = backStackEntry.arguments?.getString("kodeSaham") ?: ""
                            DetailSahamScreen(
                                kodeSaham = kode,
                                viewModel = sharedViewModel,
                                onKembali = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(
    name: String,
    modifier: Modifier = Modifier,
    viewModel: SahamViewModel = viewModel(),
    onPilihSaham: (String) -> Unit = {}
) {
    //Warna khas aplikasi investasi
    val warnaHijauSaham = Color(0xFF1B873F)
    val warnaMerahSaham = Color(0xFFC62828)
    val context = LocalContext.current

    var tampilkanDialogTambah by remember { mutableStateOf(false) }
    var inputKodeBaru by remember { mutableStateOf("") }
    var inputNamaBaru by remember { mutableStateOf("") }

    Column(modifier = modifier.padding(16.dp)) {
        // Judul utama dengan tipografi besar & tebal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "IDX LQ45",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = { tampilkanDialogTambah = true},
                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Saham"
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Saham")
            }
        }
        Spacer(modifier = Modifier.height(1.dp))

        // Kartu kutipan internet plus tombol refresh
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(1.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = viewModel.kutipanHariIni,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    viewModel.muatKutipanBaru()
                    viewModel.perbaruiSemuaHargaLive(context)
                }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Muat ulang kutipan"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(1.dp))

        // Kotak pencarian dengan ikon kaca pembesar
        OutlinedTextField(
            value = viewModel.kataKunci,
            onValueChange = { teksBaru -> viewModel.ubahKataKunci(teksBaru) },
            label = { Text("Cari kode atau nama saham...")},
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Ikon Cari"
                )
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(1.dp))

        // Daftar Kartu saham
        // Daftar Kartu Saham Lengkap Susuai Skema Anda
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(viewModel.sahamTersaring) { saham ->
                val jumlahLot = viewModel.keranjangLot[saham.kode] ?: 0
                val hargaLive = viewModel.hargaPasarAktif[saham.kode] ?: saham.hargaPerLembar
                val targetJual = viewModel.targetJualMap[saham.kode] ?: hargaLive
                val nilaiTick = SahamHelper.hitungTick(targetJual)
                val statusHit = viewModel.dapatkanTeksStatusHit(saham.kode)
                val sudahHit = viewModel.waktuKenaTargetMap.containsKey(saham.kode)
                val totalBeli = jumlahLot * hargaLive * 100
                val riwayatHarga = viewModel.riwayatHargaMap[saham.kode] ?: emptyList()
                val hargaPrediksi = SahamHelper.hitungPrediksiHarga(riwayatHarga, hargaLive)
                val selisihPrediksi = hargaPrediksi - hargaLive
                val arahTren = when {
                    selisihPrediksi > 0 -> "BULLISH"
                    selisihPrediksi < 0 -> "BEARISH"
                    else -> "SIDEWAYS"
                }
                val warnaTren = when {
                    selisihPrediksi > 0 -> warnaHijauSaham
                    selisihPrediksi < 0 -> warnaMerahSaham
                    else -> Color.Gray
                }

                // State kotak ketik target manual untuk masing-masing kartu saham
                var teksTargetManual by remember(targetJual) {
                    mutableStateOf(targetJual.toString())
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clickable { onPilihSaham(saham.kode)}
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Nama Emiten & Kode Saham
                        Text(
                            text = "${saham.kode} - ${saham.namaPerusahaan}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = warnaHijauSaham
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // 1. TABEL: PRICE | TARGET | HIT
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Price",
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = "Target",
                                fontWeight = FontWeight.Bold,
                                color = Color.Green,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = "Hit",
                                fontWeight = FontWeight.Bold,
                                color = warnaHijauSaham,
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = viewModel.formatRupiah(hargaLive),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = viewModel.formatRupiah(targetJual),
                                fontWeight = FontWeight.Bold,
                                color = Color.Green,
                                modifier = Modifier.weight(1f)
                            )

                            Text(
                                text = statusHit,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (sudahHit) warnaHijauSaham else Color.Gray,
                                modifier = Modifier.weight(1.2f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        //2. UBAH TARGET MANUAL + TOMBOL SET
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
                                label = { Text("Ubah Target Manual") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val angkaManual = teksTargetManual.toIntOrNull()
                                    if (angkaManual != null && angkaManual > 0) {
                                        viewModel.aturTargetJual(saham.kode, angkaManual)
                                    }
                                }
                            ) {
                                Text("Set")
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. TOMBOL - TARGET | + TARGET (Sesuai Tick)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.ubahTargetSesuaiTick(saham.kode, naik = false) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "- TICK")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { viewModel.ubahTargetSesuaiTick(saham.kode, naik = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "+ TICK")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.kurangiLot(saham.kode) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "- Lot")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {viewModel.tambahLot(saham.kode) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "+ Lot")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 5. INFO KEPEMILIKAN LOT & SUBTOTAL
                        Text(
                            text = "Lot: $jumlahLot | Subtotal: ${viewModel.formatRupiah(totalBeli)}",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (jumlahLot > 0) {
                            val nilaiTargetTotal = jumlahLot * targetJual * 100
                            val potensiTarget = nilaiTargetTotal - totalBeli
                            val persenTarget = if (totalBeli > 0) {
                                (potensiTarget.toDouble() / totalBeli.toDouble()) * 100.0
                            } else {
                                0.0
                            }
                            val warnaTarget = if (potensiTarget >= 0) warnaHijauSaham else warnaMerahSaham
                            val tandaPlus = if (potensiTarget > 0) "+" else ""
                            val teksPersen = String.format(Locale.US, "%.2f", persenTarget)

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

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
                        }


                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                        Text(
                            text = "Prediksi",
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
                            val potensiDariPrediksi = (jumlahLot * hargaPrediksi * 100) - totalBeli
                            Text(
                                text = "Proyeksi: ${viewModel.formatRupiah(potensiDariPrediksi)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Kartu Ringkasan Total Bawah
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Portofolio",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = viewModel.formatRupiah(viewModel.totalSemuaPortofolio),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = warnaHijauSaham
                    )
                }

                Button(
                    onClick = { viewModel.resetSemua() },
                    colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham)
                ) {
                    Text(text = "Reset")
                }
            }
        }

        //Dialog Pop-Up untuk Menambah Kode Saham Baru
        if (tampilkanDialogTambah) {
            AlertDialog(
                onDismissRequest = { tampilkanDialogTambah = false },
                title = {Text(text = "Tambah Emiten Baru (IDX)") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = inputKodeBaru,
                            onValueChange = { inputKodeBaru = it },
                            label = { Text("Kode Saham (contoh: ANTM)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = inputNamaBaru,
                            onValueChange = {inputNamaBaru = it },
                            label = { Text("Nama Perusahaan (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (inputKodeBaru.isNotBlank()) {
                                viewModel.tambahSahamBaru(context, inputKodeBaru, inputNamaBaru)
                                inputKodeBaru = ""
                                inputNamaBaru = ""
                                tampilkanDialogTambah = false
                            }
                        }
                    ) {
                        Text("Simpan & Cek Harga")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { tampilkanDialogTambah = false }) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SHMTheme {
        Greeting("Android")
    }
}
data class Saham(
    val kode: String,
    val namaPerusahaan: String,
    val hargaPerLembar: Int
)