package com.mascomow.data.local.entity

import androidx.room.Embedded

/** Resultado de consulta: una quedada junto al nombre del perro que la organiza. */
data class MeetupWithCreator(
    @Embedded val meetup: MeetupEntity,
    val creatorDogName: String,
)
