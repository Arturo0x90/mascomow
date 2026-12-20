package com.mascomow.data.repository

import com.mascomow.data.local.dao.MeetupDao
import com.mascomow.data.local.entity.MeetupWithCreator
import kotlinx.coroutines.flow.Flow

/** Repositorio de quedadas: lista, detalle y unirse/salir. */
class MeetupRepository(private val meetupDao: MeetupDao) {

    fun observeMeetups(): Flow<List<MeetupWithCreator>> = meetupDao.observeMeetups()

    fun observeMeetup(meetupId: Long): Flow<MeetupWithCreator?> = meetupDao.observeMeetup(meetupId)

    suspend fun setJoined(meetupId: Long, joined: Boolean) = meetupDao.setJoined(meetupId, joined)
}
