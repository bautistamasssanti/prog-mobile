# Race analysis: estadística avanzada de un Gran Premio

## Objetivo

Explicar una carrera más allá del resultado: quién fue rápido de verdad, dónde se ganaron los puestos y dónde se ganó la pole, con gráficos y la opción de comparar dos pilotos. Disponible desde 2023, igual que "Race story".

Son dos piezas:

1. **"Gap to the leader"**, tercera tarjeta deslizable del mapa animado.
2. **"Race analysis"**, pantalla nueva con tres pestañas: Pace, Race y Qualifying.

## Cómo se llega

- La tarjeta "Race story" del Gran Premio pasa a tener dos botones: "Race map" (relleno) y "Race analysis" (con borde). Van lado a lado, o uno debajo del otro si con letra grande no entran.
- La tarjeta ya aparece solo cuando hay datos, así que el botón no lleva a una pantalla vacía.
- Ruta nueva `RaceAnalysis/{year}/{round}`. "Atrás" vuelve al Gran Premio.

## Tarjeta "Gap to the leader"

- Una línea por piloto con los segundos que lo separan del líder al terminar cada vuelta. El líder va arriba, en 0.
- El eje llega hasta 60 segundos. Quien está más lejos sale del gráfico. Si nadie llega a 60, se ajusta al máximo.
- Los cinco primeros del resultado van en el color de su equipo, con su sigla a la derecha. El resto, en gris fino y sin sigla. Las siglas se separan para no encimarse. Quien abandonó lleva "out".
- El piloto resaltado en el mapa o en la tabla va en magenta, más grueso, por encima del resto y con sus paradas marcadas con un círculo.
- El segundo auto de un mismo equipo entre los cinco lleva línea punteada, porque el color es el mismo.
- Safety car, virtual safety car y bandera roja sombrean sus vueltas, con su nombre.
- La línea se corta en las vueltas con bandera roja y la siguiente: unos autos las cierran antes de la espera y otros después, y daba diferencias falsas de hasta 50 segundos (Australia 2023).
- Una línea vertical marca la vuelta actual y se mueve con los controles. Tocar el gráfico lleva a esa vuelta. No se arrastra, porque ese gesto cambia de tarjeta.
- Sin trazado del circuito, el mapa queda con dos tarjetas: tabla y brecha.

### Puestos ganados en boxes

Debajo del gráfico, "Places won in the pits": quién pasó a quién, "Undercut" si paró antes u "Overcut" si paró después, y las dos vueltas. Un duelo cuenta cuando:

- los dos paran con entre 1 y 6 vueltas de diferencia, y el primero no vuelve a parar en el medio;
- estaban a menos de 4 segundos al terminar la vuelta anterior a la primera parada;
- al terminar la vuelta siguiente a la segunda parada, el orden cambió;
- no hubo bandera roja entre la primera parada y la vuelta siguiente a la segunda.

Dos aclaraciones evitan presentar como estrategia lo que no lo fue:

- **"Long stop"**, si el que perdió el puesto tardó en boxes 5 segundos más que la mediana de la carrera. En Austria 2024, Albon pasó a Alonso, que estuvo 12 segundos de más.
- **"Safety car"**, si hubo uno, real o virtual, entre las dos paradas. En Japón 2026 explica varios cambios.

Si no hubo ninguno, el apartado no aparece. Si no entran, la tarjeta se desplaza hacia abajo.

## Pantalla "Race analysis"

Nombre y año de la carrera arriba y tres pestañas. Cada pestaña se desplaza hacia abajo si no entra.

### Comparación

- Dos selectores arriba, en Pace y Qualifying. La elección es la misma en las dos.
- Arranca con los dos de mejor ritmo. Si elegís en uno al piloto del otro, se intercambian.
- Magenta para el primero y ocre para el segundo, nunca el color del equipo, porque dos compañeros se verían iguales. Oscuro: el magenta de "Race map" y `#C2971F`. Claro: `#C2007B` y `#7A5B00`. Los dos pares se distinguen con daltonismo.

### Pace

- **"Lap by lap":** histograma espejado, el primero hacia arriba y el segundo hacia abajo, con el mismo eje. Barras de 0,25 segundos, o de 0,5 si harían falta más de 14. Marca el promedio de cada uno y la barra más alta con su cantidad de vueltas. Debajo: "Verstappen was faster in 32 of 58 laps", solo con las vueltas válidas de los dos.
- **"Race pace":** barras con la diferencia de ritmo promedio contra el más rápido, para todos. Los dos comparados llevan su color. Tocar una barra pone a ese piloto como segundo.
- Una nota aclara "Traffic still counts".

**Cómo se mide.** Cada vuelta se compara con la mediana de todos los autos en esa misma vuelta, y así se descuenta buena parte del combustible. Con la mediana de los tiempos sueltos, Leclerc salía como el más rápido de Hungría 2024; así salen Piastri y Norris, que terminaron primero y segundo.

No cuentan:

- la vuelta 1, la de entrada y la de salida de boxes;
- las vueltas con safety car, virtual safety car o bandera roja, y la siguiente;
- las vueltas con menos de 8 autos válidos;
- las vueltas cuya mediana supera en más de 5% a la de las vueltas cercanas (hasta 5 para cada lado). Se compara con las cercanas y no con toda la carrera por la lluvia: con toda la carrera, Silverstone 2024 perdía 12 de 48 vueltas, y así pierde una;
- la vuelta de un auto que se aleja más de 5% de la mediana, por un error o un problema.

