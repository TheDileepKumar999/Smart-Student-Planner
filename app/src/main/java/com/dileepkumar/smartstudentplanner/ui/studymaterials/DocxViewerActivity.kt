package com.dileepkumar.smartstudentplanner.ui.studymaterials

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.data.database.AppDatabase
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import com.dileepkumar.smartstudentplanner.data.repository.StudyMaterialRepository
import com.dileepkumar.smartstudentplanner.databinding.ActivityDocxViewerBinding
import com.dileepkumar.smartstudentplanner.utils.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class DocxViewerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDocxViewerBinding

    private var materialId: String? = null
    private var material: StudyMaterialEntity? = null
    private var docxFile: File? = null

    private var currentTextZoom: Int = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDocxViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Handle edge-to-edge window insets to prevent status bar and cutouts from overlapping toolbar
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootDocxViewer) { _, insets ->
            val statusBarInsets = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val navBarInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            binding.appBarLayout.updatePadding(top = statusBarInsets.top)
            binding.cardDocxControls.updatePadding(bottom = navBarInsets.bottom)
            insets
        }

        materialId = intent.getStringExtra(EXTRA_MATERIAL_ID)
        if (materialId.isNullOrBlank()) {
            Toast.makeText(this, "Document not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()
        setupWebView()
        setupListeners()
        loadDocument()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            finish()
        }
        TooltipCompat.setTooltipText(binding.btnBack, "Back")
        TooltipCompat.setTooltipText(binding.btnToggleDocxSearch, "Search document")
        TooltipCompat.setTooltipText(binding.btnOpenWithOffice, "Open with Word / Office")
    }

    private fun setupWebView() {
        binding.wvDocxContent.apply {
            settings.javaScriptEnabled = false
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            settings.textZoom = currentTextZoom
        }
        updateZoomText()
    }

    private fun setupListeners() {
        binding.btnOpenWithOffice.setOnClickListener {
            openInExternalOfficeApp()
        }

        binding.btnFallbackOpenOffice.setOnClickListener {
            openInExternalOfficeApp()
        }

        // Search Panel
        binding.btnToggleDocxSearch.setOnClickListener {
            val isVisible = binding.layoutDocxSearchPanel.visibility == View.VISIBLE
            binding.layoutDocxSearchPanel.visibility = if (isVisible) View.GONE else View.VISIBLE
            if (!isVisible) {
                binding.etDocxSearchQuery.requestFocus()
            }
        }

        binding.btnDocxCloseSearch.setOnClickListener {
            binding.layoutDocxSearchPanel.visibility = View.GONE
            binding.etDocxSearchQuery.text?.clear()
            binding.wvDocxContent.clearMatches()
        }

        binding.btnDocxFindNext.setOnClickListener {
            val query = binding.etDocxSearchQuery.text.toString().trim()
            if (query.isNotBlank()) {
                binding.wvDocxContent.findAllAsync(query)
            }
        }

        binding.etDocxSearchQuery.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.etDocxSearchQuery.text.toString().trim()
                if (query.isNotBlank()) {
                    binding.wvDocxContent.findAllAsync(query)
                }
                true
            } else false
        }

        // Zoom Controls
        binding.btnTextZoomIn.setOnClickListener {
            if (currentTextZoom < 200) {
                currentTextZoom += 15
                binding.wvDocxContent.settings.textZoom = currentTextZoom
                updateZoomText()
            }
        }

        binding.btnTextZoomOut.setOnClickListener {
            if (currentTextZoom > 70) {
                currentTextZoom -= 15
                binding.wvDocxContent.settings.textZoom = currentTextZoom
                updateZoomText()
            }
        }

        binding.btnTextZoomReset.setOnClickListener {
            currentTextZoom = 100
            binding.wvDocxContent.settings.textZoom = currentTextZoom
            updateZoomText()
        }
    }

    private fun updateZoomText() {
        binding.tvZoomPercent.text = "$currentTextZoom%"
    }

    private fun loadDocument() {
        binding.pbDocxLoading.visibility = View.VISIBLE

        lifecycleScope.launch {
            val db = AppDatabase.getInstance(applicationContext)
            val entity = withContext(Dispatchers.IO) {
                db.studyMaterialDao().getMaterialById(materialId!!)
            }

            if (entity == null) {
                binding.pbDocxLoading.visibility = View.GONE
                Toast.makeText(this@DocxViewerActivity, "Material not found", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }

            material = entity
            binding.tvDocxDocumentTitle.text = entity.title
            binding.tvDocxSubjectBadge.text = entity.subjectName

            val color = ColorUtils.parseColor(entity.subjectColor)
            binding.tvDocxSubjectBadge.setTextColor(color)

            val file = File(entity.localFilePath)
            if (!file.exists()) {
                binding.pbDocxLoading.visibility = View.GONE
                showError("File missing on device", "The local file could not be found.")
                return@launch
            }
            docxFile = file

            // Determine dark mode
            val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

            when (val parseResult = DocxParserHelper.parseDocxToHtml(file, isDark)) {
                is DocxParseResult.Success -> {
                    binding.pbDocxLoading.visibility = View.GONE
                    binding.layoutDocxError.visibility = View.GONE
                    binding.wvDocxContent.visibility = View.VISIBLE

                    val formattedSize = StudyMaterialRepository.formatFileSize(entity.fileSizeBytes)
                    binding.tvDocxWordCount.text = "${parseResult.wordCount} words • $formattedSize"

                    binding.wvDocxContent.loadDataWithBaseURL(
                        null,
                        parseResult.htmlContent,
                        "text/html",
                        "UTF-8",
                        null
                    )

                    // Update timestamp
                    withContext(Dispatchers.IO) {
                        db.studyMaterialDao().updateProgress(entity.id, 1, System.currentTimeMillis())
                    }
                }
                is DocxParseResult.Error -> {
                    binding.pbDocxLoading.visibility = View.GONE
                    showError("Unable to preview document", parseResult.message)
                }
            }
        }
    }

    private fun showError(title: String, message: String) {
        binding.wvDocxContent.visibility = View.GONE
        binding.layoutDocxError.visibility = View.VISIBLE
        binding.tvDocxErrorTitle.text = title
        binding.tvDocxErrorMessage.text = "$message\n\nYou can view and edit this document in an external Office application."
    }

    private fun openInExternalOfficeApp() {
        val file = docxFile ?: return
        if (!file.exists()) {
            Toast.makeText(this, "File does not exist", Toast.LENGTH_SHORT).show()
            return
        }

        try {
            val contentUri: Uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    contentUri,
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            startActivity(Intent.createChooser(intent, "Open with Office App"))
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "No app found to open DOCX files. Please install Google Docs, Microsoft Word, or an Office reader.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        const val EXTRA_MATERIAL_ID = "extra_material_id"

        fun start(context: Context, materialId: String) {
            val intent = Intent(context, DocxViewerActivity::class.java).apply {
                putExtra(EXTRA_MATERIAL_ID, materialId)
            }
            context.startActivity(intent)
        }
    }
}
