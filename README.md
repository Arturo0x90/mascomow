# MASCOMOW

Aplicación Android para encontrar compañeros de paseo para perros y organizar quedadas. Proyecto de la asignatura Aplicaciones para dispositivos móviles.

## Qué permite hacer

- Registrarse e iniciar sesión.
- Consultar perros del mismo tamaño y ver sus valoraciones.
- Valorar otros perros con estrellas y un comentario.
- Crear quedadas con foto, lugar y fecha, y apuntarse o salir de ellas.
- Ordenar las quedadas por número de asistentes o distancia.
- Editar el perfil y la foto del perro, el radio de búsqueda y la ubicación.

La ubicación puede obtenerse del dispositivo o indicarse manualmente. Las listas muestran hasta 30 resultados por página. Al apuntarse a una quedada se muestra una notificación si está autorizada.

## Cómo probarla

1. Abre la carpeta raíz del proyecto en Android Studio y espera a que termine la sincronización de Gradle.
2. Instala el SDK de Android 37 y utiliza JDK 25 para Gradle, como indica la configuración del proyecto.
3. Selecciona un emulador o móvil con Android 8.0 o posterior y ejecuta el módulo `app`.
4. Entra con la cuenta de prueba:

   - Correo: `demo@mascomow.com`
   - Contraseña: `demo1234`

La primera instalación incluye perros y quedadas de ejemplo en Murcia. La ubicación manual inicial permite probarlos sin configurar el GPS del emulador. Para probar la ubicación automática, utiliza un dispositivo con Google Play Services y concede el permiso.

## Organización

La interfaz utiliza Kotlin, Jetpack Compose y Material 3. Las pantallas se conectan mediante Navigation Compose.

El código se divide en interfaz, ViewModels y repositorios. Room guarda usuarios, perros, valoraciones y quedadas; DataStore conserva la sesión y los ajustes. Koin conecta estas partes.

Los datos se guardan en el dispositivo: las cuentas y las quedadas no se comparten entre móviles.

Para compilar y ejecutar las pruebas desde terminal:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

## Integrantes

- Antonio López Ros
- Antonio López Raja
- Arturo Melgarejo Galindo
