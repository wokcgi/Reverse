package com.example.reverse

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.databinding.ActivityLoginBinding
import com.example.reverse.ui.auth.AuthViewModel

class LoginActivity : AppCompatActivity() {

    private var _binding: ActivityLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()
    }

    // назначает обработчики действий пользователя
    private fun setupListeners() {
        binding.loginButton.setOnClickListener {
            viewModel.login(
                email = binding.loginEmail.text.toString().trim(),
                password = binding.loginPassword.text.toString()
            )
        }

        binding.forgotPasswordLink.setOnClickListener {
            viewModel.resetPassword(
                binding.loginEmail.text.toString().trim()
            )
        }

        binding.guestLoginLink.setOnClickListener {
            viewModel.loginAsGuest()
        }

        binding.registerLink.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }
    }

    // подписывается на изменения состояния viewmodel
    private fun observeViewModel() {
        viewModel.state.observe(this) { state ->

            binding.loginButton.isEnabled = !state.loading
            binding.loginEmail.error = state.emailError
            binding.loginPassword.error = state.passwordError

            if (state.navigateToMain) {
                viewModel.clearNavigation()
                openMainScreen()
                return@observe
            }

            if (state.dialogTitle != null &&
                state.dialogMessage != null
            ) {
                showStateDialog(
                    title = state.dialogTitle,
                    message = state.dialogMessage,
                    type = state.dialogType
                )
            }
        }
    }

    // выполняет вспомогательную операцию showstatedialog
    private fun showStateDialog(
        title: String,
        message: String,
        type: String?
    ) {
        viewModel.clearDialog()

        val builder = AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Понятно") { _, _ ->
                if (type == "sync") {
                    viewModel.continueAfterSyncError()
                }
            }

        if (type == "verification") {
            builder.setNegativeButton("Отправить письмо повторно") { _, _ ->
                viewModel.resendVerificationEmail()
            }
        }

        builder.show()
    }

    // переходит на главный экран
    private fun openMainScreen() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}