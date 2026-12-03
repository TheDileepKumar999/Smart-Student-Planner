package com.dileepkumar.smartstudentplanner.ui.subjects

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.annotation.LayoutRes
import androidx.core.widget.doOnTextChanged
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.data.entities.SubjectEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudentRepository
import com.dileepkumar.smartstudentplanner.data.repository.SubjectRepository
import com.dileepkumar.smartstudentplanner.databinding.DialogAddEditSubjectBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Helper to manage searchable, extensible subject dropdowns across the app.
 * Allows users to search existing subjects by typing, see matching suggestions,
 * and seamlessly add custom subjects with "+ Add New Subject".
 */
object SubjectSelectionHelper {

    const val ADD_NEW_SUBJECT_OPTION = "+ Add New Subject"

    /**
     * Checks whether a subject name is a case-insensitive duplicate of an existing subject
     * or matches a reserved name (such as default options).
     */
    fun isDuplicateSubject(
        name: String,
        existingSubjects: List<SubjectEntity>,
        reservedNames: List<String> = emptyList()
    ): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        if (existingSubjects.any { it.name.trim().equals(trimmed, ignoreCase = true) }) {
            return true
        }
        if (reservedNames.any { it.trim().equals(trimmed, ignoreCase = true) }) {
            return true
        }
        return false
    }

    /**
     * Sets up an AutoCompleteTextView as a searchable subject dropdown.
     */
    fun setupSubjectDropdown(
        context: Context,
        autoCompleteTextView: AutoCompleteTextView,
        subjects: MutableList<SubjectEntity>,
        selectedSubjectId: String? = null,
        selectedSubjectName: String? = null,
        defaultOption: String? = null,
        coroutineScope: CoroutineScope,
        onSubjectSelected: (subject: SubjectEntity?, displayName: String) -> Unit
    ): SubjectDropdownController {
        val currentSubjects = ArrayList(subjects)
        var lastValidSelection = selectedSubjectName
            ?: currentSubjects.find { it.id == selectedSubjectId }?.name
            ?: defaultOption
            ?: currentSubjects.firstOrNull()?.name
            ?: ""

        var currentSelectedSubject: SubjectEntity? = currentSubjects.find {
            it.name.equals(lastValidSelection, ignoreCase = true) || it.id == selectedSubjectId
        }

        // Build items list: [defaultOption] + subjects.map { it.name } + [ADD_NEW_SUBJECT_OPTION]
        fun buildDisplayItems(): MutableList<String> {
            val list = mutableListOf<String>()
            if (!defaultOption.isNullOrBlank()) {
                list.add(defaultOption)
            }
            list.addAll(currentSubjects.map { it.name })
            list.add(ADD_NEW_SUBJECT_OPTION)
            return list
        }

        val adapter = SearchableSubjectAdapter(
            context = context,
            allItems = buildDisplayItems(),
            defaultOption = defaultOption
        )

        autoCompleteTextView.setAdapter(adapter)
        autoCompleteTextView.threshold = 1

        if (lastValidSelection.isNotBlank()) {
            autoCompleteTextView.setText(lastValidSelection, false)
        }

        val controller = SubjectDropdownController(
            context = context,
            autoCompleteTextView = autoCompleteTextView,
            adapter = adapter,
            currentSubjects = currentSubjects,
            defaultOption = defaultOption,
            coroutineScope = coroutineScope,
            onSubjectSelectedCallback = onSubjectSelected
        ).apply {
            selectedSubject = currentSelectedSubject
            selectedDisplayName = lastValidSelection
        }

        autoCompleteTextView.setOnItemClickListener { _, _, position, _ ->
            val clickedItem = adapter.getItem(position) ?: return@setOnItemClickListener
            if (clickedItem == ADD_NEW_SUBJECT_OPTION) {
                // Revert text to previous valid text so "+ Add New Subject" isn't left in the field
                val query = autoCompleteTextView.text?.toString()?.trim().orEmpty()
                val prefillName = if (query != ADD_NEW_SUBJECT_OPTION && query != defaultOption) query else ""
                autoCompleteTextView.setText(controller.selectedDisplayName, false)
                controller.showAddSubjectDialog(prefillName)
            } else {
                controller.selectedDisplayName = clickedItem
                val matched = currentSubjects.find { it.name.equals(clickedItem, ignoreCase = true) }
                controller.selectedSubject = matched
                onSubjectSelected(matched, clickedItem)
            }
        }

        // Clicking or focusing opens the dropdown suggestions
        autoCompleteTextView.setOnClickListener {
            autoCompleteTextView.showDropDown()
        }

        autoCompleteTextView.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                autoCompleteTextView.showDropDown()
            } else {
                val typed = autoCompleteTextView.text?.toString()?.trim().orEmpty()
                if (typed.isNotEmpty() && typed != ADD_NEW_SUBJECT_OPTION) {
                    val matched = currentSubjects.find { it.name.equals(typed, ignoreCase = true) }
                    if (matched != null) {
                        controller.selectedSubject = matched
                        controller.selectedDisplayName = matched.name
                        autoCompleteTextView.setText(matched.name, false)
                        onSubjectSelected(matched, matched.name)
                    } else if (!defaultOption.isNullOrBlank() && defaultOption.equals(typed, ignoreCase = true)) {
                        controller.selectedSubject = null
                        controller.selectedDisplayName = defaultOption
                        autoCompleteTextView.setText(defaultOption, false)
                        onSubjectSelected(null, defaultOption)
                    } else {
                        // User typed a custom text not in list
                        controller.selectedDisplayName = typed
                    }
                } else if (typed.isEmpty() && !defaultOption.isNullOrBlank()) {
                    controller.selectedSubject = null
                    controller.selectedDisplayName = defaultOption
                    autoCompleteTextView.setText(defaultOption, false)
                    onSubjectSelected(null, defaultOption)
                }
            }
        }

        return controller
    }

    /**
     * Controller to inspect and interact with the subject dropdown.
     */
    class SubjectDropdownController(
        private val context: Context,
        val autoCompleteTextView: AutoCompleteTextView,
        private val adapter: SearchableSubjectAdapter,
        val currentSubjects: MutableList<SubjectEntity>,
        val defaultOption: String?,
        private val coroutineScope: CoroutineScope,
        private val onSubjectSelectedCallback: (subject: SubjectEntity?, displayName: String) -> Unit
    ) {
        var selectedSubject: SubjectEntity? = null
            get() {
                if (field != null) return field
                val currentText = autoCompleteTextView.text?.toString()?.trim().orEmpty()
                return currentSubjects.find { it.name.equals(currentText, ignoreCase = true) }
            }

        var selectedDisplayName: String = ""
            get() {
                val currentText = autoCompleteTextView.text?.toString()?.trim().orEmpty()
                if (currentText.isNotEmpty() && currentText != ADD_NEW_SUBJECT_OPTION) {
                    return currentText
                }
                return field
            }

        fun getSelectedSubjectId(): String? = selectedSubject?.id

        fun updateSubjects(newSubjects: List<SubjectEntity>) {
            currentSubjects.clear()
            currentSubjects.addAll(newSubjects)
            refreshAdapter()
        }

        private fun refreshAdapter() {
            val list = mutableListOf<String>()
            if (!defaultOption.isNullOrBlank()) {
                list.add(defaultOption)
            }
            list.addAll(currentSubjects.map { it.name })
            list.add(ADD_NEW_SUBJECT_OPTION)
            adapter.updateItems(list)
        }

        fun selectSubject(subject: SubjectEntity) {
            if (!currentSubjects.any { it.id == subject.id }) {
                currentSubjects.add(subject)
                refreshAdapter()
            }
            selectedSubject = subject
            selectedDisplayName = subject.name
            autoCompleteTextView.setText(subject.name, false)
            onSubjectSelectedCallback(subject, subject.name)
        }

        fun selectSubjectByName(name: String) {
            val matched = currentSubjects.find { it.name.equals(name, ignoreCase = true) }
            selectedSubject = matched
            selectedDisplayName = name
            autoCompleteTextView.setText(name, false)
            onSubjectSelectedCallback(matched, name)
        }

        /**
         * Shows the dialog to create and save a new custom subject.
         */
        fun showAddSubjectDialog(prefillName: String? = null) {
            SubjectSelectionHelper.showAddSubjectDialog(
                context = context,
                currentSubjects = currentSubjects,
                defaultOption = defaultOption,
                prefillName = prefillName,
                coroutineScope = coroutineScope,
                onSubjectAdded = { newSubject ->
                    selectSubject(newSubject)
                }
            )
        }
    }

    /**
     * Shows the dialog to create and save a new custom subject.
     */
    fun showAddSubjectDialog(
        context: Context,
        currentSubjects: List<SubjectEntity>,
        defaultOption: String? = null,
        prefillName: String? = null,
        coroutineScope: CoroutineScope,
        onSubjectAdded: (SubjectEntity) -> Unit
    ) {
        val inflater = LayoutInflater.from(context)
        val dialogBinding = DialogAddEditSubjectBinding.inflate(inflater)

        dialogBinding.tvDialogTitle.text = "Add New Subject"
        dialogBinding.btnSave.text = "Add"

        if (!prefillName.isNullOrBlank()) {
            dialogBinding.etSubjectName.setText(prefillName)
            dialogBinding.etSubjectName.setSelection(prefillName.length)
        }

        var selectedColor = ColorUtils.PRESET_COLORS.first()

        // Populate horizontal color palette
        val colorViews = mutableListOf<View>()
        val density = context.resources.displayMetrics.density
        val size = (36 * density).toInt()
        val margin = (4 * density).toInt()
        val strokeWidth = (3 * density).toInt()

        for (hex in ColorUtils.PRESET_COLORS) {
            val colorView = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    setMargins(margin, 0, margin, 0)
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    if (hex.equals(selectedColor, ignoreCase = true)) {
                        setStroke(strokeWidth, Color.BLACK)
                    }
                }
                setOnClickListener {
                    selectedColor = hex
                    for ((index, v) in colorViews.withIndex()) {
                        val cHex = ColorUtils.PRESET_COLORS[index]
                        (v.background as? GradientDrawable)?.setStroke(
                            if (cHex.equals(selectedColor, ignoreCase = true)) strokeWidth else 0,
                            Color.BLACK
                        )
                    }
                }
            }
            colorViews.add(colorView)
            dialogBinding.llColorPalette.addView(colorView)
        }

        val dialog = MaterialAlertDialogBuilder(context)
            .setView(dialogBinding.root)
            .setCancelable(true)
            .create()

        dialogBinding.etSubjectName.doOnTextChanged { _, _, _, _ ->
            dialogBinding.tilSubjectName.error = null
        }

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnSave.setOnClickListener {
            val name = dialogBinding.etSubjectName.text?.toString()?.trim().orEmpty()
            val code = dialogBinding.etSubjectCode.text?.toString()?.trim()
            val teacher = dialogBinding.etTeacherName.text?.toString()?.trim()
            val room = dialogBinding.etRoomNumber.text?.toString()?.trim()
            val notes = dialogBinding.etNotes.text?.toString()?.trim()

            if (name.isBlank()) {
                dialogBinding.tilSubjectName.error = "Subject name cannot be empty."
                Toast.makeText(context, "Subject name cannot be empty.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val reserved = if (!defaultOption.isNullOrBlank()) listOf(defaultOption) else emptyList()
            if (isDuplicateSubject(name, currentSubjects, reserved)) {
                dialogBinding.tilSubjectName.error = "Subject \"$name\" already exists."
                Toast.makeText(context, "Subject \"$name\" already exists.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dialogBinding.btnSave.isEnabled = false

            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val app = context.applicationContext as StudenfyApplication
                    val db = app.database
                    val studentRepo = StudentRepository(db.studentProfileDao(), app.preferencesRepository)
                    val subjectRepo = SubjectRepository(db.subjectDao())

                    val student = studentRepo.getActiveStudent()
                    val newSubject = SubjectEntity(
                        id = UUID.randomUUID().toString(),
                        studentId = student.id,
                        name = name,
                        code = code?.ifBlank { null },
                        teacherName = teacher?.ifBlank { null },
                        roomNumber = room?.ifBlank { null },
                        colorHex = selectedColor,
                        notes = notes?.ifBlank { null },
                        createdAt = System.currentTimeMillis()
                    )
                    subjectRepo.saveSubject(newSubject)

                    withContext(Dispatchers.Main) {
                        dialog.dismiss()
                        onSubjectAdded(newSubject)
                        Toast.makeText(context, "Subject \"$name\" added!", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        dialogBinding.btnSave.isEnabled = true
                        Toast.makeText(context, "Failed to save subject: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        dialog.show()
    }

    /**
     * Custom adapter that filters existing subjects by user typing and ALWAYS includes
     * the "+ Add New Subject" option at the bottom.
     */
    class SearchableSubjectAdapter(
        context: Context,
        @LayoutRes resource: Int = android.R.layout.simple_dropdown_item_1line,
        private val allItems: MutableList<String>,
        private val defaultOption: String? = null
    ) : ArrayAdapter<String>(context, resource, ArrayList(allItems)) {

        private val lock = Any()
        private var displayedItems: MutableList<String> = ArrayList(allItems)

        override fun getCount(): Int = displayedItems.size

        override fun getItem(position: Int): String? =
            if (position in displayedItems.indices) displayedItems[position] else null

        override fun getItemId(position: Int): Long = position.toLong()

        fun updateItems(newItems: List<String>) {
            synchronized(lock) {
                allItems.clear()
                allItems.addAll(newItems)
                displayedItems = ArrayList(newItems)
            }
            notifyDataSetChanged()
        }

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = super.getView(position, convertView, parent)
            val textView = view.findViewById<TextView>(android.R.id.text1)
            val item = getItem(position)

            if (item == ADD_NEW_SUBJECT_OPTION) {
                val primaryColor = MaterialColors.getColor(
                    view,
                    com.google.android.material.R.attr.colorPrimary,
                    Color.parseColor("#4F46E5")
                )
                textView.setTextColor(primaryColor)
                textView.setTypeface(null, android.graphics.Typeface.BOLD)
            } else {
                val defaultTextColor = MaterialColors.getColor(
                    view,
                    android.R.attr.textColorPrimary,
                    Color.BLACK
                )
                textView.setTextColor(defaultTextColor)
                textView.setTypeface(null, android.graphics.Typeface.NORMAL)
            }
            return view
        }

        override fun getFilter(): Filter {
            return object : Filter() {
                override fun performFiltering(constraint: CharSequence?): FilterResults {
                    val results = FilterResults()
                    val query = constraint?.toString()?.trim() ?: ""

                    val filtered = mutableListOf<String>()
                    synchronized(lock) {
                        if (query.isEmpty()) {
                            filtered.addAll(allItems)
                        } else {
                            for (item in allItems) {
                                if (item != ADD_NEW_SUBJECT_OPTION && item.contains(query, ignoreCase = true)) {
                                    filtered.add(item)
                                }
                            }
                            // Always append "+ Add New Subject"
                            filtered.add(ADD_NEW_SUBJECT_OPTION)
                        }
                    }

                    results.values = filtered
                    results.count = filtered.size
                    return results
                }

                @Suppress("UNCHECKED_CAST")
                override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                    synchronized(lock) {
                        displayedItems = if (results?.values is List<*>) {
                            ArrayList(results.values as List<String>)
                        } else {
                            ArrayList(allItems)
                        }
                    }
                    notifyDataSetChanged()
                }

                override fun convertResultToString(resultValue: Any?): CharSequence {
                    val str = resultValue?.toString().orEmpty()
                    return if (str == ADD_NEW_SUBJECT_OPTION) "" else str
                }
            }
        }
    }
}
