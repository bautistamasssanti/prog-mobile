package com.example.motorsportstats.storage

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

private const val WEEKLY_UPDATE = "circuits"
private const val MAX_RETRIES = 3

/** Brings the newest circuits once a week, also with the app closed. */
class TracksWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun tracks(): Tracks
    }

    override suspend fun doWork(): Result = try {
        EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).tracks().update()
        Result.success()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Tracks", "Not updated", e)
        if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure() // it comes back next week
    }

    companion object {
        fun schedule(context: Context) {
            val update = PeriodicWorkRequestBuilder<TracksWorker>(7, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WEEKLY_UPDATE, ExistingPeriodicWorkPolicy.KEEP, update)
        }
    }
}
