# Season analysis: estadísticas de los pilotos en el año

## Objetivo

Explicar cómo le fue a cada piloto en una temporada, más allá de la tabla: cuándo sumó, qué tan rápido fue en clasificación, si le ganó a su compañero, si larga bien y en qué puestos termina. Siempre comparando dos pilotos.

Es la segunda parte de "Season analysis". La primera, **Teams**, está en `2026-12-31-season-analysis-teams-design.md`, y lo que esta spec no aclara funciona igual que ahí.

## Pestañas

- La pantalla pasa a tener dos pestañas, **Teams** y **Drivers**, como las de "Race analysis". Abre en Teams.
- El título pasa de "2024 season: teams" a "2024 season".
- Cada pestaña recuerda sus dos elegidos y empieza desde arriba. La carrera elegida en los gráficos es la misma en las dos.
- El botón "Season analysis" no cambia: desde 1958 y con al menos una carrera corrida.

## Comparación

- Dos selectores con todos los pilotos que corrieron en el año, en el orden de la tabla oficial. Arranca con los dos primeros. Los que no están en la tabla van al final.
- Se usa el apellido. Si dos pilotos del año lo comparten, va con la inicial: "M. Schumacher".
- Magenta para el primero y ocre para el segundo.

## Tarjetas, en orden

### 1. Highlights

- Tabla de dos columnas: victorias, podios, largadas desde el primer puesto, carreras en puntos y abandonos. Debajo de cada nombre, su equipo o sus equipos.
- El mayor de cada fila va en negrita, salvo en abandonos, donde va el menor.
- Los sprints no cuentan, y se aclara.

### 2. Championship

- La curva de puntos de Teams, con una línea por piloto. Se toca igual: "12. British Grand Prix · Verstappen ahead by 84 pts".
- Debajo, los puntos de cada mitad y, si corresponde, el total oficial. En 1988 solo contaban los mejores 11 resultados: Prost sumó 105 y tiene 87; Senna, 94 y 90.

### 3. Qualifying pace

- El gráfico de Teams, con el tiempo de cada piloto en lugar del mejor de su equipo. Misma medida: contra el más rápido, en la última parte que alcanzó.
- Aparece con la misma regla: si hay tiempos en al menos la mitad de las carreras corridas.

### 4. Head to head

Los dos elegidos, mano a mano. Cada fila es una barra partida en dos, con los números escritos:

- **Races:** quién terminó adelante más veces. Cuentan solo las carreras que terminaron los dos. Si no hay ninguna, lo dice.
- **Qualifyings:** quién clasificó adelante más veces, entre las que corrieron los dos.
- **Ritmo:** "Norris was 0.13% faster, usually". Es la mediana de la diferencia en la última parte que corrieron los dos.

Las dos últimas no aparecen cuando no aparece "Qualifying pace".

### 5. Against the teammate

- Lo mismo que Head to head, de cada elegido contra quien corrió en su mismo equipo **en esa misma carrera**. Es la comparación más justa, porque tienen el mismo auto.
- Con varios compañeros, uno por uno, primero con quien más corrió, hasta tres. Leclerc 2024: Sainz y Bearman.
- Si los dos elegidos son compañeros, su duelo no se repite acá cuando da lo mismo que Head to head. Si ninguno tuvo otro compañero, la tarjeta no aparece.
- Un piloto sin compañero lo dice.

### 6. Places gained

Dos partes, porque miden cosas distintas:

**At the start.** Quién larga mejor: del puesto en la grilla al puesto al final de la primera vuelta.

- El promedio por largada, "+0.91", y una barra partida con las veces que ganó, mantuvo y perdió puestos. La barra hace falta porque quien larga primero no puede ganar ninguno.
- Existe desde 2023. Antes, esta parte no aparece.
- No cuentan: las largadas desde boxes, las de quien no completó la primera vuelta y las carreras con bandera roja en la vuelta 1 (Suzuka y Mónaco 2024, Spa 2025), porque se vuelve a largar. Se aclara debajo, con cuántas largadas se contaron: "In 22 starts".

**From the grid to the finish.** Todos los años: cuántos puestos ganó en promedio hasta la meta.

- Se compara **solo entre los que terminaron**, renumerados en la grilla y en la llegada. Así el abandono de otro no regala puestos: Magnussen 2024 baja de +1,3 a +0,4.

### 7. Results

- Histograma de los puestos en que terminó cada uno: el primero hacia arriba y el segundo hacia abajo, como el de ritmo de "Race analysis". Una barra por puesto y, al final, "Out" con las carreras que largó y no terminó clasificado.
- El eje llega hasta el peor puesto de los dos. Cada barra más alta lleva su número.

## Datos

| Dato | Pedido | Cuántos |
|---|---|---|
| Resultados, sprints, clasificaciones y calendario | ya los pide Teams | 0 |
| Tabla de pilotos | ya la pide la temporada | 0 |
| Carreras del año en OpenF1 | `sessions`, ya existe en la app | 1 |
| Comienzo de la vuelta 2 de todos los autos, todo el año | `laps?lap_number=2`, entre la primera y la última sesión, nuevo | 1 |
| Banderas rojas en la vuelta 1, todo el año | `race_control?flag=RED&lap_number=1`, nuevo | 1 |

