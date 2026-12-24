package com.example.shm

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

//1. Cetakan data yang cocok dengan format JSON dari server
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
