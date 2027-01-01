# Season analysis: la pelea por el título

## Objetivo

Contar cómo se definió el campeonato de un año: quién lideró, cuándo cambió la punta y quién hubiera ganado con los puntajes de otras épocas.

Es la tercera pestaña de "Season analysis", **Title**, después de Teams y Drivers. A diferencia de ellas no compara a dos elegidos: cuenta el año entero, así que no tiene selectores arriba.

## Tarjetas

### 1. Title fight

- Un botón de dos opciones, **Drivers** y **Teams**. Arranca en Drivers.
- **El resumen, en texto:** "3 led the championship. The lead changed 4 times." y "Räikkönen led from round 17 to the end", o "Verstappen led from start to finish".
- **Quién lideró cada fecha:** una fila por líder, con su nombre, cuántas fechas lideró y un casillero marcado por cada una. Va primero quien más lideró. Así se ve la alternancia sin depender de colores.
- **La ventaja:** un gráfico con los puntos que el líder le sacaba al segundo después de cada carrera. Se toca como los otros: "17. Brazilian Grand Prix · Räikkönen leads Hamilton by 1 pts".
- La carrera elegida es la misma que en las otras pestañas.
- Con igualdad de puntos lidera quien tiene más victorias; si siguen iguales, más segundos puestos, y así. Se aclara: "Level on points, Räikkönen ahead on results".

**Cómo se calcula.** Con los puntos reales de cada carrera, sprints incluidos, y **con la regla de descartes de ese año** aplicada a lo corrido hasta cada fecha. Sin eso, 1988 terminaría con Prost de líder.

**Teams aparece desde 1979.** Antes solo sumaba el mejor auto de cada equipo y había descartes, así que el botón no está y la tarjeta muestra pilotos.

Si el líder final no coincide con el campeón oficial, por una sanción, se avisa: "Official champion: Ferrari" (equipos, 2007).

### 2. Other points systems

- **Un selector** con todos los reglamentos que hubo. El primero, y el que se ve al abrir, es **"As it was"**: la tabla oficial.
- Cada opción lleva sus años y su regla: "1982–1990 · 9-6-4-3-2-1, best 11 of 16".
- **El resultado:** los diez primeros con sus puntos y, al lado, cuántos lugares ganan o pierden respecto de la tabla oficial.
- **El resumen, siempre visible:** con cuántos reglamentos gana cada uno. "Champion: Prost with 12 systems, Senna with 11".

## Los reglamentos

Fuente: "List of Formula One points systems", Wikipedia, leída el 31/12/2026. Son 23 distintos; los años con la misma regla van juntos.

| Años | Puntos | Resultados que cuentan |
|---|---|---|
| 1950–1953 | 8-6-4-3-2, y 1 por vuelta rápida | 4 de 8 |
| 1954–1957 | igual | 5 de 8 |
| 1958 | igual | 6 de 11 |
| 1959 | igual | 5 de 9 |
| 1960 | 8-6-4-3-2-1 | 6 de 10 |
| 1961, 1962 y 1966 | 9-6-4-3-2-1 | 5 de 9 |
| 1963–1965 | igual | 6 de 10 |
| 1967, 1969 y 1971 | igual | 5 de las primeras 6 y 4 de las últimas 5 |
| 1968 y 1972 | igual | 5 de 6 y 5 de 6 |
| 1970 | igual | 6 de 7 y 5 de 6 |
| 1973–1974 | igual | 7 de 8 y 6 de 7 |
| 1975 | igual | 6 de 7 y 6 de 7 |
| 1976 y 1978 | igual | 7 de 8 y 7 de 8 |
| 1977 | igual | 8 de 9 y 7 de 8 |
| 1979 | igual | 4 de 7 y 4 de 8 |
| 1980 | igual | 5 de 7 y 5 de 7 |
| 1981 | igual | 10 de 15 |
| 1982–1990 | igual | 11 de 16 |
| 1991–2002 | 10-6-4-3-2-1 | todos |
| 2003–2009 | 10-8-6-5-4-3-2-1 | todos |
| 2010–2013, 2015–2018 y desde 2025 | 25-18-15-12-10-8-6-4-2-1 | todos |
| 2014 | igual, con la última carrera doble | todos |
| 2019–2024 | igual, y 1 por vuelta rápida a quien termina entre los diez | todos |

En 1950, 1951, 1953 y 1955 hubo un par de carreras más o menos; se toma el valor más común de su grupo.

