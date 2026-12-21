package com.mascomow.data.local.entity

import androidx.room.Embedded

/** Resultado de consulta: una quedada junto al nombre del perro que la organiza. */
data class MeetupWithCreator(
    @Embedded val meetup: MeetupEntity,
    val creatorDogName: String,
    val creatorPhotoName: String = "dog_photo_1",
    val creatorPhotoUri: String? = null,
    val participantCount: Int = 0,
    val isJoined: Boolean = false,
    val outsideRadius: Boolean = false,
)
