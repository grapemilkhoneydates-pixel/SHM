package com.example.shm

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query
import java.sql.Timestamp


//1. Cetakan data yang cocok dengan format JSON dari server
//1. Cetakan data Kutipan (tetap dipertahankan)
data class KutipanResponse(
    val id: Int,
    val quote: String,
    val author: String
)

//2. Daftar alamat tujuan (Endpoint) API
interface ApiService {
    @GET("quotes/random")
    suspend fun ambilKutipanAcak(): KutipanResponse
}

//3. Mesin utama Retrofit untuk terhubung ke internet
object RetrofitClient {
    private const val BASE_URL = "https://dummyjson.com"

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}

// Cetakan JSON untuk Data Harga Pasar & Riwayat Yahoo Finance
data class YahooChartResponse(
    val chart: YahooChartData?
)

data class YahooChartData(
    val result: List<YahooResult>?
)

data class YahooResult(
    val meta: YahooMeta?,
    val timestamp: List<Long>?,
    val indicators: YahooIndicators?
)

data class YahooMeta(
    val regularMarketPrice: Double?,
    val regularMarketOpen: Double?,
    val regularMarketDayHigh: Double?,
    val regularMarketDayLow: Double?,
    val longName: String?,
    val shortName: String?
)


data class YahooIndicators(
    val quote: List<YahooQuote>?
)
data class YahooQuote(
    val open: List<Double?>?,
    val high: List<Double?>?,
    val low: List<Double?>?,
    val close: List<Double?>?
)


//3. Layanan API Harga Saham Indonesia (.JK)
interface StockApiService {
    @retrofit2.http.Headers(
        "Cache-Control: no-cache, no-store, must-revalidate",
        "Pragma: no-cache",
        "Expires: 0"
    )
    @GET("v8/finance/chart/{symbol}")
    suspend fun ambilDataSaham(
        @Path("symbol") symbol: String,
        @Query("range") range: String = "1y",
        @Query("interval") interval: String = "1d",
        @Query("includePrePost") includePrePost: Boolean = false,
        @Query("_") timestamp: Long = System.currentTimeMillis(),
        @Header("User-Agent") userAgent: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
    ): YahooChartResponse


}

object StockRetrofitClient {
    // Menggunakan query2 agar mengambil data segar dari server utama web Yahoo Finace
    private const val BASE_URL = "https://" + "query2.finance." + "yahoo.com" + "/"

    val instance: StockApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StockApiService::class.java)

    }
}
// 4. Cetakan JSON untuk Fitur Pencarian / Autocomplete Emiten
data class YahooSearchResponse(
    val quotes: List<YahooSearchQuote>?
)

data class YahooSearchQuote(
    val symbol: String?,
    val longname: String?,
    val shortname: String?,
    val exchange: String?
)

interface StockSearchApiService {
    @GET("v1/finance/search")
    suspend fun cariEmiten(
        @Query("q") query: String,
        @Query("quotesCount") quotesCount: Int = 10,
        @Header("User-Agent") userAgent: String = "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
    ): YahooSearchResponse
}

object StockSearchRetrofitClient {
    private const val BASE_URL = "https://" + "query2.finance." + "yahoo.com" + "/"

    val instance: StockSearchApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StockSearchApiService::class.java)
    }
}
