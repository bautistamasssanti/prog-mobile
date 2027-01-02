# Logos de los equipos e iniciales de los pilotos

## Objetivo
Que la página de un equipo muestre su logo y no cualquier foto, y que un piloto sin foto no deje un hueco vacío.

## Qué pasa hoy
La app muestra la imagen principal de la página de Wikipedia, sea lo que sea. Medido en los 214 equipos y 886 pilotos de la API:

| Equipos | Cantidad |
|---|---|
| Muestran un logo | 111 |
| Muestran otra cosa: un auto, una persona, un edificio | 35. Entre ellos Lotus, Maserati, Lancia y Porsche |
| No muestran nada | 68. Entre ellos Jordan, Minardi, Toro Rosso, Brawn y Alfa Romeo |

**Pilotos:** 276 de 886, casi un tercio, no tienen foto. Casi todos corrieron antes de 1980. Solo la tarjeta de ganadores de la temporada pone las iniciales; las otras cuatro pantallas dejan el hueco.

## Equipos
Una tabla corta en la app **corrige solo los casos que están mal**. El resto sigue usando Wikipedia, así un cambio de logo o de patrocinador se ve solo.

La clave es la página de Wikipedia y no el equipo, porque varios la comparten: una fila de "Team Lotus" arregla a Lotus-Climax, Lotus-Ford y otros cinco. Son 50 filas, de dos tipos:

- **27 con un logo elegido a mano.** Mejora a 34 equipos.
- **23 sin imagen.** La página solo ofrece una foto, y es mejor no mostrarla. El nombre del equipo ya es el título.

| | Hoy | Después |
|---|---|---|
| Con logo | 111 | 142 |
| Con una foto que no es el logo | 35 | 0 |
| Sin imagen | 68 | 72 |

### Los logos elegidos
| Página | Archivo | Licencia |
|---|---|---|
| Team Lotus | Logo Team Lotus T128.jpg | CC BY-SA |
| Alfa Romeo in Formula One | Alfa Romeo F1 Team Stake Logo.svg | Dominio público |
| Alpine F1 Team | Alpine F1 Team Logo.svg, porque el de la página tiene letras blancas que no se ven | Dominio público |
| BMW | BMW 1963-1997 Logo.svg, el escudo en lugar de "BMW Group" | Dominio público |
| BMW in Formula One | BMW Sauber F1 Team logo.png | Dominio público |
| Brawn GP | Brawn GP logo.svg | Dominio público |
| Caterham F1 | Caterham F1 Team logo (2014).svg | Dominio público |
| Maserati | Maserati logo 2.svg | Dominio público |
| Scuderia Lancia | Lancia Corse HF - 2024 logo.png | Dominio público |
| Minardi | MinardiF1 logo ico.gif | Dominio público |
| Team Penske | Team Penske logo.svg | Dominio público |
| Gordini | Gordini Logo.svg | Dominio público |
| Dallara | Dallara logo.svg | Dominio público |
| ATS Wheels | Ats logo 2009.svg | Dominio público |
| Apollon (Formula One) | Apollon logo.gif | Dominio público |
| Toleman | Toleman badge, Race Retro Stoneleigh 2018.jpg | CC BY-SA |
| Theodore Racing | Theodore logo.png | CC BY-SA |
| Ferguson Research | Ferguson and Coventry Climax badges on the former's P99 Grand Prix car.jpg | CC BY-SA |
| Scarab (constructor) | Scarab badge.jpg | CC BY-SA |
| Alta Car and Engineering Company | Alta badge.jpg | CC BY-SA |
| Jordan Grand Prix | Jordan Grand Prix logo.png | **No libre** |
| Scuderia Toro Rosso | Scuderia Toro Rosso logo.svg | **No libre** |
| Racing Point Force India | Racing Point Force India logo.jpg | **No libre** |
| Matra | Matra logo.gif | **No libre** |
| Spyker F1 | Spyker F1 Team logo.png | **No libre** |
| Leyton House Racing | Leyton house logo.png | **No libre** |
| Pacific Racing | Pacific Racing logo.png | **No libre** |

### Las 23 páginas sin imagen
Adams, Butterworth, Deidt, Derrington, Elder, ENB, ERA, EuroBrun, Ewing, JBW, Kauhsen, Kuzma, Lamborghini, LEC, Martini, Merzario, Meskowski, Porsche, Rebaque, Schroeder, Snowberger, Spirit y Wetteroth.

### Licencias
- **Los siete no libres** están en Wikipedia como "uso justo", que vale para su artículo y no para una app.
- **No es algo nuevo:** de los logos que la app ya muestra, 54 están en la misma situación, entre ellos Ferrari, McLaren y Red Bull.
- **Van incluidos, y marcados en la tabla,** para poder sacarlos juntos. Antes de publicar la app en una tienda hay que revisar los 61.
- Los logos siguen siendo marcas registradas de cada equipo, aunque el archivo sea libre.
- Los CC BY-SA piden nombrar al autor. La página del equipo suma al pie "Logo: Wikipedia", con enlace a la ficha del archivo, en todos los logos y no solo en los de la tabla.

### Detalles
- Se baja el archivo con `Special:FilePath` de Wikipedia a 500 px de ancho, que convierte los SVG en imagen. Sirve también los archivos de Commons, así que hay una sola dirección.
- Con un logo de la tabla no se hace el pedido a Wikipedia: uno menos.
- El panel claro de atrás se mantiene. Pasa a tener un alto fijo y el logo entra completo: uno cuadrado como el de Lotus no ocupa media pantalla, y todos los equipos se ven iguales.
- Si el archivo desaparece, no se muestra nada, como hoy.

## Pilotos
Un componente único, `DriverPhoto`, sacado de la tarjeta de ganadores, que ya lo resuelve: un panel claro con las iniciales, y la foto encima cuando llega. Si no hay foto, quedan las iniciales.

Lo usan las cinco pantallas: página del piloto, Inicio, reporte de carrera, ganadores de la temporada y favorito.

- **Cada pantalla conserva su tamaño y sus bordes.**
- **Se reemplaza el círculo de carga** por las iniciales: no parpadea, y una foto que no llega no deja el círculo girando.
- **Las caras se alinean arriba** en todas. Hoy en tres se recorta desde el centro.
- **Iniciales:** primera letra del nombre y del apellido. "Juan Manuel Fangio" es JF.
- El lector de pantalla no las lee, porque el nombre está al lado.

## Pruebas
- **Cálculo:** la tabla encuentra la página aunque la dirección venga codificada, los siete Lotus dan el mismo logo, una página vacía no muestra nada y una desconocida usa Wikipedia.
- **Pedidos:** con logo en la tabla no se consulta Wikipedia.
- **Pantalla:** iniciales sin foto y con una foto que falla, en el componente y en las cinco pantallas.
- **En el emulador:** Lotus, Jordan, Porsche, Ferrari y Alpine; un piloto con foto y uno sin foto. En oscuro, claro y con letra al 150 %.

## Fuera de esta spec
- Logos en las tablas de posiciones o en los resultados.
- Logos distintos según la época, como los de Renault o Williams.
- Buscar fotos de pilotos en otras fuentes.
- Guardar las imágenes dentro de la app.
