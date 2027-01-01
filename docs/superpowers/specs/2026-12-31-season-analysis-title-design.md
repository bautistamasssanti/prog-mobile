# Season analysis: la pelea por el título

## Objetivo

Contar cómo se definió el campeonato de un año: quién lideró, cuándo cambió la punta y quién hubiera ganado con los puntajes de otras épocas, para pilotos y para equipos.

Es la tercera pestaña de "Season analysis", **Title**, después de Teams y Drivers. A diferencia de ellas no compara a dos elegidos: cuenta el año entero.

## Controles

Van arriba y valen para las dos tarjetas:

1. **Drivers o Teams**, un botón de dos opciones. Arranca en Drivers.
2. **El reglamento**, un selector. El primero, y el que se ve al abrir, es **"As it was"**. Los demás van del más nuevo al más viejo, con sus años y su regla: "1982, 1984–1990 · 9-6-4-3-2-1, best 11 of 16".
3. **"Count every race"**, un interruptor apagado al abrir. Encendido, ningún reglamento descarta resultados. En 1988 pasa de Senna 90 y Prost 87 a Prost 105 y Senna 94.

Al encenderlo, los reglamentos que solo cambiaban en los descartes quedan iguales y se juntan en uno: la lista de pilotos baja de 28 a 8 y la de equipos, de 19 a 9. Si el elegido se juntó con otros, queda elegido el que lo contiene. Lo mismo al pasar de Drivers a Teams. Los años sin campeonato de equipos (1950 a 1957) vuelven a "As it was".

## Tarjetas

### 1. Title fight

- **El resumen, en texto:** "3 led the championship. The lead changed 5 times." y "Hawthorn led from round 7 to the end", "Räikkönen took the lead in the last race" o "Verstappen led from start to finish".
- **Quién lideró cada fecha:** una fila por líder, con su nombre, cuántas fechas lideró y un casillero marcado por cada una. Va primero quien más lideró. Así se ve la alternancia sin depender de colores.
- **La ventaja:** un gráfico con los puntos que el líder le sacaba al segundo después de cada carrera. Se toca como los otros: "17. Brazilian Grand Prix · Räikkönen leads Hamilton by 1 pts". La carrera elegida es la misma que en las otras pestañas.
- Después de cada carrera se aplica la regla elegida a lo corrido hasta ahí, descartes incluidos.
- Con igualdad de puntos lidera quien tiene más victorias; si siguen iguales, más segundos puestos, y así, mirando solo lo corrido hasta esa fecha. Se aclara: "Level on points, Räikkönen ahead on results".
- En "As it was" y sin el interruptor, si el líder final no es el campeón oficial, por una sanción, se avisa: "Official champion: Ferrari" (equipos, 2007).

### 2. Standings

- Los diez primeros con el reglamento elegido, sus puntos y cuántos lugares ganan o pierden respecto de la tabla oficial. En "As it was" y sin el interruptor es la tabla oficial, tal como la da la API.
- **El resumen, siempre visible:** con cuántos reglamentos gana cada uno. "Champion: Senna with 16 systems, Prost with 12". Sigue a los controles: en 1988, contando todas las carreras, es "Prost with all 8".

## Los reglamentos

Fuente: "List of Formula One points systems", Wikipedia, leída el 31/12/2026. Se guarda **la regla de cada año**, y la app junta sola los años idénticos.

**Puntos por puesto**

| Años | Puntos | Vuelta rápida |
|---|---|---|
| 1950–1959 | 8-6-4-3-2 | 1, solo pilotos |
| 1960 | 8-6-4-3-2-1 | |
| 1961–1990 | 9-6-4-3-2-1. Equipos en 1961: 8 al ganador | |
| 1991–2002 | 10-6-4-3-2-1 | |
| 2003–2009 | 10-8-6-5-4-3-2-1 | |
| 2010 en adelante | 25-18-15-12-10-8-6-4-2-1. En 2014, la última carrera doble | 1 de 2019 a 2024, a quien termina entre los diez; pilotos y equipos |

**Qué autos suman para el equipo:** solo el mejor de cada carrera hasta 1978; todos desde 1979.

**Qué resultados cuentan**

| Año | Cuentan | Año | Cuentan |
|---|---|---|---|
| 1950 | 4 de 7 | 1967, 1969, 1971 | 5 de 6 y 4 de 5 |
| 1951, 1952 | 4 de 8 | 1968, 1972 | 5 de 6 y 5 de 6 |
| 1953 | 4 de 9 | 1970 | 6 de 7 y 5 de 6 |
| 1954, 1959 | 5 de 9 | 1973, 1974 | 7 de 8 y 6 de 7 |
| 1955 | 5 de 7 | 1975 | 6 de 7 y 6 de 7 |
| 1956, 1957, 1961 | 5 de 8 | 1976, 1978 | 7 de 8 y 7 de 8 |
| 1958 | 6 de 11 | 1977 | 8 de 9 y 7 de 8 |
| 1960, 1963–1965 | 6 de 10 | 1979, solo pilotos | 4 de 7 y 4 de 8 |
| 1962, 1966 | 5 de 9 | 1980, solo pilotos | 5 de 7 y 5 de 7 |
| | | 1981, solo pilotos | 10 de 15 |
| | | 1982, 1984–1990, solo pilotos | 11 de 16 |
| | | 1983, solo pilotos | 11 de 15 |

- Los que tienen dos partes cuentan los mejores de la primera mitad del año y los mejores de la segunda.
- Para equipos no hay descartes desde 1979. En 1958, 1959 y 1960 tienen una carrera menos, porque las 500 Millas de Indianápolis no sumaban: 6 de 10, 5 de 8 y 6 de 9.
- Desde 1991 cuentan todos.

### Cómo se aplican a otro año

