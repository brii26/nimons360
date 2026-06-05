package com.tit.nimonsapp.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class MarkedLocation(
    val id: Long? = null,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val createdAt: String,
    val updatedAt: String,
) : Parcelable {
    companion object {
        const val TABLE = "marked_locations"
        const val ID = "id"
        const val NAME = "name"
        const val DESCRIPTION = "description"
        const val LATITUDE = "latitude"
        const val LONGITUDE = "longitude"
        const val CREATED_AT = "created_at"
        const val UPDATED_AT = "updated_at"
    }
}
