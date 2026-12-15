package com.example.reverse

import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.ui.auth.AuthViewModel

class AuthActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.state.observe(this) { state ->

            when {
                state.navigateToMain -> {
                    viewModel.clearNavigation()
                    openMain()
                }

                state.navigateToLogin -> {
                    viewModel.clearNavigation()
                    openLogin()
                }
            }
        }

        viewModel.checkSession()
    }

    // переходит на главный экран
    private fun openMain() {
        startActivity(
            Intent(this, MainActivity::class.java)
        )
        finish()
    }

    // открывает экран входа
    private fun openLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
        )
        finish()
    }
}