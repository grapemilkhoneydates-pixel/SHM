package com.example.shm

import androidx.compose.runtime.mutableStateListOf
import java.text.NumberFormat
import java.util.Locale
import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.io.DataInput

class SahamViewModel(application: Application) : AndroidViewModel(application) {
    //1. Akses penyimpanan lokal HP langsung dari ViewModel
    private val prefs = application.getSharedPreferences("portofolio_shm_prefs", Context.MODE_PRIVATE)

    //2. Sumber data daftar saham
    val daftarSaham = mutableStateListOf(
        Saham("BBCA", "Bank Central Asia Tbk", 5975),
        Saham("BBRI", "Bank Rakyat Indonesia Tbk", 3040),
        Saham("BMRI", "Bank Mandiri Tbk", 3890),
        Saham("TLKM", "Telkom Indonesia Tbk", 2200),
        Saham("ASII", "Astra International Tbk", 5600),
        Saham("BRPT", "Barito Pacific Tbk", 610)
    )

    //3. Memori Keranjang lot & kata kunci pencarian
    val keranjangLot = mutableStateMapOf<String, Int>()

    // Menyimpan harga pasar aktif tiap saham (bisa berubah saat disimulasikan)
    val hargaPasarAktif = mutableStateMapOf<String, Int>()

    // Menyimpan target harga jual yang dipasang pengguna
    val targetJualMap = mutableStateMapOf<String, Int>()
    val waktuMulaiTargetMap = mutableStateMapOf<String, Long>()
    val waktuKenaTargetMap = mutableStateMapOf<String, Long>()

    val riwayatHargaMap = mutableStateMapOf<String, List<Double>>()
    var sedangMemuatHarga by mutableStateOf(false)
        private set

    var kataKunci by mutableStateOf("")
        private set
    // State baru untuk menampung data yang datang dari internet
    var kutipanHariIni by mutableStateOf("Memuat insight pasar dari internet")

    //4. Blok init otomatis berjalan 1 kali saat ViewModel dibuat (memuat data lama dari HP)
    init {
        // Muat daftar saham custom yang pernah ditambahkan pengguna
        val daftarCustomTersimpan = prefs.getStringSet("CUSTOM_SAHAM_SET", emptySet()) ?: emptySet()
        for (item in daftarCustomTersimpan) {
            val bagian = item.split("|")
            if (bagian.size == 2) {
                val kodeCustom = bagian[0]
                val namaCustom = bagian[1]
                if (daftarSaham.none { it.kode == kodeCustom }) {
                    daftarSaham.add(Saham(kodeCustom, namaCustom, 100))
                }
            }
        }

        for (saham in daftarSaham) {
            val lotTersimpan = prefs.getInt(saham.kode, 0)
            if (lotTersimpan > 0) {
                keranjangLot[saham.kode] = lotTersimpan
            }
            hargaPasarAktif[saham.kode] = saham.hargaPerLembar

            val targetTersimpan = prefs.getInt("TARGET_${saham.kode}", 0)
            if (targetTersimpan > 0) {
                targetJualMap[saham.kode] = targetTersimpan
            }

            val mulaiTersimpan = prefs.getLong("MULAI_${saham.kode}", 0L)
            if (mulaiTersimpan > 0L) {
                waktuMulaiTargetMap[saham.kode] = mulaiTersimpan
            }

            val kenaTersimpan = prefs.getLong("KENA_${saham.kode}", 0L)
            if (kenaTersimpan > 0L) {
                waktuKenaTargetMap[saham.kode] = kenaTersimpan
            }

        }

        // Mengambil data dari internet secara asinkron (Caroutines)
        viewModelScope.launch {
            try {
                val hasil = RetrofitClient.instance.ambilKutipanAcak()
                kutipanHariIni = "\"${hasil.quote}\" - ${hasil.author}"
            } catch (e: Exception) {
                kutipanHariIni = "Mode Offline (Gagal memuat data internet)"
            }
        }
        muatKutipanBaru()
        perbaruiSemuaHargaLive(getApplication())
    }

    fun muatKutipanBaru() {
        kutipanHariIni = "Memuat insight pasar..."
        viewModelScope.launch {
            try {
                val hasil = RetrofitClient.instance.ambilKutipanAcak()
                kutipanHariIni = "\"${hasil.quote}\" - ${hasil.author}"
            } catch (e: Exception) {
                kutipanHariIni = "Mode Offline (Gagal memuat data internet)"
            }
        }
    }


    //5. Daftar saham yang otomatis tersaring sesuai kata kunci
    val sahamTersaring: List<Saham>
        get() = daftarSaham.filter { saham ->
            saham.kode.contains(kataKunci, ignoreCase = true) ||
                    saham.namaPerusahaan.contains(kataKunci, ignoreCase = true)
        }

