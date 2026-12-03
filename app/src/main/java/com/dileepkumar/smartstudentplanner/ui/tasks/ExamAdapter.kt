package com.dileepkumar.smartstudentplanner.ui.tasks

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.models.ExamWithSubject
import com.dileepkumar.smartstudentplanner.databinding.ItemExamBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils

class ExamAdapter(
    private val onDeleteClick: (ExamWithSubject) -> Unit
) : ListAdapter<ExamWithSubject, ExamAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemExamBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ExamWithSubject) {
            val exam = item.exam
            val subject = item.subject

            binding.tvExamTitle.text = exam.title
            binding.tvSubjectName.text = subject.name

            val dateStr = DateTimeUtils.formatDate(exam.examDate)
            binding.tvExamDateTime.text = "$dateStr (${exam.durationMinutes} mins)"

            if (!exam.roomNumber.isNullOrBlank()) {
                binding.tvRoomNumber.visibility = View.VISIBLE
                binding.tvRoomNumber.text = "Room: ${exam.roomNumber}"
            } else {
                binding.tvRoomNumber.visibility = View.GONE
            }

            // Days remaining calculation
            val days = DateTimeUtils.getDaysRemaining(exam.examDate)
            if (days < 0) {
                binding.chipDaysRemaining.text = "Completed"
                binding.chipDaysRemaining.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#E2E8F0"))
                binding.chipDaysRemaining.setTextColor(Color.parseColor("#64748B"))
            } else if (days == 0L) {
                binding.chipDaysRemaining.text = "Today!"
                binding.chipDaysRemaining.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                binding.chipDaysRemaining.setTextColor(Color.parseColor("#EF4444"))
            } else {
                binding.chipDaysRemaining.text = "$days days left"
                binding.chipDaysRemaining.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
                binding.chipDaysRemaining.setTextColor(Color.parseColor("#4F46E5"))
            }

            binding.vSubjectColor.setBackgroundColor(ColorUtils.parseColor(subject.colorHex))
            binding.btnDeleteExam.setOnClickListener { onDeleteClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemExamBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<ExamWithSubject>() {
            override fun areItemsTheSame(
                oldItem: ExamWithSubject,
                newItem: ExamWithSubject
            ): Boolean = oldItem.exam.id == newItem.exam.id

            override fun areContentsTheSame(
                oldItem: ExamWithSubject,
                newItem: ExamWithSubject
            ): Boolean = oldItem == newItem
        }
    }
}
