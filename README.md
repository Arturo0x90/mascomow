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
| **Quedadas** | Pide permiso de ubicación, muestra mi ubicación aproximada y las quedadas cercanas con su distancia. "Crear quedada" aparece deshabilitado (*Próximamente*). |
| **Detalle de quedada** | Información de la quedada y botón Unirse/Salir. Al unirse lanza una notificación. |
| **Perfil** | Mi perro, ajustes (radio de búsqueda, notificaciones) y cerrar sesión. |

**Funcionalidades avanzadas:** sensor de **ubicación** (Google Play Services) y **notificaciones**.
Si el usuario deniega el permiso de ubicación, la app sigue funcionando sin distancias ni ordenación (con un aviso).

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

Requisitos: Android Studio reciente (o JDK 17+) y el **SDK de Android 37** instalado.

```bash
./gradlew assembleDebug        # compila el APK de depuración
./gradlew installDebug         # lo instala en un emulador o móvil conectado
```

Con Android Studio: *Open* → seleccionar la carpeta del proyecto → *Run ▶*.
Para probar la ubicación en el emulador, fíjala en *Extended controls → Location* (cerca de Murcia: 37.99, -1.13).
Si cambias el esquema de Room, desinstala la app para regenerar los datos mock.

## Decisiones de diseño

Las decisiones no obvias están en el código con el prefijo `// DECISIÓN:` (búscalo con el buscador del IDE).
