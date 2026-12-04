
package com.example.landmarks.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.landmarks.data.LandmarkEntity
import com.example.landmarks.databinding.FragmentMapBinding
import com.example.landmarks.util.ScoreColor
import org.osmdroid.tileprovider.tilesource.TileSourcePolicy
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker

class MapFragment : Fragment() {

    private var _b: FragmentMapBinding? = null
    private val b get() = _b!!

    private val vm: MainViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _b = FragmentMapBinding.inflate(
            inflater,
            container,
            false
        )

        return b.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        // Configure OpenStreetMap tile source
        val tileSource = XYTileSource(
            "CSE489Landmarks",
            0,
            19,
            256,
            ".png",
            arrayOf("https://tile.openstreetmap.org/"),
            "© OpenStreetMap contributors",
            TileSourcePolicy(
                2,
                TileSourcePolicy.FLAG_NO_BULK or
                        TileSourcePolicy.FLAG_NO_PREVENTIVE or
                        TileSourcePolicy.FLAG_USER_AGENT_MEANINGFUL
            )
        )

        // Initialize map
        b.map.apply {
            setTileSource(tileSource)
            setMultiTouchControls(true)
            setUseDataConnection(true)

            controller.setZoom(7.0)

            controller.setCenter(
                GeoPoint(23.685, 90.3563)
            )
        }

        // Observe landmarks from Room
        vm.landmarks.observe(viewLifecycleOwner) { list ->
            drawMarkers(list)
        }
    }

    private fun drawMarkers(list: List<LandmarkEntity>) {

        val map = _b?.map ?: return

        map.overlays.clear()

        // OpenStreetMap attribution
        map.overlays.add(
            CopyrightOverlay(requireContext())
        )

        val minScore = list.minOfOrNull {
            it.score
        } ?: 0.0

        val maxScore = list.maxOfOrNull {
            it.score
        } ?: 0.0

        // Add landmark markers
        for (landmark in list) {

            val marker = Marker(map)

            marker.position = GeoPoint(
                landmark.lat,
                landmark.lon
            )

            marker.title = landmark.title

            marker.icon = ScoreColor.markerIcon(
                requireContext(),
                landmark.score,
                minScore,
                maxScore
            )

            marker.setAnchor(
                Marker.ANCHOR_CENTER,
                Marker.ANCHOR_CENTER
            )

            marker.setOnMarkerClickListener { _, _ ->
                showDetails(landmark)
                true
            }

            map.overlays.add(marker)
        }

        map.invalidate()
    }

    private fun showDetails(landmark: LandmarkEntity) {

        val details = """
            Score: %.1f
            Visits: %d
            Average distance: %.1f m
            Location: %.5f, %.5f
        """.trimIndent().format(
            landmark.score,
            landmark.visitCount,
            landmark.avgDistance,
            landmark.lat,
            landmark.lon
        )

        AlertDialog.Builder(requireContext())
            .setTitle(landmark.title)
            .setMessage(details)
            .setPositiveButton("Visit") { _, _ ->
                vm.visit(landmark)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        _b?.map?.onResume()
    }

    override fun onPause() {
        _b?.map?.onPause()
        super.onPause()
    }

    override fun onDestroyView() {
        _b?.map?.onDetach()
        _b = null
        super.onDestroyView()
    }
}
