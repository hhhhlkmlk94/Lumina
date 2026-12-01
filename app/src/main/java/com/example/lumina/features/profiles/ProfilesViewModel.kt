package com.example.lumina.features.profiles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lumina.core.ProfileManager
import com.example.lumina.core.ProfileRepository
import com.example.lumina.core.database.Profile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the [ProfilesScreen].
 *
 * Manages the list of user profiles and handles operations like creating,
 * deleting, and switching the active profile.
 */
@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val profileManager: ProfileManager
) : ViewModel() {

    val profiles: Flow<List<Profile>> = profileRepository.getProfiles()

    val currentProfileId: Flow<String?> = profileManager.getCurrentProfileId()

    fun createProfile(name: String) {
        viewModelScope.launch {
            val newProfile = profileRepository.createProfile(name.trim())
            profileManager.setCurrentProfile(newProfile.id)
        }
    }

    fun updateProfile(profile: Profile) {
        viewModelScope.launch {
            profileRepository.updateProfile(profile)
        }
    }

    /**
     * Deletes [profile] unless it is the last remaining profile.
     * If deleting the currently active profile, switches to another profile first.
     */
    fun deleteProfile(profile: Profile, onCannotDeleteLast: () -> Unit = {}) {
        viewModelScope.launch {
            val allProfiles = profileRepository.getProfiles().first()
            if (allProfiles.size <= 1) {
                onCannotDeleteLast()
                return@launch
            }
            val currentId = profileManager.getCurrentProfileId().first()
            if (profile.id == currentId) {
                val fallback = allProfiles.firstOrNull { it.id != profile.id }
                if (fallback != null) {
                    profileManager.setCurrentProfile(fallback.id)
                }
            }
            profileRepository.deleteProfile(profile)
        }
    }

    fun switchProfile(profileId: String) {
        viewModelScope.launch {
            profileManager.setCurrentProfile(profileId)
        }
    }
}
