package com.example.shm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.shm.ui.theme.SHMTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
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

    var tampilkanDialogOrder by remember { mutableStateOf(false) }
    var jenisOrder by remember { mutableStateOf("BUY") }
    var inputLotOrder by remember { mutableStateOf("1") }

    var tampilkanDialogDeposit by remember { mutableStateOf(false) }
    var inputNominalDeposit by remember { mutableStateOf("10000000") }

    // Kontrol animasi auto-hide 5 detik untuk Row 1 & Row 2
    var headerTerlihat by remember { mutableStateOf(true) }
    var pemicuMunculHeader by remember { mutableStateOf(0) }

    LaunchedEffect(
        pemicuMunculHeader,
        viewModel.kataKunci,
        tampilkanDialogTambah,
        tampilkanDialogDeposit
    ) {
        headerTerlihat = true
        if (viewModel.kataKunci.isBlank() && !tampilkanDialogTambah && !tampilkanDialogDeposit) {
            delay(5000L)
            headerTerlihat = false
        }
    }

    val sahamAktif = viewModel.sahamTersaring.firstOrNull()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(0.dp)
    ) {
        // 1. LAPISAN UTAMA: KONTEN GRAFIK, KARTU SAHAM, RIWAYAT ORDER, & TOMBOL SELL/BUY
        Column(modifier = Modifier.fillMaxSize()) {
            // Area sentuh tipis di paling atas untuk memunculkan kembali header kapan saja
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
                    .clickable { pemicuMunculHeader++ },
                contentAlignment = Alignment.Center
            ) {
                if (!headerTerlihat) {
                    Text(
                        text = "▼ Ketuk untuk tampilkan Search & Saldo RDN",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
            }

            // AREA KONTEN YANG BISA DI-SCROLL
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
                    var tampilkanKonfirmasiHapus by remember { mutableStateOf(false) }

                    // A. KARTU CHART 4 PANEL (CANDLESTICK, RSI, MACD, STOCHASTIC RSI)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(0.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Chart: IDX:${sahamAktif.kode}",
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

                    Spacer(modifier = Modifier.height(0.dp))

                    // B. KARTU DETAIL 1 SAHAM AKTIF
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPilihSaham(sahamAktif.kode) }
                    ) {
                        Column(modifier = Modifier.padding(0.dp)) {
                            // Header Nama Emiten + Tombol Hapus
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${sahamAktif.kode} - ${sahamAktif.namaPerusahaan}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = warnaHijauSaham,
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

                            Spacer(modifier = Modifier.height(0.dp))

                            // Judul 3 Kolom: Price | Target (Rp) | Hit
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

                            HorizontalDivider(modifier = Modifier.padding(vertical = 0.dp))

                            // Isi 3 Kolom: Harga Live | Kotak Target Menyatu + Set | Status Hit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(0.dp)
                            ) {
                                Text(
                                    text = viewModel.formatRupiah(hargaLive),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(0.9f)
                                )

                                Row(
                                    modifier = Modifier.weight(1.7f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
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
                                            color = warnaHijauSaham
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
                                            color = warnaHijauSaham
                                        )
                                    }
                                }

                                Text(
                                    text = statusHit,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sudahHit) warnaHijauSaham else Color.Gray,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(0.dp))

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
                                Spacer(modifier = Modifier.width(0.dp))
                                Button(
                                    onClick = { viewModel.tambahLot(sahamAktif.kode) },
                                    colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = "+ Lot")
                                }
                            }

                            Spacer(modifier = Modifier.height(0.dp))

                            // Info Lot & Subtotal
                            Text(
                                text = "Lot: $jumlahLot  •  Subtotal: ${viewModel.formatRupiah(totalBeli)}",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyMedium
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                            // Potensi Untung/Rugi di Target + Kotak Input Lot Manual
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

                            Text(
                                text = "Potensi Untung/Rugi di Target",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(
                                        text = "$tandaPlus${viewModel.formatRupiah(potensiTarget)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = warnaTarget
                                    )
                                    Text(
                                        text = "($tandaPlus$teksPersen%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = warnaTarget
                                    )
                                }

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
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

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
                                val potensiDariPrediksi = (jumlahLot * hargaPrediksi * 100) - totalBeli
                                Text(
                                    text = "Proyeksi: ${viewModel.formatRupiah(potensiDariPrediksi)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // C. KARTU RIWAYAT ORDER DARI ROOM DATABASE (SQLITE)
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
                                            text = viewModel.formatRupiahLong(order.totalNilai),
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                } else {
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

            Spacer(modifier = Modifier.height(10.dp))

            // BARIS TOMBOL UTAMA BAWAH: SELL (KIRI) & BUY (KANAN)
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

                // DIALOG KONFIRMASI ORDER BUY / SELL LENGKAP DENGAN CEK SALDO RDN & BIAYA BROKER
                if (tampilkanDialogOrder) {
                    val jumlahLotInput = inputLotOrder.toIntOrNull() ?: 0
                    val rincian = SahamHelper.hitungRincianOrder(jenisOrder, jumlahLotInput, hargaOrder)
                    val warnaTombolOrder = if (jenisOrder == "BUY") warnaHijauSaham else warnaMerahSaham
                    val labelPersenFee = if (jenisOrder == "BUY") "0,15%" else "0,25%"
                    val labelBersih = if (jenisOrder == "BUY") "Total Bayar Bersih" else "Total Terima Bersih"

                    val saldoCukup = if (jenisOrder == "BUY") {
                        viewModel.saldoKas >= rincian.nilaiBersih
                    } else {
                        lotDimiliki >= jumlahLotInput
                    }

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
                                Text(text = "Saldo RDN: ${viewModel.formatRupiahLong(viewModel.saldoKas)}", fontWeight = FontWeight.SemiBold)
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
                                HorizontalDivider()
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Nilai Transaksi:", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    Text(text = viewModel.formatRupiahLong(rincian.nilaiBruto), style = MaterialTheme.typography.bodySmall)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Fee Broker ($labelPersenFee):", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    Text(
                                        text = "${if (jenisOrder == "BUY") "+" else "-"}${viewModel.formatRupiahLong(rincian.biayaBroker)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = warnaMerahSaham
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "$labelBersih:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        text = viewModel.formatRupiahLong(rincian.nilaiBersih),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = warnaTombolOrder
                                    )
                                }

                                if (!saldoCukup && jumlahLotInput > 0) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (jenisOrder == "BUY") "Saldo RDN tidak mencukupi. Silakan + Deposit dulu." else "Jumlah lot yang dimiliki tidak mencukupi.",
                                        color = warnaMerahSaham,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (jumlahLotInput > 0 && saldoCukup) {
                                        viewModel.eksekusiDanCatatOrder(
                                            kodeSaham = sahamAktif.kode,
                                            jenisOrder = jenisOrder,
                                            lotTransaksi = jumlahLotInput,
                                            hargaEksekusi = hargaOrder
                                        )
                                        tampilkanDialogOrder = false
                                    }
                                },
                                enabled = jumlahLotInput > 0 && saldoCukup,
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
        }

        // 2. LAPISAN MENGAMBANG: ROW 1 (IDX + SEARCH + SAHAM) & ROW 2 (SALDO RDN + DEPOSIT)
        AnimatedVisibility(
            visible = headerTerlihat,
            enter = slideInVertically(initialOffsetY = { -it }),
            exit = slideOutVertically(targetOffsetY = { -it }),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    // ROW 1: JUDUL IDX + SEARCH RINGKAS + TOMBOL + SAHAM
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
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // ROW 2: SALDO RDN TERSEDIA + TOMBOL + DEPOSIT
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Saldo RDN Tersedia",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                            Text(
                                text = viewModel.formatRupiahLong(viewModel.saldoKas),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = warnaHijauSaham
                            )
                        }

                        Button(
                            onClick = { tampilkanDialogDeposit = true },
                            colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham)
                        ) {
                            Text(text = "+ Deposit")
                        }
                    }
                }
            }
        }

        // DIALOG TAMBAH SAHAM BARU DENGAN SARAN EMITEN MIRIP
        if (tampilkanDialogTambah) {
            AlertDialog(
                onDismissRequest = {
                    tampilkanDialogTambah = false
                    viewModel.saranEmitenOnline.clear()
                },
                title = { Text(text = "Tambah Emiten Baru (IDX)") },
                text = {
                    Column {
                        OutlinedTextField(
                            value = inputKodeBaru,
                            onValueChange = { teksBaru ->
                                inputKodeBaru = teksBaru
                                viewModel.cariKandidatEmiten(teksBaru)
                            },
                            label = { Text("Ketik kode/nama (misal: BR atau Petro)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (viewModel.sedangMencariEmiten) {
                            Text(
                                text = "Mencari emiten IDX yang mirip...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        } else if (viewModel.saranEmitenOnline.isNotEmpty()) {
                            Text(
                                text = "Pilih Emiten (${viewModel.saranEmitenOnline.size} ditemukan):",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                viewModel.saranEmitenOnline.forEach { kandidat ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                viewModel.tambahSahamBaru(context, kandidat.kode, kandidat.namaPerusahaan)
                                                viewModel.ubahKataKunci(kandidat.kode)
                                                viewModel.saranEmitenOnline.clear()
                                                inputKodeBaru = ""
                                                inputNamaBaru = ""
                                                tampilkanDialogTambah = false
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = kandidat.kode,
                                                fontWeight = FontWeight.Bold,
                                                color = warnaHijauSaham,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = kandidat.namaPerusahaan,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.Gray,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    HorizontalDivider()
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = inputNamaBaru,
                                onValueChange = { inputNamaBaru = it },
                                label = { Text("Nama Perusahaan (opsional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (inputKodeBaru.isNotBlank()) {
                                viewModel.tambahSahamBaru(context, inputKodeBaru, inputNamaBaru)
                                viewModel.ubahKataKunci(inputKodeBaru.trim().uppercase())
                                viewModel.saranEmitenOnline.clear()
                                inputKodeBaru = ""
                                inputNamaBaru = ""
                                tampilkanDialogTambah = false
                            }
                        }
                    ) {
                        Text("Simpan Manual")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            viewModel.saranEmitenOnline.clear()
                            tampilkanDialogTambah = false
                        }
                    ) {
                        Text("Batal")
                    }
                }
            )
        }

        // DIALOG DEPOSIT SALDO RDN
        if (tampilkanDialogDeposit) {
            val nominalValid = inputNominalDeposit.toLongOrNull() ?: 0L

            AlertDialog(
                onDismissRequest = { tampilkanDialogDeposit = false },
                title = {
                    Text(
                        text = "Deposit Saldo RDN",
                        fontWeight = FontWeight.Bold,
                        color = warnaHijauSaham
                    )
                },
                text = {
                    Column {
                        Text(
                            text = "Saldo Saat Ini: ${viewModel.formatRupiahLong(viewModel.saldoKas)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = inputNominalDeposit,
                            onValueChange = { teksBaru ->
                                if (teksBaru.all { it.isDigit() }) {
                                    inputNominalDeposit = teksBaru
                                }
                            },
                            label = { Text("Nominal Deposit (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TextButton(
                                onClick = { inputNominalDeposit = "1000000" },
                                modifier = Modifier.weight(1f)
                            ) { Text("+1 Jt") }

                            TextButton(
                                onClick = { inputNominalDeposit = "10000000" },
                                modifier = Modifier.weight(1f)
                            ) { Text("+10 Jt") }

                            TextButton(
                                onClick = { inputNominalDeposit = "50000000" },
                                modifier = Modifier.weight(1f)
                            ) { Text("+50 Jt") }
                        }

                        if (nominalValid > 0L) {
                            Text(
                                text = "Akan ditambahkan: ${viewModel.formatRupiahLong(nominalValid)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = warnaHijauSaham
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (nominalValid > 0L) {
                                viewModel.depositSaldo(nominalValid)
                                tampilkanDialogDeposit = false
                            }
                        },
                        enabled = nominalValid > 0L,
                        colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham)
                    ) {
                        Text("Top Up Sekarang")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { tampilkanDialogDeposit = false }) {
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
                text = "Memuat grafik candlestick 1 tahun $kodeSaham...",
                color = Color.LightGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
        return
    }

    val semuaClose = candles.map { it.close }
    val daftarRsi = SahamHelper.hitungDaftarRsi(semuaClose)
    val daftarMacd = SahamHelper.hitungDaftarMacd(semuaClose)
    val daftarStochRsi = SahamHelper.hitungDaftarStochRsi(daftarRsi)

    val rsiTerbaru = daftarRsi.lastOrNull() ?: 50.0
    val macdTerbaru = daftarMacd.lastOrNull()
    val stochTerbaru = daftarStochRsi.lastOrNull()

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

    var indeksTerpilih by remember(kodeSaham) { mutableStateOf<Int?>(null) }

    val scrollGrafikState = rememberScrollState()
    LaunchedEffect(kodeSaham, candles.size) {
        scrollGrafikState.scrollTo(scrollGrafikState.maxValue)
    }

    val lebarPerCandleDp = 12.dp
    val lebarKanvasDp = maxOf(340.dp, lebarPerCandleDp * candles.size)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(warnaBg)
            .padding(8.dp)
    ) {
        val candleDipilih = indeksTerpilih?.let { candles.getOrNull(it) }
        if (candleDipilih != null) {
            val isNaikDipilih = candleDipilih.close >= candleDipilih.open
            val warnaOhlc = if (isNaikDipilih) warnaHijauCandle else warnaMerahCandle

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tgl: ${candleDipilih.tanggal.ifEmpty { "-" }}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(
                    text = "✕ Tutup",
                    color = warnaGarisTarget,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.clickable { indeksTerpilih = null }
                )
            }
            Text(
                text = "O: ${candleDipilih.open.toInt()}  |  H: ${candleDipilih.high.toInt()}  |  L: ${candleDipilih.low.toInt()}  |  C: ${candleDipilih.close.toInt()}",
                color = warnaOhlc,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall
            )
        } else {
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
                text = "MA5: ${viewModel.formatRupiah(ma5Terbaru)}  |  Target: ${viewModel.formatRupiah(targetJual.toInt())}",
                color = Color.LightGray,
                style = MaterialTheme.typography.labelSmall
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val lebarLayarPx = with(density) { maxWidth.toPx() }
            val lebarTotalPx = with(density) { lebarKanvasDp.toPx() }
            val slotPx = (lebarTotalPx - with(density) { 32.dp.toPx() }) / candles.size

            val scrollPx = scrollGrafikState.value.toFloat()
            val indeksAwal = (scrollPx / slotPx).toInt().coerceIn(0, candles.lastIndex)
            val indeksAkhir = ((scrollPx + lebarLayarPx) / slotPx).toInt().coerceIn(indeksAwal, candles.lastIndex)

            val candleTampil = candles.subList(indeksAwal, indeksAkhir + 1)
            val hargaTertinggiLayar = candleTampil.maxOf { it.high }
            val hargaTerendahLayar = candleTampil.minOf { it.low }

            val diUjungKanan = indeksAkhir >= candles.lastIndex - 3
            val hargaMax = if (diUjungKanan && targetJual > 0) {
                maxOf(hargaTertinggiLayar, targetJual)
            } else {
                hargaTertinggiLayar
            }
            val hargaMin = if (diUjungKanan && targetJual > 0) {
                minOf(hargaTerendahLayar, targetJual)
            } else {
                hargaTerendahLayar
            }
            val rentang = (hargaMax - hargaMin).coerceAtLeast(1.0)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollGrafikState)
            ) {
                // 1. CANVAS CANDLESTICK + MA5 + TARGET + CROSSHAIR
                Canvas(
                    modifier = Modifier
                        .width(lebarKanvasDp)
                        .height(175.dp)
                        .pointerInput(candles.size) {
                            detectTapGestures { offset ->
                                val lebarArea = size.width - 32.dp.toPx()
                                val slot = lebarArea / candles.size
                                val idx = (offset.x / slot).toInt().coerceIn(0, candles.lastIndex)
                                indeksTerpilih = if (indeksTerpilih == idx) null else idx
                            }
                        }
                ) {
                    val lebar = size.width
                    val tinggi = size.height
                    val lebarAreaCandle = lebar - 32.dp.toPx()
                    val slotLebar = lebarAreaCandle / candles.size
                    val lebarBody = (slotLebar * 0.65f).coerceAtLeast(3.dp.toPx())

                    val paddingAtasBawah = tinggi * 0.08f
                    val tinggiEfektif = tinggi - (paddingAtasBawah * 2f)

                    fun keY(harga: Double): Float {
                        val rasio = ((harga - hargaMin) / rentang).toFloat()
                        return (tinggi - paddingAtasBawah) - (rasio * tinggiEfektif)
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

                    indeksTerpilih?.let { idxPilihan ->
                        val candleAktif = candles.getOrNull(idxPilihan)
                        if (candleAktif != null) {
                            val xBidik = (idxPilihan * slotLebar) + (slotLebar / 2f)
                            val yBidik = keY(candleAktif.close)

                            drawLine(
                                color = Color.White.copy(alpha = 0.7f),
                                start = Offset(xBidik, 0f),
                                end = Offset(xBidik, tinggi),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.7f),
                                start = Offset(0f, yBidik),
                                end = Offset(lebar, yBidik),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4.dp.toPx(),
                                center = Offset(xBidik, yBidik)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2. CANVAS RSI (14)
                Canvas(
                    modifier = Modifier
                        .width(lebarKanvasDp)
                        .height(65.dp)
                ) {
                    val lebar = size.width
                    val tinggi = size.height
                    val lebarArea = lebar - 32.dp.toPx()
                    val slotLebar = lebarArea / daftarRsi.size

                    fun keYRsi(nilai: Double): Float {
                        val rasio = (nilai.coerceIn(0.0, 100.0) / 100.0).toFloat()
                        return tinggi - (rasio * tinggi)
                    }

                    drawLine(
                        color = warnaMerahCandle.copy(alpha = 0.4f),
                        start = Offset(0f, keYRsi(70.0)),
                        end = Offset(lebar, keYRsi(70.0)),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                    drawLine(
                        color = warnaHijauCandle.copy(alpha = 0.4f),
                        start = Offset(0f, keYRsi(30.0)),
                        end = Offset(lebar, keYRsi(30.0)),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )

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

                    indeksTerpilih?.let { idxPilihan ->
                        if (idxPilihan in daftarRsi.indices) {
                            val xBidik = (idxPilihan * slotLebar) + (slotLebar / 2f)
                            drawLine(
                                color = Color.White.copy(alpha = 0.7f),
                                start = Offset(xBidik, 0f),
                                end = Offset(xBidik, tinggi),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 3. CANVAS MACD (12, 26, 9)
                val macdTampil = daftarMacd.subList(indeksAwal, indeksAkhir + 1)
                Canvas(
                    modifier = Modifier
                        .width(lebarKanvasDp)
                        .height(75.dp)
                ) {
                    if (daftarMacd.isEmpty()) return@Canvas
                    val lebar = size.width
                    val tinggi = size.height
                    val lebarArea = lebar - 32.dp.toPx()
                    val slotLebar = lebarArea / daftarMacd.size
                    val lebarBar = (slotLebar * 0.55f).coerceAtLeast(2.dp.toPx())

                    val semuaNilaiLayar = macdTampil.flatMap { listOf(it.macd, it.signal, it.histogram) }
                    val batasMaks = semuaNilaiLayar.maxOf { kotlin.math.abs(it) }.coerceAtLeast(0.1)
                    val yNol = tinggi / 2f

                    fun keYMacd(nilai: Double): Float {
                        val rasio = (nilai / batasMaks).toFloat()
                        return yNol - (rasio * (tinggi / 2f))
                    }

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

                    drawPath(path = jalurMacd, color = warnaMacdLine, style = Stroke(width = 1.6.dp.toPx()))
                    drawPath(path = jalurSignal, color = warnaSignalLine, style = Stroke(width = 1.6.dp.toPx()))

                    indeksTerpilih?.let { idxPilihan ->
                        if (idxPilihan in daftarMacd.indices) {
                            val xBidik = (idxPilihan * slotLebar) + (slotLebar / 2f)
                            drawLine(
                                color = Color.White.copy(alpha = 0.7f),
                                start = Offset(xBidik, 0f),
                                end = Offset(xBidik, tinggi),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 4. CANVAS STOCHASTIC RSI (14, 14, 3, 3)
                Canvas(
                    modifier = Modifier
                        .width(lebarKanvasDp)
                        .height(65.dp)
                ) {
                    if (daftarStochRsi.isEmpty()) return@Canvas
                    val lebar = size.width
                    val tinggi = size.height
                    val lebarArea = lebar - 32.dp.toPx()
                    val slotLebar = lebarArea / daftarStochRsi.size

                    fun keYStoch(nilai: Double): Float {
                        val rasio = (nilai.coerceIn(0.0, 100.0) / 100.0).toFloat()
                        return tinggi - (rasio * tinggi)
                    }

                    drawLine(
                        color = warnaMerahCandle.copy(alpha = 0.4f),
                        start = Offset(0f, keYStoch(80.0)),
                        end = Offset(lebar, keYStoch(80.0)),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                    )
                    drawLine(
                        color = warnaHijauCandle.copy(alpha = 0.4f),
                        start = Offset(0f, keYStoch(20.0)),
                        end = Offset(lebar, keYStoch(20.0)),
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

                    indeksTerpilih?.let { idxPilihan ->
                        if (idxPilihan in daftarStochRsi.indices) {
                            val xBidik = (idxPilihan * slotLebar) + (slotLebar / 2f)
                            drawLine(
                                color = Color.White.copy(alpha = 0.7f),
                                start = Offset(xBidik, 0f),
                                end = Offset(xBidik, tinggi),
                                strokeWidth = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val idxInfo = indeksTerpilih ?: daftarRsi.lastIndex
        val rsiInfo = daftarRsi.getOrNull(idxInfo) ?: rsiTerbaru
        val macdInfo = daftarMacd.getOrNull(idxInfo) ?: macdTerbaru
        val stochInfo = daftarStochRsi.getOrNull(idxInfo) ?: stochTerbaru

        val teksRsi = String.format(Locale.US, "%.1f", rsiInfo)
        val teksMacd = String.format(Locale.US, "%.2f", macdInfo?.macd ?: 0.0)
        val teksK = String.format(Locale.US, "%.1f", stochInfo?.k ?: 50.0)
        val teksD = String.format(Locale.US, "%.1f", stochInfo?.d ?: 50.0)

        Text(
            text = "RSI: $teksRsi  |  MACD: $teksMacd  |  Stoch: %K $teksK / %D $teksD",
            color = Color.LightGray,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SHMTheme {
        Greeting("Android")
    }
}
