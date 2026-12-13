package com.velunara.browser.account.sync

import android.app.job.JobParameters
import android.app.job.JobService

// Runs the periodic background sync scheduled by [VelunaraFolderSync].
class VelunaraSyncJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        VelunaraFolderSync.init(applicationContext)
        VelunaraFolderSync.syncFromJob(applicationContext) { jobFinished(params, false) }
        return true // work continues on a background thread until jobFinished
    }

    override fun onStopJob(params: JobParameters): Boolean = true // retry later if the system stops us
}
