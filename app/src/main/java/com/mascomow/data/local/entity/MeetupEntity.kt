package com.mascomow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "meetups": una quedada de perros en un lugar y fecha concretos, creada por un perro.
 * La participación de cada cuenta vive en meetup_attendance.
 * [joined] se conserva únicamente para importar las participaciones de versiones anteriores.
 */
@Entity(
    tableName = "meetups",
    foreignKeys = [
        ForeignKey(
            entity = DogEntity::class,
            parentColumns = ["id"],
            childColumns = ["creatorDogId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("creatorDogId")],
)
data class MeetupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val creatorDogId: Long,
    val title: String,
    val latitude: Double,
    val longitude: Double,
    val dateMillis: Long,
    val joined: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "0")
    val geoX: Double = GeoPoint.x(latitude, longitude),
    @androidx.room.ColumnInfo(defaultValue = "0")
    val geoY: Double = GeoPoint.y(latitude, longitude),
    @androidx.room.ColumnInfo(defaultValue = "0")
    val geoZ: Double = GeoPoint.z(latitude),
    val photoUri: String? = null,
    val locationLabel: String? = null,
)