### Cómo se aplican a otro año

- **Descartes en proporción.** "11 de 16" en un año de 24 carreras son 17. En los partidos en dos, también se reparte en proporción dónde termina la primera parte. El total de carreras es el del calendario, aunque el año no haya terminado.
- **En su propio año no se recalcula.** El reglamento de la temporada que se mira no está en la lista: es "As it was". Así 1958 respeta el punto de la vuelta rápida que le dio el título a Hawthorn.
- **Cuenta el puesto en que cada uno figura clasificado.** Las carreras que dieron la mitad de los puntos también dan la mitad acá: se reconocen porque el ganador sumó la mitad de lo que correspondía.
- **Los sprints no cuentan**, porque esos reglamentos no los tenían. Se aclara.
- **La vuelta rápida** está en la API desde 2004. Antes, ese punto no se suma y se aclara.
- La igualdad se resuelve como en la pelea por el título.

Una nota chica recuerda que es un juego: "Drivers would have raced differently under other rules".

## Datos

No hay pedidos nuevos. Salen de los resultados, los sprints, el calendario y las tablas que la pantalla ya descarga.

## Código

- `data/f1/season/PointsSystem.kt`: la lista de reglamentos (años, puntos, vuelta rápida, descartes) y cómo se aplican.
- `functions/getTitleFight.kt`: función pura que da el líder y su ventaja después de cada carrera.
- `functions/getSystemStandings.kt`: función pura que da la tabla con un reglamento, y el campeón con cada uno.
- `seasonAnalysis/TitleCards.kt`: las dos tarjetas. El gráfico es `SeasonChart`, sin cambios.
- Todas las piezas con `@Preview`. Sin librerías nuevas.

## Si falta algo

- **Una sola carrera corrida:** el resumen dice quién lidera, y el gráfico muestra un punto.
- **Año en curso:** "leads" en lugar de "led to the end", y los reglamentos se aplican a lo corrido.
- **Fallan los resultados:** el mensaje de siempre, para toda la pantalla.

## Accesibilidad

- Cada fila de líderes se lee como "Hamilton, 13 races: 4 to 16".
- El gráfico se recorre carrera por carrera con el lector de pantalla, como los otros.
- Selector y botones de 48 dp. Modo claro y oscuro, letra al 150% y teléfono acostado.

## Pruebas

- **Unitarias:** descartes simples y en dos partes, en su año y en proporción; año en curso; última carrera doble; vuelta rápida con y sin el límite de los diez; carrera con medio puntaje; no clasificados; igualdad por victorias y por segundos puestos; líder con descartes; cambio de punta en la última; sprints solo en la tabla real; el reglamento propio fuera de la lista.
- **De interfaz:** elegir un reglamento y volver a "As it was", tocar el gráfico, cambiar a Teams y que no esté antes de 1979, letra grande.
- **A ojo en el emulador:** 2007, 1988, 2024, 2026, 1979 y 1958.

Valores para comprobar el cálculo:

| Año | Fechas de líder | Cambios | Campeón según el reglamento |
|---|---|---|---|
| 2026 | Antonelli 21, Russell 2 | 1 | Antonelli con los 23 |
| 2024 | Verstappen 24 | 0 | Verstappen con los 23 |
| 2007 | Hamilton 13, Räikkönen 3, Alonso 1 | 4 | Räikkönen con los 23 |
| 1988 | Prost 11, Senna 5 | 3 | Prost con 12, Senna con 11 |
| 1979 | Scheckter 10, Laffite 3, Villeneuve 2 | 2 | Scheckter con 19, Villeneuve con 4 |
| 1958 | Moss 5, Hawthorn 5, Musso 1 | 3 | Hawthorn con 18, Moss con 5 |

Con el reglamento de 1991–2002, 1988 da Prost 112 y Senna 102; con el de 2010, 301 y 275.

Las tablas finales recalculadas con la regla propia coinciden con la oficial en todos los pilotos en 1958, 1978, 1979 y 1988. En 1967 difiere uno, Brabham, al que la API le da 48 y la regla 46.

## Fuera de esta versión

- Aplicar otros reglamentos a los equipos: hasta 1978 cambia también qué autos suman.
- Decir en qué fecha se aseguró el título.
- Lo que se suma a Teams y Drivers va en la spec siguiente: boxes del año, largadas por equipo, filas nuevas en "Highlights", puntos en sprints y puntos perdidos por abandonos.
