package com.dileepkumar.smartstudentplanner.ui.subjects

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.databinding.ItemSubjectBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils

class SubjectAdapter(
    private val onEditClick: (SubjectEntity) -> Unit,
    private val onDeleteClick: (SubjectEntity) -> Unit
) : ListAdapter<SubjectEntity, SubjectAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemSubjectBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(subject: SubjectEntity) {
            binding.tvSubjectName.text = subject.name

            val code = subject.code?.trim()
            if (!code.isNullOrBlank()) {
                binding.tvSubjectCode.visibility = View.VISIBLE
                binding.tvSubjectCode.text = if (code.startsWith("(") && code.endsWith(")")) code else "($code)"
            } else {
                binding.tvSubjectCode.visibility = View.GONE
            }

            if (!subject.teacherName.isNullOrBlank()) {
                binding.tvTeacher.visibility = View.VISIBLE
                binding.tvTeacher.text = "Teacher: ${subject.teacherName}"
            } else {
                binding.tvTeacher.visibility = View.GONE
            }

            if (!subject.roomNumber.isNullOrBlank()) {
                binding.tvRoom.visibility = View.VISIBLE
                binding.tvRoom.text = "Room: ${subject.roomNumber}"
            } else {
                binding.tvRoom.visibility = View.GONE
            }

            if (!subject.notes.isNullOrBlank()) {
                binding.tvNotes.visibility = View.VISIBLE
                binding.tvNotes.text = subject.notes
            } else {
                binding.tvNotes.visibility = View.GONE
            }

            binding.vSubjectColor.setBackgroundColor(ColorUtils.parseColor(subject.colorHex))

            binding.root.setOnClickListener { onEditClick(subject) }
            binding.btnEditSubject.setOnClickListener { onEditClick(subject) }
            binding.btnDeleteSubject.setOnClickListener { onDeleteClick(subject) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSubjectBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<SubjectEntity>() {
            override fun areItemsTheSame(oldItem: SubjectEntity, newItem: SubjectEntity): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: SubjectEntity, newItem: SubjectEntity): Boolean =
                oldItem == newItem
        }
    }
}
