# Fin de semana completo: diseño

**Objetivo:** que la pantalla de una carrera muestre también las prácticas y la clasificación del sprint, cuántas posiciones ganó o perdió cada piloto y por qué abandonó.

**Es la parte 1 de 3.** Después vienen la historia de la carrera (paradas, neumáticos, clima, banderas) y la animación. El contexto del circuito va en la página genérica del gran premio.

**Fuera de alcance:** datos en vivo, temporadas anteriores a 2023 para las prácticas, tiempos por sector, cambios en la ficha de arriba.

## Datos nuevos: OpenF1
La API actual (Jolpica) solo tiene los horarios. OpenF1 tiene los resultados desde 2023, es gratis y no pide clave. Límites: 3 pedidos por segundo y 30 por minuto, uso no comercial (CC BY-NC-SA 4.0), y los datos en vivo son pagos: un resultado está disponible media hora después de la sesión.

| Pedido | Para qué | Tamaño medido |
|---|---|---|
| `sessions?year=2025` | encontrar el fin de semana y sus sesiones; sirve para toda la temporada | 44 KB |
| `session_result?meeting_key=1259` | resultados de todas las sesiones del fin de semana | 18 KB |
| `drivers?meeting_key=1259` | nombre y equipo de cada número | 41 KB |

- **Encontrar el fin de semana:** el que tiene una sesión `Race` no cancelada a un día o menos de la fecha del calendario. Se admite un día porque una carrera puede cambiar de fecha al pasar a UTC, como Las Vegas 2024. Comprobado: las 93 carreras de 2023 a 2026 coinciden con un único fin de semana.
- **Las 3 se piden recién después** de cargar la carrera, y solo si es de 2023 o posterior y ya terminó alguna práctica.
- **Si OpenF1 falla o no tiene la sesión,** esas tarjetas no aparecen y el resto de la pantalla sigue igual.

## Cuánto dura lo guardado
Hoy todo lo que no es de Jolpica dura 7 días, y eso serviría datos viejos durante un fin de semana.
- OpenF1 dura 10 minutos.
- Si la carrera fue hace más de tres días, el pedido acepta una copia vieja (`max-stale`), de hasta 30 días, pero nunca una guardada antes de ese tercer día: la del viernes no tiene todavía las sesiones del sábado.

## Pilotos
- El nombre y el equipo salen de OpenF1, así que los suplentes de la FP1 también aparecen. En la última FP1 de 2025 eran 9 de 20.
- Para abrir la ficha hace falta el identificador de Jolpica. Se busca por la sigla ("VER") en las posiciones de la temporada, que casi siempre ya están guardadas. No se usa el número, porque el campeón puede correr con el 1. Comprobado con la última carrera de cada año, de 2023 a 2026: todas las siglas coinciden.
- Si no está, la fila se ve igual pero no se puede tocar.

## Pantalla
- **Tarjetas nuevas en el carrusel de resultados,** después de las que ya están: Sprint qualifying, Free practice 3, 2 y 1. Un fin de semana normal o con sprint queda en 6 tarjetas.
- **Se reutiliza `QualifyingSessionResults`,** que ya sabe mostrar un solo tiempo o tres. Para una práctica se usa un tiempo; para la clasificación del sprint, tres.
- **Tiempos:** OpenF1 los da en segundos (87.128) y se muestran como 1:27.128. Quien no marcó tiempo queda sin tiempo.
- **Viernes y sábado:** la sección aparece apenas hay una práctica con resultados, sin esperar a la clasificación.
- **Crédito:** una línea "Some session data: OpenF1" debajo del carrusel, que la licencia pide.
- **Clasificación incompleta:** si a Jolpica le faltan los tiempos de un piloto, o la clasificación entera, se toman de OpenF1. Pasa en Miami 2025. No suma pedidos: ya vienen con el resto del fin de semana.

## Resultados de la carrera y del sprint
Salen de datos que ya se descargan, para todas las temporadas.
- **Posiciones ganadas o perdidas:** "▲ 3" o "▼ 2" en su propia línea, debajo del equipo, para quienes terminaron o abandonaron; el abandono cuenta el puesto final según las vueltas completadas. Los lectores de pantalla dicen "3 places gained". Sin cambio, "— 0". Grilla "0" es largada desde boxes y dice "Pit lane", salvo que no haya completado vueltas: ese no largó.
- **Abandonos:** el motivo que da la API, por ejemplo "Engine", en el lugar del tiempo. Las temporadas recientes solo dicen "Retired": en Miami 2025, los cuatro. En ese caso no se agrega nada, porque ya dice DNF.

## Pruebas
- **Datos:** elige el fin de semana correcto, con la carrera cancelada de Imola 2023 y una que cambia de fecha en UTC; arma la práctica y la clasificación del sprint; suplente sin ficha; ningún pedido a OpenF1 antes de 2023.
- **Caché:** 10 minutos en un fin de semana en curso; 0 pedidos al reabrir una carrera vieja.
- **Resultados:** ganadas, perdidas, igual, boxes, abandono con y sin motivo.
- **Interfaz:** la tarjeta de una práctica se ve y abre al piloto; la fila de un suplente no se toca.
- **Emulador:** Miami 2025 (sprint), una carrera normal, 1982; claro y oscuro, letra grande.
- Cada componente nuevo lleva su preview.

## Pasos
1. OpenF1: pedidos, modelos, duración de lo guardado, con pruebas.
2. Elegir el fin de semana y armar los resultados, con pruebas.
3. Tarjetas en la pantalla.
4. Posiciones y abandonos en los resultados.
5. Revisión en el emulador.
