package com.mascomow.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mascomow.data.local.entity.UserEntity

/** Acceso a la tabla "users". Las funciones `suspend` se ejecutan fuera del hilo principal. */
@Dao
interface UserDao {

    /** Devuelve el id generado para el nuevo usuario. */
    @Insert
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun getById(userId: Long): UserEntity?
}
