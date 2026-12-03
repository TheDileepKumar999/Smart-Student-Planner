package com.dileepkumar.smartstudentplanner.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.databinding.FragmentAboutStudenfyBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class AboutStudenfyFragment : Fragment() {

    private var _binding: FragmentAboutStudenfyBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAboutStudenfyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupAppDetails()
        setupListeners()
    }

    private fun setupAppDetails() {
        val appVersion = getAppVersion(requireContext())
        binding.tvAppVersionBadge.text = "Version $appVersion • Offline First"
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.cardPrivacyPolicy.setOnClickListener {
            showPrivacyPolicyDialog()
        }

        binding.btnEmailSupport.setOnClickListener {
            sendSupportEmail()
        }

        binding.btnShareApp.setOnClickListener {
            shareStudenfyApp()
        }
    }

    private fun showPrivacyPolicyDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.privacy_policy)
            .setMessage(
                "Studenfy Privacy Policy\n\n" +
                "1. 100% Offline & Private: All your subjects, timetable slots, attendance records, study routines, focus timer alarms, and uploaded documents are stored strictly and securely on your device inside an app-private Room SQLite database.\n\n" +
                "2. Zero External Tracking: Studenfy does not collect personal analytics, device identifiers, or tracking tokens. No telemetry or usage data is transmitted.\n\n" +
                "3. Document Safety: Your study materials (PDF and Word DOCX files) are copied into app-private internal storage and are never uploaded to any third-party server without your explicit command.\n\n" +
                "4. Full Data Control: You can export and import complete database backups at any time via Android's Storage Access Framework.\n\n" +
                "5. Permissions: Notifications and alarms are used exclusively for class timetable reminders and study alarms.\n\n" +
                "No ads • No data selling • 100% Offline-First."
            )
            .setPositiveButton("Close", null)
            .show()
    }

    private fun sendSupportEmail() {
        val appVersion = getAppVersion(requireContext())
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:dileepkumar.developer@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, "Studenfy Support & Feedback (v$appVersion)")
            putExtra(
                Intent.EXTRA_TEXT,
                "Hello Dileep,\n\nI am writing to share feedback / query regarding Studenfy:\n\n[Write your message here]\n\n---\nApp: Studenfy v$appVersion\nDevice: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})"
            )
        }

        try {
            startActivity(Intent.createChooser(intent, "Send Email Support via"))
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "No email application found on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun shareStudenfyApp() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Studenfy — Smart Student Planner")
            putExtra(
                Intent.EXTRA_TEXT,
                "Plan. Learn. Achieve. 🎓\n\nCheck out Studenfy — Smart Student Planner for college & school students! Manage timetable, track attendance, set customized study routines, and read study notes offline.\n\nCreated with care by Dileep Kumar."
            )
        }

        try {
            startActivity(Intent.createChooser(shareIntent, "Share Studenfy via"))
        } catch (_: Exception) {}
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        fun getAppVersion(context: Context): String {
            return try {
                val packageInfo: PackageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0)
                }
                packageInfo.versionName ?: "1.0.0"
            } catch (e: Exception) {
                "1.0.0"
            }
        }
    }
}
