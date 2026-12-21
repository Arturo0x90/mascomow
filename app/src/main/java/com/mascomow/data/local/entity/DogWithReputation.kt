package com.mascomow.data.local.entity

import androidx.room.Embedded

/**
 * Resultado de una consulta (no es una tabla): un perro junto a su reputación calculada.
 * [averageScore] es null si el perro aún no tiene valoraciones.
 * @Embedded hace que Room rellene los campos del perro con las columnas de la consulta.
 */
data class DogWithReputation(
    @Embedded val dog: DogEntity,
    val averageScore: Double?,
    val reviewCount: Int,
    val outsideRadius: Boolean = false,
) {
    /** Etiqueta de carácter derivada de la media (se calcula, tampoco se guarda). */
    val temperament: Temperament
        get() = Temperament.fromAverage(averageScore)
}

/** Etiqueta de carácter de un perro según su nota media de sociabilidad. */
enum class Temperament {
    MUY_SOCIABLE, // media >= 4
    SOCIABLE, // media >= 3
    RESERVADO, // media < 3
    SIN_VALORACIONES, // todavía nadie lo ha valorado
    ;

    companion object {
        fun fromAverage(average: Double?): Temperament = when {
            average == null -> SIN_VALORACIONES
            average >= 4.0 -> MUY_SOCIABLE
            average >= 3.0 -> SOCIABLE
            else -> RESERVADO
        }
    }
}
