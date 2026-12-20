package com.mascomow.data.local.entity

import androidx.room.Embedded

/** Resultado de consulta: una valoración junto al nombre de quien la escribió. */
data class ReviewWithAuthor(
    @Embedded val review: ReviewEntity,
    val authorName: String,
)
