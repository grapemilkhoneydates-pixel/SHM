package com.example.shm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object SahamHelper {

    //1. Menghitung besaran 1 tick sesuai aturan resmi IDX
    fun hitungTick(harga: Int): Int {
        return when {
            harga < 200 -> 1
            harga < 500 -> 2
            harga < 2000 -> 5
            harga < 5000 -> 10
            else -> 25
        }
    }

    //2. Mengirim notifikasi sistem ke bilah atas HP Android
    fun kirimNotifikasiTarget(context: Context, kodeSaham: String, hargaTarget: Int) {
        val channelId = "channel_target_saham"

        // Buat saluran notifikasi (wajib untuk Android 8.0 ke atas)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Alert Target Saham",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi saat harga saham menyentuh target jual"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        // Cek izin notifikasi untuk Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val izinDiberikan = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!izinDiberikan) return
        }

        // Rakit tampilan notifikasi
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Target Jual Tercapai: $kodeSaham!")
            .setContentText("Harga $kodeSaham menyentuh target Rp $hargaTarget per lembar.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context).notify(kodeSaham.hashCode(), builder.build())
    }

    //3. Menghitung prediksi harga berdasarkan rata-rata perubahan harian (Trend Momentum)
    fun hitungPrediksiHarga(riwayatHarga: List<Double>, hargaSekarang: Int): Int {
        if (riwayatHarga.size < 2) return hargaSekarang

        // Hitung total selisih perubahan dari hari ke hari
        var totalPerubahan = 0.0
        for (i in 1 until riwayatHarga.size) {
            totalPerubahan += (riwayatHarga[i] - riwayatHarga[i - 1])
        }

        val rataRataPerubahan = totalPerubahan / (riwayatHarga.size - 1)
        val estimasiMentah = (hargaSekarang + rataRataPerubahan).toInt()

        // Bulatkan estimasi agar sesuai dengan kelipatan tick IDX
        val tick = hitungTick(hargaSekarang)
        val selisihDariSekarang = estimasiMentah - hargaSekarang
        val jumlahTick = selisihDariSekarang / tick
        return (hargaSekarang + (jumlahTick * tick)).coerceAtLeast(50)
    }

    // Data hasil perhitungan MACD per hari
    data class MacdTitik(
        val macd: Double,
        val signal: Double,
        val histogram: Double
    )

    // 4. Menghitung daftar nilai RSI (periode default 14) dari daftar harga penutupan
    fun hitungDaftarRsi(daftarClose: List<Double>, periode: Int = 14): List<Double> {
        if (daftarClose.isEmpty()) return emptyList()
        val hasilRsi = MutableList(daftarClose.size) { 50.0 }
        if (daftarClose.size <= 1) return hasilRsi

        val periodeEfektif = minOf(periode, daftarClose.size - 1)
        var rataGain = 0.0
        var rataLoss = 0.0

        for (i in 1..periodeEfektif) {
            val selisih = daftarClose[i] - daftarClose[i - 1]
            if (selisih >= 0) rataGain += selisih else rataLoss -= selisih
        }
        rataGain /= periodeEfektif
        rataLoss /= periodeEfektif

        for (i in periodeEfektif until daftarClose.size) {
            if (i > periodeEfektif) {
                val selisih = daftarClose[i] - daftarClose[i - 1]
                val gain = if (selisih > 0) selisih else 0.0
                val loss = if (selisih < 0) -selisih else 0.0
                rataGain = ((rataGain * (periodeEfektif - 1)) + gain) / periodeEfektif
                rataLoss = ((rataLoss * (periodeEfektif - 1)) + loss) / periodeEfektif
            }
            val rs = if (rataLoss == 0.0) 100.0 else rataGain / rataLoss
            hasilRsi[i] = 100.0 - (100.0 / (1.0 + rs))
        }
        return hasilRsi
    }

    // Fungsi bantu Exponential Moving Average (EMA) untuk MACD
    private fun hitungEma(data: List<Double>, periode: Int): List<Double> {
        if (data.isEmpty()) return emptyList()
        val k = 2.0 / (periode + 1)
        val hasil = mutableListOf(data[0])
        for (i in 1 until data.size) {
            val emaBaru = (data[i] * k) + (hasil[i - 1] * (1.0 - k))
            hasil.add(emaBaru)
        }
        return hasil
    }

    // 5. Menghitung daftar MACD (12, 26, 9) dari daftar harga penutupan
    fun hitungDaftarMacd(daftarClose: List<Double>): List<MacdTitik> {
        if (daftarClose.isEmpty()) return emptyList()
        val ema12 = hitungEma(daftarClose, 12)
        val ema26 = hitungEma(daftarClose, 26)
        val garisMacd = ema12.indices.map { i -> ema12[i] - ema26[i] }
        val garisSignal = hitungEma(garisMacd, 9)

        return garisMacd.indices.map { i ->
            val m = garisMacd[i]
            val s = garisSignal[i]
            MacdTitik(macd = m, signal = s, histogram = m - s)
        }
    }

    // Data hasil perhitungan Stochastic RSI per hari
    data class StochRsiTitik(
        val k: Double,
        val d: Double
    )

    // 6. Menghitung Stochastic RSI (14, 14, 3, 3) dari daftar RSI
    fun hitungDaftarStochRsi(
        daftarRsi: List<Double>,
        periodeStoch: Int = 14,
        smoothK: Int = 3,
        smoothD: Int = 3
    ): List<StochRsiTitik> {
        if (daftarRsi.isEmpty()) return emptyList()

        // Hitung nilai mentah Stochastic dari RSI
        val rawStoch = daftarRsi.indices.map { i ->
            val awal = (i - periodeStoch + 1).coerceAtLeast(0)
            val irisan = daftarRsi.subList(awal, i + 1)
            val minRsi = irisan.minOrNull() ?: daftarRsi[i]
            val maxRsi = irisan.maxOrNull() ?: daftarRsi[i]
            val rentang = maxRsi - minRsi
            if (rentang == 0.0) 50.0 else ((daftarRsi[i] - minRsi) / rentang) * 100.0
        }

        // Haluskan garis %K (SMA 3)
        val garisK = rawStoch.indices.map { i ->
            val awal = (i - smoothK + 1).coerceAtLeast(0)
            rawStoch.subList(awal, i + 1).average()
        }

        // Haluskan garis %D (SMA 3 dari %K)
        val garisD = garisK.indices.map { i ->
            val awal = (i - smoothD + 1).coerceAtLeast(0)
            garisK.subList(awal, i + 1).average()
        }

        return garisK.indices.map { i ->
            StochRsiTitik(k = garisK[i], d = garisD[i])
        }
    }

    // Data rincian biaya broker dan nilai bersih transaksi
    data class RincianOrder(
        val nilaiBruto: Long,
        val biayaBroker: Long,
        val nilaiBersih: Long
    )

    // 7. Menghitung biaya broker (Buy 0.15%, Sell 0.25%) dan nilai bersih
    fun hitungRincianOrder(
        jenisOrder: String,
        jumlahLot: Int,
        hargaPerLembar: Int,
        persenFeeBuy: Double = 0.0015,  // 0.15%
        persenFeeSell: Double = 0.0025  // 0.25%
    ): RincianOrder {
        val nilaiBruto = jumlahLot.toLong() * hargaPerLembar.toLong() * 100L
        val tarifFee = if (jenisOrder == "BUY") persenFeeBuy else persenFeeSell
        val biayaBroker = kotlin.math.round(nilaiBruto * tarifFee).toLong()

        val nilaiBersih = if (jenisOrder == "BUY") {
            nilaiBruto + biayaBroker
        } else {
            (nilaiBruto - biayaBroker).coerceAtLeast(0L)
        }

        return RincianOrder(
            nilaiBruto = nilaiBruto,
            biayaBroker = biayaBroker,
            nilaiBersih = nilaiBersih
        )
    }
    // 8. Mengirim kode OTP 6 digit ke bilah notifikasi HP untuk Verifikasi 2 Langkah
    fun kirimNotifikasiOtp(context: Context, kodeOtp: String) {
        val channelId = "target_saham_channel"
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Notifikasi & Keamanan IDX",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Kode Verifikasi Login IDX (OTP)")
            .setContentText("Kode OTP Anda: $kodeOtp. Jangan berikan kode ini kepada siapa pun.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        try {
            notificationManager.notify(9901, builder.build())
        } catch (e: SecurityException) {
            // Abaikan jika izin notifikasi belum diberikan
        }
    }


}