    //6. Total keseluruhan portofolio
    val totalSemuaPortofolio: Int
        get() = daftarSaham.sumOf { saham ->
            val lot = keranjangLot[saham.kode] ?: 0
            val hargaLive = hargaPasarAktif[saham.kode] ?: saham.hargaPerLembar
            lot * hargaLive * 100
        }

    //7. Fungsi-fungsi aksi yang dipanggil oleh layar(View)
    fun ubahKataKunci(teksBaru: String) {
        kataKunci = teksBaru
    }

    fun  tambahLot(kodeSaham: String) {
        val lotSekarang = keranjangLot[kodeSaham] ?: 0
        val lotBaru = lotSekarang + 1
        keranjangLot[kodeSaham] = lotBaru
        prefs.edit().putInt(kodeSaham, lotBaru).apply()
    }

    fun kurangiLot(kodeSaham: String) {
        val lotSekarang = keranjangLot[kodeSaham] ?: 0
        if (lotSekarang > 0) {
            val lotBaru = lotSekarang - 1
            keranjangLot[kodeSaham] = lotBaru
            prefs.edit().putInt(kodeSaham, lotBaru).apply()
        }
    }

    // Pada fungsi fungsi resetSemua didalam , jika hanya ingin menghapus
    // jumlah lot tanpa menghapus saham custom yang sudah ditambahkan, bisa menggunaka
    // prefs.edit().remove() per kode saham atau membiarkan resetSemua() mereset seluruh data ke awal
    fun resetSemua() {
        keranjangLot.clear()
        prefs.edit().clear().apply()
    }
    fun formatRupiah(angka: Int): String {
        val formatIndonesia = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp ${formatIndonesia.format(angka)}"
    }

    fun ubahTargetSesuaiTick(kodeSaham: String, naik: Boolean) {
        val hargaDasar = hargaPasarAktif[kodeSaham] ?: 0
        val targetSekarang = targetJualMap[kodeSaham] ?: hargaDasar
        val tick = SahamHelper.hitungTick(targetSekarang)

        val targetBaru = if (naik) {
            targetSekarang + tick
        } else {
            (targetSekarang - tick).coerceAtLeast(1)
        }

        targetJualMap[kodeSaham] = targetBaru
        prefs.edit().putInt("TARGET_$kodeSaham", targetBaru).apply()
    }

    fun simulasiHargaPasarNaik(context: Context, kodeSaham: String) {
        val hargaSekarang = hargaPasarAktif[kodeSaham] ?: return
        val tick = SahamHelper.hitungTick(hargaSekarang)
        val hargaBaru = hargaSekarang + tick
        hargaPasarAktif[kodeSaham] = hargaBaru

        // Cek apakah harga pasar baru menyentuh atau melewati target jual!
        val targetDipasang = targetJualMap[kodeSaham] ?: 0
        if (targetDipasang > 0 && hargaBaru >= targetDipasang) {
            SahamHelper.kirimNotifikasiTarget(context, kodeSaham, targetDipasang)
        }
    }

    fun perbaruiSemuaHargaLive(context: Context) {
        viewModelScope.launch {
            sedangMemuatHarga = true
            for (saham in daftarSaham) {
                try {
                    // Tambahkan akhiran .JK untuk kode saham Bursa Efek Indonesia
                    val respons = StockRetrofitClient.instance.ambilDataSaham(
                        "${saham.kode}.JK",
                        timestamp = System.currentTimeMillis()
                    )
                    val hasil = respons.chart?.result?.firstOrNull()


                    val daftarClose = hasil?.indicators?.quote?.firstOrNull()?.close?.filterNotNull() ?: emptyList()
                    val hargaDariCloseTerakhir = daftarClose.lastOrNull()?.toInt()
                    val hargaMeta = hasil?.meta?.regularMarketPrice?.toInt()
                    val namaResmiBursa = hasil?.meta?.longName ?: hasil?.meta?.shortName


                    // Jika nama emiten masih berupa nama sementara ("KODE Tbk")
                    // dan server punya nama resmi, perbarui otomatis!
                    if (!namaResmiBursa.isNullOrBlank() && saham.namaPerusahaan != namaResmiBursa) {
                        val indeks = daftarSaham.indexOfFirst { it.kode == saham.kode }
                        if (indeks != -1) {
                            daftarSaham[indeks] = saham.copy(namaPerusahaan = namaResmiBursa)

                            // Perbarui juga yang tersimpan di Shared Preferences
                            val setLama = prefs.getStringSet("CUSTOM_SAHAM_SET", emptySet())?.toMutableSet() ?: mutableSetOf()
                            setLama.removeAll { it.startsWith("${saham.kode}|") }
                            setLama.add("${saham.kode}|$namaResmiBursa")
                            prefs.edit().putStringSet("CUSTOM_SAHAM_SET", setLama).apply()
                        }
                    }

                    // Prioritaskan harga penutupan terakhir dari grafik jika tersedia
                    val hargaLive = hargaDariCloseTerakhir ?: hargaMeta

                    if (hargaLive != null && hargaLive > 0) {
                        hargaPasarAktif[saham.kode] = hargaLive

                        // Cek apakah harga pasar langsung menyentuh target jual
                        val targetDipasang = targetJualMap[saham.kode] ?: 0
                        if (targetDipasang > 0 && hargaLive >= targetDipasang) {
                            SahamHelper.kirimNotifikasiTarget(context,saham.kode, targetDipasang)
                        }
                    }

                    if (daftarClose.isNotEmpty()) {
                        riwayatHargaMap[saham.kode] = daftarClose
                    }
                } catch (e: Exception) {
                    // Tampilkan pesan error asli di kartu atas layar utama agar mudah dilacak
                    // Jika gagal/offline, tetap pertahankan harga terakhir yang ada
                    kutipanHariIni = "Error ${saham.kode}: ${e.javaClass.simpleName} - ${e.message}"
                }
            }
            sedangMemuatHarga = false
        }
    }

