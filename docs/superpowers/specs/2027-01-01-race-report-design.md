# Reporte de la carrera

## Objetivo
Que el reporte cuente qué tuvo de especial cada carrera: un titular propio, un párrafo corto y debajo tarjetas. Hoy son dos oraciones con el podio, iguales para todas.

## Dónde se ve
- **Inicio:** la tarjeta actual, con el titular, una o dos frases y "Read the report".
- **Pantalla nueva "Race report":** se abre desde Inicio y desde cada gran premio, junto a "Race map" y "Race analysis".

## Qué tiene el reporte

| Parte | Contenido | Desde |
|---|---|---|
| Titular, foto del ganador y párrafo | La historia principal y las dos siguientes | 1950 |
| In numbers | Los tres primeros que se conozcan de esta lista: líderes, vueltas lideradas por el ganador, diferencia con el segundo, puesto de largada del ganador y autos que llegaron | 1950, con más opciones desde 2023 |
| Key moments | Cambios de líder, autos de seguridad, bandera roja, lluvia y abandonos de quien iba entre los tres primeros. Tocar uno abre el mapa en esa vuelta | 2023 |
| Up and down | Quién ganó y quién perdió más puestos | 1950 |
| In the championship | Diferencia entre los dos primeros y cambios de puesto en pilotos y equipos | 1950; equipos, 1958 |
| Enlaces | Resultados completos y Wikipedia | 1950 |

## El titular
Se usa la primera regla que se cumple. Las dos siguientes que se cumplan van al párrafo.

| | Regla | Texto |
|---|---|---|
| 1 | Se define el campeonato de pilotos | Antonelli is world champion |
| 2 | El ganador toma la punta en pista en el último 10 % de la carrera y termina esa vuelta adelante | Verstappen wins it on lap 57 of 58 |
| 3 | Primera victoria, o la primera en dos años o más | Hamilton wins for the first time since 2021 |
| 4 | Gana desde el séptimo puesto o más atrás | Verstappen wins from 17th on the grid |
| 5 | Cambia el líder del campeonato de pilotos | Senna takes the championship lead |
| 6 | Se define el campeonato de equipos | Mercedes win the teams' championship |
| 7 | Gana por menos de un segundo | Russell wins by 0.196 s |
| 8 | **Vuelco en el campeonato** | Si la diferencia baja: "{segundo} closes to {n} points of {líder}". Si crece: "{líder} moves {n} points clear of {segundo}" |
| 9 | Cambia el líder del campeonato de equipos | McLaren take the lead of the teams' championship |
| 10 | Lidera todas las vueltas, o todas menos una que no sea la primera | Leclerc leads from start to finish |
| 11 | Primero y segundo del mismo equipo | Red Bull finish first and second |
| 12 | Ninguna | Antonelli wins in Lusail |

### Qué es un vuelco
La diferencia entre los dos primeros del campeonato cambia, en una fecha, por lo menos **lo que vale un segundo puesto ese año**: 18 puntos hoy, 8 en 2007 y 6 en 1988. Tienen que ser los mismos dos pilotos antes y después, y el título tiene que seguir abierto.

El límite sale de medir temporadas completas:

| | 2026 | 2024 | 2007 | 1988 |
|---|---|---|---|---|
| Cambio habitual por fecha | 14 | 8 | 3 | 3 |
| Fechas con vuelco, contando también las posteriores al título | 5 de 23 | 2 de 24 | 3 de 17 | 2 de 16 |

Así aparece pocas veces y vale para cualquier sistema de puntos.

### Cuándo se define un campeonato
- **Lo dice F1DB,** que marca en qué carrera se definió cada título, de pilotos y de equipos. Viene en `laps.json`.
- **En la temporada en curso, que todavía no está en el archivo,** se calcula: la ventaja es mayor que los puntos que quedan, contando los sprints y, de 2019 a 2024, la vuelta rápida.
- **Hasta 1990 se descartaban resultados** y esa cuenta no alcanzaría, pero todas esas temporadas están en el archivo. En 25 de 41 el título de pilotos se definió antes de la última carrera.

## "In the championship"
- Una línea con los dos primeros y cómo cambió la diferencia.
- **Pilotos:** los que cambiaron de puesto y quedaron, o estaban, entre los diez primeros.
- **Equipos:** todos los que cambiaron de puesto.
- Cada fila: nombre, puesto anterior y nuevo, y ▲ o ▼. Si no hubo cambios, se dice.
- En la primera fecha no hay con qué comparar, y la tarjeta muestra solo la diferencia.
- **Siempre con las tablas oficiales de cada fecha, no con sumas propias.** En 2007 McLaren sumó más puntos que nadie pero fue excluido, y una suma lo daría campeón.

## Reglas del texto
- **Solo dice lo que está en los datos.** Nada de "gran maniobra" ni de explicar por qué pasó algo.
- **Sin "he" ni "she":** se repite el apellido. Los datos no lo dicen y en la Fórmula 1 corrieron mujeres.
- Cada frase es un texto con huecos en `strings.xml`, para poder traducirla.

## Datos y pedidos
Una función pura, `getRaceReport(...)`, recibe lo descargado y devuelve el reporte. La usan Inicio y la pantalla nueva.

Pedidos nuevos la primera vez, unos catorce:
- Dos tablas del campeonato de la fecha anterior.
- Las victorias anteriores del ganador.
- Once de OpenF1, que comparten el mapa y el análisis.

Después salen de la copia guardada, con las reglas que ya existen. Inicio muestra enseguida la foto y el campeonato; el titular aparece cuando está listo.

**Si faltan datos,** el reporte sale igual con lo que haya, avisa que llegó incompleto y ofrece "Retry", que pide solo lo que faltó. Un pedido que falla nunca oculta el resto.

## Abrir el mapa en una vuelta
La ruta del mapa suma una vuelta opcional. Abre en pausa, al empezar esa vuelta: al darle play se ve lo que pasó.

## Valores de referencia
Calculados aparte, con los datos reales:

| Carrera | Titular |
|---|---|
| Abu Dabi 2026 | Verstappen wins it on lap 57 of 58 |
| Las Vegas 2026 | Verstappen wins by 0.639 s. La punta cambió de manos en pista decenas de veces, así que no hay un sobrepaso decisivo |
| Ciudad de México 2026 | Antonelli is world champion, aunque ganó Verstappen |
| Gran Bretaña 2024 | Hamilton wins for the first time since 2021 |
| São Paulo 2024 | Verstappen wins from 17th on the grid |
| Azerbaiyán 2024 | McLaren take the lead of the teams' championship |
| Mónaco 2024 | Leclerc leads from start to finish |
| Japón 2024 | Red Bull finish first and second |

Además, Abu Dabi 2026: seis líderes al final de alguna vuelta, dos vueltas lideradas por el ganador, 1.672 s; Bearman de 14.º a 10.º, Hadjar de 1.º a 8.º; Norris pasa de quinto a cuarto y Hamilton de cuarto a quinto.

## Pruebas
- **Cálculo:** una por regla, el orden entre ellas, los valores de referencia, y una carrera sin datos de OpenF1.
- **Pantallas:** las tarjetas, las que se ocultan en años viejos, y que un momento abra el mapa en su vuelta.
- **En el emulador:** Abu Dabi 2026, São Paulo 2024, Brasil 2007, Japón 1988 y Sudáfrica 1970; en oscuro, claro y con letra al 150 %.

## Fuera de esta spec
- Textos escritos por una IA.
- Reportes de la clasificación o del sprint.
- Avisar cuando el reporte está listo.
