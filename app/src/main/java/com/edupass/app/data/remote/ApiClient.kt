package com.edupass.app.data.remote

import com.edupass.app.BuildConfig
import com.edupass.app.data.auth.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val TIMEOUT_SECONDS = 75L

    private val wakeupInterceptor = Interceptor { chain ->
        ServerWakeupManager.onRequestStarted()
        try {
            chain.proceed(chain.request())
        } finally {
            ServerWakeupManager.onRequestFinished()
        }
    }

    @Volatile
    private var sessionManager: SessionManager? = null

    /**
     * Attaches the [SessionManager] used by the OkHttp [Authenticator] to perform
     * single-flight token refresh on HTTP 401 responses.
     */
    fun attachSessionManager(manager: SessionManager) {
        sessionManager = manager
    }

    // Keep logging at BASIC so Authorization headers and request/response bodies
    // (including access_token / refresh_token) are never written to logs.
    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }

    private val tokenRefreshAuthenticator = Authenticator { _: Route?, response: Response ->
        val path = response.request.url.encodedPath
        // Never attempt token refresh for login or refresh requests themselves.
        if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")) {
            return@Authenticator null
        }

        // Prevent infinite retry loops.
        if (responseCount(response) >= 2) {
            return@Authenticator null
        }

        val authHeader = response.request.header("Authorization") ?: return@Authenticator null
        if (!authHeader.startsWith("Bearer ", ignoreCase = true)) {
            return@Authenticator null
        }
        val failedToken = authHeader.substringAfter("Bearer ", "").trim()
        if (failedToken.isEmpty()) {
            return@Authenticator null
        }

        val manager = sessionManager ?: return@Authenticator null
        // OkHttp Authenticator executes on a background dispatcher thread.
        val newAccessToken = runBlocking {
            manager.refreshForUnauthorized(failedToken)
        } ?: return@Authenticator null

        response.request.newBuilder()
            .header("Authorization", "Bearer $newAccessToken")
            .build()
    }

    // Dedicated client WITHOUT the refresh authenticator for auth endpoints
    // (`/auth/login`, `/auth/refresh`) to prevent circular locking.
    private val authOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(wakeupInterceptor)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(wakeupInterceptor)
            .addInterceptor(loggingInterceptor)
            .authenticator(tokenRefreshAuthenticator)
            .build()
    }

    private val authRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(authOkHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApiService: ApiService by lazy {
        authRetrofit.create(ApiService::class.java)
    }

    val apiService: ApiService by lazy {
        retrofit.create(ApiService::class.java)
    }

    internal fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
