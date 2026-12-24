// SPDX-License-Identifier: AGPL-3.0-or-later

package org.ankiquest.microreview

import android.content.Context
import android.os.Build
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/**
 * Gives the pending answers to AnkiDroid ([CardReview.recordAnswers]) outside the broadcast of the tap, whose time limit
 * (10 s) AnkiDroid's queries can exceed. Tried again, less and less often, until no answer is left; also after the app
 * died.
 */
class AnswerWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val done = CardReview.recordAnswers(applicationContext)
        CardReview.replaceCardOfAnotherApp(applicationContext)
        return if (done) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "RECORD_ANSWERS"

        /**
         * Runs the worker now, instead of at its next try. Replacing one that is running is safe: [CardReview.recordAnswers]
         * runs one at a time. Returns once the work is stored: the app may die right after.
         */
        fun runNow(context: Context) {
            val request = OneTimeWorkRequest.Builder(AnswerWorker::class.java)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, WorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
            // Before Android 12, expedited work needs a foreground service with its own notification.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                request.setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            }
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request.build()).result.get()
        }
    }
}
