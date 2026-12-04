package com.example.landmarks.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.landmarks.Config
import com.example.landmarks.data.LandmarkEntity
import com.example.landmarks.databinding.ItemLandmarkBinding

class LandmarkAdapter(
    private val onVisit: (LandmarkEntity) -> Unit,
    private val onLongPress: (LandmarkEntity) -> Unit
) : ListAdapter<LandmarkEntity, LandmarkAdapter.VH>(DIFF) {

    class VH(val b: ItemLandmarkBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemLandmarkBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val l = getItem(position)
        h.b.tvTitle.text = l.title
        h.b.tvScore.text = "Score: %.1f  •  Visits: %d".format(l.score, l.visitCount)
        Glide.with(h.b.img).load(Config.imageUrl(l.image))
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .fallback(android.R.drawable.ic_menu_gallery)
            .centerCrop().into(h.b.img)
        h.b.btnVisit.setOnClickListener { onVisit(l) }
        h.b.root.setOnLongClickListener { onLongPress(l); true }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<LandmarkEntity>() {
            override fun areItemsTheSame(a: LandmarkEntity, b: LandmarkEntity) = a.id == b.id
            override fun areContentsTheSame(a: LandmarkEntity, b: LandmarkEntity) = a == b
        }
    }
}