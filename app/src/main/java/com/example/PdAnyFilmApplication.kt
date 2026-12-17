package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlin.system.exitProcess

class PdAnyFilmApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        installCrashHandler(this)
    }

    override fun onCreate() {
        super.onCreate()
        installCrashHandler(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            trimImageCaches()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimImageCaches()
    }

    private fun trimImageCaches() {
        try {
            coil.Coil.imageLoader(this).memoryCache?.clear()
        } catch (_: Throwable) {}
        try {
            com.example.util.ImageOptimizer.clearCache()
        } catch (_: Throwable) {}
    }

    companion object {
        @Volatile
        private var installed = false

        fun installCrashHandler(context: Context) {
            if (installed) return
            synchronized(this) {
                if (installed) return
                val previous = Thread.getDefaultUncaughtExceptionHandler()
                val appContext = context.applicationContext ?: context
                Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                    // Android 5.x-7.x FinalizerWatchdogDaemon can throw TimeoutException during heavy GC;
                    // log and ignore it instead of killing an otherwise responsive app.
                    if (thread.name == "FinalizerWatchdogDaemon" &&
                        throwable is java.util.concurrent.TimeoutException
                    ) {
                        Log.w("PdAnyFilmApp", "Ignoring FinalizerWatchdogDaemon timeout", throwable)
                        return@setDefaultUncaughtExceptionHandler
                    }
                    try {
                        val stackTrace = Log.getStackTraceString(throwable)
                        val crashIntent = Intent(appContext, CrashReportActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            putExtra(CrashReportActivity.EXTRA_STACK_TRACE, stackTrace)
                        }
                        appContext.startActivity(crashIntent)
                    } catch (_: Throwable) {
                        previous?.uncaughtException(thread, throwable)
                    }
                    try {
                        Thread.sleep(250)
                    } catch (_: Throwable) {}
                    android.os.Process.killProcess(android.os.Process.myPid())
                    exitProcess(10)
                }
                installed = true
            }
        }
    }
}
