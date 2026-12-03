package com.dileepkumar.smartstudentplanner.ui.attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.models.SubjectAttendanceStats
import com.dileepkumar.smartstudentplanner.databinding.ItemAttendanceSubjectBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import java.util.Locale

class SubjectAttendanceAdapter(
    private val onQuickPresent: (SubjectAttendanceStats) -> Unit,
    private val onQuickAbsent: (SubjectAttendanceStats) -> Unit,
    private val onQuickLeave: (SubjectAttendanceStats) -> Unit
) : ListAdapter<SubjectAttendanceStats, SubjectAttendanceAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemAttendanceSubjectBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SubjectAttendanceStats) {
            binding.tvSubjectName.text = item.subjectName
            binding.tvPercentage.text = String.format(Locale.getDefault(), "%.0f%%", item.percentage)
            binding.piAttendance.progress = item.percentage.toInt().coerceIn(0, 100)

            binding.tvPresentCount.text = "Present: ${item.presentCount}"
            binding.tvAbsentCount.text = "Absent: ${item.absentCount}"
            binding.tvLeaveCount.text = "Leave: ${item.leaveCount}"

            binding.vSubjectColor.backgroundTintList =
                android.content.res.ColorStateList.valueOf(ColorUtils.parseColor(item.subjectColor))

            binding.btnQuickPresent.setOnClickListener { onQuickPresent(item) }
            binding.btnQuickAbsent.setOnClickListener { onQuickAbsent(item) }
            binding.btnQuickLeave.setOnClickListener { onQuickLeave(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAttendanceSubjectBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<SubjectAttendanceStats>() {
            override fun areItemsTheSame(
                oldItem: SubjectAttendanceStats,
                newItem: SubjectAttendanceStats
            ): Boolean = oldItem.subjectId == newItem.subjectId

            override fun areContentsTheSame(
                oldItem: SubjectAttendanceStats,
                newItem: SubjectAttendanceStats
            ): Boolean = oldItem == newItem
        }
    }
}
