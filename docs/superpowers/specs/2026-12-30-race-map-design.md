# Race map: la carrera animada sobre el circuito

## Objetivo

Ver una carrera completa, vuelta por vuelta: los autos girando sobre el trazado y una tabla de posiciones sincronizada que muestra sobrepasos, paradas y abandonos. Disponible para las carreras desde 2023, igual que "Race story".

## Pantalla

Se abre con el botón "Race map" de la tarjeta "Race story", que ya aparece solo cuando hay datos. Ruta nueva `RaceMap/{year}/{round}`. La reproducción arranca sola al terminar la carga.

De arriba hacia abajo:

1. **Nombre y año de la carrera.**
2. **Dos tarjetas que se deslizan de costado:** primero el mapa, después la tabla. Debajo, los dos puntos indicadores. Las dos muestran siempre el mismo instante.
3. **Controles fijos, fuera de las tarjetas:** pausa y reproducción, barra de vueltas, "Lap 31 of 71" y velocidad, en un menú: 0.25×, 0.5×, 1×, 2×, 4× y 8×. Con safety car o bandera roja, el estado aparece junto al número de vuelta, en la misma línea.

### Tarjeta del mapa

- Arriba, los tres primeros. Abajo queda un lugar reservado para el aviso de sobrepaso, así nunca tapa el circuito.
- El circuito se gira 90° cuando así entra más grande.
- Con el teléfono acostado, las tarjetas ocupan todo el alto y el título y los controles van a la derecha. Sin eso no quedaba lugar para el circuito.
- Una línea a cuadros marca dónde empieza la vuelta.
- Cada auto es un punto del color de su equipo con borde blanco. El líder lleva su sigla.
- Al tocar un auto, o su fila en la tabla, queda resaltado en magenta en las dos tarjetas, con su sigla y por encima del resto. Otro toque lo saca. Hay uno solo a la vez. En el mapa se toma el auto más cercano al dedo.
- Los doblados (una vuelta entera o más detrás del líder en ese momento) se ven más oscuros, con la referencia "Darker: lapped cars".
- En un sobrepaso, los dos autos llevan su sigla, una a cada lado, y el que pasa, además, un anillo verde. A 4× y 8× queda solo el anillo, porque hay demasiados a la vez.
- Un auto en boxes se ve hueco. Uno que abandonó desaparece.

### Tarjeta de la tabla

- Cada fila: puesto, color del equipo, sigla, apellido y neumático (color y letra, como en "Race story").
- "PIT" para quien está en boxes. "OUT" y fila apagada para quien dejó de correr, también si lo clasificaron igual o lo descalificaron en plena carrera.
- Si no entran todas las filas (22 autos o letra grande), la tabla se desplaza hacia abajo.
- **Al pie, siempre:** "Positions on track. Penalties and disqualifications after the race are not included."

### Animaciones

- **Cambio de puesto:** la fila siempre se desliza a su lugar nuevo, también si el auto cae por una parada.
- **Sobrepaso en la pista:** durante 2 segundos la fila se pone verde con "▲ NOR", el auto lleva el anillo y el mapa avisa "Hamilton passes Norris · P5". Si llega otro sobrepaso, su aviso reemplaza al anterior. A 4× y 8× no hay aviso escrito, porque no daría tiempo a leerlo.
- **Al mover la barra** no hay destellos: todo pasa directo al instante elegido.

## Reloj

- **Cada vuelta del líder dura 10 segundos** a 1×. Todo lo demás se ubica por la hora real dentro de esa vuelta.
- El inicio de cada vuelta del líder es el primer auto que la empieza. El reloj termina cuando el líder cruza la meta.
- **Las esperas por bandera roja se descuentan.** San Pablo 2024 estuvo detenida 25 minutos dentro de la vuelta 33, y esa vuelta también dura 10 segundos. En Mónaco 2024 la espera quedó antes del primer dato de vueltas, así que no aparece.
- La barra va de vuelta en vuelta. Empieza en la primera que tenga datos de al menos tres cuartos de los autos y, si no es la 1, se avisa: en Miami 2025, "Laps 1–25 are not available". La vuelta 25 no sirve porque solo tiene 10 autos y falta el líder.
- Al salir de la app se pausa. Mientras se reproduce, la pantalla no se apaga. Girar el teléfono no pierde el instante.

## Datos

De OpenF1. Con "Race story" ya cargada son 4 pedidos nuevos; el resto sale de la caché.

| Dato | Uso | Pedido |
|---|---|---|
| `laps` de todos los pilotos | reloj y lugar de cada auto | nuevo |
| `position` | orden de la tabla | nuevo |
| `overtakes` | quién pasó a quién | nuevo |
| `location` de un auto en una vuelta | trazado del circuito | nuevo |
| `pit`, `race_control`, `stints` | boxes, esperas, neumáticos | ya lo pide "Race story" |
| `drivers` | color del equipo (`team_colour`), sigla y apellido | ya lo piden las prácticas |

