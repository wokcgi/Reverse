package com.example.reverse

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.example.reverse.databinding.ActivityAvatarCropBinding

class AvatarCropActivity : AppCompatActivity() {

    private var _binding: ActivityAvatarCropBinding? = null
    private val binding get() = _binding!!

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityAvatarCropBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val imageUri = intent.getStringExtra("image_uri")

        if (imageUri.isNullOrEmpty()) {
            Toast.makeText(
                this,
                "Не удалось открыть фотографию",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        val options = CropImageOptions(
            cropShape = CropImageView.CropShape.OVAL,
            guidelines = CropImageView.Guidelines.ON,
            fixAspectRatio = true,
            aspectRatioX = 1,
            aspectRatioY = 1,
            multiTouchEnabled = true,
            autoZoomEnabled = true,
            showCropOverlay = true,
            allowRotation = true,
            allowFlipping = false,
            outputCompressFormat = Bitmap.CompressFormat.JPEG,
            outputCompressQuality = 95
        )

        binding.cropImageView.setImageCropOptions(options)
        binding.cropImageView.setImageUriAsync(Uri.parse(imageUri))

        binding.btnCropDone.setOnClickListener {
            saveCroppedPhoto()
        }

        binding.btnCropCancel.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    // сохраняет обрезанную фотографию
    private fun saveCroppedPhoto() {
        try {
            val croppedBitmap = binding.cropImageView.getCroppedImage()

            if (croppedBitmap == null) {
                Toast.makeText(
                    this,
                    "Не удалось обрезать фотографию",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            val outputFile = java.io.File(
                cacheDir,
                "avatar_cropped.jpg"
            )

            outputFile.outputStream().use { output ->
                croppedBitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    95,
                    output
                )
            }

            val resultIntent = android.content.Intent().apply {
                putExtra(
                    "cropped_photo_path",
                    outputFile.absolutePath
                )
            }

            setResult(RESULT_OK, resultIntent)
            finish()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Ошибка обработки фотографии: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}