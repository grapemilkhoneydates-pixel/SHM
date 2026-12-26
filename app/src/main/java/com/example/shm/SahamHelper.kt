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
}