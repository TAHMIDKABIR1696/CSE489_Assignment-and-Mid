
package com.example.landmarks

import android.app.Application
import com.example.landmarks.data.ApiClient
import com.example.landmarks.data.AppDatabase
import com.example.landmarks.data.Repository
import org.osmdroid.config.Configuration
import java.io.File

class LandmarksApp : Application() {

    val db by lazy {
        AppDatabase.create(this)
    }

    val repo by lazy {
        Repository(db, ApiClient.service)
    }

    override fun onCreate() {
        super.onCreate()

        val preferences = getSharedPreferences(
            "osmdroid",
            MODE_PRIVATE
        )

        val osm = Configuration.getInstance()

        // Load saved configuration first
        osm.load(this, preferences)

        // Create persistent map cache
        val basePath = File(filesDir, "osmdroid")
        val tileCache = File(basePath, "tiles")

        basePath.mkdirs()
        tileCache.mkdirs()

        osm.osmdroidBasePath = basePath
        osm.osmdroidTileCache = tileCache

        // Custom application User-Agent
        osm.userAgentValue =
            "CSE489-Landmarks/1.0 (com.example.landmarks)"

        // Save configuration
        osm.save(this, preferences)
    }
}
