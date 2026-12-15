package com.example.reverse.ui.auth

data class AuthUiState(
    val loading: Boolean = false,

    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,

    val dialogTitle: String? = null,
    val dialogMessage: String? = null,
    val dialogType: String? = null,

    val navigateToMain: Boolean = false,
    val navigateToLogin: Boolean = false
)