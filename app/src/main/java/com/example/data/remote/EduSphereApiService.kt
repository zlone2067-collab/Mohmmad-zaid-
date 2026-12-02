package com.example.data.remote

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ApiHealthResponse(
    val status: String = "ok",
    val version: String = "3.0.0",
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class AuthLoginRequest(
    val schoolCode: String,
    val email: String,
    val passwordDigest: String
)

@JsonClass(generateAdapter = true)
data class AuthLoginResponse(
    val token: String,
    val userId: String,
    val schoolId: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class SchoolSyncPayload(
    val schoolId: String,
    val schoolCode: String,
    val studentCount: Int,
    val staffCount: Int,
    val invoiceCount: Int,
    val attendanceCount: Int,
    val athleteCount: Int,
    val backupJsonChecksum: String,
    val syncedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class SyncAckResponse(
    val accepted: Boolean,
    val serverTimestamp: Long,
    val remoteRevision: Long = 1L
)

interface EduSphereApiService {
    @GET("health")
    suspend fun checkHealth(
        @Header("X-Api-Key") apiKey: String = ""
    ): Response<ApiHealthResponse>

    @POST("auth/login")
    suspend fun authenticate(@Body request: AuthLoginRequest): Response<AuthLoginResponse>

    @POST("schools/{schoolId}/sync")
    suspend fun pushSchoolSnapshot(
        @Path("schoolId") schoolId: String,
        @Header("X-School-Id") tenantHeader: String,
        @Header("Authorization") bearerToken: String,
        @Header("X-Api-Key") apiKey: String = "",
        @Body payload: SchoolSyncPayload
    ): Response<SyncAckResponse>

    companion object {
        fun create(baseUrl: String): EduSphereApiService {
            val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(6, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(8, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl(normalizedUrl)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(EduSphereApiService::class.java)
        }
    }
}
