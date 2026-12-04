package com.example.landmarks.work

import android.content.Context
import androidx.work.*
import com.example.landmarks.LandmarksApp
import com.example.landmarks.data.ApiClient
import com.example.landmarks.data.VisitRequest
import com.example.landmarks.data.VisitStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeUnit

class VisitSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as LandmarksApp
        val api = ApiClient.service
        val dao = app.db.visitDao()
        var needRetry = false
        var anyDone = false

        // STEP 1: send every queued visit -> get a job_id
        for (v in dao.getByStatus(VisitStatus.QUEUED)) {
            try {
                val res = api.visitLandmark(VisitRequest(v.landmarkId, v.userLat, v.userLon))
                val jobId = res.jobId
                if (jobId == null) {
                    dao.update(v.copy(status = VisitStatus.FAILED, error = "Server gave no job_id"))
                } else {
                    dao.update(v.copy(status = VisitStatus.PENDING, jobId = jobId))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() >= 500) needRetry = true
                else dao.update(v.copy(status = VisitStatus.FAILED, error = "Server rejected visit (HTTP ${e.code()})"))
            } catch (e: IOException) {
                needRetry = true
            } catch (e: Exception) {
                needRetry = true
            }
        }

        // STEP 2: poll job status (every 3 s, up to 10 times in this run)
        var rounds = 0
        while (rounds < 10 && !needRetry) {
            val pending = dao.getByStatus(VisitStatus.PENDING)
            if (pending.isEmpty()) break
            for (v in pending) {
                try {
                    val r = api.getJobStatus(v.jobId!!)
                    when (r.status) {
                        "done" -> {
                            dao.update(v.copy(status = VisitStatus.DONE, distance = r.distance))
                            anyDone = true
                        }
                        "failed" -> dao.update(v.copy(status = VisitStatus.FAILED, error = r.error ?: "Job failed"))
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpException) {
                    if (e.code() == 404) dao.update(v.copy(status = VisitStatus.FAILED, error = "Job not found"))
                    else needRetry = true
                } catch (e: Exception) {
                    needRetry = true
                }
            }
            if (dao.getByStatus(VisitStatus.PENDING).isEmpty()) break
            rounds++
            delay(3000)
        }

        // STEP 3: scores change after visits, so refresh the cache
        if (anyDone) runCatching { app.repo.refreshLandmarks() }

        val unfinished = dao.getByStatus(VisitStatus.QUEUED).isNotEmpty() ||
                dao.getByStatus(VisitStatus.PENDING).isNotEmpty()
        return if (needRetry || unfinished) Result.retry() else Result.success()
    }

    companion object {
        fun enqueue(ctx: Context) {
            val request = OneTimeWorkRequestBuilder<VisitSyncWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()
            // KEEP: if one is already waiting/retrying, it will also handle new rows
            WorkManager.getInstance(ctx)
                .enqueueUniqueWork("visit_sync", ExistingWorkPolicy.KEEP, request)
        }
    }
}