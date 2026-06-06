package com.tit.nimonsapp.model

data class LocationHistory(
    val id: Long = 0,
    val latitude: Double,
    val longitude: Double,
    val recordedAt: Long,
) {
    companion object {
        const val TABLE = "location_history"
        const val ID = "id"
        const val LATITUDE = "latitude"
        const val LONGITUDE = "longitude"
        const val RECORDED_AT = "recorded_at"
    }
}
