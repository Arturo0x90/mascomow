package com.mascomow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mascomow.data.local.entity.MeetupEntity
import com.mascomow.data.local.entity.MeetupWithCreator
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla "meetups". */
@Dao
interface MeetupDao {

    @Insert
    suspend fun insert(meetup: MeetupEntity): Long

    /** Todas las quedadas, las más próximas en el tiempo primero. */
    @Query(
        """
        SELECT m.*, d.name AS creatorDogName
        FROM meetups m
        JOIN dogs d ON d.id = m.creatorDogId
        ORDER BY m.dateMillis
        """,
    )
    fun observeMeetups(): Flow<List<MeetupWithCreator>>

    @Query(
        """
        SELECT m.*, d.name AS creatorDogName
        FROM meetups m
        JOIN dogs d ON d.id = m.creatorDogId
        WHERE m.id = :meetupId
        """,
    )
    fun observeMeetup(meetupId: Long): Flow<MeetupWithCreator?>

    @Query("UPDATE meetups SET joined = :joined WHERE id = :meetupId")
    suspend fun setJoined(meetupId: Long, joined: Boolean)
}
