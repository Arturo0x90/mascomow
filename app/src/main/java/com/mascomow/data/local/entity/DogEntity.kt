package com.mascomow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "dogs": un perro y su dueño (relación 1 usuario → N perros; en la app cada usuario tiene uno).
 * [photoRes] es una columna heredada que se conserva al migrar; la UI usa [photoName] y [photoUri].
 * Si se borra el usuario, se borran sus perros (CASCADE).
 */
@Entity(
    tableName = "dogs",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["ownerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ownerId")],
)
data class DogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: Long,
    val name: String,
    val breed: String,
    val size: DogSize,
    val latitude: Double,
    val longitude: Double,
    val photoRes: Int,
    @androidx.room.ColumnInfo(defaultValue = "'dog_photo_1'")
    val photoName: String = "dog_photo_1",
    val photoUri: String? = null,
    @androidx.room.ColumnInfo(defaultValue = "0")
    val geoX: Double = GeoPoint.x(latitude, longitude),
    @androidx.room.ColumnInfo(defaultValue = "0")
    val geoY: Double = GeoPoint.y(latitude, longitude),
    @androidx.room.ColumnInfo(defaultValue = "0")
    val geoZ: Double = GeoPoint.z(latitude),
)
