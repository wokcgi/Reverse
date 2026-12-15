package com.example.reverse

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.reverse.databinding.ActivityAuthorBinding

class AuthorActivity : AppCompatActivity() {

    private var _binding: ActivityAuthorBinding? = null
    private val binding get() = _binding!!

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityAuthorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.backButton.setOnClickListener {
            finish()
        }
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}