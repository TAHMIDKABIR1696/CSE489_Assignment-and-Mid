package com.example.landmarks.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.landmarks.LandmarksApp
import com.example.landmarks.data.LandmarkEntity
import com.example.landmarks.data.friendly
import com.example.landmarks.util.LocationHelper
import com.example.landmarks.work.VisitSyncWorker
import kotlinx.coroutines.launch
import java.io.IOException

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as LandmarksApp).repo

    val landmarks = repo.landmarks
    val visits = repo.visits
    val loading = MutableLiveData(false)
    val message = MutableLiveData<Event<UiMsg>>()

    fun ok(text: String, undoId: Int? = null) { message.postValue(Event(UiMsg(text, false, undoId))) }
    fun err(text: String) { message.postValue(Event(UiMsg(text, true))) }

    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            try {
                repo.refreshLandmarks()
            } catch (e: IOException) {
                ok("Offline: showing saved data")          // not an error, we have a cache
            } catch (e: Exception) {
                err(e.friendly())
            }
            loading.value = false
        }
    }

    fun visit(l: LandmarkEntity) {
        LocationHelper.getCurrent(getApplication()) { loc ->
            if (loc == null) {
                err("Could not get your GPS location. Turn on location, allow the permission, and try again.")
                return@getCurrent
            }
            viewModelScope.launch {
                repo.queueVisit(l, loc.latitude, loc.longitude)
                VisitSyncWorker.enqueue(getApplication())
                ok("Visit to \"${l.title}\" saved. Sending to server…")
            }
        }
    }

    fun delete(l: LandmarkEntity) {
        viewModelScope.launch {
            try {
                repo.deleteLandmark(l.id)
                ok("Deleted \"${l.title}\"", undoId = l.id)
            } catch (e: Exception) { err(e.friendly()) }
        }
    }

    fun restore(id: Int) {
        viewModelScope.launch {
            try { repo.restoreLandmark(id); ok("Landmark restored") }
            catch (e: Exception) { err(e.friendly()) }
        }
    }

    fun addLandmark(title: String, lat: Double, lon: Double, image: ByteArray?, onSuccess: () -> Unit) {
        viewModelScope.launch {
            loading.value = true
            try {
                repo.createLandmark(title, lat, lon, image)
                ok("Landmark \"$title\" created")
                onSuccess()
            } catch (e: Exception) { err(e.friendly()) }
            loading.value = false
        }
    }
}