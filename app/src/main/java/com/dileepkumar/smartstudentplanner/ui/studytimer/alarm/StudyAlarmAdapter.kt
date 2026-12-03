package com.dileepkumar.smartstudentplanner.ui.studytimer.alarm

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.data.entities.StudyAlarmEntity
import com.dileepkumar.smartstudentplanner.databinding.ItemStudyAlarmBinding
import java.text.SimpleDateFormat
import java.util.*

class StudyAlarmAdapter(
    private val onToggle: (StudyAlarmEntity, Boolean) -> Unit,
    private val onEdit: (StudyAlarmEntity) -> Unit,
    private val onDelete: (StudyAlarmEntity) -> Unit
) : ListAdapter<StudyAlarmEntity, StudyAlarmAdapter.AlarmViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlarmViewHolder {
        val binding = ItemStudyAlarmBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AlarmViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlarmViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AlarmViewHolder(private val binding: ItemStudyAlarmBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(alarm: StudyAlarmEntity) {
            val context = binding.root.context
            val is24Hour = DateFormat.is24HourFormat(context)

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
            }

            if (is24Hour) {
                binding.tvAlarmTime.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
                binding.tvAlarmAmPm.visibility = android.view.View.GONE
            } else {
                binding.tvAlarmTime.text = SimpleDateFormat("hh:mm", Locale.getDefault()).format(cal.time)
                binding.tvAlarmAmPm.text = SimpleDateFormat("a", Locale.getDefault()).format(cal.time)
                binding.tvAlarmAmPm.visibility = android.view.View.VISIBLE
            }

            binding.tvAlarmTitle.text = alarm.title.ifBlank { "Study Alarm" }
            binding.tvAlarmDays.text = StudyAlarmScheduler.formatRepeatDaysSummary(alarm.repeatDays)

            val vibrateText = if (alarm.vibrate) " • 📳" else ""
            binding.tvAlarmSound.text = "🎵 ${alarm.soundTitle}$vibrateText"

            binding.switchAlarmEnabled.setOnCheckedChangeListener(null)
            binding.switchAlarmEnabled.isChecked = alarm.isEnabled

            val alpha = if (alarm.isEnabled) 1.0f else 0.5f
            binding.tvAlarmTime.alpha = alpha
            binding.tvAlarmTitle.alpha = alpha
            binding.tvAlarmDays.alpha = alpha
            binding.tvAlarmSound.alpha = alpha

            binding.switchAlarmEnabled.setOnCheckedChangeListener { _, isChecked ->
                onToggle(alarm, isChecked)
            }

            binding.btnEditAlarm.setOnClickListener {
                onEdit(alarm)
            }

            binding.root.setOnClickListener {
                onEdit(alarm)
            }

            binding.btnDeleteAlarm.setOnClickListener {
                onDelete(alarm)
            }
        }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<StudyAlarmEntity>() {
            override fun areItemsTheSame(oldItem: StudyAlarmEntity, newItem: StudyAlarmEntity): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: StudyAlarmEntity, newItem: StudyAlarmEntity): Boolean {
                return oldItem == newItem
            }
        }
    }
}
