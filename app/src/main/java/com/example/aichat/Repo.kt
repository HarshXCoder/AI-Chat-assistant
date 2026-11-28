package com.example.aichat

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

data class Part(val text: String)
data class Content(val role: String?, val parts: List<Part>)
data class GenReq(val contents: List<Content>, val systemInstruction: Content? = null)
data class Cand(val content: Content?)
data class GenRes(val candidates: List<Cand>?)

interface GeminiApi {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generate(
        @Path("model") model: String,
        @Header("x-goog-api-key") key: String,
        @Body body: GenReq
    ): GenRes
}

object Repo {
    const val MODEL = "gemini-2.5-flash"
    const val SYSTEM = "You are a helpful, friendly assistant. Keep answers clear and concise."

    val api: GeminiApi by lazy {
        val ok = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://generativelanguage.googleapis.com/")
            .client(ok)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeminiApi::class.java)
    }
}
