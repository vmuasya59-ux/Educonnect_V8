package com.educonnect.v8.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.*
import com.educonnect.v8.BuildConfig
import com.educonnect.v8.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class SyncManager(private val context: Context) {
    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    fun scheduleSyncWorker() {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val work = PeriodicWorkRequestBuilder<PendingSyncWorker>(15, TimeUnit.MINUTES).setConstraints(constraints).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("educonnect-pending-sync", ExistingPeriodicWorkPolicy.KEEP, work)
        WorkManager.getInstance(context).enqueueUniqueWork("educonnect-initial-sync", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<PendingSyncWorker>().setConstraints(constraints).build())
    }
}

class PendingSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val endpoint = BuildConfig.CLOUD_SYNC_URL.trim()
        if (endpoint.isBlank()) return@withContext Result.success()
        if (!endpoint.startsWith("https://", ignoreCase = true)) return@withContext Result.failure()
        val db = AppDatabase.getInstance(applicationContext)
        try {
            val notes = db.notes().pendingSync()
            val resources = db.edu().pendingResources()
            val assignments = db.edu().pendingAssignments()
            val submissions = db.edu().pendingSubmissions()
            val meetings = db.edu().pendingMeetings()
            if (notes.isEmpty() && resources.isEmpty() && assignments.isEmpty() && submissions.isEmpty() && meetings.isEmpty()) return@withContext Result.success()
            val payload = JSONObject()
                .put("schemaVersion", 1)
                .put("deviceBatch", System.currentTimeMillis().toString())
                .put("notes", JSONArray().apply { notes.forEach { put(JSONObject().put("localId", it.id).put("title", it.title).put("body", it.body).put("createdAt", it.createdAt)) } })
                .put("resources", JSONArray().apply { resources.forEach { put(JSONObject().put("localId", it.id).put("title", it.title).put("subject", it.subject).put("grade", it.grade).put("kind", it.kind).put("description", it.description)) } })
                .put("assignments", JSONArray().apply { assignments.forEach { put(JSONObject().put("localId", it.id).put("title", it.title).put("subject", it.subject).put("grade", it.grade).put("instructions", it.instructions).put("dueAt", it.dueAt).put("teacher", it.teacher)) } })
                .put("submissions", JSONArray().apply { submissions.forEach { put(JSONObject().put("localId", it.id).put("assignmentId", it.assignmentId).put("learner", it.learner).put("answer", it.answer).put("score", it.score).put("feedback", it.feedback)) } })
                .put("meetings", JSONArray().apply { meetings.forEach { put(JSONObject().put("localId", it.id).put("title", it.title).put("roomCode", it.roomCode).put("host", it.host).put("startsAt", it.startsAt).put("video", it.video)) } })
            val request = Request.Builder().url(endpoint)
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Accept", "application/json")
                .build()
            OkHttpClient().newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext if (response.code >= 500 || response.code == 429) Result.retry() else Result.failure()
                val ack = response.body?.string()?.let { JSONObject(it) } ?: JSONObject()
                if (!ack.optBoolean("accepted", false)) return@withContext Result.retry()
            }
            if (notes.isNotEmpty()) db.notes().markSynced(notes.map { it.id })
            if (resources.isNotEmpty()) db.edu().markResourcesSynced(resources.map { it.id })
            if (assignments.isNotEmpty()) db.edu().markAssignmentsSynced(assignments.map { it.id })
            if (submissions.isNotEmpty()) db.edu().markSubmissionsSynced(submissions.map { it.id })
            if (meetings.isNotEmpty()) db.edu().markMeetingsSynced(meetings.map { it.id })
            Result.success()
        } catch (_: Exception) { Result.retry() }
    }
}
