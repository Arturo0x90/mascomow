package com.mascomow.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "users": una persona registrada en la app.
 * Guardamos el hash de la contraseña (SHA-256), nunca la contraseña en claro.
 * El índice único sobre email impide registrar dos cuentas con el mismo correo.
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)],
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String,
)
