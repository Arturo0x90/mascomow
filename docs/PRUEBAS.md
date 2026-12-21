# Verificación de las mejoras

Comprobación realizada el 21 de diciembre de 2026 con el emulador Pixel 7 y una instalación existente de MASCOMOW.

## Comprobaciones automáticas

- `assembleDebug`: APK generado correctamente.
- `testDebugUnitTest`: 5 pruebas, 0 errores y 0 fallos.
- `lintDebug`: completado sin errores. Mantiene avisos no bloqueantes sobre versiones, recursos y plurales.

Las pruebas comprueban que ampliar de 1 a 50 km nunca elimina resultados, que reducir y volver a ampliar recupera la lista, que cambiar el centro cambia los resultados, que sin ubicación se muestran todos sin distancias y que las distancias se expresan en kilómetros y se ordenan correctamente.

## Comprobaciones en el emulador

| Caso | Resultado observado |
| --- | --- |
| Actualizar la instalación con Room v1 | Migración a v2 sin desinstalar. Se conservan 12 usuarios, 12 perros, 37 valoraciones y 6 quedadas. |
| Fotografías | Fotografías reales distintas por perfil, incluidas en el APK. |
| Radio de 10 km en Murcia, perro mediano | 4 perros compatibles y 6 quedadas. |
| Reducir el radio a 1 km | 0 perros y 2 quedadas. |
| Ampliar desde 1 a 50 km | Vuelven los 4 perros y las 6 quedadas. |
| Editar el nombre y el tamaño del perro | Se guarda el nombre completo y, al elegir Grande, aparecen los 3 perros grandes. |
| Reiniciar la app tras guardar el perfil | Se conservan el nombre y el tamaño guardados. |
| Introducir las coordenadas de Madrid | 0 perros y 0 quedadas en 50 km; ambas pantallas muestran el nuevo centro manual. |
| Buscar Murcia por nombre | El geocodificador devuelve 37.9893044, −1.1320073; se guarda como centro de búsqueda. |
| Restaurar los datos tras las pruebas | Kira, Border Collie, tamaño mediano, foto original, ubicación Murcia y radio de 10 km. |

La búsqueda por dirección depende del servicio de geocodificación del dispositivo y de la conexión; la introducción directa de coordenadas funciona sin red. Las coordenadas de Murcia indicadas son el resultado obtenido durante esta comprobación, no una constante del geocodificador.

Los campos editables usan `TextFieldState`; los datos se transfieren al ViewModel al guardar. El emulador tenía activada la introducción de escritura con lápiz de Gboard, que se cerró y se desactivó para comprobar los formularios con teclado normal.
