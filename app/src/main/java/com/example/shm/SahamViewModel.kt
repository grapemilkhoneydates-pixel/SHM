package com.example.shm

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat


data class Saham(
    val kode: String,
    val namaPerusahaan: String,
    val hargaPerLembar: Int
)

data class CandleData(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val tanggal: String = ""
)



class SahamViewModel(application: Application) : AndroidViewModel(application) {

    // 1. Daftar Saham Bawaan & Dinamis (bisa ditambah pengguna)
    val daftarSaham = mutableStateListOf(
        Saham("BBCA", "PT Bank Central Asia Tbk", 5950),
        Saham("BBRI", "PT Bank Rakyat Indonesia (Persero) Tbk", 2990),
        Saham("BMRI", "PT Bank Mandiri (Persero) Tbk", 3890),
        Saham("TLKM", "PT Telkom Indonesia (Persero) Tbk", 2200),
        Saham("ASII", "PT Astra International Tbk", 5600),
        Saham("BRPT", "PT Barito Pacific Tbk", 665)
    )

    // 2. Akses Penyimpanan Permanen HP
    private val prefs = application.getSharedPreferences(
        "portofolio_saham_prefs",
        Context.MODE_PRIVATE
    )
    // Koneksi ke Room Database (SQLite)
    private val transaksiDao = AppDatabase.getDatabase(application).transaksiDao()

