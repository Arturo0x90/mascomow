package com.mascomow.ui.components

import java.text.DateFormat
import java.util.Date

/** Fecha y hora de una quedada en el formato del idioma del móvil (p. ej. "21 dic 2026, 10:00"). */
fun formatMeetupDate(dateMillis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(dateMillis))
