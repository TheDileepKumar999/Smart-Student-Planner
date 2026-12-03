package com.dileepkumar.smartstudentplanner.ui.studyroutine

import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.entities.StudyRoutineEntity
import com.dileepkumar.smartstudentplanner.databinding.ItemStudyRoutineBinding

class StudyRoutineAdapter(
    private val onToggleComplete: (StudyRoutineEntity) -> Unit,
    private val onEdit: (StudyRoutineEntity) -> Unit,
    private val onDelete: (StudyRoutineEntity) -> Unit
) : ListAdapter<StudyRoutineEntity, StudyRoutineAdapter.ViewHolder>(DiffCallback) {

    inner class ViewHolder(val binding: ItemStudyRoutineBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: StudyRoutineEntity) {
            binding.tvRoutineTitle.text = item.title
            binding.tvRoutineSubject.text = item.subjectName
            binding.tvRoutineTime.text = "${item.startTime} - ${item.endTime} (${item.durationMinutes}m)"
            binding.tvRoutineGoal.text = "Goal: ${item.goal}"

            if (!item.notes.isNullOrBlank()) {
                binding.tvRoutineNotes.visibility = View.VISIBLE
                binding.tvRoutineNotes.text = item.notes
            } else {
                binding.tvRoutineNotes.visibility = View.GONE
            }

            try {
                val colorInt = Color.parseColor(item.subjectColor)
                binding.viewSubjectColor.setBackgroundColor(colorInt)
            } catch (e: Exception) {
                // fallback
            }

            // Reminder icon
            binding.ivReminderIcon.visibility = if (item.hasReminder && !item.isCompleted) View.VISIBLE else View.GONE

            // Checkbox & strike-through
            binding.cbCompleted.setOnCheckedChangeListener(null)
            binding.cbCompleted.isChecked = item.isCompleted

            if (item.isCompleted) {
                binding.tvRoutineTitle.paintFlags = binding.tvRoutineTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.tvRoutineTitle.alpha = 0.6f
                binding.cardRoutine.alpha = 0.75f
            } else {
                binding.tvRoutineTitle.paintFlags = binding.tvRoutineTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.tvRoutineTitle.alpha = 1.0f
                binding.cardRoutine.alpha = 1.0f
            }

            binding.cbCompleted.setOnClickListener {
                onToggleComplete(item)
            }

            binding.btnEditRoutine.setOnClickListener {
                onEdit(item)
            }

            binding.btnDeleteRoutine.setOnClickListener {
                onDelete(item)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStudyRoutineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<StudyRoutineEntity>() {
        override fun areItemsTheSame(oldItem: StudyRoutineEntity, newItem: StudyRoutineEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: StudyRoutineEntity, newItem: StudyRoutineEntity): Boolean {
            return oldItem == newItem
        }
    }
}