- **En cualquier sentido.** El formato de 2015 en 1970 suma todos los autos del equipo; el de 1970 en 2024, solo el mejor.
- **Descartes en proporción.** "11 de 16" en un año de 24 carreras son 17. En los partidos en dos, también se reparte en proporción dónde termina la primera parte. El total de carreras es el del calendario, aunque el año no haya terminado.
- **El reglamento del propio año no está en la lista:** es "As it was", con los puntos reales. Así 1958 respeta el punto de la vuelta rápida que le dio el título a Hawthorn, y 2024 incluye los sprints. La excepción son los equipos hasta 1978: ahí los puntos se calculan con la escala, porque los de la API incluyen el punto de la vuelta rápida, que era del piloto.
- **Cuenta el puesto en que cada uno figura clasificado.** Las carreras que dieron la mitad de los puntos también dan la mitad acá: se reconocen porque el ganador sumó la mitad de lo que correspondía.
- **Los sprints no cuentan** en los otros reglamentos, que no los tenían. Se aclara.
- **La vuelta rápida** está en la API desde 2004. Antes, ese punto no se suma y se aclara.
- La igualdad se resuelve como en la pelea por el título.

Una nota chica recuerda que es un juego: "They would have raced differently under other rules".

## Datos

No hay pedidos nuevos. Salen de los resultados, los sprints, el calendario y las tablas que la pantalla ya descarga.

## Código

- `data/f1/season/PointsSystem.kt`: la regla de cada año (puntos, vuelta rápida, autos que suman, descartes, última doble) y la función que junta los años iguales, según pilotos o equipos y según el interruptor.
- `functions/getTitle.kt`: función pura. Con los resultados, la regla y el interruptor da la tabla después de cada carrera. De ahí salen la tabla final, los líderes, las ventajas y el campeón con cada reglamento.
- `seasonAnalysis/TitleTab.kt`: los controles y las dos tarjetas. El gráfico es `SeasonChart`, sin cambios.
- Todas las piezas con `@Preview`. Sin librerías nuevas.

## Si falta algo

- **Una sola carrera corrida:** el resumen dice quién lidera, y el gráfico muestra un punto.
- **Año en curso:** "leads" en lugar de "led to the end", y los reglamentos se aplican a lo corrido.
- **Fallan los resultados:** el mensaje de siempre, para toda la pantalla.

## Accesibilidad

- Cada fila de líderes se lee como "Hamilton, 12 races: 4, 6 to 16".
- El gráfico se recorre carrera por carrera con el lector de pantalla, como los otros.
- Controles de 48 dp. Modo claro y oscuro, letra al 150% y teléfono acostado.

## Pruebas

- **Unitarias, la regla:** cuántos reglamentos quedan en cada caso (28, 8, 19 y 9); años iguales juntos; el elegido al cambiar el interruptor o de pilotos a equipos.
- **Unitarias, el cálculo:** descartes simples y en dos partes, en su año y en proporción; todas las carreras; mejor auto y todos los autos, en los dos sentidos; Indianápolis fuera para equipos; última carrera doble; vuelta rápida con y sin el límite de los diez; carrera con medio puntaje; no clasificados; igualdad por victorias y por segundos puestos; cambio de punta en la última; sprints solo en "As it was"; año en curso.
- **De interfaz:** elegir un reglamento y volver, el interruptor, pasar a Teams, tocar el gráfico, aviso del campeón oficial, letra grande.
- **A ojo en el emulador:** 1958, 1970, 1979, 1988, 2007, 2024 y 2026.

**La pelea, pilotos, "As it was"**

| Año | Fechas de líder | Cambios |
|---|---|---|
| 2026 | Antonelli 21, Russell 2 | 1 |
| 2024 | Verstappen 24 | 0 |
| 2007 | Hamilton 12, Alonso 3, Räikkönen 2 | 5 |
| 1988 | Prost 11, Senna 5 | 3 |
| 1979 | Scheckter 9, Laffite 4, Villeneuve 2 | 3 |
| 1958 | Moss 5, Hawthorn 5, Musso 1 | 3 |

**Con cuántos reglamentos gana cada uno**

| Año | Pilotos, con descartes | Pilotos, todas | Equipos, con descartes | Equipos, todas |
|---|---|---|---|---|
| 2024 | Verstappen 28 | Verstappen 8 | McLaren 14, Red Bull 5 | McLaren 9 |
| 1988 | Senna 16, Prost 12 | Prost 8 | McLaren 19 | McLaren 9 |
| 1979 | Scheckter 23, Villeneuve 5 | Scheckter 8 | Ferrari 19 | Ferrari 9 |
| 1970 | Rindt 27, Ickx 1 | Rindt 7, Ickx 1 | Lotus 13, Ferrari 4, March 2 | Ferrari 4, Lotus 3, March 2 |
| 1958 | Hawthorn 21, Moss 7 | Hawthorn 7, Moss 1 | Vanwall 13, Ferrari 6 | Ferrari 6, Vanwall 3 |

Equipos de 1970 con el reglamento de 2015: March 247, Ferrari 245, Lotus 244.

**Contra las tablas oficiales:** las de pilotos coinciden en 1958, 1978, 1979 y 1988, y las de equipos en 1978, 1979 y 1988. En 1958, 1967 y 1970 la API les da a unos pocos el total sin descartes o con otra regla (Ferrari 1970: 55 en lugar de 52; Brabham, piloto, 1967: 48 en lugar de 46). "As it was" muestra lo que dice la API; el campeón es el mismo.

## Fuera de esta versión

- Decir en qué fecha se aseguró el título.
- Lo que se suma a Teams y Drivers va en la spec siguiente: boxes del año, largadas por equipo, filas nuevas en "Highlights", puntos en sprints y puntos perdidos por abandonos.
