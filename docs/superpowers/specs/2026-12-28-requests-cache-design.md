# Motorsport Stats: menos pedidos y caché

Fecha: 2026-12-28. Rama: `perf/requests-cache`.

## Objetivo

Que la app deje de pedir dos veces lo mismo, que no se quede cargando para siempre cuando un pedido falla, y que muestre lo último guardado cuando no hay conexión.

Medida de éxito, en pedidos a Jolpica (la API de F1):

| Recorrido | Hoy | Primera vez | Al repetirlo |
|---|---|---|---|
| Inicio | 3 | 3 | 0 |
| Temporada | 3 | 3 | 0 |
| Fin de semana de carrera, entrando desde su temporada | 6 (7 con sprint) | 4 (5 con sprint) | 0 |
| Inicio → temporadas → 2025 → carrera → atrás → otra carrera → atrás → Inicio | 28 | 15 | 0 |

"Al repetirlo" vale mientras la copia guardada esté vigente (ver la tabla de vigencias). Los números de "Hoy" salen de leer el código. Las carreras del recorrido son sin sprint.

## Situación actual

- `apiManager/ApiServiceImpl.kt` tiene 729 líneas: 14 funciones que repiten el mismo bloque y crean un cliente nuevo por pedido. No hay caché.
- Usa Retrofit `2.0.0-beta2` (2015) con callbacks. Los ViewModels hacen `async { ... }.await()`, que no espera la respuesta, y después `flow.first { it.isNotEmpty() }`, que espera sin límite. Si el pedido falla, `loading` nunca baja y "Reintentar" no aparece.
- `RaceWeekendScreenViewModel` y `DriverScreenViewModel` no vuelven a poner `showRetry` en falso al reintentar.
- Las tablas de posiciones se leen con `StandingsLists[0]`. Para 1955 la API devuelve esa lista vacía en el campeonato de constructores, que empezó en 1958. Según el código debería fallar al abrir una temporada anterior; falta reproducirlo.
- El fin de semana de carrera pide `/{year}/{round}/` y también `/{year}/races/`, que ya trae la misma carrera.
- La barra de abajo abre una pantalla nueva en cada toque y la carga de cero.

## Decisiones

1. **Caché HTTP de OkHttp, no tablas en Room.** Alcanza para no repetir pedidos y para ver sin conexión lo ya visitado, y no toca la base donde están los favoritos. Room se evaluará cuando una función necesite consultar o cruzar datos, por ejemplo un comparador de pilotos.
2. **Retrofit 3.0.0 con OkHttp 4.12.0.** Es la versión de OkHttp que pide Retrofit 3. No se usa OkHttp 5, para no sumar en este cambio una actualización de Kotlin (hoy 2.0.21). El primer paso del plan es comprobar que compile.
3. **Se conservan los nombres `ApiService` y `ApiServiceImpl`**, para que el cambio en los ViewModels sea chico.

## Diseño

### 1. Cliente único y corrutinas

- `ApiService`: funciones `suspend` que devuelven la respuesta directamente.
- `apiManager/NetworkModule.kt` (nuevo, Hilt): crea un `OkHttpClient` y un `ApiService` para toda la app.
- El resumen de Wikipedia va en la misma interfaz con su URL absoluta. El título ya viene codificado (`Sergio_P%C3%A9rez`), así que el parámetro lleva `encoded = true`.
- Un interceptor agrega el `User-Agent` actual a los dos servicios.
- `ApiServiceImpl` recibe `ApiService` y expone funciones `suspend`, sin `Context` ni callbacks:

| Función | Devuelve | Si la API no tiene datos |
|---|---|---|
| `getDriverStandings(year)` | `List<DriverStanding>`, con todas las páginas | lista vacía |
| `getConstructorStandings(year)` | `List<ConstructorStanding>` | lista vacía |
| `getRoundDriverStandings(year, round)` | `List<DriverStanding>` | lista vacía |
| `getRoundConstructorStandings(year, round)` | `List<ConstructorStanding>` | lista vacía |
| `getLastRound()` | `Race` | error |
| `getSeasons()` | `List<Season>`, con todas las páginas | lista vacía |
| `getSeasonRaceWeekends(year)` | `List<RaceWeekend>` | lista vacía |
| `getRaceResults(year, round)` | `List<Result>` | lista vacía |
| `getQualifyingResults(year, round)` | `List<QualifyingResult>` | lista vacía |
| `getSprintResults(year, round)` | `List<Result>` | lista vacía |
| `getDriverLastRaces(driverId, amount)` | `List<Race>` | lista vacía |
| `getDriver(id)`, `getConstructor(id)` | `Driver`, `Constructor` | error |
| `getWikipediaThumbnailUrl(id)` | `String?` | `null`, también si falla |

- Un fallo de red o de la API llega como excepción. "No hay datos" no es un fallo: una carrera recién terminada puede no tener resultados cargados.
- Las constructoras no se piden para años anteriores a 1958: se devuelve la lista vacía sin usar la red.
- Se borra `getRaceWeekend`.
- Se borran los `Toast` con el mensaje técnico del error. El aviso pasa a ser siempre "Reintentar".

### 2. Caché en disco

Caché de OkHttp de 10 MB en `cacheDir/http`. Android puede borrarla si falta espacio; solo se pierde la copia.