- **Trazado:** los puntos por los que pasó el auto de la vuelta más rápida que tenga los tres sectores y no salga de boxes.
- **Lugar de cada auto:** se reparte cada sector de su vuelta sobre el mismo sector del trazado. Sin sectores completos, se reparte la vuelta entera. En una muestra de Austria 2024, la mitad de las veces el error fue de 6 metros o menos y el 90%, de 23 o menos. Pedir la posición real de todos los autos sería más exacto, pero son muchísimos más datos.
- **Orden de la tabla:** el de `position`, que es el oficial en ese momento. Coincide con el orden del mapa entre el 93% y el 95% de las veces; cuando no, manda la tabla. Al final puede diferir del resultado oficial por sanciones o descalificaciones posteriores a la carrera, y la tabla lo aclara al pie.

### En boxes

La hora de cada parada en `pit` es la de **salida**. El auto está en boxes desde esa hora menos `lane_duration`. Sin `pit` (Australia 2023) se usa la vuelta marcada `is_pit_out_lap`: desde 5 segundos antes de que empiece hasta 20 después.

### Qué es un sobrepaso en la pista

Cada fila de `overtakes`, salvo que:

- alguno de los dos esté en boxes, o entre o haya salido en los últimos segundos (la vuelta de salida cuenta desde 30 segundos antes de empezar hasta 45 después);
- sea sobre un auto que ya abandonó;
- ocurra en la vuelta 1, o desde una bandera roja hasta el final de la primera vuelta que empieza después de ella. Ahí cambian muchos puestos a la vez, y las filas se mueven sin destello.

Con esa regla quedan 44 de 120 en Silverstone 2024 y 7 de 47 en Mónaco 2024. Un auto que pierde el puesto por un problema también cuenta, porque la API no lo distingue.

## Código

- `data/openf1/OpenF1.kt`: más campos en `OpenF1Lap` y `OpenF1Driver`; clases nuevas para posición, sobrepaso y ubicación.
- `data/f1/race/RaceMap.kt`: el modelo ya calculado, sin fechas ni textos de la API.
- `functions/getRaceMap.kt`: arma el modelo a partir de los datos. Funciones puras: qué muestra la pantalla en un instante dado.
- `ApiServiceImpl.getRaceMap(...)`: hace los pedidos y reutiliza `getRaceStory` para neumáticos y banderas.
- `raceMap/`: `RaceMapViewModel` (carga, reloj, velocidad), `RaceMapScreen`, `CircuitCard`, `PositionsCard`, `PlaybackControls`. Todas las piezas visuales con `@Preview`.
- El mapa se dibuja con `Canvas` y solo se redibuja en cada cuadro. La tabla se recompone únicamente cuando cambia algo de lo que muestra. Las filas se mueven con las animaciones que ya trae Compose. Sin librerías nuevas.
- El `Carousel` actual tiene alto fijo y tarjetas cuadradas, así que esta pantalla usa `HorizontalPager` directo.

## Si falta algo

- **Sin trazado:** queda solo la tabla.
- **Sin sobrepasos:** las filas se mueven sin destellos.
- **Sin posiciones:** se usa el orden por vuelta y lugar en el circuito.
- **Sin vueltas, o si falla la carga:** mensaje y botón para reintentar.

## Accesibilidad

- El mapa se describe con la vuelta y los tres primeros. No se anuncia cada cambio, porque serían demasiados.
- Botones y velocidades con nombre y tamaño táctil de 48 dp. La barra anuncia la vuelta.
- El sobrepaso no depende solo del color: lleva "▲" y la sigla.
- Se ve bien en modo claro y oscuro y con letra al 150%.

## Pruebas

- **Unitarias, sobre `getRaceMap`:** duración de vuelta constante, espera por bandera roja descontada, primeras vueltas ausentes, lugar del auto con y sin sectores, boxes con y sin `pit`, cada excepción de los sobrepasos, orden en un instante, abandono y giro del circuito.
- **De interfaz:** pausa, cambio de velocidad, barra, deslizar entre tarjetas, reintento y carrera sin trazado.
- **A ojo en el emulador:** Austria 2024 (muchos cambios), San Pablo 2024 (bandera roja), Miami 2025 (faltan vueltas), Australia 2023 (sin boxes) y una de 2026 (22 autos).

## Fuera de esta versión

- Seguir a un piloto elegido.
- Saltar a una vuelta desde "Race story".
- Carreras anteriores a 2023, sprints y clasificación.
