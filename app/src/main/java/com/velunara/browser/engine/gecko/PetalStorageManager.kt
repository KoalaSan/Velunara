package com.velunara.browser.engine.gecko

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import org.mozilla.geckoview.StorageController
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * VelunaraStorageManager
 * Official Firefox-style unified storage controller and maintenance engine.
 *
 * Responsibilities:
 * 1. Tiered cache eviction through GeckoView [StorageController.clearData]:
 *    - ALL_CACHES: Clears HTTP web and memory cache
 *    - IMAGE_CACHE: Frees decoded bitmap caches
 *    - DOM_STORAGES: IndexedDB and LocalStorage eviction
 *    - COOKIES: Granular cookie jar purging
 * 2. Ephemeral file purging: sweeps download staging chunks, media temp files,
 *    and file upload buffers.
 * 3. Database health & compaction: executes non-blocking `VACUUM` and `WAL_CHECKPOINT`
 *    on SQLite databases to reclaim disk space and constrain memory cache pages.
 */
object VelunaraStorageManager {
    private const val TAG = "VelunaraStorageManager"

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sweepRunning = AtomicBoolean(false)
    private val databaseRunning = AtomicBoolean(false)

    // Purges temporary upload chunks and ephemeral cache files.
    @JvmStatic
    fun cleanEphemeralStorage(context: Context) {
        if (!sweepRunning.compareAndSet(false, true)) return
        val app = context.applicationContext
        bgScope.launch {
            try {
                val prefs = app.getSharedPreferences("velunara_maintenance", Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                if (!VelunaraMaintenancePolicy.isDue(prefs.getLong("last_cache_sweep", 0L), now,
                        VelunaraMaintenancePolicy.SWEEP_INTERVAL_MS)) return@launch
                val cacheDir = app.cacheDir
                cleanDirectory(cacheDir, maxAgeMillis = 24 * 60 * 60 * 1000L) // > 24 hours old

                val externalCache = app.externalCacheDir
                if (externalCache != null && externalCache.exists()) {
                    cleanDirectory(externalCache, maxAgeMillis = 24 * 60 * 60 * 1000L)
                }
                prefs.edit().putLong("last_cache_sweep", now).apply()
                Log.d(TAG, "Completed ephemeral storage sweep")
            } catch (t: Throwable) {
                Log.w(TAG, "Error cleaning ephemeral storage: ${t.message}")
            } finally {
                sweepRunning.set(false)
            }
        }
    }

    private val excludedCacheDirs = setOf(
        "gecko", "profile", "thumbnails", "image_cache",
        "image_manager_disk_cache", "coil_cache", "logs_export", "databases"
    )

    private fun cleanDirectory(dir: File, maxAgeMillis: Long) {
        val now = System.currentTimeMillis()
        val files = dir.listFiles() ?: return
        for (f in files) {
            if (f.isDirectory) {
                if (f.name.lowercase() !in excludedCacheDirs) {
                    cleanDirectory(f, maxAgeMillis)
                }
            } else {
                val age = now - f.lastModified()
                val isEphemeralName = f.name.startsWith("upload_") || f.name.startsWith("tmp_") || f.name.endsWith(".tmp")
                if ((isEphemeralName && age > 60 * 60 * 1000L) || age > maxAgeMillis) {
                    try { f.delete() } catch (_: Throwable) {}
                }
            }
        }
    }

    // Performs SQLite database compaction (`VACUUM` and WAL checkpoint) in the background.
    @JvmStatic
    fun optimizeDatabases(context: Context) {
        if (!databaseRunning.compareAndSet(false, true)) return
        val app = context.applicationContext
        bgScope.launch {
            try {
                val prefs = app.getSharedPreferences("velunara_maintenance", Context.MODE_PRIVATE)
                val now = System.currentTimeMillis()
                if (!VelunaraMaintenancePolicy.isDue(prefs.getLong("last_database_maintenance", 0L), now,
                        VelunaraMaintenancePolicy.DATABASE_INTERVAL_MS)) return@launch
                val action = com.velunara.browser.database.HistoryBookmarkRepository(app)
                try {
                    action.open(true)
                    action.optimizeDatabase()
                } finally {
                    action.close()
                }
                prefs.edit().putLong("last_database_maintenance", now).apply()
                Log.d(TAG, "Successfully compacted Velunara SQLite databases")
            } catch (t: Throwable) {
                Log.w(TAG, "Database optimization skipped or failed: ${t.message}")
            } finally {
                databaseRunning.set(false)
            }
        }
    }

    // Clear fine-grained Gecko storage flags.
    @JvmStatic
    fun clearGeckoStorage(context: Context, flags: Long) {
        try {
            VelunaraGeckoRuntime.clearData(context, flags)
            Log.i(TAG, "Cleared Gecko storage with flags: $flags")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed clearing Gecko storage flags: ${t.message}")
        }
    }
}
