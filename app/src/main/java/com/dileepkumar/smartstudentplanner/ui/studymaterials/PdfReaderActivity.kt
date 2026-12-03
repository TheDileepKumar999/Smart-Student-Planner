package com.dileepkumar.smartstudentplanner.ui.studymaterials

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.text.InputType
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.data.database.AppDatabase
import com.dileepkumar.smartstudentplanner.data.entities.StudyMaterialEntity
import com.dileepkumar.smartstudentplanner.databinding.ActivityPdfReaderBinding
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PdfReaderActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPdfReaderBinding

    private var materialId: String? = null
    private var material: StudyMaterialEntity? = null
    private var pdfFile: File? = null

    private var pfd: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentRendererPage: PdfRenderer.Page? = null
    private var currentBitmap: Bitmap? = null

    private var currentPageIndex: Int = 0 // 0-based
    private var totalPagesCount: Int = 1

    private val bookmarksList = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPdfReaderBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Handle edge-to-edge window insets to prevent status bar and cutouts from overlapping toolbar
        ViewCompat.setOnApplyWindowInsetsListener(binding.rootPdfReader) { _, insets ->
            val statusBarInsets = insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val navBarInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            binding.appBarLayout.updatePadding(top = statusBarInsets.top)
            binding.cardReaderControls.updatePadding(bottom = navBarInsets.bottom)
            insets
        }

        materialId = intent.getStringExtra(EXTRA_MATERIAL_ID)
        if (materialId.isNullOrBlank()) {
            Toast.makeText(this, "Document not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setupToolbar()
        setupListeners()
        loadMaterialAndOpenPdf()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener {
            finish()
        }
        TooltipCompat.setTooltipText(binding.btnBack, "Back")
        TooltipCompat.setTooltipText(binding.btnToggleSearch, "Search document")
        TooltipCompat.setTooltipText(binding.btnToggleBookmark, "Bookmark page")
        TooltipCompat.setTooltipText(binding.btnShowBookmarks, "View bookmarks")
        TooltipCompat.setTooltipText(binding.btnOpenWithExternal, "Open with...")
    }

    private fun setupListeners() {
        // Open With External App
        binding.btnOpenWithExternal.setOnClickListener {
            openInExternalPdfApp()
        }

        // Retry/Back button on error
        binding.btnRetryPdf.setOnClickListener {
            finish()
        }

        // Page Navigation
        binding.btnPrevPage.setOnClickListener {
            if (currentPageIndex > 0) {
                navigateToPage(currentPageIndex - 1, isForward = false)
            }
        }

        binding.btnNextPage.setOnClickListener {
            if (currentPageIndex < totalPagesCount - 1) {
                navigateToPage(currentPageIndex + 1, isForward = true)
            }
        }

        // Swipe Gestures on PDF Viewport
        binding.ivPdfPage.onSwipeNext = {
            if (currentPageIndex < totalPagesCount - 1) {
                navigateToPage(currentPageIndex + 1, isForward = true)
            }
        }

        binding.ivPdfPage.onSwipePrevious = {
            if (currentPageIndex > 0) {
                navigateToPage(currentPageIndex - 1, isForward = false)
            }
        }

        // Tooltips for Bottom Navigation & Zoom Bar
        TooltipCompat.setTooltipText(binding.btnZoomOut, "Zoom out")
        TooltipCompat.setTooltipText(binding.btnFitScreen, "Fit to screen")
        TooltipCompat.setTooltipText(binding.btnZoomIn, "Zoom in")
        TooltipCompat.setTooltipText(binding.btnPrevPage, "Previous page")
        TooltipCompat.setTooltipText(binding.tvPageIndicator, "Jump to page")
        TooltipCompat.setTooltipText(binding.btnNextPage, "Next page")

        // Jump to page dialog
        binding.tvPageIndicator.setOnClickListener {
            showJumpToPageDialog()
        }

        // Zoom Controls
        binding.btnZoomIn.setOnClickListener {
            binding.ivPdfPage.zoomIn()
        }

        binding.btnZoomOut.setOnClickListener {
            binding.ivPdfPage.zoomOut()
        }

        binding.btnFitScreen.setOnClickListener {
            binding.ivPdfPage.resetZoom()
        }

        // Bookmarks
        binding.btnToggleBookmark.setOnClickListener {
            val pageNum = currentPageIndex + 1
            if (bookmarksList.contains(pageNum)) {
                bookmarksList.remove(pageNum)
                Toast.makeText(this, "Bookmark removed from page $pageNum", Toast.LENGTH_SHORT).show()
            } else {
                bookmarksList.add(pageNum)
                Toast.makeText(this, "Bookmarked page $pageNum", Toast.LENGTH_SHORT).show()
            }
            updateBookmarkButtonState()
            saveBookmarksToDb()
        }

        binding.btnShowBookmarks.setOnClickListener {
            showBookmarksListDialog()
        }

        // Search Panel
        binding.btnToggleSearch.setOnClickListener {
            val isVisible = binding.layoutSearchPanel.visibility == View.VISIBLE
            binding.layoutSearchPanel.visibility = if (isVisible) View.GONE else View.VISIBLE
            if (!isVisible) {
                binding.etSearchQuery.requestFocus()
            }
        }

        binding.btnCloseSearch.setOnClickListener {
            binding.layoutSearchPanel.visibility = View.GONE
            binding.etSearchQuery.text?.clear()
            binding.cgSearchMatchPages.removeAllViews()
            binding.hsvSearchMatches.visibility = View.GONE
            binding.tvSearchResultMessage.visibility = View.GONE
        }

        binding.btnExecuteSearch.setOnClickListener {
            performSearch()
        }

        binding.etSearchQuery.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else false
        }
    }

    private fun showErrorState(title: String, message: String) {
        binding.pbPageLoading.visibility = View.GONE
        binding.ivPdfPage.visibility = View.GONE
        binding.layoutPdfError.visibility = View.VISIBLE
        binding.tvPdfErrorTitle.text = title
        binding.tvPdfErrorMessage.text = message
    }

    private fun loadMaterialAndOpenPdf() {
        lifecycleScope.launch {
            val db = AppDatabase.getInstance(applicationContext)
            val entity = withContext(Dispatchers.IO) {
                db.studyMaterialDao().getMaterialById(materialId!!)
            }

            if (entity == null) {
                showErrorState("Document Not Found", "This document could not be found in your study library.")
                return@launch
            }

            material = entity
            binding.tvDocumentTitle.text = entity.title

            var file = File(entity.localFilePath)
            if (!file.exists()) {
                val fallbackSubdir = File(filesDir, "study_materials/${file.name}")
                val fallbackRoot = File(filesDir, file.name)
                if (fallbackSubdir.exists()) {
                    file = fallbackSubdir
                } else if (fallbackRoot.exists()) {
                    file = fallbackRoot
                }
            }

            if (!file.exists()) {
                showErrorState("File Missing", "The PDF file could not be found in device storage.")
                return@launch
            }
            pdfFile = file

            // Parse existing bookmarks
            if (entity.bookmarks.isNotBlank()) {
                entity.bookmarks.split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
                    .forEach { bookmarksList.add(it) }
            }

            openPdfRenderer(file, entity.lastReadPage)
        }
    }

    private fun openPdfRenderer(file: File, initialPage: Int) {
        try {
            pfd?.close()
            pdfRenderer?.close()
            pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pdfRenderer = PdfRenderer(pfd!!)
            totalPagesCount = pdfRenderer!!.pageCount

            if (totalPagesCount <= 0) {
                showErrorState("Empty PDF", "This PDF document does not contain any readable pages.")
                return
            }

            binding.layoutPdfError.visibility = View.GONE
            binding.ivPdfPage.visibility = View.VISIBLE

            val targetIndex = (initialPage - 1).coerceIn(0, totalPagesCount - 1)
            navigateToPage(targetIndex)
        } catch (e: Exception) {
            Log.e("PdfReaderActivity", "Failed to open PDF renderer", e)
            showErrorState("Corrupted Document", "Failed to open PDF file: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    private fun navigateToPage(pageIndex: Int, isForward: Boolean? = null) {
        if (pageIndex < 0 || pageIndex >= totalPagesCount) return
        currentPageIndex = pageIndex
        renderCurrentPage(isForward)
        persistLastReadProgress()
    }

    private fun renderCurrentPage(isForward: Boolean? = null) {
        val renderer = pdfRenderer ?: return
        if (currentPageIndex < 0 || currentPageIndex >= totalPagesCount) return

        // Update UI controls immediately for instant visual feedback
        updateUiState()

        binding.pbPageLoading.visibility = View.VISIBLE

        lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.Default) {
                try {
                    currentRendererPage?.close()
                    val page = renderer.openPage(currentPageIndex)
                    currentRendererPage = page

                    // Determine viewport dimensions with balanced memory and crisp rendering
                    val displayMetrics = resources.displayMetrics
                    val renderDensity = displayMetrics.density.coerceIn(1.25f, 2.0f)

                    val targetWidth = (page.width * renderDensity).toInt().coerceAtLeast(100)
                    val targetHeight = (page.height * renderDensity).toInt().coerceAtLeast(100)

                    // ARGB_8888 is strictly required by PdfRenderer.Page.render()
                    val bmp = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    // Pre-fill with solid white canvas so transparent PDF sheets don't appear black
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                } catch (e: Exception) {
                    Log.e("PdfReaderActivity", "Error rendering PDF page $currentPageIndex", e)
                    null
                }
            }

            binding.pbPageLoading.visibility = View.GONE

            if (bitmap != null) {
                binding.layoutPdfError.visibility = View.GONE
                binding.ivPdfPage.visibility = View.VISIBLE
                val oldBitmap = currentBitmap
                currentBitmap = bitmap

                // Smooth page transition animation
                if (isForward != null) {
                    val slideDistance = if (isForward) 40f else -40f
                    binding.ivPdfPage.translationX = slideDistance
                    binding.ivPdfPage.alpha = 0.6f
                    binding.ivPdfPage.setPdfBitmap(bitmap)
                    binding.ivPdfPage.animate()
                        .translationX(0f)
                        .alpha(1.0f)
                        .setDuration(160)
                        .setInterpolator(android.view.animation.DecelerateInterpolator())
                        .start()
                } else {
                    binding.ivPdfPage.translationX = 0f
                    binding.ivPdfPage.alpha = 1.0f
                    binding.ivPdfPage.setPdfBitmap(bitmap)
                }

                if (oldBitmap != null && oldBitmap != bitmap && !oldBitmap.isRecycled) {
                    oldBitmap.recycle()
                }
            } else {
                showErrorState("Render Failed", "Failed to render page ${currentPageIndex + 1}.")
            }

            // Sync UI state again once rendering completes
            updateUiState()
        }
    }

    private fun updateUiState() {
        val pageNum = currentPageIndex + 1
        binding.tvPageIndicator.text = "Page $pageNum / $totalPagesCount"

        val percent = if (totalPagesCount > 0) {
            ((pageNum.toFloat() / totalPagesCount.toFloat()) * 100).toInt()
        } else 0
        binding.piReaderProgress.progress = percent

        val hasPrev = currentPageIndex > 0
        binding.btnPrevPage.isEnabled = hasPrev
        binding.btnPrevPage.alpha = if (hasPrev) 1.0f else 0.35f

        val hasNext = currentPageIndex < totalPagesCount - 1
        binding.btnNextPage.isEnabled = hasNext
        binding.btnNextPage.alpha = if (hasNext) 1.0f else 0.35f

        updateBookmarkButtonState()
    }

    private fun updateBookmarkButtonState() {
        val pageNum = currentPageIndex + 1
        val isBookmarked = bookmarksList.contains(pageNum)

        if (isBookmarked) {
            binding.btnToggleBookmark.setImageResource(R.drawable.ic_bookmark)
            binding.btnToggleBookmark.setColorFilter(ContextCompat.getColor(this, R.color.primary))
        } else {
            binding.btnToggleBookmark.setImageResource(R.drawable.ic_bookmark_border)
            val typedValue = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.textColorPrimary, typedValue, true)
            binding.btnToggleBookmark.setColorFilter(typedValue.data)
        }
    }

    private fun showJumpToPageDialog() {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "1 - $totalPagesCount"
            setText("${currentPageIndex + 1}")
            setSelection(text.length)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Go to Page")
            .setMessage("Enter page number (1 to $totalPagesCount):")
            .setView(input)
            .setPositiveButton("Go") { _, _ ->
                val requested = input.text.toString().trim().toIntOrNull()
                if (requested != null && requested in 1..totalPagesCount) {
                    navigateToPage(requested - 1)
                } else {
                    Toast.makeText(this, "Please enter a valid page number", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showBookmarksListDialog() {
        if (bookmarksList.isEmpty()) {
            MaterialAlertDialogBuilder(this)
                .setTitle("Bookmarks")
                .setMessage("No pages bookmarked yet in this document.\nTap the bookmark icon in the top toolbar to bookmark any page.")
                .setPositiveButton("OK", null)
                .show()
            return
        }

        val sortedBookmarks = bookmarksList.sorted()
        val items = sortedBookmarks.map { "Page $it" }.toTypedArray()

        MaterialAlertDialogBuilder(this)
            .setTitle("Bookmarked Pages (${sortedBookmarks.size})")
            .setItems(items) { _, which ->
                val targetPage = sortedBookmarks[which]
                navigateToPage(targetPage - 1)
            }
            .setNeutralButton("Clear All") { _, _ ->
                bookmarksList.clear()
                updateBookmarkButtonState()
                saveBookmarksToDb()
                Toast.makeText(this, "All bookmarks cleared", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun performSearch() {
        val query = binding.etSearchQuery.text.toString().trim()
        if (query.isBlank()) {
            Toast.makeText(this, "Enter text to search", Toast.LENGTH_SHORT).show()
            return
        }

        val file = pdfFile ?: return
        binding.tvSearchResultMessage.visibility = View.VISIBLE
        binding.tvSearchResultMessage.text = "Searching \"$query\" across $totalPagesCount pages..."
        binding.cgSearchMatchPages.removeAllViews()
        binding.hsvSearchMatches.visibility = View.GONE

        lifecycleScope.launch {
            when (val outcome = PdfTextSearchHelper.searchKeyword(file, query)) {
                is PdfSearchOutcome.Matches -> {
                    binding.tvSearchResultMessage.text = "Found \"${outcome.query}\" on page(s): (tap to jump)"
                    binding.hsvSearchMatches.visibility = View.VISIBLE
                    for (page in outcome.pages) {
                        val chip = Chip(this@PdfReaderActivity).apply {
                            text = "Page $page"
                            isClickable = true
                            isCheckable = false
                            setOnClickListener {
                                navigateToPage(page - 1)
                            }
                        }
                        binding.cgSearchMatchPages.addView(chip)
                    }
                }
                is PdfSearchOutcome.NoMatches -> {
                    binding.tvSearchResultMessage.text = "No matches found for \"${outcome.query}\"."
                }
                is PdfSearchOutcome.ScannedOrNoText -> {
                    binding.tvSearchResultMessage.text =
                        "ℹ️ This document appears to be a scanned PDF or contains no extractable text layer. You can navigate using page numbers or bookmarks."
                }
            }
        }
    }

    private fun persistLastReadProgress() {
        val id = materialId ?: return
        val pageNum = currentPageIndex + 1
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getInstance(applicationContext)
            db.studyMaterialDao().updateProgress(id, pageNum, System.currentTimeMillis())
        }
    }

    private fun saveBookmarksToDb() {
        val id = materialId ?: return
        val bookmarksStr = bookmarksList.sorted().joinToString(",")
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getInstance(applicationContext)
            db.studyMaterialDao().updateBookmarks(id, bookmarksStr)
        }
    }

    private fun openInExternalPdfApp() {
        val file = pdfFile ?: return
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
                setDataAndType(contentUri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Open PDF with..."))
        } catch (e: Exception) {
            Toast.makeText(this, "No external app found to open PDF", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onStop() {
        super.onStop()
        persistLastReadProgress()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            currentRendererPage?.close()
            pdfRenderer?.close()
            pfd?.close()
            currentBitmap?.let {
                if (!it.isRecycled) it.recycle()
            }
            currentBitmap = null
        } catch (_: Exception) {}
    }

    companion object {
        const val EXTRA_MATERIAL_ID = "extra_material_id"

        fun start(context: Context, materialId: String) {
            val intent = Intent(context, PdfReaderActivity::class.java).apply {
                putExtra(EXTRA_MATERIAL_ID, materialId)
            }
            context.startActivity(intent)
        }
    }
}
