# Página del circuito

## Objetivo
Contar la historia de cada circuito con un criterio: **manda el trazado**. Se desliza entre las versiones que tuvo, y los récords, ganadores y carreras de abajo son los de esa versión. "All layouts" muestra el total.

## Cómo se llega
Desde la fila "Circuit: ..." de cada gran premio, que tenía ese enlace comentado. Abre en el trazado de ese año.

## La pantalla
Título: el nombre del circuito. Debajo, estas tarjetas, en este orden:

| Tarjeta | Contenido |
|---|---|
| **Trazado** (se desliza) | Dibujo, años, largo, curvas y sentido de giro. Orden: "All layouts", el más nuevo y hacia atrás |
| **Lap records** | El de carrera y el de clasificación: tiempo, velocidad media, piloto, equipo y año |
| **Pole time by year** | Ver "El gráfico de la pole" |
| **From pole to win** | Cantidad y porcentaje de victorias largando primero; porcentaje desde los tres primeros; la victoria desde más atrás. Debajo, barras con el puesto de largada de cada ganador: 1 a 10 y "11+" |
| **Winners** | Pestañas Drivers y Teams. Cada uno con su cantidad y todos sus años. Seis filas y "See all" |
| **Highlights** | Final más ajustado, racha más larga, victorias de locales y títulos de pilotos definidos ahí |
| **Races** | Año, ganador y equipo, de la más nueva a la más vieja. Cada fila abre su gran premio. Cinco filas y "See all" |
| **See more** | Enlace a Wikipedia |

Al pie, el crédito a F1DB.

### En "All layouts"
- El dibujo se reemplaza por las miniaturas de todos los trazados. Tocar una lleva a ese trazado.
- **Lap records** muestra los históricos y, debajo, el récord de carrera de cada trazado.
- El gráfico de la pole pasa de tiempo a velocidad media.

Los 41 circuitos que tuvieron un solo trazado no muestran puntos, ni se deslizan, ni tienen "All layouts".

## Los récords
- **De un trazado:** la vuelta de menor tiempo.
- **Históricos: dos, el de menor tiempo y el de mayor velocidad media.** Por tiempo gana el trazado más corto; por velocidad se pueden comparar largos distintos. Si es la misma vuelta, va una sola fila.
- Cada histórico dice de qué trazado es.
- **Velocidad media:** el largo de la pista *en esa carrera*, dividido el tiempo. En 27 trazados el largo cambió un poco con los años.
- **Clasificación:** la mejor vuelta de toda la clasificación, de todas las sesiones, aunque no sea la de la pole. Pasó con 86 poles: en Baréin 2024 Leclerc hizo la mejor vuelta en la segunda ronda y Verstappen la pole.

## El gráfico de la pole
- Un punto por carrera, unidos. Se arrastra el dedo y abajo se lee: año, piloto, equipo, tiempo y **cuánto cambió contra la carrera anterior** en ese trazado.
- **En "All layouts"** muestra km/h. La línea se corta en cada cambio de trazado, marcado con una línea punteada, y no compara a través de ese corte.
- **Tiempos fuera de escala:** los que superan en más de 10 % a la mediana de las cinco carreras de alrededor se dibujan en el borde, con una flecha y su tiempo. No se compara con todo el trazado, porque en los que duraron mucho los primeros años son lentos y normales. En km/h no se corta nada. La app no dice por qué: el clima no está para todos los años.
- **Con menos de tres carreras no se muestra.** Pasa en 49 de los 160 trazados.
- **El tiempo de la pole es el de la última sesión**, el oficial, aunque ese piloto haya ido más rápido antes. En Monza 2017 Hamilton hizo 1:34.660 en la segunda ronda y la pole fue 1:35.554.
- **2005:** en las seis primeras carreras la pole era la suma de dos vueltas. Se usa la mejor de las dos, que F1DB guarda por separado.
- El lector de pantalla lee el punto elegido, y se puede mover de a uno con acciones de accesibilidad, como en los gráficos de la temporada.

## Reglas de las cuentas
- **Ganador compartido:** en tres carreras de los años 50 dos pilotos compartieron el auto ganador. La victoria cuenta para los dos, y la carrera y el equipo una sola vez.
- **Racha:** victorias seguidas de un piloto en las carreras de lo que se está viendo. Ante un empate, la más reciente. Con una sola victoria seguida, la fila no se muestra.
- **Final más ajustado:** solo entre carreras donde el segundo terminó en la misma vuelta.
- **Locales:** pilotos con la nacionalidad del país del circuito.
- **Porcentajes:** sin decimales, siempre con la cantidad al lado ("16 of 27"). Con una sola carrera no se muestra la tarjeta "From pole to win".
- **Qué trazado le toca a cada carrera** lo decide la regla que ya usa el gran premio, incluida la excepción de Sakhir 2020.

