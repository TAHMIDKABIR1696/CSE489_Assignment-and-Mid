package com.example.landmarks.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.bumptech.glide.Glide
import com.example.landmarks.databinding.FragmentAddBinding
import com.example.landmarks.util.ImageUtil
import com.example.landmarks.util.LocationHelper

class AddFragment : Fragment() {
    private var _b: FragmentAddBinding? = null
    private val b get() = _b!!
    private val vm: MainViewModel by activityViewModels()
    private var imageBytes: ByteArray? = null

    private val picker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && _b != null) {
            imageBytes = ImageUtil.compress(requireContext(), uri)
            Glide.with(this).load(uri).centerCrop().into(b.imgPreview)
        }
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentAddBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.btnGps.setOnClickListener { fetchGps() }
        b.btnPick.setOnClickListener {
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        b.btnSubmit.setOnClickListener { submit() }
        vm.loading.observe(viewLifecycleOwner) { b.progress.visibility = if (it) View.VISIBLE else View.GONE }
        fetchGps()   // auto-fill location when the screen opens
    }

    private fun fetchGps() {
        LocationHelper.getCurrent(requireContext()) { loc ->
            val binding = _b ?: return@getCurrent
            if (loc != null) {
                binding.etLat.setText(loc.latitude.toString())
                binding.etLon.setText(loc.longitude.toString())
            } else {
                vm.err("Could not get GPS location. You can type latitude/longitude manually.")
            }
        }
    }

    private fun submit() {
        val title = b.etTitle.text.toString().trim()
        val lat = b.etLat.text.toString().toDoubleOrNull()
        val lon = b.etLon.text.toString().toDoubleOrNull()
        if (title.isEmpty()) { vm.err("Please enter a title."); return }
        if (lat == null || lat !in -90.0..90.0 || lon == null || lon !in -180.0..180.0) {
            vm.err("Latitude must be -90..90 and longitude -180..180."); return
        }
        vm.addLandmark(title, lat, lon, imageBytes) {
            _b?.let {
                it.etTitle.text?.clear()
                it.imgPreview.setImageDrawable(null)
            }
            imageBytes = null
        }
    }

    override fun onDestroyView() { _b = null; super.onDestroyView() }
}