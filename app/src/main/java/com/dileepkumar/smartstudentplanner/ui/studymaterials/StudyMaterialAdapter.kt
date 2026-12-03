package com.dileepkumar.smartstudentplanner.ui.studymaterials

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository
import com.dileepkumar.smartstudentplanner.databinding.ItemStudyMaterialBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils

class StudyMaterialAdapter(
    private val onItemClick: (StudyMaterialEntity) -> Unit,
    private val onRenameClick: (StudyMaterialEntity) -> Unit,
    private val onDeleteClick: (StudyMaterialEntity) -> Unit
) : ListAdapter<StudyMaterialEntity, StudyMaterialAdapter.ViewHolder>(DIFF_CALLBACK) {

    inner class ViewHolder(private val binding: ItemStudyMaterialBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: StudyMaterialEntity) {
            binding.tvMaterialTitle.text = item.title
            binding.tvMaterialSubject.text = item.subjectName.ifBlank { "General" }

            val parsedColor = ColorUtils.parseColor(item.subjectColor)
            binding.tvMaterialSubject.setTextColor(parsedColor)
            binding.tvMaterialSubject.backgroundTintList = ColorStateList.valueOf(parsedColor).withAlpha(30)

            val isDocx = item.fileType.equals("DOCX", ignoreCase = true)
            if (isDocx) {
                binding.ivPdfIcon.setImageResource(R.drawable.ic_docx_file)
                binding.ivPdfIcon.contentDescription = "Word Document"
                val sizeStr = StudyMaterialRepository.formatFileSize(item.fileSizeBytes)
                binding.tvMaterialMeta.text = "DOCX • $sizeStr"
            } else {
                binding.ivPdfIcon.setImageResource(R.drawable.ic_pdf_file)
                binding.ivPdfIcon.contentDescription = "PDF Document"
                val sizeStr = StudyMaterialRepository.formatFileSize(item.fileSizeBytes)
                val pageStr = if (item.pageCount == 1) "1 page" else "${item.pageCount} pages"
                binding.tvMaterialMeta.text = "$pageStr • $sizeStr"
            }

            val dateStr = DateTimeUtils.formatDate(item.createdAt)
            binding.tvUploadDate.text = "Uploaded $dateStr"

            // Reading progress (for multi-page PDFs)
            if (!isDocx && item.lastReadPage > 1 && item.pageCount > 1) {
                binding.layoutReadingProgress.visibility = View.VISIBLE
                val progressPercent = ((item.lastReadPage.toFloat() / item.pageCount.toFloat()) * 100).toInt()
                binding.piReadingProgress.progress = progressPercent
                binding.tvReadingProgress.text = "Page ${item.lastReadPage} of ${item.pageCount} ($progressPercent% completed)"
            } else {
                binding.layoutReadingProgress.visibility = View.GONE
            }

            binding.cardStudyMaterial.setOnClickListener {
                onItemClick(item)
            }

            binding.btnMaterialOptions.setOnClickListener { v ->
                val popup = PopupMenu(v.context, v)
                val docTypeName = if (isDocx) "Document" else "PDF"
                popup.menu.add(0, 1, 0, "Open $docTypeName")
                popup.menu.add(0, 2, 1, "Rename & Category")
                popup.menu.add(0, 3, 2, "Delete $docTypeName")

                popup.setOnMenuItemClickListener { menuItem ->
                    when (menuItem.itemId) {
                        1 -> { onItemClick(item); true }
                        2 -> { onRenameClick(item); true }
                        3 -> { onDeleteClick(item); true }
                        else -> false
                    }
                }
                popup.show()
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemStudyMaterialBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<StudyMaterialEntity>() {
            override fun areItemsTheSame(oldItem: StudyMaterialEntity, newItem: StudyMaterialEntity): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: StudyMaterialEntity, newItem: StudyMaterialEntity): Boolean =
                oldItem == newItem
        }
    }
}
