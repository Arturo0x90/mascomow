package com.mascomow.data.repository

import com.mascomow.data.local.dao.MeetupDao
import com.mascomow.data.local.entity.*
import com.mascomow.data.preferences.SessionDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*

@OptIn(ExperimentalCoroutinesApi::class)
class MeetupRepository(private val meetupDao: MeetupDao,
    private val sessionDataStore: SessionDataStore, private val dogRepository: DogRepository) {

    fun observeMeetups(request: SearchPage): Flow<List<MeetupWithCreator>> =
        sessionDataStore.loggedUserId.flatMapLatest { userId ->
            if (userId == null) flowOf(emptyList()) else meetupDao.observePage(PageQuery.build(request, false, userId)).onStart { meetupDao.importLegacy(userId) }
        }

    fun observeMeetup(meetupId: Long): Flow<MeetupWithCreator?> =
        sessionDataStore.loggedUserId.flatMapLatest { userId ->
            if (userId == null) flowOf(null) else meetupDao.observeMeetup(meetupId, userId).onStart { meetupDao.importLegacy(userId) }
        }

    suspend fun setJoined(meetupId: Long, joined: Boolean) {
        val userId = checkNotNull(sessionDataStore.loggedUserId.first())
        if (joined) meetupDao.join(MeetupAttendance(meetupId, userId)) else meetupDao.leave(meetupId, userId)
    }

    suspend fun create(title: String, latitude: Double, longitude: Double, dateMillis: Long,
        photoUri: String, locationLabel: String): Long {
        require(photoUri.isNotBlank() && locationLabel.isNotBlank())
        require(title.trim().length in 3..120)
        require(latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0)
        require(dateMillis > System.currentTimeMillis())
        val userId = checkNotNull(sessionDataStore.loggedUserId.first())
        val dog = checkNotNull(dogRepository.observeMyDog().first()).dog
        check(dog.ownerId == userId)
        return meetupDao.create(MeetupEntity(creatorDogId = dog.id, title = title.trim(),
            latitude = latitude, longitude = longitude, dateMillis = dateMillis, photoUri = photoUri, locationLabel = locationLabel), userId)
    }
}
