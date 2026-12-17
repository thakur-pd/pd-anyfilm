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

        val imageDispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 128
            maxRequestsPerHost = 48
        }

        // Dedicated high-speed OkHttpClient for image/poster loading with parallel connection pool
        val imageOkHttpClient = okhttp3.OkHttpClient.Builder()
            .dns(com.example.data.network.AppDohDns)
            .dispatcher(imageDispatcher)
            .connectionPool(com.example.data.network.AppDohDns.registerConnectionPool(okhttp3.ConnectionPool(64, 15, java.util.concurrent.TimeUnit.MINUTES)))
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()

        // Configure high-performance Coil ImageLoader with instant Memory & Disk cache and SVG support
        val imageLoader = coil.ImageLoader.Builder(applicationContext)
            .components {
                add(coil.decode.SvgDecoder.Factory())
            }
            .okHttpClient(imageOkHttpClient)
            .memoryCache {
                coil.memory.MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.35) // 35% app memory dedicated to instant poster display
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(applicationContext.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(250L * 1024 * 1024) // 250MB persistent fast disk cache
                    .build()
            }
            .respectCacheHeaders(false) // Cache posters aggressively regardless of remote headers
            .crossfade(false) // Instant 0ms transition for zero display lag
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) // Direct GPU bitmaps only on API 26+
            .allowRgb565(true) // Reduce memory footprint by 50% for 2x faster bitmap decode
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
