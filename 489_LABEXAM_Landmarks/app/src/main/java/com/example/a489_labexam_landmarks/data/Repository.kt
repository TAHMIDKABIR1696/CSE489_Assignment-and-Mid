package com.example.landmarks.data

import androidx.room.withTransaction
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException
import java.io.IOException

class Repository(private val db: AppDatabase, private val api: ApiService) {

    val landmarks = db.landmarkDao().observeAll()
    val visits = db.visitDao().observeAll()

    /** Download from server and replace the local cache. Deleted items disappear automatically. */
    suspend fun refreshLandmarks() {
        val list = api.getLandmarks().map {
            LandmarkEntity(
                id = it.id,
                title = it.title ?: "Untitled",
                lat = it.lat ?: 0.0,
                lon = it.lon ?: 0.0,
                image = it.image,
                score = it.score ?: 0.0,
                visitCount = it.visitCount ?: 0,
                avgDistance = it.avgDistance ?: 0.0
            )
        }
        db.withTransaction {
            db.landmarkDao().clear()
            db.landmarkDao().insertAll(list)
        }
    }

    suspend fun createLandmark(title: String, lat: Double, lon: Double, image: ByteArray?) {
        val text = "text/plain".toMediaType()
        val part = image?.let {
            MultipartBody.Part.createFormData("image", "photo.jpg", it.toRequestBody("image/jpeg".toMediaType()))
        }
        api.createLandmark(
            title.toRequestBody(text),
            lat.toString().toRequestBody(text),
            lon.toString().toRequestBody(text),
            part
        )
        refreshLandmarks()
    }

    suspend fun deleteLandmark(id: Int) {
        api.deleteLandmark(id)
        db.landmarkDao().deleteById(id)
    }

    suspend fun restoreLandmark(id: Int) {
        api.restoreLandmark(id)
        refreshLandmarks()
    }

    /** Save a visit locally first (works offline). The worker sends it later. */
    suspend fun queueVisit(l: LandmarkEntity, lat: Double, lon: Double) {
        db.visitDao().insert(
            VisitEntity(
                landmarkId = l.id, landmarkTitle = l.title,
                userLat = lat, userLon = lon,
                createdAt = System.currentTimeMillis(),
                status = VisitStatus.QUEUED
            )
        )
    }
}

fun Throwable.friendly(): String = when (this) {
    is HttpException -> when (code()) {
        403 -> "Your API key is invalid or expired (HTTP 403). Check Config.kt."
        404 -> "Not found on the server (HTTP 404)."
        else -> "Server error (HTTP ${code()})."
    }
    is IOException -> "No internet connection, or the server can't be reached."
    else -> "Something went wrong: ${message ?: javaClass.simpleName}"
}