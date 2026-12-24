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
import androidx.lifecycle.viewmodel.compose.viewModel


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
fun Greeting(
    name: String,
    modifier: Modifier = Modifier,
    viewModel: SahamViewModel = viewModel()
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(text = "Watchlist Saham: $name")
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = viewModel.kutipanHariIni)
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = viewModel.kataKunci,
            onValueChange = { teksBaru ->viewModel.ubahKataKunci(teksBaru) },
            label = { Text("Cari kode atau nama saham...")},
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier= Modifier.height(12.dp))

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(viewModel.sahamTersaring) { saham ->
                var jumlahLot = viewModel.keranjangLot[saham.kode] ?: 0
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
                            Button(onClick = {viewModel.kurangiLot(saham.kode) }) {
                                Text(text = "Kurang (-)")
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(onClick = {viewModel.tambahLot(saham.kode) }) {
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
                    Text(text = "Rp ${viewModel.totalSemuaPortofolio}")
                }

                Button(onClick = { viewModel.resetSemua() }) {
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