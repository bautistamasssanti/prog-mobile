# Season analysis: estadísticas de los equipos en el año

## Objetivo

Explicar cómo le fue a cada equipo en una temporada, más allá de la tabla: cuándo sumó, si el auto mejoró, quién trajo los puntos y cuánto falló. Siempre con la opción de comparar dos equipos.

"Season analysis" va a tener dos partes, **Teams** y **Drivers**. Esta spec cubre solo Teams. Drivers tendrá la suya.

## Cómo se llega

- La ficha de la temporada suma un botón con borde, "Season analysis", debajo de los datos y antes de la primera carrera. El resto de la ficha, las tarjetas y la tabla no cambian.
- El botón aparece desde 1958, el primer campeonato de equipos, y cuando ya se corrió al menos una carrera.
- Ruta nueva `SeasonAnalysis/{year}`. "Atrás" vuelve a la temporada.
- Hasta que exista Drivers no hay pestañas: el título es "2024 season: teams".

## Comparación

- Dos selectores arriba con todos los equipos del año, como en "Race analysis". Arranca con los dos primeros de la tabla oficial. Si elegís en uno el equipo del otro, se intercambian.
- Magenta para el primero y ocre para el segundo, los mismos de "Race analysis". No se usa el color del equipo: antes de 2023 no lo tenemos y hay equipos con colores parecidos.
- Los selectores afectan a todas las tarjetas.

## Tarjetas, en orden

### 1. Highlights

- Tabla de dos columnas: victorias, podios, dobletes y largadas desde el primer puesto. El mayor de cada fila va en negrita.
- La última se llama "Starts from first place" y no "Poles", porque una sanción puede cambiar quién larga primero.

### 2. Championship

- Curva de puntos acumulados, una línea por equipo y un punto por carrera. Los comparados van en su color, más gruesos y con su nombre al final. El resto, en gris fino.
- Debajo, los puntos de cada uno en la primera y la segunda mitad: "McLaren 295 → 371". Con una cantidad impar de carreras, la del medio va en la segunda. Con menos de 6 carreras corridas no aparece.
- Los puntos incluyen los sprints. El resto de las tarjetas cuenta solo carreras, y se aclara.
- **Si la suma de un equipo comparado no da el total oficial, se avisa:** "Official total of McLaren: 0". Una sola regla cubre tres casos reales:
  - sanciones: McLaren 2007 sumó 218 y fue excluido; Racing Point 2020 sumó 210 y quedó en 195;
  - años en que solo contaba el mejor auto: Lotus 1978 sumó 116 y tiene 86;
  - años en que además se descartaban resultados: BRM 1965 sumó 81 y tiene 45.

### 3. Qualifying pace

- Una línea por equipo comparado: a qué porcentaje del más rápido quedó en cada carrera. Arriba, 0 es el mejor. El eje llega hasta 5%; lo que pase de ahí se dibuja en el borde.
- Debajo, la distancia típica (mediana) de cada mitad: "Red Bull 0.00% → 0.36%". Es la mediana para que una clasificación con lluvia no la mueva.
- **Cómo se mide:** el mejor tiempo del equipo en la última parte que alcanzó (Q3, Q2 o Q1) contra el mejor tiempo de todos en esa misma parte. Así no se compara un tiempo de Q1 con uno de Q3, hecho con la pista más rápida.
- Una nota lo aclara: "In the last part each team reached".
- La línea se corta en las carreras sin tiempo. La tarjeta aparece solo si hay tiempos en al menos la mitad de las carreras corridas: no hay ninguno antes de 1994, y en 1996 faltan muchos.

### 4. Who brought the points

- Una barra horizontal por equipo comparado, dividida por piloto, con nombre y porcentaje: "Verstappen 74% · Pérez 26%". El que más sumó va primero.
- Los pilotos de un equipo se distinguen por la intensidad del color y por su nombre escrito.
- Quien corrió y no sumó aparece en el texto con 0%, sin tramo. Un equipo sin puntos dice "No points".

### 5. Race days

- Una barra por equipo comparado con la cantidad de carreras en que puntuaron dos autos o más, uno o ninguno, con su número. Se dice "dos o más" porque hasta los setenta un equipo podía llevar cinco.
- Debajo, los abandonos: "Retirements: 11 of 47 starts".
- Cuenta como abandono solo lo que la API marca así (`R`). Quien rompe cerca del final puede figurar clasificado y no cuenta. No largar, no clasificar o ser descalificado no es un abandono, y los dos primeros tampoco cuentan como largada.

### Elegir una carrera en los gráficos

