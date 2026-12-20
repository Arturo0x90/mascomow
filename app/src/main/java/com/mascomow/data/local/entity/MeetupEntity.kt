package com.mascomow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "meetups": una quedada de perros en un lugar y fecha concretos, creada por un perro.
 * [joined] indica si el usuario de este dispositivo se ha unido.
 * DECISIÓN: guardamos "joined" en la propia quedada porque
 * hay un solo usuario por dispositivo; con varios usuarios haría falta una tabla de asistentes.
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
)
