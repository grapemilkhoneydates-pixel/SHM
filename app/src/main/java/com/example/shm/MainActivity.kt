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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.collectAsState
import java.text.SimpleDateFormat
import java.util.Date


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

    var tampilkanDialogOrder by remember { mutableStateOf(false) }
    var jenisOrder by remember { mutableStateOf("BUY") }
    var inputLotOrder by remember { mutableStateOf("1") }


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
                        var tampilkanKonfirmasiHapus by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sahamAktif.kode} - ${sahamAktif.namaPerusahaan}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(onClick = { tampilkanKonfirmasiHapus = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Hapus Emiten",
                                    tint = warnaMerahSaham
                                )
                            }
                        }

                        if (tampilkanKonfirmasiHapus) {
                            AlertDialog(
                                onDismissRequest = { tampilkanKonfirmasiHapus = false },
                                title = { Text(text = "Hapus Emiten") },
                                text = { Text(text = "Yakin ingin menghapus ${sahamAktif.kode} dari daftar watchlist?") },
                                confirmButton = {
                                    Button(
                                        onClick = {
                                            viewModel.hapusSaham(sahamAktif.kode)
                                            tampilkanKonfirmasiHapus = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham)
                                    ) {
                                        Text("Hapus")
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { tampilkanKonfirmasiHapus = false }) {
                                        Text("Batal")
                                    }
                                }
                            )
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
                        Spacer(modifier = Modifier.height(10.dp))

                        // KARTU RIWAYAT ORDER DARI ROOM DATABASE (SQLITE)
                        val daftarRiwayat by viewModel.riwayatOrderList.collectAsState()
                        val formatterWaktu = remember {
                            SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID"))
                        }

                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Riwayat Order (${daftarRiwayat.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (daftarRiwayat.isNotEmpty()) {
                                        TextButton(onClick = { viewModel.hapusSemuaRiwayatOrder() }) {
                                            Text(
                                                text = "Bersihkan",
                                                color = warnaMerahSaham,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }

                                if (daftarRiwayat.isEmpty()) {
                                    Text(
                                        text = "Belum ada transaksi BUY atau SELL tercatat.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.Gray
                                    )
                                } else {
                                    daftarRiwayat.take(10).forEach { order ->
                                        val isBuy = order.jenisOrder == "BUY"
                                        val warnaOrder = if (isBuy) warnaHijauSaham else warnaMerahSaham
                                        val waktuTeks = formatterWaktu.format(Date(order.waktuTransaksi))

                                        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${order.jenisOrder} ${order.kodeSaham} • ${order.jumlahLot} Lot",
                                                    fontWeight = FontWeight.Bold,
                                                    color = warnaOrder,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Text(
                                                    text = "@ ${viewModel.formatRupiah(order.hargaEksekusi)} ($waktuTeks)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.Gray
                                                )
                                            }

                                            Text(
                                                text = viewModel.formatRupiah(order.totalNilai.toInt()),
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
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

        // BARIS TOMBOL UTAMA BAWAH: BUY & SELL
        if (sahamAktif != null) {
            val hargaOrder = viewModel.hargaPasarAktif[sahamAktif.kode] ?: sahamAktif.hargaPerLembar
            val lotDimiliki = viewModel.keranjangLot[sahamAktif.kode] ?: 0

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        jenisOrder = "SELL"
                        inputLotOrder = if (lotDimiliki > 0) lotDimiliki.toString() else "1"
                        tampilkanDialogOrder = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = "SELL",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        jenisOrder = "BUY"
                        inputLotOrder = "1"
                        tampilkanDialogOrder = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = "BUY",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }


            // DIALOG KONFIRMASI ORDER BUY / SELL
            if (tampilkanDialogOrder) {
                val jumlahLotInput = inputLotOrder.toIntOrNull() ?: 0
                val nilaiTransaksi = jumlahLotInput * hargaOrder * 100
                val warnaTombolOrder = if (jenisOrder == "BUY") warnaHijauSaham else warnaMerahSaham

                AlertDialog(
                    onDismissRequest = { tampilkanDialogOrder = false },
                    title = {
                        Text(
                            text = "Order $jenisOrder: ${sahamAktif.kode}",
                            fontWeight = FontWeight.Bold,
                            color = warnaTombolOrder
                        )
                    },
                    text = {
                        Column {
                            Text(text = "Harga Eksekusi: ${viewModel.formatRupiah(hargaOrder)} / lembar")
                            Text(text = "Lot Dimiliki Saat Ini: $lotDimiliki lot")
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = inputLotOrder,
                                onValueChange = { teksBaru ->
                                    if (teksBaru.all { it.isDigit() }) {
                                        inputLotOrder = teksBaru
                                    }
                                },
                                label = { Text("Jumlah Lot $jenisOrder") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Total Nilai: ${viewModel.formatRupiah(nilaiTransaksi)}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (jumlahLotInput > 0) {
                                    viewModel.eksekusiDanCatatOrder(
                                        kodeSaham = sahamAktif.kode,
                                        jenisOrder = jenisOrder,
                                        lotTransaksi = jumlahLotInput,
                                        hargaEksekusi = hargaOrder
                                    )
                                    tampilkanDialogOrder = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaTombolOrder)
                        ) {
                            Text(text = "Konfirmasi $jenisOrder")
                        }
                    },

                    dismissButton = {
                        TextButton(onClick = { tampilkanDialogOrder = false }) {
                            Text("Batal")
                        }
                    }
                )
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
    val semuaCandles = viewModel.candleMap[kodeSaham] ?: emptyList()
    // Ambil 30 batang terakhir agar proporsi candle dan indikator tetap tajam dan jelas
    val candles = semuaCandles.takeLast(30)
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
                text = "Memuat grafik candlestick & indikator $kodeSaham...",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }

    // Hitung indikator RSI dan MACD dari seluruh riwayat yang tersedia lalu ambil 30 titik terakhir

    val semuaClose = semuaCandles.map { it.close }
    val semuaRsi = SahamHelper.hitungDaftarRsi(semuaClose)
    val daftarRsi = semuaRsi.takeLast(candles.size)
    val daftarMacd = SahamHelper.hitungDaftarMacd(semuaClose).takeLast(candles.size)
    val daftarStochRsi = SahamHelper.hitungDaftarStochRsi(semuaRsi).takeLast(candles.size)

    val rsiTerbaru = daftarRsi.lastOrNull() ?: 50.0
    val macdTerbaru = daftarMacd.lastOrNull()
    val stochTerbaru = daftarStochRsi.lastOrNull()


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
    val warnaGarisRsi = Color(0xFFBA68C8)
    val warnaMacdLine = Color(0xFF29B6F6)
    val warnaSignalLine = Color(0xFFFFA726)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(warnaBg)
            .padding(8.dp)
    ) {
        // HEADER PANEL 1: PRICE, HIGH, LOW, MA5, TARGET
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

        // CANVAS 1: CANDLESTICK + MA5 + TARGET
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
        ) {
            val lebar = size.width
            val tinggi = size.height
            val lebarAreaCandle = lebar * 0.85f
            val slotLebar = lebarAreaCandle / candles.size
            val lebarBody = (slotLebar * 0.65f).coerceAtLeast(3f)

            fun keY(harga: Double): Float {
                val rasio = ((harga - hargaMin) / rentang).toFloat()
                return tinggi - (rasio * tinggi)
            }

            for (g in 1..3) {
                val yGrid = (tinggi / 4f) * g
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, yGrid),
                    end = Offset(lebar, yGrid),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val jalurMA = Path()
            candles.forEachIndexed { idx, candle ->
                val xTengah = (idx * slotLebar) + (slotLebar / 2f)
                val isNaik = candle.close >= candle.open
                val warna = if (isNaik) warnaHijauCandle else warnaMerahCandle

                drawLine(
                    color = warna,
                    start = Offset(xTengah, keY(candle.high)),
                    end = Offset(xTengah, keY(candle.low)),
                    strokeWidth = 1.5.dp.toPx()
                )

                val yAtasBody = minOf(keY(candle.open), keY(candle.close))
                val tinggiBody = kotlin.math.abs(keY(candle.close) - keY(candle.open)).coerceAtLeast(2.dp.toPx())
                drawRect(
                    color = warna,
                    topLeft = Offset(xTengah - (lebarBody / 2f), yAtasBody),
                    size = Size(lebarBody, tinggiBody)
                )

                val mulaiMa = (idx - 4).coerceAtLeast(0)
                val rataMa = candles.subList(mulaiMa, idx + 1).map { it.close }.average()
                val yMa = keY(rataMa)
                if (idx == 0) jalurMA.moveTo(xTengah, yMa) else jalurMA.lineTo(xTengah, yMa)
            }

            drawPath(
                path = jalurMA,
                color = warnaGarisMA,
                style = Stroke(width = 2.dp.toPx())
            )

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

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        // HEADER PANEL 2: RSI (14)
        val teksRsi = String.format(Locale.US, "%.1f", rsiTerbaru)
        val statusRsi = when {
            rsiTerbaru >= 70.0 -> "Overbought"
            rsiTerbaru <= 30.0 -> "Oversold"
            else -> "Netral"
        }
        Text(
            text = "RSI (14): $teksRsi ($statusRsi)  •  Batas 30 - 70",
            color = warnaGarisRsi,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall
        )

        // CANVAS 2: GRAFIK RSI (SKALA 0 - 100)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .padding(top = 4.dp)
        ) {
            val lebar = size.width
            val tinggi = size.height
            val lebarArea = lebar * 0.85f
            val slotLebar = lebarArea / daftarRsi.size

            fun keYRsi(nilai: Double): Float {
                val rasio = (nilai.coerceIn(0.0, 100.0) / 100.0).toFloat()
                return tinggi - (rasio * tinggi)
            }

            // Garis batas Overbought (70) dan Oversold (30)
            val y70 = keYRsi(70.0)
            val y30 = keYRsi(30.0)
            drawLine(
                color = warnaMerahCandle.copy(alpha = 0.4f),
                start = Offset(0f, y70),
                end = Offset(lebar, y70),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            drawLine(
                color = warnaHijauCandle.copy(alpha = 0.4f),
                start = Offset(0f, y30),
                end = Offset(lebar, y30),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )

            // Kurva RSI
            val jalurRsi = Path()
            daftarRsi.forEachIndexed { idx, nilaiRsi ->
                val x = (idx * slotLebar) + (slotLebar / 2f)
                val y = keYRsi(nilaiRsi)
                if (idx == 0) jalurRsi.moveTo(x, y) else jalurRsi.lineTo(x, y)
            }
            drawPath(
                path = jalurRsi,
                color = warnaGarisRsi,
                style = Stroke(width = 1.8.dp.toPx())
            )
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        // HEADER PANEL 3: MACD (12, 26, 9)
        val teksMacd = String.format(Locale.US, "%.2f", macdTerbaru?.macd ?: 0.0)
        val teksSignal = String.format(Locale.US, "%.2f", macdTerbaru?.signal ?: 0.0)
        Text(
            text = "MACD (12,26,9): $teksMacd (Biru)  |  Signal: $teksSignal (Oranye)",
            color = Color.LightGray,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall
        )

        // CANVAS 3: GRAFIK HISTOGRAM + GARIS MACD & SIGNAL
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(75.dp)
                .padding(top = 4.dp)
        ) {
            if (daftarMacd.isEmpty()) return@Canvas
            val lebar = size.width
            val tinggi = size.height
            val lebarArea = lebar * 0.85f
            val slotLebar = lebarArea / daftarMacd.size
            val lebarBar = (slotLebar * 0.55f).coerceAtLeast(2f)

            val semuaNilai = daftarMacd.flatMap { listOf(it.macd, it.signal, it.histogram) }
            val batasMaks = semuaNilai.maxOf { kotlin.math.abs(it) }.coerceAtLeast(0.1)
            val yNol = tinggi / 2f

            fun keYMacd(nilai: Double): Float {
                val rasio = (nilai / batasMaks).toFloat()
                return yNol - (rasio * (tinggi / 2f))
            }

            // Garis tengah 0
            drawLine(
                color = Color.White.copy(alpha = 0.15f),
                start = Offset(0f, yNol),
                end = Offset(lebar, yNol),
                strokeWidth = 1.dp.toPx()
            )

            val jalurMacd = Path()
            val jalurSignal = Path()

            daftarMacd.forEachIndexed { idx, titik ->
                val x = (idx * slotLebar) + (slotLebar / 2f)
                val yHist = keYMacd(titik.histogram)
                val warnaHist = if (titik.histogram >= 0) warnaHijauCandle.copy(alpha = 0.7f) else warnaMerahCandle.copy(alpha = 0.7f)

                val atasBar = minOf(yNol, yHist)
                val tinggiBar = kotlin.math.abs(yHist - yNol).coerceAtLeast(1.dp.toPx())
                drawRect(
                    color = warnaHist,
                    topLeft = Offset(x - (lebarBar / 2f), atasBar),
                    size = Size(lebarBar, tinggiBar)
                )

                val yM = keYMacd(titik.macd)
                val yS = keYMacd(titik.signal)
                if (idx == 0) {
                    jalurMacd.moveTo(x, yM)
                    jalurSignal.moveTo(x, yS)
                } else {
                    jalurMacd.lineTo(x, yM)
                    jalurSignal.lineTo(x, yS)
                }
            }

            val semuaRsi = SahamHelper.hitungDaftarRsi(semuaClose)
            val daftarRsi = semuaRsi.takeLast(candles.size)
            val daftarMacd = SahamHelper.hitungDaftarMacd(semuaClose).takeLast(candles.size)
            val daftarStochRsi = SahamHelper.hitungDaftarStochRsi(semuaRsi).takeLast(candles.size)

            val rsiTerbaru = daftarRsi.lastOrNull() ?: 50.0
            val macdTerbaru = daftarMacd.lastOrNull()
            val stochTerbaru = daftarStochRsi.lastOrNull()


            drawPath(path = jalurMacd, color = warnaMacdLine, style = Stroke(width = 1.6.dp.toPx()))
            drawPath(path = jalurSignal, color = warnaSignalLine, style = Stroke(width = 1.6.dp.toPx()))
        }

        HorizontalDivider(
            color = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.padding(vertical = 6.dp)
        )

        // HEADER PANEL 4: STOCHASTIC RSI (14, 14, 3, 3)
        val teksK = String.format(Locale.US, "%.1f", stochTerbaru?.k ?: 50.0)
        val teksD = String.format(Locale.US, "%.1f", stochTerbaru?.d ?: 50.0)
        Text(
            text = "Stoch RSI: %K $teksK (Biru)  |  %D $teksD (Oranye)  •  20 - 80",
            color = Color.LightGray,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelSmall
        )

        // CANVAS 4: KURVA %K DAN %D STOCHASTIC RSI (SKALA 0 - 100)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(65.dp)
                .padding(top = 4.dp)
        ) {
            if (daftarStochRsi.isEmpty()) return@Canvas
            val lebar = size.width
            val tinggi = size.height
            val lebarArea = lebar * 0.85f
            val slotLebar = lebarArea / daftarStochRsi.size

            fun keYStoch(nilai: Double): Float {
                val rasio = (nilai.coerceIn(0.0, 100.0) / 100.0).toFloat()
                return tinggi - (rasio * tinggi)
            }

            // Garis batas Overbought (80) dan Oversold (20)
            val y80 = keYStoch(80.0)
            val y20 = keYStoch(20.0)
            drawLine(
                color = warnaMerahCandle.copy(alpha = 0.4f),
                start = Offset(0f, y80),
                end = Offset(lebar, y80),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            drawLine(
                color = warnaHijauCandle.copy(alpha = 0.4f),
                start = Offset(0f, y20),
                end = Offset(lebar, y20),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )

            val jalurK = Path()
            val jalurD = Path()
            daftarStochRsi.forEachIndexed { idx, titik ->
                val x = (idx * slotLebar) + (slotLebar / 2f)
                val yK = keYStoch(titik.k)
                val yD = keYStoch(titik.d)
                if (idx == 0) {
                    jalurK.moveTo(x, yK)
                    jalurD.moveTo(x, yD)
                } else {
                    jalurK.lineTo(x, yK)
                    jalurD.lineTo(x, yD)
                }
            }

            drawPath(path = jalurK, color = warnaMacdLine, style = Stroke(width = 1.6.dp.toPx()))
            drawPath(path = jalurD, color = warnaSignalLine, style = Stroke(width = 1.6.dp.toPx()))
        }


    }
}
