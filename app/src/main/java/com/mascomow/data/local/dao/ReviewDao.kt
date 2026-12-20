package com.mascomow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mascomow.data.local.entity.ReviewEntity
import com.mascomow.data.local.entity.ReviewWithAuthor
import kotlinx.coroutines.flow.Flow

/** Acceso a la tabla "reviews". */
@Dao
interface ReviewDao {

    @Insert
    suspend fun insert(review: ReviewEntity): Long

    /** Valoraciones de un perro, las más recientes primero, con el nombre del autor. */
    @Query(
        """
        SELECT r.*, u.name AS authorName
        FROM reviews r
        JOIN users u ON u.id = r.authorUserId
        WHERE r.dogId = :dogId
        ORDER BY r.id DESC
        """,
    )
    fun observeReviewsOfDog(dogId: Long): Flow<List<ReviewWithAuthor>>
}
