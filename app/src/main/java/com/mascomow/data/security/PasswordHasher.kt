package com.mascomow.data.security

import java.security.MessageDigest

/**
 * Convierte una contraseña en su hash SHA-256 (texto hexadecimal).
 * Nunca guardamos la contraseña en claro: en la base de datos solo está el hash,
 * y para comprobar un login se hashea lo escrito y se compara con el guardado.
 *
 * DECISIÓN: SHA-256 sin "sal" por sencillez (práctica académica). En una app real
 * se usaría un algoritmo pensado para contraseñas (bcrypt/Argon2) con sal.
 */
object PasswordHasher {

    fun hash(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        // Cada byte se escribe como 2 cifras hexadecimales
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }
}
