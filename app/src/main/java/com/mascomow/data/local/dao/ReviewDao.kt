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

    @Query("SELECT id FROM reviews WHERE dogId = :dogId AND authorUserId = :authorId LIMIT 1")
    suspend fun findRating(dogId: Long, authorId: Long): Long?

    @Query("UPDATE reviews SET score = :score, comment = :comment WHERE dogId = :dogId AND authorUserId = :authorId")
    suspend fun updateRating(dogId: Long, authorId: Long, score: Int, comment: String)

    @androidx.room.Transaction
    suspend fun saveRating(dogId: Long, authorId: Long, score: Int, comment: String) {
        if (findRating(dogId, authorId) == null) insert(ReviewEntity(dogId = dogId, authorUserId = authorId, score = score, comment = comment))
        else updateRating(dogId, authorId, score, comment)
    }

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
