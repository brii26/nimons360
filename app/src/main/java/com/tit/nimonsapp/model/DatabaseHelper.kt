package com.tit.nimonsapp.model

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(
    context: Context,
) : SQLiteOpenHelper(context, "database_pinned.db", null, 3) {
    companion object {
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            if (instance == null) {
                instance = DatabaseHelper(context.applicationContext)
            }
            return instance!!
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ${PinnedFamily.TABLE_PINNED} (
                ${PinnedFamily.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${PinnedFamily.FAMILY_ID} INTEGER UNIQUE
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE ${MarkedLocation.TABLE} (
                ${MarkedLocation.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${MarkedLocation.NAME} TEXT NOT NULL,
                ${MarkedLocation.DESCRIPTION} TEXT NOT NULL DEFAULT '',
                ${MarkedLocation.LATITUDE} REAL NOT NULL,
                ${MarkedLocation.LONGITUDE} REAL NOT NULL,
                ${MarkedLocation.CREATED_AT} TEXT NOT NULL,
                ${MarkedLocation.UPDATED_AT} TEXT NOT NULL
            )
            """.trimIndent(),
        )

        db.execSQL(
            """
            CREATE TABLE ${LocationPhoto.TABLE} (
                ${LocationPhoto.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${LocationPhoto.LOCATION_ID} INTEGER NOT NULL,
                ${LocationPhoto.FILE_PATH} TEXT NOT NULL,
                FOREIGN KEY (${LocationPhoto.LOCATION_ID}) REFERENCES ${MarkedLocation.TABLE}(${MarkedLocation.ID})
            )
            """.trimIndent(),
        )

        db.execSQL(createLocationHistoryTable())
    }

    private fun createLocationHistoryTable() =
        """
        CREATE TABLE IF NOT EXISTS ${LocationHistory.TABLE} (
            ${LocationHistory.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
            ${LocationHistory.LATITUDE} REAL NOT NULL,
            ${LocationHistory.LONGITUDE} REAL NOT NULL,
            ${LocationHistory.RECORDED_AT} INTEGER NOT NULL
        )
        """.trimIndent()

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) {
        if (oldVersion < 3) {
            db.execSQL(createLocationHistoryTable())
        }
    }

    // ==============================
    // PinnedFamily
    // ==============================

    fun insertPinned(familyId: Int) {
        val db = writableDatabase
        val values =
            ContentValues().apply {
                put(PinnedFamily.FAMILY_ID, familyId)
            }
        db.insert(PinnedFamily.TABLE_PINNED, null, values)
    }

    fun getAllPinned(): List<PinnedFamily> {
        val db = readableDatabase
        val result = mutableListOf<PinnedFamily>()
        val cursor = db.rawQuery("SELECT * FROM ${PinnedFamily.TABLE_PINNED}", null)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(cursor.getColumnIndexOrThrow(PinnedFamily.ID))
            val familyId = cursor.getInt(cursor.getColumnIndexOrThrow(PinnedFamily.FAMILY_ID))
            result.add(PinnedFamily(id, familyId))
        }
        cursor.close()
        return result
    }

    fun deleteAllPinned() {
        val db = writableDatabase
        db.delete(PinnedFamily.TABLE_PINNED, null, null)
    }

    fun isPinned(familyId: Int): Boolean {
        val db = readableDatabase
        val cursor =
            db.rawQuery(
                "SELECT 1 FROM ${PinnedFamily.TABLE_PINNED} WHERE ${PinnedFamily.FAMILY_ID} = ? LIMIT 1",
                arrayOf(familyId.toString()),
            )
        val exists = cursor.moveToFirst()
        cursor.close()
        return exists
    }

    fun insertPinnedIfNotExists(familyId: Int) {
        if (!isPinned(familyId)) {
            insertPinned(familyId)
        }
    }

    fun deletePinned(familyId: Int) {
        val db = writableDatabase
        db.delete(
            PinnedFamily.TABLE_PINNED,
            "${PinnedFamily.FAMILY_ID} = ?",
            arrayOf(familyId.toString()),
        )
    }

    fun getPinnedFamilyIds(): List<Int> {
        val db = readableDatabase
        val result = mutableListOf<Int>()
        val cursor =
            db.rawQuery(
                "SELECT ${PinnedFamily.FAMILY_ID} FROM ${PinnedFamily.TABLE_PINNED}",
                null,
            )
        while (cursor.moveToNext()) {
            result.add(cursor.getInt(cursor.getColumnIndexOrThrow(PinnedFamily.FAMILY_ID)))
        }
        cursor.close()
        return result
    }

    // ==============================
    // MarkedLocation
    // ==============================

    fun insertMarkedLocation(location: MarkedLocation): Long {
        val db = writableDatabase
        val values =
            ContentValues().apply {
                put(MarkedLocation.NAME, location.name)
                put(MarkedLocation.DESCRIPTION, location.description)
                put(MarkedLocation.LATITUDE, location.latitude)
                put(MarkedLocation.LONGITUDE, location.longitude)
                put(MarkedLocation.CREATED_AT, location.createdAt)
                put(MarkedLocation.UPDATED_AT, location.updatedAt)
            }
        return db.insert(MarkedLocation.TABLE, null, values)
    }

    fun getAllMarkedLocations(): List<MarkedLocation> {
        val db = readableDatabase
        val result = mutableListOf<MarkedLocation>()
        val cursor = db.rawQuery("SELECT * FROM ${MarkedLocation.TABLE}", null)
        while (cursor.moveToNext()) {
            result.add(cursorToMarkedLocation(cursor))
        }
        cursor.close()
        return result
    }

    fun getMarkedLocationById(id: Long): MarkedLocation? {
        val db = readableDatabase
        val cursor =
            db.rawQuery(
                "SELECT * FROM ${MarkedLocation.TABLE} WHERE ${MarkedLocation.ID} = ? LIMIT 1",
                arrayOf(id.toString()),
            )
        val location = if (cursor.moveToFirst()) cursorToMarkedLocation(cursor) else null
        cursor.close()
        return location
    }

    fun updateMarkedLocation(location: MarkedLocation) {
        val db = writableDatabase
        val values =
            ContentValues().apply {
                put(MarkedLocation.NAME, location.name)
                put(MarkedLocation.DESCRIPTION, location.description)
                put(MarkedLocation.UPDATED_AT, location.updatedAt)
            }
        db.update(
            MarkedLocation.TABLE,
            values,
            "${MarkedLocation.ID} = ?",
            arrayOf(location.id.toString()),
        )
    }

    fun deleteMarkedLocation(id: Long) {
        val db = writableDatabase
        db.delete(
            LocationPhoto.TABLE,
            "${LocationPhoto.LOCATION_ID} = ?",
            arrayOf(id.toString()),
        )
        db.delete(
            MarkedLocation.TABLE,
            "${MarkedLocation.ID} = ?",
            arrayOf(id.toString()),
        )
    }

    private fun cursorToMarkedLocation(cursor: Cursor): MarkedLocation =
        MarkedLocation(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(MarkedLocation.ID)),
            name = cursor.getString(cursor.getColumnIndexOrThrow(MarkedLocation.NAME)),
            description = cursor.getString(cursor.getColumnIndexOrThrow(MarkedLocation.DESCRIPTION)),
            latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(MarkedLocation.LATITUDE)),
            longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(MarkedLocation.LONGITUDE)),
            createdAt = cursor.getString(cursor.getColumnIndexOrThrow(MarkedLocation.CREATED_AT)),
            updatedAt = cursor.getString(cursor.getColumnIndexOrThrow(MarkedLocation.UPDATED_AT)),
        )

    // ==============================
    // LocationPhoto
    // ==============================

    fun insertLocationPhoto(photo: LocationPhoto): Long {
        val db = writableDatabase
        val values =
            ContentValues().apply {
                put(LocationPhoto.LOCATION_ID, photo.locationId)
                put(LocationPhoto.FILE_PATH, photo.filePath)
            }
        return db.insert(LocationPhoto.TABLE, null, values)
    }

    fun getPhotosByLocationId(locationId: Long): List<LocationPhoto> {
        val db = readableDatabase
        val result = mutableListOf<LocationPhoto>()
        val cursor =
            db.rawQuery(
                "SELECT * FROM ${LocationPhoto.TABLE} WHERE ${LocationPhoto.LOCATION_ID} = ?",
                arrayOf(locationId.toString()),
            )
        while (cursor.moveToNext()) {
            result.add(
                LocationPhoto(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(LocationPhoto.ID)),
                    locationId = cursor.getLong(cursor.getColumnIndexOrThrow(LocationPhoto.LOCATION_ID)),
                    filePath = cursor.getString(cursor.getColumnIndexOrThrow(LocationPhoto.FILE_PATH)),
                ),
            )
        }
        cursor.close()
        return result
    }

    fun deletePhotosByLocationId(locationId: Long): List<String> {
        val filePaths = getPhotosByLocationId(locationId).map { it.filePath }
        val db = writableDatabase
        db.delete(
            LocationPhoto.TABLE,
            "${LocationPhoto.LOCATION_ID} = ?",
            arrayOf(locationId.toString()),
        )
        return filePaths
    }

    fun getPhotoById(id: Long): LocationPhoto? {
        val db = readableDatabase
        val cursor =
            db.rawQuery(
                "SELECT * FROM ${LocationPhoto.TABLE} WHERE ${LocationPhoto.ID} = ?",
                arrayOf(id.toString()),
            )
        val photo =
            if (cursor.moveToFirst()) {
                LocationPhoto(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(LocationPhoto.ID)),
                    locationId = cursor.getLong(cursor.getColumnIndexOrThrow(LocationPhoto.LOCATION_ID)),
                    filePath = cursor.getString(cursor.getColumnIndexOrThrow(LocationPhoto.FILE_PATH)),
                )
            } else {
                null
            }
        cursor.close()
        return photo
    }

    fun deletePhotoById(id: Long): String? {
        val filePath = getPhotoById(id)?.filePath
        val db = writableDatabase
        db.delete(LocationPhoto.TABLE, "${LocationPhoto.ID} = ?", arrayOf(id.toString()))
        return filePath
    }
}

    // ==============================
    // LocationHistory
    // ==============================

    fun insertLocationHistory(
        latitude: Double,
        longitude: Double,
        recordedAt: Long,
    ) {
        val values =
            ContentValues().apply {
                put(LocationHistory.LATITUDE, latitude)
                put(LocationHistory.LONGITUDE, longitude)
                put(LocationHistory.RECORDED_AT, recordedAt)
            }
        writableDatabase.insert(LocationHistory.TABLE, null, values)
    }

    fun getLocationHistoryAsc(): List<LocationHistory> {
        val result = mutableListOf<LocationHistory>()
        val cursor =
            readableDatabase.rawQuery(
                "SELECT * FROM ${LocationHistory.TABLE} ORDER BY ${LocationHistory.RECORDED_AT} ASC",
                null,
            )
        while (cursor.moveToNext()) result.add(cursorToLocationHistory(cursor))
        cursor.close()
        return result
    }

    fun getLocationHistoryInRange(
        fromMillis: Long,
        toMillis: Long,
    ): List<LocationHistory> {
        val result = mutableListOf<LocationHistory>()
        val cursor =
            readableDatabase.rawQuery(
                "SELECT * FROM ${LocationHistory.TABLE} WHERE ${LocationHistory.RECORDED_AT} >= ? AND ${LocationHistory.RECORDED_AT} < ? ORDER BY ${LocationHistory.RECORDED_AT} ASC",
                arrayOf(fromMillis.toString(), toMillis.toString()),
            )
        while (cursor.moveToNext()) result.add(cursorToLocationHistory(cursor))
        cursor.close()
        return result
    }

    fun getRecentLocationHistory(limit: Int = 20): List<LocationHistory> {
        val result = mutableListOf<LocationHistory>()
        val cursor =
            readableDatabase.rawQuery(
                "SELECT * FROM ${LocationHistory.TABLE} ORDER BY ${LocationHistory.RECORDED_AT} DESC LIMIT ?",
                arrayOf(limit.toString()),
            )
        while (cursor.moveToNext()) result.add(cursorToLocationHistory(cursor))
        cursor.close()
        return result
    }

    fun getActiveDaysCount(): Int {
        val cursor =
            readableDatabase.rawQuery(
                "SELECT COUNT(DISTINCT date(${LocationHistory.RECORDED_AT}/1000, 'unixepoch', 'localtime')) FROM ${LocationHistory.TABLE}",
                null,
            )
        val count = if (cursor.moveToFirst()) cursor.getInt(0) else 0
        cursor.close()
        return count
    }

    private fun cursorToLocationHistory(cursor: Cursor) =
        LocationHistory(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(LocationHistory.ID)),
            latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(LocationHistory.LATITUDE)),
            longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(LocationHistory.LONGITUDE)),
            recordedAt = cursor.getLong(cursor.getColumnIndexOrThrow(LocationHistory.RECORDED_AT)),
        )
}

val Context.database: DatabaseHelper
    get() = DatabaseHelper.getInstance(applicationContext)
