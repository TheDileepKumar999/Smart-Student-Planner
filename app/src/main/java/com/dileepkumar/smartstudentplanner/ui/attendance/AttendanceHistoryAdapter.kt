package com.dileepkumar.smartstudentplanner.ui.attendance

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.models.AttendanceWithSubject
import com.dileepkumar.smartstudentplanner.databinding.ItemAttendanceHistoryBinding

class AttendanceHistoryAdapter(
    private val onDeleteRecord: (AttendanceWithSubject) -> Unit
) : ListAdapter<AttendanceWithSubject, AttendanceHistoryAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemAttendanceHistoryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AttendanceWithSubject) {
            val record = item.record
            val subject = item.subject

            binding.tvSubjectName.text = subject.name
            binding.tvDate.text = record.date

            if (!record.remarks.isNullOrBlank()) {
                binding.tvRemarks.visibility = View.VISIBLE
                binding.tvRemarks.text = record.remarks
            } else {
                binding.tvRemarks.visibility = View.GONE
            }

            when (record.status) {
                "PRESENT" -> {
                    binding.chipStatus.text = "Present"
                    binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#D1FAE5"))
                    binding.chipStatus.setTextColor(Color.parseColor("#059669"))
                }
                "ABSENT" -> {
                    binding.chipStatus.text = "Absent"
                    binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                    binding.chipStatus.setTextColor(Color.parseColor("#DC2626"))
                }
                "LEAVE" -> {
                    binding.chipStatus.text = "Leave"
                    binding.chipStatus.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                    binding.chipStatus.setTextColor(Color.parseColor("#D97706"))
                }
            }

            binding.btnClearRecord.setOnClickListener { onDeleteRecord(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AttendanceWithSubject>() {
            override fun areItemsTheSame(
                oldItem: AttendanceWithSubject,
                newItem: AttendanceWithSubject
            ): Boolean = oldItem.record.id == newItem.record.id

            override fun areContentsTheSame(
                oldItem: AttendanceWithSubject,
                newItem: AttendanceWithSubject
            ): Boolean = oldItem == newItem
        }
    }
}