## Datos
### Archivo nuevo, `app/src/main/assets/laps.json`
Nuestra API tiene vueltas de carrera desde 2004 y de clasificación desde 1994. **[F1DB](https://github.com/f1db/f1db)** (licencia CC BY 4.0) las tiene desde 1950.

Una fila por carrera: año, ronda, largo, pole, mejor vuelta de clasificación si fue de otro, vuelta rápida y si definió el título de pilotos. Las curvas y el sentido de giro van en `tracks.json`, con cada trazado. Pesa unos 200 KB, y unos 25 KB comprimido.

Comprobado: las 1.172 carreras, los 78 circuitos y los 160 trazados coinciden uno a uno con nuestro calendario y con `tracks.json`. De 88 vueltas rápidas comparadas con la API, las 88 son iguales. La única carrera sin vuelta rápida es Bélgica 2021, que se corrió detrás del auto de seguridad.

Lo escribe `tools/update_tracks.py`, el mismo script de los trazados, a partir de la última versión publicada de F1DB. Falla sin escribir nada si alguna carrera no coincide o si un trazado queda sin récord.

### Cómo se mantiene al día
- **GitHub** corre el script todos los martes y deja los dos archivos en la rama `circuit-data`, que solo tiene la última versión. `main` no cambia.
- **La app** los busca una vez por semana, también cerrada, y los usa sin recompilar. Antes revisa que no haya menos carreras que antes, que cada carrera tenga su trazado, su largo y su pole, y que todos los dibujos se puedan dibujar. Si algo está mal, sigue con los que tiene.
- Una versión nueva de la app puede traer archivos más nuevos que los bajados: usa los que tengan más carreras.
- **Si cambia el formato de los archivos, van a otra rama,** para no romper las versiones ya instaladas.

### Pedidos
| Pedido | Para qué | Cuándo |
|---|---|---|
| Ganadores del circuito | Winners, Races, From pole to win, rachas, locales | Siempre |
| Segundos del circuito | Final más ajustado | Siempre |
| Poles y vueltas rápidas del circuito | Récords y gráfico | Solo si hay carreras más nuevas que el archivo |

Son dos pedidos, y cuatro como mucho. **Un récord nuevo aparece solo**, sin actualizar la app. De las carreras nuevas, tres cosas esperan al archivo: los títulos definidos, el largo si cambió, y la mejor vuelta de clasificación cuando no es la de la pole.

### Si algo falta
- **Sin conexión o si la API rechaza un pedido:** trazados, récords y gráfico salen igual, del archivo. En lugar del resto va el aviso con "Retry", que pide solo lo que faltó.
- **Circuito que todavía no está en los archivos:** se ve lo que da la API, sin la tarjeta del trazado.

## Cómo se arma
- **Cálculo:** una función pura recibe las carreras del circuito y devuelve todo lo que muestra una versión. Se llama igual para un trazado y para el total.
- **Pantalla:** reusa las tarjetas, pestañas, listas, el dibujo del trazado, el gráfico que se recorre con el dedo y "Retry" que ya existen.
- Cada componente nuevo lleva su vista previa.

## Valores de referencia

| Caso | Valor |
|---|---|
| Monza, trazado actual | 27 carreras; 16 desde la pole (59 %); 78 % desde los tres primeros; Antonelli desde el 19.º en 2026 |
| Monza, todos | 76 carreras, 7 trazados, 26 desde la pole (34 %), 11 títulos, Fangio 3 seguidas |
| Monza, récord actual | Carrera 1:20.901, Norris 2025, 257,8 km/h. Clasificación 1:18.792, Verstappen 2025 |
| Monza, históricos | Una sola fila: Norris gana por tiempo y por velocidad |
| Buenos Aires, históricos | Por tiempo 1:11.220, Fittipaldi 1973. Por velocidad 1:45.287, Piquet 1981, 204 km/h |
| Monza 1971 | 1:23.800, Pescarolo; final más ajustado, 0,01 s |
| Mónaco | 34 de 72 desde la pole (47 %); Senna, 5 seguidas |
| Silverstone | 25 victorias locales en 61 carreras |
| Madring | Una carrera: sin gráfico ni "From pole to win" |

## Pruebas
- **Cálculo:** los valores de la tabla, los empates, el ganador compartido y un récord nuevo que llega por la API.
- **Archivo:** todas las carreras, todos los trazados con récord, y las poles de 2005 corregidas.
- **Pedidos:** la cantidad exacta, y qué queda si cada uno falla.
- **Pantalla:** deslizar cambia las tarjetas, las que se ocultan, tocar una carrera y recorrer el gráfico.
- **En el emulador:** Monza, Buenos Aires, Mónaco y Madring; en oscuro, claro y con letra al 150 %.

## Fuera de esta spec
- Un buscador o una lista de circuitos.
- Abandonos, autos de seguridad y clima históricos.
- La página del gran premio como torneo, que puede pasar por varios circuitos.
- Corregir en el reporte los campeones hasta 1990 con los datos de F1DB. Es un cambio chico y va aparte.
