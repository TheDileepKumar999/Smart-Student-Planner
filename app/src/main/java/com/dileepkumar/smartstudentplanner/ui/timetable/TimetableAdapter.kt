package com.dileepkumar.smartstudentplanner.ui.timetable

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.models.TimetableSlotWithSubject
import com.dileepkumar.smartstudentplanner.databinding.ItemTimetableSlotBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils

class TimetableAdapter(
    private val onEditClick: (TimetableSlotWithSubject) -> Unit,
    private val onDeleteClick: (TimetableSlotWithSubject) -> Unit
) : ListAdapter<TimetableSlotWithSubject, TimetableAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemTimetableSlotBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TimetableSlotWithSubject) {
            val subject = item.subject
            val slot = item.slot

            binding.tvSubjectName.text = subject.name

            val start12 = DateTimeUtils.formatTime12Hour(slot.startTime)
            val end12 = DateTimeUtils.formatTime12Hour(slot.endTime)
            binding.tvTime.text = "$start12 - $end12"

            if (!slot.roomNumber.isNullOrBlank()) {
                binding.tvRoom.visibility = View.VISIBLE
                binding.tvRoom.text = "Room: ${slot.roomNumber}"
            } else {
                binding.tvRoom.visibility = View.GONE
            }

            if (!slot.teacherName.isNullOrBlank()) {
                binding.tvTeacher.visibility = View.VISIBLE
                binding.tvTeacher.text = "Teacher: ${slot.teacherName}"
            } else {
                binding.tvTeacher.visibility = View.GONE
            }

            if (!slot.notes.isNullOrBlank()) {
                binding.tvNotes.visibility = View.VISIBLE
                binding.tvNotes.text = slot.notes
            } else {
                binding.tvNotes.visibility = View.GONE
            }

            binding.vSubjectColor.setBackgroundColor(ColorUtils.parseColor(subject.colorHex))

            binding.root.setOnClickListener { onEditClick(item) }
            binding.btnEditSlot.setOnClickListener { onEditClick(item) }
            binding.btnDeleteSlot.setOnClickListener { onDeleteClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTimetableSlotBinding.inflate(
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
