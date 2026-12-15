package com.example.reverse

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.databinding.ActivityRegisterBinding
import com.example.reverse.ui.auth.AuthViewModel

class RegisterActivity : AppCompatActivity() {

    private var _binding: ActivityRegisterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
        observeViewModel()
    }

    // назначает обработчики действий пользователя
    private fun setupListeners() {
        binding.registerButton.setOnClickListener {
            viewModel.register(
                name = binding.registerName.text.toString().trim(),
                email = binding.registerEmail.text.toString().trim(),
                password = binding.registerPassword.text.toString(),
                confirmPassword = binding.registerPasswordConfirm.text.toString()
            )
        }

        binding.loginLink.setOnClickListener {
            finish()
        }
    }

    // подписывается на изменения состояния viewmodel
    private fun observeViewModel() {
        viewModel.state.observe(this) { state ->

            binding.registerButton.isEnabled = !state.loading

            binding.registerName.error = state.nameError
            binding.registerEmail.error = state.emailError
            binding.registerPassword.error = state.passwordError
            binding.registerPasswordConfirm.error =
                state.confirmPasswordError

            if (state.navigateToLogin) {
                viewModel.clearNavigation()
                openLoginScreen()
                return@observe
            }

            if (state.dialogTitle != null &&
                state.dialogMessage != null
            ) {
                viewModel.clearDialog()

                AlertDialog.Builder(this)
                    .setTitle(state.dialogTitle)
                    .setMessage(state.dialogMessage)
                    .setPositiveButton("Понятно") { _, _ ->
                        if (state.dialogType == "registered") {
                            openLoginScreen()
                        }
                    }
                    .setCancelable(state.dialogType != "registered")
                    .show()
            }
        }
    }

    // переходит на экран входа
    private fun openLoginScreen() {
        startActivity(
            Intent(this, LoginActivity::class.java)
        )
        finish()
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}