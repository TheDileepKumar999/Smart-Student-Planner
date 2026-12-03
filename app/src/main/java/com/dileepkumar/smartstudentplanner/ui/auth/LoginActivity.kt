package com.dileepkumar.smartstudentplanner.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.dileepkumar.smartstudentplanner.MainActivity
import com.dileepkumar.smartstudentplanner.R
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.databinding.ActivityLoginBinding
import com.dileepkumar.smartstudentplanner.viewmodel.AuthState
import com.dileepkumar.smartstudentplanner.viewmodel.AuthViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authViewModel: AuthViewModel by viewModels {
        ViewModelFactory(application as StudenfyApplication)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(top = insets.top, bottom = insets.bottom)
            windowInsets
        }

        binding.btnBack.setOnClickListener { finish() }

        binding.tvGoToSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
            finish()
        }

        binding.btnSubmitLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val pass = binding.etPassword.text.toString().trim()
            authViewModel.login(email, pass)
        }

        binding.tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }

        authViewModel.authState.observe(this) { state ->
            when (state) {
                is AuthState.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSubmitLogin.isEnabled = false
                }
                is AuthState.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmitLogin.isEnabled = true
                    val intent = Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(intent)
                    finish()
                }
                is AuthState.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmitLogin.isEnabled = true
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                is AuthState.Idle -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSubmitLogin.isEnabled = true
                }
            }
        }
    }

    private fun showForgotPasswordDialog() {
        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(50, 20, 50, 10)
        }

        val emailInput = EditText(this).apply {
            hint = getString(R.string.email_hint)
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setText(binding.etEmail.text.toString())
        }
        val newPasswordInput = EditText(this).apply {
            hint = "Enter New Password"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        layout.addView(emailInput)
        layout.addView(newPasswordInput)

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.forgot_password)
            .setMessage("Enter your registered email and your new password to reset it:")
            .setView(layout)
            .setPositiveButton(R.string.reset_password) { _, _ ->
                val email = emailInput.text.toString().trim()
                val newPass = newPasswordInput.text.toString().trim()
                if (newPass.length < 6) {
                    Toast.makeText(this, "New password must be at least 6 characters.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                authViewModel.resetPassword(email, newPass) { success, msg ->
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