- Al apoyar el dedo en "Championship" o "Qualifying pace" se elige la carrera más cercana, y al arrastrarlo cambia. Una línea vertical la marca en los dos gráficos a la vez.
- Arriba del gráfico, donde la mano no lo tapa, se lee la carrera y la diferencia entre los dos equipos: "12. British Grand Prix · Ferrari ahead by 7 pts" (acumulada hasta ahí) o "McLaren faster by 0.56%".
- La elección queda al soltar y se saca tocando la misma carrera. Si el gesto era para bajar por la pantalla, no elige nada.
- Si un equipo no tiene tiempo en esa carrera, se dice.

## Datos

| Dato | Pedido | Cuántos |
|---|---|---|
| Resultados de todas las carreras | `{year}/results/`, nuevo | 4 a 6 páginas de 100 |
| Clasificaciones | `{year}/qualifying/`, nuevo, desde 1994 | 2 a 6 páginas |
| Sprints | `{year}/sprint/`, nuevo, solo si el calendario tiene alguno | 1 o 2 páginas |
| Calendario y tabla de equipos | ya los pide la temporada | 0 |

- Se piden al abrir la pantalla, no antes. Una temporada moderna son 12 a 14 pedidos, unos 4 segundos la primera vez, con el límite de 4 por segundo que ya tiene la app. La primera página dice cuántas filas hay y las demás se piden juntas; de a una eran 6 a 8 segundos. Medido el 31/12/2026: la API corta cerca de los 20 pedidos por minuto, aunque no lo documenta, así que dos temporadas nuevas seguidas pueden dar error en la segunda. Lo que ya llegó queda guardado y al reintentar pasado el minuto se completa.
- Después queda en la caché: 30 días si el año terminó. El actual sigue las reglas de siempre.
- Si la API responde que son muchos pedidos, la app ya espera y reintenta.
- **Una carrera puede venir partida entre dos páginas** (pasa en 1965, 1978 y 2007): se juntan por número de fecha antes de calcular.
- Drivers va a usar los mismos pedidos, así que no sumará espera.

## Código

- `ApiService` y `ApiServiceImpl`: los tres pedidos por temporada, con la paginación que ya existe y las carreras partidas unidas.
- `data/f1/season/TeamSeason.kt`: modelo ya calculado de cada equipo.
- `functions/getTeamSeasons.kt`: función pura que lo arma con resultados, sprints, clasificaciones y tabla oficial.
- `seasonAnalysis/`: `SeasonAnalysisViewModel`, `SeasonAnalysisScreen` y `TeamCards`. Todas las piezas visuales con `@Preview`.
- Se reutiliza de `raceAnalysis/`: la tarjeta, los colores, las barras y los selectores, que pasan a aceptar un piloto o un equipo.
- Los gráficos se dibujan con `Canvas` y barras de Compose. Sin librerías nuevas.

## Si falta algo

- **Fallan los resultados o los sprints:** mensaje y botón para reintentar, porque sin ellos los puntos estarían mal.
- **Fallan las clasificaciones:** solo esa tarjeta muestra el aviso con su botón. El resto funciona.
- **Temporada en curso:** se calcula con las carreras corridas.
- **Un solo equipo con datos:** no hay con quién comparar y se muestra solo ese.

## Accesibilidad

- Cada gráfico tiene una descripción con sus datos principales, y los valores clave están escritos.
- Ningún dato depende solo del color.
- Selectores y botones de 48 dp. Modo claro y oscuro, letra al 150% y teléfono acostado, donde el título se desplaza con el contenido.

## Pruebas

- **Unitarias:** suma con sprints, carrera partida entre páginas, total distinto del oficial, mitades con cantidad impar, ritmo por la última parte alcanzada, clasificaciones faltantes, reparto entre tres pilotos, equipo con más de dos autos, abandonos y largadas, dobletes, y equipo sin puntos.
- **De interfaz:** el botón y cuándo no aparece, elegir e intercambiar equipos, aviso del total oficial, temporada sin clasificación, falla solo de las clasificaciones y reintento.
- **A ojo en el emulador:** 2024 (cambio de líder), 2026 (11 equipos), 2007 (exclusión), 1988 (sin clasificación) y 1978 (más de dos autos).

Valores de 2024 para comprobar el cálculo: McLaren 295 → 371, 0.37% → 0.00%, Norris 56%, dos autos en puntos en 22 de 24, 6 victorias y 21 podios. Red Bull 373 → 216, 0.00% → 0.36%, Verstappen 74%, 15 de 24, 9 victorias y 18 podios.

## Fuera de esta versión

- **Drivers**, con el duelo entre compañeros, que va después.
- Ritmo de carrera, neumáticos y tiempos de boxes de todo el año: harían falta varios pedidos por carrera y solo hay datos desde 2023.
- Comparar más de dos equipos o el mismo equipo en años distintos.
- Decir en qué fecha se definió el campeonato: depende del reglamento de puntos de cada año.
