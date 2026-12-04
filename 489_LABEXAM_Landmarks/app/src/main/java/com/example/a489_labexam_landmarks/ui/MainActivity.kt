package com.example.landmarks.ui

import android.Manifest
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.landmarks.R
import com.example.landmarks.data.VisitStatus
import com.example.landmarks.databinding.ActivityMainBinding
import com.example.landmarks.work.VisitSyncWorker
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private val vm: MainViewModel by viewModels()
    private val lastStatus = HashMap<Long, String>()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

        permLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )

        b.bottomNav.setOnItemSelectedListener { item ->
            val f: Fragment = when (item.itemId) {
                R.id.nav_map -> MapFragment()
                R.id.nav_list -> LandmarksFragment()
                R.id.nav_activity -> ActivityFragment()
                else -> AddFragment()
            }
            supportFragmentManager.beginTransaction().replace(R.id.container, f).commit()
            true
        }

        // Show messages from the ViewModel: success -> Snackbar, error -> dialog
        vm.message.observe(this) { event ->
            val m = event.get() ?: return@observe
            if (m.isError) {
                AlertDialog.Builder(this).setTitle("Error").setMessage(m.text)
                    .setPositiveButton("OK", null).show()
            } else {
                val undoId = m.undoId
                val bar = Snackbar.make(b.root, m.text, Snackbar.LENGTH_LONG)
                bar.anchorView = b.bottomNav
                if (undoId != null) bar.setAction("UNDO") { vm.restore(undoId) }
                bar.show()
            }
        }

        // Tell the user when a background visit finishes
        vm.visits.observe(this) { list ->
            for (v in list) {
                val old = lastStatus[v.localId]
                if (old != null && old != v.status) {
                    if (v.status == VisitStatus.DONE) {
                        val s = Snackbar.make(
                            b.root,
                            "Visit complete: ${v.landmarkTitle} — distance %.1f m".format(v.distance ?: 0.0),
                            Snackbar.LENGTH_LONG
                        )
                        s.anchorView = b.bottomNav
                        s.show()
                    } else if (v.status == VisitStatus.FAILED) {
                        AlertDialog.Builder(this).setTitle("Visit failed")
                            .setMessage("${v.landmarkTitle}: ${v.error ?: "unknown error"}")
                            .setPositiveButton("OK", null).show()
                    }
                }
                lastStatus[v.localId] = v.status
            }
        }

        if (savedInstanceState == null) {
            b.bottomNav.selectedItemId = R.id.nav_map
            vm.refresh()                       // load data from server
            VisitSyncWorker.enqueue(this)      // resume any unfinished visits after app restart
        }
    }
}