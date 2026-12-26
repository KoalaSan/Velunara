package com.velunara.browser.home.news

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Refreshes only subscribed feeds. It never sends notifications or opens an article. */
class VelunaraNewsRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val manager = VelunaraNewsManager
        if (!manager.isNewsEnabled(applicationContext)) return Result.success()
        return runCatching {
            val catalog = manager.catalog(applicationContext)
            val subscriptions = manager.subscriptions(applicationContext, catalog)
            if (subscriptions.isNotEmpty()) manager.refreshCache(applicationContext, subscriptions)
            Result.success()
        }.getOrElse { error ->
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}
