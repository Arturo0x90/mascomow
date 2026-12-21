# 🐄 MASCOMOW

> *Tu perro no puede estar solo. Mira a las vaquitas, todas juntas pastando felices.*

MASCOMOW es una app Android para encontrar perros de **tamaño similar** al tuyo y con **buena reputación de
sociabilidad** cerca de ti, y unirte a **quedadas** para salir al campo juntos.

Práctica final de *Aplicaciones para dispositivos móviles* (UCAM).

## Capturas

<!-- Sustituir por capturas reales: guardarlas en docs/capturas/ y enlazarlas aquí -->
| Login | Home | Detalle de perro | Quedadas | Detalle de quedada | Perfil |
|:-----:|:----:|:----------------:|:--------:|:------------------:|:------:|
| _(pendiente)_ | _(pendiente)_ | _(pendiente)_ | _(pendiente)_ | _(pendiente)_ | _(pendiente)_ |

## Funcionalidades

| Pantalla | Qué hace |
|---|---|
| **Login** | Email + contraseña con validación. Enlace a registro. Si ya hay sesión guardada, la app arranca directamente en Home. |
| **Registro** | Datos de la persona y de su perro (nombre, raza, tamaño). |
| **Home** | Cuadrícula (`LazyVerticalGrid`) de perros del mismo tamaño que el mío, con estrellas de reputación y distancia. Ordenados por cercanía y filtrados por el radio de ajustes si hay ubicación. |
| **Detalle de perro** | Carácter ("Muy sociable", "Sociable", "Reservado"), nota media y lista de valoraciones. |
| **Quedadas** | Lista las quedadas con fecha, distancia y participación. Usa el mismo punto de búsqueda y radio que Inicio. |
| **Detalle de quedada** | Información de la quedada y botón Unirse/Salir. Al unirse lanza una notificación. |
| **Perfil** | Editar y guardar nombre, raza, tamaño y foto del perro (galería o fotos incluidas). Ajustar radio, ubicación manual o del dispositivo, notificaciones y cerrar sesión. |

**Funcionalidades avanzadas:** sensor de **ubicación** (Google Play Services) y **notificaciones**.
Si se usa la ubicación del dispositivo y se deniega el permiso, la app muestra todos los resultados sin distancias. La ubicación manual no necesita permiso: se puede buscar una ciudad/dirección mediante el geocodificador de Android, o introducir coordenadas sin conexión.

## Cuenta de prueba

`demo@mascomow.com` / `demo1234` (su perro, *Kira*, es mediano). Todos los usuarios mock usan esa misma contraseña.

## Stack

Kotlin · Jetpack Compose · Material 3 · Navigation Compose type-safe · MVVM · `StateFlow` ·
Room (KSP) · DataStore Preferences · Koin · `play-services-location` · `NotificationCompat` ·
`material3-adaptive` (WindowSizeClass). `minSdk 26`. Las versiones están en `gradle/libs.versions.toml`.

## Arquitectura

```
Screen (Compose) → ViewModel (StateFlow<UiState>) → Repository → DAO (Room) / DataStore
```

```
com.mascomow
├── MascomowApp.kt          Application: arranca Koin y crea el canal de notificaciones
├── MainActivity.kt         Única Activity: solo setContent
├── data
│   ├── local               entity/, dao/, MascomowDatabase, Converters, MockData
│   ├── preferences         SessionDataStore (sesión y ajustes)
│   ├── repository          AuthRepository, DogRepository, MeetupRepository, SettingsRepository
│   └── security            PasswordHasher (SHA-256)
├── device                  LocationProvider, MeetupNotifier (APIs de Android envueltas)
├── di                      AppModule (todo Koin en un único fichero)
└── ui
    ├── navigation          Routes (@Serializable), MascomowNavHost, TopLevelDestination
    ├── theme               Color, Theme (Material 3)
    ├── components          DogCard, StarRating, FormTextField, MascomowTopBar...
    └── screens/<pantalla>  XxxScreen (conoce el ViewModel) + XxxContent (solo estado y lambdas) + XxxViewModel
```

