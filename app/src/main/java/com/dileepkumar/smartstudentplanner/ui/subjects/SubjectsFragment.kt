package com.dileepkumar.smartstudentplanner.ui.subjects

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditSubjectBinding
import com.dileepkumar.smartstudentplanner.databinding.FragmentSubjectsBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import com.dileepkumar.smartstudentplanner.viewmodel.SubjectViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class SubjectsFragment : Fragment() {

    private var _binding: FragmentSubjectsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SubjectViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    private lateinit var subjectAdapter: SubjectAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSubjectsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        subjectAdapter = SubjectAdapter(
            onEditClick = { subject -> showAddEditSubjectDialog(subject) },
            onDeleteClick = { subject -> confirmDeleteSubject(subject) }
        )

        binding.rvSubjects.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = subjectAdapter
        }

        binding.fabAddSubject.setOnClickListener {
            showAddEditSubjectDialog(null)
        }

        binding.btnEmptyAddSubject.setOnClickListener {
            showAddEditSubjectDialog(null)
        }

        binding.swipeRefreshLayout.apply {
            setColorSchemeResources(
                R.color.primary,
                R.color.secondary,
                R.color.tertiary
            )
            setOnRefreshListener {
                viewModel.refresh(requireContext().applicationContext) { success, message ->
                    isRefreshing = false
                    if (!success && message != null) {
                        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        viewModel.isRefreshing.observe(viewLifecycleOwner) { isRefreshing ->
            binding.swipeRefreshLayout.isRefreshing = isRefreshing
        }

        binding.etSearchSubjects.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        viewModel.subjects.observe(viewLifecycleOwner) { list ->
            if (list.isNullOrEmpty()) {
                binding.rvSubjects.visibility = View.GONE
                binding.layoutEmptySubjects.visibility = View.VISIBLE
            } else {
                binding.rvSubjects.visibility = View.VISIBLE
                binding.layoutEmptySubjects.visibility = View.GONE
                subjectAdapter.submitList(list)
            }
        }
    }

    private fun showAddEditSubjectDialog(existing: SubjectEntity?) {
        val dialogBinding = DialogAddEditSubjectBinding.inflate(layoutInflater)
        val isEditing = existing != null

        dialogBinding.tvDialogTitle.text = if (isEditing) getString(R.string.edit_subject) else getString(R.string.add_subject)

        if (isEditing) {
            dialogBinding.etSubjectName.setText(existing!!.name)
            dialogBinding.etSubjectCode.setText(existing.code.orEmpty())
            dialogBinding.etTeacherName.setText(existing.teacherName.orEmpty())
            dialogBinding.etRoomNumber.setText(existing.roomNumber.orEmpty())
            dialogBinding.etNotes.setText(existing.notes.orEmpty())
        }

        dialogBinding.etSubjectName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!s.isNullOrBlank()) {
                    dialogBinding.tilSubjectName.error = null
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        var selectedColor = existing?.colorHex ?: ColorUtils.PRESET_COLORS.first()

        // Populate color palette
        val colorViews = mutableListOf<View>()
        for (hex in ColorUtils.PRESET_COLORS) {
            val colorView = View(requireContext()).apply {
                val size = (36 * resources.displayMetrics.density).toInt()
                val margin = (4 * resources.displayMetrics.density).toInt()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    setMargins(margin, 0, margin, 0)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    if (hex.equals(selectedColor, ignoreCase = true)) {
                        setStroke((3 * resources.displayMetrics.density).toInt(), Color.BLACK)
                    }
                }
                setOnClickListener {
                    selectedColor = hex
                    for ((index, v) in colorViews.withIndex()) {
                        val cHex = ColorUtils.PRESET_COLORS[index]
                        (v.background as? GradientDrawable)?.setStroke(
                            if (cHex.equals(selectedColor, ignoreCase = true)) (3 * resources.displayMetrics.density).toInt() else 0,
                            Color.BLACK
                        )
                    }
                }
            }
            colorViews.add(colorView)
            dialogBinding.llColorPalette.addView(colorView)
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .create()

        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        dialogBinding.btnSave.setOnClickListener {
            val name = dialogBinding.etSubjectName.text.toString().trim()
            val code = dialogBinding.etSubjectCode.text.toString().trim()
            val teacher = dialogBinding.etTeacherName.text.toString().trim()
            val room = dialogBinding.etRoomNumber.text.toString().trim()
            val notes = dialogBinding.etNotes.text.toString().trim()

            if (name.isBlank()) {
                dialogBinding.tilSubjectName.error = "Subject name is required"
                dialogBinding.etSubjectName.requestFocus()
                return@setOnClickListener
            }

            dialogBinding.btnSave.isEnabled = false

            viewModel.saveSubject(
                id = existing?.id,
                name = name,
                code = code,
                teacher = teacher,
                room = room,
                colorHex = selectedColor,
                notes = notes
            ) { success, error ->
                dialogBinding.btnSave.isEnabled = true
                if (success) {
                    dialog.dismiss()
                    Toast.makeText(requireContext(), if (isEditing) "Subject updated!" else "Subject added!", Toast.LENGTH_SHORT).show()
                } else {
                    dialogBinding.tilSubjectName.error = error
                    Toast.makeText(requireContext(), error ?: "Error saving subject", Toast.LENGTH_SHORT).show()
                }
            }
        }

        dialog.show()
    }

    private fun confirmDeleteSubject(subject: SubjectEntity) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_subject_title)
            .setMessage(getString(R.string.delete_subject_message, subject.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteSubject(subject.id) {
                    Toast.makeText(requireContext(), "Subject deleted", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