Un interceptor de red cambia cuánto vale cada respuesta correcta:

| Pedido | Vigencia |
|---|---|
| `/{year}/...` con año anterior al actual | 30 días |
| `/seasons/` | 1 día |
| `/drivers/{id}/` y `/constructors/{id}/` | 7 días |
| Resumen de Wikipedia | 7 días |
| Todo lo demás (temporada actual, última carrera, resultados de un piloto) | la que manda la API, hoy 10 minutos |

- Al cambiar la vigencia también se quita `Age`. Wikipedia respondió con `age: 18246`: sin quitarlo, OkHttp descuenta ese tiempo y la copia puede nacer vencida.
- Los errores no se guardan.
- Si la API corrige un resultado de una temporada pasada, la app puede tardar hasta 30 días en mostrarlo. Es aceptable para datos históricos.

**Sin conexión o con la API caída:** si el pedido falla por red, o responde 429 o 5xx, se devuelve la copia guardada aunque esté vencida. Si no hay copia, llega el error y la pantalla muestra "Reintentar".

### 3. Límite de pedidos

- Interceptor de red solo para Jolpica: como máximo 4 pedidos por segundo. El quinto espera lo que falte. Lo que sale de la caché no cuenta.
- Ante un 429, si `Retry-After` es de 5 segundos o menos, espera y reintenta una sola vez. Si es mayor, usa la copia guardada o devuelve el error.
- El límite de 500 por hora no se controla en la app: lo cubren la caché y el manejo del 429.

### 4. ViewModels y pantallas

Regla común para Inicio, Temporadas, Temporada, Carrera, Piloto, Constructora, Usuario y notificaciones:

- Al cargar se pone `showRetry` en falso.
- El indicador de carga aparece solo si todavía no hay datos. Al volver a una pantalla se ven los datos anteriores mientras se actualizan.
- Si falla la actualización de una pantalla que ya tiene datos, se dejan esos datos y no se muestra error.
- Que falle la imagen nunca bloquea la pantalla.

Cambios puntuales:

- **Inicio** carga desde `LaunchedEffect` y no desde `init`. Como la pestaña ahora se conserva, con `init` las posiciones quedarían fijas hasta cerrar la app.
- **Usuario** carga cuando cambia el piloto favorito, por el mismo motivo.
- **Temporada** muestra la tarjeta de la temporada si hay calendario, aunque no haya posiciones de constructoras.
- **Posiciones** oculta los botones Pilotos/Constructoras si no hay constructoras.

### 5. Carrera por partes

1. Se pide el calendario de la temporada, que suele estar en la caché. De ahí salen la carrera, sus horarios y la cantidad de fechas. Con eso ya se muestra la tarjeta principal.
2. En paralelo se piden resultados, clasificación, sprint, posiciones e imagen, con las mismas condiciones de hoy (solo sesiones terminadas).
3. Mientras tanto, debajo de la tarjeta hay un indicador de carga. El bloque de sesiones y el de posiciones aparecen cuando llegan sus datos.

Si falla el calendario, "Reintentar" ocupa toda la pantalla. Si falla otra parte, la tarjeta y lo que sí llegó quedan visibles, y "Reintentar" aparece debajo. Reintentar vuelve a cargar todo, pero lo que ya llegó sale de la caché.

Los puntos por constructora se calculan cuando llegaron la carrera y el sprint, si hubo, para no mostrar un total parcial.

### 6. Barra de abajo

- Tocar otra pestaña la muestra como había quedado.
- Tocar la pestaña actual vuelve a su pantalla principal.
- "Atrás" desde Temporadas o Usuario lleva a Inicio; desde Inicio, sale de la app.
- La pestaña marcada sigue a la pantalla visible. Hoy queda desfasada al usar "Atrás".

## Pruebas

Unitarias, con MockWebServer 4.12.0 (única dependencia nueva, solo de prueba):

1. Una respuesta de una temporada pasada se pide una vez y la segunda sale de la caché.
2. Una respuesta de la temporada actual conserva la vigencia de la API.
3. Una respuesta de Wikipedia con `Age` alto igual queda vigente.
4. Con el servidor caído, se devuelve la copia vencida; sin copia, llega el error.
5. Un 429 con `Retry-After: 1` se reintenta una vez; con uno de 60 no espera.
6. Cinco pedidos juntos a Jolpica: el quinto sale después de un segundo.
7. Posiciones con `StandingsLists` vacío devuelven una lista vacía.
8. La paginación junta todas las páginas.
9. Un título de Wikipedia con tilde llega sin codificarse dos veces.
10. Los pedidos del recorrido de la tabla suman 15, y 0 al repetirlo.

A mano, en el emulador:

- Una carrera reciente, una con sprint, una temporada y una carrera anteriores a 1958.
- Modo avión con pantallas ya visitadas y con una nueva, y después "Reintentar" con conexión.
- Las cuatro reglas de la barra de abajo.
- Los favoritos guardados antes de actualizar siguen ahí.

## Fuera de este trabajo

- Tablas de caché en Room y cambios en la base de favoritos.
- Deslizar para actualizar y descargar datos por adelantado.
- Actualizar Kotlin, el plugin de Android u otras librerías.
- Rediseño visual.
- Actualizar sola una pantalla que quedó abierta durante horas. Hoy tampoco pasa.
