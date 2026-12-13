/*
 * MIT License
 * Copyright (c) 2026 Velunara Browser
 */

package com.velunara.browser.unit

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.velunara.browser.logger.VelunaraAppLogger

/**
 * VelunaraExitWorkWorker
 * Background worker to guarantee execution of heavy exit cleanup and backup
 * tasks even if the activity or application process terminates unexpectedly.
 */
class VelunaraExitWorkWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        return try {
            val sp = PreferenceManager.getDefaultSharedPreferences(applicationContext)
            val isPending = sp.getBoolean(VelunaraBrowserUtils.PREF_PENDING_EXIT_CLEANUP, false)
            if (!isPending || VelunaraBrowserUtils.isLiveSessionActive()) {
                // Exit cleanup already completed by the primary executor or a new live session is active
                return Result.success()
            }
            try {
                val clearQuit = sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)
                if (clearQuit) {
                    VelunaraBrowserUtils.performClearOnExitInternal(applicationContext)
                }
                if (sp.getBoolean("sp_backup_quit", false)) {
                    VelunaraBackupManager.backupData(applicationContext, 0)
                }
            } finally {
                sp.edit().putBoolean(VelunaraBrowserUtils.PREF_PENDING_EXIT_CLEANUP, false).commit()
            }
            Result.success()
        } catch (t: Throwable) {
            VelunaraAppLogger.w(TAG, "Error in VelunaraExitWorkWorker", t)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "VelunaraExitWorkWorker"
        const val WORK_NAME = "velunara_exit_work"
    }
}
