package com.example.medicinereminder.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object OpenFdaClient {

    // Short timeouts on purpose: a spinner that never resolves is worse for an elderly user
    // than a prompt "couldn't reach the server" message.
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val api: OpenFdaApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.fda.gov/")
            .client(httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenFdaApi::class.java)
    }
}
