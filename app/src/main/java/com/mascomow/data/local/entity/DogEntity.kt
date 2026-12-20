package com.mascomow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "dogs": un perro y su dueño (relación 1 usuario → N perros; en la app cada usuario tiene uno).
 * [photoRes] es el id de un drawable de la app (R.drawable.xxx), suficiente para datos mock.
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
)
