package com.mascomow.data.local.dao

import androidx.room.*
import androidx.sqlite.db.SupportSQLiteQuery
import com.mascomow.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MeetupDao {
    @Insert
    suspend fun insert(meetup: MeetupEntity): Long

    @RawQuery(observedEntities = [MeetupEntity::class, DogEntity::class, MeetupAttendance::class])
    fun observePage(query: SupportSQLiteQuery): Flow<List<MeetupWithCreator>>

    @Query("""SELECT m.*, d.name AS creatorDogName, d.photoName AS creatorPhotoName,
        d.photoUri AS creatorPhotoUri,
        (SELECT COUNT(*) FROM meetup_attendance a WHERE a.meetupId = m.id) AS participantCount,
        EXISTS(SELECT 1 FROM meetup_attendance a WHERE a.meetupId = m.id AND a.userId = :userId) AS isJoined, 0 AS outsideRadius
        FROM meetups m JOIN dogs d ON d.id = m.creatorDogId WHERE m.id = :meetupId""")
    fun observeMeetup(meetupId: Long, userId: Long): Flow<MeetupWithCreator?>

    @Query("INSERT OR IGNORE INTO meetup_attendance SELECT id, :userId FROM meetups WHERE joined = 1")
    suspend fun importLegacyJoined(userId: Long)

    @Query("UPDATE meetups SET joined = 0 WHERE joined = 1")
    suspend fun clearLegacyJoined()

    @Transaction
    suspend fun importLegacy(userId: Long) {
        importLegacyJoined(userId)
        clearLegacyJoined()
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun join(attendance: MeetupAttendance)

    @Query("DELETE FROM meetup_attendance WHERE meetupId = :meetupId AND userId = :userId")
    suspend fun leave(meetupId: Long, userId: Long)

    @Transaction
    suspend fun create(meetup: MeetupEntity, userId: Long): Long {
        val id = insert(meetup)
        join(MeetupAttendance(id, userId))
        return id
    }
}
