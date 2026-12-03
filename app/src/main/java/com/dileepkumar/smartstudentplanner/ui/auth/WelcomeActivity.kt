package com.dileepkumar.smartstudentplanner.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.dileepkumar.smartstudentplanner.MainActivity
import com.dileepkumar.smartstudentplanner.StudenfyApplication
import com.dileepkumar.smartstudentplanner.databinding.ActivityWelcomeBinding
import com.dileepkumar.smartstudentplanner.viewmodel.AuthState
import com.dileepkumar.smartstudentplanner.viewmodel.AuthViewModel
import com.dileepkumar.smartstudentplanner.viewmodel.ViewModelFactory

class WelcomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWelcomeBinding
    private val authViewModel: AuthViewModel by viewModels {
        ViewModelFactory(application as StudenfyApplication)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWelcomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.updatePadding(top = insets.top, bottom = insets.bottom)
            windowInsets
        }

        binding.btnLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
        }

        binding.btnSignUp.setOnClickListener {
            startActivity(Intent(this, SignUpActivity::class.java))
        }

        binding.btnGuestMode.setOnClickListener {
            authViewModel.continueAsGuest()
        }

        authViewModel.authState.observe(this) { state ->
            if (state is AuthState.Success) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
        }
    }
}
