package com.tit.nimonsapp.data.repository

import android.content.Context
import android.net.Uri
import com.tit.nimonsapp.model.LocationPhoto
import com.tit.nimonsapp.model.MarkedLocation
import com.tit.nimonsapp.model.database
import java.io.File
import java.time.Instant

class MarkedLocationRepository(
    private val context: Context,
) {
    private val photoDir: File
        get() = File(context.filesDir, "location_photos").also { it.mkdirs() }

    // ==============================
    // MarkedLocation
    // ==============================

    fun getAll(): List<MarkedLocation> = context.database.getAllMarkedLocations()

    fun getById(id: Long): MarkedLocation? = context.database.getMarkedLocationById(id)

    fun create(
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoUris: List<Uri> = emptyList(),
    ): MarkedLocation {
        val now = Instant.now().toString()
        val location =
            MarkedLocation(
                name = name,
                description = description,
                latitude = latitude,
                longitude = longitude,
                createdAt = now,
                updatedAt = now,
            )

        val id = context.database.insertMarkedLocation(location)
        val savedLocation = location.copy(id = id)

        photoUris.forEach { uri ->
            val filePath = savePhotoToFilesystem(uri)
            context.database.insertLocationPhoto(
                LocationPhoto(locationId = id, filePath = filePath),
            )
        }

        return savedLocation
    }

    fun update(
        location: MarkedLocation,
        newPhotoUris: List<Uri> = emptyList(),
        deletePhotoIds: List<Long> = emptyList(),
    ) {
        val updated = location.copy(updatedAt = Instant.now().toString())
        context.database.updateMarkedLocation(updated)

        deletePhotoIds.forEach { photoId ->
            deletePhoto(photoId)
        }

        val locationId = location.id ?: return
        newPhotoUris.forEach { uri ->
            val filePath = savePhotoToFilesystem(uri)
            context.database.insertLocationPhoto(
                LocationPhoto(locationId = locationId, filePath = filePath),
            )
        }
    }

    fun delete(id: Long) {
        val filePaths = context.database.deletePhotosByLocationId(id)
        filePaths.forEach { path -> File(path).delete() }
        context.database.deleteMarkedLocation(id)
    }

    // ==============================
    // LocationPhoto
    // ==============================

    fun getPhotos(locationId: Long): List<LocationPhoto> =
        context.database.getPhotosByLocationId(locationId)

    fun deletePhoto(photoId: Long) {
        val photos = context.database.getPhotosByLocationId(photoId)
        photos.forEach { File(it.filePath).delete() }
        context.database.deletePhotosByLocationId(photoId)
    }

    // ==============================
    // Filesystem
    // ==============================

    fun savePhotoToFilesystem(uri: Uri): String {
        val fileName = "${System.currentTimeMillis()}.jpg"
        val destFile = File(photoDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        return destFile.absolutePath
    }
}