    fun tambahSahamBaru(context: Context, kodeInput: String, namaInput: String) {
        val kodeBersih = kodeInput.trim().uppercase()
        val namaBersih = namaInput.trim().ifEmpty { "$kodeBersih Tbk" }

        // Hindari duplikat jika kode saham sudah ada di daftar
        if (kodeBersih.isEmpty() || daftarSaham.any { it.kode == kodeBersih })return

        val sahamBaru = Saham(kodeBersih, namaBersih, 100)
        daftarSaham.add(sahamBaru)
        hargaPasarAktif[kodeBersih] = 100

        // Simpan ke daftar permanen SharedPreferences
        val setLama = prefs.getStringSet("CUSTOM_SAHAM_SET", emptySet())?.toMutableSet() ?: mutableSetOf()
        setLama.add("$kodeBersih|$namaBersih")
        prefs.edit().putStringSet("CUSTOM_SAHAM_SET", setLama ).apply()

        // Langsung tarik harga live dan riwayat 5 hari dari Yahoo Finance
        perbaruiSemuaHargaLive(context)
    }

    fun aturTargetJual(kodeSaham: String, targetBaru: Int) {
        val hargaValid = targetBaru.coerceAtLeast(1)
        val waktuSekarang = System.currentTimeMillis()

        targetJualMap[kodeSaham] = hargaValid
        waktuMulaiTargetMap[kodeSaham] = waktuSekarang
        // Reset status hit karena target baru saja diubah
        waktuKenaTargetMap.remove(kodeSaham)

        prefs.edit()
            .putInt("TARGET_$kodeSaham", hargaValid)
            .putLong("MULAI_$kodeSaham", waktuSekarang)
            .remove("KENA_$kodeSaham")
            .apply()
    }

    // Mencatat waktu hit otomatis jika harga pasar menyentuh target
    fun catatTargetTercapaiJikaKena(context: Context, kodeSaham: String, hargaBaru: Int) {
        val targetDipasang = targetJualMap[kodeSaham] ?: 0
        if (targetDipasang > 0 && hargaBaru >= targetDipasang) {
            // Catat waktu hit pertama kali jika belum pernah tercatat
            if (!waktuKenaTargetMap.containsKey(kodeSaham)) {
                val waktuHit = System.currentTimeMillis()
                waktuKenaTargetMap[kodeSaham] = waktuHit
                prefs.edit().putLong("KENA_$kodeSaham", waktuHit).apply()
            }
            SahamHelper.kirimNotifikasiTarget(context, kodeSaham, targetDipasang)
        }
    }

    // Menghitung teks status kolom "Hit" (misal: 1 hari atau "Belum kena")
    fun dapatkanTeksStatusHit(kodeSaham: String): String {
        val mulai = waktuMulaiTargetMap[kodeSaham] ?: return "Belum dipasang"
        val kena = waktuKenaTargetMap[kodeSaham]
        val satuHariMs = 24 * 60 * 60 * 1000L

        return if (kena != null && kena >= mulai) {
            // Minimal dihitung 1 hari jika kena pada hari yang sama
            val jumlahHari = ((kena - mulai) / satuHariMs).toInt().coerceAtLeast(1)
            "$jumlahHari hari"
        } else {
            val hariBerjalan = ((System.currentTimeMillis() - mulai) / satuHariMs).toInt()
            if (hariBerjalan == 0) "Menunggu (Hari ke-1" else "Menunggu ($hariBerjalan hari"
        }
    }
}


