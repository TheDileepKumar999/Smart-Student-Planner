package com.dileepkumar.smartstudentplanner.ui.tasks

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.models.AssignmentWithSubject
import com.dileepkumar.smartstudentplanner.databinding.ItemAssignmentBinding
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils

class AssignmentAdapter(
    private val onToggleStatus: (AssignmentWithSubject) -> Unit,
    private val onDeleteClick: (AssignmentWithSubject) -> Unit
) : ListAdapter<AssignmentWithSubject, AssignmentAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemAssignmentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AssignmentWithSubject) {
            val assignment = item.assignment
            val subject = item.subject

            binding.tvAssignmentTitle.text = assignment.title
            binding.tvSubjectName.text = subject.name

            val isDone = assignment.status == "COMPLETED"
            binding.cbCompleted.isChecked = isDone

            if (isDone) {
                binding.tvAssignmentTitle.paintFlags =
                    binding.tvAssignmentTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                binding.tvAssignmentTitle.setTextColor(Color.parseColor("#94A3B8"))
            } else {
                binding.tvAssignmentTitle.paintFlags =
                    binding.tvAssignmentTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                binding.tvAssignmentTitle.setTextColor(Color.parseColor("#0F172A"))
            }

            binding.tvDueDate.text = "Due: ${DateTimeUtils.formatDate(assignment.dueDate)}"

            // Priority Chip
            when (assignment.priority.uppercase()) {
                "HIGH" -> {
                    binding.chipPriority.text = "High Priority"
                    binding.chipPriority.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#FEE2E2"))
                    binding.chipPriority.setTextColor(Color.parseColor("#EF4444"))
                }
                "MEDIUM" -> {
                    binding.chipPriority.text = "Medium Priority"
                    binding.chipPriority.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#FEF3C7"))
                    binding.chipPriority.setTextColor(Color.parseColor("#F59E0B"))
                }
                else -> {
                    binding.chipPriority.text = "Low Priority"
                    binding.chipPriority.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#D1FAE5"))
                    binding.chipPriority.setTextColor(Color.parseColor("#10B981"))
                }
            }

            // Overdue check
            val now = System.currentTimeMillis()
            if (!isDone && assignment.dueDate < now) {
                binding.chipDeadlineAlert.visibility = View.VISIBLE
                binding.chipDeadlineAlert.text = "Overdue"
                binding.chipDeadlineAlert.chipBackgroundColor = ColorStateList.valueOf(Color.parseColor("#EF4444"))
                binding.chipDeadlineAlert.setTextColor(Color.WHITE)
            } else {
                binding.chipDeadlineAlert.visibility = View.GONE
            }

            binding.cbCompleted.setOnClickListener { onToggleStatus(item) }
            binding.btnDeleteAssignment.setOnClickListener { onDeleteClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAssignmentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AssignmentWithSubject>() {
            override fun areItemsTheSame(
                oldItem: AssignmentWithSubject,
                newItem: AssignmentWithSubject
            ): Boolean = oldItem.assignment.id == newItem.assignment.id

            override fun areContentsTheSame(
                oldItem: AssignmentWithSubject,
                newItem: AssignmentWithSubject
            ): Boolean = oldItem == newItem
        }
    }
}
