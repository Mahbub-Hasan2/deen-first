// SPDX-License-Identifier: GPL-3.0-or-later
package app.deenfirst.data

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import app.deenfirst.DeenFirstApp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Android starts this about once a day, when the phone has internet, also while the app is closed. */
class UpdateJob : JobService() {
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as DeenFirstApp
        work = app.scope.launch {
            runCatching { app.refreshUpdates() }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }

    companion object {
        private const val ID = 1

        fun sync(context: Context, on: Boolean) {
            val jobs = context.getSystemService(JobScheduler::class.java) ?: return
            if (!on) return jobs.cancel(ID)
            // Scheduling again would start the day anew each time the app opens.
            if (jobs.getPendingJob(ID) != null) return
            jobs.schedule(
                JobInfo.Builder(ID, ComponentName(context, UpdateJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(24 * 60 * 60_000L).setPersisted(true).build(),
            )
        }
    }
}
