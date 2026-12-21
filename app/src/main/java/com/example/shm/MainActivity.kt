package com.example.shm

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


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SHMTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "IDX",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    val daftarSaham = listOf(
        Saham("BBCA", "Bank Central Asia Tbk", 5975),
        Saham("BBRI", "Bank Rakyat Indonesia Tbk", 3040),
        Saham("BMRI", "Bank Mandiri Tbk", 3890),
        Saham("TLKM", "Telkom Indonesia Tbk", 2200),
        Saham("ASII", "Astra International Tbk", 5600),
        Saham("BRPT", "Barito Pacific Tbk", 610)
    )

    val keranjangLot = remember { mutableStateMapOf<String, Int>() }
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences("portofolio_saham_prefs", Context.MODE_PRIVATE)
    }

    LaunchedEffect(Unit) {
        for (saham in daftarSaham) {
            val lotTersimpan = prefs.getInt(saham.kode, 0)
            if(lotTersimpan > 0) {
                keranjangLot[saham.kode] = lotTersimpan
            }
        }
    }

    var kataKunci by remember { mutableStateOf("")}

    val sahamTersaring = daftarSaham.filter { saham ->
        saham.kode.contains(kataKunci, ignoreCase = true) ||
                saham.namaPerusahaan.contains(kataKunci, ignoreCase = true)
    }

    val totalSemuaPortofolio = daftarSaham.sumOf { saham ->
        val lot = keranjangLot[saham.kode] ?: 0
        lot * saham.hargaPerLembar * 100
    }


    Column(modifier = modifier.padding(16.dp)) {
        Text(text = "Watchlist Saham: $name")
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = kataKunci,
            onValueChange = { teksBaru -> kataKunci = teksBaru },
            label = { Text("Cari kode atau nama saham...")},
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier= Modifier.height(12.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(sahamTersaring) { saham ->
                var jumlahLot = keranjangLot[saham.kode] ?: 0
                val totalBeli = jumlahLot * saham.hargaPerLembar * 100

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = "${saham.kode} - ${saham.namaPerusahaan}")
                        Text(text = "Harga: Rp ${saham.hargaPerLembar} / lembar")
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(text = "Jumlah Lot: $jumlahLot | Total: Rp $totalBeli")
                        Spacer(modifier = Modifier.height(8.dp))

                        Row {
                            Button(onClick = {
                                if (jumlahLot > 0) {
                                    val lotBaru = jumlahLot - 1
                                    keranjangLot[saham.kode] = lotBaru

                                    prefs.edit().putInt(saham.kode, lotBaru).apply()
                                }
                            }) {
                                Text(text = "Kurang (-)")
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Button(onClick = {
                                val lotBaru = jumlahLot + 1
                                keranjangLot[saham.kode] = lotBaru

                                prefs.edit().putInt(saham.kode, lotBaru).apply()
                            }) {
                                Text(text = "Tambah (+)")
                            }

                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Total Portofolio:")
                    Text(text = "Rp $totalSemuaPortofolio")
                }

                Button(onClick = {
                    keranjangLot.clear()
                    prefs.edit().clear().apply()
                }) {
                    Text(text = "Reset")
                }

            }


            Column(modifier = Modifier.padding(16.dp)) {
                Text(text = "Total Seluruh Portofolio: Rp $totalSemuaPortofolio")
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