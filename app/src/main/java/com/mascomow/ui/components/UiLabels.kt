package com.mascomow.ui.components

import androidx.annotation.StringRes
import com.mascomow.R
import com.mascomow.data.local.entity.DogSize
import com.mascomow.data.local.entity.Temperament

/*
 * Textos de la UI para enums de la capa de datos.
 * Los enums no conocen strings.xml (eso es cosa de la UI); estas funciones hacen de puente.
 */

@StringRes
fun DogSize.labelRes(): Int = when (this) {
    DogSize.PEQUENO -> R.string.size_small
    DogSize.MEDIANO -> R.string.size_medium
    DogSize.GRANDE -> R.string.size_large
}

@StringRes
fun Temperament.labelRes(): Int = when (this) {
    Temperament.MUY_SOCIABLE -> R.string.temperament_very_sociable
    Temperament.SOCIABLE -> R.string.temperament_sociable
    Temperament.RESERVADO -> R.string.temperament_reserved
    Temperament.SIN_VALORACIONES -> R.string.temperament_unrated
}
