package com.dileepkumar.smartstudentplanner.ui.studytimer.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.databinding.ItemAlarmSoundBinding

class AlarmSoundAdapter(
    private val sounds: List<AlarmSoundItem>,
    private var selectedResName: String,
    private val onSelect: (AlarmSoundItem) -> Unit
) : RecyclerView.Adapter<AlarmSoundAdapter.SoundViewHolder>() {

    private var currentlyPlayingResId: Int? = null
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SoundViewHolder {
        val binding = ItemAlarmSoundBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return SoundViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SoundViewHolder, position: Int) {
        holder.bind(sounds[position])
    }

    override fun getItemCount(): Int = sounds.size

    fun getSelectedSound(): AlarmSoundItem {
        return sounds.firstOrNull { it.resName == selectedResName } ?: sounds[0]
    }

    fun stopAudio() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
            mediaPlayer = null
            currentlyPlayingResId = null
            notifyDataSetChanged()
        } catch (e: Exception) {
            Log.e("AlarmSoundAdapter", "Error stopping audio preview", e)
        }
    }

    inner class SoundViewHolder(private val binding: ItemAlarmSoundBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AlarmSoundItem) {
            val context = binding.root.context
            val isSelected = item.resName == selectedResName
            val isPlaying = currentlyPlayingResId == item.rawResId

            binding.tvSoundTitle.text = item.title
            binding.tvSoundDescription.text = item.description
            binding.rbSoundSelect.isChecked = isSelected

            if (isSelected) {
                binding.cardSoundItem.strokeColor = ContextCompat.getColor(context, R.color.primary)
                binding.cardSoundItem.setCardBackgroundColor(ContextCompat.getColor(context, R.color.primary_container))
            } else {
                binding.cardSoundItem.strokeColor = ContextCompat.getColor(context, R.color.outline_light)
                binding.cardSoundItem.setCardBackgroundColor(ContextCompat.getColor(context, R.color.surface_light))
            }

            if (isPlaying) {
                binding.btnPreviewSound.setImageResource(R.drawable.ic_pause)
                binding.btnPreviewSound.backgroundTintList = ContextCompat.getColorStateList(context, R.color.primary)
                binding.btnPreviewSound.setColorFilter(ContextCompat.getColor(context, R.color.white))
            } else {
                binding.btnPreviewSound.setImageResource(R.drawable.ic_play)
                binding.btnPreviewSound.backgroundTintList = ContextCompat.getColorStateList(context, R.color.surface_variant_light)
                binding.btnPreviewSound.setColorFilter(ContextCompat.getColor(context, R.color.primary))
            }

            binding.root.setOnClickListener {
                selectedResName = item.resName
                notifyDataSetChanged()
                onSelect(item)
            }

            binding.btnPreviewSound.setOnClickListener {
                if (isPlaying) {
                    stopAudio()
                } else {
                    playPreview(context, item.rawResId)
                }
            }
        }

        private fun playPreview(context: Context, rawResId: Int) {
            stopAudio()
            try {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    val afd = context.resources.openRawResourceFd(rawResId)
                    if (afd != null) {
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                    }
                    prepare()
                    start()
                    setOnCompletionListener {
                        stopAudio()
                    }
                }
                currentlyPlayingResId = rawResId
                notifyDataSetChanged()
            } catch (e: Exception) {
                Log.e("AlarmSoundAdapter", "Failed to play sound preview", e)
                stopAudio()
            }
        }
    }
}
