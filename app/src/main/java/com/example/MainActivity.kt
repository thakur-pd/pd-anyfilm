package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.example.data.network.LocalMovieBoxServer
import com.example.data.network.MovieBoxLocalRouter
import com.example.ui.screens.MovieBoxApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MovieViewModel
import com.example.util.AppNotificationHelper

class MainActivity : AppCompatActivity() {
    private val viewModel: MovieViewModel by viewModels()
    private var localServer: LocalMovieBoxServer? = null

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val prefs = com.example.data.preferences.PreferencesManager(this)
            if (!prefs.welcomeNotificationSent) {
                AppNotificationHelper.showWelcomeNotification(this)
                prefs.welcomeNotificationSent = true
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        PdAnyFilmApplication.installCrashHandler(applicationContext)
        super.onCreate(savedInstanceState)

        // Anti-tamper & Anti-Frida check (skip on Smart TV builds where vendor/custom ROMs cause false exits)
        if (!BuildConfig.IS_TV) {
            val hookDetected = try {
                com.example.util.SecurityGuard.isFridaOrHookDetected()
            } catch (_: Throwable) {
                false
            }
            if (hookDetected) {
                finishAffinity()
                return
            }
        }

        if (BuildConfig.IS_TV) {
            try {
                requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } catch (_: Throwable) {}
        }

        try {
            AppNotificationHelper.ensureChannels(this)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !AppNotificationHelper.hasNotificationPermission(this)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val prefs = com.example.data.preferences.PreferencesManager(this)
                if (!prefs.welcomeNotificationSent) {
                    AppNotificationHelper.showWelcomeNotification(this)
                    prefs.welcomeNotificationSent = true
                }
            }
        } catch (_: Throwable) {}

        if (!BuildConfig.IS_TV && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                com.google.android.gms.cast.framework.CastContext.getSharedInstance(this)
            } catch (_: Throwable) {}
        }

        // Initialize DNS-over-HTTPS before network/image clients
        try {
            com.example.data.network.AppDohDns.init(applicationContext)
        } catch (_: Throwable) {}
        try {
            com.example.data.network.PikaShowNetworkClient.init(applicationContext)
        } catch (_: Throwable) {}

        // Pre-warm in-process MovieBox token router without opening any local proxy socket
        try {
            MovieBoxLocalRouter.getInstance(applicationContext)
        } catch (_: Throwable) {}

        val activityManager = try {
            getSystemService(ACTIVITY_SERVICE) as? android.app.ActivityManager
        } catch (_: Throwable) {
            null
        }
        val isLowRamDevice = BuildConfig.IS_TV ||
            (activityManager?.isLowRamDevice == true) ||
            ((activityManager?.memoryClass ?: 256) <= 128)

        val imageDispatcher = okhttp3.Dispatcher().apply {
            maxRequests = if (isLowRamDevice) 6 else 128
            maxRequestsPerHost = if (isLowRamDevice) 2 else 48
        }

        val connectionPoolSize = if (isLowRamDevice) 4 else 64
        val keepAliveMinutes = if (isLowRamDevice) 1L else 15L

        // Dedicated OkHttpClient for image/poster loading (bounded concurrency on TV/low-RAM devices)
        val imageOkHttpClient = okhttp3.OkHttpClient.Builder()
            .dns(com.example.data.network.AppDohDns)
            .dispatcher(imageDispatcher)
            .connectionPool(
                com.example.data.network.AppDohDns.registerConnectionPool(
                    okhttp3.ConnectionPool(connectionPoolSize, keepAliveMinutes, java.util.concurrent.TimeUnit.MINUTES)
                )
            )
            .apply {
                if (BuildConfig.IS_TV || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                    protocols(listOf(okhttp3.Protocol.HTTP_1_1))
                }
            }
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        // Configure Coil ImageLoader with safe low-RAM / TV bounds to prevent OOM
        val imageLoader = coil.ImageLoader.Builder(applicationContext)
            .components {
                add(coil.decode.SvgDecoder.Factory())
            }
            .okHttpClient(imageOkHttpClient)
            .memoryCache {
                coil.memory.MemoryCache.Builder(applicationContext).apply {
                    if (isLowRamDevice) {
                        maxSizeBytes(8 * 1024 * 1024) // Strict 8MB cap on 512MB/1GB Smart TVs to avoid LMK SIGKILL
                        strongReferencesEnabled(false)
                        weakReferencesEnabled(false)
                    } else {
                        maxSizePercent(0.35)
                        strongReferencesEnabled(true)
                        weakReferencesEnabled(true)
                    }
                }.build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(applicationContext.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(if (isLowRamDevice) 20L * 1024 * 1024 else 250L * 1024 * 1024)
                    .build()
            }
            .respectCacheHeaders(false) // Cache posters aggressively regardless of remote headers
            .crossfade(false) // Instant 0ms transition for zero display lag
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isLowRamDevice)
            .allowRgb565(true) // Reduce memory footprint by 50%
            .bitmapConfig(
                if (isLowRamDevice) android.graphics.Bitmap.Config.RGB_565
                else android.graphics.Bitmap.Config.ARGB_8888
            )
            .build()
        coil.Coil.setImageLoader(imageLoader)

        if (!BuildConfig.IS_TV) {
            try {
                enableEdgeToEdge(
                    statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.parseColor("#0D0D11"))
                )
            } catch (_: Throwable) {}
        }
        setContent {
            MyApplicationTheme {
                MovieBoxApp(viewModel = viewModel)
            }
        }
        try {
            viewModel.handleNotificationIntent(intent)
        } catch (_: Throwable) {}
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleNotificationIntent(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!com.example.cast.CastForegroundService.isCasting) {
            LocalMovieBoxServer.getInstance(applicationContext, 3000).stop()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && viewModel.playInfo != null) {
            val pipBuilder = android.app.PictureInPictureParams.Builder()
            val aspectRatio = android.util.Rational(16, 9)
            pipBuilder.setAspectRatio(aspectRatio)
            enterPictureInPictureMode(pipBuilder.build())
        }
    }
}
