package com.tit.nimonsapp.ui.map

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.tit.nimonsapp.data.repository.MarkedLocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MarkLocationViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val repo = MarkedLocationRepository(application)

    val saveSuccess = MutableLiveData(false)
    val isLoading = MutableLiveData(false)
    val errorMessage = MutableLiveData<String?>()

    fun save(
        lat: Double,
        lng: Double,
        name: String,
        description: String,
        photos: List<Uri>,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            isLoading.postValue(true)
            runCatching {
                repo.create(name, description, lat, lng, photos)
            }.onSuccess {
                saveSuccess.postValue(true)
            }.onFailure { e ->
                errorMessage.postValue(e.message ?: "Failed to save location")
            }
            isLoading.postValue(false)
        }
    }

    fun update(
        locationId: Long,
        lat: Double,
        lng: Double,
        name: String,
        description: String,
        newPhotos: List<Uri>,
        deletePhotoIds: List<Long> = emptyList(),
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            isLoading.postValue(true)
            runCatching {
                val existing = repo.getById(locationId) ?: error("Location not found")
                repo.update(
                    existing.copy(name = name, description = description, latitude = lat, longitude = lng),
                    newPhotos,
                    deletePhotoIds,
                )
            }.onSuccess {
                saveSuccess.postValue(true)
            }.onFailure { e ->
                errorMessage.postValue(e.message ?: "Failed to update location")
            }
            isLoading.postValue(false)
        }
    }
}
