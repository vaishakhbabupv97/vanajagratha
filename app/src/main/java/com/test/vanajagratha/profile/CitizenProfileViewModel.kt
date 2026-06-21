package com.test.vanajagratha.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CitizenProfileViewModel(
    private val repository: CitizenProfileRepository
) : ViewModel() {

    val profile: StateFlow<CitizenProfile> = repository.profileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CitizenProfile()
        )

    fun saveProfile(email: String, mobile: String) {
        viewModelScope.launch {
            repository.saveProfile(email, mobile)
        }
    }

    fun updateEmail(email: String) {
        viewModelScope.launch {
            repository.updateEmail(email)
        }
    }

    fun updateMobile(mobile: String) {
        viewModelScope.launch {
            repository.updateMobile(mobile)
        }
    }

    fun clearProfile() {
        viewModelScope.launch {
            repository.clearProfile()
        }
    }
}

class CitizenProfileViewModelFactory(
    private val repository: CitizenProfileRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CitizenProfileViewModel::class.java)) {
            return CitizenProfileViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}