    val riwayatOrderList: StateFlow<List<TransaksiOrder>> = transaksiDao.ambilSemuaRiwayat()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )


    // 3. State yang dipantau oleh layar UI
    val keranjangLot = mutableStateMapOf<String, Int>()
    val hargaPasarAktif = mutableStateMapOf<String, Int>()
    val targetJualMap = mutableStateMapOf<String, Int>()
    // Menyimpan Harga Rata-Rata Beli (Average Price) per emiten
    val avgPriceMap = mutableStateMapOf<String, Int>()

    val waktuMulaiTargetMap = mutableStateMapOf<String, Long>()
    val waktuKenaTargetMap = mutableStateMapOf<String, Long>()
    val riwayatHargaMap = mutableStateMapOf<String, List<Double>>()
    val candleMap = mutableStateMapOf<String, List<CandleData>>()
    val saranEmitenOnline = mutableStateListOf<Saham>()
    var sedangMencariEmiten by mutableStateOf(false)
        private set



    var kataKunci by mutableStateOf("")
        private set

    var kutipanHariIni by mutableStateOf("Memuat insight pasar dari internet...")
        private set

    var sedangMemuatHarga by mutableStateOf(false)
        private set

    // Saldo RDN / Kas tersedia (tersimpan permanen di HP)
    var saldoKas by mutableStateOf(0L)
        private set


    // 4. Inisialisasi data tersimpan dan tarik harga terbaru saat pertama kali dibuka
    init {
        val daftarCustomTersimpan = prefs.getStringSet("CUSTOM_SAHAM_SET", emptySet()) ?: emptySet()
        saldoKas = prefs.getLong("SALDO_KAS_RDN", 0L)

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

            val avgTersimpan = prefs.getInt("AVG_${saham.kode}", 0)
            if (avgTersimpan > 0) {
                avgPriceMap[saham.kode] = avgTersimpan
            }

        }

        muatKutipanBaru()
        perbaruiSemuaHargaLive(application)
    }

    // 5. Data tersaring & total portofolio berbasis harga live
    val sahamTersaring: List<Saham>
        get() {
            if (kataKunci.isBlank()) return daftarSaham

            // Prioritaskan yang kodenya persis sama dengan kata kunci (misal: "BUMI")
            val cocokPersis = daftarSaham.filter { it.kode.equals(kataKunci.trim(), ignoreCase = true) }
            if (cocokPersis.isNotEmpty()) return cocokPersis

            return daftarSaham.filter { saham ->
                saham.kode.contains(kataKunci, ignoreCase = true) ||
                        saham.namaPerusahaan.contains(kataKunci, ignoreCase = true)
            }
        }


    val totalSemuaPortofolio: Int
        get() = daftarSaham.sumOf { saham ->
            val lot = keranjangLot[saham.kode] ?: 0
            val hargaLive = hargaPasarAktif[saham.kode] ?: saham.hargaPerLembar
            lot * hargaLive * 100
        }

    // 6. Fungsi Pencarian & Format Rupiah
    fun ubahKataKunci(teksBaru: String) {
        kataKunci = teksBaru
    }

    fun formatRupiah(angka: Int): String {
        return formatRupiahLong(angka.toLong())
    }

    fun formatRupiahLong(angka: Long): String {
        val formatIndonesia = NumberFormat.getNumberInstance(Locale("id", "ID"))
        return "Rp ${formatIndonesia.format(angka)}"
    }


    // 7. Fungsi Tambah, Kurangi, & Reset Lot
    fun tambahLot(kodeSaham: String) {
        val lotBaru = (keranjangLot[kodeSaham] ?: 0) + 1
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

    fun aturLotManual(kodeSaham: String, lotBaru: Int) {
        val lotValid = lotBaru.coerceAtLeast(0)
        if (lotValid > 0) {
            keranjangLot[kodeSaham] = lotValid
            prefs.edit().putInt(kodeSaham, lotValid).apply()
        } else {
            keranjangLot.remove(kodeSaham)
            prefs.edit().remove(kodeSaham).apply()
        }
    }

    // 12. Fungsi Deposit Saldo RDN
    fun depositSaldo(nominalDeposit: Long) {
        if (nominalDeposit <= 0L) return
        saldoKas += nominalDeposit
        prefs.edit().putLong("SALDO_KAS_RDN", saldoKas).apply()
    }

    fun eksekusiDanCatatOrder(
        kodeSaham: String,
        jenisOrder: String,
        lotTransaksi: Int,
        hargaEksekusi: Int
    ) {
        if (lotTransaksi <= 0) return

        val lotSaatIni = keranjangLot[kodeSaham] ?: 0
        val rincian = SahamHelper.hitungRincianOrder(jenisOrder, lotTransaksi, hargaEksekusi)

        if (jenisOrder == "BUY") {
            if (saldoKas < rincian.nilaiBersih) return
            saldoKas -= rincian.nilaiBersih
        } else {
            if (lotSaatIni < lotTransaksi) return
            saldoKas += rincian.nilaiBersih
        }
        prefs.edit().putLong("SALDO_KAS_RDN", saldoKas).apply()

        val lotSetelahOrder = if (jenisOrder == "BUY") {
            lotSaatIni + lotTransaksi
        } else {
            lotSaatIni - lotTransaksi
        }

        // Hitung & simpan Harga Rata-Rata (Average Price)
        if (jenisOrder == "BUY") {
            val avgLama = avgPriceMap[kodeSaham] ?: hargaEksekusi
            val avgBaru = if (lotSaatIni > 0 && avgLama > 0) {
                (((lotSaatIni.toLong() * avgLama.toLong()) + (lotTransaksi.toLong() * hargaEksekusi.toLong())) / lotSetelahOrder.toLong()).toInt()
            } else {
                hargaEksekusi
            }
            avgPriceMap[kodeSaham] = avgBaru
            prefs.edit().putInt("AVG_$kodeSaham", avgBaru).apply()
        } else if (lotSetelahOrder == 0) {
            avgPriceMap.remove(kodeSaham)
            prefs.edit().remove("AVG_$kodeSaham").apply()
        }

        // 1. Perbarui jumlah lot aktif
        aturLotManual(kodeSaham, lotSetelahOrder)

        // 2. Simpan bukti transaksi ke Room Database (SQLite)
        viewModelScope.launch {
            transaksiDao.simpanOrder(
                TransaksiOrder(
                    kodeSaham = kodeSaham,
                    jenisOrder = jenisOrder,
                    jumlahLot = lotTransaksi,
                    hargaEksekusi = hargaEksekusi,
                    totalNilai = rincian.nilaiBersih
                )
            )
        }
    }




    fun hapusSemuaRiwayatOrder() {
        viewModelScope.launch {
            transaksiDao.hapusSemuaRiwayat()
        }
    }



    fun resetSemua() {
        keranjangLot.clear()
        val editor = prefs.edit()
        for (saham in daftarSaham) {
            editor.remove(saham.kode)
        }
        editor.apply()
    }

    // 8. Fungsi Input Saham Baru Secara Mandiri
    fun tambahSahamBaru(context: Context, kodeInput: String, namaInput: String) {
        val kodeBersih = kodeInput.trim().uppercase()
        val namaBersih = namaInput.trim().ifEmpty { "$kodeBersih Tbk" }

        if (kodeBersih.isEmpty()) return

        // Jika sudah ada, pindahkan ke urutan paling atas (index 0) agar langsung tampil
        val indeksLama = daftarSaham.indexOfFirst { it.kode == kodeBersih }
        if (indeksLama != -1) {
            val sahamExisting = daftarSaham.removeAt(indeksLama)
            daftarSaham.add(0, sahamExisting)
            return
        }

        val sahamBaru = Saham(kodeBersih, namaBersih, 100)
        daftarSaham.add(0, sahamBaru)
        hargaPasarAktif[kodeBersih] = 100

        val setLama = prefs.getStringSet("CUSTOM_SAHAM_SET", emptySet())?.toMutableSet() ?: mutableSetOf()
        setLama.add("$kodeBersih|$namaBersih")
        prefs.edit().putStringSet("CUSTOM_SAHAM_SET", setLama).apply()

        perbaruiSemuaHargaLive(context)
    }

    fun hapusSaham(kodeSaham: String) {
        val kodeBersih = kodeSaham.trim().uppercase()

        // Hapus dari daftar aktif
        daftarSaham.removeAll { it.kode == kodeBersih }

        // Bersihkan state lot, harga, target, waktu hit, dan grafik dari memori
        keranjangLot.remove(kodeBersih)
        hargaPasarAktif.remove(kodeBersih)
        targetJualMap.remove(kodeBersih)
        waktuMulaiTargetMap.remove(kodeBersih)
        waktuKenaTargetMap.remove(kodeBersih)
        riwayatHargaMap.remove(kodeBersih)
        candleMap.remove(kodeBersih)

        // Hapus permanen dari SharedPreferences
        val setLama = prefs.getStringSet("CUSTOM_SAHAM_SET", emptySet())?.toMutableSet() ?: mutableSetOf()
        setLama.removeAll { it.startsWith("$kodeBersih|") }

        prefs.edit()
            .putStringSet("CUSTOM_SAHAM_SET", setLama)
            .remove(kodeBersih)
            .remove("TARGET_$kodeBersih")
            .remove("MULAI_$kodeBersih")
            .remove("KENA_$kodeBersih")
            .apply()

        // Kosongkan kotak pencarian jika kode yang dihapus sedang dicari
        if (kataKunci.equals(kodeBersih, ignoreCase = true)) {
            kataKunci = ""
        }
    }


    fun aturTargetJual(kodeSaham: String, targetBaru: Int) {
        val hargaValid = targetBaru.coerceAtLeast(1)
        val waktuSekarang = System.currentTimeMillis()

        targetJualMap[kodeSaham] = hargaValid
        waktuMulaiTargetMap[kodeSaham] = waktuSekarang
        waktuKenaTargetMap.remove(kodeSaham)

        prefs.edit()
            .putInt("TARGET_$kodeSaham", hargaValid)
            .putLong("MULAI_$kodeSaham", waktuSekarang)
            .remove("KENA_$kodeSaham")
            .apply()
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
        aturTargetJual(kodeSaham, targetBaru)
    }

    fun catatTargetTercapaiJikaKena(context: Context, kodeSaham: String, hargaBaru: Int) {
        val targetDipasang = targetJualMap[kodeSaham] ?: 0
        if (targetDipasang > 0 && hargaBaru >= targetDipasang) {
            if (!waktuKenaTargetMap.containsKey(kodeSaham)) {
                val waktuHit = System.currentTimeMillis()
                waktuKenaTargetMap[kodeSaham] = waktuHit
                prefs.edit().putLong("KENA_$kodeSaham", waktuHit).apply()
            }
            SahamHelper.kirimNotifikasiTarget(context, kodeSaham, targetDipasang)
        }
    }

    fun dapatkanTeksStatusHit(kodeSaham: String): String {
        val mulai = waktuMulaiTargetMap[kodeSaham] ?: return "Belum dipasang"
        val kena = waktuKenaTargetMap[kodeSaham]
        val satuHariMs = 24 * 60 * 60 * 1000L

        return if (kena != null && kena >= mulai) {
            val jumlahHari = ((kena - mulai) / satuHariMs).toInt().coerceAtLeast(1)
            "$jumlahHari hari"
        } else {
            val hariBerjalan = ((System.currentTimeMillis() - mulai) / satuHariMs).toInt()
            if (hariBerjalan == 0) "Menunggu (Hari ke-1)" else "Menunggu ($hariBerjalan hari)"
        }
    }

    fun simulasiHargaPasarNaik(context: Context, kodeSaham: String) {
        val hargaSekarang = hargaPasarAktif[kodeSaham] ?: return
        val tick = SahamHelper.hitungTick(hargaSekarang)
        val hargaBaru = hargaSekarang + tick
        hargaPasarAktif[kodeSaham] = hargaBaru

        catatTargetTercapaiJikaKena(context, kodeSaham, hargaBaru)
    }

    // 10. Koneksi API Internet (Kutipan & Harga Live Yahoo Finance)
    fun muatKutipanBaru() {
        kutipanHariIni = "Memuat insight pasar..."
        viewModelScope.launch {
            try {
                val hasil = RetrofitClient.instance.ambilKutipanAcak()
                kutipanHariIni = "\"${hasil.quote}\" — ${hasil.author}"
            } catch (e: Exception) {
                kutipanHariIni = "Mode Offline (Gagal memuat kutipan)"
            }
        }
    }

    fun perbaruiSemuaHargaLive(context: Context) {
        viewModelScope.launch {
            sedangMemuatHarga = true
            for (saham in daftarSaham) {
                try {
                    val respons = StockRetrofitClient.instance.ambilDataSaham(
                        symbol = "${saham.kode}.JK",
                        timestamp = System.currentTimeMillis()
                    )
                    val hasil = respons.chart?.result?.firstOrNull()


                    val quote = hasil?.indicators?.quote?.firstOrNull()
                    val daftarTimestamp = hasil?.timestamp ?: emptyList()
                    val daftarOpen = quote?.open ?: emptyList()
                    val daftarHigh = quote?.high ?: emptyList()
                    val daftarLow = quote?.low ?: emptyList()
                    val daftarCloseMentah = quote?.close ?: emptyList()
                    val formatTanggal = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))

                    val listCandleBaru = mutableListOf<CandleData>()
                    for (i in daftarCloseMentah.indices) {
                        val o = daftarOpen.getOrNull(i)
                        val h = daftarHigh.getOrNull(i)
                        val l = daftarLow.getOrNull(i)
                        val c = daftarCloseMentah.getOrNull(i)
                        val tsDetik = daftarTimestamp.getOrNull(i)
                        val teksTgl = if (tsDetik != null) {
                            formatTanggal.format(java.util.Date(tsDetik * 1000L))
                        } else {
                            ""
                        }

                        if (o != null && h != null && l != null && c != null) {
                            listCandleBaru.add(CandleData(o, h, l, c, teksTgl))
                        }
                    }

                    // Tambahkan batang candle sesi hari ini dari meta jika belum masuk ke daftar harian
                    val meta = hasil?.meta
                    val hargaLiveSekarang = meta?.regularMarketPrice
                    if (hargaLiveSekarang != null && hargaLiveSekarang > 0) {
                        val candleTerakhir = listCandleBaru.lastOrNull()
                        val openHariIni = meta.regularMarketOpen ?: (candleTerakhir?.close ?: hargaLiveSekarang)
                        val highHariIni = maxOf(meta.regularMarketDayHigh ?: hargaLiveSekarang, openHariIni, hargaLiveSekarang)
                        val lowHariIni = minOf(meta.regularMarketDayLow ?: hargaLiveSekarang, openHariIni, hargaLiveSekarang)
                        val tglHariIni = formatTanggal.format(java.util.Date())

                        if (candleTerakhir == null || candleTerakhir.close != hargaLiveSekarang) {
                            listCandleBaru.add(
                                CandleData(
                                    open = openHariIni,
                                    high = highHariIni,
                                    low = lowHariIni,
                                    close = hargaLiveSekarang,
                                    tanggal = tglHariIni
                                )
                            )
                        }
                    }

                    if (listCandleBaru.isNotEmpty()) {
                        candleMap[saham.kode] = listCandleBaru
                    }

                    if (listCandleBaru.isNotEmpty()) {
                        candleMap[saham.kode] = listCandleBaru
                    }

                    val daftarClose = daftarCloseMentah.filterNotNull()
                    val hargaDariCloseTerakhir = daftarClose.lastOrNull()?.toInt()
                    val hargaMeta = hasil?.meta?.regularMarketPrice?.toInt()
                    val hargaLive = hargaMeta ?: hargaDariCloseTerakhir

                    if (hargaLive != null && hargaLive > 0) {
                        hargaPasarAktif[saham.kode] = hargaLive
                        catatTargetTercapaiJikaKena(context, saham.kode, hargaLive)
                    }

                    if (daftarClose.isNotEmpty()) {
                        riwayatHargaMap[saham.kode] = daftarClose
                    }


                    if (hargaLive != null && hargaLive > 0) {
                        hargaPasarAktif[saham.kode] = hargaLive
                        catatTargetTercapaiJikaKena(context, saham.kode, hargaLive)
                    }

                    if (daftarClose.isNotEmpty()) {
                        riwayatHargaMap[saham.kode] = daftarClose
                    }
                } catch (e: Exception) {
                    // Pertahankan data terakhir jika terjadi gangguan jaringan
                }
            }
            sedangMemuatHarga = false
        }
    }

    fun cariKandidatEmiten(kataKunciInput: String) {
        val kueri = kataKunciInput.trim()
        if (kueri.length < 2) {
            saranEmitenOnline.clear()
            return
        }

        viewModelScope.launch {
            sedangMencariEmiten = true
            try {
                val respons = StockSearchRetrofitClient.instance.cariEmiten(query = kueri)
                val hasilJk = respons.quotes
                    ?.filter { it.symbol?.endsWith(".JK", ignoreCase = true) == true }
                    ?.mapNotNull { item ->
                        val kodeBersih = item.symbol?.removeSuffix(".JK")?.uppercase() ?: return@mapNotNull null
                        val namaResmi = item.longname ?: item.shortname ?: "$kodeBersih Tbk"
                        Saham(kodeBersih, namaResmi, 100)
                    } ?: emptyList()

                saranEmitenOnline.clear()
                saranEmitenOnline.addAll(hasilJk)
            } catch (e: Exception) {
                // Jika offline, cari dari daftar lokal yang sudah ada
                saranEmitenOnline.clear()
                saranEmitenOnline.addAll(
                    daftarSaham.filter {
                        it.kode.contains(kueri, ignoreCase = true) ||
                                it.namaPerusahaan.contains(kueri, ignoreCase = true)
                    }
                )
            }
            sedangMencariEmiten = false
        }
    }

}
