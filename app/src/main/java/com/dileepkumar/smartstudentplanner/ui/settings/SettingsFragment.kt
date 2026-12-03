package com.dileepkumar.smartstudentplanner.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.databinding.FragmentSettingsBinding
import com.dileepkumar.smartstudentplanner.notifications.NotificationScheduler
import com.dileepkumar.smartstudentplanner.utils.DateTimeUtils
import com.dileepkumar.smartstudentplanner.viewmodel.SettingsViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.util.Locale

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SettingsViewModel by viewModels {
        ViewModelFactory(requireActivity().application as StudenfyApplication)
    }

    // SAF Document creation for Export
    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri) { success, message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            }
        }
    }

    // SAF Document picker for Import
    private val importBackupLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Restore Backup")
                .setMessage("Do you want to merge this backup with your existing data, or completely replace current records?")
                .setPositiveButton("Merge") { _, _ ->
                    viewModel.importBackup(uri, replace = false) { success, message ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton("Replace All") { _, _ ->
                    viewModel.importBackup(uri, replace = true) { success, message ->
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                    }
                }
                .setNeutralButton("Cancel", null)
                .show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Theme observation & radio buttons
        viewModel.theme.observe(viewLifecycleOwner) { themeMode ->
            when (themeMode) {
                "LIGHT" -> binding.rbThemeLight.isChecked = true
                "DARK" -> binding.rbThemeDark.isChecked = true
                else -> binding.rbThemeSystem.isChecked = true
            }
        }

        binding.rgTheme.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbThemeLight -> viewModel.setTheme("LIGHT")
                R.id.rbThemeDark -> viewModel.setTheme("DARK")
                R.id.rbThemeSystem -> viewModel.setTheme("SYSTEM")
            }
        }

        // Daily briefing
        viewModel.dailyBriefingEnabled.observe(viewLifecycleOwner) { isEnabled ->
            binding.switchDailyBriefing.isChecked = isEnabled
        }

        binding.switchDailyBriefing.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setDailyBriefingEnabled(isChecked)
            if (isChecked) {
                NotificationScheduler.scheduleDailyBriefing(requireContext(), 20, 0)
            } else {
                NotificationScheduler.cancelDailyBriefing(requireContext())
            }
        }

        viewModel.dailyBriefingTime.observe(viewLifecycleOwner) { time24 ->
            val formatted = DateTimeUtils.formatTime12Hour(time24)
            binding.tvBriefingTime.text = "Reminder time: $formatted (tap to change)"
        }

        binding.tvBriefingTime.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(20)
                .setMinute(0)
                .setTitleText("Select Daily Briefing Time")
                .build()
            picker.addOnPositiveButtonClickListener {
                val formatted = String.format(Locale.US, "%02d:%02d", picker.hour, picker.minute)
                viewModel.setDailyBriefingTime(formatted)
                NotificationScheduler.scheduleDailyBriefing(requireContext(), picker.hour, picker.minute)
                Toast.makeText(requireContext(), "Daily briefing set to ${DateTimeUtils.formatTime12Hour(formatted)}", Toast.LENGTH_SHORT).show()
            }
            picker.show(parentFragmentManager, "BRIEFING_TIME_PICKER")
        }

        // Quiet hours
        viewModel.quietHoursEnabled.observe(viewLifecycleOwner) { isEnabled ->
            binding.switchQuietHours.isChecked = isEnabled
        }

        binding.switchQuietHours.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setQuietHours(isChecked, "22:00", "07:00")
        }

        // Data Verification / Sync
        viewModel.syncStatus.observe(viewLifecycleOwner) { status ->
            binding.tvSyncStatus.text = status
        }

        binding.btnTriggerSync.setOnClickListener {
            viewModel.verifyAndSyncData { success, message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }

        // Export and Import Backup
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.btnExportBackup.setOnClickListener {
            exportBackupLauncher.launch("Studenfy_Backup_${System.currentTimeMillis()}.json")
        }

        binding.btnImportBackup.setOnClickListener {
            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
        }

        // About Studenfy Section
        val appVersion = AboutStudenfyFragment.getAppVersion(requireContext())
        binding.tvSettingsVersionTag.text = "v$appVersion"

        val openAbout = View.OnClickListener {
            findNavController().navigate(R.id.navigation_about_studenfy)
        }
        binding.cardAboutStudenfy.setOnClickListener(openAbout)
        binding.layoutAboutAppHeader.setOnClickListener(openAbout)

        // Privacy Policy
        binding.layoutPrivacyPolicy.setOnClickListener {
            showPrivacyPolicyDialog()
        }

        // Contact & Support
        binding.layoutContactSupport.setOnClickListener {
            showContactSupportOptions()
        }
    }

    private fun showContactSupportOptions() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Contact & Support")
            .setMessage("Studenfy is created with care by Dileep Kumar.\n\nTagline: Plan. Learn. Achieve.\n\nWould you like to email support or share the app with friends?")
            .setPositiveButton("Email Support") { _, _ ->
                sendSupportEmail()
            }
            .setNegativeButton("Share App") { _, _ ->
                shareStudenfyApp()
            }
            .setNeutralButton("View Full About") { _, _ ->
                findNavController().navigate(R.id.navigation_about_studenfy)
            }
            .show()
    }

    private fun sendSupportEmail() {
        val appVersion = AboutStudenfyFragment.getAppVersion(requireContext())
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:dileepkumar.developer@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, "Studenfy Support & Feedback (v$appVersion)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Hello Dileep,\n\nI have a question / feedback about Studenfy:\n\n[Your message here]\n\n---\nApp: Studenfy v$appVersion\nDevice: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"
            )
        }
        try {
            startActivity(Intent.createChooser(intent, "Send Email Support via"))
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "No email application found on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareStudenfyApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Studenfy — Smart Student Planner")
            putExtra(
                Intent.EXTRA_TEXT,
                "Plan. Learn. Achieve. 🎓\n\nCheck out Studenfy — Smart Student Planner! Manage timetable, track attendance, and read study notes offline.\n\nCreated with care by Dileep Kumar."
            )
        }
        try {
            startActivity(Intent.createChooser(shareIntent, "Share Studenfy via"))
        } catch (_: Exception) {}
    }

    private fun showPrivacyPolicyDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.privacy_policy)
            .setMessage(
                "Studenfy Privacy Policy\n\n" +
                "1. 100% Offline & Private: All your subjects, timetable slots, attendance records, assignments, and study sessions are stored strictly and securely on your device inside a private SQLite database.\n\n" +
                "2. Zero External APIs: This application does not connect to any external third-party server, cloud API, or analytics tracker. Your personal academic information never leaves your phone.\n\n" +
                "3. Backup & Portability: You have full control over your data. You can export and import complete backups at any time via Android's Storage Access Framework.\n\n" +
                "4. Permissions: Notifications and alarms are used strictly to provide you with schedule reminders and study timer alerts.\n\n" +
                "No ads, no tracking, no external API keys required."
            )
            .setPositiveButton("Close", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
