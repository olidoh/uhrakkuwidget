package de.mod.uhrakkuwidget

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/**
 * Laeuft, sobald das Geraet ans Ladegeraet kommt, und zeichnet das Widget sofort mit Ladesymbol neu.
 * Noetig, weil ACTION_POWER_CONNECTED seit Android 8 nicht mehr im Manifest empfangen werden kann.
 */
class LadenJob : JobService() {

    override fun onStartJob(params: JobParameters): Boolean {
        UhrAkkuWidget.alleAktualisieren(this)
        return false
    }

    override fun onStopJob(params: JobParameters): Boolean = false

    companion object {
        private const val JOB_ID = 1

        fun planen(context: Context) {
            val planer = context.getSystemService(JobScheduler::class.java) ?: return
            if (planer.getPendingJob(JOB_ID) != null) return
            planer.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, LadenJob::class.java))
                    .setRequiresCharging(true)
                    .build(),
            )
        }

        fun abbrechen(context: Context) {
            context.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
        }
    }
}
