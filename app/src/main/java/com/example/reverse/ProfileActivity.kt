package com.example.reverse

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.reverse.databinding.ActivityProfileBinding
import com.example.reverse.ui.profile.ProfileViewModel
import java.io.File

class ProfileActivity : AppCompatActivity() {

    private var _binding: ActivityProfileBinding? = null
    private val binding get() = _binding!!

    private val viewModel: ProfileViewModel by viewModels()

    private val preferencesName = "reverse_profile"

    private var isGuest = false
    private var cameraPhotoUri: Uri? = null

    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                enableWeeklyReminder()
            } else {
                setReminderSwitchState(false)
            }
        }

    private val galleryLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {
                openCropEditor(uri)
            }
        }

    private val cropLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {
                val path = result.data?.getStringExtra("cropped_photo_path")

                if (!path.isNullOrEmpty()) {
                    savePhoto(Uri.fromFile(File(path)))
                }
            }
        }

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->

            if (success && cameraPhotoUri != null) {
                openCropEditor(cameraPhotoUri!!)
            }
        }

    // инициализирует экран и его компоненты
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        _binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        isGuest = getSharedPreferences(
            preferencesName,
            MODE_PRIVATE
        ).getBoolean("guest_mode", false)

        setupObservers()
        setupReminderSwitchListener()
        setupThemeListener()

        viewModel.loadSettings()

        binding.profileAvatar.setOnClickListener {
            showPhotoOptions()
        }

        loadProfilePhoto()

        binding.profileBack.setOnClickListener {
            finish()
        }

        if (isGuest) {

            showGuestProfile()

            binding.logoutButton.text = "Войти в аккаунт"
            binding.logoutButton.setTextColor(
                getColor(R.color.purple_light)
            )

            binding.logoutButton.setOnClickListener {
                startActivity(
                    Intent(this, LoginActivity::class.java)
                )
            }

        } else {

            viewModel.downloadAvatar()
            viewModel.loadProfile()

            binding.logoutButton.text = "Выйти из аккаунта"
            binding.logoutButton.setTextColor(
                android.graphics.Color.parseColor("#FF8A8A")
            )

            binding.logoutButton.setOnClickListener {
                showLogoutConfirmation()
            }

            binding.saveProfile.setOnClickListener {
                saveProfile()
            }

            binding.premiumButton.setOnClickListener {
                showPremium()
            }

            binding.aboutButton.setOnClickListener {
                showAbout()
            }
        }
    }

    // подписывается на изменения данных профиля
    private fun setupObservers() {

        viewModel.profileData.observe(this) { data ->

            if (!binding.profileName.hasFocus()) {
                binding.profileName.setText(data.name)
            }

            binding.profileEmail.setText(data.email)
            binding.profileEmail.isEnabled = false

            updateProfileHeader(data.name, data.email)

            binding.profileChecks.text = data.checksCount.toString()
            binding.profileApps.text = data.appsCount.toString()
        }

        viewModel.saveResult.observe(this) { result ->

            val (success, message) = result

            if (success) {

                val name = binding.profileName.text.toString().trim()
                val email = binding.profileEmail.text.toString()

                updateProfileHeader(name, email)

                AlertDialog.Builder(this)
                    .setTitle("Профиль сохранён")
                    .setMessage(message)
                    .setPositiveButton("Понятно", null)
                    .show()

            } else {

                AlertDialog.Builder(this)
                    .setTitle("Ошибка")
                    .setMessage(message)
                    .setPositiveButton("Понятно", null)
                    .show()
            }
        }

        viewModel.error.observe(this) { message ->

            if (message == "Пользователь не авторизован") {

                startActivity(
                    Intent(this, LoginActivity::class.java)
                )
                finish()

            } else {

                Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        viewModel.weeklyReminderEnabled.observe(this) { enabled ->
            setReminderSwitchState(enabled)
        }

        viewModel.selectedTheme.observe(this) { theme ->

            binding.themeRadioGroup.setOnCheckedChangeListener(null)

            binding.darkThemeRadio.isChecked =
                theme == ThemeManager.DARK

            binding.lightThemeRadio.isChecked =
                theme == ThemeManager.LIGHT

            setupThemeListener()
        }

        viewModel.avatarUpdated.observe(this) { updated ->
            if (updated == true) {
                loadProfilePhoto()
            }
        }

        viewModel.avatarDeleted.observe(this) { deleted ->
            if (deleted == true) {

                viewModel.resetAvatarDeleted()

                loadProfilePhoto()

                AlertDialog.Builder(this)
                    .setTitle("Фотография удалена")
                    .setMessage("Фотография профиля успешно удалена.")
                    .setPositiveButton("Понятно", null)
                    .show()
            }
        }

        viewModel.avatarError.observe(this) { message ->
            showAvatarError(message)
        }
    }

    // отображает упрощённый профиль гостя
    private fun showGuestProfile() {

        binding.guestMessage.visibility = View.VISIBLE
        binding.profileAccountCard.visibility = View.GONE
        binding.profileStatisticsTitle.visibility = View.GONE
        binding.profileStatisticsBlock.visibility = View.GONE
        binding.profilePersonalTitle.visibility = View.GONE
        binding.profilePersonalBlock.visibility = View.GONE
        binding.profileAdditionalTitle.visibility = View.GONE
        binding.premiumButton.visibility = View.GONE
        binding.aboutButton.visibility = View.GONE
        binding.profileFooter.visibility = View.GONE
    }

    // проверяет и сохраняет данные профиля
    private fun saveProfile() {

        val name = binding.profileName.text.toString().trim()

        binding.profileName.error = null

        if (name.isEmpty()) {
            binding.profileName.error = "Введите имя"
            binding.profileName.requestFocus()
            return
        }

        viewModel.saveProfileName(name)
    }

    // обновляет заголовок профиля
    private fun updateProfileHeader(name: String, email: String) {

        binding.profileNameTitle.text = name

        binding.profileEmailTitle.text =
            if (email.isEmpty()) {
                "Электронная почта не указана"
            } else {
                email
            }
    }

    // запрашивает подтверждение выхода из аккаунта
    private fun showLogoutConfirmation() {

        AlertDialog.Builder(this)
            .setTitle("Выход из аккаунта")
            .setMessage("Вы действительно хотите выйти из своего аккаунта?")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Выйти") { _, _ ->

                viewModel.logout()

                val intent = Intent(this, LoginActivity::class.java)

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
                finish()
            }
            .show()
    }

    // показывает информацию о premium-функциях
    private fun showPremium() {

        AlertDialog.Builder(this)
            .setTitle("REVERSE Premium")
            .setMessage(
                "В Premium планируется добавить:\n\n" +
                        "• Расширенный анализ приватности\n" +
                        "• Подробную оценку рисков\n" +
                        "• Дополнительную статистику\n" +
                        "• Расширенную историю проверок\n\n" +
                        "Функция находится в разработке."
            )
            .setPositiveButton("Понятно", null)
            .show()
    }

    // показывает информацию о приложении
    private fun showAbout() {

        AlertDialog.Builder(this)
            .setTitle("О приложении REVERSE")
            .setMessage(
                "REVERSE — приложение для анализа " +
                        "цифровой приватности.\n\n" +
                        "Оно помогает изучать разрешения " +
                        "установленных приложений, оценивать " +
                        "потенциальные риски и следить за " +
                        "состоянием конфиденциальности.\n\n" +
                        "Версия: 1.0"
            )
            .setPositiveButton("Закрыть", null)
            .show()
    }

    // показывает доступные действия с фотографией
    private fun showPhotoOptions() {

        val photoFile = File(filesDir, "avatar.jpg")
        val hasPhoto = photoFile.exists()

        val options = if (hasPhoto) {
            arrayOf(
                "Выбрать из галереи",
                "Сделать фото",
                "Удалить фотографию"
            )
        } else {
            arrayOf(
                "Выбрать из галереи",
                "Сделать фото"
            )
        }

        AlertDialog.Builder(this)
            .setTitle("Фотография профиля")
            .setItems(options) { _, position ->

                when (position) {
                    0 -> openGallery()
                    1 -> openCamera()
                    2 -> showDeletePhotoConfirmation()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    // запрашивает подтверждение удаления фотографии
    private fun showDeletePhotoConfirmation() {

        AlertDialog.Builder(this)
            .setTitle("Удалить фотографию?")
            .setMessage("Вы действительно хотите удалить фотографию профиля?")
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Удалить") { _, _ ->
                viewModel.deleteAvatar(isGuest)
            }
            .show()
    }

    // открывает редактор обрезки фотографии
    private fun openCropEditor(uri: Uri) {

        val intent = Intent(this, AvatarCropActivity::class.java)
        intent.putExtra("image_uri", uri.toString())

        cropLauncher.launch(intent)
    }

    // открывает выбор фотографии из галереи
    private fun openGallery() {
        galleryLauncher.launch("image/*")
    }

    // запускает камеру для создания фотографии
    private fun openCamera() {

        try {

            val photoFile = File(cacheDir, "avatar_camera.jpg")

            if (photoFile.exists()) {
                photoFile.delete()
            }

            cameraPhotoUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )

            cameraLauncher.launch(cameraPhotoUri!!)

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Не удалось открыть камеру",
                Toast.LENGTH_SHORT
            ).show()

            Log.e(
                "REVERSE_PROFILE",
                "Ошибка открытия камеры",
                e
            )
        }
    }

    // передаёт фотографию для сохранения
    private fun savePhoto(uri: Uri) {
        viewModel.saveAvatar(uri, isGuest)
    }

    // показывает ошибку работы с фотографией
    private fun showAvatarError(message: String) {

        if (isFinishing || isDestroyed) return

        AlertDialog.Builder(this)
            .setMessage(message)
            .setPositiveButton("ОК", null)
            .show()
    }

    // загружает локальную фотографию в интерфейс
    private fun loadProfilePhoto() {

        val photoFile = File(filesDir, "avatar.jpg")

        if (photoFile.exists()) {

            val bitmap = BitmapFactory.decodeFile(
                photoFile.absolutePath
            )

            if (bitmap != null) {

                binding.profileAvatar.setImageBitmap(bitmap)

            } else {

                binding.profileAvatar.setImageResource(
                    android.R.drawable.ic_menu_camera
                )
            }

        } else {

            binding.profileAvatar.setImageResource(
                android.R.drawable.ic_menu_camera
            )
        }
    }

    // настраивает переключатель напоминаний
    private fun setupReminderSwitchListener() {

        binding.weeklyReminderSwitch.setOnCheckedChangeListener { _, checked ->

            if (checked) {

                if (Build.VERSION.SDK_INT >= 33) {

                    if (
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                    ) {

                        enableWeeklyReminder()

                    } else {

                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    }

                } else {

                    enableWeeklyReminder()
                }

            } else {

                viewModel.setWeeklyReminderEnabled(false)
            }
        }
    }

    // включает еженедельное напоминание
    private fun enableWeeklyReminder() {

        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            setReminderSwitchState(false)
            return
        }

        viewModel.setWeeklyReminderEnabled(true)
        setReminderSwitchState(true)
    }

    // обновляет состояние переключателя напоминаний
    private fun setReminderSwitchState(enabled: Boolean) {

        binding.weeklyReminderSwitch.setOnCheckedChangeListener(null)
        binding.weeklyReminderSwitch.isChecked = enabled
        setupReminderSwitchListener()
    }

    // настраивает переключение темы оформления
    private fun setupThemeListener() {

        binding.themeRadioGroup.setOnCheckedChangeListener { _, checkedId ->

            when (checkedId) {

                R.id.darkThemeRadio -> {
                    viewModel.saveTheme(ThemeManager.DARK)
                }

                R.id.lightThemeRadio -> {
                    viewModel.saveTheme(ThemeManager.LIGHT)
                }
            }
        }
    }

    // освобождает ресурсы экрана
    override fun onDestroy() {
        super.onDestroy()
        _binding = null
    }
}