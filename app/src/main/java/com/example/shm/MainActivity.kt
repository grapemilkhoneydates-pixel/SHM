package com.example.shm

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.viewinterop.AndroidView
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
                        composable("watchlist") {
                            Greeting(
                                name = "Android",
                                viewModel = sharedViewModel,
                                onPilihSaham = { kodeSaham ->
                                    navController.navigate("detail/$kodeSaham")
                                }
                            )
                        }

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
    val warnaHijauSaham = Color(0xFF1B873F)
    val warnaMerahSaham = Color(0xFFC62828)
    val context = LocalContext.current

    var tampilkanDialogTambah by remember { mutableStateOf(false) }
    var inputKodeBaru by remember { mutableStateOf("") }
    var inputNamaBaru by remember { mutableStateOf("") }

    // Ambil 1 saham pertama yang cocok dengan pencarian (atau saham pertama jika pencarian kosong)
    val sahamAktif = viewModel.sahamTersaring.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(0.dp)
    ) {
        // 1. HEADER JUDUL + TOMBOL + SAHAM
        // BARIS ATAS TERPADU: JUDUL RINGKAS + SEARCH MINI + TOMBOL + SAHAM
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "IDX",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = viewModel.kataKunci,
                onValueChange = { teksBaru -> viewModel.ubahKataKunci(teksBaru) },
                placeholder = {
                    Text(
                        text = "Cari emiten...",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Ikon Cari"
                    )
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                singleLine = true
            )

            Button(
                onClick = { tampilkanDialogTambah = true },
                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Tambah Saham"
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(text = "Saham")
            }
        }//Row1

        Spacer(modifier = Modifier.height(-10.dp))

        // 2. KOTAK PENCARIAN EMITEN


        Spacer(modifier = Modifier.height(-10.dp))

        // 3. AREA KONTEN UTAMA (Menampilkan 1 Saham Aktif)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (sahamAktif != null) {
                val jumlahLot = viewModel.keranjangLot[sahamAktif.kode] ?: 0
                val hargaLive = viewModel.hargaPasarAktif[sahamAktif.kode] ?: sahamAktif.hargaPerLembar
                val targetJual = viewModel.targetJualMap[sahamAktif.kode] ?: hargaLive
                val nilaiTick = SahamHelper.hitungTick(targetJual)
                val statusHit = viewModel.dapatkanTeksStatusHit(sahamAktif.kode)
                val sudahHit = viewModel.waktuKenaTargetMap.containsKey(sahamAktif.kode)
                val totalBeli = jumlahLot * hargaLive * 100

                val riwayatHarga = viewModel.riwayatHargaMap[sahamAktif.kode] ?: emptyList()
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

                var teksTargetManual by remember(sahamAktif.kode, targetJual) {
                    mutableStateOf(targetJual.toString())
                }

                var teksLotManual by remember(sahamAktif.kode, jumlahLot) {
                    mutableStateOf(jumlahLot.toString())
                }


                // A. PANEL CHART CANDLESTICK UNTUK 1 SAHAM AKTIF
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(0.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "   ${sahamAktif.kode}-${sahamAktif.namaPerusahaan}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { viewModel.perbaruiSemuaHargaLive(context) }) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Segarkan Harga Live"
                                )
                            }
                        }

                        TradingViewChart(
                            kodeSaham = sahamAktif.kode,
                            viewModel = viewModel
                        )

                    }
                }

                Spacer(modifier = Modifier.height(-20.dp))

                // B. KARTU DETAIL 1 SAHAM AKTIF
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPilihSaham(sahamAktif.kode) }
                ) {
                    Column(modifier = Modifier.padding(0.dp)) {


                        Spacer(modifier = Modifier.height(0.dp))

                        // JUDUL 3 KOLOM: PRICE | TARGET (INPUT + SET) | HIT
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Price",
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                modifier = Modifier.weight(0.9f)
                            )
                            Text(
                                text = "Target (Rp)",
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                modifier = Modifier.weight(1.7f)
                            )
                            Text(
                                text = "Hit",
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // ISI 3 KOLOM: HARGA LIVE | KOTAK TARGET + SET | STATUS HIT
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Kolom 1: Price (Harga Live)
                            Text(
                                text = viewModel.formatRupiah(hargaLive),
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(0.9f)
                            )

                            // Kolom 2: Kotak Ubah Target Menyatu + Tombol Set
                            Row(
                                modifier = Modifier.weight(1.7f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedTextField(
                                    value = teksTargetManual,
                                    onValueChange = { teksBaru ->
                                        if (teksBaru.all { it.isDigit() }) {
                                            teksTargetManual = teksBaru
                                            val angkaOtomatis = teksBaru.toIntOrNull()
                                            if (angkaOtomatis != null && angkaOtomatis > 0) {
                                                viewModel.aturTargetJual(sahamAktif.kode, angkaOtomatis)
                                            }
                                        }
                                    },

                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Green
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = {
                                        val angkaManual = teksTargetManual.toIntOrNull()
                                        if (angkaManual != null && angkaManual > 0) {
                                            viewModel.aturTargetJual(sahamAktif.kode, angkaManual)
                                        }
                                    }
                                ) {
                                    Text(
                                        text = "Set",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Green
                                    )
                                }
                            }

                            // Kolom 3: Hit (Status Hari)
                            Text(
                                text = statusHit,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = if (sudahHit) Color.Green else Color.Gray,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(-10.dp))

                        Spacer(modifier = Modifier.height(-10.dp))

                        // Tombol - TICK | + TICK
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.ubahTargetSesuaiTick(sahamAktif.kode, naik = false) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "- TICK (Rp $nilaiTick)")
                            }
                            Spacer(modifier = Modifier.width(0.dp))
                            Button(
                                onClick = { viewModel.ubahTargetSesuaiTick(sahamAktif.kode, naik = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "+ TICK (Rp $nilaiTick)")
                            }
                        }

                        Spacer(modifier = Modifier.height(0.dp))

                        // Tombol - Lot | + Lot
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.kurangiLot(sahamAktif.kode) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "- Lot")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { viewModel.tambahLot(sahamAktif.kode) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "+ Lot")
                            }
                        }

                        Spacer(modifier = Modifier.height(-10.dp))

                        // Info Lot & Subtotal
                        Text(
                            text = "Lot: $jumlahLot  •  Subtotal: ${viewModel.formatRupiah(totalBeli)}",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        // Potensi Untung/Rugi di Target
                        HorizontalDivider(modifier = Modifier.padding(vertical = 0.dp))

                        val nilaiTargetTotal = jumlahLot * targetJual * 100
                        val potensiTarget = nilaiTargetTotal - totalBeli
                        val persenTarget = if (totalBeli > 0) {
                            (potensiTarget.toDouble() / totalBeli.toDouble()) * 100.0
                        } else {
                            0.0
                        }
                        val warnaTarget = if (potensiTarget >= 0) Color.Green else warnaMerahSaham
                        val tandaPlus = if (potensiTarget > 0) "+" else ""
                        val teksPersen = String.format(Locale.US, "%.2f", persenTarget)

                        Text(
                            text = "Potensi Untung/Rugi di Target",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(0.dp))

                        // SATU BARIS ROW: HASIL POTENSI (KIRI) + KOTAK INPUT LOT MANUAL (KANAN)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Kiri: Nominal Rupiah & Persentase
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(
                                    text = "$tandaPlus${viewModel.formatRupiah(potensiTarget)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Green
                                )
                                Text(
                                    text = "($tandaPlus$teksPersen%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.Green
                                )
                            }

                            // Kanan: Kotak Ketik Lot Manual + Tombol Set
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedTextField(
                                    value = teksLotManual,
                                    onValueChange = { teksBaru ->
                                        if (teksBaru.all { it.isDigit() }) {
                                            teksLotManual = teksBaru
                                        }
                                    },
                                    label = { Text("Lot") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )

                                IconButton(
                                    onClick = {
                                        val angkaLot = teksLotManual.toIntOrNull() ?: 0
                                        viewModel.aturLotManual(sahamAktif.kode, angkaLot)
                                    }
                                ) {
                                    Text(
                                        text = "Set",
                                        fontWeight = FontWeight.Bold,
                                        color = warnaHijauSaham
                                    )
                                }
                            }
                        }


                        // Prediksi Tren Sesi Berikutnya
                        HorizontalDivider(modifier = Modifier.padding(vertical = 0.dp))

                        Text(
                            text = "Prediksi Tren Sesi Berikutnya",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(0.dp))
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
            } else {
                // Jika saham yang dicari belum ada di daftar
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Emiten \"${viewModel.kataKunci}\" belum ada di watchlist.",
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                inputKodeBaru = viewModel.kataKunci.uppercase()
                                tampilkanDialogTambah = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham)
                        ) {
                            Text(text = "+ Tambahkan ${viewModel.kataKunci.uppercase()} Sekarang")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(0.dp))

        // 4. KARTU RINGKASAN TOTAL PORTOFOLIO DI BAGIAN BAWAH
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(0.dp),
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

        // Dialog Tambah Saham Baru
        if (tampilkanDialogTambah) {
            AlertDialog(
                onDismissRequest = { tampilkanDialogTambah = false },
                title = { Text(text = "Tambah Emiten Baru (IDX)") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = inputKodeBaru,
                            onValueChange = { inputKodeBaru = it },
                            label = { Text("Kode Saham (contoh: BRMS)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = inputNamaBaru,
                            onValueChange = { inputNamaBaru = it },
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
                                viewModel.ubahKataKunci(inputKodeBaru.trim().uppercase())
                                inputKodeBaru = ""
                                inputNamaBaru = ""
                                tampilkanDialogTambah = false
                            }
                        }
                    ) {
                        Text("Simpan & Tampilkan")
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

@Composable
fun TradingViewChart(
    kodeSaham: String,
    modifier: Modifier = Modifier,
    viewModel: SahamViewModel = viewModel()
) {
    val candles = viewModel.candleMap[kodeSaham] ?: emptyList()
    val hargaTerbaru = viewModel.hargaPasarAktif[kodeSaham] ?: (candles.lastOrNull()?.close?.toInt() ?: 0)
    val targetJual = (viewModel.targetJualMap[kodeSaham] ?: hargaTerbaru).toDouble()

    if (candles.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(Color(0xFF131722)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Memuat grafik candlestick $kodeSaham...",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }

    val hargaTertinggiData = candles.maxOf { it.high }
    val hargaTerendahData = candles.minOf { it.low }
    val hargaMax = if (targetJual > 0) maxOf(hargaTertinggiData, targetJual) else hargaTertinggiData
    val hargaMin = if (targetJual > 0) minOf(hargaTerendahData, targetJual) else hargaTerendahData
    val rentang = (hargaMax - hargaMin).coerceAtLeast(1.0)

    val candleHariIni = candles.last()
    val highToday = candleHariIni.high.toInt()
    val lowToday = candleHariIni.low.toInt()
    val ma5Terbaru = candles.takeLast(5).map { it.close }.average().toInt()

    val warnaBg = Color(0xFF131722)
    val warnaHijauCandle = Color(0xFF26A69A)
    val warnaMerahCandle = Color(0xFFEF5350)
    val warnaGarisMA = Color(0xFFFFB300)
    val warnaGarisTarget = Color(0xFF42A5F5)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(warnaBg)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Price: ${viewModel.formatRupiah(hargaTerbaru)}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = "High: ${viewModel.formatRupiah(highToday)}",
                color = warnaHijauCandle,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = "Low: ${viewModel.formatRupiah(lowToday)}",
                color = warnaMerahCandle,
                style = MaterialTheme.typography.labelSmall
            )
        }

        Text(
            text = "MA5 (Kuning): ${viewModel.formatRupiah(ma5Terbaru)}  |  Target (Biru): ${viewModel.formatRupiah(targetJual.toInt())}",
            color = Color.LightGray,
            style = MaterialTheme.typography.labelSmall
        )

        Spacer(modifier = Modifier.height(6.dp))



        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            val lebar = size.width
            val tinggi = size.height
            // Sisakan 15% ruang kosong di kanan agar candle terbaru tidak mepet tepi layar
            val lebarAreaCandle = lebar * 0.85f
            val slotLebar = lebarAreaCandle / candles.size
            val lebarBody = (slotLebar * 0.65f).coerceAtLeast(4f)


            fun keY(harga: Double): Float {
                val rasio = ((harga - hargaMin) / rentang).toFloat()
                return tinggi - (rasio * tinggi)
            }

            // 1. Gambar garis bantu horizontal tipis (Grid)
            for (g in 1..3) {
                val yGrid = (tinggi / 4f) * g
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, yGrid),
                    end = Offset(lebar, yGrid),
                    strokeWidth = 1.dp.toPx()
                )
            }

            // 2. Gambar setiap batang Candlestick (Sumbu High-Low & Badan Open-Close)
            val jalurMA = Path()
            candles.forEachIndexed { idx, candle ->
                val xTengah = (idx * slotLebar) + (slotLebar / 2f)
                val isNaik = candle.close >= candle.open
                val warna = if (isNaik) warnaHijauCandle else warnaMerahCandle

                val yHigh = keY(candle.high)
                val yLow = keY(candle.low)
                val yOpen = keY(candle.open)
                val yClose = keY(candle.close)

                // Gambar garis sumbu atas-bawah (Wick)
                drawLine(
                    color = warna,
                    start = Offset(xTengah, yHigh),
                    end = Offset(xTengah, yLow),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Gambar kotak badan candle (Body)
                val yAtasBody = minOf(yOpen, yClose)
                val tinggiBody = kotlin.math.abs(yClose - yOpen).coerceAtLeast(2.dp.toPx())
                drawRect(
                    color = warna,
                    topLeft = Offset(xTengah - (lebarBody / 2f), yAtasBody),
                    size = Size(lebarBody, tinggiBody)
                )

                // Hitung rata-rata bergerak 5 hari (MA5)
                val mulaiMa = (idx - 4).coerceAtLeast(0)
                val rataMa = candles.subList(mulaiMa, idx + 1).map { it.close }.average()
                val yMa = keY(rataMa)
                if (idx == 0) jalurMA.moveTo(xTengah, yMa) else jalurMA.lineTo(xTengah, yMa)
            }

            // 3. Gambar garis Moving Average (MA5) warna kuning
            drawPath(
                path = jalurMA,
                color = warnaGarisMA,
                style = Stroke(width = 2.dp.toPx())
            )

            // 4. Gambar garis putus-putus Target Jual Anda warna biru
            if (targetJual > 0) {
                val yTarget = keY(targetJual)
                drawLine(
                    color = warnaGarisTarget,
                    start = Offset(0f, yTarget),
                    end = Offset(lebar, yTarget),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }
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
