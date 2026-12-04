package com.example.landmarks.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

// ---------- Room tables ----------
@Entity(tableName = "landmarks")
data class LandmarkEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val lat: Double,
    val lon: Double,
    val image: String?,
    val score: Double,
    val visitCount: Int,
    val avgDistance: Double
)

object VisitStatus {
    const val QUEUED = "QUEUED"     // saved on phone, not sent yet (offline queue)
    const val PENDING = "PENDING"   // sent, server is still processing (has job_id)
    const val DONE = "DONE"
    const val FAILED = "FAILED"
}

// One table = offline queue + job tracker + Activity history
@Entity(tableName = "visits")
data class VisitEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val landmarkId: Int,
    val landmarkTitle: String,
    val userLat: Double,
    val userLon: Double,
    val createdAt: Long,
    val status: String,
    val jobId: Int? = null,
    val distance: Double? = null,
    val error: String? = null
)

// ---------- API JSON ----------
data class LandmarkDto(
    val id: Int,
    val title: String?,
    val lat: Double?,
    val lon: Double?,
    val image: String?,
    val score: Double?,
    @SerializedName("visit_count") val visitCount: Int?,
    @SerializedName("avg_distance") val avgDistance: Double?
)

data class VisitRequest(
    @SerializedName("landmark_id") val landmarkId: Int,
    @SerializedName("user_lat") val userLat: Double,
    @SerializedName("user_lon") val userLon: Double
)

data class JobResponse(
    @SerializedName("job_id") val jobId: Int?,
    val status: String?,
    val distance: Double?,
    val error: String?
)

data class CreateResponse(val id: String?)   // spec says id is a string like "11"
data class StatusResponse(val status: String?)