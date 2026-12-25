package com.example.shm

import android.R
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.shm.ui.theme.SHMTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.ui.draw.clip
import kotlinx.serialization.builtins.LongAsStringSerializer
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.material3.OutlinedTextField
import android.content.Context
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController



class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SHMTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val navController= rememberNavController()
                    val sharedViewModel: SahamViewModel = viewModel()

                    NavHost(
                        navController = navController,
                        startDestination = "watchlist",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        // Rute 1: Halaman Utama Watchlist
                        composable("watchlist") {
                            Greeting(
                                name = "Android",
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

    Column(modifier = modifier.padding(16.dp)) {
        // Judul utama dengan tipografi besar & tebal
        Text(
            text = "Watchlist Saham: $name",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Kartu kutipan internet plus tombol refresh
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = viewModel.kutipanHariIni,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { viewModel.muatKutipanBaru() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Muat ulang kutipan"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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

        Spacer(modifier = Modifier.height(12.dp))

        // Daftar Kartu saham
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(viewModel.sahamTersaring) { saham ->
                val jumlahLot = viewModel.keranjangLot[saham.kode] ?: 0
                val totalBeli = jumlahLot * saham.hargaPerLembar * 100

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .clickable { onPilihSaham(saham.kode)}
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = saham.kode,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = warnaHijauSaham
                            )
                            Text(
                                text = "${viewModel.formatRupiah(saham.hargaPerLembar)} / lbr",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = saham.namaPerusahaan,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Lot: $jumlahLot | Subtotal: ${viewModel.formatRupiah(totalBeli)}",
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Tombol Kurangi (Merah) dan tambah (Hijau)
                        Row {
                            Button(
                                onClick = { viewModel.kurangiLot(saham.kode) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaMerahSaham)
                            ) {
                                Text(text = "Kurangi (-)")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = { viewModel.tambahLot(saham.kode) },
                                colors = ButtonDefaults.buttonColors(containerColor = warnaHijauSaham)
                            ) {
                                Text(text = "Tambah (+)")
                            }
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