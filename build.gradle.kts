// Build raíz: solo declara los plugins (sin aplicarlos). Cada módulo los aplica donde los necesita.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