Para entender el recorrido completo de una pantalla, lee **[ARQUITECTURA.md](ARQUITECTURA.md)**.

## Base de datos (Room, con datos mock)

`users` ← `dogs` ← `reviews`, y `dogs` ← `meetups`. La **reputación no se guarda**: se calcula con
`AVG(score)` en una consulta del `DogDao`, para no duplicar datos que podrían desincronizarse.
Los datos de ejemplo (12 perros alrededor de Murcia, 37 valoraciones, 6 quedadas) se insertan una sola vez en
`MockDataCallback.onCreate`.

## Cómo ejecutarlo

Requisitos: **Android Studio Rabbit 2 (2026.2.2) o posterior**, compatible con el plugin
AGP 9.5 que usa el proyecto, y el **SDK de Android 37** instalado. Para compilar desde
terminal, usa un JDK compatible con Gradle 9.9.4 (en este equipo, JDK 25).

### Abrir en Android Studio

1. Inicia Android Studio. En Linux, si lo instalaste desde el archivo oficial, ejecuta
   `bin/studio.sh` desde la carpeta donde lo descomprimiste.
2. Selecciona **Open** y abre `/home/arturo0x90/mascomow` (la carpeta raíz que contiene
   `settings.gradle.kts`, no la subcarpeta `app`).
3. Espera a que termine la sincronización de Gradle. En los ajustes de Gradle, usa la
   distribución del **Wrapper** del proyecto y el **JDK incluido en Android Studio**.
4. En **Tools → SDK Manager**, comprueba que están instalados Android API 37 y
   Android SDK Build-Tools 36.0.0. Si abres el proyecto en otro equipo, selecciona su
   SDK local; `local.properties` no se comparte en Git.
5. Selecciona el módulo **app**, un emulador o un móvil con depuración USB, y pulsa
   **Run ▶**. El dispositivo debe tener Android 8.0 (API 26) o posterior.

Compatibilidad de versiones: [tabla oficial de Android Studio y AGP](https://developer.android.com/build/releases/about-agp#android_gradle_plugin_and_android_studio_compatibility).

### Compilar desde terminal

```bash
./gradlew assembleDebug        # compila el APK de depuración
./gradlew installDebug         # lo instala en un emulador o móvil conectado
```

Para probar la ubicación en el emulador, fíjala en *Extended controls → Location* (cerca de Murcia: 37.99, -1.13).
La migración de Room 1 → 2 conserva los datos existentes. No hace falta desinstalar.

## Decisiones de diseño

Las decisiones no obvias están en el código con el prefijo `// DECISIÓN:` (búscalo con el buscador del IDE).

## Probar las mejoras

1. Entra con la cuenta demo. El punto manual inicial es Murcia, donde están los datos de ejemplo.
2. En **Perfil → Editar mi perro**, cambia nombre, raza, tamaño y foto. Guarda; Inicio ofrece ahora perros del nuevo tamaño. Cancelar descarta el borrador.
3. En **Perfil → Cambiar ubicación**, busca una ciudad/dirección o escribe latitud y longitud. **Usar esta ubicación** guarda el punto para Inicio y Quedadas. El geocodificador requiere conectividad y un servicio disponible; las coordenadas funcionan sin red.
4. Reduce el radio a 1 km y vuelve a 10 o 50 km. Los resultados se recalculan a partir de la lista completa. En Murcia, Kira (mediana) tiene 4 compañeros y hay 6 quedadas dentro de 10 km.
5. Desactiva **Usar ubicación manual** para probar el sensor. Si el emulador está lejos de Murcia, la ausencia de resultados es correcta; se puede cambiar de nuevo el punto desde el estado vacío.
6. Abre una quedada, únete y comprueba la notificación (si la autorizas). Salir vuelve a dejarla sin participación.

Las doce fotografías reales se incluyen en el APK y no necesitan red. Su procedencia está en [docs/photos.json](docs/photos.json). Las fotos propias usan el selector de documentos y un permiso persistente de lectura. Los nombres de los recursos guardados en Room son estables entre compilaciones.

Pruebas de regresión del radio, distancias, ordenación y cambio de ubicación: `./gradlew testDebugUnitTest`.
