package com.dileepkumar.smartstudentplanner.ui.studytimer

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.entities.StudySessionEntity
import com.dileepkumar.smartstudentplanner.databinding.ItemStudySessionBinding
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils

class StudySessionAdapter :
    ListAdapter<StudySessionEntity, StudySessionAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemStudySessionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(session: StudySessionEntity) {
            binding.tvSessionDuration.text = "${session.durationMinutes} minutes focus session"
            binding.tvSessionSubject.text = session.notes ?: "Self Study"
            binding.tvSessionDate.text = DateTimeUtils.formatDate(session.sessionDate)
            binding.chipMode.text = session.mode
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStudySessionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<StudySessionEntity>() {
            override fun areItemsTheSame(
                oldItem: StudySessionEntity,
                newItem: StudySessionEntity
            ): Boolean = oldItem.id == newItem.id

            override fun areContentsTheSame(
                oldItem: StudySessionEntity,
                newItem: StudySessionEntity
            ): Boolean = oldItem == newItem
        }
    }
}
