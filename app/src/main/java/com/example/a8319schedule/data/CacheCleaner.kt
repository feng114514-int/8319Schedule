package com.example.a8319schedule.data

import android.content.Context
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import java.io.File
import java.time.LocalDate

object CacheCleaner {
    private const val PREFS = "cache_cleaner_prefs"
    private const val KEY_LAST_CLEAN_DAY = "last_clean_day"

    fun runDailyCleanupIfNeeded(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = LocalDate.now().toString()
        if (prefs.getString(KEY_LAST_CLEAN_DAY, null) == today) return

        clear(app)
        prefs.edit().putString(KEY_LAST_CLEAN_DAY, today).apply()
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clear(context: Context): Long {
        val app = context.applicationContext

        runCatching {
            app.imageLoader.memoryCache?.clear()
            app.imageLoader.diskCache?.clear()
        }

        var freed = deleteContents(app.cacheDir)
        app.externalCacheDir?.let { freed += deleteContents(it) }
        return freed
    }

    private fun deleteContents(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var freed = 0L
        dir.listFiles()?.forEach { child ->
            freed += sizeOf(child)
            runCatching { child.deleteRecursively() }
        }
        return freed
    }

    private fun sizeOf(file: File): Long {
        if (!file.exists()) return 0L
        return if (file.isDirectory) {
            file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } else {
            file.length()
        }
    }
}
