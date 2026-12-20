package com.mascomow.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "reviews": valoración de la SOCIABILIDAD de un perro (nota de 1 a 5 y comentario).
 * Es la única fuente de la reputación: la media NO se guarda, se calcula (ver DogDao).
 */
@Entity(
    tableName = "reviews",
    foreignKeys = [
        ForeignKey(
            entity = DogEntity::class,
            parentColumns = ["id"],
            childColumns = ["dogId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("dogId")],
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dogId: Long,
    val authorUserId: Long,
    val score: Int, // de 1 a 5
    val comment: String,
)
