# Trazado del circuito según la época

## Objetivo
Que cada gran premio muestre el trazado que se corrió ese año, dibujado siempre en el mismo estilo. Hoy se ve la imagen principal de Wikipedia: el trazado actual aunque la carrera sea de 1970, y en 9 de los 78 circuitos un logo, una foto u otra cosa.

## Dónde va
1. **Pantalla del gran premio (esta spec).** Un gran premio es de un año concreto, así que le corresponde un solo trazado: el de ese año.
2. **Página del circuito (otra spec).** Ahí va la historia: todos los trazados con sus años, y las carreras que se corrieron. Se abre desde la fila "Circuit: ...", que ya tenía ese enlace preparado y comentado en el código. Usa el mismo archivo y el mismo dibujo que se hacen acá.

## Fuente
[f1-circuits-svg](https://github.com/julesr0y/f1-circuits-svg), de julesr0y, licencia CC BY 4.0: 78 circuitos y 160 trazados, con las temporadas de cada uno. 37 circuitos tuvieron más de un trazado.

Comprobado el 2027-01-01 contra las 1172 carreras de Jolpica (1950 a 2026):

| Caso | Carreras |
|---|---|
| Un solo trazado para ese año | 1170 |
| Dos trazados el mismo año | 2: Baréin 2020 |

- **Baréin 2020:** el Gran Premio de Baréin usó el trazado habitual y el de Sakhir, una semana después, el externo. Es el único caso en que el año no alcanza.
- **Las Vegas:** hay dos circuitos a menos de 300 metros, Caesars Palace (1981 y 1982) y el actual (desde 2023). Se relacionan por su identificador y no por la ubicación.

## Cómo se guarda
Un archivo dentro de la app, `app/src/main/assets/tracks.json`, con una entrada por circuito de Jolpica. Cada trazado tiene sus temporadas, su línea y, solo para Sakhir, la carrera puntual. Con un decimal por coordenada pesa unos 350 KB, y unos 115 KB comprimido en el instalador.

**Por qué no descargar cada dibujo:** haría falta una librería más para leer SVG, conexión para verlos y depender de que el repositorio siga en el mismo lugar. Como los trazados viejos no cambian, conviene tenerlos adentro.

**Actualización:** `tools/update_tracks.py` baja el proyecto y el calendario y arma el archivo. Se corre a mano cuando cambia un trazado o se suma un circuito. Falla, sin escribir nada, si alguna carrera queda con cero trazados o con más de uno.

## Qué trazado se elige
1. El que nombra esa carrera puntual (Sakhir 2020).
2. Si no, el que incluye esa temporada.
3. Si el circuito está pero la temporada no, el más reciente y **sin** la línea de años, para no afirmar algo que no sabemos.
4. Si el circuito no está, la imagen de Wikipedia, como hoy.

## Cómo se ve
- El dibujo reemplaza a la imagen en la tarjeta del gran premio. Línea del color del texto sobre la tarjeta, en los dos temas: ya no hace falta el panel claro.
- Conserva su orientación y entra completo en el ancho, con un alto máximo de 220 dp.
- Debajo, en chico: "Layout used 1992–2001". Si se sigue usando: "Layout used since 2022". Se sigue usando si figura en la última temporada del calendario o en una posterior; lo decide el script al armar el archivo.
- **Los años se juntan** aunque en el medio no haya habido carrera, salvo que en el medio se haya usado otro trazado del mismo circuito.
- Al final de la tarjeta, en chico: "Track drawings: julesr0y, CC BY 4.0". También en el README, aclarando que se redondearon las coordenadas.
- El lector de pantalla dice lo mismo que hoy, "Circuit map: ...", más los años.

**Lo que se pierde:** los números y nombres de las curvas que traen algunos mapas de Wikipedia.

## Valores de referencia

| Carrera | Trazado | Texto |
|---|---|---|
| Alemania 2001 | hockenheimring-3 | 1992–2001 |
| Alemania 2002 | hockenheimring-4 | 2002–2019 |
| Alemania 1985, Nürburgring | nurburgring-2 | 1984–1985 |
| Italia 1961, con el óvalo | monza-2 | 1955–1956, 1960–1961 |
| Italia 1959 | monza-3 | 1957–1959, 1962–1971 |
| Sudáfrica 1970 | kyalami-1 | 1967–1985 |
| Baréin 2020 | bahrain-1 | 2004–2009, since 2011 |
| Sakhir 2020 | bahrain-3 | 2020 |
| Las Vegas 1982 | caesars-palace-1 | 1981–1982 |
| Las Vegas 2024 | las-vegas-1 | since 2023 |
| Australia 2024 | melbourne-2 | since 2022 |

## Pedidos a las API
Uno menos por gran premio: ya no se consulta Wikipedia, salvo en el caso 4.

## Pruebas
- **Cálculo:** la tabla de arriba, la temporada desconocida, el circuito desconocido y la unión de años.
- **Archivo:** están los 78 circuitos, ninguna temporada repetida salvo Sakhir, y las 160 líneas se pueden dibujar.
- **Pantalla:** se ve el dibujo con sus años, y la imagen de Wikipedia si el circuito no está. Siguen las pruebas actuales de esa imagen.
- **En el emulador:** Alemania 2001 y 2002, Italia 1961, Sakhir 2020 y Mónaco 2024; en oscuro, claro y con letra al 150 %.

## Fuera de esta spec
- La página del circuito y los logos de los equipos: cada uno con su spec.
- El mapa animado de la carrera, que usa las posiciones reales de los autos.
- Trazados provisorios de una sola carrera que el proyecto no distingue, como las chicanas de 1994.