El promedio y el orden incluyen solo a quien tiene al menos la mitad de las vueltas válidas. El resto se puede comparar igual, pero en la lista va al final con "Not enough laps".

### Race

- **"Laps led":** una franja con quién iba primero al terminar cada vuelta, en el color del equipo y con la sigla si entra, y el total de cada uno con su nombre.
- **"First lap":** barras de puestos ganados y perdidos entre la largada y el final de la vuelta 1, con "8 → 6". Verde con "▲" y rojo con "▼". Quien no cambió no aparece. Quien largó desde boxes figura como "Pit lane", sin barra. Quien abandonó en esa vuelta, como "Out".
- Si faltan las primeras vueltas (Miami 2025) o hubo bandera roja en la primera (Mónaco 2024), "First lap" no aparece. "Laps led" cuenta solo las vueltas con datos y avisa cuáles faltan.

### Qualifying

- **"Where the time was won":** tres barras, una por sector, hacia el lado del más rápido de los dos y con la diferencia en milésimas. Debajo, la diferencia total.
- **"Sectors":** todos los pilotos en orden de clasificación, con sus tres sectores y la diferencia con la pole. El mejor de cada sector va en violeta y en negrita.
- La vuelta de cada piloto es la que coincide con su tiempo oficial de la última parte que corrió (Q3, Q2 o Q1), no la más rápida de los datos, porque ahí también están las anuladas. En 9 clasificaciones de 2023 a 2026 coincidieron los 184 tiempos, y 19 pilotos tenían una vuelta anulada más rápida.
- Si los dos comparados no llegaron a la misma parte, se aclara, porque la pista cambia: "Q3 against Q1".
- Si Jolpica no trae los tiempos (Miami 2025), salen de OpenF1, igual que en el Gran Premio.
- La tabla separa Q3, Q2 y Q1, porque quien llegó a Q3 va antes aunque su vuelta haya sido más lenta.
- Sin tiempo oficial, el piloto no tiene sectores y se avisa "No time in qualifying".

## Datos

| Dato | Uso | Pedido |
|---|---|---|
| `laps` de la carrera | ritmo, líderes, primera vuelta, brecha | el mismo del mapa |
| `laps` de la clasificación | sectores | nuevo, solo en "Race analysis" |
| `pit`, `race_control`, `stints`, `sessions` | paradas y vueltas a descartar | ya los pide "Race story" |
| `drivers` | color del equipo | el mismo del mapa |
| Resultados y clasificación de Jolpica | orden, largada, tiempos oficiales | ya los pide el Gran Premio |

La tarjeta de brecha no suma pedidos. La pantalla suma uno si ya se vio el mapa y dos si no; `drivers` puede estar o no en la caché. Nada de esto se pide si no se abre una de las dos pantallas.

## Código

- `data/f1/race/RaceMap.kt`: suma las brechas por vuelta de cada piloto y los duelos de boxes.
- `functions/getRaceMap.kt`: los calcula con el mismo reloj, sin las esperas por bandera roja.
- `data/f1/race/RaceAnalysis.kt`: modelo ya calculado de las tres pestañas.
- `functions/getRaceAnalysis.kt`: funciones puras que lo arman.
- `ApiServiceImpl.getRaceAnalysis(...)`: hace los pedidos y reutiliza `getRaceStory`.
- `raceMap/GapCard.kt`: la tercera tarjeta.
- `raceAnalysis/`: `RaceAnalysisViewModel`, `RaceAnalysisScreen` y un archivo por pestaña. Todas las piezas visuales con `@Preview`.
- Los gráficos se dibujan con `Canvas` y barras de Compose. Sin librerías nuevas.

## Si falta algo

- **Sin vueltas de la carrera, o si falla la carga:** mensaje y botón para reintentar.
- **Sin vueltas de la clasificación:** solo la pestaña Qualifying muestra el aviso. Las otras dos funcionan.
- **Sin `pit`** (Australia 2023): no hay duelos ni círculos. Las vueltas de boxes se reconocen por `is_pit_out_lap`.
- **Sin color de equipo:** gris.

## Accesibilidad

- Cada gráfico tiene una descripción con sus datos principales. Las barras se leen de a una, con piloto y valor.
- Ningún dato depende solo del color: hay siglas, nombres, flechas y valores escritos.
- Selectores, pestañas y botones de 48 dp. Modo claro y oscuro, letra al 150% y teléfono acostado.

## Pruebas

- **Unitarias:** cada vuelta que no cuenta para el ritmo, lluvia, mínimo de vueltas, comparación con vueltas en común, líderes, primera vuelta con largada desde boxes y con datos faltantes, vuelta de clasificación con una anulada más rápida, brecha con bandera roja, y cada condición y aclaración de los duelos.
- **De interfaz:** los dos botones, pestañas, elegir e intercambiar pilotos, tocar el gráfico para ir a una vuelta, clasificación sin datos y reintento.
- **A ojo en el emulador:** Austria 2024, Silverstone 2024 (lluvia), San Pablo 2024 (bandera roja), Miami 2025 (faltan vueltas), Australia 2023 (sin boxes) y Japón 2026 (22 autos).

## Fuera de esta versión

- Desgaste de neumáticos, regularidad, velocidad máxima, vuelta ideal, tiempo en tráfico y mejora de Q1 a Q3: con estos datos dan resultados engañosos o dicen poco.
- Comparar más de dos pilotos, sprints y carreras anteriores a 2023.
- Compañeros de equipo en la temporada y trayectoria del piloto, que van en sus propias pantallas.
