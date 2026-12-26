package com.velunara.browser.compose.downloads

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class VelunaraDownloadCancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        val downloadId = intent.getLongExtra(EXTRA_DOWNLOAD_ID, -1L)
        if (downloadId == -1L) return

        when (intent.action) {
            ACTION_CANCEL_DOWNLOAD -> {
                try {
                    VelunaraFetchDownloadBridge.cancel(context, downloadId)
                    VelunaraLiveAlertManager.stopTracking(context, downloadId)
                    Log.d("VelunaraLiveAlert", "Download $downloadId cancelled by user action")
                } catch (e: Exception) {
                    Log.e("VelunaraLiveAlert", "Error cancelling download $downloadId", e)
                }
            }
            ACTION_PAUSE_DOWNLOAD -> {
                VelunaraLiveAlertManager.pauseDownload(context, downloadId)
                Log.d("VelunaraLiveAlert", "Download $downloadId paused by user action")
            }
            ACTION_RESUME_DOWNLOAD -> {
                VelunaraLiveAlertManager.resumeDownload(context, downloadId)
                Log.d("VelunaraLiveAlert", "Download $downloadId resumed by user action")
            }
            ACTION_RETRY_DOWNLOAD -> {
                VelunaraLiveAlertManager.retryDownload(context, downloadId)
                Log.d("VelunaraLiveAlert", "Download $downloadId retry initiated by user action")
            }
        }
    }

    companion object {
        const val ACTION_CANCEL_DOWNLOAD = "com.velunara.browser.action.CANCEL_DOWNLOAD"
        const val ACTION_PAUSE_DOWNLOAD = "com.velunara.browser.action.PAUSE_DOWNLOAD"
        const val ACTION_RESUME_DOWNLOAD = "com.velunara.browser.action.RESUME_DOWNLOAD"
        const val ACTION_RETRY_DOWNLOAD = "com.velunara.browser.action.RETRY_DOWNLOAD"
        const val EXTRA_DOWNLOAD_ID = "extra_download_id"
    }
}
