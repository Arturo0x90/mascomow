# Arquitectura de MASCOMOW: el viaje de una pantalla

Documento para preparar la entrevista. Seguimos **una pantalla de principio a fin** (Home) y después un
**evento** (unirse a una quedada). Si entiendes estos dos recorridos, entiendes toda la app.

## 1. Las capas

```
┌──────────────────────────────────────────────────────────────┐
│ UI (Compose)       HomeScreen → HomeContent                  │  pinta el estado y avisa de eventos
├──────────────────────────────────────────────────────────────┤
│ ViewModel          HomeViewModel  (StateFlow<HomeUiState>)   │  prepara el estado; sobrevive a giros
├──────────────────────────────────────────────────────────────┤
│ Repository         DogRepository, SettingsRepository         │  único punto de acceso a los datos
├──────────────────────────────────────────────────────────────┤
│ Fuentes de datos   DogDao (Room/SQLite) · SessionDataStore   │  dónde se guardan realmente
└──────────────────────────────────────────────────────────────┘
        device/: LocationProvider, MeetupNotifier  →  envuelven APIs de Android (sensores, notificaciones)
```

Regla: cada capa solo conoce a la de **debajo**. La UI no sabe que existe Room; el ViewModel no conoce la
base de datos, solo el repositorio; y el ViewModel tampoco toca APIs de Android: usa `LocationProvider`.

## 2. Recorrido de la pantalla Home (lectura de datos)

1. **Arranque.** `MascomowApp.onCreate()` inicia Koin con `appModule`. `MainActivity` hace `setContent { MascomowRoot() }`.
2. **Pantalla inicial.** `RootViewModel` lee la sesión del DataStore *una vez*. Si hay `userId` guardado,
   `startDestination = Home`; si no, `Login`.
3. **Navegación.** `MascomowNavHost` declara `composable<Home> { HomeScreen(...) }`. `Home` es un `object`
   `@Serializable` (ver `Routes.kt`): la ruta es un tipo, no un string.
4. **ViewModel.** `HomeScreen` recibe `viewModel: HomeViewModel = koinViewModel()`. Koin lo construye según
   `viewModel { HomeViewModel(dogRepository = get(), ...) }` en `AppModule`, e inyecta lo que haga falta.
5. **Estado.** `HomeViewModel.uiState` es un `StateFlow<HomeUiState>` creado con `combine(...)` de cuatro flujos:
   mi perro, perros compatibles, radio de ajustes y mi ubicación.
6. **Repositorio.** `DogRepository.observeCompatibleDogs()` obtiene mi perro (su tamaño) y pide al DAO los del mismo tamaño.
7. **DAO / Room.** `DogDao.observeCompatibleDogs(size, excludedOwnerId)` es una consulta SQL con `LEFT JOIN reviews` y
   `AVG(score)`: **la reputación se calcula aquí y no se guarda**. Devuelve `Flow<List<DogWithReputation>>`.
8. **Vuelta.** El ViewModel añade la distancia (`LocationProvider.distanceKm`), filtra por radio y ordena por cercanía.
9. **Pintado.** `HomeScreen` hace `collectAsStateWithLifecycle()`, que convierte el `StateFlow` en estado de Compose,
   y pasa `uiState` a `HomeContent`, que dibuja un `LazyVerticalGrid` de `DogCard`.

```
SQLite ─▶ DogDao (Flow) ─▶ DogRepository ─▶ HomeViewModel.combine ─▶ StateFlow<HomeUiState>
                                                                      │ collectAsStateWithLifecycle()
                                                                      ▼
                                                       HomeScreen ─▶ HomeContent ─▶ DogCard
```

**Es reactivo:** como Room devuelve `Flow`, si cambia un dato (p. ej. el radio en el perfil) la cadena entera se
recalcula y la pantalla se repinta sola, sin pedir nada manualmente.

## 3. Recorrido de un evento: unirse a una quedada (escritura)

El flujo de **eventos** va en sentido contrario: sube desde la UI.

1. El usuario pulsa **Unirme** en `MeetupDetailContent` → llama a la lambda `onJoinOrLeaveClick`.
2. `MeetupDetailScreen` pregunta a `viewModel.shouldAskNotificationPermission()`. Si estamos en Android 13+,
   las notificaciones están activadas en ajustes y falta el permiso, lanza el diálogo `POST_NOTIFICATIONS`.
   Con el resultado (concedido o no) llama a `viewModel.onJoinOrLeaveClick()`.
3. `MeetupDetailViewModel.onJoinOrLeaveClick()` (en `viewModelScope.launch`) llama a
   `meetupRepository.setJoined(id, true)` → `MeetupDao` ejecuta `UPDATE meetups SET joined = ...`.
4. Si ajustes lo permiten, llama a `meetupNotifier.notifyJoined(...)`, que comprueba el permiso y lanza la
   notificación con `NotificationCompat` (el canal se creó en `MascomowApp`). Al pulsarla se abre la app.
5. Room avisa al `Flow` de `observeMeetup(id)` de que la fila cambió → el `StateFlow` emite un `UiState` nuevo →
   el botón pasa solo de "Unirme" a "Salir". **La UI nunca se modifica a mano: solo se vuelve a pintar el estado.**

