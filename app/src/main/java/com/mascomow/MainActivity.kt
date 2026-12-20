package com.mascomow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mascomow.ui.MascomowRoot
import com.mascomow.ui.theme.MascomowTheme

/**
 * Única Activity de la app. Solo monta el tema y la raíz de Compose:
 * toda la navegación entre pantallas la gestiona Navigation Compose, no hay más Activities.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MascomowTheme {
                MascomowRoot()
            }
        }
    }
}
