# Historia de la carrera: diseño

**Objetivo:** una tarjeta que muestre, sobre un mismo eje de vueltas, los neumáticos y las paradas de cada piloto junto con la lluvia y el safety car, para ver qué pasó y quién reaccionó.

**Es la parte 2 de 3.** La 1 (fin de semana completo) está en `feat/race-weekend-sessions`, y esta rama sale de ahí. La 3 es el mapa animado, que después podrá usar esta tarjeta como barra de tiempo.

**Fuera de alcance:** temporadas anteriores a 2023, la carrera sprint, datos en vivo, banderas amarillas de un sector, tiempos por vuelta.

## Pantalla
Una tarjeta "Race story" debajo de "Sessions results" y antes de las posiciones del campeonato. De arriba hacia abajo:
1. **Clima en tres datos:** temperatura de pista, del aire (mínima y máxima) y vueltas con lluvia ("23 of 52 laps" o "No").
2. **Franja de lluvia,** solo si llovió.
3. **Una franja por bandera,** solo si hubo: safety car (SC), virtual (VSC) o bandera roja (Red), con su nombre a la izquierda.
4. **Eje de vueltas,** cada 10.
5. **Una fila por piloto,** en orden de llegada: sigla y una barra partida por neumático. El corte es la parada. Quien abandonó dice "DNF" donde termina su barra. Quien no largó no aparece.
6. **Referencias** de los neumáticos usados en esa carrera.

**Tocar un piloto** abre debajo sus paradas: "Lap 26 · Medium → Intermediate · 2.4 s stop · 28.3 s in pit lane". Tocar de nuevo lo cierra. Uno abierto a la vez. El primer tiempo es la detención, que OpenF1 tiene desde Austin 2024 y no en todas las paradas; el segundo, el paso completo por boxes. Si falta uno, queda el otro.

**Colores:** los oficiales de la F1 (blando rojo, medio amarillo, duro blanco, intermedio verde, lluvia azul), con la letra S, M, H, I o W encima para que no dependa solo del color. Si el tramo es muy corto para la letra, queda sin ella: el detalle está al tocar. En modo claro las barras llevan un borde, porque el blanco se perdería sobre el fondo.

**Accesibilidad:** cada fila se lee entera, por ejemplo "Verstappen: Medium, 26 laps. Intermediate, 12 laps. Hard, 14 laps". Con letra grande las filas crecen.

## Datos
Todo de OpenF1, con la sesión `Race` del fin de semana que ya se busca para las prácticas.

| Pedido | Para qué | Silverstone 2024 |
|---|---|---|
| `stints` | neumáticos | 9 KB |
| `pit` | tiempo en boxes | 8 KB |
| `race_control` | safety car y bandera roja | 27 KB |
| `weather` | temperatura y lluvia, una muestra por minuto | 31 KB |
| `laps` de un solo piloto, el ganador | en qué vuelta cayó cada muestra del clima | 25 KB |

- **Cuándo se piden:** recién cuando la tarjeta entra en pantalla, y si la carrera terminó y es de 2023 o posterior. OpenF1 permite 3 pedidos por segundo y 30 por minuto, así que quien pasa de ronda en ronda sin bajar no los gasta.
- **Límite por segundo:** se extiende a OpenF1 el que ya existe para la API de F1, con 3 por segundo.
- **Lo guardado** dura lo mismo que las prácticas.
- **Calidad:** los tramos no tienen huecos ni superposiciones, pero comparados con las paradas hay excepciones:
  - Mónaco 2024: las paradas están una vuelta después. Se busca en las dos.
  - Miami 2025: las vueltas de los neumáticos están mal (casi todas dicen 32). Si ninguna parada coincide y hay una por cambio, vale la vuelta de la parada.
  - Arabia, Australia y Mónaco 2023: no hay paradas. Los cambios van sin tiempo.
- **Bandera roja:** se pueden cambiar neumáticos durante la espera y no corresponde ningún tiempo. La API da la espera entera como paso por boxes (Mónaco 2024) o ninguna parada (Spa 2025). En los dos casos dice "Red flag".
- **Errores:** una respuesta "no encontrado" no se guarda; antes quedaba hasta 30 días.
- **Vueltas que faltan:** a Miami 2025 le faltan de la 2 a la 25 en `laps`. Solo afecta a la lluvia: el comienzo de esas vueltas se reparte en partes iguales entre las que sí están.
- **Si falla el clima o las banderas,** esa parte no aparece. Si fallan los neumáticos, no aparece la tarjeta. El resto de la pantalla sigue igual.

## Código
- Pedidos y modelos en los archivos de OpenF1 que ya existen.
- `functions/getRaceStory.kt`: arma los datos de la tarjeta a partir de las cinco respuestas. Sin Android, para probarlo solo.
- `raceWeekend/RaceStory.kt`: la tarjeta. Las barras son cajas de Compose con ancho proporcional a las vueltas; no hace falta una librería de gráficos.
- El ViewModel de la pantalla pide los datos cuando la tarjeta aparece.

## Pruebas
- **Datos:** tramos por piloto y en orden de llegada; abandono; quien no largó; lluvia en vueltas, con y sin vueltas faltantes; safety car y virtual con principio y fin; uno que no se cierra antes del final; bandera roja.
- **Pedidos:** ninguno antes de 2023; no más de 3 por segundo; 0 al reabrir una carrera vieja; sin clima, la tarjeta sigue.
- **Interfaz:** tocar abre y cierra las paradas; sin lluvia ni safety car no hay franjas; la fila se lee entera.
- **Emulador:** Silverstone 2024 (lluvia), Miami 2024 (safety car), Miami 2025 (vueltas faltantes); claro y oscuro, letra grande.
- Cada componente nuevo lleva su preview.

## Pasos
1. Pedidos, modelos y límite por segundo, con pruebas.
2. Armado de los datos, con pruebas.
3. Tarjeta y detalle de paradas.
4. Carga al aparecer en pantalla.
5. Revisión en el emulador.
