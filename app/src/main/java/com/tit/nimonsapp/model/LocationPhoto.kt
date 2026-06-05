package com.tit.nimonsapp.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LocationPhoto(
    val id: Long? = null,
    val locationId: Long,
    val filePath: String,
) : Parcelable {
    companion object {
        const val TABLE = "location_photos"
        const val ID = "id"
        const val LOCATION_ID = "location_id"
        const val FILE_PATH = "file_path"
    }
}
