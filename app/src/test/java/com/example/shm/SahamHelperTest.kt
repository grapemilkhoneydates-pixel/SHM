package com.example.shm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SahamHelperTest {

    // TES 1: Memverifikasi seluruh 5 tingkatan aturan fraksi harga (Tick) Bursa Efek Indonesia
    @Test
    fun hitungTick_mengembalikanFraksiSesuaiAturanIdx() {
        // Harga < Rp 200 -> Tick Rp 1
        assertEquals(1, SahamHelper.hitungTick(120))

        // Harga Rp 200 - < Rp 500 -> Tick Rp 2
        assertEquals(2, SahamHelper.hitungTick(338))

        // Harga Rp 500 - < Rp 2.000 -> Tick Rp 5
        assertEquals(5, SahamHelper.hitungTick(665))

        // Harga Rp 2.000 - < Rp 5.000 -> Tick Rp 10
        assertEquals(10, SahamHelper.hitungTick(2990))

        // Harga >= Rp 5.000 -> Tick Rp 25
        assertEquals(25, SahamHelper.hitungTick(6050))
    }

    // TES 2: Memverifikasi perhitungan biaya broker BUY (0,15%) dan total bayar bersih
    @Test
    fun hitungRincianOrder_buyMenambahkanBiayaBrokerDenganBenar() {
        // Given: Beli 10 lot BBCA di harga Rp 6.000 (Bruto = Rp 6.000.000)
        val hasilBuy = SahamHelper.hitungRincianOrder(
            jenisOrder = "BUY",
            jumlahLot = 10,
            hargaPerLembar = 6000
        )

        // Then: Fee 0,15% = Rp 9.000, Total Bayar Bersih = Rp 6.009.000
        assertEquals(6_000_000L, hasilBuy.nilaiBruto)
        assertEquals(9_000L, hasilBuy.biayaBroker)
        assertEquals(6_009_000L, hasilBuy.nilaiBersih)
    }

    // TES 3: Memverifikasi perhitungan biaya broker SELL (0,25%) dan total terima bersih
    @Test
    fun hitungRincianOrder_sellMengurangiBiayaBrokerDenganBenar() {
        // Given: Jual 10 lot BBCA di harga Rp 6.000 (Bruto = Rp 6.000.000)
        val hasilSell = SahamHelper.hitungRincianOrder(
            jenisOrder = "SELL",
            jumlahLot = 10,
            hargaPerLembar = 6000
        )

        // Then: Fee 0,25% = Rp 15.000, Total Terima Bersih = Rp 5.985.000
        assertEquals(6_000_000L, hasilSell.nilaiBruto)
        assertEquals(15_000L, hasilSell.biayaBroker)
        assertEquals(5_985_000L, hasilSell.nilaiBersih)
    }

    // TES 4: Memverifikasi indikator RSI (14) menunjukkan Overbought (> 70) saat harga terus naik
    @Test
    fun hitungDaftarRsi_hargaNaikTerusMenghasilkanOverbought() {
        // Given: Harga penutupan naik konsisten selama 16 hari
        val hargaNaik = listOf(
            100.0, 105.0, 110.0, 115.0, 120.0, 125.0, 130.0, 135.0,
            140.0, 145.0, 150.0, 155.0, 160.0, 165.0, 170.0, 175.0
        )

        // When: Hitung daftar RSI
        val daftarRsi = SahamHelper.hitungDaftarRsi(hargaNaik)
        val rsiTerakhir = daftarRsi.last()

        // Then: Nilai RSI terakhir harus berada di zona jenuh beli (> 70)
        assertTrue("Seharusnya Overbought (> 70), tetapi mendapat $rsiTerakhir", rsiTerakhir > 70.0)
    }

    // TES 5: Memverifikasi indikator MACD menghasilkan histogram positif saat tren menguat
    @Test
    fun hitungDaftarMacd_trenMenguatMenghasilkanHistogramPositif() {
        // Given: Data harga yang awalnya datar lalu melonjak tajam
        val hargaMelonjak = List(20) { 100.0 } + listOf(105.0, 112.0, 120.0, 130.0, 142.0, 155.0)

        // When: Hitung MACD (12, 26, 9)
        val daftarMacd = SahamHelper.hitungDaftarMacd(hargaMelonjak)
        val titikTerakhir = daftarMacd.last()

        // Then: Garis MACD berada di atas garis Signal (Histogram > 0)
        assertTrue("MACD harus positif saat tren menguat", titikTerakhir.macd > 0.0)
        assertTrue("Histogram harus positif", titikTerakhir.histogram > 0.0)
    }
}
