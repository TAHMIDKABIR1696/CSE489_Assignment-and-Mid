package com.example.landmarks.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.landmarks.data.LandmarkEntity
import com.example.landmarks.databinding.FragmentLandmarksBinding

class LandmarksFragment : Fragment() {
    private var _b: FragmentLandmarksBinding? = null
    private val b get() = _b!!
    private val vm: MainViewModel by activityViewModels()

    private var all: List<LandmarkEntity> = emptyList()
    private var sortDesc = true
    private val adapter by lazy {
        LandmarkAdapter(onVisit = { vm.visit(it) }, onLongPress = { confirmDelete(it) })
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentLandmarksBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        b.recycler.layoutManager = LinearLayoutManager(requireContext())
        b.recycler.adapter = adapter

        vm.landmarks.observe(viewLifecycleOwner) { all = it; applyFilter() }
        vm.loading.observe(viewLifecycleOwner) { b.swipe.isRefreshing = it }
        b.swipe.setOnRefreshListener { vm.refresh() }

        b.etMinScore.doAfterTextChanged { applyFilter() }
        b.btnSort.setOnClickListener {
            sortDesc = !sortDesc
            b.btnSort.text = if (sortDesc) "Score: High → Low" else "Score: Low → High"
            applyFilter()
        }
    }

    private fun applyFilter() {
        val min = b.etMinScore.text.toString().toDoubleOrNull() ?: Double.NEGATIVE_INFINITY
        val filtered = all.filter { it.score >= min }
        val sorted = if (sortDesc) filtered.sortedByDescending { it.score } else filtered.sortedBy { it.score }
        adapter.submitList(sorted)
        b.tvEmpty.visibility = if (sorted.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun confirmDelete(l: LandmarkEntity) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete landmark?")
            .setMessage("\"${l.title}\" will be hidden (soft delete). You can undo right after.")
            .setPositiveButton("Delete") { _, _ -> vm.delete(l) }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onDestroyView() { _b = null; super.onDestroyView() }
}