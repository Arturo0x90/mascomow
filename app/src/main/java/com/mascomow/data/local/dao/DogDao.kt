package com.mascomow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mascomow.data.local.entity.DogEntity
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.DogWithReputation
import kotlinx.coroutines.flow.Flow

/**
 * Acceso a la tabla "dogs".
 *
 * REPUTACIÓN: la nota media NO es una columna de "dogs". Se calcula aquí con AVG(score)
 * cada vez que se consulta. Si la guardáramos, habría el mismo dato en dos sitios
 * (las reviews y la media) y podrían desincronizarse al añadir o borrar una valoración.
 * LEFT JOIN: así también salen los perros sin ninguna review (su media es null).
 */
@Dao
interface DogDao {

    @Insert
    suspend fun insert(dog: DogEntity): Long

    @Query("""UPDATE dogs SET name = :name, breed = :breed, size = :size,
        photoName = :photoName, photoUri = :photoUri WHERE id = :dogId AND ownerId = :ownerId""")
    suspend fun updateProfile(dogId: Long, ownerId: Long, name: String, breed: String,
        size: DogSize, photoName: String, photoUri: String?): Int

    @androidx.room.RawQuery(observedEntities = [DogEntity::class, com.mascomow.data.local.entity.ReviewEntity::class])
    fun observePage(query: androidx.sqlite.db.SupportSQLiteQuery): Flow<List<DogWithReputation>>

    @Query(
        """
        SELECT d.*, AVG(r.score) AS averageScore, COUNT(r.id) AS reviewCount, 0 AS outsideRadius
        FROM dogs d
        LEFT JOIN reviews r ON r.dogId = d.id
        WHERE d.id = :dogId
        GROUP BY d.id
        """,
    )
    fun observeDog(dogId: Long): Flow<DogWithReputation?>

    /** El perro de un usuario (en la app cada usuario tiene uno). */
    @Query(
        """
        SELECT d.*, AVG(r.score) AS averageScore, COUNT(r.id) AS reviewCount, 0 AS outsideRadius
        FROM dogs d
        LEFT JOIN reviews r ON r.dogId = d.id
        WHERE d.ownerId = :ownerId
        GROUP BY d.id
        LIMIT 1
        """,
    )
    fun observeDogOfOwner(ownerId: Long): Flow<DogWithReputation?>
}
