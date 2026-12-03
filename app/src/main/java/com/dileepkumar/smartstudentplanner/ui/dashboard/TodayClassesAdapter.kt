package com.dileepkumar.smartstudentplanner.ui.dashboard

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.data.models.TimetableSlotWithSubject
import com.dileepkumar.smartstudentplanner.databinding.ItemTodayClassBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils

class TodayClassesAdapter(
    private val onItemClick: (TimetableSlotWithSubject) -> Unit
) : ListAdapter<TimetableSlotWithSubject, TodayClassesAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemTodayClassBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TimetableSlotWithSubject) {
            val subject = item.subject
            val slot = item.slot

            binding.tvSubjectName.text = subject.name

            val startTime12 = DateTimeUtils.formatTime12Hour(slot.startTime)
            val endTime12 = DateTimeUtils.formatTime12Hour(slot.endTime)
            binding.tvClassTime.text = "$startTime12 - $endTime12"

            val teacherRoom = buildString {
                slot.roomNumber?.let { append("Room: $it") }
                slot.teacherName?.let {
                    if (isNotEmpty()) append(" • ")
                    append(it)
                }
            }
            binding.tvTeacherAndRoom.text = teacherRoom.ifEmpty { "No room assigned" }

            // Color bar
            val color = ColorUtils.parseColor(subject.colorHex)
            binding.vSubjectColor.setBackgroundColor(color)

            // Status chip
            if (DateTimeUtils.isTimeInPast(slot.endTime)) {
                binding.chipStatus.text = "Completed"
                binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
                binding.chipStatus.setTextColor(Color.parseColor("#64748B"))
            } else if (DateTimeUtils.isTimeInPast(slot.startTime)) {
                binding.chipStatus.text = "Now"
                binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#D1FAE5"))
                binding.chipStatus.setTextColor(Color.parseColor("#059669"))
            } else {
                binding.chipStatus.text = "Upcoming"
                binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
                binding.chipStatus.setTextColor(Color.parseColor("#4F46E5"))
            }

            binding.root.setOnClickListener { onItemClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTodayClassBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<TimetableSlotWithSubject>() {
            override fun areItemsTheSame(
                oldItem: TimetableSlotWithSubject,
                newItem: TimetableSlotWithSubject
            ): Boolean = oldItem.slot.id == newItem.slot.id

            override fun areContentsTheSame(
                oldItem: TimetableSlotWithSubject,
                newItem: TimetableSlotWithSubject
            ): Boolean = oldItem == newItem
        }
    }
}
