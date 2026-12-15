package com.example.reverse.ui.profile

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.reverse.data.repository.AvatarRepository
import com.example.reverse.data.repository.ProfileData
import com.example.reverse.data.repository.ProfileRepository

class ProfileViewModel(application: Application) :
    AndroidViewModel(application) {

    private val repository = ProfileRepository(application)
    private val avatarRepository = AvatarRepository(application)

    private val _profileData = MutableLiveData<ProfileData>()
    val profileData: LiveData<ProfileData> = _profileData

    private val _saveResult = MutableLiveData<Pair<Boolean, String>>()
    val saveResult: LiveData<Pair<Boolean, String>> = _saveResult

    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error

    private val _weeklyReminderEnabled = MutableLiveData<Boolean>()
    val weeklyReminderEnabled: LiveData<Boolean> = _weeklyReminderEnabled

    private val _selectedTheme = MutableLiveData<String>()
    val selectedTheme: LiveData<String> = _selectedTheme

    private val _avatarUpdated = MutableLiveData<Boolean>()
    val avatarUpdated: LiveData<Boolean> = _avatarUpdated

    private val _avatarDeleted = MutableLiveData<Boolean>()
    val avatarDeleted: LiveData<Boolean> = _avatarDeleted

    private val _avatarError = MutableLiveData<String>()
    val avatarError: LiveData<String> = _avatarError

    // загружает данные профиля
    fun loadProfile() {
        repository.loadProfile(
            onSuccess = { data ->
                _profileData.postValue(data)
            },
            onError = { message ->
                Log.e("REVERSE_PROFILE", message)
                _error.postValue(message)
            }
        )
    }

    // сохраняет имя пользователя
    fun saveProfileName(name: String) {
        repository.saveProfileName(name) { success, message ->
            _saveResult.postValue(success to message)
        }
    }

    // выполняет вспомогательную операцию loadsettings
    fun loadSettings() {
        _weeklyReminderEnabled.value =
            repository.isWeeklyReminderEnabled()

        _selectedTheme.value =
            repository.getCurrentTheme()
    }

    // сохраняет состояние еженедельного напоминания
    fun setWeeklyReminderEnabled(enabled: Boolean) {
        repository.setWeeklyReminderEnabled(enabled)
        _weeklyReminderEnabled.value = enabled
    }

    // сохраняет выбранную тему оформления
    fun saveTheme(theme: String) {
        repository.saveTheme(theme)
        _selectedTheme.value = theme
    }

    // выполняет вспомогательную операцию saveavatar
    fun saveAvatar(uri: Uri, isGuest: Boolean) {
        avatarRepository.saveAvatarLocally(
            uri = uri,
            onSuccess = { photoFile ->
                _avatarUpdated.postValue(true)

                if (!isGuest) {
                    avatarRepository.uploadAvatar(photoFile) { message ->
                        _avatarError.postValue(message)
                    }
                }
            },
            onError = { message ->
                _avatarError.postValue(message)
            }
        )
    }

    // загружает фотографию профиля с сервера
    fun downloadAvatar() {
        avatarRepository.downloadAvatar {
            _avatarUpdated.postValue(true)
        }
    }

    // удаляет фотографию профиля
    fun deleteAvatar(isGuest: Boolean) {
        if (isGuest) {
            avatarRepository.deleteAvatarLocally()
            _avatarDeleted.value = true
            return
        }

        avatarRepository.deleteAvatar(
            onSuccess = {
                _avatarDeleted.postValue(true)
            },
            onError = { message ->
                _avatarError.postValue(message)
            }
        )
    }

    fun resetAvatarDeleted() {
        _avatarDeleted.value = false
    }

    // выполняет вспомогательную операцию logout
    fun logout() {
        repository.logout()
    }
}