- **El orden al final de la vuelta 1** es el orden en que cada auto empieza la 2. Comprobado contra la otra API en Australia, Gran Bretaña y Qatar 2024: coinciden los 56 autos.
- Los tres pedidos van a OpenF1, así que no suman al tope de unos 20 por minuto de Jolpica. El más grande pesa unos 100 KB comprimido.
- Un 404 de OpenF1 significa que no hay datos: sin banderas rojas es lo normal (2023 y 2026).
- Se piden al abrir la pantalla, junto con lo demás, pero **no la frenan**: las otras tarjetas se muestran sin esperarlos.
- Cada carrera se une con la de OpenF1 por la fecha, con un día de tolerancia, como ya hace la app.
- Falta alguna carrera: Miami 2025 no tiene vueltas. Se calcula con las que hay.

## Código

- `data/f1/season/DriverSeason.kt`: modelo ya calculado de cada piloto, con su mano a mano contra cualquier otro.
- `functions/getDriverSeasons.kt`: función pura con resultados, sprints, clasificaciones y tabla oficial.
- `functions/getSeasonStarts.kt`: función pura que da los puestos ganados en cada largada, con resultados, vueltas y banderas.
- `TeamSeason` y `DriverSeason` comparten una interfaz con lo que usan las dos tarjetas comunes: nombre, puntos por carrera, mitades, total oficial y ritmo de clasificación. Así "Championship" y "Qualifying pace" se escriben una sola vez.
- El cálculo del ritmo de clasificación pasa a servir para agrupar por equipo o por piloto.
- `seasonAnalysis/DriverCards.kt`: las tarjetas nuevas. La pantalla suma las pestañas. Todas las piezas con `@Preview`.
- Sin librerías nuevas.

## Si falta algo

- **Fallan los resultados, los sprints o alguna tabla:** mensaje y botón para reintentar, como ahora.
- **Fallan las clasificaciones:** el aviso con su botón en "Qualifying pace", y los mano a mano muestran solo las carreras.
- **Falla OpenF1:** la parte "At the start" lo dice, con un botón para reintentar. El resto funciona.
- **Un piloto sin ninguna largada contada:** se muestra un guion.

## Accesibilidad

- Cada gráfico y cada barra tiene una descripción con sus números, que además están escritos.
- Ningún dato depende solo del color.
- Selectores, pestañas y botones de 48 dp. Modo claro y oscuro, letra al 150% y teléfono acostado.

## Pruebas

- **Unitarias:** puntos con sprints y total oficial distinto; apellidos repetidos; piloto con dos equipos; compañero solo en la misma carrera; varios compañeros; mano a mano sin carreras en común; ritmo en la última parte que corrieron los dos; largada desde boxes, con abandono en la primera vuelta y con bandera roja; carrera sin datos de OpenF1; puestos hasta la meta sin contar abandonos; histograma con los no clasificados.
- **De los pedidos:** rango de sesiones, 404 como vacío y ningún pedido a OpenF1 antes de 2023.
- **De interfaz:** cambiar de pestaña sin perder lo elegido, elegir e intercambiar pilotos, tocar los gráficos, compañeros entre sí, temporada sin largadas, falla solo de OpenF1 y reintento.
- **A ojo en el emulador:** 2024, 2026 (la más reciente), 2007, 1988 (resultados descartados) y 1978 (tres autos por equipo).

Valores de 2024 para comprobar el cálculo:

| | Verstappen | Norris | Leclerc | Hamilton |
|---|---|---|---|---|
| Victorias, podios, primeros en la grilla | 9, 14, 8 | 4, 13, 8 | 3, 13, 3 | 2, 5, 0 |
| En puntos, abandonos | 23 de 24, 1 | 23 de 24, 0 | 21 de 24, 1 | 21 de 24, 2 |
| Ritmo de clasificación por mitades | 0.00% → 0.36% | 0.40% → 0.00% | 0.55% → 0.48% | 0.76% → 0.77% |
| Largada: promedio | +0.36 | -0.55 | +0.64 | +0.91 |
| Largada: ganó, mantuvo, perdió | 9, 12, 1 | 2, 11, 9 | 11, 9, 2 | 14, 5, 3 |
| De la grilla a la meta | +0.48 | -1.08 | +1.04 | +2.09 |

Mano a mano: Verstappen y Norris, 14-9 en carrera, 14-10 en clasificación, 0.12% a favor de Verstappen. Norris y Piastri, 16-8, 20-4 y 0.13% a favor de Norris.

## Fuera de esta versión

- Largadas de los sprints.
- Largadas antes de 2023: la otra API tiene las vueltas desde 1996, pero pide una consulta por carrera y chocaría con su límite.
- Ritmo de carrera, neumáticos y boxes de todo el año.
- Comparar al mismo piloto en años distintos: irá con las estadísticas de carrera de cada piloto.