Resumen del patrón: **estado baja** (datos → UI) y **eventos suben** (UI → datos).

## 4. Patrón de cada pantalla

| Pieza | Responsabilidad |
|---|---|
| `XxxUiState` | `data class` inmutable con todo lo que la pantalla necesita pintar. |
| `XxxViewModel` | Guarda el estado (`StateFlow`), expone funciones `onXxx` para los eventos, habla con repositorios. |
| `XxxScreen` | Conoce el ViewModel: recoge el estado, gestiona permisos y navegación. |
| `XxxContent` | Solo recibe estado y lambdas: no conoce el ViewModel, por eso tiene `@Preview` y es fácil de probar. |

## 5. Piezas transversales

- **Navegación type-safe.** Rutas `@Serializable` (`Routes.kt`). Los parámetros viajan en el propio tipo:
  `navigate(DogDetail(dogId = 3))` y en el destino `backStackEntry.toRoute<DogDetail>().dogId`.
- **Inyección con Koin.** `AppModule.kt` es la única "receta": `single` = una instancia compartida,
  `viewModel` = ligado al ciclo de vida de la pantalla, `get()` = Koin busca la dependencia por tipo.
  Los ViewModels de detalle reciben además el id de la ruta con `parametersOf(id)`.
- **Sesión y ajustes** en DataStore (`SessionDataStore`), no en Room: son pares clave-valor, no contenido.
- **Degradación elegante de la ubicación.** Sin permiso, `getCurrentLocation()` devuelve `null`: Home y Quedadas
  muestran todo sin distancias y un aviso con botón para dar el permiso.
- **Diseño adaptativo.** `GridCells.Adaptive` en Home; `currentWindowAdaptiveInfoV2()` decide `NavigationBar`
  (compacta) o `NavigationRail` (mediana/expandida) en `MascomowRoot`; las listas se centran con ancho máximo.

## 6. Preguntas típicas de entrevista (con pista)

- **¿Por qué no se guarda la nota media?** Para no duplicar datos: si guardáramos la media y las reviews,
  podrían desincronizarse. Se calcula con `AVG` en el DAO (`DogDao`).
- **¿Qué diferencia hay entre `Screen` y `Content`?** El `Screen` conoce el ViewModel y el contexto Android;
  el `Content` es una función pura de estado → UI, previsualizable.
- **¿Por qué `StateFlow` y no `LiveData`?** Integra con corrutinas y Flow de Room, y `collectAsStateWithLifecycle`
  deja de recoger cuando la app no está visible.
- **¿Qué hace `stateIn(WhileSubscribed(5_000))`?** Convierte un `Flow` en `StateFlow`; deja de consultar 5 s después de
  que nadie lo observa, de modo que un giro de pantalla no reinicia la consulta.
- **¿Por qué el ViewModel no usa directamente `FusedLocationProviderClient`?** Para no depender de Android en el
  ViewModel; `LocationProvider` lo envuelve y se inyecta con Koin.
- **¿Por qué el `startDestination` se calcula una vez?** Cambiarlo con el grafo creado reconstruiría la navegación;
  después se navega con `navigate()`.
- **¿Cómo se evita apilar pestañas?** `navigateToTopLevel` usa `popUpTo(Home) { saveState }`, `launchSingleTop` y `restoreState`.
- **¿Cómo se crean los datos mock?** `MockDataCallback.onCreate` (un `RoomDatabase.Callback`) inserta con SQL directo
  la primera vez que se crea la base de datos.

## Mejoras de perfiles y búsqueda

- El perfil mantiene un borrador en `ProfileViewModel`: guardar valida y llama a `DogRepository.updateMyDog()`, que comprueba la sesión y actualiza Room. Cancelar no escribe. El tamaño guardado reactiva la consulta de perros compatibles.
- `photoName` identifica los drawables por nombre; `photoUri` permite una foto de la galería. La migración 1 → 2 añade esas columnas sin borrar los registros. `photoRes` se conserva como columna heredada, pero ya no se usa para resolver la foto en pantalla.
- DataStore guarda conjuntamente latitud, longitud y etiqueta de la ubicación manual. Inicio y Quedadas eligen ese punto o el sensor según el mismo ajuste. Se aplican distancias y radio con `NearbySearch`, una función compartida y comprobada con pruebas de regresión.
- Los flujos de preferencias usan `distinctUntilChanged()`: cambiar el radio no vuelve a emitir la misma sesión ni reinicia sus consultas de Room.
- La búsqueda opcional de ciudad/dirección está envuelta en `LocationProvider`. Las coordenadas manuales no dependen de Internet ni del permiso de ubicación. El sensor tiene un tiempo de espera de 10 segundos; si no responde, se conserva la navegación y se muestran los resultados sin distancias.
- Las listas indican la fuente de ubicación, el radio y el número de resultados. Si no hay resultados, ofrecen ampliar el radio o cambiar la ubicación. Se mantienen los siete destinos, MVVM, Repository, Koin, Material 3, el diseño adaptativo y las funciones de ubicación y notificaciones.

Los editores de perro y ubicación usan `TextFieldState` para procesar la escritura de forma síncrona. Al pulsar Guardar transfieren el texto actual al ViewModel antes de validar y persistir; esto evita perder caracteres al escribir rápido.
