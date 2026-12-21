package com.mascomow.data.local.entity

import androidx.room.*

@Entity(tableName = "meetup_attendance", primaryKeys = ["meetupId", "userId"],
    foreignKeys = [ForeignKey(entity = MeetupEntity::class, parentColumns = ["id"], childColumns = ["meetupId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UserEntity::class, parentColumns = ["id"], childColumns = ["userId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("userId")])
data class MeetupAttendance(val meetupId: Long, val userId: Long)
