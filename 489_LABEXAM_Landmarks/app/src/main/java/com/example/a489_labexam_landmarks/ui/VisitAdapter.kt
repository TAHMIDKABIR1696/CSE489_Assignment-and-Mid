package com.example.landmarks.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.landmarks.data.VisitEntity
import com.example.landmarks.data.VisitStatus
import com.example.landmarks.databinding.ItemVisitBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VisitAdapter : ListAdapter<VisitEntity, VisitAdapter.VH>(DIFF) {

    class VH(val b: ItemVisitBinding) : RecyclerView.ViewHolder(b.root)

    private val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemVisitBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val v = getItem(position)
        h.b.tvName.text = v.landmarkTitle
        h.b.tvTime.text = fmt.format(Date(v.createdAt))
        h.b.tvDistance.text = when (v.status) {
            VisitStatus.QUEUED -> "⏳ Waiting to be sent (offline or queued)"
            VisitStatus.PENDING -> "🔄 Server is processing…"
            VisitStatus.DONE -> "✅ Distance: %.2f m".format(v.distance ?: 0.0)
            else -> "❌ Failed: ${v.error ?: "unknown"}"
        }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<VisitEntity>() {
            override fun areItemsTheSame(a: VisitEntity, b: VisitEntity) = a.localId == b.localId
            override fun areContentsTheSame(a: VisitEntity, b: VisitEntity) = a == b
        }
    }
}